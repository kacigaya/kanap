package app.kanap.download

import android.app.DownloadManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Environment
import android.os.StatFs
import android.text.format.Formatter
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.getValue
import androidx.core.net.toUri
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import app.kanap.core.R
import app.kanap.data.AppPreferences
import app.kanap.data.database.ServerDatabaseDao
import app.kanap.data.database.toKanapEpisode
import app.kanap.data.database.toKanapEpisodeDto
import app.kanap.data.database.toKanapMediaStreamDto
import app.kanap.data.database.toKanapMovie
import app.kanap.data.database.toKanapMovieDto
import app.kanap.data.database.toKanapSeasonDto
import app.kanap.data.database.toKanapSegmentsDto
import app.kanap.data.database.toKanapShowDto
import app.kanap.data.database.toKanapSource
import app.kanap.data.database.toKanapSourceDto
import app.kanap.data.database.toKanapTrickplayInfoDto
import app.kanap.data.database.toKanapUserDataDto
import app.kanap.data.jellyfin.JellyfinRepository
import app.kanap.data.model.KanapEpisode
import app.kanap.data.model.KanapItem
import app.kanap.data.model.KanapMovie
import app.kanap.data.model.KanapSource
import app.kanap.data.model.KanapSources
import app.kanap.data.model.KanapTrickplayInfo
import app.kanap.data.model.UiText
import app.kanap.kanap
import app.kanap.util.launchAsync
import java.io.File
import java.util.UUID
import kotlin.Exception
import kotlin.math.ceil
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import timber.log.Timber

data class DownloadProgress(
    val status: Int,
    val downloadedBytes: Long = 0,
    val totalBytes: Long = 0,
) {
    val fraction: Float
        get() =
            when {
                status == DownloadManager.STATUS_SUCCESSFUL -> 1f
                totalBytes > 0 -> downloadedBytes.toFloat() / totalBytes
                else -> 0f
            }
}

interface Downloader {
    suspend fun downloadItem(
        item: KanapItem,
        sourceId: String,
        storageIndex: Int = 0,
    ): Pair<Long, UiText?>

    suspend fun cancelDownload(item: KanapItem, downloadId: Long)

    suspend fun deleteItem(item: KanapItem, source: KanapSource)

    suspend fun getProgress(downloadId: Long?): DownloadProgress
}

