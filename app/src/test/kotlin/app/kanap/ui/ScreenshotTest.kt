package app.kanap.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import app.kanap.core.R as CoreR
import app.kanap.data.Preference
import app.kanap.preview.dummyHomeSection
import app.kanap.preview.dummyHomeSuggestions
import app.kanap.preview.dummyHomeView
import app.kanap.preview.dummyMovie
import app.kanap.preview.dummyServer
import app.kanap.preview.dummyVideoMetadata
import app.kanap.viewmodel.DownloaderState
import app.kanap.viewmodel.HomeState
import app.kanap.viewmodel.MovieState
import app.kanap.viewmodel.PreferenceCategory
import app.kanap.viewmodel.PreferenceGroup
import app.kanap.viewmodel.PreferenceSwitch
import app.kanap.viewmodel.SettingsState
import com.github.takahirom.roborazzi.RoborazziOptions
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "en-rUS-w411dp-h891dp-xxhdpi")
class ScreenshotTest {
    @get:Rule val rule = createComposeRule()

    private fun capture(name: String, content: @Composable () -> Unit) {
        rule.setContent {
            CompositionLocalProvider(LocalOfflineMode provides false) {
                KanapTheme(dynamicColor = false) { Surface { content() } }
            }
        }
        rule
            .onRoot()
            .captureRoboImage(
                "src/test/screenshots/$name.png",
                RoborazziOptions(
                    compareOptions =
                        RoborazziOptions.CompareOptions(
                            outputDirectoryPath = "build/outputs/roborazzi",
                            changeThreshold = 0.0001f,
                        ),
                ),
            )
    }

    @Test fun welcomeLight() = capture("welcome-light") { WelcomeScreenLayout(onAction = {}) }

    @Test
    @Config(qualifiers = "+night")
    fun welcomeDark() = capture("welcome-dark") { WelcomeScreenLayout(onAction = {}) }

    @Test fun homeLight() = capture("home-light") { Home() }

    @Test @Config(qualifiers = "+night") fun homeDark() = capture("home-dark") { Home() }

    @Test fun navbarLight() = capture("navbar-light") { HomeWithNavBar() }

    @Test
    @Config(qualifiers = "+night")
    fun navbarDark() = capture("navbar-dark") { HomeWithNavBar() }

    @Test fun movieLight() = capture("movie-light") { Movie() }

    @Test @Config(qualifiers = "+night") fun movieDark() = capture("movie-dark") { Movie() }

    @Test fun settingsLight() = capture("settings-light") { Settings() }

    @Test
    @Config(qualifiers = "+night")
    fun settingsDark() = capture("settings-dark") { Settings() }

    @Test fun aboutLight() = capture("about-light") { AboutPage(onBack = {}, openLicenses = {}) }

    @Test
    @Config(qualifiers = "+night")
    fun aboutDark() = capture("about-dark") { AboutPage(onBack = {}, openLicenses = {}) }

    @Composable
    private fun Home() =
        HomeScreenLayout(
            state =
                HomeState(
                    server = dummyServer,
                    suggestionsSection = dummyHomeSuggestions,
                    resumeSection = dummyHomeSection,
                    views = listOf(dummyHomeView),
                ),
            onAction = {},
        )

    @Composable
    private fun HomeWithNavBar() {
        Box {
            Home()
            KanapNavBar(
                items = listOf(homeTab, mediaTab, requestsTab, downloadsTab),
                selectedRoute = HomeRoute,
                visible = true,
                onSelect = {},
                modifier = Modifier.align(Alignment.BottomCenter),
            )
        }
    }

    @Composable
    private fun Movie() =
        MovieScreenLayout(
            state = MovieState(movie = dummyMovie, videoMetadata = dummyVideoMetadata),
            downloaderState = DownloaderState(),
            onAction = {},
            onDownloaderAction = {},
        )

    @Composable
    private fun Settings() =
        SettingsScreenLayout(
            title = CoreR.string.title_settings,
            state =
                SettingsState(
                    preferenceGroups =
                        listOf(
                            PreferenceGroup(
                                preferences =
                                    listOf(
                                        PreferenceCategory(
                                            CoreR.string.settings_category_language,
                                            iconDrawableId = CoreR.drawable.ic_languages,
                                        ),
                                        PreferenceCategory(
                                            CoreR.string.settings_category_interface,
                                            iconDrawableId = CoreR.drawable.ic_palette,
                                        ),
                                    ),
                            ),
                            PreferenceGroup(
                                CoreR.string.mpv_player,
                                listOf(
                                    PreferenceSwitch(
                                        CoreR.string.mpv_player,
                                        CoreR.string.mpv_player_summary,
                                        backendPreference = Preference("", false),
                                        value = true,
                                    ),
                                ),
                            ),
                        ),
                ),
            onAction = {},
        )
}
