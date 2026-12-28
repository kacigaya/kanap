package app.kanap.data.seerr

import java.io.IOException
import java.net.InetAddress
import java.net.ServerSocket
import java.security.cert.CertificateException
import java.util.concurrent.CopyOnWriteArrayList
import javax.net.ssl.SSLHandshakeException
import kotlin.concurrent.thread
import kotlinx.coroutines.runBlocking
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import okio.Buffer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

private const val ADDRESS = "https://seerr.test"
private val SESSION = SeerrSession(ADDRESS, "connect.sid=abc", 7)

class SeerrClientTest {
    private val requests = mutableListOf<Request>()

    private fun client(respond: (Request) -> Reply) =
        SeerrClient(
            OkHttpClient.Builder()
                .addInterceptor { chain ->
                    val request = chain.request()
                    synchronized(requests) { requests += request }
                    val reply = respond(request)
                    Response.Builder()
                        .request(
                            reply.finalUrl?.let { request.newBuilder().url(it).build() } ?: request,
                        )
                        .protocol(Protocol.HTTP_1_1)
                        .code(reply.code)
                        .message("")
                        .apply { reply.cookies.forEach { addHeader("Set-Cookie", it) } }
                        .body(reply.body.toResponseBody("application/json".toMediaType()))
                        .build()
                }
                .build(),
        )

    private class Reply(
        val body: String,
        val code: Int = 200,
        val cookies: List<String> = emptyList(),
        val finalUrl: String? = null,
    )

    private fun assertError(error: SeerrError, message: String? = null, block: suspend () -> Unit) {
        val exception = assertThrows(SeerrException::class.java) { runBlocking { block() } }
        assertEquals(error, exception.error)
        assertEquals(message, exception.message)
    }

    private fun Request.bodyText() = Buffer().also { body!!.writeTo(it) }.readUtf8()

    private fun media(type: SeerrMediaType) =
        SeerrMedia(42, type, "Title", null, null, null, SeerrStatus.NONE)

    @Test
    fun findServerKeepsOnlyTheOriginOfTheAddress() = runBlocking {
        val client = client { Reply("""{"mediaServerType":2}""") }
        assertEquals("$ADDRESS:5055", client.findServer(" $ADDRESS:5055/login?x=1 "))
        assertEquals("$ADDRESS:5055/api/v1/settings/public", requests.single().url.toString())
    }

    @Test
    fun findServerFallsBackToHttpOnlyWithoutAScheme() = runBlocking {
        val client = client {
            if (it.url.isHttps) throw IOException("refused") else Reply("""{"mediaServerType":2}""")
        }
        assertEquals("http://seerr.test:5055", client.findServer("seerr.test:5055"))
        listOf(ADDRESS, "seerr.test").forEach {
            assertThrows(IOException::class.java) { runBlocking { client.findServer(it) } }
        }
        Unit
    }

    @Test
    fun findServerDoesNotDowngradeAfterACertificateError() {
        val client = client {
            throw SSLHandshakeException("untrusted").apply { initCause(CertificateException()) }
        }
        assertThrows(SSLHandshakeException::class.java) {
            runBlocking { client.findServer("seerr.test:5055") }
        }
        assertTrue(requests.single().url.isHttps)
    }

    @Test
    fun findServerRejectsOtherServers() {
        assertError(SeerrError.NOT_SEERR) { client { Reply("<html>") }.findServer(ADDRESS) }
        assertError(SeerrError.NOT_SEERR) { client { Reply("{}") }.findServer(ADDRESS) }
        assertError(SeerrError.NOT_SEERR) { client { Reply("{}", 404) }.findServer(ADDRESS) }
        assertError(SeerrError.NOT_SEERR) { client { Reply("{}") }.findServer("") }
        assertError(SeerrError.NOT_JELLYFIN) {
            client { Reply("""{"mediaServerType":1}""") }.findServer(ADDRESS)
        }
    }

    @Test
    fun findServerFollowsRedirectsButNotToHttp() = runBlocking {
        val settings = """{"mediaServerType":2}"""
        val secure = client { Reply(settings, finalUrl = "$ADDRESS/api/v1/settings/public") }
        assertEquals(ADDRESS, secure.findServer("http://seerr.test"))
        assertError(SeerrError.INSECURE_REDIRECT) {
            client { Reply(settings, finalUrl = "http://seerr.test/api/v1/settings/public") }
                .findServer(ADDRESS)
        }
    }

