package app.kanap.ui.detail

import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewScreenSizes
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import app.kanap.core.R as CoreR
import app.kanap.data.model.KanapEpisode
import app.kanap.preview.dummyEpisode
import app.kanap.preview.dummyVideoMetadata
import app.kanap.ui.components.openedItem
import app.kanap.ui.components.runtimeText
import app.kanap.ui.theme.KanapTheme
import app.kanap.util.format
import app.kanap.viewmodel.detail.EpisodeAction
import app.kanap.viewmodel.detail.EpisodeState
import app.kanap.viewmodel.detail.EpisodeViewModel
import app.kanap.viewmodel.downloads.DownloaderAction
import app.kanap.viewmodel.downloads.DownloaderState
import app.kanap.viewmodel.downloads.DownloaderViewModel
import java.util.UUID

@Composable
fun EpisodeScreen(
    episodeId: UUID,
    navigateBack: () -> Unit,
    navigateHome: () -> Unit,
    navigateToPerson: (personId: UUID) -> Unit,
    navigateToSeason: (seasonId: UUID) -> Unit,
    viewModel: EpisodeViewModel = viewModel(),
    downloaderViewModel: DownloaderViewModel = viewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val downloaderState by downloaderViewModel.state.collectAsStateWithLifecycle()

    LaunchedEffect(true) { viewModel.loadEpisode(episodeId = episodeId) }

    DownloaderEffects(
        viewModel = downloaderViewModel,
        item = state.episode,
        navigateBack = navigateBack,
        reload = { viewModel.loadEpisode(episodeId = episodeId) },
    )

    EpisodeScreenLayout(
        state = state.copy(episode = state.episode ?: openedItem<KanapEpisode>(episodeId)),
        downloaderState = downloaderState,
        onAction = { action ->
            when (action) {
                is EpisodeAction.OnBackClick -> navigateBack()
                is EpisodeAction.OnHomeClick -> navigateHome()
                is EpisodeAction.NavigateToPerson -> navigateToPerson(action.personId)
                is EpisodeAction.NavigateToSeason -> navigateToSeason(action.seasonId)
                else -> Unit
            }
            viewModel.onAction(action)
        },
        onDownloaderAction = { action -> downloaderViewModel.onAction(action) },
    )
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun EpisodeScreenLayout(
    state: EpisodeState,
    downloaderState: DownloaderState,
    onAction: (EpisodeAction) -> Unit,
    onDownloaderAction: (DownloaderAction) -> Unit,
) {
    ItemPage(
        item = state.episode,
        onBackClick = { onAction(EpisodeAction.OnBackClick) },
        onHomeClick = { onAction(EpisodeAction.OnHomeClick) },
        actors = state.actors,
        onActorClick = { personId -> onAction(EpisodeAction.NavigateToPerson(personId)) },
        header = { episode ->
            Text(
                text =
                    "${episode.seasonLabel} - " +
                        stringResource(id = CoreR.string.episode_number, episode.indexNumber),
                maxLines = 1,
                style = MaterialTheme.typography.labelLarge,
            )
            Text(
                text = episode.name,
                overflow = TextOverflow.Ellipsis,
                maxLines = 3,
                style = MaterialTheme.typography.headlineSmallEmphasized,
            )
        },
        details = { episode ->
            DetailsRow(
                details =
                    listOfNotNull(
                        episode.premiereDate?.format(),
                        runtimeText(episode.runtimeTicks),
                    ),
                rating = episode.communityRating,
            )
        },
        buttons = { episode ->
            ItemButtonsBar(
                item = episode,
                downloaderState = downloaderState,
                onPlayedChange = { played ->
                    onAction(
                        if (played) EpisodeAction.MarkAsPlayed else EpisodeAction.UnmarkAsPlayed,
                    )
                },
                onFavoriteChange = { favorite ->
                    onAction(
                        if (favorite) EpisodeAction.MarkAsFavorite
                        else EpisodeAction.UnmarkAsFavorite,
                    )
                },
                onDownloaderAction = onDownloaderAction,
            )
        },
        videoMetadata = state.videoMetadata,
        displayExtraInfo = state.displayExtraInfo,
        overviewLines = Int.MAX_VALUE,
    ) { colors ->
        state.episode?.let { episode ->
            Button(
                shapes = ButtonDefaults.shapes(),
                onClick = { onAction(EpisodeAction.NavigateToSeason(episode.seasonId)) },
                colors = colors,
            ) {
                Text(episode.seasonLabel)
            }
        }
    }
}

private val KanapEpisode.seasonLabel: String
    @Composable get() = seasonName ?: stringResource(CoreR.string.season_number, parentIndexNumber)

@PreviewScreenSizes
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun EpisodeScreenLayoutPreview() {
    KanapTheme {
        EpisodeScreenLayout(
            state = EpisodeState(episode = dummyEpisode, videoMetadata = dummyVideoMetadata),
            downloaderState = DownloaderState(),
            onAction = {},
            onDownloaderAction = {},
        )
    }
}
