package app.kanap.data.database

import android.net.Uri
import app.kanap.data.model.KanapEpisode
import app.kanap.data.model.KanapImages
import app.kanap.data.model.KanapMovie
import app.kanap.data.model.KanapSeason
import app.kanap.data.model.KanapShow
import app.kanap.data.model.KanapTrickplayInfo
import java.util.UUID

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
