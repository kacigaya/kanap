package app.kanap.data

import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import java.io.IOException
import java.net.URLEncoder
import java.security.cert.CertificateException
import java.util.UUID
import javax.net.ssl.SSLPeerUnverifiedException
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.add
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import okhttp3.Call
import okhttp3.Callback
import okhttp3.Headers
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import org.jellyfin.sdk.api.client.exception.ApiClientException
import org.jellyfin.sdk.model.serializer.toUUIDOrNull
import timber.log.Timber

class SeerrRepository(
    private val client: SeerrClient,
    private val jellyfinApi: JellyfinApi,
    private val appPreferences: AppPreferences,
) {
    fun getSession(): SeerrSession? {
        val userId = jellyfinApi.userId ?: return null
        val value = appPreferences.getValue(appPreferences.seerrSession(userId)) ?: return null
        return Json.decodeFromString<SeerrSession>(value)
    }

    suspend fun connect(address: String): Unit =
        withContext(Dispatchers.IO) {
            val userId = jellyfinApi.userId!!
            val server = client.findServer(address)
            val quickConnect = client.initiateQuickConnect(server)
            try {
                jellyfinApi.authenticationApi.authorizeQuickConnect(quickConnect.code, userId)
            } catch (e: ApiClientException) {
                Timber.e(e)
                throw SeerrException(SeerrError.QUICK_CONNECT)
            }
            val session = client.authenticate(server, quickConnect.secret)
            appPreferences.setValue(
                appPreferences.seerrSession(userId),
                Json.encodeToString(session),
            )
        }

    fun forgetSession(session: SeerrSession) {
        val userId = jellyfinApi.userId ?: return
        if (getSession() == session) {
            appPreferences.setValue(appPreferences.seerrSession(userId), null)
        }
    }

    suspend fun disconnect(session: SeerrSession): Unit =
        withContext(Dispatchers.IO) {
            forgetSession(session)
            try {
                client.logout(session)
            } catch (e: SeerrException) {
                Timber.e(e)
            } catch (e: IOException) {
                Timber.e(e)
            }
        }

    suspend fun search(session: SeerrSession, query: String, page: Int): SeerrSearchPage =
        withContext(Dispatchers.IO) { client.search(session, query, page) }

    suspend fun discover(
        session: SeerrSession,
        discovery: SeerrDiscovery,
        page: Int,
    ): SeerrSearchPage = withContext(Dispatchers.IO) { client.discover(session, discovery, page) }

    suspend fun getSeasons(session: SeerrSession, showId: Int): List<SeerrSeason> =
        withContext(Dispatchers.IO) { client.getSeasons(session, showId) }

    suspend fun getRequests(session: SeerrSession): List<SeerrRequest> =
        withContext(Dispatchers.IO) { client.getRequests(session) }

    suspend fun request(
        session: SeerrSession,
        media: SeerrMedia,
        seasons: List<Int>,
    ): SeerrStatus = withContext(Dispatchers.IO) { client.request(session, media, seasons) }
}

private const val JELLYFIN_SERVER_TYPE = 2
private const val SESSION_COOKIE = "connect.sid="
private const val REQUEST_COUNT = 20

class SeerrClient(private val discoveryClient: OkHttpClient) {
    private val client =
        discoveryClient.newBuilder().followRedirects(false).followSslRedirects(false).build()

    private val json = Json {
        ignoreUnknownKeys = true
        coerceInputValues = true
    }

    suspend fun findServer(address: String): String {
        val input = address.trim()
        val candidates =
            if ("://" in input) listOf(input) else listOf("https://$input", "http://$input")
        val urls = candidates.map { candidate ->
            candidate.toHttpUrlOrNull()?.resolve("/api/v1/settings/public")
                ?: throw SeerrException(SeerrError.NOT_SEERR)
        }
        return try {
            checkServer(urls.first())
        } catch (e: IOException) {
            if (urls.size == 1 || urls.first().port == 443 || e.isCertificateError()) throw e
            checkServer(urls.last())
        }
    }

    private suspend fun checkServer(url: HttpUrl): String {
        val reply = discoveryClient.send(Request.Builder().url(url).build())
        if (url.isHttps && !reply.url.isHttps) throw SeerrException(SeerrError.INSECURE_REDIRECT)
        val settings =
            try {
                reply.decode<SettingsDto>()
            } catch (_: SeerrException) {
                throw SeerrException(SeerrError.NOT_SEERR)
            }
        when (settings.mediaServerType) {
            JELLYFIN_SERVER_TYPE -> Unit
            null -> throw SeerrException(SeerrError.NOT_SEERR)
            else -> throw SeerrException(SeerrError.NOT_JELLYFIN)
        }
        return reply.url.resolve("/").toString().removeSuffix("/")
    }

    suspend fun initiateQuickConnect(address: String): SeerrQuickConnect {
        val reply =
            client.send(
                request(
                    address,
                    "auth/jellyfin/quickconnect/initiate",
                    body = JsonObject(emptyMap()),
                ),
            )
        return when (reply.code) {
            200 -> reply.decode()
            403 -> throw SeerrException(SeerrError.CSRF)
            404 -> throw SeerrException(SeerrError.OUTDATED)
            else -> throw SeerrException(SeerrError.QUICK_CONNECT)
        }
    }

