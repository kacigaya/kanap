package app.kanap.data.seerr

import java.util.UUID
import kotlinx.serialization.Serializable

@Serializable data class SeerrSession(val address: String, val cookie: String, val userId: Int)

enum class SeerrMediaType(val path: String) {
    MOVIE("movie"),
    TV("tv"),
}

enum class SeerrDiscovery(val path: String, val type: SeerrMediaType?) {
    TRENDING("trending", null),
    MOVIES("movies", SeerrMediaType.MOVIE),
    SHOWS("tv", SeerrMediaType.TV),
}

enum class SeerrStatus {
    NONE,
    PENDING,
    APPROVED,
    PROCESSING,
    PARTIALLY_AVAILABLE,
    AVAILABLE,
    BLOCKLISTED,
    DELETED,
    DECLINED,
    FAILED;

    val canRequest
        get() = this == NONE || this == DELETED
}

data class SeerrMedia(
    val id: Int,
    val type: SeerrMediaType,
    val title: String,
    val year: String?,
    val overview: String?,
    val posterUrl: String?,
    val status: SeerrStatus,
    val backdropUrl: String? = null,
    val jellyfinId: UUID? = null,
)

data class SeerrSearchPage(val items: List<SeerrMedia>, val hasMore: Boolean)

data class SeerrSeason(val number: Int, val name: String?, val status: SeerrStatus)

data class SeerrRequest(
    val id: Int,
    val type: SeerrMediaType,
    val title: String?,
    val posterUrl: String?,
    val seasons: List<Int>,
    val is4k: Boolean,
    val status: SeerrStatus,
    val media: SeerrMedia? = null,
)

enum class SeerrError {
    NOT_SEERR,
    NOT_JELLYFIN,
    INSECURE_REDIRECT,
    OUTDATED,
    CSRF,
    QUICK_CONNECT,
    ACCESS_DENIED,
    SESSION_EXPIRED,
    NO_SEASONS,
    SERVER,
}

class SeerrException(val error: SeerrError, message: String? = null) : Exception(message)

@Serializable data class SeerrQuickConnect(val code: String, val secret: String)
