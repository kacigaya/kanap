package app.kanap.data.jellyfin

import android.content.Context
import app.kanap.data.AppPreferences
import app.kanap.data.database.ServerDatabaseDao
import app.kanap.data.database.toKanapEpisode
import app.kanap.data.database.toKanapMovie
import app.kanap.data.database.toKanapSeason
import app.kanap.data.database.toKanapShow
import app.kanap.data.database.toKanapSource
import app.kanap.data.model.KanapEpisode
import app.kanap.data.model.KanapItem
import app.kanap.data.model.KanapMovie
import app.kanap.data.model.KanapSeason
import app.kanap.data.model.KanapShow
import app.kanap.data.model.KanapSource
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.jellyfin.sdk.api.client.ApiClient
import org.jellyfin.sdk.model.api.ItemFields

class JellyfinRepositoryOfflineImpl(
    context: Context,
    jellyfinApi: JellyfinApi,
    database: ServerDatabaseDao,
    appPreferences: AppPreferences,
) : JellyfinRepository(context, jellyfinApi, database, appPreferences) {
    override suspend fun getMovie(itemId: UUID): KanapMovie =
        withContext(Dispatchers.IO) {
            database.getMovie(itemId).toKanapMovie(database, getUserId())
        }

    override suspend fun getShow(itemId: UUID): KanapShow =
        withContext(Dispatchers.IO) { database.getShow(itemId).toKanapShow(database, getUserId()) }

    override suspend fun getSeason(itemId: UUID): KanapSeason =
        withContext(Dispatchers.IO) {
            database.getSeason(itemId).toKanapSeason(database, getUserId())
        }

    override suspend fun getEpisode(itemId: UUID): KanapEpisode =
        withContext(Dispatchers.IO) {
            database.getEpisode(itemId).toKanapEpisode(database, getUserId())
        }

    override suspend fun getSearchItems(query: String): List<KanapItem> =
        withContext(Dispatchers.IO) {
            val movies =
                database.searchMovies(serverId, query).map {
                    it.toKanapMovie(database, getUserId())
                }
            val shows =
                database.searchShows(serverId, query).map { it.toKanapShow(database, getUserId()) }
            val episodes =
                database.searchEpisodes(serverId, query).map {
                    it.toKanapEpisode(database, getUserId())
                }
            movies + shows + episodes
        }

    override suspend fun getResumeItems(): List<KanapItem> =
        withContext(Dispatchers.IO) {
            val movies = getLocalMovies().filter { it.playbackPositionTicks > 0 }
            val episodes =
                database
                    .getEpisodesByServerId(serverId)
                    .map { it.toKanapEpisode(database, getUserId()) }
                    .filter { it.playbackPositionTicks > 0 }
            movies + episodes
        }

    override suspend fun getSeasons(seriesId: UUID): List<KanapSeason> =
        withContext(Dispatchers.IO) {
            database.getSeasonsByShowId(seriesId).map { it.toKanapSeason(database, getUserId()) }
        }

    override suspend fun getNextUp(seriesId: UUID?): List<KanapEpisode> =
        withContext(Dispatchers.IO) {
            database
                .getShowsByServerId(serverId)
                .filter { seriesId == null || it.id == seriesId }
                .mapNotNull { show ->
                    val episodes =
                        database.getEpisodesByShowId(show.id).map {
                            it.toKanapEpisode(database, getUserId())
                        }
                    val indexOfLastPlayed = episodes.indexOfLast { it.played }
                    if (indexOfLastPlayed == -1) episodes.first()
                    else episodes.getOrNull(indexOfLastPlayed + 1)
                }
                .filter { it.playbackPositionTicks == 0L }
        }

    override suspend fun getEpisodes(
        seriesId: UUID,
        seasonId: UUID,
        fields: List<ItemFields>?,
    ): List<KanapEpisode> =
        withContext(Dispatchers.IO) {
            database.getEpisodesBySeasonId(seasonId).map {
                it.toKanapEpisode(database, getUserId())
            }
        }

    override suspend fun getMediaSources(itemId: UUID, includePath: Boolean): List<KanapSource> =
        withContext(Dispatchers.IO) {
            database.getSources(itemId).map { it.toKanapSource(database) }
        }

    override suspend fun markAsPlayed(itemId: UUID) {
        withContext(Dispatchers.IO) {
            database.setPlayed(getUserId(), itemId, true)
            database.setPlaybackPositionTicks(itemId, getUserId(), 0)
            database.setUserDataToBeSynced(getUserId(), itemId, true)
        }
    }

    override suspend fun sendOrSyncLater(itemId: UUID, block: suspend ApiClient.() -> Unit) =
        database.setUserDataToBeSynced(getUserId(), itemId, true)
}
