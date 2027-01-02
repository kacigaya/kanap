package app.kanap.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.LookaheadScope
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.paging.PagingData
import app.kanap.core.R as CoreR
import app.kanap.data.Preference
import app.kanap.data.model.KanapChapter
import app.kanap.data.model.KanapItem
import app.kanap.data.model.SortBy
import app.kanap.data.model.SortOrder
import app.kanap.data.model.VideoMetadata
import app.kanap.data.seerr.SeerrMedia
import app.kanap.data.seerr.SeerrMediaType
import app.kanap.data.seerr.SeerrRequest
import app.kanap.data.seerr.SeerrSession
import app.kanap.data.seerr.SeerrStatus
import app.kanap.preview.dummyEpisode
import app.kanap.preview.dummyHomeSection
import app.kanap.preview.dummyHomeSuggestions
import app.kanap.preview.dummyHomeView
import app.kanap.preview.dummyMovie
import app.kanap.preview.dummyShow
import app.kanap.preview.dummyVideoMetadata
import app.kanap.ui.components.Direction
import app.kanap.ui.components.ItemCard
import app.kanap.ui.components.LiftState
import app.kanap.ui.components.LocalLift
import app.kanap.ui.components.LocalOfflineMode
import app.kanap.ui.detail.VideoMetadataBar
import app.kanap.ui.downloads.DownloadsScreenLayout
import app.kanap.ui.explore.RequestCard
import app.kanap.ui.explore.SeerrConnectLayout
import app.kanap.ui.home.HomeScreenLayout
import app.kanap.ui.library.CollectionScreenLayout
import app.kanap.ui.library.LibraryScreenLayout
import app.kanap.ui.player.PlayerControls
import app.kanap.ui.player.PlayerControlsAction
import app.kanap.ui.player.PlayerControlsState
import app.kanap.ui.player.PlayerPanel
import app.kanap.ui.player.PlayerPanelWidth
import app.kanap.ui.player.rememberPlayerPane
import app.kanap.ui.search.SearchScreenLayout
import app.kanap.ui.search.matchStart
import app.kanap.ui.settings.SettingsMultiSelectCard
import app.kanap.ui.settings.SettingsSelectCard
import app.kanap.ui.settings.SettingsThemeCard
import app.kanap.ui.theme.KanapTheme
import app.kanap.ui.theme.artworkColor
import app.kanap.viewmodel.ExploreAction
import app.kanap.viewmodel.ExploreState
import app.kanap.viewmodel.HomeState
import app.kanap.viewmodel.SearchAction
import app.kanap.viewmodel.SearchState
import app.kanap.viewmodel.downloads.DownloadsAction
import app.kanap.viewmodel.downloads.DownloadsState
import app.kanap.viewmodel.downloads.ReadyDownload
import app.kanap.viewmodel.library.CollectionState
import app.kanap.viewmodel.library.LibraryState
import app.kanap.viewmodel.settings.PreferenceMultiSelect
import app.kanap.viewmodel.settings.PreferenceSelect
import java.util.UUID
import kotlinx.coroutines.flow.flowOf
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "en-rUS-w411dp-h891dp-xxhdpi")
class InteractionTest {
    @get:Rule val rule = createComposeRule()

    private fun show(content: @Composable () -> Unit) {
        rule.setContent {
            CompositionLocalProvider(LocalOfflineMode provides false) {
                KanapTheme(dynamicColor = false) { content() }
            }
        }
    }

    @Test
    fun badgesKeepTheirHeightWhenTheyLoad() {
        var metadata by mutableStateOf<VideoMetadata?>(null)
        show { Box(Modifier.testTag("badges")) { VideoMetadataBar(metadata) } }
        fun height() = rule.onNodeWithTag("badges").getUnclippedBoundsInRoot().height

        val loading = height()
        metadata = dummyVideoMetadata

        rule.onNodeWithText("HDR10").assertIsDisplayed()
        assertEquals(loading, height())
    }

