package app.kanap.data

import android.net.Uri
import java.time.LocalDateTime
import java.util.UUID
import org.jellyfin.sdk.model.DateTime
import org.jellyfin.sdk.model.api.BaseItemDto
import org.jellyfin.sdk.model.api.BaseItemKind
import org.jellyfin.sdk.model.api.BaseItemPerson
import org.jellyfin.sdk.model.api.ImageType
import org.jellyfin.sdk.model.api.LocationType
import org.jellyfin.sdk.model.api.PersonKind
import org.jellyfin.sdk.model.api.PlayAccess

interface KanapItem {
    val id: UUID
    val name: String
    val originalTitle: String?
    val overview: String
    val played: Boolean
    val favorite: Boolean
    val canPlay: Boolean
    val canDownload: Boolean
    val sources: List<KanapSource>
    val runtimeTicks: Long
    val playbackPositionTicks: Long
    val unplayedItemCount: Int?
    val images: KanapImages
    val chapters: List<KanapChapter>
}

suspend fun BaseItemDto.toKanapItem(
    jellyfinRepository: JellyfinRepository,
    serverDatabase: ServerDatabaseDao? = null,
): KanapItem? {
    return when (type) {
        BaseItemKind.MOVIE -> toKanapMovie(jellyfinRepository, serverDatabase)
        BaseItemKind.EPISODE -> toKanapEpisode(jellyfinRepository)
        BaseItemKind.SEASON -> toKanapSeason(jellyfinRepository)
        BaseItemKind.SERIES -> toKanapShow(jellyfinRepository)
        BaseItemKind.BOX_SET -> toKanapBoxSet(jellyfinRepository)
        BaseItemKind.FOLDER -> toKanapFolder(jellyfinRepository)
        else -> null
    }
}

fun KanapItem.isDownloading(): Boolean {
    return sources.filter { it.type == KanapSourceType.LOCAL }.any { it.path.endsWith(".download") }
}

fun KanapItem.isDownloaded(): Boolean {
    return sources
        .filter { it.type == KanapSourceType.LOCAL }
        .any { !it.path.endsWith(".download") }
}

data class KanapMovie(
    override val id: UUID,
    override val name: String,
    override val originalTitle: String?,
    override val overview: String,
    override val sources: List<KanapSource>,
    override val played: Boolean,
    override val favorite: Boolean,
    override val canPlay: Boolean,
    override val canDownload: Boolean,
    override val runtimeTicks: Long,
    override val playbackPositionTicks: Long,
    val premiereDate: LocalDateTime?,
    val people: List<KanapItemPerson>,
    val genres: List<String>,
    val communityRating: Float?,
    val officialRating: String?,
    val status: String,
    val productionYear: Int?,
    val endDate: LocalDateTime?,
    val trailer: String?,
    override val unplayedItemCount: Int? = null,
    override val images: KanapImages,
    override val chapters: List<KanapChapter>,
    override val trickplayInfo: Map<String, KanapTrickplayInfo>?,
) : KanapItem, KanapSources

suspend fun BaseItemDto.toKanapMovie(
    jellyfinRepository: JellyfinRepository,
    serverDatabase: ServerDatabaseDao? = null,
): KanapMovie {
    val sources = mutableListOf<KanapSource>()
    sources.addAll(mediaSources?.map { it.toKanapSource(jellyfinRepository, id) } ?: emptyList())
    if (serverDatabase != null) {
        sources.addAll(serverDatabase.getSources(id).map { it.toKanapSource(serverDatabase) })
    }
    return KanapMovie(
        id = id,
        name = name.orEmpty(),
        originalTitle = originalTitle,
        overview = overview.orEmpty(),
        sources = sources,
        played = userData?.played == true,
        favorite = userData?.isFavorite == true,
        canPlay = playAccess != PlayAccess.NONE,
        canDownload = canDownload == true,
        runtimeTicks = runTimeTicks ?: 0,
        playbackPositionTicks = userData?.playbackPositionTicks ?: 0,
        premiereDate = premiereDate,
        communityRating = communityRating,
        genres = genres ?: emptyList(),
        people = people?.map { it.toKanapPerson(jellyfinRepository) } ?: emptyList(),
        officialRating = officialRating,
        status = status ?: "Ended",
        productionYear = productionYear,
        endDate = endDate,
        trailer = remoteTrailers?.getOrNull(0)?.url,
        images = toKanapImages(jellyfinRepository),
        chapters = toKanapChapters(),
        trickplayInfo =
            trickplay
                ?.mapNotNull { (width, info) ->
                    info?.get(info.keys.max())?.toKanapTrickplayInfo()?.let { width to it }
                }
                ?.toMap(),
    )
}

