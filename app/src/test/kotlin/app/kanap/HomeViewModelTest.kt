package app.kanap

import android.os.Looper
import android.provider.Settings
import androidx.test.core.app.ApplicationProvider
import app.kanap.data.model.Server
import app.kanap.data.model.User
import app.kanap.viewmodel.HomeState
import app.kanap.viewmodel.HomeViewModel
import com.sun.net.httpserver.HttpServer
import java.net.InetAddress
import java.net.InetSocketAddress
import java.util.UUID
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class HomeViewModelTest {
    private val app = ApplicationProvider.getApplicationContext<KanapApp>()
    private val server =
        HttpServer.create(InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0)
    private val first = User(UUID.randomUUID(), "First", "server")
    private val second = User(UUID.randomUUID(), "Second", "server")
    @Volatile private var online = true

    @Before
    fun setUp() {
        Settings.Secure.putString(app.contentResolver, Settings.Secure.ANDROID_ID, "test")
        server.createContext("/") { exchange ->
            val found = online && exchange.requestURI.path.endsWith("/Suggestions")
            val body =
                """{"Items":[{"Id":"${UUID.randomUUID()}","Name":"A","Type":"Series"}],"TotalRecordCount":1,"StartIndex":0}"""
                    .toByteArray()
            exchange.responseHeaders.add("Content-Type", "application/json")
            exchange.sendResponseHeaders(if (found) 200 else 500, body.size.toLong())
            exchange.responseBody.use { it.write(body) }
        }
        server.start()
        runBlocking {
            app.database.insertServer(Server("server", "Server", null, null))
            app.database.insertUser(first)
            app.database.insertUser(second)
            app.preferences.setValue(app.preferences.currentServer, "server")
            app.setup.setCurrentUser(first.id)
        }
        app.api.api.update(baseUrl = "http://127.0.0.1:${server.address.port}")
    }

    @After
    fun tearDown() {
        server.stop(0)
        app.api.userId = null
    }

    private fun HomeViewModel.await(done: (HomeState) -> Boolean): HomeState {
        val deadline = System.nanoTime() + 10_000_000_000
        while (!done(state.value)) {
            check(System.nanoTime() < deadline) { "Timed out: ${state.value}" }
            shadowOf(Looper.getMainLooper()).idle()
            Thread.sleep(5)
        }
        return state.value
    }

    @Test
    fun onlyAnAccountChangeClearsTheRows() {
        val model = HomeViewModel(app)
        model.loadData()
        val loaded = model.await { !it.isLoading && it.suggestionsSection != null }

        online = false
        model.onReload { it.server?.currentUserId == first.id && it.error !== loaded.error }
        assertEquals(loaded.suggestionsSection, model.state.value.suggestionsSection)

        runBlocking { app.setup.setCurrentUser(second.id) }
        model.onReload { it.server?.currentUserId == second.id }
        assertNull(model.state.value.suggestionsSection)
    }

    private fun HomeViewModel.onReload(done: (HomeState) -> Boolean) {
        loadData()
        await { !it.isLoading && it.error != null && done(it) }
    }
}
