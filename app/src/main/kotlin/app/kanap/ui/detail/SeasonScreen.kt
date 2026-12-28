package app.kanap.ui.detail

import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewScreenSizes
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import app.kanap.PlayerActivity
import app.kanap.data.model.KanapItem
import app.kanap.data.model.KanapSeason
import app.kanap.preview.dummySeason
import app.kanap.ui.components.HeaderTitle
import app.kanap.ui.components.openedItem
import app.kanap.ui.components.rememberSafePadding
import app.kanap.ui.theme.KanapTheme
import app.kanap.ui.theme.rememberArtworkColor
import app.kanap.viewmodel.detail.SeasonAction
import app.kanap.viewmodel.detail.SeasonState
import app.kanap.viewmodel.detail.SeasonViewModel
import app.kit.theme.Space
import java.util.UUID
import org.jellyfin.sdk.model.api.BaseItemKind

@Composable
fun SeasonScreen(
    seasonId: UUID,
    navigateBack: () -> Unit,
    navigateHome: () -> Unit,
    navigateToItem: (item: KanapItem) -> Unit,
    navigateToSeries: (seriesId: UUID) -> Unit,
    viewModel: SeasonViewModel = viewModel(),
) {
    val context = LocalContext.current
    val state by viewModel.state.collectAsStateWithLifecycle()

    LaunchedEffect(true) { viewModel.loadSeason(seasonId = seasonId) }

    SeasonScreenLayout(
        state = state.copy(season = state.season ?: openedItem<KanapSeason>(seasonId)),
        onAction = { action ->
            when (action) {
                is SeasonAction.Play -> {
                    val intent = Intent(context, PlayerActivity::class.java)
                    intent.putExtra("itemId", seasonId.toString())
                    intent.putExtra("itemKind", BaseItemKind.SEASON.serialName)
                    context.startActivity(intent)
                }
                is SeasonAction.OnBackClick -> navigateBack()
                is SeasonAction.OnHomeClick -> navigateHome()
                is SeasonAction.NavigateToItem -> navigateToItem(action.item)
                is SeasonAction.NavigateToSeries -> navigateToSeries(action.seriesId)
                else -> Unit
            }
            viewModel.onAction(action)
        },
    )
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun SeasonScreenLayout(state: SeasonState, onAction: (SeasonAction) -> Unit) {
    val safePadding = rememberSafePadding()

    val paddingStart = safePadding.start + Space.S24
    val paddingEnd = safePadding.end + Space.S24
    val paddingBottom = safePadding.bottom + Space.S24

    val lazyListState = rememberLazyListState()
    val scroll = {
        if (lazyListState.firstVisibleItemIndex > 0) Int.MAX_VALUE
        else lazyListState.firstVisibleItemScrollOffset
    }
    val color = rememberArtworkColor(state.season?.id)

    Box(modifier = Modifier.fillMaxSize()) {
        state.season?.let { season ->
            LazyColumn(
                modifier = Modifier.fillMaxWidth(),
                state = lazyListState,
                contentPadding = PaddingValues(bottom = paddingBottom),
                verticalArrangement = Arrangement.spacedBy(Space.S24),
            ) {
                item {
                    ItemHeader(
                        item = season,
                        scroll = scroll,
                        onColor = { color.value = it },
                        content = {
                            Column(verticalArrangement = Arrangement.spacedBy(Space.S8)) {
                                HeaderTitle(
                                    title = season.seriesName,
                                    logo = season.images.showLogo,
                                )
                            }
                        },
                    )
                    ItemSheet(
                        item = season,
                        color = color.value,
                        details = {
                            Text(
                                text = season.name,
                                overflow = TextOverflow.Ellipsis,
                                maxLines = 2,
                                style = MaterialTheme.typography.headlineSmallEmphasized,
                            )
                        },
                    ) {
                        ItemButtonsBar(
                            item = season,
                            onPlayClick = { startFromBeginning ->
                                onAction(SeasonAction.Play(startFromBeginning = startFromBeginning))
                            },
                            onPlayedChange = { played ->
                                onAction(
                                    if (played) SeasonAction.MarkAsPlayed
                                    else SeasonAction.UnmarkAsPlayed,
                                )
                            },
                            onFavoriteChange = { favorite ->
                                onAction(
                                    if (favorite) SeasonAction.MarkAsFavorite
                                    else SeasonAction.UnmarkAsFavorite,
                                )
                            },
                            modifier =
                                Modifier.padding(start = paddingStart, end = paddingEnd)
                                    .fillMaxWidth(),
                            canPlay = state.episodes.isNotEmpty(),
                        )
                    }
                }
                items(items = state.episodes, key = { episode -> episode.id }) { episode ->
                    EpisodeCard(
                        episode = episode,
                        onClick = { onAction(SeasonAction.NavigateToItem(episode)) },
                        modifier = Modifier.padding(start = paddingStart, end = paddingEnd),
                    )
                }
            }
        } ?: DetailsSkeleton()

        ItemTopBar(
            scroll = scroll,
            onBackClick = { onAction(SeasonAction.OnBackClick) },
            onHomeClick = { onAction(SeasonAction.OnHomeClick) },
        ) { colors ->
            state.season?.let { season ->
                Button(
                    shapes = ButtonDefaults.shapes(),
                    onClick = { onAction(SeasonAction.NavigateToSeries(season.seriesId)) },
                    colors = colors,
                ) {
                    Text(text = season.seriesName, overflow = TextOverflow.Ellipsis, maxLines = 1)
                }
            }
        }
    }
}

@PreviewScreenSizes
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun SeasonScreenLayoutPreview() {
    KanapTheme { SeasonScreenLayout(state = SeasonState(season = dummySeason), onAction = {}) }
}
