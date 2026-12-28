package app.kanap.ui.detail

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewScreenSizes
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import app.kanap.core.R as CoreR
import app.kanap.data.model.KanapItem
import app.kanap.data.model.KanapShow
import app.kanap.preview.dummyShow
import app.kanap.ui.components.openedItem
import app.kanap.ui.components.runtimeText
import app.kanap.ui.theme.KanapTheme
import app.kanap.util.getShowDateString
import app.kanap.viewmodel.detail.ShowAction
import app.kanap.viewmodel.detail.ShowState
import app.kanap.viewmodel.detail.ShowViewModel
import app.kit.theme.Space
import java.util.UUID

@Composable
fun ShowScreen(
    showId: UUID,
    navigateBack: () -> Unit,
    navigateHome: () -> Unit,
    navigateToItem: (item: KanapItem) -> Unit,
    navigateToPerson: (personId: UUID) -> Unit,
    viewModel: ShowViewModel = viewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    LaunchedEffect(true) { viewModel.loadShow(showId = showId) }

    ShowScreenLayout(
        state = state.copy(show = state.show ?: openedItem<KanapShow>(showId)),
        onAction = { action ->
            when (action) {
                is ShowAction.OnBackClick -> navigateBack()
                is ShowAction.OnHomeClick -> navigateHome()
                is ShowAction.NavigateToItem -> navigateToItem(action.item)
                is ShowAction.NavigateToPerson -> navigateToPerson(action.personId)
                else -> Unit
            }
            viewModel.onAction(action)
        },
    )
}

@Composable
internal fun ShowScreenLayout(state: ShowState, onAction: (ShowAction) -> Unit) {
    ItemPage(
        item = state.show,
        title = state.show?.name,
        onBackClick = { onAction(ShowAction.OnBackClick) },
        onHomeClick = { onAction(ShowAction.OnHomeClick) },
        actors = state.actors,
        onActorClick = { personId -> onAction(ShowAction.NavigateToPerson(personId)) },
        details = { show ->
            DetailsRow(
                details =
                    listOfNotNull(
                        getShowDateString(show),
                        runtimeText(show.runtimeTicks),
                        state.seasons.size
                            .takeIf { it > 0 }
                            ?.let { pluralStringResource(CoreR.plurals.season_count, it, it) },
                        show.officialRating,
                    ),
                rating = show.communityRating,
            )
        },
        buttons = { show ->
            state.nextUp?.let { nextUp ->
                NextUpRow(
                    episode = nextUp,
                    onClick = { onAction(ShowAction.NavigateToItem(nextUp)) },
                    modifier = Modifier.widthIn(max = 480.dp),
                )
            }
            ItemButtonsBar(
                item = show,
                nextUp = state.nextUp,
                onPlayedChange = { played ->
                    onAction(if (played) ShowAction.MarkAsPlayed else ShowAction.UnmarkAsPlayed)
                },
                onFavoriteChange = { favorite ->
                    onAction(
                        if (favorite) ShowAction.MarkAsFavorite else ShowAction.UnmarkAsFavorite,
                    )
                },
                canPlay = state.seasons.isNotEmpty(),
            )
        },
        credits = { show ->
            InfoText(genres = show.genres, director = state.director, writers = state.writers)
        },
        rows = { sides ->
            ItemCardRow(
                title = stringResource(CoreR.string.seasons),
                items = state.seasons,
                contentPadding = sides,
                onItemClick = { season -> onAction(ShowAction.NavigateToItem(season)) },
                modifier = Modifier.padding(bottom = Space.S16),
            )
        },
    )
}

@PreviewScreenSizes
@Composable
private fun EpisodeScreenLayoutPreview() {
    KanapTheme { ShowScreenLayout(state = ShowState(show = dummyShow), onAction = {}) }
}