suspend fun KanapMovieDto.toKanapMovie(
    database: ServerDatabaseDao,
    userId: UUID,
): KanapMovie {
    val userData = database.getUserDataOrCreateNew(id, userId)
    val sources = database.getSources(id).map { it.toKanapSource(database) }
    val trickplayInfos = mutableMapOf<String, KanapTrickplayInfo>()
    for (source in sources) {
        database.getTrickplayInfo(source.id)?.toKanapTrickplayInfo()?.let {
            trickplayInfos[source.id] = it
        }
    }
    return KanapMovie(
        id = id,
        name = name,
        originalTitle = originalTitle,
        overview = overview,
        played = userData.played,
        favorite = userData.favorite,
        runtimeTicks = runtimeTicks,
        playbackPositionTicks = userData.playbackPositionTicks,
        premiereDate = premiereDate,
        genres = emptyList(),
        people = emptyList(),
        communityRating = communityRating,
        officialRating = officialRating,
        status = status,
        productionYear = productionYear,
        endDate = endDate,
        canDownload = false,
        canPlay = true,
        sources = database.getSources(id).map { it.toKanapSource(database) },
        trailer = null,
        images = toLocalKanapImages(itemId = id),
        chapters = chapters ?: emptyList(),
        trickplayInfo = trickplayInfos,
    )
}

data class KanapShow(
    override val id: UUID,
    override val name: String,
    override val originalTitle: String?,
    override val overview: String,
    override val sources: List<KanapSource>,
    val seasons: List<KanapSeason>,
    override val played: Boolean,
    override val favorite: Boolean,
    override val canPlay: Boolean,
    override val canDownload: Boolean,
    override val playbackPositionTicks: Long = 0L,
    override val unplayedItemCount: Int?,
    val genres: List<String>,
    val people: List<KanapItemPerson>,
    override val runtimeTicks: Long,
    val communityRating: Float?,
    val officialRating: String?,
    val status: String,
    val productionYear: Int?,
    val endDate: DateTime?,
    val trailer: String?,
    override val images: KanapImages,
    override val chapters: List<KanapChapter> = emptyList(),
) : KanapItem

fun BaseItemDto.toKanapShow(jellyfinRepository: JellyfinRepository): KanapShow {
    return KanapShow(
        id = id,
        name = name.orEmpty(),
        originalTitle = originalTitle,
        overview = overview.orEmpty(),
        played = userData?.played == true,
        favorite = userData?.isFavorite == true,
        canPlay = playAccess != PlayAccess.NONE,
        canDownload = canDownload == true,
        unplayedItemCount = userData?.unplayedItemCount,
        sources = emptyList(),
        seasons = emptyList(),
        genres = genres ?: emptyList(),
        people = people?.map { it.toKanapPerson(jellyfinRepository) } ?: emptyList(),
        runtimeTicks = runTimeTicks ?: 0,
        communityRating = communityRating,
        officialRating = officialRating,
        status = status ?: "Ended",
        productionYear = productionYear,
        endDate = endDate,
        trailer = remoteTrailers?.getOrNull(0)?.url,
        images = toKanapImages(jellyfinRepository),
    )
}

