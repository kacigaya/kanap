package app.kanap.ui.explore

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.painter.ColorPainter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.lifecycle.viewmodel.compose.viewModel
import app.kanap.core.R as CoreR
import app.kanap.data.seerr.SeerrDiscovery
import app.kanap.data.seerr.SeerrMedia
import app.kanap.data.seerr.SeerrStatus
import app.kanap.ui.components.DeckMaxWidth
import app.kanap.ui.components.HeroDeck
import app.kanap.ui.components.LocalSnackbar
import app.kanap.ui.components.SectionHeader
import app.kanap.ui.components.Segment
import app.kanap.ui.components.SegmentedChoice
import app.kanap.ui.components.ShowAllButton
import app.kanap.ui.components.blend
import app.kanap.ui.theme.artworkWash
import app.kanap.ui.theme.rememberArtworkColorReader
import app.kanap.ui.theme.washAlpha
import app.kanap.util.ObserveAsEvents
import app.kanap.viewmodel.ExploreAction
import app.kanap.viewmodel.ExploreEvent
import app.kanap.viewmodel.ExploreList
import app.kanap.viewmodel.ExploreState
import app.kanap.viewmodel.ExploreViewModel
import app.kit.theme.Space
import coil3.compose.AsyncImage
import kotlin.math.abs
import kotlinx.coroutines.launch

@Composable
internal fun RequestedSnackbar(viewModel: ExploreViewModel) {
    val resources = LocalResources.current
    val snackbar = LocalSnackbar.current
    val scope = rememberCoroutineScope()
    ObserveAsEvents(viewModel.events) { event ->
        when (event) {
            is ExploreEvent.Requested ->
                scope.launch {
                    snackbar.showSnackbar(
                        resources.getString(CoreR.string.seerr_requested, event.title),
                    )
                }
        }
    }
}

private const val SHOWN_REQUESTS = 3

internal fun LazyListScope.exploreSections(
    state: ExploreState,
    popular: ExploreList,
    onPopularChange: (ExploreList) -> Unit,
    onAction: (ExploreAction) -> Unit,
) {
    val trending = state.lists[SeerrDiscovery.TRENDING].orEmpty()
    if (trending.isNotEmpty()) {
        item(key = "trending") {
            TrendingSection(
                items = trending,
                onAction = onAction,
                modifier = Modifier.zIndex(-1f),
            )
        }
    }
    val requests = state.requests.orEmpty()
    if (requests.isNotEmpty()) {
        item(key = "requests") {
            Column {
                ExploreHeader(ExploreList.REQUESTS, onAction)
                requests.take(SHOWN_REQUESTS).forEach { request ->
                    RequestRow(
                        request = request,
                        onClick = { onAction(ExploreAction.OnMediaClick(it)) },
                    )
                }
            }
        }
    }
    val popularLists =
        listOf(ExploreList.MOVIES, ExploreList.SHOWS).filter {
            !state.lists[it.discovery].isNullOrEmpty()
        }
    if (popularLists.isNotEmpty()) {
        item(key = "popular") {
            PopularSection(
                lists = popularLists,
                selected = popular.takeIf { it in popularLists } ?: popularLists.first(),
                state = state,
                onSelect = onPopularChange,
                onAction = onAction,
            )
        }
    }
}

@Composable
private fun ExploreHeader(
    list: ExploreList,
    onAction: (ExploreAction) -> Unit,
    title: String = stringResource(list.title),
    position: String? = null,
) {
    SectionHeader(title = title, modifier = Modifier.padding(horizontal = Space.S24)) {
        position?.let {
            Text(
                text = it,
                modifier = Modifier.padding(end = Space.S8),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodyMedium,
            )
        }
        ShowAllButton(
            title = stringResource(list.title),
            onClick = { onAction(ExploreAction.OnListClick(list)) },
        )
    }
}

