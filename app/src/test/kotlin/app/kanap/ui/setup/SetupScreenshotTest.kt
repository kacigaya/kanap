package app.kanap.ui.setup

import androidx.compose.runtime.Composable
import app.kanap.data.model.UiText
import app.kanap.data.model.User
import app.kanap.fixtures.ScreenshotTestBase
import app.kanap.preview.dummyServerAddress
import app.kanap.viewmodel.setup.LoginState
import app.kanap.viewmodel.setup.ServerAddressesState
import app.kanap.viewmodel.setup.UsersState
import java.util.UUID
import org.junit.Test
import org.robolectric.annotation.Config

class SetupScreenshotTest : ScreenshotTestBase("setup") {
    @Test fun welcomeLight() = capture("welcome-light") { WelcomeScreen(onContinueClick = {}) }

    @Test
    @Config(qualifiers = "+night")
    fun welcomeDark() = capture("welcome-dark") { WelcomeScreen(onContinueClick = {}) }

    @Test fun addressesLight() = capture("addresses-light") { Addresses() }

    @Test
    @Config(qualifiers = "+night")
    fun addressesDark() = capture("addresses-dark") { Addresses() }

    @Test fun usersLight() = capture("users-light") { Users() }

    @Test @Config(qualifiers = "+night") fun usersDark() = capture("users-dark") { Users() }

    @Test @Config(fontScale = 2f) fun usersFont200() = capture("users-font200") { Users() }

    @Test
    @Config(qualifiers = "+night")
    fun quickConnectDark() = capture("quick-connect-dark") { QuickConnect() }

    @Test
    @Config(fontScale = 2f)
    fun quickConnectFont200() = capture("quick-connect-font200") { QuickConnect() }

    @Composable
    private fun Users() =
        UsersScreenLayout(
            state =
                UsersState(
                    users =
                        listOf("Lena", "Sam", "Noor").mapIndexed { index, name ->
                            User(id = UUID(0, index.toLong()), name = name, serverId = "")
                        },
                    serverName = "Home",
                ),
            onAction = {},
        )

    @Test
    fun loginErrorLight() =
        capture("login-error-light") {
            LoginScreenLayout(
                state =
                    LoginState(
                        serverName = "Home",
                        error = UiText.DynamicString("Wrong username or password"),
                    ),
                onAction = {},
                prefilledUsername = "Lena",
            )
        }

    @Composable
    private fun QuickConnect() =
        LoginScreenLayout(
            state =
                LoginState(
                    serverName = "Home",
                    quickConnectEnabled = true,
                    quickConnectCode = "482913",
                ),
            onAction = {},
        )

    @Composable
    private fun Addresses() =
        ServerAddressesLayout(
            state =
                ServerAddressesState(
                    addresses =
                        listOf("http://192.168.0.10:8096", "https://jellyfin.example.com").map {
                            dummyServerAddress.copy(id = UUID.randomUUID(), address = it)
                        },
                ),
            onBack = {},
            onAdd = {},
            onDelete = {},
        )
}
