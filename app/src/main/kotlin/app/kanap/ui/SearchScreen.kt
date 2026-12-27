package app.kanap.ui

import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridItemSpanScope
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import app.kanap.core.R as CoreR
import app.kanap.data.KanapBoxSet
import app.kanap.data.KanapEpisode
import app.kanap.data.KanapItem
import app.kanap.data.KanapMovie
import app.kanap.data.KanapShow
import app.kanap.data.SeerrMedia
import app.kanap.data.SeerrStatus
import app.kanap.startPlayer
import app.kanap.viewmodel.ExploreAction
import app.kanap.viewmodel.ExploreState
import app.kanap.viewmodel.ExploreViewModel
import app.kanap.viewmodel.SearchAction
import app.kanap.viewmodel.SearchState
import app.kanap.viewmodel.SearchViewModel
import app.kit.theme.Space
import coil3.compose.AsyncImage
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.delay

internal enum class SearchFilter {
    ALL,
    LIBRARY,
    SEERR,
}

@Composable
fun SearchScreen(
    onItemClick: (KanapItem) -> Unit,
    navigateBack: () -> Unit,
    viewModel: SearchViewModel = viewModel(),
    exploreViewModel: ExploreViewModel = viewModel(),
) {
    val context = LocalContext.current
    val state by viewModel.state.collectAsStateWithLifecycle()
    val exploreState by exploreViewModel.state.collectAsStateWithLifecycle()

    LaunchedEffect(true) { exploreViewModel.refreshSession() }
    RequestedSnackbar(exploreViewModel)

    SearchScreenLayout(
        state = state,
        exploreState = exploreState,
        onAction = { action ->
            when (action) {
                is SearchAction.OnItemClick -> {
                    viewModel.onAction(SearchAction.OnTitleOpen(action.item.name))
                    onItemClick(action.item)
                }
                is SearchAction.OnPlayClick -> context.startPlayer(action.item)
                else -> viewModel.onAction(action)
            }
        },
        onExploreAction = { action ->
            if (action is ExploreAction.OnMediaClick) {
                viewModel.onAction(SearchAction.OnTitleOpen(action.media.title))
            }
            exploreViewModel.onAction(action)
        },
        onBack = navigateBack,
    )
    ExploreSheet(state = exploreState, onAction = exploreViewModel::onAction)
}

