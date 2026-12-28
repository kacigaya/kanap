package app.kanap.ui.detail

import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewScreenSizes
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import app.kanap.PlayerActivity
import app.kanap.core.R as CoreR
import app.kanap.data.model.KanapItem
import app.kanap.data.model.KanapShow
import app.kanap.preview.dummyShow
import app.kanap.ui.components.Direction
import app.kanap.ui.components.HeaderTitle
import app.kanap.ui.components.ItemCard
import app.kanap.ui.components.SectionHeader
import app.kanap.ui.components.openedItem
import app.kanap.ui.components.rememberSafePadding
import app.kanap.ui.components.runtimeText
import app.kanap.ui.theme.KanapTheme
import app.kanap.ui.theme.rememberArtworkColor
import app.kanap.util.getShowDateString
import app.kanap.viewmodel.detail.ShowAction
import app.kanap.viewmodel.detail.ShowState
import app.kanap.viewmodel.detail.ShowViewModel
import app.kit.theme.Space
import java.util.UUID
import org.jellyfin.sdk.model.api.BaseItemKind

@Composable
fun ShowScreen(
    showId: UUID,
    navigateBack: () -> Unit,
    navigateHome: () -> Unit,
    navigateToItem: (item: KanapItem) -> Unit,
    navigateToPerson: (personId: UUID) -> Unit,
    viewModel: ShowViewModel = viewModel(),
) {
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current

    val state by viewModel.state.collectAsStateWithLifecycle()

    LaunchedEffect(true) { viewModel.loadShow(showId = showId) }

    ShowScreenLayout(
        state = state.copy(show = state.show ?: openedItem<KanapShow>(showId)),
        onAction = { action ->
            when (action) {
                is ShowAction.Play -> {
                    val intent = Intent(context, PlayerActivity::class.java)
                    intent.putExtra("itemId", showId.toString())
                    intent.putExtra("itemKind", BaseItemKind.SERIES.serialName)
                    context.startActivity(intent)
                }
                is ShowAction.PlayTrailer -> {
                    try {
                        uriHandler.openUri(action.trailer)
                    } catch (e: IllegalArgumentException) {
                        Toast.makeText(context, e.localizedMessage, Toast.LENGTH_SHORT).show()
                    }
                }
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

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun ShowScreenLayout(state: ShowState, onAction: (ShowAction) -> Unit) {
    val safePadding = rememberSafePadding()

    val paddingStart = safePadding.start + Space.S24
    val paddingEnd = safePadding.end + Space.S24
    val paddingBottom = safePadding.bottom + Space.S24

    val scrollState = rememberScrollState()
    val color = rememberArtworkColor(state.show?.id)

    Box(modifier = Modifier.fillMaxSize()) {
        state.show?.let { show ->
            Column(modifier = Modifier.fillMaxWidth().verticalScroll(scrollState)) {
                ItemHeader(
                    item = show,
                    scroll = { scrollState.value },
                    onColor = { color.value = it },
                    content = {
                        Column {
                            HeaderTitle(title = show.name, logo = show.images.logo)
                            show.originalTitle?.let { originalTitle ->
                                if (originalTitle != show.name) {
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
                    item = show,
                    color = color.value,
                    details = {
                        DetailsRow(
                            details =
                                listOfNotNull(
                                    getShowDateString(show),
                                    runtimeText(show.runtimeTicks),
                                    state.seasons.size
                                        .takeIf { it > 0 }
                                        ?.let {
                                            pluralStringResource(CoreR.plurals.season_count, it, it)
                                        },
                                    show.officialRating,
                                ),
                            rating = show.communityRating,
                        )
                    },
                ) {
                    Column(modifier = Modifier.padding(start = paddingStart, end = paddingEnd)) {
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
                            onPlayClick = { startFromBeginning ->
                                onAction(ShowAction.Play(startFromBeginning = startFromBeginning))
                            },
                            onPlayedChange = { played ->
                                onAction(
                                    if (played) ShowAction.MarkAsPlayed
                                    else ShowAction.UnmarkAsPlayed,
                                )
                            },
                            onFavoriteChange = { favorite ->
                                onAction(
                                    if (favorite) ShowAction.MarkAsFavorite
                                    else ShowAction.UnmarkAsFavorite,
                                )
                            },
                            onTrailerClick = { uri -> onAction(ShowAction.PlayTrailer(uri)) },
                            modifier = Modifier.fillMaxWidth(),
                            canPlay = state.seasons.isNotEmpty(),
                        )
                        Spacer(Modifier.height(Space.S8))
                        OverviewText(text = show.overview, maxCollapsedLines = 3)
                        Spacer(Modifier.height(Space.S16))
                        InfoText(
                            genres = show.genres,
                            director = state.director,
                            writers = state.writers,
                        )
                        Spacer(Modifier.height(Space.S16))
                    }

                    if (state.seasons.isNotEmpty()) {
                        SectionHeader(
                            title = stringResource(CoreR.string.seasons),
                            modifier = Modifier.padding(start = paddingStart, end = paddingEnd),
                        )
                        LazyRow(
                            contentPadding = PaddingValues(start = paddingStart, end = paddingEnd),
                            horizontalArrangement = Arrangement.spacedBy(Space.S24),
                        ) {
                            items(items = state.seasons, key = { item -> item.id }) { season ->
                                ItemCard(
                                    item = season,
                                    direction = Direction.VERTICAL,
                                    onClick = { onAction(ShowAction.NavigateToItem(season)) },
                                )
                            }
                        }
                        Spacer(Modifier.height(Space.S16))
                    }

                    if (state.actors.isNotEmpty()) {
                        ActorsRow(
                            actors = state.actors,
                            onActorClick = { personId ->
                                onAction(ShowAction.NavigateToPerson(personId))
                            },
                            contentPadding = PaddingValues(start = paddingStart, end = paddingEnd),
                        )
                    }
                    Spacer(Modifier.height(paddingBottom))
                }
            }
        } ?: DetailsSkeleton()

        ItemTopBar(
            title = state.show?.name,
            scroll = { scrollState.value },
            onBackClick = { onAction(ShowAction.OnBackClick) },
            onHomeClick = { onAction(ShowAction.OnHomeClick) },
        )
    }
}

@PreviewScreenSizes
@Composable
private fun EpisodeScreenLayoutPreview() {
    KanapTheme { ShowScreenLayout(state = ShowState(show = dummyShow), onAction = {}) }
}
