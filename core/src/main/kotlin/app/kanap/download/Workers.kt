package app.kanap.download

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.Worker
import androidx.work.WorkerParameters
import app.kanap.data.database.toKanapEpisode
import app.kanap.data.database.toKanapMovie
import app.kanap.data.jellyfin.JellyfinApi
import app.kanap.data.model.KanapItem
import app.kanap.data.model.User
import app.kanap.kanap
import java.io.File
import java.io.IOException
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.jellyfin.sdk.model.api.UpdateUserItemDataDto
import timber.log.Timber

class SyncWorker(private val context: Context, private val workerParams: WorkerParameters) :
    CoroutineWorker(context, workerParams) {
    private val database = context.kanap.database
    private val appPreferences = context.kanap.preferences

    override suspend fun doWork(): Result {
        val jellyfinApi =
            JellyfinApi(
                androidContext = context.applicationContext,
                requestTimeout = appPreferences.getValue(appPreferences.requestTimeout),
                connectTimeout = appPreferences.getValue(appPreferences.connectTimeout),
                socketTimeout = appPreferences.getValue(appPreferences.socketTimeout),
            )

        val servers = database.getServers()

        for (server in servers) {
            val serverWithAddressesAndUsers =
                database.getServerWithAddressesAndUsers(server.id) ?: continue
            val serverAddress =
                serverWithAddressesAndUsers.addresses.firstOrNull {
                    it.id == server.currentServerAddressId
                } ?: continue
            for (user in serverWithAddressesAndUsers.users) {
                jellyfinApi.apply {
                    api.update(baseUrl = serverAddress.address, accessToken = user.accessToken)
                    userId = user.id
                }
                val movies =
                    database.getMoviesByServerId(server.id).map {
                        it.toKanapMovie(database, user.id)
                    }
                val episodes =
                    database.getEpisodesByServerId(server.id).map {
                        it.toKanapEpisode(database, user.id)
                    }

                syncUserData(jellyfinApi, user, movies)
                syncUserData(jellyfinApi, user, episodes)
            }
        }

        return Result.success()
    }

    private suspend fun syncUserData(
        jellyfinApi: JellyfinApi,
        user: User,
        items: List<KanapItem>,
    ) {
        for (item in items) {
            val userData = database.getUserDataToBeSynced(user.id, item.id) ?: continue

            try {
                jellyfinApi.userDataApi.updateItemUserData(
                    itemId = item.id,
                    userId = user.id,
                    data =
                        UpdateUserItemDataDto(
                            playbackPositionTicks = userData.playbackPositionTicks,
                            isFavorite = userData.favorite,
                            played = userData.played,
                        ),
                )

                database.setUserDataToBeSynced(user.id, item.id, false)
            } catch (_: Exception) {}
        }
    }
}

class ImagesDownloaderWorker(
    private val appContext: Context,
    private val params: WorkerParameters,
) : CoroutineWorker(appContext, params) {
    private val repository = appContext.kanap.repository

    override suspend fun doWork(): Result {
        val itemId = UUID.fromString(params.inputData.getString(KEY_ITEM_ID))
        downloadImages(itemId = itemId)
        return Result.success()
    }

    private suspend fun downloadImages(itemId: UUID) {
        withContext(Dispatchers.IO) {
            val item = repository.getItem(itemId) ?: return@withContext

            val basePath = "images/${item.id}"

            val baseDir = File(appContext.filesDir, basePath)

            // Do not download images if they are already present
            if (baseDir.exists()) return@withContext

            val client = OkHttpClient()
            val uris = mapOf("primary" to item.images.primary, "backdrop" to item.images.backdrop)

            try {
                baseDir.mkdirs()
            } catch (e: IOException) {
                Timber.e(e)
                return@withContext
            }

            for ((name, uri) in uris) {
                if (uri == null) {
                    continue
                }

                val request = Request.Builder().url(uri.toString()).build()

                val imageBytes =
                    try {
                        client.newCall(request).execute().use { response ->
                            if (!response.isSuccessful) {
                                Timber.e("Failed to download image: ${response.code}")
                                continue
                            }

                            response.body.bytes()
                        }
                    } catch (e: IOException) {
                        Timber.e(e)
                        continue
                    }

                try {
                    val file = File(appContext.filesDir, "$basePath/$name")
                    file.writeBytes(imageBytes)
                } catch (e: IOException) {
                    Timber.e(e)
                }
            }
        }
    }

    companion object {
        const val KEY_ITEM_ID = "KEY_ITEM_ID"
    }
}

/** Clean up any files from before the mpv config and cache directories were changed. */
class MpvCleanupWorker(
    private val context: Context,
    private val workerParameters: WorkerParameters,
) : Worker(context, workerParameters) {
    private val appPreferences = context.kanap.preferences

    override fun doWork(): Result {
        migratePreference()
        cleanUpDirs()

        appPreferences.setValue(appPreferences.mpvMigrated, true)

        return Result.success()
    }

    private fun migratePreference() {
        // Migrate to new player backend preference
        val defaultMpv = appPreferences.getValue(appPreferences.playerMpv)
        if (defaultMpv) {
            appPreferences.setValue(appPreferences.playerBackend, "mpv")
        }
    }

    private fun cleanUpDirs() {
        // Delete the old mpv config directory.
        val externalFilesDir = context.getExternalFilesDir(null)
        if (externalFilesDir != null) {
            val oldConfigDir = File(externalFilesDir, "mpv")
            if (oldConfigDir.exists()) {
                oldConfigDir.deleteRecursively()
            }
        }

        // It may be possible that context.filesDir was used instead of the external dir.
        // Delete specific files from that directory.
        val oldConfigDir = File(context.filesDir, "mpv")
        if (oldConfigDir.exists()) {
            File(oldConfigDir, "subfont.ttf").delete()
            oldConfigDir
                .listFiles { _, name -> name.startsWith("shader_") }
                ?.forEach { it.delete() }
        }
    }
}