    @Test
    fun sessionCallsDoNotFollowRedirects() {
        ServerSocket(0, 5, InetAddress.getLoopbackAddress()).use { server ->
            val address = "http://127.0.0.1:${server.localPort}"
            val paths = CopyOnWriteArrayList<String>()
            thread(isDaemon = true) {
                while (!server.isClosed) {
                    runCatching {
                        server.accept().use { socket ->
                            val reader = socket.getInputStream().bufferedReader()
                            paths += reader.readLine()
                            while (reader.readLine().isNotEmpty()) Unit
                            socket
                                .getOutputStream()
                                .write(
                                    "HTTP/1.1 302 Found\r\nLocation: $address/other\r\nContent-Length: 0\r\nConnection: close\r\n\r\n"
                                        .toByteArray(),
                                )
                        }
                    }
                }
            }
            assertError(SeerrError.SERVER, "HTTP 302") {
                SeerrClient(OkHttpClient()).search(SESSION.copy(address = address), "a", 1)
            }
            assertEquals(1, paths.size)
        }
    }

    @Test
    fun quickConnectMapsErrors() {
        mapOf(
                404 to SeerrError.OUTDATED,
                403 to SeerrError.CSRF,
                500 to SeerrError.QUICK_CONNECT,
            )
            .forEach { (code, error) ->
                assertError(error) { client { Reply("{}", code) }.initiateQuickConnect(ADDRESS) }
            }
        assertError(SeerrError.ACCESS_DENIED) {
            client { Reply("{}", 403) }.authenticate(ADDRESS, "secret")
        }
        assertError(SeerrError.SERVER) {
            client { Reply("""{"id":7}""") }.authenticate(ADDRESS, "secret")
        }
    }

    @Test
    fun authenticateKeepsOnlyTheSessionCookie() = runBlocking {
        val client = client {
            Reply(
                """{"id":7,"permissions":32}""",
                cookies = listOf("other=1; Path=/", "connect.sid=abc; Path=/; HttpOnly"),
            )
        }
        assertEquals(SESSION, client.authenticate(ADDRESS, "secret"))
        assertNull(requests.single().header("Cookie"))
        assertEquals("""{"secret":"secret"}""", requests.single().bodyText())
    }

    @Test
    fun discoverUsesTheListPathAndDropsPeople() = runBlocking {
        val client = client { request ->
            Reply(
                if (request.url.encodedPath.endsWith("trending")) {
                    """{"page":2,"totalPages":2,"results":[
                    {"id":1,"mediaType":"movie","title":"Film","mediaInfo":{"status":5}},
                    {"id":2,"mediaType":"person","name":"Someone"},
                    {"id":3,"mediaType":"tv","name":"Show"}]}"""
                } else {
                    """{"page":1,"totalPages":2,"results":[{"id":4,"title":"T","name":"T"}]}"""
                },
            )
        }
        val trending = client.discover(SESSION, SeerrDiscovery.TRENDING, 2)
        assertEquals(listOf(1, 3), trending.items.map { it.id })
        assertEquals(SeerrStatus.AVAILABLE, trending.items.first().status)
        assertFalse(trending.hasMore)
        val movies = client.discover(SESSION, SeerrDiscovery.MOVIES, 1)
        val shows = client.discover(SESSION, SeerrDiscovery.SHOWS, 1)
        assertTrue(movies.hasMore)
        assertEquals(SeerrMediaType.MOVIE, movies.items.single().type)
        assertEquals(SeerrMediaType.TV, shows.items.single().type)
        assertEquals(
            listOf("discover/trending?page=2", "discover/movies?page=1", "discover/tv?page=1"),
            requests.map { it.url.toString().substringAfter("/api/v1/") },
        )
    }