suspend fun KanapShowDto.toKanapShow(
    database: ServerDatabaseDao,
    userId: UUID,
): KanapShow {
    val userData = database.getUserDataOrCreateNew(id, userId)
    return KanapShow(
        id = id,
        name = name,
        originalTitle = originalTitle,
        overview = overview,
        played = userData.played,
        favorite = userData.favorite,
        canPlay = true,
        canDownload = false,
        unplayedItemCount = null,
        sources = emptyList(),
        seasons = emptyList(),
        genres = emptyList(),
        people = emptyList(),
        runtimeTicks = runtimeTicks,
        communityRating = communityRating,
        officialRating = officialRating,
        status = status,
        productionYear = productionYear,
        endDate = endDate,
        trailer = null,
        images = toLocalKanapImages(itemId = id),
    )
}

data class KanapSeason(
    override val id: UUID,
    override val name: String,
    val seriesId: UUID,
    val seriesName: String,
    override val originalTitle: String?,
    override val overview: String,
    override val sources: List<KanapSource>,
    val indexNumber: Int,
    val episodes: Collection<KanapEpisode>,
    override val played: Boolean,
    override val favorite: Boolean,
    override val canPlay: Boolean,
    override val canDownload: Boolean,
    override val runtimeTicks: Long = 0L,
    override val playbackPositionTicks: Long = 0L,
    override val unplayedItemCount: Int?,
    override val images: KanapImages,
    override val chapters: List<KanapChapter> = emptyList(),
) : KanapItem

fun BaseItemDto.toKanapSeason(jellyfinRepository: JellyfinRepository): KanapSeason {
    return KanapSeason(
        id = id,
        name = name.orEmpty(),
        originalTitle = originalTitle,
        overview = overview.orEmpty(),
        played = userData?.played == true,
        favorite = userData?.isFavorite == true,
        canPlay = playAccess != PlayAccess.NONE,
        canDownload = canDownload == true,
        unplayedItemCount = userData?.unplayedItemCount,
        indexNumber = indexNumber ?: 0,
        sources = emptyList(),
        episodes = emptyList(),
        seriesId = seriesId!!,
        seriesName = seriesName.orEmpty(),
        images = toKanapImages(jellyfinRepository),
    )
}

suspend fun KanapSeasonDto.toKanapSeason(
    database: ServerDatabaseDao,
    userId: UUID,
): KanapSeason {
    val userData = database.getUserDataOrCreateNew(id, userId)
    return KanapSeason(
        id = id,
        name = name,
        originalTitle = null,
        overview = overview,
        played = userData.played,
        favorite = userData.favorite,
        canPlay = true,
        canDownload = false,
        unplayedItemCount = null,
        indexNumber = indexNumber,
        sources = emptyList(),
        episodes = emptyList(),
        seriesId = seriesId,
        seriesName = seriesName,
        images = toLocalKanapImages(itemId = id),
    )
}

data class KanapEpisode(
    override val id: UUID,
    override val name: String,
    override val originalTitle: String?,
    override val overview: String,
    val indexNumber: Int,
    val indexNumberEnd: Int?,
    val parentIndexNumber: Int,
    override val sources: List<KanapSource>,
    override val played: Boolean,
    override val favorite: Boolean,
    override val canPlay: Boolean,
    override val canDownload: Boolean,
    override val runtimeTicks: Long,
    override val playbackPositionTicks: Long,
    val premiereDate: DateTime?,
    val seriesId: UUID,
    val seriesName: String,
    val seasonId: UUID,
    val seasonName: String?,
    val communityRating: Float?,
    val people: List<KanapItemPerson>,
    override val unplayedItemCount: Int? = null,
    val missing: Boolean = false,
    override val images: KanapImages,
    override val chapters: List<KanapChapter>,
    override val trickplayInfo: Map<String, KanapTrickplayInfo>?,
) : KanapItem, KanapSources

