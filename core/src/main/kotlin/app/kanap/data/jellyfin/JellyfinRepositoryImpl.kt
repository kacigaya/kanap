package app.kanap.data.jellyfin

import android.content.Context
import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.PagingData
import app.kanap.data.AppPreferences
import app.kanap.data.database.ServerDatabaseDao
import app.kanap.data.database.toKanapSource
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
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import org.jellyfin.sdk.api.client.ApiClient
import org.jellyfin.sdk.api.client.Response
import org.jellyfin.sdk.api.client.extensions.libraryApi
import org.jellyfin.sdk.api.client.extensions.mediaInfoApi
import org.jellyfin.sdk.api.client.extensions.mediaSegmentApi
import org.jellyfin.sdk.api.client.extensions.sessionApi
import org.jellyfin.sdk.api.client.extensions.showApi
import org.jellyfin.sdk.api.client.extensions.suggestionApi
import org.jellyfin.sdk.api.client.extensions.trickPlayApi
import org.jellyfin.sdk.api.client.extensions.userViewApi
import org.jellyfin.sdk.api.client.extensions.videoApi
import org.jellyfin.sdk.model.api.BaseItemDto
import org.jellyfin.sdk.model.api.BaseItemDtoQueryResult
import org.jellyfin.sdk.model.api.BaseItemKind
import org.jellyfin.sdk.model.api.DeviceProfile
import org.jellyfin.sdk.model.api.ItemFields
import org.jellyfin.sdk.model.api.ItemFilter
import org.jellyfin.sdk.model.api.ItemSortBy
import org.jellyfin.sdk.model.api.PlayMethod
import org.jellyfin.sdk.model.api.PlaybackInfoDto
import org.jellyfin.sdk.model.api.PlaybackOrder
import org.jellyfin.sdk.model.api.PlaybackStartInfo
import org.jellyfin.sdk.model.api.RepeatMode
import org.jellyfin.sdk.model.api.SortOrder as ItemSortOrder
import org.jellyfin.sdk.model.api.SubtitleDeliveryMethod
import org.jellyfin.sdk.model.api.SubtitleProfile
import timber.log.Timber

