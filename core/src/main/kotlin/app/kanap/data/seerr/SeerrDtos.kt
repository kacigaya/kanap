package app.kanap.data.seerr

import kotlinx.serialization.Serializable
import org.jellyfin.sdk.model.serializer.toUUIDOrNull

@Serializable
internal data class SettingsDto(
    val mediaServerType: Int? = null,
    val enableSpecialEpisodes: Boolean = false,
)

@Serializable internal data class ErrorDto(val message: String? = null, val error: String? = null)

@Serializable internal data class UserDto(val id: Int)

@Serializable
internal data class SearchDto(
    val page: Int = 1,
    val totalPages: Int = 1,
    val results: List<MediaDto> = emptyList(),
)

@Serializable
internal data class MediaDto(
    val id: Int,
    val mediaType: String? = null,
    val title: String? = null,
    val name: String? = null,
    val overview: String? = null,
    val posterPath: String? = null,
    val backdropPath: String? = null,
    val releaseDate: String? = null,
    val firstAirDate: String? = null,
    val seasons: List<SeasonDto> = emptyList(),
    val mediaInfo: MediaInfoDto? = null,
)

@Serializable internal data class SeasonDto(val seasonNumber: Int, val name: String? = null)

@Serializable
internal data class MediaInfoDto(
    val tmdbId: Int = 0,
    val status: Int = 1,
    val status4k: Int = 1,
    val jellyfinMediaId: String? = null,
    val seasons: List<SeasonInfoDto> = emptyList(),
    val requests: List<RequestDto> = emptyList(),
)

@Serializable
internal data class SeasonInfoDto(
    val seasonNumber: Int,
    val status: Int = 1,
    val status4k: Int = 1,
)

@Serializable internal data class RequestsDto(val results: List<RequestDto> = emptyList())

@Serializable
internal data class RequestDto(
    val id: Int,
    val type: String? = null,
    val status: Int = 1,
    val is4k: Boolean = false,
    val media: MediaInfoDto? = null,
    val seasons: List<SeasonInfoDto> = emptyList(),
)

private const val REQUEST_PENDING = 1
private const val REQUEST_DECLINED = 3
private const val REQUEST_FAILED = 4
private const val REQUEST_COMPLETED = 5

internal fun mediaStatus(status: Int?): SeerrStatus =
    when (status) {
        2 -> SeerrStatus.PENDING
        3 -> SeerrStatus.PROCESSING
        4 -> SeerrStatus.PARTIALLY_AVAILABLE
        5 -> SeerrStatus.AVAILABLE
        6 -> SeerrStatus.BLOCKLISTED
        7 -> SeerrStatus.DELETED
        else -> SeerrStatus.NONE
    }

internal fun MediaDto.toMedia(address: String, defaultType: SeerrMediaType? = null): SeerrMedia? {
    val path = mediaType ?: defaultType?.path
    val type = SeerrMediaType.entries.find { it.path == path } ?: return null
    return SeerrMedia(
        id = id,
        type = type,
        title = title ?: name ?: return null,
        year = (releaseDate ?: firstAirDate)?.take(4)?.ifEmpty { null },
        overview = overview?.ifBlank { null },
        posterUrl = imageUrl(address, posterPath, POSTER_WIDTH),
        status = mediaStatus(mediaInfo?.status),
        backdropUrl = imageUrl(address, backdropPath, BACKDROP_WIDTH),
        jellyfinId = mediaInfo?.jellyfinMediaId?.toUUIDOrNull(),
    )
}

internal fun MediaDto.toSeasons(includeSpecials: Boolean): List<SeerrSeason> =
    seasons
        .filter { includeSpecials || it.seasonNumber > 0 }
        .map { SeerrSeason(it.seasonNumber, it.name, seasonStatus(it.seasonNumber)) }

private fun MediaDto.seasonStatus(number: Int): SeerrStatus {
    val status = mediaStatus(mediaInfo?.seasons?.find { it.seasonNumber == number }?.status)
    if (!status.canRequest) return status
    val request =
        mediaInfo?.requests?.find { request ->
            !request.is4k &&
                request.status != REQUEST_DECLINED &&
                request.status != REQUEST_COMPLETED &&
                request.seasons.any { it.seasonNumber == number }
        }
    return request?.displayStatus(mediaInfo) ?: status
}

internal fun RequestDto.toRequest(address: String, details: MediaDto?): SeerrRequest? {
    val mediaType = SeerrMediaType.entries.find { it.path == type } ?: return null
    return SeerrRequest(
        id = id,
        type = mediaType,
        title = details?.title ?: details?.name,
        posterUrl = imageUrl(address, details?.posterPath, POSTER_WIDTH),
        seasons = seasons.map { it.seasonNumber }.sorted(),
        is4k = is4k,
        status = displayStatus(details?.mediaInfo ?: media),
        media = details?.toMedia(address, mediaType),
    )
}

private fun RequestDto.displayStatus(info: MediaInfoDto?): SeerrStatus {
    when (status) {
        REQUEST_PENDING -> return SeerrStatus.PENDING
        REQUEST_DECLINED -> return SeerrStatus.DECLINED
        REQUEST_FAILED -> return SeerrStatus.FAILED
    }
    val statuses =
        if (seasons.isEmpty()) {
            listOf(mediaStatus(if (is4k) info?.status4k else info?.status))
        } else {
            seasons.map { season ->
                val seasonInfo = info?.seasons?.find { it.seasonNumber == season.seasonNumber }
                mediaStatus(if (is4k) seasonInfo?.status4k else seasonInfo?.status)
            }
        }
    return when {
        statuses.all { it == SeerrStatus.AVAILABLE } -> SeerrStatus.AVAILABLE
        statuses.any {
            it == SeerrStatus.AVAILABLE || it == SeerrStatus.PARTIALLY_AVAILABLE
        } -> SeerrStatus.PARTIALLY_AVAILABLE
        statuses.all { it == SeerrStatus.DELETED } -> SeerrStatus.DELETED
        status == REQUEST_COMPLETED -> SeerrStatus.AVAILABLE
        SeerrStatus.PROCESSING in statuses -> SeerrStatus.PROCESSING
        else -> SeerrStatus.APPROVED
    }
}

private const val POSTER_WIDTH = 342
private const val BACKDROP_WIDTH = 780

private fun imageUrl(address: String, path: String?, width: Int): String? =
    path?.takeIf { it.startsWith("/") }?.let { "$address/imageproxy/tmdb/t/p/w$width$it" }
