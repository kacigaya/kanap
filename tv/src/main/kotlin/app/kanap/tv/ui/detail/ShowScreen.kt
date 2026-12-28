package app.kanap.tv.ui.detail

import android.view.KeyEvent
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.nativeKeyCode
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import app.kanap.core.R as CoreR
import app.kanap.preview.dummyEpisode
import app.kanap.preview.dummyShow
import app.kanap.tv.ui.components.Direction
import app.kanap.tv.ui.components.ItemCard
import app.kanap.tv.ui.components.KanapTheme
import app.kanap.util.getShowDateString
import app.kanap.viewmodel.detail.ShowAction
import app.kanap.viewmodel.detail.ShowState
import app.kanap.viewmodel.detail.ShowViewModel
import app.kit.theme.Space
import java.util.UUID

@Composable
fun ShowScreen(
    showId: UUID,
    navigateToSeason: (itemId: UUID) -> Unit,
    navigateToPlayer: (itemId: UUID) -> Unit,
    viewModel: ShowViewModel = viewModel(),
) {
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current

    val state by viewModel.state.collectAsStateWithLifecycle()

    LaunchedEffect(true) { viewModel.loadShow(showId) }

    ShowScreenLayout(
        state = state,
        onAction = { action ->
            when (action) {
                is ShowAction.Play -> navigateToPlayer(showId)
                is ShowAction.PlayTrailer -> {
                    try {
                        uriHandler.openUri(action.trailer)
                    } catch (e: IllegalArgumentException) {
                        Toast.makeText(context, e.localizedMessage, Toast.LENGTH_SHORT).show()
                    }
                }
                is ShowAction.NavigateToItem -> navigateToSeason(action.item.id)
                else -> Unit
            }
            viewModel.onAction(action)
        },
    )
}

@Composable
private fun ShowScreenLayout(state: ShowState, onAction: (ShowAction) -> Unit) {
    val focusRequester = remember { FocusRequester() }

    val listState = rememberLazyListState()
    var currentIndex by remember { mutableIntStateOf(0) }

    LaunchedEffect(currentIndex) { listState.animateScrollToItem(currentIndex) }
    Box(modifier = Modifier.fillMaxSize()) {
        state.show?.let { show ->
            DetailBackdrop(backdrop = show.images.backdrop) {
                LazyColumn(
                    state = listState,
                    contentPadding = PaddingValues(top = 112.dp, bottom = Space.S32),
                    verticalArrangement = Arrangement.spacedBy(Space.S16),
                    userScrollEnabled = false,
                    modifier =
                        Modifier.onPreviewKeyEvent { keyEvent ->
                            when (keyEvent.key.nativeKeyCode) {
                                KeyEvent.KEYCODE_DPAD_DOWN -> currentIndex = 1
                                KeyEvent.KEYCODE_DPAD_UP -> currentIndex = 0
                            }
                            false
                        },
                ) {
                    item {
                        Column(modifier = Modifier.padding(horizontal = Space.S24 * 2)) {
                            DetailHeader(
                                item = show,
                                date = getShowDateString(show),
                                officialRating = show.officialRating,
                                communityRating = show.communityRating,
                                trailer = show.trailer,
                                genres = show.genres,
                                director = state.director,
                                writers = state.writers,
                                focusRequester = focusRequester,
                                onPlayClick = { onAction(ShowAction.Play()) },
                                onTrailerClick = { onAction(ShowAction.PlayTrailer(it)) },
                                onPlayedClick = {
                                    onAction(
                                        if (show.played) ShowAction.UnmarkAsPlayed
                                        else ShowAction.MarkAsPlayed,
                                    )
                                },
                                onFavoriteClick = {
                                    onAction(
                                        if (show.favorite) ShowAction.UnmarkAsFavorite
                                        else ShowAction.MarkAsFavorite,
                                    )
                                },
                            )
                            Spacer(modifier = Modifier.height(Space.S32))
                            Text(
                                text = stringResource(id = CoreR.string.seasons),
                                style = MaterialTheme.typography.headlineMedium,
                            )
                        }
                    }
                    item {
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(Space.S24),
                            contentPadding = PaddingValues(horizontal = Space.S24 * 2),
                        ) {
                            items(state.seasons) { season ->
                                ItemCard(
                                    item = season,
                                    direction = Direction.VERTICAL,
                                    onClick = { onAction(ShowAction.NavigateToItem(season)) },
                                )
                            }
                        }
                    }
                }
            }

            LaunchedEffect(true) { focusRequester.requestFocus() }
        } ?: run { CircularProgressIndicator(modifier = Modifier.align(Alignment.Center)) }
    }
}

@Preview(device = "id:tv_1080p")
@Composable
private fun ShowScreenLayoutPreview() {
    KanapTheme {
        ShowScreenLayout(state = ShowState(show = dummyShow, nextUp = dummyEpisode), onAction = {})
    }
}
