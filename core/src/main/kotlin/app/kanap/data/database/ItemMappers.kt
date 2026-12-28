package app.kanap.data.database

import android.net.Uri
import app.kanap.data.model.KanapEpisode
import app.kanap.data.model.KanapImages
import app.kanap.data.model.KanapMovie
import app.kanap.data.model.KanapSeason
import app.kanap.data.model.KanapShow
import app.kanap.data.model.KanapSource
import app.kanap.data.model.KanapTrickplayInfo
import java.util.UUID

suspend fun KanapMovieDto.toKanapMovie(
    database: ServerDatabaseDao,
    userId: UUID,
): KanapMovie {
    val userData = database.getUserDataOrCreateNew(id, userId)
    val sources = database.getSources(id).map { it.toKanapSource(database) }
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
        sources = sources,
        trailer = null,
        images = localImages(id),
        chapters = chapters ?: emptyList(),
        trickplayInfo = database.getTrickplayInfos(sources),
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
        images = localImages(id),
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
        images = localImages(id, seriesId),
    )
}

suspend fun KanapEpisodeDto.toKanapEpisode(
    database: ServerDatabaseDao,
    userId: UUID,
): KanapEpisode {
    val userData = database.getUserDataOrCreateNew(id, userId)
    val sources = database.getSources(id).map { it.toKanapSource(database) }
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
        images = localImages(id, seriesId),
        chapters = chapters ?: emptyList(),
        trickplayInfo = database.getTrickplayInfos(sources),
    )
}

private suspend fun ServerDatabaseDao.getTrickplayInfos(
    sources: List<KanapSource>,
): Map<String, KanapTrickplayInfo> =
    sources
        .mapNotNull { source ->
            getTrickplayInfo(source.id)?.let { source.id to it.toKanapTrickplayInfo() }
        }
        .toMap()

private fun localImages(itemId: UUID, seriesId: UUID? = null) =
    KanapImages(
        primary = localImage(itemId, "primary"),
        backdrop = localImage(itemId, "backdrop"),
        showPrimary = seriesId?.let { localImage(it, "primary") },
        showBackdrop = seriesId?.let { localImage(it, "backdrop") },
    )

private fun localImage(itemId: UUID, name: String): Uri =
    Uri.Builder().appendEncodedPath("images/$itemId/$name").build()
