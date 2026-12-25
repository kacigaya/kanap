package app.kanap.ui

import android.app.DownloadManager
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import app.kanap.core.R as CoreR
import app.kanap.data.HomeItem
import app.kanap.data.HomeSection
import app.kanap.data.KanapMovie
import app.kanap.data.KanapSource
import app.kanap.data.KanapSourceType
import app.kanap.data.Preference
import app.kanap.data.SeerrDiscovery
import app.kanap.data.SeerrMedia
import app.kanap.data.SeerrMediaType
import app.kanap.data.SeerrRequest
import app.kanap.data.SeerrSeason
import app.kanap.data.SeerrSession
import app.kanap.data.SeerrStatus
import app.kanap.data.UiText
import app.kanap.download.DownloadProgress
import app.kanap.preview.dummyEpisode
import app.kanap.preview.dummyHomeView
import app.kanap.preview.dummyMovie
import app.kanap.preview.dummySeason
import app.kanap.preview.dummyServer
import app.kanap.preview.dummyShow
import app.kanap.preview.dummyVideoMetadata
import app.kanap.viewmodel.ActiveDownload
import app.kanap.viewmodel.DownloaderState
import app.kanap.viewmodel.DownloadsState
import app.kanap.viewmodel.ExploreState
import app.kanap.viewmodel.HomeState
import app.kanap.viewmodel.MovieState
import app.kanap.viewmodel.PreferenceCategory
import app.kanap.viewmodel.PreferenceGroup
import app.kanap.viewmodel.PreferenceSwitch
import app.kanap.viewmodel.ReadyDownload
import app.kanap.viewmodel.RequestSheetState
import app.kanap.viewmodel.SettingsState
import app.kanap.viewmodel.ShowState
import com.github.takahirom.roborazzi.RoborazziOptions
import com.github.takahirom.roborazzi.captureRoboImage
import java.util.UUID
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

    @Test fun aboutLight() = capture("about-light") { About() }

    @Test @Config(qualifiers = "+night") fun aboutDark() = capture("about-dark") { About() }

    @Test fun showLight() = capture("show-light") { Show() }

    @Test @Config(qualifiers = "+night") fun showDark() = capture("show-dark") { Show() }

    @Test fun exploreLight() = capture("explore-light") { Explore() }

    @Test @Config(qualifiers = "+night") fun exploreDark() = capture("explore-dark") { Explore() }

    @Test fun downloadsLight() = capture("downloads-light") { Downloads() }

    @Test
    @Config(qualifiers = "+night")
    fun downloadsDark() = capture("downloads-dark") { Downloads() }

    @Test fun requestSheetLight() = capture("request-sheet-light") { Sheet() }

    @Test
    @Config(qualifiers = "+night")
    fun requestSheetDark() = capture("request-sheet-dark") { Sheet() }

    @Test fun movieNewLight() = capture("movie-new-light") { NewMovie() }

    @Test
    @Config(qualifiers = "+night")
    fun movieNewDark() = capture("movie-new-dark") { NewMovie() }

    @Test @Config(fontScale = 2f) fun homeFont200() = capture("home-font200") { Home() }

    @Test @Config(fontScale = 2f) fun movieFont200() = capture("movie-font200") { Movie() }

    @Test @Config(fontScale = 2f) fun showFont200() = capture("show-font200") { Show() }

    @Test @Config(fontScale = 2f) fun exploreFont200() = capture("explore-font200") { Explore() }

    @Test
    @Config(fontScale = 2f)
    fun downloadsFont200() = capture("downloads-font200") { Downloads() }

    @Test @Config(fontScale = 2f) fun settingsFont200() = capture("settings-font200") { Settings() }

    @Test
    @Config(fontScale = 2f)
    fun requestSheetFont200() = capture("request-sheet-font200") { Sheet() }

    @Test
    @Config(qualifiers = "en-rUS-w1280dp-h800dp-xhdpi")
    fun homeWide() = capture("home-wide") { Home() }

    @Test
    @Config(qualifiers = "en-rUS-w1280dp-h800dp-xhdpi")
    fun movieWide() = capture("movie-wide") { Movie() }

    @Test
    @Config(qualifiers = "en-rUS-w1280dp-h800dp-xhdpi")
    fun exploreWide() = capture("explore-wide") { Explore() }

    @Test
    @Config(qualifiers = "en-rUS-w1280dp-h800dp-xhdpi")
    fun downloadsWide() = capture("downloads-wide") { Downloads() }

    @Composable
    private fun About() =
        AboutPage(onBack = {}, openLicenses = {}, versionName = "0.1.0", versionCode = 1)

    @Composable
    private fun Home() =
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
                ),
            onAction = {},
        )

    @Composable
    private fun HomeWithNavBar() {
        Box {
            Home()
            KanapNavBar(
                items = listOf(homeTab, mediaTab, exploreTab, downloadsTab),
                selectedRoute = HomeRoute,
                visible = true,
                onSelect = {},
                modifier = Modifier.align(Alignment.BottomCenter),
            )
        }
    }

    @Composable private fun Movie() = MovieDetails(startedMovie)

    @Composable
    private fun NewMovie() =
        MovieDetails(startedMovie.copy(playbackPositionTicks = 0, favorite = false, played = true))

    @Composable
    private fun MovieDetails(movie: KanapMovie) =
        MovieScreenLayout(
            state = MovieState(movie = movie, videoMetadata = dummyVideoMetadata),
            downloaderState = DownloaderState(),
            onAction = {},
            onDownloaderAction = {},
        )

    @Composable
    private fun Show() =
        ShowScreenLayout(
            state =
                ShowState(
                    show = dummyShow,
                    nextUp = startedEpisode,
                    seasons = listOf(dummySeason),
                ),
            onAction = {},
        )

    @Composable
    private fun Explore() =
        ExploreScreenLayout(
            state =
                ExploreState(
                    session = SeerrSession("", "", 1),
                    lists = SeerrDiscovery.entries.associateWith { media },
                    requests =
                        listOf(
                            SeerrRequest(
                                id = 1,
                                type = SeerrMediaType.TV,
                                title = "Low Country",
                                posterUrl = null,
                                seasons = listOf(1, 2),
                                is4k = false,
                                status = SeerrStatus.PENDING,
                            ),
                        ),
                ),
            onAction = {},
        )

    @Composable
    private fun Downloads() =
        DownloadsScreenLayout(
            state =
                DownloadsState(
                    isLoading = false,
                    active =
                        listOf(
                            ActiveDownload(
                                startedMovie,
                                DownloadProgress(
                                    DownloadManager.STATUS_RUNNING,
                                    1_400_000_000,
                                    4_200_000_000,
                                ),
                            ),
                        ),
                    ready =
                        listOf(
                            ReadyDownload(startedMovie, listOf(downloadedMovie)),
                            ReadyDownload(dummyShow, listOf(downloadedMovie, downloadedMovie)),
                        ),
                ),
            onAction = {},
        )

    @Composable
    private fun Sheet() =
        RequestSheetContent(
            state =
                RequestSheetState(
                    media = media.first(),
                    seasons =
                        (1..4).map {
                            SeerrSeason(
                                it,
                                "Season $it",
                                if (it == 1) SeerrStatus.AVAILABLE else SeerrStatus.NONE,
                            )
                        },
                ),
            onRequest = {},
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

private const val MINUTE = 600_000_000L

private val startedMovie =
    dummyMovie.copy(
        runtimeTicks = 118 * MINUTE,
        playbackPositionTicks = 76 * MINUTE,
        trailer = "https://example.com",
        canDownload = true,
    )

private val startedEpisode =
    dummyEpisode.copy(runtimeTicks = 48 * MINUTE, playbackPositionTicks = 14 * MINUTE)

private val suggestions =
    List(4) { startedMovie.copy(id = UUID(0, it.toLong()), playbackPositionTicks = 0) }

private val downloadedMovie =
    dummyMovie.copy(
        sources =
            listOf(
                KanapSource(
                    id = "",
                    name = "",
                    type = KanapSourceType.LOCAL,
                    path = "",
                    size = 2_800_000_000,
                    mediaStreams = emptyList(),
                ),
            ),
    )

private val media =
    listOf(
        SeerrMedia(
            id = 1,
            type = SeerrMediaType.TV,
            title = "Orbit Nine",
            year = "2022",
            overview = "The last crew of a station votes on who goes home.",
            posterUrl = null,
            status = SeerrStatus.PARTIALLY_AVAILABLE,
        ),
        SeerrMedia(2, SeerrMediaType.MOVIE, "Ash Season", "2026", null, null, SeerrStatus.NONE),
        SeerrMedia(3, SeerrMediaType.MOVIE, "Red Kite", "2018", null, null, SeerrStatus.DECLINED),
    )
