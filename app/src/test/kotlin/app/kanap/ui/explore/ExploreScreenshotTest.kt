package app.kanap.ui.explore

import androidx.compose.runtime.Composable
import app.kanap.data.seerr.SeerrSeason
import app.kanap.data.seerr.SeerrStatus
import app.kanap.fixtures.ScreenshotTestBase
import app.kanap.fixtures.media
import app.kanap.viewmodel.ExploreState
import app.kanap.viewmodel.RequestSheetState
import org.junit.Test
import org.robolectric.annotation.Config

class ExploreScreenshotTest : ScreenshotTestBase("explore") {
    @Test fun requestSheetLight() = capture("request-sheet-light") { Sheet() }

    @Test
    @Config(qualifiers = "+night")
    fun requestSheetDark() = capture("request-sheet-dark") { Sheet() }

    @Test
    @Config(fontScale = 2f)
    fun requestSheetFont200() = capture("request-sheet-font200") { Sheet() }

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
}