    suspend fun authenticate(address: String, secret: String): SeerrSession {
        val body = buildJsonObject { put("secret", secret) }
        val reply =
            client.send(request(address, "auth/jellyfin/quickconnect/authenticate", body = body))
        when (reply.code) {
            200 -> Unit
            403 -> throw SeerrException(SeerrError.ACCESS_DENIED)
            else -> throw SeerrException(SeerrError.QUICK_CONNECT)
        }
        val cookie =
            reply.headers
                .values("Set-Cookie")
                .map { it.substringBefore(';') }
                .find { it.startsWith(SESSION_COOKIE) } ?: throw SeerrException(SeerrError.SERVER)
        return SeerrSession(address, cookie, reply.decode<UserDto>().id)
    }

    suspend fun search(session: SeerrSession, query: String, page: Int): SeerrSearchPage {
        val encodedQuery = URLEncoder.encode(query, "UTF-8").replace("+", "%20").replace("*", "%2A")
        val result = get<SearchDto>(session, "search?query=$encodedQuery&page=$page")
        return SeerrSearchPage(
            items = result.results.mapNotNull { it.toMedia(session.address) },
            hasMore = result.page < result.totalPages,
        )
    }

    suspend fun discover(
        session: SeerrSession,
        discovery: SeerrDiscovery,
        page: Int,
    ): SeerrSearchPage {
        val result = get<SearchDto>(session, "discover/${discovery.path}?page=$page")
        return SeerrSearchPage(
            items = result.results.mapNotNull { it.toMedia(session.address, discovery.type) },
            hasMore = result.page < result.totalPages,
        )
    }

    suspend fun getSeasons(session: SeerrSession, showId: Int): List<SeerrSeason> = coroutineScope {
        val settings = async { get<SettingsDto>(session, "settings/public") }
        val show = get<MediaDto>(session, "tv/$showId")
        show.toSeasons(includeSpecials = settings.await().enableSpecialEpisodes)
    }

    suspend fun getRequests(session: SeerrSession): List<SeerrRequest> = coroutineScope {
        get<RequestsDto>(session, "request?take=$REQUEST_COUNT&requestedBy=${session.userId}")
            .results
            .map { request ->
                async {
                    val details =
                        try {
                            get<MediaDto>(session, "${request.type}/${request.media?.tmdbId}")
                        } catch (_: SeerrException) {
                            null
                        } catch (_: IOException) {
                            null
                        }
                    request.toRequest(session.address, details)
                }
            }
            .awaitAll()
            .filterNotNull()
    }

    suspend fun request(session: SeerrSession, media: SeerrMedia, seasons: List<Int>): SeerrStatus {
        val body = buildJsonObject {
            put("mediaType", media.type.path)
            put("mediaId", media.id)
            put("is4k", false)
            if (media.type == SeerrMediaType.TV) {
                putJsonArray("seasons") { seasons.forEach { add(it) } }
            }
        }
        val reply = send(session, "request", body)
        if (reply.code == 202) throw SeerrException(SeerrError.NO_SEASONS)
        return mediaStatus(reply.decode<RequestDto>().media?.status)
    }

    suspend fun logout(session: SeerrSession) {
        send(session, "auth/logout", JsonObject(emptyMap()))
    }

    private suspend inline fun <reified T> get(session: SeerrSession, path: String): T =
        send(session, path).decode()

    private suspend fun send(
        session: SeerrSession,
        path: String,
        body: JsonObject? = null,
    ): Reply {
        val reply = client.send(request(session.address, path, session.cookie, body))
        if (reply.code == 403) {
            val me = client.send(request(session.address, "auth/me", session.cookie))
            if (me.code == 403) throw SeerrException(SeerrError.SESSION_EXPIRED)
        }
        if (reply.code !in 200..299) throw reply.toException()
        return reply
    }

    private fun request(
        address: String,
        path: String,
        cookie: String? = null,
        body: JsonObject? = null,
    ): Request =
        Request.Builder()
            .url("$address/api/v1/$path")
            .apply {
                if (cookie != null) header("Cookie", cookie)
                if (body != null) {
                    post(body.toString().toRequestBody("application/json".toMediaType()))
                }
            }
            .build()

    private inline fun <reified T> Reply.decode(): T {
        if (code !in 200..299) throw toException()
        return try {
            json.decodeFromString<T>(body)
        } catch (_: SerializationException) {
            throw SeerrException(SeerrError.SERVER)
        }
    }

    private fun Reply.toException(): SeerrException {
        val error =
            try {
                json.decodeFromString<ErrorDto>(body)
            } catch (_: SerializationException) {
                null
            }
        return SeerrException(SeerrError.SERVER, error?.message ?: error?.error ?: "HTTP $code")
    }
}

private class Reply(val code: Int, val body: String, val headers: Headers, val url: HttpUrl)

private suspend fun OkHttpClient.send(request: Request): Reply =
    suspendCancellableCoroutine { continuation ->
        val call = newCall(request)
        continuation.invokeOnCancellation { call.cancel() }
        call.enqueue(
            object : Callback {
                override fun onFailure(call: Call, e: IOException) {
                    continuation.resumeWithException(e)
                }

                override fun onResponse(call: Call, response: Response) {
                    continuation.resumeWith(
                        runCatching {
                            response.use {
                                Reply(it.code, it.body.string(), it.headers, it.request.url)
                            }
                        },
                    )
                }
            },
        )
    }

private fun IOException.isCertificateError() =
    this is SSLPeerUnverifiedException ||
        generateSequence<Throwable>(this) { it.cause }.any { it is CertificateException }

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

@Serializable
internal data class SettingsDto(
    val mediaServerType: Int? = null,
    val enableSpecialEpisodes: Boolean = false,
)

@Serializable internal data class ErrorDto(val message: String? = null, val error: String? = null)

@Serializable data class SeerrQuickConnect(val code: String, val secret: String)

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
