package app.kanap.data.jellyfin

import android.content.Context
import androidx.paging.PagingData
import app.kanap.data.AppPreferences
import app.kanap.data.database.ServerDatabaseDao
import app.kanap.data.database.toKanapMovie
import app.kanap.data.database.toKanapSegment
import app.kanap.data.database.toKanapShow
import app.kanap.data.model.KanapCollection
import app.kanap.data.model.KanapEpisode
import app.kanap.data.model.KanapItem
import app.kanap.data.model.KanapMovie
import app.kanap.data.model.KanapPerson
import app.kanap.data.model.KanapSeason
import app.kanap.data.model.KanapSegment
import app.kanap.data.model.KanapShow
import app.kanap.data.model.KanapSource
import app.kanap.data.model.SortBy
import app.kanap.data.model.SortOrder
import java.io.File
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import org.jellyfin.sdk.api.client.ApiClient
import org.jellyfin.sdk.api.client.extensions.sessionApi
import org.jellyfin.sdk.api.client.extensions.userDataApi
import org.jellyfin.sdk.model.api.BaseItemDto
import org.jellyfin.sdk.model.api.BaseItemKind
import org.jellyfin.sdk.model.api.ItemFields
import org.jellyfin.sdk.model.api.PlayMethod
import org.jellyfin.sdk.model.api.PlaybackOrder
import org.jellyfin.sdk.model.api.PlaybackProgressInfo
import org.jellyfin.sdk.model.api.PlaybackStopInfo
import org.jellyfin.sdk.model.api.RepeatMode
import timber.log.Timber

