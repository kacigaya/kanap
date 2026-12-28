package app.kanap.ui.home

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import app.kanap.core.R as CoreR
import app.kanap.data.model.HomeItem
import app.kanap.data.model.HomeSection
import app.kanap.data.model.UiText
import app.kanap.fixtures.ScreenshotTestBase
import app.kanap.fixtures.startedEpisode
import app.kanap.fixtures.startedMovie
import app.kanap.fixtures.suggestions
import app.kanap.preview.dummyHomeView
import app.kanap.preview.dummyMovie
import app.kanap.preview.dummyServer
import app.kanap.preview.dummyShow
import app.kanap.ui.HomeRoute
import app.kanap.ui.components.Direction
import app.kanap.ui.components.LiftMenu
import app.kanap.ui.components.Lifted
import app.kanap.ui.navigation.KanapNavBar
import app.kanap.ui.navigation.downloadsTab
import app.kanap.ui.navigation.homeTab
import app.kanap.ui.navigation.mediaTab
import app.kanap.viewmodel.HomeState
import org.junit.Test
import org.robolectric.annotation.Config

class HomeScreenshotTest : ScreenshotTestBase("home") {
    @Test fun homeLight() = capture("home-light") { Home() }

    @Test @Config(qualifiers = "+night") fun homeDark() = capture("home-dark") { Home() }

    @Test fun navbarLight() = capture("navbar-light") { HomeWithNavBar() }

    @Test
    @Config(qualifiers = "+night")
    fun navbarDark() = capture("navbar-dark") { HomeWithNavBar() }

    @Test
    @Config(qualifiers = "+night")
    fun navbarCompactDark() = capture("navbar-compact-dark") { HomeWithNavBar(compact = true) }

    @Test
    fun liftLight() =
        capture("lift-light") {
            Home()
            LiftMenu(
                lifted =
                    Lifted(startedMovie, Direction.VERTICAL, "", Rect(72f, 1500f, 522f, 2182f)),
                onPlay = {},
                onFavorite = {},
                onPlayed = {},
                onDownload = {},
                onDismiss = {},
            )
        }

    @Test
    fun homeErrorLight() =
        capture("home-error-light") { Home(error = Exception("The server did not respond.")) }

    @Test @Config(fontScale = 2f) fun homeFont200() = capture("home-font200") { Home() }

    @Test
    @Config(qualifiers = "en-rUS-w1280dp-h800dp-xhdpi")
    fun homeWide() = capture("home-wide") { Home() }

    @Composable
    private fun Home(error: Exception? = null) =
        HomeScreenLayout(
            state =
                HomeState(
                    server = dummyServer,
                    suggestionsSection = HomeItem.Suggestions(dummyMovie.id, suggestions),
                    resumeSection =
                        HomeItem.Section(
                            HomeSection(
                                dummyShow.id,
                                UiText.StringResource(CoreR.string.continue_watching),
                                listOf(startedMovie, startedEpisode),
                            ),
                        ),
                    views = listOf(dummyHomeView),
                    error = error,
                ),
            onAction = {},
        )

    @Composable
    private fun HomeWithNavBar(compact: Boolean = false) {
        Box {
            Home()
            KanapNavBar(
                items = listOf(homeTab, mediaTab, downloadsTab),
                selectedRoute = HomeRoute,
                visible = true,
                onSelect = {},
                modifier = Modifier.align(Alignment.BottomCenter),
                compact = compact,
                onSearch = {},
            )
        }
    }
}
