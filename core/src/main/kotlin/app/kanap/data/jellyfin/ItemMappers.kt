package app.kanap.data.jellyfin

import android.net.Uri
import app.kanap.data.database.ServerDatabaseDao
import app.kanap.data.database.toKanapSource
import app.kanap.data.model.CollectionType
import app.kanap.data.model.KanapBoxSet
import app.kanap.data.model.KanapCollection
import app.kanap.data.model.KanapEpisode
import app.kanap.data.model.KanapFolder
import app.kanap.data.model.KanapImages
import app.kanap.data.model.KanapItem
import app.kanap.data.model.KanapItemPerson
import app.kanap.data.model.KanapItemPersonImage
import app.kanap.data.model.KanapMovie
import app.kanap.data.model.KanapPerson
import app.kanap.data.model.KanapSeason
import app.kanap.data.model.KanapShow
import app.kanap.data.model.KanapSource
import java.util.UUID
import org.jellyfin.sdk.model.api.BaseItemDto
import org.jellyfin.sdk.model.api.BaseItemKind
import org.jellyfin.sdk.model.api.BaseItemPerson
import org.jellyfin.sdk.model.api.ImageType
import org.jellyfin.sdk.model.api.LocationType
import org.jellyfin.sdk.model.api.PlayAccess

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

fun BaseItemDto.toKanapBoxSet(jellyfinRepository: JellyfinRepository): KanapBoxSet {
    return KanapBoxSet(
        id = id,
        name = name.orEmpty(),
        images = toKanapImages(jellyfinRepository),
    )
}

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

fun BaseItemDto.toKanapPerson(repository: JellyfinRepository): KanapPerson {
    return KanapPerson(
        id = id,
        name = name.orEmpty(),
        overview = overview.orEmpty(),
        images = toKanapImages(repository),
    )
}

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

fun BaseItemPerson.toKanapPerson(repository: JellyfinRepository): KanapItemPerson {
    return KanapItemPerson(
        id = id,
        name = name.orEmpty(),
        type = type,
        role = role.orEmpty(),
        image = toKanapImage(repository),
    )
}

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
