package app.kanap.ui.detail

import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewScreenSizes
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import app.kanap.PlayerActivity
import app.kanap.data.model.KanapMovie
import app.kanap.preview.dummyMovie
import app.kanap.preview.dummyVideoMetadata
import app.kanap.ui.components.HeaderTitle
import app.kanap.ui.components.LocalOfflineMode
import app.kanap.ui.components.openedItem
import app.kanap.ui.components.rememberSafePadding
import app.kanap.ui.components.runtimeText
import app.kanap.ui.theme.KanapTheme
import app.kanap.ui.theme.rememberArtworkColor
import app.kanap.util.ObserveAsEvents
import app.kanap.viewmodel.detail.MovieAction
import app.kanap.viewmodel.detail.MovieState
import app.kanap.viewmodel.detail.MovieViewModel
import app.kanap.viewmodel.downloads.DownloaderAction
import app.kanap.viewmodel.downloads.DownloaderEvent
import app.kanap.viewmodel.downloads.DownloaderState
import app.kanap.viewmodel.downloads.DownloaderViewModel
import app.kit.theme.Space
import java.util.UUID
import kotlinx.coroutines.flow.update
import org.jellyfin.sdk.model.api.BaseItemKind

@Composable
fun MovieScreen(
    movieId: UUID,
    navigateBack: () -> Unit,
    navigateHome: () -> Unit,
    navigateToPerson: (personId: UUID) -> Unit,
    viewModel: MovieViewModel = viewModel(),
    downloaderViewModel: DownloaderViewModel = viewModel(),
) {
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current
    val isOfflineMode = LocalOfflineMode.current

    val state by viewModel.state.collectAsStateWithLifecycle()
    val downloaderState by downloaderViewModel.state.collectAsStateWithLifecycle()

    LaunchedEffect(true) { viewModel.loadMovie(movieId = movieId) }

    LaunchedEffect(state.movie) { state.movie?.let { movie -> downloaderViewModel.update(movie) } }

    ObserveAsEvents(downloaderViewModel.events) { event ->
        when (event) {
            is DownloaderEvent.Successful -> {
                viewModel.loadMovie(movieId = movieId)
            }
            is DownloaderEvent.Deleted -> {
                if (isOfflineMode) {
                    navigateBack()
                } else {
                    viewModel.loadMovie(movieId = movieId)
                }
            }
        }
    }

    MovieScreenLayout(
        state = state.copy(movie = state.movie ?: openedItem<KanapMovie>(movieId)),
        downloaderState = downloaderState,
        onAction = { action ->
            when (action) {
                is MovieAction.Play -> {
                    val intent = Intent(context, PlayerActivity::class.java)
                    intent.putExtra("itemId", movieId.toString())
                    intent.putExtra("itemKind", BaseItemKind.MOVIE.serialName)
                    intent.putExtra("startFromBeginning", action.startFromBeginning)
                    context.startActivity(intent)
                }
                is MovieAction.PlayTrailer -> {
                    try {
                        uriHandler.openUri(action.trailer)
                    } catch (e: IllegalArgumentException) {
                        Toast.makeText(context, e.localizedMessage, Toast.LENGTH_SHORT).show()
                    }
                }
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

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun MovieScreenLayout(
    state: MovieState,
    downloaderState: DownloaderState,
    onAction: (MovieAction) -> Unit,
    onDownloaderAction: (DownloaderAction) -> Unit,
) {
    val safePadding = rememberSafePadding()

    val paddingStart = safePadding.start + Space.S24
    val paddingEnd = safePadding.end + Space.S24
    val paddingBottom = safePadding.bottom + Space.S24

    val scrollState = rememberScrollState()
    val color = rememberArtworkColor(state.movie?.id)

    Box(modifier = Modifier.fillMaxSize()) {
        state.movie?.let { movie ->
            Column(modifier = Modifier.fillMaxWidth().verticalScroll(scrollState)) {
                ItemHeader(
                    item = movie,
                    scroll = { scrollState.value },
                    onColor = { color.value = it },
                    content = {
                        Column {
                            HeaderTitle(title = movie.name, logo = movie.images.logo)
                            movie.originalTitle?.let { originalTitle ->
                                if (originalTitle != movie.name) {
                                    Text(
                                        text = originalTitle,
                                        overflow = TextOverflow.Ellipsis,
                                        maxLines = 1,
                                        style = MaterialTheme.typography.bodyMedium,
                                    )
                                }
                            }
                        }
                    },
                )
                ItemSheet(
                    item = movie,
                    color = color.value,
                    details = {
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
                ) {
                    Column(modifier = Modifier.padding(start = paddingStart, end = paddingEnd)) {
                        state.videoMetadata?.let { videoMetadata ->
                            VideoMetadataBar(videoMetadata)
                            Spacer(Modifier.height(Space.S16))
                        }
                        ItemButtonsBar(
                            item = movie,
                            downloaderState = downloaderState,
                            onPlayClick = { startFromBeginning ->
                                onAction(MovieAction.Play(startFromBeginning = startFromBeginning))
                            },
                            onPlayedChange = { played ->
                                onAction(
                                    if (played) MovieAction.MarkAsPlayed
                                    else MovieAction.UnmarkAsPlayed,
                                )
                            },
                            onFavoriteChange = { favorite ->
                                onAction(
                                    if (favorite) MovieAction.MarkAsFavorite
                                    else MovieAction.UnmarkAsFavorite,
                                )
                            },
                            onTrailerClick = { uri -> onAction(MovieAction.PlayTrailer(uri)) },
                            onDownloadClick = { storageIndex ->
                                onDownloaderAction(DownloaderAction.Download(movie, storageIndex))
                            },
                            onDownloadCancelClick = {
                                onDownloaderAction(DownloaderAction.CancelDownload(movie))
                            },
                            onDownloadDeleteClick = {
                                onDownloaderAction(DownloaderAction.DeleteDownload(movie))
                            },
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Spacer(Modifier.height(Space.S8))
                        if (state.displayExtraInfo && state.videoMetadata != null) {
                            ExtraInfoText(videoMetadata = state.videoMetadata!!)
                            Spacer(Modifier.height(Space.S16))
                        }
                        OverviewText(text = movie.overview, maxCollapsedLines = 3)
                        Spacer(Modifier.height(Space.S16))
                        InfoText(
                            genres = movie.genres,
                            director = state.director,
                            writers = state.writers,
                        )
                        Spacer(Modifier.height(Space.S16))
                    }
                    if (state.actors.isNotEmpty()) {
                        ActorsRow(
                            actors = state.actors,
                            onActorClick = { personId ->
                                onAction(MovieAction.NavigateToPerson(personId))
                            },
                            contentPadding = PaddingValues(start = paddingStart, end = paddingEnd),
                        )
                    }
                    Spacer(Modifier.height(paddingBottom))
                }
            }
        } ?: DetailsSkeleton()

        ItemTopBar(
            title = state.movie?.name,
            scroll = { scrollState.value },
            onBackClick = { onAction(MovieAction.OnBackClick) },
            onHomeClick = { onAction(MovieAction.OnHomeClick) },
        )
    }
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