@Composable
private fun TrendingSection(
    items: List<SeerrMedia>,
    onAction: (ExploreAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    BoxWithConstraints(modifier = modifier) {
        if (maxWidth < DeckMaxWidth) {
            val pagerState = rememberPagerState { items.size }
            val colors = remember { mutableStateMapOf<Int, Color>() }
            Column(
                modifier =
                    Modifier.artworkWash(washAlpha()) {
                        pagerState.blend(items.size) { colors[items[it].id] }
                    },
            ) {
                ExploreHeader(
                    list = ExploreList.TRENDING,
                    onAction = onAction,
                    position =
                        stringResource(
                            CoreR.string.position_of,
                            pagerState.currentPage + 1,
                            items.size,
                        ),
                )
                HeroDeck(
                    items = items,
                    state = pagerState,
                    itemsPadding = PaddingValues(horizontal = Space.S24),
                ) { media, front, offset ->
                    TrendingCard(
                        media = media,
                        enabled = front,
                        textAlpha = { (1f - abs(offset()) * 1.6f).coerceIn(0f, 1f) },
                        onClick = { onAction(ExploreAction.OnMediaClick(media)) },
                        onColor = { colors[media.id] = it },
                    )
                }
            }
        } else {
            Column {
                ExploreHeader(ExploreList.TRENDING, onAction)
                MediaRow(items, onAction)
            }
        }
    }
}

@Composable
private fun TrendingCard(
    media: SeerrMedia,
    enabled: Boolean,
    textAlpha: () -> Float,
    onClick: () -> Unit,
    onColor: (Color) -> Unit,
) {
    val requestable = media.status.canRequest || media.status == SeerrStatus.PARTIALLY_AVAILABLE
    Box(modifier = Modifier.fillMaxSize().clickable(enabled = enabled, onClick = onClick)) {
        AsyncImage(
            model = media.backdropUrl ?: media.posterUrl,
            onSuccess = rememberArtworkColorReader(onColor),
            placeholder = ColorPainter(MaterialTheme.colorScheme.surfaceContainer),
            error = ColorPainter(MaterialTheme.colorScheme.surfaceContainerHighest),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
        HeroScrim()
        Row(
            modifier =
                Modifier.align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .graphicsLayer { alpha = textAlpha() }
                    .padding(horizontal = Space.S16, vertical = Space.S12),
            horizontalArrangement = Arrangement.spacedBy(Space.S12),
            verticalAlignment = Alignment.Bottom,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = media.title,
                    color = Color.White,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.headlineSmallEmphasized,
                )
                Text(
                    text = mediaDetails(media),
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            StatusPill(media.status, requestable)
        }
    }
}

@Composable
internal fun HeroScrim() {
    Canvas(modifier = Modifier.fillMaxSize()) {
        drawRect(
            brush =
                Brush.verticalGradient(
                    0f to Color.Black.copy(alpha = 0.2f),
                    0.45f to Color.Black.copy(alpha = 0.55f),
                    1f to Color.Black.copy(alpha = 0.75f),
                ),
        )
    }
}

@Composable
private fun PopularSection(
    lists: List<ExploreList>,
    selected: ExploreList,
    state: ExploreState,
    onSelect: (ExploreList) -> Unit,
    onAction: (ExploreAction) -> Unit,
) {
    Column {
        ExploreHeader(
            list = selected,
            onAction = onAction,
            title = stringResource(CoreR.string.explore_popular),
        )
        if (lists.size > 1) {
            SegmentedChoice(
                options =
                    lists.map {
                        if (it == ExploreList.MOVIES) {
                            Segment(
                                stringResource(CoreR.string.movies_label),
                                CoreR.drawable.ic_film,
                            )
                        } else {
                            Segment(stringResource(CoreR.string.shows_label), CoreR.drawable.ic_tv)
                        }
                    },
                selected = lists.indexOf(selected),
                onSelect = { onSelect(lists[it]) },
                description = stringResource(CoreR.string.explore_popular),
                modifier =
                    Modifier.widthIn(max = 480.dp)
                        .padding(start = Space.S24, end = Space.S24, bottom = Space.S8),
            )
        }
        MediaRow(state.lists[selected.discovery].orEmpty(), onAction)
    }
}

@Composable
private fun MediaRow(items: List<SeerrMedia>, onAction: (ExploreAction) -> Unit) {
    LazyRow(
        contentPadding = PaddingValues(horizontal = Space.S24),
        horizontalArrangement = Arrangement.spacedBy(Space.S16),
    ) {
        items(items, key = { "${it.type}-${it.id}" }) { media ->
            RequestCard(
                media = media,
                onClick = { onAction(ExploreAction.OnMediaClick(media)) },
                modifier = Modifier.width(136.dp),
            )
        }
    }
}

@Composable
internal fun PosterRow(
    title: AnnotatedString,
    details: String?,
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
    poster: @Composable () -> Unit,
    content: @Composable ColumnScope.() -> Unit = {},
) {
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .then(if (onClick == null) Modifier else Modifier.clickable(onClick = onClick))
                .padding(horizontal = Space.S24, vertical = Space.S8),
        horizontalArrangement = Arrangement.spacedBy(Space.S16),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier =
                Modifier.size(width = 56.dp, height = 84.dp)
                    .clip(MaterialTheme.shapes.small)
                    .background(MaterialTheme.colorScheme.surfaceContainer),
        ) {
            poster()
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.bodyLarge,
            )
            details?.let {
                Text(
                    text = it,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            content()
        }
    }
}
