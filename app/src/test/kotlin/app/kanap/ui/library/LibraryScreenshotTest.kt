package app.kanap.ui.library

import androidx.compose.runtime.Composable
import androidx.paging.PagingData
import app.kanap.data.model.KanapItem
import app.kanap.data.seerr.SeerrDiscovery
import app.kanap.data.seerr.SeerrMediaType
import app.kanap.data.seerr.SeerrRequest
import app.kanap.data.seerr.SeerrSession
import app.kanap.data.seerr.SeerrStatus
import app.kanap.fixtures.ScreenshotTestBase
import app.kanap.fixtures.media
import app.kanap.fixtures.suggestions
import app.kanap.preview.dummyCollections
import app.kanap.viewmodel.ExploreState
import app.kanap.viewmodel.library.LibraryState
import app.kanap.viewmodel.library.MediaState
import com.mikepenz.aboutlibraries.entity.Library
import kotlinx.coroutines.flow.flowOf
import org.junit.Test
import org.robolectric.annotation.Config

class LibraryScreenshotTest : ScreenshotTestBase("library") {
    @Test fun exploreLight() = capture("explore-light") { Explore() }

    @Test @Config(qualifiers = "+night") fun exploreDark() = capture("explore-dark") { Explore() }

    @Test @Config(fontScale = 2f) fun exploreFont200() = capture("explore-font200") { Explore() }

    @Test
    @Config(qualifiers = "en-rUS-w1280dp-h800dp-xhdpi")
    fun exploreWide() = capture("explore-wide") { Explore() }

    @Test @Config(qualifiers = "+night") fun libraryDark() = capture("library-dark") { Library() }

    @Test
    @Config(qualifiers = "+night")
    fun mediaDark() = capture("media-dark") { Media(MediaState(libraries = dummyCollections)) }

    @Test
    fun mediaErrorLight() =
        capture("media-error-light") { Media(MediaState(error = Exception("Timeout"))) }

    @Composable
    private fun Library() =
        LibraryScreenLayout(
            libraryName = "Movies",
            state = LibraryState(items = flowOf(PagingData.from<KanapItem>(suggestions))),
            onItemClick = {},
            onBack = {},
            onSortingChange = { _, _ -> },
        )

    @Composable
    private fun Media(state: MediaState, exploreState: ExploreState = ExploreState()) =
        MediaScreenLayout(
            state = state,
            exploreState = exploreState,
            onItemClick = {},
            onFavoritesClick = {},
            onRetryClick = {},
            onExploreAction = {},
            onConnectClick = {},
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
}