    @Test
    @Config(qualifiers = "en-rUS-w848dp-h392dp-land-xxhdpi")
    fun playerButtonsAndSeekBarSendTheirActions() {
        val actions = mutableListOf<PlayerControlsAction>()
        show {
            PlayerControls(
                state =
                    PlayerControlsState(
                        isReady = true,
                        position = 10_000,
                        duration = 100_000,
                        canForward = true,
                        seekForward = 15_000,
                    ),
                onAction = actions::add,
            )
        }

        rule.onNodeWithContentDescription("Play").performClick()
        rule.onNodeWithContentDescription("Go forward 15 seconds").performClick()
        rule.onNodeWithContentDescription("Next").assertDoesNotExist()
        rule.onNodeWithContentDescription("Subtitles").performClick()
        rule.onNodeWithContentDescription("Progress bar").performSemanticsAction(
            SemanticsActions.SetProgress,
        ) {
            it(0.5f)
        }

        rule.runOnIdle {
            assertEquals(
                listOf(
                    PlayerControlsAction.PlayPause,
                    PlayerControlsAction.Forward,
                    PlayerControlsAction.OpenPanel(PlayerPanel.SUBTITLES),
                    PlayerControlsAction.ScrubStart,
                    PlayerControlsAction.Seek(50_000),
                ),
                actions,
            )
        }
    }

    @Test
    @Config(qualifiers = "en-rUS-w848dp-h392dp-land-xxhdpi")
    fun lockedPlayerShowsOnlyTheUnlockButton() {
        val actions = mutableListOf<PlayerControlsAction>()
        show {
            PlayerControls(state = PlayerControlsState(), locked = true, onAction = actions::add)
        }

        rule.onNodeWithContentDescription("Play").assertDoesNotExist()
        rule.onNodeWithText("Tap to unlock").performClick()
        rule.runOnIdle {
            assertEquals(listOf<PlayerControlsAction>(PlayerControlsAction.Unlock), actions)
        }
    }

    @Test
    @Config(qualifiers = "en-rUS-w848dp-h392dp-land-xxhdpi")
    fun controlsStayBesideThePanelFromRightToLeft() {
        show {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                PlayerControls(
                    state = PlayerControlsState(isReady = true, duration = 100_000),
                    onAction = {},
                    pane = rememberPlayerPane(),
                    paneProgress = 1f,
                )
            }
        }