abstract class JellyfinRepository(
    protected val context: Context,
    private val jellyfinApi: JellyfinApi,
    protected val database: ServerDatabaseDao,
    private val appPreferences: AppPreferences,
) {
    protected val serverId
        get() = appPreferences.getValue(appPreferences.currentServer)!!

    open suspend fun getUserViews(): List<BaseItemDto> = emptyList()

    abstract suspend fun getEpisode(itemId: UUID): KanapEpisode

    abstract suspend fun getMovie(itemId: UUID): KanapMovie

    abstract suspend fun getShow(itemId: UUID): KanapShow

    abstract suspend fun getSeason(itemId: UUID): KanapSeason

    open suspend fun getLibraries(): List<KanapCollection> = emptyList()

    open suspend fun getItem(itemId: UUID): KanapItem? = null

    open suspend fun getItems(
        parentId: UUID? = null,
        includeTypes: List<BaseItemKind>? = null,
        recursive: Boolean = false,
        sortBy: SortBy = SortBy.NAME,
        sortOrder: SortOrder = SortOrder.ASCENDING,
        startIndex: Int? = null,
        limit: Int? = null,
    ): List<KanapItem> = emptyList()

    open suspend fun getItemsPaging(
        parentId: UUID? = null,
        includeTypes: List<BaseItemKind>? = null,
        recursive: Boolean = false,
        sortBy: SortBy = SortBy.NAME,
        sortOrder: SortOrder = SortOrder.ASCENDING,
    ): Flow<PagingData<KanapItem>> = TODO("Not yet implemented")

    open suspend fun getPerson(personId: UUID): KanapPerson = TODO("Not yet implemented")

    open suspend fun getPersonItems(
        personIds: List<UUID>,
        includeTypes: List<BaseItemKind>? = null,
        recursive: Boolean = true,
    ): List<KanapItem> = TODO("Not yet implemented")

    open suspend fun getFavoriteItems(): List<KanapItem> = TODO("Not yet implemented")

    abstract suspend fun getSearchItems(query: String): List<KanapItem>

    open suspend fun getSuggestions(): List<KanapItem> = emptyList()

    abstract suspend fun getResumeItems(): List<KanapItem>

    open suspend fun getLatestMedia(parentId: UUID): List<KanapItem> = emptyList()

    abstract suspend fun getSeasons(seriesId: UUID): List<KanapSeason>

    abstract suspend fun getNextUp(seriesId: UUID? = null): List<KanapEpisode>

    abstract suspend fun getEpisodes(
        seriesId: UUID,
        seasonId: UUID,
        fields: List<ItemFields>? = null,
    ): List<KanapEpisode>

    abstract suspend fun getMediaSources(
        itemId: UUID,
        includePath: Boolean = false,
    ): List<KanapSource>

    open suspend fun getStreamUrl(itemId: UUID, mediaSourceId: String): String =
        TODO("Not yet implemented")

    open suspend fun getSegments(itemId: UUID): List<KanapSegment> =
        withContext(Dispatchers.IO) { database.getSegments(itemId).map { it.toKanapSegment() } }

    open suspend fun getTrickplayData(itemId: UUID, width: Int, index: Int): ByteArray? =
        withContext(Dispatchers.IO) {
            try {
                val sources = File(context.filesDir, "trickplay/$itemId").listFiles()
                sources?.let { File(it.first(), index.toString()).readBytes() }
            } catch (_: Exception) {
                null
            }
        }

    open suspend fun postPlaybackStart(itemId: UUID) {}

    suspend fun postPlaybackStop(itemId: UUID, positionTicks: Long, playedPercentage: Int) {
        Timber.d("Sending stop $itemId")
        withContext(Dispatchers.IO) {
            database.setPlaybackPositionTicks(
                itemId,
                getUserId(),
                if (playedPercentage in 10..90) positionTicks else 0L,
            )
            database.setPlayed(getUserId(), itemId, playedPercentage > 90)
            sendOrSyncLater(itemId) {
                sessionApi.reportPlaybackStopped(
                    PlaybackStopInfo(
                        itemId = itemId,
                        positionTicks = positionTicks,
                        failed = false,
                    ),
                )
            }
        }
    }

    suspend fun postPlaybackProgress(itemId: UUID, positionTicks: Long, isPaused: Boolean) {
        Timber.d("Posting progress of $itemId, position: $positionTicks")
        withContext(Dispatchers.IO) {
            database.setPlaybackPositionTicks(itemId, getUserId(), positionTicks)
            sendOrSyncLater(itemId) {
                sessionApi.reportPlaybackProgress(
                    PlaybackProgressInfo(
                        itemId = itemId,
                        canSeek = true,
                        isPaused = isPaused,
                        isMuted = false,
                        playMethod = PlayMethod.DIRECT_PLAY,
                        repeatMode = RepeatMode.REPEAT_NONE,
                        playbackOrder = PlaybackOrder.DEFAULT,
                        positionTicks = positionTicks,
                    ),
                )
            }
        }
    }

    suspend fun markAsFavorite(itemId: UUID) {
        withContext(Dispatchers.IO) {
            database.setFavorite(getUserId(), itemId, true)
            sendOrSyncLater(itemId) { userDataApi.markFavoriteItem(itemId) }
        }
    }

    suspend fun unmarkAsFavorite(itemId: UUID) {
        withContext(Dispatchers.IO) {
            database.setFavorite(getUserId(), itemId, false)
            sendOrSyncLater(itemId) { userDataApi.unmarkFavoriteItem(itemId) }
        }
    }

    open suspend fun markAsPlayed(itemId: UUID) {
        withContext(Dispatchers.IO) {
            database.setPlayed(getUserId(), itemId, true)
            sendOrSyncLater(itemId) { userDataApi.markPlayedItem(itemId) }
        }
    }

    suspend fun markAsUnplayed(itemId: UUID) {
        withContext(Dispatchers.IO) {
            database.setPlayed(getUserId(), itemId, false)
            sendOrSyncLater(itemId) { userDataApi.markUnplayedItem(itemId) }
        }
    }

    protected abstract suspend fun sendOrSyncLater(
        itemId: UUID,
        block: suspend ApiClient.() -> Unit,
    )

    open fun getBaseUrl(): String = ""

    suspend fun getDownloads(): List<KanapItem> =
        withContext(Dispatchers.IO) { getLocalMovies() + getLocalShows() }

    protected suspend fun getLocalMovies(): List<KanapMovie> =
        database.getMoviesByServerId(serverId).map { it.toKanapMovie(database, getUserId()) }

    private suspend fun getLocalShows(): List<KanapShow> =
        database.getShowsByServerId(serverId).map { it.toKanapShow(database, getUserId()) }

    fun getUserId(): UUID = jellyfinApi.userId!!
}
