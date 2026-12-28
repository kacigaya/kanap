package app.kanap

import android.os.Looper
import android.provider.Settings
import androidx.test.core.app.ApplicationProvider
import app.kanap.data.seerr.SeerrDiscovery
import app.kanap.data.seerr.SeerrSession
import app.kanap.data.seerr.SeerrStatus
import app.kanap.viewmodel.ExploreAction
import app.kanap.viewmodel.ExploreList
import app.kanap.viewmodel.ExploreState
import app.kanap.viewmodel.ExploreViewModel
import com.sun.net.httpserver.HttpServer
import java.net.InetAddress
import java.net.InetSocketAddress
import java.util.UUID
import kotlinx.serialization.json.Json
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ExploreViewModelTest {
    private val app = ApplicationProvider.getApplicationContext<KanapApp>()
    private val server =
        HttpServer.create(InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0)
    private val replies =
        mutableMapOf(
            "discover/trending" to
                """{"page":1,"totalPages":2,"results":[{"id":1,"mediaType":"movie","title":"A"}]}""",
            "discover/movies" to
                """{"results":[{"id":1,"mediaType":"movie","title":"A"},{"id":2,"mediaType":"movie","title":"B"}]}""",
            "discover/tv" to """{"results":[{"id":1,"mediaType":"tv","name":"C"}]}""",
            "request" to """{"results":[]}""",
        )

    @Before
    fun setUp() {
        Settings.Secure.putString(app.contentResolver, Settings.Secure.ANDROID_ID, "test")
        server.createContext("/api/v1/") { exchange ->
            val path = exchange.requestURI.path.substringAfter("/api/v1/")
            val reply =
                if (exchange.requestMethod == "POST") """{"id":9,"media":{"status":3}}"""
                else replies[path]
            val body = (reply ?: "{}").toByteArray()
            exchange.sendResponseHeaders(if (reply == null) 500 else 200, body.size.toLong())
            exchange.responseBody.use { it.write(body) }
        }
        server.start()
        val userId = UUID.randomUUID()
        app.api.userId = userId
        val session = SeerrSession("http://127.0.0.1:${server.address.port}", "connect.sid=a", 1)
        app.preferences.setValue(
            app.preferences.seerrSession(userId),
            Json.encodeToString(session),
        )
    }

    @After
    fun tearDown() {
        server.stop(0)
        app.api.userId = null
    }

    private fun ExploreViewModel.await(done: (ExploreState) -> Boolean): ExploreState {
        val deadline = System.nanoTime() + 10_000_000_000
        while (!done(state.value)) {
            check(System.nanoTime() < deadline) { "Timed out: ${state.value}" }
            shadowOf(Looper.getMainLooper()).idle()
            Thread.sleep(5)
        }
        return state.value
    }

    @Test
    fun aRequestUpdatesTheTitleInEveryList() {
        val model = ExploreViewModel(app)
        model.load()
        val state = model.await { !it.isLoading && it.lists.size == 3 }
        val movie = state.lists.getValue(SeerrDiscovery.TRENDING).single()

        model.onAction(ExploreAction.OnMediaClick(movie))
        assertEquals(movie, model.state.value.sheet?.media)
        model.onAction(ExploreAction.OnRequestClick(movie, emptyList()))

        val after = model.await { it.sheet == null }
        assertEquals(
            listOf(SeerrStatus.PROCESSING),
            after.lists.getValue(SeerrDiscovery.TRENDING).map { it.status },
        )
        assertEquals(
            listOf(SeerrStatus.PROCESSING, SeerrStatus.NONE),
            after.lists.getValue(SeerrDiscovery.MOVIES).map { it.status },
        )
        assertEquals(
            listOf(SeerrStatus.NONE),
            after.lists.getValue(SeerrDiscovery.SHOWS).map { it.status },
        )
    }

    @Test
    fun oneFailedListKeepsTheOthers() {
        replies -= "discover/movies"
        val model = ExploreViewModel(app)
        model.load()
        val state = model.await { !it.isLoading && it.error != null }
        assertEquals(setOf(SeerrDiscovery.TRENDING, SeerrDiscovery.SHOWS), state.lists.keys)
        assertEquals(emptyList<Any>(), state.requests)
    }

    @Test
    fun aListOpensItsFirstPage() {
        val model = ExploreViewModel(app)
        model.loadList(ExploreList.TRENDING)
        val state = model.await { it.results != null }
        assertEquals(listOf("A"), state.results?.map { it.title })
        assertTrue(state.hasMoreResults)
        assertNull(state.error)
    }
}