        rule.onNodeWithContentDescription("Exit player").assertDoesNotExist()
        listOf("Play", "Progress bar").forEach {
            val bounds = rule.onNodeWithContentDescription(it).getUnclippedBoundsInRoot()
            assertTrue(it, bounds.left >= 0.dp && bounds.right <= 848.dp - PlayerPanelWidth)
        }
    }

    @Test
    @Config(qualifiers = "en-rUS-w848dp-h392dp-land-xxhdpi")
    fun chaptersStayWithoutTheirMarkers() {
        show {
            PlayerControls(
                state =
                    PlayerControlsState(
                        isReady = true,
                        duration = 100_000,
                        chapters = listOf(KanapChapter(0, "Opening")),
                        showChapterMarkers = false,
                    ),
                onAction = {},
            )
        }

        rule.onNodeWithContentDescription("Chapters").assertIsDisplayed()
        rule.onNodeWithText("Opening", substring = true).assertIsDisplayed()
    }

    @Test
    fun sortMenuChangesOneSettingAtATime() {
        val actions = mutableListOf<Pair<SortBy, SortOrder>>()
        show {
            LibraryScreenLayout(
                libraryName = "Movies",
                state =
                    LibraryState(
                        items = flowOf(PagingData.empty<KanapItem>()),
                        sortBy = SortBy.NAME,
                        sortOrder = SortOrder.DESCENDING,
                    ),
                onItemClick = {},
                onBack = {},
                onSortingChange = { sortBy, sortOrder -> actions += sortBy to sortOrder },
            )
        }

        rule.onNodeWithContentDescription("Sort by").performClick()
        rule.onNodeWithText("Title").assertIsSelected()
        rule.onNodeWithText("Release Date").performClick()

        rule.runOnIdle {
            assertEquals(
                listOf(SortBy.RELEASE_DATE to SortOrder.DESCENDING),
                actions,
            )
        }
    }

    @Test
    fun aScaledPageFinishesItsLayout() {
        show {
            val real = LocalDensity.current
            val limited =
                remember(real) {
                    object : Density by real {
                        var reads = 0
                        override val density: Float
                            get() {
                                check(++reads % 1_000_000 != 0) { "The layout never finishes" }
                                return real.density
                            }
                    }
                }
            CompositionLocalProvider(LocalDensity provides limited) {
                LookaheadScope {
                    Box(Modifier.graphicsLayer(scaleX = 0.9f, scaleY = 0.9f)) {
                        LibraryScreenLayout(
                            libraryName = "Library",
                            state = LibraryState(flowOf(PagingData.from(listOf(dummyMovie)))),
                            onItemClick = {},
                            onBack = {},
                            onSortingChange = { _, _ -> },
                        )
                        CollectionScreenLayout("Collection", CollectionState(), {}, {})
                        DownloadsScreenLayout(DownloadsState(isLoading = false), onAction = {})
                        SeerrConnectLayout(ExploreState(), onAction = {}, onBack = {})
                    }
                }
            }
        }

        rule.onNodeWithText("Library").assertExists()
        rule.onNodeWithText("Collection").assertExists()
    }

    @Test
    fun searchAsksTheLibraryAndSeerr() {
        val library = mutableListOf<SearchAction>()
        val requests = mutableListOf<ExploreAction>()
        show {
            SearchScreenLayout(
                state = SearchState(items = listOf(dummyMovie), searched = true),
                exploreState =
                    ExploreState(
                        session = SeerrSession("", "", 1),
                        results = listOf(seerrMovie(1, dummyMovie.id), seerrMovie(2, null)),
                    ),
                onAction = library::add,
                onExploreAction = requests::add,
                onBack = {},
            )
        }

        rule.onNode(hasSetTextAction()).performTextInput("dune")
        rule.mainClock.advanceTimeBy(1_000)
        rule.runOnIdle {
            assertTrue(SearchAction.Search("dune") in library)
            assertTrue(ExploreAction.Search("dune") in requests)
        }
        rule.onNodeWithText("Library 1").assertExists()
        rule.onNodeWithText("Seerr 1").assertExists()
        rule.onNodeWithText("Request 1").assertDoesNotExist()
        rule.onNodeWithText("Request 2").assertExists()

        rule.onNodeWithText("Library 1").performClick()
        rule.onNodeWithText("Request 2").assertDoesNotExist()
    }

    private fun seerrMovie(id: Int, jellyfinId: UUID?) =
        SeerrMedia(
            id = id,
            type = SeerrMediaType.MOVIE,
            title = "Request $id",
            year = "2026",
            overview = null,
            posterUrl = null,
            status = SeerrStatus.NONE,
            jellyfinId = jellyfinId,
        )

    @Test
    fun searchHidesTheFilterWithoutSeerr() {
        show {
            SearchScreenLayout(
                state = SearchState(items = listOf(dummyMovie), searched = true),
                exploreState = ExploreState(),
                onAction = {},
                onExploreAction = {},
                onBack = {},
                initialQuery = "alita",
            )
        }
        rule.onNodeWithText(dummyMovie.name).assertExists()
        rule.onNodeWithText("Library 1").assertDoesNotExist()
    }

    @Test
    fun matchPrefersTheStartOfAWord() {
        assertEquals(6, matchStart("Hydra Dragon", "dr"))
        assertEquals(0, matchStart("Dracula", "dr"))
        assertEquals(2, matchStart("Hydra", "dr"))
        assertEquals(-1, matchStart("Sahara", "dr"))
    }

    @Test
    fun artworkColorTakesTheMostColorfulHue() {
        val blue = 0xFF2060C0.toInt()
        val orange = 0xFFC08040.toInt()
        val gray = 0xFF808080.toInt()
        assertEquals(blue, artworkColor(IntArray(256) { if (it % 4 == 0) orange else blue }))
        assertEquals(null, artworkColor(IntArray(256) { gray }))
    }

    @Test
    fun requestCardsHaveTheSameHeight() {
        val long = "The Further Mis-Adventures of Cliff Booth"
        val modifier = Modifier.width(90.dp).testTag("card")
        show {
            Row {
                RequestCard(
                    SeerrMedia(
                        id = 1,
                        type = SeerrMediaType.MOVIE,
                        title = "Dune",
                        year = "2026",
                        overview = null,
                        posterUrl = null,
                        status = SeerrStatus.NONE,
                    ),
                    onClick = {},
                    modifier = modifier,
                )
                RequestCard(
                    SeerrMedia(
                        id = 2,
                        type = SeerrMediaType.MOVIE,
                        title = long,
                        year = "2026",
                        overview = null,
                        posterUrl = null,
                        status = SeerrStatus.PENDING,
                    ),
                    onClick = {},
                    modifier = modifier,
                )
                RequestCard(
                    SeerrRequest(
                        id = 3,
                        type = SeerrMediaType.TV,
                        title = long,
                        posterUrl = null,
                        seasons = (1..8).toList(),
                        is4k = true,
                        status = SeerrStatus.PENDING,
                    ),
                    onClick = {},
                    modifier = modifier,
                )
                RequestCard(
                    SeerrRequest(
                        id = 4,
                        type = SeerrMediaType.MOVIE,
                        title = "Dune",
                        posterUrl = null,
                        seasons = emptyList(),
                        is4k = false,
                        status = SeerrStatus.NONE,
                    ),
                    onClick = {},
                    modifier = modifier,
                )
            }
        }

        val heights = rule.onAllNodesWithTag("card").fetchSemanticsNodes().map { it.size.height }
        assertEquals(4, heights.size)
        assertEquals(heights.toString(), 1, heights.toSet().size)
        rule.onNodeWithText("4K · Seasons: 1, 2, 3, 4, 5, 6, 7, 8").assertExists()
    }

    @Test
    fun themePickerSavesTheStoredValue() {
        val values = mutableListOf<String?>()
        show {
            SettingsThemeCard(
                preference =
                    PreferenceSelect(
                        nameStringResource = CoreR.string.theme,
                        backendPreference = Preference("", "system"),
                        options = CoreR.array.theme,
                        optionValues = CoreR.array.theme_values,
                        value = "dark",
                    ),
                onUpdate = values::add,
            )
        }

        rule.onNodeWithText("Dark").assertIsSelected()
        rule.onNodeWithText("System").performClick()
        rule.runOnIdle { assertEquals(listOf<String?>("system"), values) }
    }

    @Test
    fun selectedDownloadsAreDeletedTogether() {
        val ready =
            listOf(
                ReadyDownload(dummyMovie.copy(name = "First"), listOf(dummyMovie)),
                ReadyDownload(dummyShow.copy(name = "Second"), listOf(dummyEpisode)),
            )
        val actions = mutableListOf<DownloadsAction>()
        val selecting = mutableListOf<Boolean>()
        show {
            DownloadsScreenLayout(
                state = DownloadsState(isLoading = false, ready = ready),
                onAction = actions::add,
                onSelectingChange = selecting::add,
            )
        }

        rule.onNodeWithText("First").performTouchInput { longClick() }
        rule.onNodeWithText("1 selected").assertExists()
        rule.onNodeWithContentDescription("Select all").performClick()
        rule.onNodeWithText("2 selected").assertExists()
        rule.onNodeWithContentDescription("Delete download").performClick()
        rule.onNodeWithText("Delete 2 downloads?").assertExists()
        rule.onNodeWithText("Remove").performClick()

        rule.runOnIdle {
            assertEquals(listOf<DownloadsAction>(DownloadsAction.OnDeleteClick(ready)), actions)
            assertEquals(listOf(false, true, false), selecting)
        }
        rule.onNodeWithText("2 selected").assertDoesNotExist()
    }

    @Test
    fun aShowOpensToItsEpisodesAndASwipeDeletesOne() {
        val episodes =
            (1..2).map {
                dummyEpisode.copy(id = UUID.randomUUID(), indexNumber = it, name = "E$it")
            }
        val actions = mutableListOf<DownloadsAction>()
        show {
            DownloadsScreenLayout(
                state =
                    DownloadsState(
                        isLoading = false,
                        ready = listOf(ReadyDownload(dummyShow, episodes)),
                    ),
                onAction = actions::add,
            )
        }

        rule.onNodeWithText("E1", substring = true).assertDoesNotExist()
        rule.onNodeWithContentDescription("Episodes of ${dummyShow.name}").performClick()
        rule.onNodeWithText("E1", substring = true).performTouchInput { swipeLeft() }
        rule.runOnIdle {
            assertEquals(
                listOf<DownloadsAction>(
                    DownloadsAction.OnSwipe(ReadyDownload(episodes[0], listOf(episodes[0]))),
                ),
                actions,
            )
        }
    }

    @Test
    fun holdingACardLiftsIt() {
        val lift = LiftState()
        show {
            CompositionLocalProvider(LocalLift provides lift) {
                ItemCard(item = dummyMovie, direction = Direction.VERTICAL, onClick = {})
            }
        }
        rule.onNodeWithText(dummyMovie.name).performTouchInput { longClick() }
        rule.runOnIdle { assertEquals(dummyMovie, lift.lifted?.item) }
    }

    @Test
    fun languageSearchFiltersTheOptions() {
        val values = mutableListOf<String?>()
        show {
            SettingsSelectCard(
                preference =
                    PreferenceSelect(
                        nameStringResource = CoreR.string.settings_preferred_audio_language,
                        backendPreference = Preference("", null),
                        options = CoreR.array.languages,
                        optionValues = CoreR.array.languages_values,
                        optionsIncludeNull = true,
                        value = "abk",
                    ),
                onUpdate = values::add,
            )
        }

        rule.onNodeWithText("Preferred audio language").performClick()
        rule.onNode(hasSetTextAction()).performTextInput("ukrain")
        rule.onNodeWithText("1 option").assertExists()
        rule.onNodeWithText("Afar").assertDoesNotExist()
        rule.onNodeWithText("Ukrainian").performClick()

        rule.runOnIdle { assertEquals(listOf<String?>("ukr"), values) }
        rule.onNode(hasSetTextAction()).assertDoesNotExist()
    }

    @Test
    fun segmentTypesApplyAtOnce() {
        val values = mutableListOf<Set<String>>()
        show {
            SettingsMultiSelectCard(
                preference =
                    PreferenceMultiSelect(
                        nameStringResource =
                            CoreR.string.pref_player_media_segments_skip_button_type,
                        backendPreference = Preference("", emptySet()),
                        options = CoreR.array.media_segments_type,
                        optionValues = CoreR.array.media_segments_type_values,
                    ),
                onUpdate = values::add,
            )
        }

        rule.onNodeWithText("Segment type to display the skip button").performClick()
        rule.onNodeWithText("Intro").performClick()
        rule.onNodeWithText("Outro").performClick()

        rule.runOnIdle { assertEquals(listOf(setOf("INTRO"), setOf("INTRO", "OUTRO")), values) }
    }

    @Test
    fun homeShowsAnErrorAboveTheLoadedSections() {
        val loaded =
            HomeState(
                suggestionsSection = dummyHomeSuggestions,
                resumeSection = dummyHomeSection,
                views = listOf(dummyHomeView),
            )
        var state by mutableStateOf(loaded)
        show { HomeScreenLayout(state = state, onAction = {}) }
        rule.onNodeWithText("Error loading data").assertDoesNotExist()

        state = loaded.copy(error = Exception("Timeout"))

        rule.onNodeWithText("Error loading data").assertIsDisplayed()
    }
}