suspend fun BaseItemDto.toKanapEpisode(
    jellyfinRepository: JellyfinRepository,
    database: ServerDatabaseDao? = null,
): KanapEpisode? {
    val sources = mutableListOf<KanapSource>()
    sources.addAll(mediaSources?.map { it.toKanapSource(jellyfinRepository, id) } ?: emptyList())
    if (database != null) {
        sources.addAll(database.getSources(id).map { it.toKanapSource(database) })
    }
    return try {
        KanapEpisode(
            id = id,
            name = name.orEmpty(),
            originalTitle = originalTitle,
            overview = overview.orEmpty(),
            indexNumber = indexNumber ?: 0,
            indexNumberEnd = indexNumberEnd,
            parentIndexNumber = parentIndexNumber ?: 0,
            sources = sources,
            played = userData?.played == true,
            favorite = userData?.isFavorite == true,
            canPlay = playAccess != PlayAccess.NONE,
            canDownload = canDownload == true,
            runtimeTicks = runTimeTicks ?: 0,
            playbackPositionTicks = userData?.playbackPositionTicks ?: 0L,
            premiereDate = premiereDate,
            seriesId = seriesId!!,
            seriesName = seriesName.orEmpty(),
            seasonId = seasonId!!,
            seasonName = seasonName,
            communityRating = communityRating,
            people = people?.map { it.toKanapPerson(jellyfinRepository) } ?: emptyList(),
            missing = locationType == LocationType.VIRTUAL,
            images = toKanapImages(jellyfinRepository),
            chapters = toKanapChapters(),
            trickplayInfo =
                trickplay
                    ?.mapNotNull { (width, info) ->
                        info?.get(info.keys.max())?.toKanapTrickplayInfo()?.let { width to it }
                    }
                    ?.toMap(),
        )
    } catch (_: NullPointerException) {
        null
    }
}

suspend fun KanapEpisodeDto.toKanapEpisode(
    database: ServerDatabaseDao,
    userId: UUID,
): KanapEpisode {
    val userData = database.getUserDataOrCreateNew(id, userId)
    val sources = database.getSources(id).map { it.toKanapSource(database) }
    val trickplayInfos = mutableMapOf<String, KanapTrickplayInfo>()
    for (source in sources) {
        database.getTrickplayInfo(source.id)?.toKanapTrickplayInfo()?.let {
            trickplayInfos[source.id] = it
        }
    }
    return KanapEpisode(
        id = id,
        name = name,
        originalTitle = "",
        overview = overview,
        indexNumber = indexNumber,
        indexNumberEnd = indexNumberEnd,
        parentIndexNumber = parentIndexNumber,
        sources = sources,
        played = userData.played,
        favorite = userData.favorite,
        canPlay = true,
        canDownload = false,
        runtimeTicks = runtimeTicks,
        playbackPositionTicks = userData.playbackPositionTicks,
        premiereDate = premiereDate,
        seriesId = seriesId,
        seriesName = seriesName,
        seasonId = seasonId,
        seasonName = null,
        communityRating = communityRating,
        people = emptyList(),
        images = toLocalKanapImages(itemId = id),
        chapters = chapters ?: emptyList(),
        trickplayInfo = trickplayInfos,
    )
}

data class KanapBoxSet(
    override val id: UUID,
    override val name: String,
    override val originalTitle: String? = null,
    override val overview: String = "",
    override val played: Boolean = false,
    override val favorite: Boolean = false,
    override val canPlay: Boolean = false,
    override val canDownload: Boolean = false,
    override val sources: List<KanapSource> = emptyList(),
    override val runtimeTicks: Long = 0L,
    override val playbackPositionTicks: Long = 0L,
    override val unplayedItemCount: Int? = null,
    override val images: KanapImages,
    override val chapters: List<KanapChapter> = emptyList(),
) : KanapItem

fun BaseItemDto.toKanapBoxSet(jellyfinRepository: JellyfinRepository): KanapBoxSet {
    return KanapBoxSet(
        id = id,
        name = name.orEmpty(),
        images = toKanapImages(jellyfinRepository),
    )
}

data class KanapCollection(
    override val id: UUID,
    override val name: String,
    override val originalTitle: String? = null,
    override val overview: String = "",
    override val played: Boolean = false,
    override val favorite: Boolean = false,
    override val canPlay: Boolean = false,
    override val canDownload: Boolean = false,
    override val sources: List<KanapSource> = emptyList(),
    override val runtimeTicks: Long = 0L,
    override val playbackPositionTicks: Long = 0L,
    override val unplayedItemCount: Int? = null,
    val type: CollectionType,
    override val images: KanapImages,
    override val chapters: List<KanapChapter> = emptyList(),
) : KanapItem