@Composable
internal fun SearchScreenLayout(
    state: SearchState,
    exploreState: ExploreState,
    onAction: (SearchAction) -> Unit,
    onExploreAction: (ExploreAction) -> Unit,
    onBack: () -> Unit,
    initialQuery: String = "",
) {
    var query by rememberSaveable { mutableStateOf(initialQuery) }
    var filter by rememberSaveable { mutableStateOf(SearchFilter.ALL) }
    val hasSeerr = exploreState.session != null
    val libraryIds = remember(state.items) { state.items.map { it.id }.toSet() }
    val requests =
        remember(exploreState.results, libraryIds) {
            exploreState.results.orEmpty().filter { it.jellyfinId !in libraryIds }
        }

    LaunchedEffect(query, hasSeerr) {
        if (query.isNotBlank()) delay(minOf(50L + query.length * 50L, 300L).milliseconds)
        onAction(SearchAction.Search(query))
        if (hasSeerr) onExploreAction(ExploreAction.Search(query))
    }

    val safePadding = rememberSafePadding()
    Column(
        modifier = Modifier.fillMaxSize().padding(start = safePadding.start, end = safePadding.end),
    ) {
        SearchInput(
            query = query,
            onQueryChange = { query = it },
            onBack = onBack,
            modifier =
                Modifier.padding(
                    start = Space.S16,
                    top = safePadding.top + Space.S8,
                    end = Space.S16,
                ),
        )
        if (hasSeerr && query.isNotBlank()) {
            SegmentedChoice(
                options =
                    listOf(
                        Segment(
                            stringResource(CoreR.string.search_all),
                            CoreR.drawable.ic_layers,
                        ),
                        Segment(
                            stringResource(
                                CoreR.string.search_library,
                                if (state.loading) "…" else "${state.items.size}",
                            ),
                            CoreR.drawable.ic_library,
                        ),
                        Segment(
                            stringResource(
                                CoreR.string.search_seerr,
                                when {
                                    exploreState.isSearching -> "…"
                                    exploreState.hasMoreResults -> "${requests.size}+"
                                    else -> "${requests.size}"
                                },
                            ),
                            CoreR.drawable.ic_compass,
                        ),
                    ),
                selected = filter.ordinal,
                onSelect = { filter = SearchFilter.entries[it] },
                description = stringResource(CoreR.string.search_results),
                modifier =
                    Modifier.widthIn(max = 480.dp)
                        .padding(start = Space.S24, top = Space.S8, end = Space.S24),
            )
        }
        SearchResults(
            query = query.trim(),
            filter = if (hasSeerr) filter else SearchFilter.LIBRARY,
            state = state,
            exploreState = exploreState,
            requests = requests,
            onAction = onAction,
            onExploreAction = onExploreAction,
            onRecentClick = { query = it },
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun SearchInput(
    query: String,
    onQueryChange: (String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val focusRequester = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current
    var opened by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        if (!opened) {
            opened = true
            focusRequester.requestFocus()
        }
    }
    val label = stringResource(CoreR.string.search_placeholder)
    TextField(
        value = query,
        onValueChange = onQueryChange,
        modifier =
            modifier.fillMaxWidth().focusRequester(focusRequester).semantics {
                contentDescription = label
            },
        placeholder = { Text(text = label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        leadingIcon = {
            IconButton(onClick = onBack, shapes = IconButtonDefaults.shapes()) {
                Icon(
                    painter = painterResource(CoreR.drawable.ic_arrow_left),
                    contentDescription = stringResource(CoreR.string.back),
                )
            }
        },
        trailingIcon =
            if (query.isEmpty()) null
            else {
                {
                    IconButton(
                        onClick = {
                            onQueryChange("")
                            focusRequester.requestFocus()
                        },
                        shapes = IconButtonDefaults.shapes(),
                    ) {
                        Icon(
                            painter = painterResource(CoreR.drawable.ic_x),
                            contentDescription = stringResource(CoreR.string.seerr_clear_search),
                        )
                    }
                }
            },
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() }),
        singleLine = true,
        shape = CircleShape,
        colors = TextFieldDefaults.tonalColors(),
    )
}

private val FullWidth: LazyGridItemSpanScope.() -> GridItemSpan = { GridItemSpan(maxLineSpan) }

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun SearchResults(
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
private fun itemDetails(item: KanapItem): String? =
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

private val BestHeight = 160.dp

@Composable
private fun BestCard(
    title: String,
    logo: Uri?,
    details: String?,
    onClick: () -> Unit,
    background: @Composable () -> Unit,
    button: @Composable () -> Unit,
) {
    val shape = RoundedCornerShape(DeckCorner)
    Box(
        modifier =
            Modifier.padding(horizontal = Space.S24)
                .padding(bottom = Space.S8)
                .widthIn(max = 480.dp)
                .fillMaxWidth()
                .heightIn(min = BestHeight)
                .shadow(3.dp, shape)
                .clip(shape)
                .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                .clickable(onClick = onClick),
    ) {
        Box(modifier = Modifier.matchParentSize()) {
            background()
            HeroScrim()
        }
        Row(
            modifier = Modifier.align(Alignment.BottomStart).fillMaxWidth().padding(Space.S16),
            horizontalArrangement = Arrangement.spacedBy(Space.S12),
            verticalAlignment = Alignment.Bottom,
        ) {
            CompositionLocalProvider(LocalContentColor provides Color.White) {
                Column(modifier = Modifier.weight(1f)) {
                    ItemTitle(
                        title = title,
                        logo = logo,
                        maxWidth = 180.dp,
                        maxHeight = 64.dp,
                        style = MaterialTheme.typography.headlineSmallEmphasized,
                        maxLines = 2,
                    )
                    details?.let {
                        Spacer(Modifier.height(Space.S4))
                        Text(text = it, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
            button()
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun BestMatch(item: KanapItem, onAction: (SearchAction) -> Unit) {
    val token = rememberArtworkToken()
    val transitions = LocalArtworkTransitions.current
    BestCard(
        title = item.name,
        logo = item.images.logo,
        details = itemDetails(item),
        onClick = {
            transitions?.open(item, token, Direction.HORIZONTAL)
            onAction(SearchAction.OnItemClick(item))
        },
        background = {
            AsyncImage(
                model = item.images.backdrop ?: item.images.primary,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier =
                    Modifier.artworkSource(
                            token,
                            Direction.HORIZONTAL,
                            RoundedCornerShape(DeckCorner),
                        )
                        .fillMaxSize(),
            )
        },
        button = {
            if (item is KanapMovie || item is KanapShow || item is KanapEpisode) {
                CardButton(
                    label =
                        stringResource(
                            if (item.playbackPositionTicks > 0) CoreR.string.resume
                            else CoreR.string.play,
                        ),
                    icon = CoreR.drawable.ic_play,
                    onClick = { onAction(SearchAction.OnPlayClick(item)) },
                )
            }
        },
    )
}

@Composable
private fun BestRequest(media: SeerrMedia, onClick: () -> Unit) {
    BestCard(
        title = media.title,
        logo = null,
        details = mediaDetails(media),
        onClick = onClick,
        background = {
            AsyncImage(
                model = media.backdropUrl ?: media.posterUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        },
        button = {
            if (media.status.canRequest || media.status == SeerrStatus.PARTIALLY_AVAILABLE) {
                CardButton(
                    label = stringResource(CoreR.string.seerr_request),
                    icon = CoreR.drawable.ic_plus,
                    onClick = onClick,
                )
            }
        },
    )
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun CardButton(label: String, icon: Int, onClick: () -> Unit) {
    Button(onClick = onClick, shapes = ButtonDefaults.shapes()) {
        Icon(
            painter = painterResource(icon),
            contentDescription = null,
            modifier = Modifier.size(ButtonDefaults.IconSize),
        )
        Spacer(Modifier.width(ButtonDefaults.IconSpacing))
        Text(label)
    }
}
