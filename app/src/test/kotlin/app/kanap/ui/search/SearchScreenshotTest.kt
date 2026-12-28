package app.kanap.ui.search

import androidx.compose.runtime.Composable
import app.kanap.data.seerr.SeerrSession
import app.kanap.fixtures.ScreenshotTestBase
import app.kanap.fixtures.media
import app.kanap.fixtures.startedMovie
import app.kanap.preview.dummyShow
import app.kanap.viewmodel.ExploreState
import app.kanap.viewmodel.SearchState
import org.junit.Test
import org.robolectric.annotation.Config

class SearchScreenshotTest : ScreenshotTestBase("search") {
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
}
