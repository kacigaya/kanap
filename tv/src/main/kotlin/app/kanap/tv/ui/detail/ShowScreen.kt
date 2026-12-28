package app.kanap.tv.ui.detail

import android.view.KeyEvent
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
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
import androidx.compose.ui.platform.LocalConfiguration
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
import app.kanap.data.model.KanapItem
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
    navigateToItem: (item: KanapItem) -> Unit,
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
                is ShowAction.Play -> {
                    navigateToPlayer(showId)
                }
                is ShowAction.PlayTrailer -> {
                    try {
                        uriHandler.openUri(action.trailer)
                    } catch (e: IllegalArgumentException) {
                        Toast.makeText(context, e.localizedMessage, Toast.LENGTH_SHORT).show()
                    }
                }
                is ShowAction.NavigateToItem -> navigateToItem(action.item)
                else -> Unit
            }
            viewModel.onAction(action)
        },
    )
}

@Composable
private fun ShowScreenLayout(state: ShowState, onAction: (ShowAction) -> Unit) {
    val focusRequester = remember { FocusRequester() }
    val configuration = LocalConfiguration.current
    val locale = configuration.locales.get(0)

    val listState = rememberLazyListState()
    val listSize = remember { mutableIntStateOf(2) }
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
                                KeyEvent.KEYCODE_DPAD_DOWN -> {
                                    currentIndex =
                                        (++currentIndex).coerceIn(0, listSize.intValue - 1)
                                }

                                KeyEvent.KEYCODE_DPAD_UP -> {
                                    currentIndex =
                                        (--currentIndex).coerceIn(0, listSize.intValue - 1)
                                }
                            }
                            false
                        },
                ) {
                    item {
                        Column(
                            modifier =
                                Modifier.padding(
                                    start = Space.S24 * 2,
                                    end = Space.S24 * 2,
                                ),
                        ) {
                            DetailTitle(name = show.name, originalTitle = show.originalTitle)
                            Spacer(modifier = Modifier.height(Space.S8))
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(Space.S8),
                            ) {
                                Text(
                                    text = getShowDateString(show),
                                    style = MaterialTheme.typography.labelMedium,
                                )
                                DetailMetadata(
                                    runtimeTicks = show.runtimeTicks,
                                    officialRating = show.officialRating,
                                    communityRating = show.communityRating,
                                    locale = locale,
                                )
                            }
                            Spacer(modifier = Modifier.height(Space.S16))
                            DetailOverview(overview = show.overview)
                            Spacer(modifier = Modifier.height(Space.S24))
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(Space.S16),
                            ) {
                                DetailButton(
                                    onClick = { onAction(ShowAction.Play()) },
                                    icon = CoreR.drawable.ic_play,
                                    text = CoreR.string.play,
                                    modifier = Modifier.focusRequester(focusRequester),
                                )
                                show.trailer?.let { trailerUri ->
                                    DetailButton(
                                        onClick = { onAction(ShowAction.PlayTrailer(trailerUri)) },
                                        icon = CoreR.drawable.ic_film,
                                        text = CoreR.string.watch_trailer,
                                    )
                                }
                                DetailToggleButton(
                                    onClick = {
                                        when (show.played) {
                                            true -> onAction(ShowAction.UnmarkAsPlayed)
                                            false -> onAction(ShowAction.MarkAsPlayed)
                                        }
                                    },
                                    icon = CoreR.drawable.ic_check,
                                    text =
                                        if (show.played) CoreR.string.unmark_as_played
                                        else CoreR.string.mark_as_played,
                                    active = show.played,
                                )
                                DetailToggleButton(
                                    onClick = {
                                        when (show.favorite) {
                                            true -> onAction(ShowAction.UnmarkAsFavorite)
                                            false -> onAction(ShowAction.MarkAsFavorite)
                                        }
                                    },
                                    icon =
                                        if (show.favorite) CoreR.drawable.ic_heart_filled
                                        else CoreR.drawable.ic_heart,
                                    text =
                                        if (show.favorite) CoreR.string.remove_from_favorites
                                        else CoreR.string.add_to_favorites,
                                    active = show.favorite,
                                )
                            }
                            Spacer(modifier = Modifier.height(Space.S24))
                            DetailCredits(
                                genres = show.genres,
                                director = state.director,
                                writers = state.writers,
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
