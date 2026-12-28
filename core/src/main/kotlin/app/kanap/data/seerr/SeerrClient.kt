package app.kanap.data.seerr

import java.io.IOException
import java.net.URLEncoder
import java.security.cert.CertificateException
import javax.net.ssl.SSLPeerUnverifiedException
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.suspendCancellableCoroutine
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
