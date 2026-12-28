package app.kanap.ui.search

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridItemSpanScope
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import app.kanap.core.R as CoreR
import app.kanap.data.model.KanapBoxSet
import app.kanap.data.model.KanapEpisode
import app.kanap.data.model.KanapItem
import app.kanap.data.model.KanapMovie
import app.kanap.data.model.KanapShow
import app.kanap.data.seerr.SeerrMedia
import app.kanap.ui.SearchFilter
import app.kanap.ui.components.Direction
import app.kanap.ui.components.ErrorBanner
import app.kanap.ui.components.ItemPoster
import app.kanap.ui.components.LocalArtworkTransitions
import app.kanap.ui.components.SectionHeader
import app.kanap.ui.components.artworkSource
import app.kanap.ui.components.number
import app.kanap.ui.components.rememberArtworkToken
import app.kanap.ui.components.rememberSafePadding
import app.kanap.ui.components.runtimeText
import app.kanap.ui.explore.PosterRow
import app.kanap.ui.explore.StatusLabel
import app.kanap.ui.explore.mediaDetails
import app.kanap.viewmodel.ExploreAction
import app.kanap.viewmodel.ExploreState
import app.kanap.viewmodel.SearchAction
import app.kanap.viewmodel.SearchState
import app.kit.theme.Space
import coil3.compose.AsyncImage

private val FullWidth: LazyGridItemSpanScope.() -> GridItemSpan = { GridItemSpan(maxLineSpan) }

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun SearchResults(
    query: String,
    filter: SearchFilter,
    state: SearchState,
    exploreState: ExploreState,
    requests: List<SeerrMedia>,
    onAction: (SearchAction) -> Unit,
    onExploreAction: (ExploreAction) -> Unit,
    onRecentClick: (String) -> Unit,
) {
    val gridState = rememberLazyGridState()
    val focusManager = LocalFocusManager.current
    LaunchedEffect(gridState.isScrollInProgress) {
        if (gridState.isScrollInProgress) focusManager.clearFocus()
    }
    var shown by rememberSaveable { mutableStateOf("") }
    LaunchedEffect(query, filter) {
        val current = "$filter-$query"
        if (shown != current) gridState.requestScrollToItem(0)
        shown = current
    }

    val library = if (filter == SearchFilter.SEERR) emptyList() else state.items
    val seerr = if (filter == SearchFilter.LIBRARY) emptyList() else requests
    val searchingSeerr = filter != SearchFilter.LIBRARY && exploreState.isSearching
    val best = library.firstOrNull()
    val bestRequest =
        seerr.firstOrNull()?.takeIf { best == null && !state.loading && !searchingSeerr }

    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 360.dp),
        modifier = Modifier.fillMaxSize().imePadding(),
        state = gridState,
        contentPadding =
            PaddingValues(
                top = Space.S16,
                bottom = Space.S24 + rememberSafePadding().bottom,
            ),
    ) {
        if (query.isEmpty()) {
            recentItems(state.recent, onAction, onRecentClick)
            return@LazyVerticalGrid
        }
        best?.let { item ->
            item(key = "best", span = FullWidth) { BestMatch(item = item, onAction = onAction) }
        }
        bestRequest?.let { media ->
            item(key = "best", span = FullWidth) {
                BestRequest(
                    media = media,
                    onClick = { onExploreAction(ExploreAction.OnMediaClick(media)) },
                )
            }
        }
        if (library.size > 1) {
            item(key = "library", span = FullWidth) {
                SectionHeader(
                    title = stringResource(CoreR.string.search_more_on_server),
                    modifier = Modifier.padding(horizontal = Space.S24),
                )
            }
            items(library.drop(1), key = { it.id }) { item ->
                LibraryRow(item = item, query = query, onAction = onAction)
            }
        }
        val moreRequests = if (bestRequest == null) seerr else seerr.drop(1)
        if (moreRequests.isNotEmpty() || searchingSeerr) {
            item(key = "seerr", span = FullWidth) {
                SectionHeader(
                    title =
                        stringResource(
                            if (bestRequest == null) CoreR.string.search_request
                            else CoreR.string.search_more_on_seerr,
                        ),
                    modifier = Modifier.padding(horizontal = Space.S24),
                ) {
                    if (searchingSeerr) {
                        val label = stringResource(CoreR.string.search_seerr_loading)
                        LoadingIndicator(
                            modifier =
                                Modifier.size(32.dp).semantics { contentDescription = label },
                        )
                    }
                }
            }
            items(moreRequests, key = { "${it.type}-${it.id}" }) { media ->
                PosterRow(
                    title = highlighted(media.title, query),
                    details = mediaDetails(media),
                    onClick = { onExploreAction(ExploreAction.OnMediaClick(media)) },
                    poster = {
                        AsyncImage(
                            model = media.posterUrl,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                    },
                ) {
                    StatusLabel(media.status, maxLines = 1)
                }
            }
            if (exploreState.hasMoreResults && !searchingSeerr) {
                item(key = "more", span = FullWidth) {
                    Box(modifier = Modifier.padding(horizontal = Space.S24, vertical = Space.S8)) {
                        FilledTonalButton(
                            onClick = { onExploreAction(ExploreAction.OnLoadMoreClick) },
                            shapes = ButtonDefaults.shapes(),
                        ) {
                            Text(text = stringResource(CoreR.string.seerr_load_more))
                        }
                    }
                }
            }
        }
        exploreState.error
            ?.takeIf { filter != SearchFilter.LIBRARY && exploreState.session != null }
            ?.let { error ->
                item(key = "error", span = FullWidth) {
                    ErrorBanner(
                        text = error.asString(),
                        onRetryClick = { onExploreAction(ExploreAction.Search(query)) },
                        modifier = Modifier.padding(horizontal = Space.S24, vertical = Space.S8),
                    )
                }
            }
        val done = state.searched && !state.loading && !searchingSeerr && exploreState.error == null
        if (done && best == null && seerr.isEmpty()) {
            message(CoreR.string.no_search_results)
        } else if (done && filter == SearchFilter.ALL && seerr.isEmpty()) {
            message(CoreR.string.search_seerr_empty)
        }
    }
}