class DownloaderImpl(
    private val context: Context,
    private val database: ServerDatabaseDao,
    private val jellyfinRepository: JellyfinRepository,
    private val appPreferences: AppPreferences,
    private val workManager: WorkManager,
) : Downloader {
    private val downloadManager = context.getSystemService(DownloadManager::class.java)

    // TODO: We should probably move most (if not all) code to a worker.
    //  At this moment it is possible that some things are not downloaded due to the user leaving
    //  the current screen
    override suspend fun downloadItem(
        item: KanapItem,
        sourceId: String,
        storageIndex: Int,
    ): Pair<Long, UiText?> = coroutineScope {
        try {
            val source =
                jellyfinRepository.getMediaSources(item.id, true).first { it.id == sourceId }
            val segments = jellyfinRepository.getSegments(item.id)
            val trickplayInfo =
                if (item is KanapSources) {
                    item.trickplayInfo?.get(sourceId)
                } else {
                    null
                }
            val storageLocation = context.getExternalFilesDirs(null)[storageIndex]
            if (
                storageLocation == null ||
                    Environment.getExternalStorageState(storageLocation) !=
                        Environment.MEDIA_MOUNTED
            ) {
                return@coroutineScope Pair(
                    -1,
                    UiText.StringResource(R.string.storage_unavailable),
                )
            }
            val path =
                Uri.fromFile(File(storageLocation, "downloads/${item.id}.${source.id}.download"))
            val stats = StatFs(storageLocation.path)
            if (stats.availableBytes < source.size) {
                return@coroutineScope Pair(
                    -1,
                    UiText.StringResource(
                        R.string.not_enough_storage,
                        Formatter.formatFileSize(context, source.size),
                        Formatter.formatFileSize(context, stats.availableBytes),
                    ),
                )
            }
            val request =
                DownloadManager.Request(source.path.toUri())
                    .setTitle(item.name)
                    .setAllowedOverMetered(
                        appPreferences.getValue(appPreferences.downloadOverMobileData),
                    )
                    .setAllowedOverRoaming(
                        appPreferences.getValue(appPreferences.downloadWhenRoaming),
                    )
                    .setNotificationVisibility(
                        DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED,
                    )
                    .setDestinationUri(path)
            val downloadId = downloadManager.enqueue(request)

            when (item) {
                is KanapMovie -> {
                    database.insertMovie(
                        item.toKanapMovieDto(
                            appPreferences.getValue(appPreferences.currentServer),
                        ),
                    )
                }
                is KanapEpisode -> {
                    val show = jellyfinRepository.getShow(item.seriesId)
                    database.insertShow(
                        show.toKanapShowDto(
                            appPreferences.getValue(appPreferences.currentServer),
                        ),
                    )
                    val season = jellyfinRepository.getSeason(item.seasonId)
                    database.insertSeason(season.toKanapSeasonDto())
                    database.insertEpisode(
                        item.toKanapEpisodeDto(
                            appPreferences.getValue(appPreferences.currentServer),
                        ),
                    )

                    startImagesDownloader(show)
                    startImagesDownloader(season)
                }
            }

            val sourceDto = source.toKanapSourceDto(item.id, path.path.orEmpty())

            database.insertSource(sourceDto.copy(downloadId = downloadId))
            database.insertUserData(item.toKanapUserDataDto(jellyfinRepository.getUserId()))

            downloadExternalMediaStreams(item, source, storageIndex)

            segments.forEach { database.insertSegment(it.toKanapSegmentsDto(item.id)) }

            if (trickplayInfo != null) {
                downloadTrickplayData(item.id, sourceId, trickplayInfo)
            }

            startImagesDownloader(item)
            return@coroutineScope Pair(downloadId, null)
        } catch (e: Exception) {
            try {
                val source = jellyfinRepository.getMediaSources(item.id).first { it.id == sourceId }
                deleteItem(item, source)
            } catch (_: Exception) {}
            Timber.e(e)
            return@coroutineScope Pair(
                -1,
                if (e.message != null) UiText.DynamicString(e.message!!)
                else UiText.StringResource(R.string.unknown_error),
            )
        }
    }

    override suspend fun cancelDownload(item: KanapItem, downloadId: Long) {
        val source = database.getSourceByDownloadId(downloadId)?.toKanapSource(database) ?: return
        if (source.downloadId != null) {
            downloadManager.remove(source.downloadId!!)
        }
        deleteItem(item, source)
    }

    override suspend fun deleteItem(item: KanapItem, source: KanapSource) {
        when (item) {
            is KanapMovie -> {
                database.deleteMovie(item.id)
            }
            is KanapEpisode -> {
                database.deleteEpisode(item.id)
                val remainingEpisodes = database.getEpisodesBySeasonId(item.seasonId)
                if (remainingEpisodes.isEmpty()) {
                    database.deleteSeason(item.seasonId)
                    database.deleteUserData(item.seasonId)
                    File(context.filesDir, "trickplay/${item.seasonId}").deleteRecursively()
                    File(context.filesDir, "images/${item.seasonId}").deleteRecursively()
                    val remainingSeasons = database.getSeasonsByShowId(item.seriesId)
                    if (remainingSeasons.isEmpty()) {
                        database.deleteShow(item.seriesId)
                        database.deleteUserData(item.seriesId)
                        File(context.filesDir, "trickplay/${item.seriesId}").deleteRecursively()
                        File(context.filesDir, "images/${item.seriesId}").deleteRecursively()
                    }
                }
            }
        }

        database.deleteSource(source.id)
        File(source.path).delete()

        val mediaStreams = database.getMediaStreamsBySourceId(source.id)
        for (mediaStream in mediaStreams) {
            File(mediaStream.path).delete()
        }
        database.deleteMediaStreamsBySourceId(source.id)

        database.deleteUserData(item.id)

        File(context.filesDir, "trickplay/${item.id}").deleteRecursively()
        File(context.filesDir, "images/${item.id}").deleteRecursively()
    }

    override suspend fun getProgress(downloadId: Long?): DownloadProgress =
        withContext(Dispatchers.IO) {
            if (downloadId == null) return@withContext DownloadProgress(status = -1)
            val query = DownloadManager.Query().setFilterById(downloadId)
            downloadManager.query(query).use { cursor ->
                if (!cursor.moveToFirst()) {
                    return@withContext DownloadProgress(DownloadManager.STATUS_FAILED)
                }
                fun long(column: String) = cursor.getLong(cursor.getColumnIndexOrThrow(column))
                DownloadProgress(
                    status = long(DownloadManager.COLUMN_STATUS).toInt(),
                    downloadedBytes = long(DownloadManager.COLUMN_BYTES_DOWNLOADED_SO_FAR),
                    totalBytes = long(DownloadManager.COLUMN_TOTAL_SIZE_BYTES),
                )
            }
        }

    private suspend fun downloadExternalMediaStreams(
        item: KanapItem,
        source: KanapSource,
        storageIndex: Int = 0,
    ) {
        val storageLocation = context.getExternalFilesDirs(null)[storageIndex]
        for (mediaStream in source.mediaStreams.filter { it.isExternal }) {
            val id = UUID.randomUUID()
            val streamPath =
                Uri.fromFile(
                    File(storageLocation, "downloads/${item.id}.${source.id}.$id.download"),
                )
            database.insertMediaStream(
                mediaStream.toKanapMediaStreamDto(id, source.id, streamPath.path.orEmpty()),
            )
            val request =
                DownloadManager.Request(mediaStream.path!!.toUri())
                    .setTitle(mediaStream.title)
                    .setAllowedOverMetered(
                        appPreferences.getValue(appPreferences.downloadOverMobileData),
                    )
                    .setAllowedOverRoaming(
                        appPreferences.getValue(appPreferences.downloadWhenRoaming),
                    )
                    .setNotificationVisibility(DownloadManager.Request.VISIBILITY_HIDDEN)
                    .setDestinationUri(streamPath)
            val downloadId = downloadManager.enqueue(request)
            database.setMediaStreamDownloadId(id, downloadId)
        }
    }

    private suspend fun downloadTrickplayData(
        itemId: UUID,
        sourceId: String,
        trickplayInfo: KanapTrickplayInfo,
    ) {
        val maxIndex =
            ceil(
                    trickplayInfo.thumbnailCount
                        .toDouble()
                        .div(trickplayInfo.tileWidth * trickplayInfo.tileHeight),
                )
                .toInt()
        val byteArrays = mutableListOf<ByteArray>()
        for (i in 0..maxIndex) {
            jellyfinRepository.getTrickplayData(itemId, trickplayInfo.width, i)?.let { byteArray ->
                byteArrays.add(byteArray)
            }
        }
        saveTrickplayData(itemId, sourceId, trickplayInfo, byteArrays)
    }

    private suspend fun saveTrickplayData(
        itemId: UUID,
        sourceId: String,
        trickplayInfo: KanapTrickplayInfo,
        byteArrays: List<ByteArray>,
    ) {
        val basePath = "trickplay/$itemId/$sourceId"
        database.insertTrickplayInfo(trickplayInfo.toKanapTrickplayInfoDto(sourceId))
        File(context.filesDir, basePath).mkdirs()
        for ((i, byteArray) in byteArrays.withIndex()) {
            val file = File(context.filesDir, "$basePath/$i")
            file.writeBytes(byteArray)
        }
    }

    private fun startImagesDownloader(item: KanapItem) {
        val downloadImagesRequest =
            OneTimeWorkRequestBuilder<ImagesDownloaderWorker>()
                .setInputData(workDataOf(ImagesDownloaderWorker.KEY_ITEM_ID to item.id.toString()))
                .build()

        workManager.enqueue(downloadImagesRequest)
    }
}

