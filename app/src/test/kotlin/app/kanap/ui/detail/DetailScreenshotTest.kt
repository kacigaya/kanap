package app.kanap.ui.detail

import android.app.DownloadManager
import androidx.compose.runtime.Composable
import app.kanap.data.model.KanapMovie
import app.kanap.fixtures.ScreenshotTestBase
import app.kanap.fixtures.startedEpisode
import app.kanap.fixtures.startedMovie
import app.kanap.preview.dummyMovies
import app.kanap.preview.dummyPersonDetail
import app.kanap.preview.dummySeason
import app.kanap.preview.dummyShow
import app.kanap.preview.dummyVideoMetadata
import app.kanap.viewmodel.detail.MovieState
import app.kanap.viewmodel.detail.PersonState
import app.kanap.viewmodel.detail.SeasonState
import app.kanap.viewmodel.detail.ShowState
import app.kanap.viewmodel.downloads.DownloaderState
import org.junit.Test
import org.robolectric.annotation.Config

class DetailScreenshotTest : ScreenshotTestBase("detail") {
    @Test fun movieLight() = capture("movie-light") { Movie() }

    @Test @Config(qualifiers = "+night") fun movieDark() = capture("movie-dark") { Movie() }

    @Test fun showLight() = capture("show-light") { Show() }

    @Test @Config(qualifiers = "+night") fun showDark() = capture("show-dark") { Show() }

    @Test fun movieNewLight() = capture("movie-new-light") { NewMovie() }

    @Test
    @Config(qualifiers = "+night")
    fun movieNewDark() = capture("movie-new-dark") { NewMovie() }

    @Test @Config(fontScale = 2f) fun movieFont200() = capture("movie-font200") { Movie() }

    @Test @Config(fontScale = 2f) fun showFont200() = capture("show-font200") { Show() }

    @Test
    @Config(qualifiers = "en-rUS-w1280dp-h800dp-xhdpi")
    fun movieWide() = capture("movie-wide") { Movie() }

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
}