fun BaseItemDto.toKanapCollection(jellyfinRepository: JellyfinRepository): KanapCollection? {
    val type = CollectionType.fromString(collectionType?.serialName)

    if (type !in CollectionType.supported) {
        return null
    }

    return KanapCollection(
        id = id,
        name = name.orEmpty(),
        type = type,
        images = toKanapImages(jellyfinRepository),
    )
}

data class KanapFolder(
    override val id: UUID,
    override val name: String,
    override val originalTitle: String? = null,
    override val overview: String = "",
    override val played: Boolean,
    override val favorite: Boolean,
    override val canPlay: Boolean = false,
    override val canDownload: Boolean = false,
    override val sources: List<KanapSource> = emptyList(),
    override val runtimeTicks: Long = 0L,
    override val playbackPositionTicks: Long = 0L,
    override val unplayedItemCount: Int?,
    override val images: KanapImages,
    override val chapters: List<KanapChapter> = emptyList(),
) : KanapItem

fun BaseItemDto.toKanapFolder(jellyfinRepository: JellyfinRepository): KanapFolder {
    return KanapFolder(
        id = id,
        name = name.orEmpty(),
        played = userData?.played == true,
        favorite = userData?.isFavorite == true,
        unplayedItemCount = userData?.unplayedItemCount,
        images = toKanapImages(jellyfinRepository),
    )
}

enum class CollectionType(val type: String) {
    Movies("movies"),
    TvShows("tvshows"),
    HomeVideos("homevideos"),
    Music("music"),
    Playlists("playlists"),
    Books("books"),
    LiveTv("livetv"),
    BoxSets("boxsets"),
    Mixed("null"),
    Folders("folders"),
    Unknown("unknown");

    companion object {
        val defaultValue = Unknown

        val supported = listOf(Movies, TvShows, BoxSets, Mixed, Folders)

        fun fromString(string: String?): CollectionType {
            if (
                string == null
            ) { // TODO jellyfin returns null as the collectiontype for mixed libraries. This is
                //  obviously wrong, but probably an upstream issue. Should be fixed whenever
                //  upstream fixes this
                return Mixed
            }

            return try {
                entries.first { it.type == string }
            } catch (e: NoSuchElementException) {
                defaultValue
            }
        }
    }
}

data class KanapPerson(
    val id: UUID,
    val name: String,
    val overview: String,
    val images: KanapImages,
)

fun BaseItemDto.toKanapPerson(repository: JellyfinRepository): KanapPerson {
    return KanapPerson(
        id = id,
        name = name.orEmpty(),
        overview = overview.orEmpty(),
        images = toKanapImages(repository),
    )
}

data class KanapItemPersonImage(val uri: Uri?, val blurHash: String?)

fun BaseItemPerson.toKanapImage(repository: JellyfinRepository): KanapItemPersonImage {
    val baseUrl = Uri.parse(repository.getBaseUrl())
    return KanapItemPersonImage(
        uri =
            primaryImageTag?.let { tag ->
                baseUrl
                    .buildUpon()
                    .appendEncodedPath("items/$id/Images/${ImageType.PRIMARY}")
                    .appendQueryParameter("tag", tag)
                    .build()
            },
        blurHash = imageBlurHashes?.get(ImageType.PRIMARY)?.get(primaryImageTag),
    )
}

data class KanapItemPerson(
    val id: UUID,
    val name: String,
    val type: PersonKind,
    val role: String,
    val image: KanapItemPersonImage,
)

fun BaseItemPerson.toKanapPerson(repository: JellyfinRepository): KanapItemPerson {
    return KanapItemPerson(
        id = id,
        name = name.orEmpty(),
        type = type,
        role = role.orEmpty(),
        image = toKanapImage(repository),
    )
}

data class KanapImages(
    val primary: Uri? = null,
    val backdrop: Uri? = null,
    val logo: Uri? = null,
    val showPrimary: Uri? = null,
    val showBackdrop: Uri? = null,
    val showLogo: Uri? = null,
)