    @Test
    fun searchEncodesReservedCharactersAndDropsOtherTypes() = runBlocking {
        val client = client {
            Reply(
                """{"page":1,"totalPages":3,"results":[
                {"id":1,"mediaType":"movie","title":"M*A*S*H","releaseDate":"1970-01-25","posterPath":"/a.jpg","backdropPath":"/b.jpg","overview":"","mediaInfo":{"status":5,"jellyfinMediaId":"0123456789abcdef0123456789abcdef"}},
                {"id":2,"mediaType":"tv","name":"M*A*S*H","firstAirDate":"","posterPath":null,"mediaInfo":null},
                {"id":3,"mediaType":"person","name":"Someone"},
                {"id":4,"mediaType":"collection","title":"Films"}]}""",
            )
        }
        val page = client.search(SESSION, "M*A*S*H & co?", 1)
        assertEquals(
            "query=M%2AA%2AS%2AH%20%26%20co%3F&page=1",
            requests.single().url.encodedQuery,
        )
        assertEquals("connect.sid=abc", requests.single().header("Cookie"))
        assertTrue(page.hasMore)
        assertEquals(listOf(1, 2), page.items.map { it.id })
        val (movie, show) = page.items
        assertEquals("1970", movie.year)
        assertNull(movie.overview)
        assertEquals("$ADDRESS/imageproxy/tmdb/t/p/w342/a.jpg", movie.posterUrl)
        assertEquals("$ADDRESS/imageproxy/tmdb/t/p/w780/b.jpg", movie.backdropUrl)
        assertEquals("01234567-89ab-cdef-0123-456789abcdef", movie.jellyfinId.toString())
        assertNull(show.backdropUrl)
        assertNull(show.jellyfinId)
        assertEquals(SeerrStatus.AVAILABLE, movie.status)
        assertEquals(SeerrMediaType.TV, show.type)
        assertNull(show.year)
        assertNull(show.posterUrl)
        assertEquals(SeerrStatus.NONE, show.status)
    }

    @Test
    fun mediaStatusMapsEveryValue() {
        assertEquals(
            listOf(
                SeerrStatus.NONE,
                SeerrStatus.PENDING,
                SeerrStatus.PROCESSING,
                SeerrStatus.PARTIALLY_AVAILABLE,
                SeerrStatus.AVAILABLE,
                SeerrStatus.BLOCKLISTED,
                SeerrStatus.DELETED,
                SeerrStatus.NONE,
            ),
            (1..8).map(::mediaStatus),
        )
        assertEquals(
            setOf(SeerrStatus.NONE, SeerrStatus.DELETED),
            SeerrStatus.entries.filter { it.canRequest }.toSet(),
        )
    }

    private fun seasonsClient(specials: Boolean) = client {
        if (it.url.encodedPath.endsWith("/settings/public")) {
            Reply("""{"mediaServerType":2,"enableSpecialEpisodes":$specials}""")
        } else {
            Reply(
                """{"id":9,"name":"Show","seasons":[{"seasonNumber":0},{"seasonNumber":1},{"seasonNumber":2},{"seasonNumber":3},{"seasonNumber":4},{"seasonNumber":5},{"seasonNumber":6},{"seasonNumber":7},{"seasonNumber":8}],
                "mediaInfo":{"status":4,"seasons":[{"seasonNumber":1,"status":5},{"seasonNumber":2,"status":1},{"seasonNumber":3,"status":7}],
                "requests":[
                {"id":1,"status":1,"is4k":false,"seasons":[{"seasonNumber":2}]},
                {"id":2,"status":3,"is4k":false,"seasons":[{"seasonNumber":4}]},
                {"id":3,"status":5,"is4k":false,"seasons":[{"seasonNumber":5}]},
                {"id":4,"status":2,"is4k":true,"seasons":[{"seasonNumber":6}]},
                {"id":5,"status":2,"is4k":false,"seasons":[{"seasonNumber":7}]},
                {"id":6,"status":4,"is4k":false,"seasons":[{"seasonNumber":8}]}]}}""",
            )
        }
    }

    @Test
    fun seasonsAlreadyRequestedOrAvailableCannotBeRequested() = runBlocking {
        val seasons = seasonsClient(specials = false).getSeasons(SESSION, 9)
        assertEquals(
            mapOf(
                1 to SeerrStatus.AVAILABLE,
                2 to SeerrStatus.PENDING,
                3 to SeerrStatus.DELETED,
                4 to SeerrStatus.NONE,
                5 to SeerrStatus.NONE,
                6 to SeerrStatus.NONE,
                7 to SeerrStatus.APPROVED,
                8 to SeerrStatus.FAILED,
            ),
            seasons.associate { it.number to it.status },
        )
        assertEquals(
            listOf(3, 4, 5, 6),
            seasons.filter { it.status.canRequest }.map { it.number },
        )
    }

