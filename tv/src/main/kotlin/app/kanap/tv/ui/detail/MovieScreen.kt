package app.kanap.tv.ui.detail

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import app.kanap.core.R as CoreR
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
            when (action) {
                is MovieAction.Play -> {
                    navigateToPlayer(movieId)
                }
                else -> Unit
            }
            viewModel.onAction(action)
        },
    )
}

@Composable
private fun MovieScreenLayout(state: MovieState, onAction: (MovieAction) -> Unit) {
    val focusRequester = remember { FocusRequester() }
    val configuration = LocalConfiguration.current
    val locale = configuration.locales.get(0)

    Box(modifier = Modifier.fillMaxSize()) {
        state.movie?.let { movie ->
            DetailBackdrop(backdrop = movie.images.backdrop) {
                Column(
                    modifier =
                        Modifier.padding(
                            start = Space.S24 * 2,
                            end = Space.S24 * 2,
                        ),
                ) {
                    Spacer(modifier = Modifier.height(112.dp))
                    DetailTitle(name = movie.name, originalTitle = movie.originalTitle)
                    Spacer(modifier = Modifier.height(Space.S8))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(Space.S8),
                    ) {
                        movie.premiereDate?.let { premiereDate ->
                            Text(
                                text = premiereDate.format(),
                                style = MaterialTheme.typography.labelMedium,
                            )
                        }
                        DetailMetadata(
                            runtimeTicks = movie.runtimeTicks,
                            officialRating = movie.officialRating,
                            communityRating = movie.communityRating,
                            locale = locale,
                        )
                    }
                    Spacer(modifier = Modifier.height(Space.S16))
                    DetailOverview(overview = movie.overview)
                    Spacer(modifier = Modifier.height(Space.S24))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(Space.S16),
                    ) {
                        DetailButton(
                            onClick = { onAction(MovieAction.Play(startFromBeginning = false)) },
                            icon = CoreR.drawable.ic_play,
                            text = CoreR.string.play,
                            modifier = Modifier.focusRequester(focusRequester),
                        )
                        movie.trailer?.let { trailerUri ->
                            DetailButton(
                                onClick = { onAction(MovieAction.PlayTrailer(trailerUri)) },
                                icon = CoreR.drawable.ic_film,
                                text = CoreR.string.watch_trailer,
                            )
                        }
                        DetailToggleButton(
                            onClick = {
                                when (movie.played) {
                                    true -> onAction(MovieAction.UnmarkAsPlayed)
                                    false -> onAction(MovieAction.MarkAsPlayed)
                                }
                            },
                            icon = CoreR.drawable.ic_check,
                            text =
                                if (movie.played) CoreR.string.unmark_as_played
                                else CoreR.string.mark_as_played,
                            active = movie.played,
                        )
                        DetailToggleButton(
                            onClick = {
                                when (movie.favorite) {
                                    true -> onAction(MovieAction.UnmarkAsFavorite)
                                    false -> onAction(MovieAction.MarkAsFavorite)
                                }
                            },
                            icon =
                                if (movie.favorite) CoreR.drawable.ic_heart_filled
                                else CoreR.drawable.ic_heart,
                            text =
                                if (movie.favorite) CoreR.string.remove_from_favorites
                                else CoreR.string.add_to_favorites,
                            active = movie.favorite,
                        )
                    }
                    Spacer(modifier = Modifier.height(Space.S24))
                    DetailCredits(
                        genres = movie.genres,
                        director = state.director,
                        writers = state.writers,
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
