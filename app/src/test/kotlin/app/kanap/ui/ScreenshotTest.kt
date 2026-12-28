package app.kanap.ui

import android.app.DownloadManager
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.paging.PagingData
import app.kanap.core.R as CoreR
import app.kanap.data.Preference
import app.kanap.data.model.HomeItem
import app.kanap.data.model.HomeSection
import app.kanap.data.model.KanapItem
import app.kanap.data.model.KanapMovie
import app.kanap.data.model.KanapSource
import app.kanap.data.model.KanapSourceType
import app.kanap.data.model.UiText
import app.kanap.data.model.User
import app.kanap.data.seerr.SeerrDiscovery
import app.kanap.data.seerr.SeerrMedia
import app.kanap.data.seerr.SeerrMediaType
import app.kanap.data.seerr.SeerrRequest
import app.kanap.data.seerr.SeerrSeason
import app.kanap.data.seerr.SeerrSession
import app.kanap.data.seerr.SeerrStatus
import app.kanap.download.DownloadProgress
import app.kanap.playback.PlayerChapter
import app.kanap.playback.PlayerItem
import app.kanap.preview.dummyCollections
import app.kanap.preview.dummyEpisode
import app.kanap.preview.dummyHomeView
import app.kanap.preview.dummyMovie
import app.kanap.preview.dummyMovies
import app.kanap.preview.dummyPersonDetail
import app.kanap.preview.dummySeason
import app.kanap.preview.dummyServer
import app.kanap.preview.dummyServerAddress
import app.kanap.preview.dummyShow
import app.kanap.preview.dummyVideoMetadata
import app.kanap.ui.components.Direction
import app.kanap.ui.components.LiftMenu
import app.kanap.ui.components.Lifted
import app.kanap.ui.components.LocalOfflineMode
import app.kanap.ui.detail.MovieScreenLayout
import app.kanap.ui.detail.PersonScreenLayout
import app.kanap.ui.detail.SeasonScreenLayout
import app.kanap.ui.detail.ShowScreenLayout
import app.kanap.ui.downloads.DownloadsScreenLayout
import app.kanap.ui.explore.RequestSheetContent
import app.kanap.ui.explore.SeerrConnectLayout
import app.kanap.ui.home.HomeScreenLayout
import app.kanap.ui.home.HomeSection
import app.kanap.ui.library.LibraryScreenLayout
import app.kanap.ui.library.MediaScreenLayout
import app.kanap.ui.navigation.KanapNavBar
import app.kanap.ui.navigation.downloadsTab
import app.kanap.ui.navigation.homeTab
import app.kanap.ui.navigation.mediaTab
import app.kanap.ui.player.NextEpisodeCard
import app.kanap.ui.player.PlayerControls
import app.kanap.ui.player.PlayerControlsState
import app.kanap.ui.player.PlayerJump
import app.kanap.ui.player.PlayerJumpFeedback
import app.kanap.ui.player.PlayerLevels
import app.kanap.ui.player.PlayerMessage
import app.kanap.ui.player.PlayerMessages
import app.kanap.ui.player.PlayerOptionsState
import app.kanap.ui.player.PlayerOverlayState
import app.kanap.ui.player.PlayerPane
import app.kanap.ui.player.PlayerPanel
import app.kanap.ui.player.PlayerPanelActions
import app.kanap.ui.player.PlayerPanelContent
import app.kanap.ui.player.PlayerPanelHost
import app.kanap.ui.player.SkipButton
import app.kanap.ui.player.rememberPlayerPane
import app.kanap.ui.search.SearchScreenLayout
import app.kanap.ui.settings.AboutPage
import app.kanap.ui.settings.LicensesScreenLayout
import app.kanap.ui.settings.SettingsScreenLayout
import app.kanap.ui.settings.UpdateSettingsLayout
import app.kanap.ui.setup.LoginScreenLayout
import app.kanap.ui.setup.ServerAddressesLayout
import app.kanap.ui.setup.UsersScreenLayout
import app.kanap.ui.setup.WelcomeScreenLayout
import app.kanap.ui.theme.KanapTheme
import app.kanap.viewmodel.ExploreState
import app.kanap.viewmodel.HomeState
import app.kanap.viewmodel.RequestSheetState
import app.kanap.viewmodel.SearchState
import app.kanap.viewmodel.detail.MovieState
import app.kanap.viewmodel.detail.PersonState
import app.kanap.viewmodel.detail.SeasonState
import app.kanap.viewmodel.detail.ShowState
import app.kanap.viewmodel.downloads.ActiveDownload
import app.kanap.viewmodel.downloads.DownloaderState
import app.kanap.viewmodel.downloads.DownloadsState
import app.kanap.viewmodel.downloads.ReadyDownload
import app.kanap.viewmodel.downloads.StorageSpace
import app.kanap.viewmodel.library.LibraryState
import app.kanap.viewmodel.library.MediaState
import app.kanap.viewmodel.settings.PreferenceCategory
import app.kanap.viewmodel.settings.PreferenceGroup
import app.kanap.viewmodel.settings.PreferenceSelect
import app.kanap.viewmodel.settings.PreferenceSwitch
import app.kanap.viewmodel.settings.SettingsState
import app.kanap.viewmodel.setup.LoginState
import app.kanap.viewmodel.setup.ServerAddressesState
import app.kanap.viewmodel.setup.UsersState
import app.kit.theme.Space
import app.kit.update.AppUpdate
import app.kit.update.LastCheck
import app.kit.update.UpdateState
import com.github.takahirom.roborazzi.RoborazziOptions
import com.github.takahirom.roborazzi.captureRoboImage
import com.mikepenz.aboutlibraries.Libs
import com.mikepenz.aboutlibraries.entity.Library
import com.mikepenz.aboutlibraries.entity.License
import java.io.File
import java.util.UUID
import kotlinx.coroutines.flow.flowOf
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "en-rUS-w411dp-h891dp-xxhdpi")
class ScreenshotTest {
    @get:Rule val rule = createComposeRule()