    @Test
    fun specialsFollowTheServerSetting() = runBlocking {
        assertEquals(0, seasonsClient(specials = true).getSeasons(SESSION, 9).first().number)
    }

    @Test
    fun requestsUseTheDetailsForTitleAndStatus() = runBlocking {
        val client = client {
            when (it.url.encodedPath) {
                "/api/v1/request" ->
                    Reply(
                        """{"results":[
                        {"id":1,"type":"movie","status":2,"is4k":false,"media":{"tmdbId":10,"status":3},"seasons":[]},
                        {"id":2,"type":"tv","status":2,"is4k":false,"media":{"tmdbId":11,"status":4},"seasons":[{"seasonNumber":2,"status":2}]},
                        {"id":3,"type":"movie","status":5,"is4k":true,"media":{"tmdbId":12,"status":1,"status4k":5},"seasons":[]},
                        {"id":4,"type":"movie","status":3,"is4k":false,"media":{"tmdbId":13,"status":1},"seasons":[]},
                        {"id":5,"type":"movie","status":4,"is4k":false,"media":{"tmdbId":13,"status":1},"seasons":[]},
                        {"id":6,"type":"movie","status":1,"is4k":false,"media":{"tmdbId":13,"status":2},"seasons":[]}]}""",
                    )
                "/api/v1/movie/10" ->
                    Reply("""{"id":10,"title":"Movie","mediaInfo":{"status":3}}""")
                "/api/v1/tv/11" ->
                    Reply(
                        """{"id":11,"name":"Show","mediaInfo":{"status":4,"seasons":[{"seasonNumber":1,"status":5},{"seasonNumber":2,"status":3}]}}""",
                    )
                else -> Reply("{}", 500)
            }
        }
        val result = client.getRequests(SESSION)
        assertEquals("take=20&requestedBy=7", requests.first().url.encodedQuery)
        assertEquals(listOf("Movie", "Show", null, null, null, null), result.map { it.title })
        assertEquals(
            listOf(
                SeerrStatus.PROCESSING,
                SeerrStatus.PROCESSING,
                SeerrStatus.AVAILABLE,
                SeerrStatus.DECLINED,
                SeerrStatus.FAILED,
                SeerrStatus.PENDING,
            ),
            result.map { it.status },
        )
        assertEquals(listOf(2), result[1].seasons)
        assertTrue(result[2].is4k)
    }

    @Test
    fun requestSendsIs4kAndSeasons() = runBlocking {
        val client = client { Reply("""{"id":1,"media":{"status":2}}""", 201) }
        val status = client.request(SESSION, media(SeerrMediaType.TV), listOf(1, 3))
        client.request(SESSION, media(SeerrMediaType.MOVIE), emptyList())
        assertEquals(SeerrStatus.PENDING, status)
        assertEquals(
            listOf(
                """{"mediaType":"tv","mediaId":42,"is4k":false,"seasons":[1,3]}""",
                """{"mediaType":"movie","mediaId":42,"is4k":false}""",
            ),
            requests.map { it.bodyText() },
        )
    }

    @Test
    fun requestReportsServerErrors() {
        val movie = media(SeerrMediaType.MOVIE)
        assertError(SeerrError.NO_SEASONS) {
            client { Reply("""{"message":"No seasons"}""", 202) }.request(SESSION, movie, listOf(1))
        }
        assertError(SeerrError.SERVER, "Request for this media already exists.") {
            client { Reply("""{"message":"Request for this media already exists."}""", 409) }
                .request(SESSION, movie, emptyList())
        }
        assertError(SeerrError.SERVER, "HTTP 502") {
            client { Reply("<html>", 502) }.request(SESSION, movie, emptyList())
        }
    }

    @Test
    fun forbiddenIsAnExpiredSessionOnlyWhenTheUserIsUnknown() {
        val movie = media(SeerrMediaType.MOVIE)
        assertError(SeerrError.SERVER, "Movie Quota exceeded.") {
            client {
                    if (it.url.encodedPath.endsWith("/auth/me")) Reply("""{"id":7}""")
                    else Reply("""{"message":"Movie Quota exceeded."}""", 403)
                }
                .request(SESSION, movie, emptyList())
        }
        assertError(SeerrError.SESSION_EXPIRED) {
            client { Reply("""{"error":"No permission"}""", 403) }
                .request(SESSION, movie, emptyList())
        }
        assertFalse(requests.isEmpty())
    }
}
