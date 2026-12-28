package app.kanap.tv.ui.detail

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import app.kanap.preview.dummyMovie
import app.kanap.preview.dummyVideoMetadata
import app.kanap.tv.ui.components.KanapTheme
import app.kanap.util.format
import app.kanap.viewmodel.detail.MovieAction
import app.kanap.viewmodel.detail.MovieState
import app.kanap.viewmodel.detail.MovieViewModel
import app.kit.theme.Space
import java.util.UUID

@Composable
fun MovieScreen(
    movieId: UUID,
    navigateToPlayer: (itemId: UUID) -> Unit,
    viewModel: MovieViewModel = viewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    LaunchedEffect(true) { viewModel.loadMovie(movieId = movieId) }

    MovieScreenLayout(
        state = state,
        onAction = { action ->
            if (action is MovieAction.Play) navigateToPlayer(movieId)
            viewModel.onAction(action)
        },
    )
}

@Composable
private fun MovieScreenLayout(state: MovieState, onAction: (MovieAction) -> Unit) {
    val focusRequester = remember { FocusRequester() }

    Box(modifier = Modifier.fillMaxSize()) {
        state.movie?.let { movie ->
            DetailBackdrop(backdrop = movie.images.backdrop) {
                Column(modifier = Modifier.padding(horizontal = Space.S24 * 2)) {
                    Spacer(modifier = Modifier.height(112.dp))
                    DetailHeader(
                        item = movie,
                        date = movie.premiereDate?.format(),
                        officialRating = movie.officialRating,
                        communityRating = movie.communityRating,
                        trailer = movie.trailer,
                        genres = movie.genres,
                        director = state.director,
                        writers = state.writers,
                        focusRequester = focusRequester,
                        onPlayClick = { onAction(MovieAction.Play()) },
                        onTrailerClick = { onAction(MovieAction.PlayTrailer(it)) },
                        onPlayedClick = {
                            onAction(
                                if (movie.played) MovieAction.UnmarkAsPlayed
                                else MovieAction.MarkAsPlayed,
                            )
                        },
                        onFavoriteClick = {
                            onAction(
                                if (movie.favorite) MovieAction.UnmarkAsFavorite
                                else MovieAction.MarkAsFavorite,
                            )
                        },
                    )
                }
            }

            LaunchedEffect(true) { focusRequester.requestFocus() }
        } ?: run { CircularProgressIndicator(modifier = Modifier.align(Alignment.Center)) }
    }
}

@Preview(device = "id:tv_1080p")
@Composable
private fun MovieScreenLayoutPreview() {
    KanapTheme {
        MovieScreenLayout(
            state = MovieState(movie = dummyMovie, videoMetadata = dummyVideoMetadata),
            onAction = {},
        )
    }
}