fun JellyfinRepository.logoUri(itemId: UUID): Uri =
    Uri.parse(getBaseUrl())
        .buildUpon()
        .appendEncodedPath("items/$itemId/Images/${ImageType.LOGO}")
        .build()

fun BaseItemDto.toKanapImages(jellyfinRepository: JellyfinRepository): KanapImages {
    val baseUrl = Uri.parse(jellyfinRepository.getBaseUrl())
    val primary =
        imageTags?.get(ImageType.PRIMARY)?.let { tag ->
            baseUrl
                .buildUpon()
                .appendEncodedPath("items/$id/Images/${ImageType.PRIMARY}")
                .appendQueryParameter("tag", tag)
                .build()
        }
    val backdrop =
        backdropImageTags?.firstOrNull()?.let { tag ->
            baseUrl
                .buildUpon()
                .appendEncodedPath("items/$id/Images/${ImageType.BACKDROP}/0")
                .appendQueryParameter("tag", tag)
                .build()
        }
    val logo =
        imageTags?.get(ImageType.LOGO)?.let { tag ->
            baseUrl
                .buildUpon()
                .appendEncodedPath("items/$id/Images/${ImageType.LOGO}")
                .appendQueryParameter("tag", tag)
                .build()
        }
    val showPrimary = seriesPrimaryImageTag?.let { tag ->
        baseUrl
            .buildUpon()
            .appendEncodedPath("items/$seriesId/Images/${ImageType.PRIMARY}")
            .appendQueryParameter("tag", tag)
            .build()
    }
    val showBackdrop = seriesPrimaryImageTag?.let { tag ->
        baseUrl
            .buildUpon()
            .appendEncodedPath("items/$seriesId/Images/${ImageType.BACKDROP}/0")
            .appendQueryParameter("tag", tag)
            .build()
    }
    val showLogo = seriesPrimaryImageTag?.let { tag ->
        baseUrl
            .buildUpon()
            .appendEncodedPath("items/$seriesId/Images/${ImageType.LOGO}")
            .appendQueryParameter("tag", tag)
            .build()
    }

    return KanapImages(
        primary = primary,
        backdrop = backdrop,
        logo = logo,
        showPrimary = showPrimary,
        showBackdrop = showBackdrop,
        showLogo = showLogo,
    )
}

fun KanapMovieDto.toLocalKanapImages(itemId: UUID): KanapImages {
    return KanapImages(
        primary = Uri.Builder().appendEncodedPath("images/$itemId/primary").build(),
        backdrop = Uri.Builder().appendEncodedPath("images/$itemId/backdrop").build(),
    )
}

fun KanapShowDto.toLocalKanapImages(itemId: UUID): KanapImages {
    return KanapImages(
        primary = Uri.Builder().appendEncodedPath("images/$itemId/primary").build(),
        backdrop = Uri.Builder().appendEncodedPath("images/$itemId/backdrop").build(),
    )
}

fun KanapSeasonDto.toLocalKanapImages(itemId: UUID): KanapImages {
    return KanapImages(
        primary = Uri.Builder().appendEncodedPath("images/$itemId/primary").build(),
        backdrop = Uri.Builder().appendEncodedPath("images/$itemId/backdrop").build(),
        showPrimary = Uri.Builder().appendEncodedPath("images/$seriesId/primary").build(),
        showBackdrop = Uri.Builder().appendEncodedPath("images/$seriesId/backdrop").build(),
    )
}

fun KanapEpisodeDto.toLocalKanapImages(itemId: UUID): KanapImages {
    return KanapImages(
        primary = Uri.Builder().appendEncodedPath("images/$itemId/primary").build(),
        backdrop = Uri.Builder().appendEncodedPath("images/$itemId/backdrop").build(),
        showPrimary = Uri.Builder().appendEncodedPath("images/$seriesId/primary").build(),
        showBackdrop = Uri.Builder().appendEncodedPath("images/$seriesId/backdrop").build(),
    )
}
