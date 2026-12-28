package app.kanap.ui.downloads

import android.app.DownloadManager
import androidx.compose.runtime.Composable
import app.kanap.data.model.KanapSource
import app.kanap.data.model.KanapSourceType
import app.kanap.download.DownloadProgress
import app.kanap.fixtures.ScreenshotTestBase
import app.kanap.fixtures.startedMovie
import app.kanap.preview.dummyMovie
import app.kanap.preview.dummyShow
import app.kanap.viewmodel.downloads.ActiveDownload
import app.kanap.viewmodel.downloads.DownloadsState
import app.kanap.viewmodel.downloads.ReadyDownload
import app.kanap.viewmodel.downloads.StorageSpace
import java.util.UUID
import org.junit.Test
import org.robolectric.annotation.Config

class DownloadsScreenshotTest : ScreenshotTestBase("downloads") {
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
    @Config(fontScale = 2f)
    fun downloadsFont200() = capture("downloads-font200") { Downloads() }

    @Test
    @Config(qualifiers = "en-rUS-w1280dp-h800dp-xhdpi")
    fun downloadsWide() = capture("downloads-wide") { Downloads() }

    @Test
    fun downloadsEmptyLight() =
        capture("downloads-empty-light") {
            DownloadsScreenLayout(state = DownloadsState(isLoading = false), onAction = {})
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
}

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