    private fun capture(
        name: String,
        prepare: () -> Unit = {},
        content: @Composable () -> Unit,
    ) {
        rule.setContent {
            CompositionLocalProvider(LocalOfflineMode provides false) {
                KanapTheme(dynamicColor = false) { Surface { content() } }
            }
        }
        prepare()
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

    @Test fun movieLight() = capture("movie-light") { Movie() }

    @Test @Config(qualifiers = "+night") fun movieDark() = capture("movie-dark") { Movie() }

    @Test fun settingsLight() = capture("settings-light") { Settings() }

    @Test
    @Config(qualifiers = "+night")
    fun settingsDark() = capture("settings-dark") { Settings() }

    @Test fun aboutLight() = capture("about-light") { About() }

    @Test @Config(qualifiers = "+night") fun aboutDark() = capture("about-dark") { About() }

    @Test @Config(fontScale = 2f) fun aboutFont200() = capture("about-font200") { About() }

    @Test fun licensesLight() = captureLicenses("licenses-light")

    @Test @Config(qualifiers = "+night") fun licensesDark() = captureLicenses("licenses-dark")

    @Test @Config(fontScale = 2f) fun licensesFont200() = captureLicenses("licenses-font200")

    private fun captureLicenses(name: String) =
        capture(name, prepare = { rule.onNodeWithText("libmpv-android").performClick() }) {
            LicensesScreenLayout(libraries = libraries, onBack = {}, openLicense = {})
        }

    @Test fun themeLight() = capture("theme-light") { Theme("light") }

    @Test @Config(qualifiers = "+night") fun themeDark() = capture("theme-dark") { Theme("dark") }

    @Test @Config(fontScale = 2f) fun themeFont200() = capture("theme-font200") { Theme("light") }

    @Test fun showLight() = capture("show-light") { Show() }

    @Test @Config(qualifiers = "+night") fun showDark() = capture("show-dark") { Show() }

    @Test fun exploreLight() = capture("explore-light") { Explore() }

    @Test @Config(qualifiers = "+night") fun exploreDark() = capture("explore-dark") { Explore() }

    @Test fun downloadsLight() = capture("downloads-light") { Downloads() }

    @Test
    @Config(qualifiers = "+night")
    fun downloadsDark() = capture("downloads-dark") { Downloads() }

    @Test
    fun downloadsSelectionLight() = capture("downloads-selection-light") { SelectedDownloads() }

    @Test
    @Config(qualifiers = "+night")
    fun downloadsSelectionDark() = capture("downloads-selection-dark") { SelectedDownloads() }

    @Test
    @Config(fontScale = 2f)
    fun downloadsSelectionFont200() = capture("downloads-selection-font200") { SelectedDownloads() }

    @Test
    fun homeErrorLight() =
        capture("home-error-light") { Home(error = Exception("The server did not respond.")) }

    @Test fun addressesLight() = capture("addresses-light") { Addresses() }

    @Test
    @Config(qualifiers = "+night")
    fun addressesDark() = capture("addresses-dark") { Addresses() }

    @Test fun updatesLight() = capture("updates-light") { Updates() }

    @Test @Config(qualifiers = "+night") fun updatesDark() = capture("updates-dark") { Updates() }

    @Test @Config(fontScale = 2f) fun updatesFont200() = capture("updates-font200") { Updates() }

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

    @Test fun usersLight() = capture("users-light") { Users() }

    @Test @Config(qualifiers = "+night") fun usersDark() = capture("users-dark") { Users() }

    @Test @Config(fontScale = 2f) fun usersFont200() = capture("users-font200") { Users() }

    @Test
    @Config(qualifiers = "+night")
    fun quickConnectDark() = capture("quick-connect-dark") { QuickConnect() }

    @Test
    @Config(fontScale = 2f)
    fun quickConnectFont200() = capture("quick-connect-font200") { QuickConnect() }

    @Test @Config(qualifiers = "+night") fun libraryDark() = capture("library-dark") { Library() }

    @Test
    @Config(qualifiers = "+night")
    fun mediaDark() = capture("media-dark") { Media(MediaState(libraries = dummyCollections)) }

    @Test
    fun mediaErrorLight() =
        capture("media-error-light") { Media(MediaState(error = Exception("Timeout"))) }

    @Test
    @Config(qualifiers = "+night")
    fun personDark() =
        capture("person-dark") {
            PersonScreenLayout(
                state = PersonState(person = dummyPersonDetail, starredInMovies = dummyMovies),
                onAction = {},
            )
        }

    @Test
    @Config(qualifiers = "+night")
    fun seasonDark() =
        capture("season-dark") {
            SeasonScreenLayout(state = SeasonState(season = dummySeason), onAction = {})
        }

    @Test
    @Config(qualifiers = "+night")
    fun movieDownloadingDark() =
        capture("movie-downloading-dark") {
            MovieScreenLayout(
                state = MovieState(movie = startedMovie, videoMetadata = dummyVideoMetadata),
                downloaderState =
                    DownloaderState(
                        status = DownloadManager.STATUS_RUNNING,
                        progress = 0.33f,
                        downloadedBytes = 1_400_000_000,
                        totalBytes = 4_200_000_000,
                    ),
                onAction = {},
                onDownloaderAction = {},
            )
        }

    @Test
    fun downloadsEmptyLight() =
        capture("downloads-empty-light") {
            DownloadsScreenLayout(state = DownloadsState(isLoading = false), onAction = {})
        }

    @Test
    @Config(qualifiers = PLAYER)
    fun playerPaused() = capture("player-paused") { Player(playerState) }

    @Test
    @Config(qualifiers = PLAYER)
    fun playerPlaying() =
        capture("player-playing") {
            Player(
                playerState.copy(
                    title = "Oshi no Ko",
                    episode = "S1:E1 · Mother and Children",
                    showPlay = false,
                    canNext = false,
                ),
            )
        }

    @Test
    @Config(qualifiers = PLAYER)
    fun playerLevels() =
        capture("player-levels") {
            Box(modifier = Modifier.background(Color.Black)) {
                PlayerLevels(
                    state =
                        PlayerOverlayState().apply {
                            volume = 0.6f
                            brightness = 0.1f
                            isVolumeVisible = true
                            isBrightnessVisible = true
                        },
                    onVolumeChange = {},
                    onBrightnessChange = {},
                )
            }
        }

    @Test @Config(qualifiers = PLAYER) fun playerOptions() = capture("player-options") { Options() }

    @Test
    @Config(qualifiers = PLAYER, fontScale = 2f)
    fun playerOptionsFont200() = capture("player-options-font200") { Options() }

    @Test
    @Config(qualifiers = PLAYER)
    fun playerScrub() =
        capture("player-scrub") { Player(playerState, scrubPosition = 65 * 60_000L) }

    @Test
    @Config(qualifiers = PLAYER)
    fun playerPanel() =
        capture("player-panel") {
            val pane = rememberPlayerPane()
            Player(playerState, pane = pane) {
                PlayerPanelHost(
                    panel = PlayerPanel.CHAPTERS,
                    pane = pane,
                    content = { panel, modifier -> Panel(panel, modifier) },
                    onClose = {},
                )
            }
        }

    @Test
    @Config(qualifiers = PLAYER)
    fun playerNextEpisode() =
        capture("player-next-episode") {
            Player(playerState, isCardVisible = true, pane = rememberPlayerPane(), progress = 0f) {
                NextEpisodeCard(
                    item =
                        PlayerItem(
                            name = "Third Option",
                            itemId = UUID(0, 2),
                            mediaSourceId = "",
                            playbackPosition = 0,
                            parentIndexNumber = 1,
                            indexNumber = 2,
                        ),
                    onPlay = {},
                    onDismiss = {},
                    modifier =
                        Modifier.align(Alignment.BottomEnd).padding(end = 24.dp, bottom = 124.dp),
                )
            }
        }

    @Test
    @Config(qualifiers = PLAYER)
    fun playerFeedback() =
        capture("player-feedback") {
            Box(modifier = Modifier.fillMaxSize().background(Color.DarkGray)) {
                PlayerJumpFeedback(PlayerJump(isForward = true, seconds = 30))
                PlayerMessages(
                    message = PlayerMessage("2×", CoreR.drawable.ic_speed_forward),
                    modifier = Modifier.align(Alignment.TopCenter).padding(top = 16.dp),
                )
                SkipButton(
                    label = "Skip intro",
                    progress = { 0.6f },
                    onClick = {},
                    modifier = Modifier.align(Alignment.BottomEnd).padding(24.dp),
                )
            }
        }

    @Composable
    private fun Player(
        state: PlayerControlsState,
        scrubPosition: Long? = null,
        isCardVisible: Boolean = false,
        pane: PlayerPane? = null,
        progress: Float = if (pane == null) 0f else 1f,
        overlay: @Composable BoxScope.() -> Unit = {},
    ) {
        Box(modifier = Modifier.background(Color.DarkGray)) {
            PlayerControls(
                state = state,
                onAction = {},
                scrubPosition = scrubPosition,
                isCardVisible = isCardVisible,
                pane = pane,
                paneProgress = progress,
            )
            overlay()
        }
    }

    @Composable private fun Options() = Panel(PlayerPanel.AUDIO, Modifier)

    @Composable
    private fun Panel(panel: PlayerPanel, modifier: Modifier) =
        PlayerPanelContent(
            panel = panel,
            options =
                PlayerOptionsState(
                    audioTracks = listOf("English - 5.1", "French - 5.1"),
                    selectedAudio = 0,
                    subtitles = listOf("English", "French"),
                ),
            controls = playerState,
            actions = PlayerPanelActions({}, {}, {}, {}, {}, {}),
            modifier = modifier,
        )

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

    @Test
    @Config(qualifiers = "+night")
    fun exploreConnectDark() =
        capture("explore-connect-dark") {
            SeerrConnectLayout(
                state = ExploreState(address = "https://seerr.example.com"),
                onAction = {},
                onBack = {},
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
    private fun Library() =
        LibraryScreenLayout(
            libraryName = "Movies",
            state = LibraryState(items = flowOf(PagingData.from<KanapItem>(suggestions))),
            onAction = {},
        )

    @Composable
    private fun Media(state: MediaState, exploreState: ExploreState = ExploreState()) =
        MediaScreenLayout(
            state = state,
            exploreState = exploreState,
            onAction = {},
            onExploreAction = {},
            onConnectClick = {},
        )

    @Test fun searchLight() = capture("search-light") { Search("al") }

    @Test @Config(qualifiers = "+night") fun searchDark() = capture("search-dark") { Search("al") }

    @Test @Config(fontScale = 2f) fun searchFont200() = capture("search-font200") { Search("al") }

    @Test
    @Config(qualifiers = "+night")
    fun searchRecentDark() = capture("search-recent-dark") { Search("") }

    @Composable
    private fun Search(query: String) =
        SearchScreenLayout(
            state =
                SearchState(
                    items = listOf(startedMovie, dummyShow),
                    searched = true,
                    recent = listOf("Alita: Battle Angel", "Oshi no Ko"),
                ),
            exploreState = ExploreState(session = SeerrSession("", "", 1), results = media),
            onAction = {},
            onExploreAction = {},
            onBack = {},
            initialQuery = query,
        )

    @Composable
    private fun About() =
        AboutPage(onBack = {}, openLicenses = {}, versionName = "0.1.0", versionCode = 1)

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
        Media(
            state = MediaState(libraries = dummyCollections),
            exploreState =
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
            onAction = {},
        )

    @Composable
    private fun Updates() {
        val update = AppUpdate("0.5.0", "", "", "")
        Column(
            modifier = Modifier.padding(Space.S16),
            verticalArrangement = Arrangement.spacedBy(Space.S16),
        ) {
            listOf(
                    UpdateState.None to LastCheck.Never,
                    UpdateState.None to LastCheck.Failed,
                    UpdateState.Available(update) to LastCheck.Never,
                    UpdateState.Downloading(update, 0.4f) to LastCheck.Never,
                    UpdateState.Ready(update, File("")) to LastCheck.Never,
                )
                .forEach { (state, lastCheck) ->
                    UpdateSettingsLayout(
                        state = state,
                        lastCheck = lastCheck,
                        onCheck = {},
                        onShow = {},
                        versionName = "0.4.0",
                    )
                }
        }
    }

    @Composable private fun SelectedDownloads() = Downloads(setOf(dummyShow.id))

    @Composable
    private fun Downloads(selection: Set<UUID> = emptySet()) =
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
                    storage = StorageSpace(free = 48_000_000_000, total = 128_000_000_000),
                ),
            onAction = {},
            initialSelection = selection,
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
    private fun Theme(value: String) =
        SettingsScreenLayout(
            title = CoreR.string.settings_category_interface,
            state =
                SettingsState(
                    preferenceGroups =
                        listOf(
                            PreferenceGroup(
                                preferences =
                                    listOf(
                                        PreferenceSelect(
                                            nameStringResource = CoreR.string.theme,
                                            backendPreference = Preference("", "system"),
                                            options = CoreR.array.theme,
                                            optionValues = CoreR.array.theme_values,
                                            value = value,
                                        ),
                                        PreferenceSwitch(
                                            CoreR.string.dynamic_colors,
                                            CoreR.string.dynamic_colors_summary,
                                            backendPreference = Preference("", false),
                                            value = false,
                                        ),
                                    ),
                            ),
                        ),
                ),
            onAction = {},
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

private const val PLAYER = "en-rUS-w848dp-h392dp-land-night-xxhdpi"

private val playerState =
    PlayerControlsState(
        title = "Alita: Battle Angel",
        isReady = true,
        position = 47 * 60_000L,
        buffered = 60 * 60_000L,
        duration = 118 * 60_000L,
        canPrevious = true,
        canRewind = true,
        canForward = true,
        canNext = true,
        canPip = true,
        chapters = List(6) { PlayerChapter(it * 20 * 60_000L, "Part ${it + 1}") },
        seekBack = 5_000,
        seekForward = 15_000,
    )

private val apache =
    License(
        name = "Apache License 2.0",
        url = null,
        spdxId = "Apache-2.0",
        hash = "Apache-2.0",
    )

private val gpl =
    License(
        name = "GNU General Public License v3.0 or later",
        url = null,
        spdxId = "GPL-3.0-or-later",
        hash = "GPL-3.0-or-later",
    )

private val font =
    License(
        name = "SIL Open Font License 1.1",
        url = null,
        spdxId = "OFL-1.1",
        hash = "OFL-1.1",
    )

private val libraries =
    Libs(
        libraries =
            listOf(
                library("Activity", "1.13.1", apache),
                library("Media3 ExoPlayer module", "1.11.2", apache),
                library("kit-theme", "0.4.0", gpl, font),
                library("libmpv-android", "1.1.0", gpl),
            ),
        licenses = setOf(apache, gpl, font),
    )

private fun library(name: String, version: String, vararg licenses: License) =
    Library(
        uniqueId = name,
        artifactVersion = version,
        name = name,
        description = null,
        website = null,
        developers = emptyList(),
        organization = null,
        scm = null,
        licenses = licenses.toSet(),
    )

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