class JellyfinRepositoryImpl(
    context: Context,
    jellyfinApi: JellyfinApi,
    database: ServerDatabaseDao,
    appPreferences: AppPreferences,
) : JellyfinRepository(context, jellyfinApi, database, appPreferences) {
    private val api = jellyfinApi.api

    override suspend fun getUserViews(): List<BaseItemDto> =
        withContext(Dispatchers.IO) { api.userViewApi.getUserViews(getUserId()).content.items }

    override suspend fun getEpisode(itemId: UUID): KanapEpisode =
        loadItem(itemId) { it.toKanapEpisode(this, database)!! }

    override suspend fun getMovie(itemId: UUID): KanapMovie =
        loadItem(itemId) { it.toKanapMovie(this, database) }

    override suspend fun getShow(itemId: UUID): KanapShow =
        loadItem(itemId) { it.toKanapShow(this) }

    override suspend fun getSeason(itemId: UUID): KanapSeason =
        loadItem(itemId) { it.toKanapSeason(this) }

    override suspend fun getItem(itemId: UUID): KanapItem? =
        loadItem(itemId) { it.toKanapItem(this) }

    override suspend fun getPerson(personId: UUID): KanapPerson =
        loadItem(personId) { it.toKanapPerson(this) }

    private suspend fun <T> loadItem(itemId: UUID, transform: suspend (BaseItemDto) -> T): T =
        withContext(Dispatchers.IO) {
            transform(api.libraryApi.getItem(itemId, getUserId()).content)
        }

    override suspend fun getLibraries(): List<KanapCollection> =
        withContext(Dispatchers.IO) {
            api.libraryApi.getItems(getUserId()).content.items.mapNotNull {
                it.toKanapCollection(this@JellyfinRepositoryImpl)
            }
        }

    override suspend fun getItems(
        parentId: UUID?,
        includeTypes: List<BaseItemKind>?,
        recursive: Boolean,
        sortBy: SortBy,
        sortOrder: SortOrder,
        startIndex: Int?,
        limit: Int?,
    ): List<KanapItem> = queryItems {
        api.libraryApi.getItems(
            getUserId(),
            parentId = parentId,
            includeItemTypes = includeTypes,
            recursive = recursive,
            sortBy = listOf(ItemSortBy.fromName(sortBy.sortString)),
            sortOrder = listOf(ItemSortOrder.fromName(sortOrder.sortString)),
            startIndex = startIndex,
            limit = limit,
        )
    }

    override suspend fun getItemsPaging(
        parentId: UUID?,
        includeTypes: List<BaseItemKind>?,
        recursive: Boolean,
        sortBy: SortBy,
        sortOrder: SortOrder,
    ): Flow<PagingData<KanapItem>> =
        Pager(
                config = PagingConfig(pageSize = 10, enablePlaceholders = false),
                pagingSourceFactory = {
                    ItemsPagingSource(this, parentId, includeTypes, recursive, sortBy, sortOrder)
                },
            )
            .flow

    override suspend fun getPersonItems(
        personIds: List<UUID>,
        includeTypes: List<BaseItemKind>?,
        recursive: Boolean,
    ): List<KanapItem> = queryItems {
        api.libraryApi.getItems(
            getUserId(),
            personIds = personIds,
            includeItemTypes = includeTypes,
            recursive = recursive,
        )
    }

    override suspend fun getFavoriteItems(): List<KanapItem> = queryItems {
        api.libraryApi.getItems(
            getUserId(),
            filters = listOf(ItemFilter.IS_FAVORITE),
            includeItemTypes =
                listOf(BaseItemKind.MOVIE, BaseItemKind.SERIES, BaseItemKind.EPISODE),
            recursive = true,
        )
    }

    override suspend fun getSearchItems(query: String): List<KanapItem> = queryItems {
        api.libraryApi.getItems(
            getUserId(),
            searchTerm = query,
            includeItemTypes = listOf(BaseItemKind.MOVIE, BaseItemKind.SERIES),
            recursive = true,
        )
    }

    override suspend fun getSuggestions(): List<KanapItem> = queryItems {
        api.suggestionApi.getSuggestions(
            getUserId(),
            limit = 6,
            type = listOf(BaseItemKind.MOVIE, BaseItemKind.SERIES),
        )
    }

    override suspend fun getResumeItems(): List<KanapItem> = queryItems {
        api.libraryApi.getResumeItems(
            getUserId(),
            limit = 12,
            includeItemTypes = listOf(BaseItemKind.MOVIE, BaseItemKind.EPISODE),
        )
    }

    private suspend fun queryItems(
        query: suspend () -> Response<BaseItemDtoQueryResult>,
    ): List<KanapItem> =
        withContext(Dispatchers.IO) {
            query().content.items.mapNotNull {
                it.toKanapItem(this@JellyfinRepositoryImpl, database)
            }
        }

    override suspend fun getLatestMedia(parentId: UUID): List<KanapItem> =
        withContext(Dispatchers.IO) {
            api.libraryApi
                .getLatestMedia(getUserId(), parentId = parentId, limit = 16)
                .content
                .mapNotNull { it.toKanapItem(this@JellyfinRepositoryImpl, database) }
        }

    override suspend fun getSeasons(seriesId: UUID): List<KanapSeason> =
        withContext(Dispatchers.IO) {
            api.showApi.getSeasons(seriesId, getUserId()).content.items.map {
                it.toKanapSeason(this@JellyfinRepositoryImpl)
            }
        }

    override suspend fun getNextUp(seriesId: UUID?): List<KanapEpisode> =
        withContext(Dispatchers.IO) {
            api.showApi
                .getNextUp(getUserId(), limit = 24, seriesId = seriesId, enableResumable = false)
                .content
                .items
                .mapNotNull { it.toKanapEpisode(this@JellyfinRepositoryImpl) }
        }

    override suspend fun getEpisodes(
        seriesId: UUID,
        seasonId: UUID,
        fields: List<ItemFields>?,
    ): List<KanapEpisode> =
        withContext(Dispatchers.IO) {
            api.showApi
                .getEpisodes(seriesId, getUserId(), seasonId = seasonId, fields = fields)
                .content
                .items
                .mapNotNull { it.toKanapEpisode(this@JellyfinRepositoryImpl, database) }
        }

    override suspend fun getMediaSources(itemId: UUID, includePath: Boolean): List<KanapSource> =
        withContext(Dispatchers.IO) {
            val remoteSources =
                api.mediaInfoApi
                    .getPostedPlaybackInfo(
                        itemId,
                        PlaybackInfoDto(
                            userId = getUserId(),
                            deviceProfile =
                                DeviceProfile(
                                    name = "Direct play all",
                                    maxStaticBitrate = 1_000_000_000,
                                    maxStreamingBitrate = 1_000_000_000,
                                    codecProfiles = emptyList(),
                                    containerProfiles = emptyList(),
                                    directPlayProfiles = emptyList(),
                                    transcodingProfiles = emptyList(),
                                    subtitleProfiles =
                                        listOf(
                                            SubtitleProfile("srt", SubtitleDeliveryMethod.EXTERNAL),
                                            SubtitleProfile("ass", SubtitleDeliveryMethod.EXTERNAL),
                                        ),
                                ),
                            maxStreamingBitrate = 1_000_000_000,
                        ),
                    )
                    .content
                    .mediaSources
                    .map { it.toKanapSource(this@JellyfinRepositoryImpl, itemId, includePath) }
            remoteSources + database.getSources(itemId).map { it.toKanapSource(database) }
        }

    override suspend fun getStreamUrl(itemId: UUID, mediaSourceId: String): String =
        withContext(Dispatchers.IO) {
            try {
                api.videoApi.getVideoStreamUrl(
                    itemId,
                    static = true,
                    mediaSourceId = mediaSourceId,
                )
            } catch (e: Exception) {
                Timber.e(e)
                ""
            }
        }

    override suspend fun getSegments(itemId: UUID): List<KanapSegment> =
        super.getSegments(itemId).ifEmpty {
            withContext(Dispatchers.IO) {
                try {
                    api.mediaSegmentApi.getItemSegments(itemId).content.items.map {
                        it.toKanapSegment()
                    }
                } catch (e: Exception) {
                    Timber.e(e)
                    emptyList()
                }
            }
        }

    override suspend fun getTrickplayData(itemId: UUID, width: Int, index: Int): ByteArray? =
        super.getTrickplayData(itemId, width, index)
            ?: withContext(Dispatchers.IO) {
                try {
                    api.trickPlayApi.getTrickplayTileImage(itemId, width, index).content
                } catch (_: Exception) {
                    null
                }
            }

    override suspend fun postPlaybackStart(itemId: UUID) {
        Timber.d("Sending start $itemId")
        withContext(Dispatchers.IO) {
            api.sessionApi.reportPlaybackStart(
                PlaybackStartInfo(
                    itemId = itemId,
                    canSeek = true,
                    isPaused = false,
                    isMuted = false,
                    playMethod = PlayMethod.DIRECT_PLAY,
                    repeatMode = RepeatMode.REPEAT_NONE,
                    playbackOrder = PlaybackOrder.DEFAULT,
                ),
            )
        }
    }

    override suspend fun sendOrSyncLater(itemId: UUID, block: suspend ApiClient.() -> Unit) {
        try {
            api.block()
        } catch (_: Exception) {
            database.setUserDataToBeSynced(getUserId(), itemId, true)
        }
    }

    override fun getBaseUrl() = api.baseUrl.orEmpty()
}
