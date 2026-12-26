package app.kanap.ui

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.width
import androidx.compose.material3.SearchBarValue
import androidx.compose.material3.rememberSearchBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import androidx.paging.PagingData
import app.kanap.core.R as CoreR
import app.kanap.data.KanapItem
import app.kanap.data.Preference
import app.kanap.data.SeerrMedia
import app.kanap.data.SeerrMediaType
import app.kanap.data.SeerrRequest
import app.kanap.data.SeerrSession
import app.kanap.data.SeerrStatus
import app.kanap.data.SortBy
import app.kanap.data.SortOrder
import app.kanap.preview.dummyEpisode
import app.kanap.preview.dummyHomeSection
import app.kanap.preview.dummyHomeSuggestions
import app.kanap.preview.dummyHomeView
import app.kanap.preview.dummyMovie
import app.kanap.preview.dummyShow
import app.kanap.viewmodel.DownloadsAction
import app.kanap.viewmodel.DownloadsState
import app.kanap.viewmodel.ExploreAction
import app.kanap.viewmodel.ExploreState
import app.kanap.viewmodel.HomeState
import app.kanap.viewmodel.LibraryAction
import app.kanap.viewmodel.LibraryState
import app.kanap.viewmodel.PreferenceMultiSelect
import app.kanap.viewmodel.PreferenceSelect
import app.kanap.viewmodel.ReadyDownload
import app.kanap.viewmodel.SearchAction
import app.kanap.viewmodel.SearchState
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
                    ),
                onAction = actions::add,
            )
        }

        rule.onNodeWithContentDescription("Play").performClick()
        rule.onNodeWithContentDescription("Fast forward").performClick()
        rule.onNodeWithContentDescription("Next").assertDoesNotExist()
        rule.onNodeWithContentDescription("Speed, audio and subtitles").performClick()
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
                    PlayerControlsAction.Options,
                    PlayerControlsAction.ScrubStart,
                    PlayerControlsAction.Seek(50_000),
                ),
                actions,
            )
        }
    }

    @Test
    fun sortMenuChangesOneSettingAtATime() {
        val actions = mutableListOf<LibraryAction>()
        show {
            LibraryScreenLayout(
                libraryName = "Movies",
                state =
                    LibraryState(
                        items = flowOf(PagingData.empty<KanapItem>()),
                        sortBy = SortBy.NAME,
                        sortOrder = SortOrder.DESCENDING,
                    ),
                onAction = actions::add,
            )
        }

        rule.onNodeWithContentDescription("Sort by").performClick()
        rule.onNodeWithText("Title").assertIsSelected()
        rule.onNodeWithText("Release Date").performClick()

        rule.runOnIdle {
            assertEquals(
                listOf<LibraryAction>(
                    LibraryAction.ChangeSorting(SortBy.RELEASE_DATE, SortOrder.DESCENDING),
                ),
                actions,
            )
        }
    }

    @Test
    fun searchKeepsTheTextWhenTheScopeChanges() {
        val library = mutableListOf<SearchAction>()
        val requests = mutableListOf<ExploreAction>()
        show {
            SearchBarForTest(
                exploreState = ExploreState(session = SeerrSession("", "", 1)),
                onSearchAction = library::add,
                onExploreAction = requests::add,
            )
        }

        rule.onNode(hasSetTextAction() and hasAnyAncestor(isDialog())).performTextInput("dune")
        rule.waitForIdle()
        rule.mainClock.advanceTimeBy(1_000)
        rule.runOnIdle {
            assertTrue(SearchAction.Search("dune") in library)
            assertTrue(ExploreAction.Search("dune") !in requests)
        }

        rule.onNodeWithText("To request").performClick()
        rule.waitForIdle()
        rule.mainClock.advanceTimeBy(1_000)
        rule.runOnIdle { assertTrue(ExploreAction.Search("dune") in requests) }
    }

    @Test
    fun searchHidesTheScopesWithoutSeerr() {
        show { SearchBarForTest(ExploreState(), {}, {}) }
        rule.onNode(hasSetTextAction() and hasAnyAncestor(isDialog())).assertExists()
        rule.onNodeWithText("To request").assertDoesNotExist()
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

    @Composable
    private fun SearchBarForTest(
        exploreState: ExploreState,
        onSearchAction: (SearchAction) -> Unit,
        onExploreAction: (ExploreAction) -> Unit,
    ) =
        KanapSearchBar(
            searchBarState = rememberSearchBarState(initialValue = SearchBarValue.Expanded),
            startScope = SearchScope.LIBRARY,
            searchState = SearchState(),
            onSearchAction = onSearchAction,
            exploreState = exploreState,
            onExploreAction = onExploreAction,
        )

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