private fun LazyGridScope.message(text: Int) {
    item(key = "message", span = FullWidth) {
        Text(
            text = stringResource(text),
            modifier = Modifier.padding(horizontal = Space.S24, vertical = Space.S16),
            style = MaterialTheme.typography.bodyLarge,
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
private fun LazyGridScope.recentItems(
    recent: List<String>,
    onAction: (SearchAction) -> Unit,
    onClick: (String) -> Unit,
) {
    if (recent.isEmpty()) return
    item(key = "recent", span = FullWidth) {
        SectionHeader(
            title = stringResource(CoreR.string.search_recent),
            modifier = Modifier.padding(start = Space.S24, end = Space.S12),
        ) {
            TextButton(
                onClick = { onAction(SearchAction.OnRecentClear) },
                shapes = ButtonDefaults.shapes(),
            ) {
                Text(stringResource(CoreR.string.seerr_clear_all))
            }
        }
    }
    items(recent, key = { "recent-$it" }) { title ->
        Row(
            modifier =
                Modifier.fillMaxWidth()
                    .clickable { onClick(title) }
                    .heightIn(min = 56.dp)
                    .padding(start = Space.S24, end = Space.S12),
            horizontalArrangement = Arrangement.spacedBy(Space.S16),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                painter = painterResource(CoreR.drawable.ic_clock),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = title,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.bodyLarge,
            )
            IconButton(
                onClick = { onAction(SearchAction.OnRecentRemove(title)) },
                shapes = IconButtonDefaults.shapes(),
            ) {
                Icon(
                    painter = painterResource(CoreR.drawable.ic_x),
                    contentDescription = stringResource(CoreR.string.search_recent_remove, title),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
internal fun itemDetails(item: KanapItem): String? =
    when (item) {
        is KanapMovie ->
            listOfNotNull(item.productionYear?.toString(), runtimeText(item.runtimeTicks))
                .joinToString(" · ")
                .ifEmpty { null }
        is KanapShow -> item.productionYear?.toString()
        is KanapEpisode -> "${item.seriesName} · ${item.number}"
        is KanapBoxSet -> stringResource(CoreR.string.collection_label)
        else -> null
    }

@Composable
private fun LibraryRow(item: KanapItem, query: String, onAction: (SearchAction) -> Unit) {
    val token = rememberArtworkToken()
    val transitions = LocalArtworkTransitions.current
    PosterRow(
        title = highlighted(item.name, query),
        details = itemDetails(item),
        onClick = {
            transitions?.open(item, token, Direction.VERTICAL)
            onAction(SearchAction.OnItemClick(item))
        },
        poster = {
            ItemPoster(
                item = item,
                direction = Direction.VERTICAL,
                modifier =
                    Modifier.artworkSource(token, Direction.VERTICAL, MaterialTheme.shapes.small),
            )
        },
    )
}

@Composable
private fun highlighted(title: String, query: String): AnnotatedString {
    val color = MaterialTheme.colorScheme.primary
    val start = matchStart(title, query)
    if (start < 0) return AnnotatedString(title)
    return buildAnnotatedString {
        append(title.take(start))
        withStyle(SpanStyle(color = color, fontWeight = FontWeight.Bold)) {
            append(title.substring(start, start + query.length))
        }
        append(title.drop(start + query.length))
    }
}

internal fun matchStart(title: String, query: String): Int {
    if (query.isEmpty()) return -1
    var index = title.indexOf(query, ignoreCase = true)
    val first = index
    while (index >= 0) {
        if (index == 0 || !title[index - 1].isLetterOrDigit()) return index
        index = title.indexOf(query, index + 1, ignoreCase = true)
    }
    return first
}
