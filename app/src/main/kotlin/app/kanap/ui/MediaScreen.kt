package app.kanap.ui

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SearchBarDefaults
import androidx.compose.material3.SearchBarState
import androidx.compose.material3.Text
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfo
import androidx.compose.material3.rememberSearchBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewScreenSizes
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.window.core.layout.WindowSizeClass
import app.kanap.core.R as CoreR
import app.kanap.data.KanapItem
import app.kanap.preview.dummyCollections
import app.kanap.viewmodel.ExploreAction
import app.kanap.viewmodel.ExploreState
import app.kanap.viewmodel.ExploreViewModel
import app.kanap.viewmodel.MediaAction
import app.kanap.viewmodel.MediaState
import app.kanap.viewmodel.MediaViewModel
import app.kanap.viewmodel.SearchAction
import app.kanap.viewmodel.SearchState
import app.kanap.viewmodel.SearchViewModel
import app.kit.theme.Space

@Composable
fun MediaScreen(
    onItemClick: (KanapItem) -> Unit,
    onFavoritesClick: () -> Unit,
    searchBarState: SearchBarState,
    viewModel: MediaViewModel = viewModel(),
    searchViewModel: SearchViewModel = viewModel(),
    exploreViewModel: ExploreViewModel = viewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val searchState by searchViewModel.state.collectAsStateWithLifecycle()

    val exploreState by exploreViewModel.state.collectAsStateWithLifecycle()

    LaunchedEffect(true) {
        viewModel.loadData()
        exploreViewModel.refreshSession()
    }
    RequestedSnackbar(exploreViewModel)

    MediaScreenLayout(
        state = state,
        searchState = searchState,
        exploreState = exploreState,
        searchBarState = searchBarState,
        onAction = { action ->
            when (action) {
                is MediaAction.OnItemClick -> onItemClick(action.item)
                is MediaAction.OnFavoritesClick -> onFavoritesClick()
                else -> Unit
            }
            viewModel.onAction(action)
        },
        onSearchAction = { action ->
            when (action) {
                is SearchAction.OnItemClick -> onItemClick(action.item)
                else -> Unit
            }
            searchViewModel.onAction(action)
        },
        onExploreAction = exploreViewModel::onAction,
    )
    ExploreSheet(state = exploreState, onAction = exploreViewModel::onAction)
}

@Composable
internal fun MediaScreenLayout(
    state: MediaState,
    searchState: SearchState,
    exploreState: ExploreState,
    searchBarState: SearchBarState,
    onAction: (MediaAction) -> Unit,
    onSearchAction: (SearchAction) -> Unit,
    onExploreAction: (ExploreAction) -> Unit,
) {
    val safePadding = rememberSafePadding(handleStartInsets = false)

    val paddingStart = safePadding.start + Space.S24
    val paddingEnd = safePadding.end + Space.S24
    val paddingBottom = maxOf(safePadding.bottom, LocalBarSpace.current) + Space.S24

    val contentPaddingTop by
        animateDpAsState(
            targetValue =
                if (state.error != null && state.libraries.isNotEmpty()) {
                    safePadding.top + 144.dp
                } else {
                    safePadding.top + 88.dp
                },
            label = "content_padding",
        )

    var showErrorDialog by rememberSaveable { mutableStateOf(false) }

    val windowSizeClass = currentWindowAdaptiveInfo().windowSizeClass
    val minColumnSize =
        when {
            windowSizeClass.isWidthAtLeastBreakpoint(
                WindowSizeClass.WIDTH_DP_EXPANDED_LOWER_BOUND,
            ) -> 320.dp
            windowSizeClass.isWidthAtLeastBreakpoint(WindowSizeClass.WIDTH_DP_MEDIUM_LOWER_BOUND) ->
                240.dp
            else -> 160.dp
        }

    Box(modifier = Modifier.fillMaxSize()) {
        KanapSearchBar(
            searchBarState = searchBarState,
            startScope = SearchScope.LIBRARY,
            searchState = searchState,
            onSearchAction = onSearchAction,
            exploreState = exploreState,
            onExploreAction = onExploreAction,
            modifier =
                Modifier.fillMaxWidth()
                    .zIndex(1f)
                    .windowInsetsPadding(SearchBarDefaults.windowInsets),
            paddingStart = paddingStart,
            paddingEnd = paddingEnd,
        )
        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = minColumnSize),
            modifier = Modifier.fillMaxSize(),
            contentPadding =
                PaddingValues(
                    start = paddingStart,
                    top = contentPaddingTop,
                    end = paddingEnd,
                    bottom = paddingBottom,
                ),
            horizontalArrangement = Arrangement.spacedBy(Space.S24),
            verticalArrangement = Arrangement.spacedBy(Space.S24),
        ) {
            if (state.error != null && state.libraries.isEmpty()) {
                item(key = "error", span = { GridItemSpan(maxLineSpan) }) {
                    ErrorMessage(
                        onRetryClick = { onAction(MediaAction.OnRetryClick) },
                        onDetailsClick = { showErrorDialog = true },
                        modifier = Modifier.padding(top = 56.dp),
                    )
                }
            } else {
                item(key = "favorites", span = { GridItemSpan(maxLineSpan) }) {
                    FavoritesRow(onClick = { onAction(MediaAction.OnFavoritesClick) })
                }
            }
            items(state.libraries, key = { it.id }) { library ->
                ItemCard(
                    item = library,
                    direction = Direction.HORIZONTAL,
                    onClick = { onAction(MediaAction.OnItemClick(library)) },
                    modifier = Modifier.animateItem(),
                )
            }
        }
        if (state.error != null && state.libraries.isNotEmpty()) {
            ErrorCard(
                onShowStacktrace = { showErrorDialog = true },
                onRetryClick = { onAction(MediaAction.OnRetryClick) },
                modifier =
                    Modifier.fillMaxWidth()
                        .padding(
                            start = paddingStart,
                            top = safePadding.top + 80.dp,
                            end = paddingEnd,
                        ),
            )
        }
        if (state.error != null && showErrorDialog) {
            ErrorDialog(exception = state.error!!, onDismissRequest = { showErrorDialog = false })
        }
    }
}

@PreviewScreenSizes
@Composable
private fun MediaScreenLayoutPreview() {
    KanapTheme {
        MediaScreenLayout(
            state =
                MediaState(libraries = dummyCollections, error = Exception("Failed to load data")),
            searchState = SearchState(),
            exploreState = ExploreState(),
            searchBarState = rememberSearchBarState(),
            onAction = {},
            onSearchAction = {},
            onExploreAction = {},
        )
    }
}

@Composable
fun FavoritesRow(onClick: () -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .clip(MaterialTheme.shapes.small)
                .clickable(onClick = onClick)
                .heightIn(min = 48.dp),
        horizontalArrangement = Arrangement.spacedBy(Space.S12),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(painter = painterResource(CoreR.drawable.ic_heart), contentDescription = null)
        Text(
            text = stringResource(CoreR.string.title_favorite),
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.bodyLarge,
        )
        Icon(painter = painterResource(CoreR.drawable.ic_arrow_right), contentDescription = null)
    }
}

@Preview(showBackground = true)
@Composable
private fun FavoritesRowPreview() {
    KanapTheme { FavoritesRow(onClick = {}, modifier = Modifier.width(320.dp)) }
}
