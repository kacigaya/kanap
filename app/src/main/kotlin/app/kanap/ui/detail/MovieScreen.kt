package app.kanap.ui.detail

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.tooling.preview.PreviewScreenSizes
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import app.kanap.data.model.KanapMovie
import app.kanap.preview.dummyMovie
import app.kanap.preview.dummyVideoMetadata
import app.kanap.ui.components.openedItem
import app.kanap.ui.components.runtimeText
import app.kanap.ui.theme.KanapTheme
import app.kanap.viewmodel.detail.MovieAction
import app.kanap.viewmodel.detail.MovieState
import app.kanap.viewmodel.detail.MovieViewModel
import app.kanap.viewmodel.downloads.DownloaderAction
import app.kanap.viewmodel.downloads.DownloaderState
import app.kanap.viewmodel.downloads.DownloaderViewModel
import java.util.UUID

@Composable
fun MovieScreen(
    movieId: UUID,
    navigateBack: () -> Unit,
    navigateHome: () -> Unit,
    navigateToPerson: (personId: UUID) -> Unit,
    viewModel: MovieViewModel = viewModel(),
    downloaderViewModel: DownloaderViewModel = viewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val downloaderState by downloaderViewModel.state.collectAsStateWithLifecycle()

    LaunchedEffect(true) { viewModel.loadMovie(movieId = movieId) }

    DownloaderEffects(
        viewModel = downloaderViewModel,
        item = state.movie,
        navigateBack = navigateBack,
        reload = { viewModel.loadMovie(movieId = movieId) },
    )

    MovieScreenLayout(
        state = state.copy(movie = state.movie ?: openedItem<KanapMovie>(movieId)),
        downloaderState = downloaderState,
        onAction = { action ->
            when (action) {
                is MovieAction.OnBackClick -> navigateBack()
                is MovieAction.OnHomeClick -> navigateHome()
                is MovieAction.NavigateToPerson -> navigateToPerson(action.personId)
                else -> Unit
            }
            viewModel.onAction(action)
        },
        onDownloaderAction = { action -> downloaderViewModel.onAction(action) },
    )
}

@Composable
internal fun MovieScreenLayout(
    state: MovieState,
    downloaderState: DownloaderState,
    onAction: (MovieAction) -> Unit,
    onDownloaderAction: (DownloaderAction) -> Unit,
) {
    ItemPage(
        item = state.movie,
        title = state.movie?.name,
        onBackClick = { onAction(MovieAction.OnBackClick) },
        onHomeClick = { onAction(MovieAction.OnHomeClick) },
        actors = state.actors,
        onActorClick = { personId -> onAction(MovieAction.NavigateToPerson(personId)) },
        details = { movie ->
            DetailsRow(
                details =
                    listOfNotNull(
                        movie.premiereDate?.year?.toString(),
                        runtimeText(movie.runtimeTicks),
                        movie.officialRating,
                    ),
                rating = movie.communityRating,
            )
        },
        buttons = { movie ->
            ItemButtonsBar(
                item = movie,
                downloaderState = downloaderState,
                onPlayedChange = { played ->
                    onAction(if (played) MovieAction.MarkAsPlayed else MovieAction.UnmarkAsPlayed)
                },
                onFavoriteChange = { favorite ->
                    onAction(
                        if (favorite) MovieAction.MarkAsFavorite else MovieAction.UnmarkAsFavorite,
                    )
                },
                onDownloaderAction = onDownloaderAction,
            )
        },
        videoMetadata = state.videoMetadata,
        displayExtraInfo = state.displayExtraInfo,
        credits = { movie ->
            InfoText(genres = movie.genres, director = state.director, writers = state.writers)
        },
    )
}

@PreviewScreenSizes
@Composable
private fun EpisodeScreenLayoutPreview() {
    KanapTheme {
        MovieScreenLayout(
            state = MovieState(movie = dummyMovie, videoMetadata = dummyVideoMetadata),
            downloaderState = DownloaderState(),
            onAction = {},
            onDownloaderAction = {},
        )
    }
}