class DownloadReceiver : BroadcastReceiver() {

    private val ioScope: CoroutineScope = CoroutineScope(Dispatchers.IO + Job())

    override fun onReceive(context: Context, intent: Intent) =
        launchAsync(ioScope) {
            val database = context.kanap.database
            val downloader = context.kanap.downloader
            val repository = context.kanap.repository
            if (intent.action == "android.intent.action.DOWNLOAD_COMPLETE") {
                val id = intent.getLongExtra(DownloadManager.EXTRA_DOWNLOAD_ID, -1)
                if (id != -1L) {
                    val source = database.getSourceByDownloadId(id)
                    if (source != null) {
                        val path = source.path.replace(".download", "")
                        val successfulRename = File(source.path).renameTo(File(path))
                        if (successfulRename) {
                            database.setSourcePath(source.id, path)
                        } else {
                            val items = mutableListOf<KanapItem>()
                            items.addAll(
                                database.getMovies().map {
                                    it.toKanapMovie(database, repository.getUserId())
                                },
                            )
                            items.addAll(
                                database.getEpisodes().map {
                                    it.toKanapEpisode(database, repository.getUserId())
                                },
                            )

                            items
                                .firstOrNull { it.id == source.itemId }
                                ?.let {
                                    downloader.deleteItem(it, source.toKanapSource(database))
                                }
                        }
                    } else {
                        val mediaStream = database.getMediaStreamByDownloadId(id)
                        if (mediaStream != null) {
                            val path = mediaStream.path.replace(".download", "")
                            val successfulRename = File(mediaStream.path).renameTo(File(path))
                            if (successfulRename) {
                                database.setMediaStreamPath(mediaStream.id, path)
                            } else {
                                database.deleteMediaStream(mediaStream.id)
                            }
                        }
                    }
                }
            }
        }
}
