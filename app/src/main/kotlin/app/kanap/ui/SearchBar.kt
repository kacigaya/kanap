package app.kanap.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.ExpandedFullScreenContainedSearchBar
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SearchBar
import androidx.compose.material3.SearchBarDefaults
import androidx.compose.material3.SearchBarState
import androidx.compose.material3.SearchBarValue
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.kanap.core.R as CoreR
import app.kanap.viewmodel.ExploreAction
import app.kanap.viewmodel.ExploreState
import app.kanap.viewmodel.SearchAction
import app.kanap.viewmodel.SearchState
import app.kit.theme.Space
import app.kit.ui.Choice
import app.kit.ui.ChoiceButtons
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

enum class SearchScope {
    LIBRARY,
    REQUESTS,
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun KanapSearchBar(
    searchBarState: SearchBarState,
    startScope: SearchScope,
    searchState: SearchState,
    onSearchAction: (SearchAction) -> Unit,
    exploreState: ExploreState,
    onExploreAction: (ExploreAction) -> Unit,
    modifier: Modifier = Modifier,
    paddingStart: Dp = 0.dp,
    paddingEnd: Dp = 0.dp,
) {
    val coroutineScope = rememberCoroutineScope()
    val textFieldState = rememberTextFieldState()
    val canRequest = exploreState.session != null
    var selectedScope by rememberSaveable { mutableStateOf(startScope) }
    val scope = if (canRequest) selectedScope else SearchScope.LIBRARY
    val expanded = searchBarState.targetValue == SearchBarValue.Expanded

    val searchBarPaddingStart by
        animateDpAsState(
            targetValue = if (expanded) 0.dp else paddingStart,
            label = "search_bar_padding_start",
        )
    val searchBarPaddingEnd by
        animateDpAsState(
            targetValue = if (expanded) 0.dp else paddingEnd,
            label = "search_bar_padding_end",
        )

    val search by
        rememberUpdatedState<(String) -> Unit> { query ->
            when (scope) {
                SearchScope.LIBRARY -> onSearchAction(SearchAction.Search(query))
                SearchScope.REQUESTS -> onExploreAction(ExploreAction.Search(query))
            }
        }
    LaunchedEffect(textFieldState, scope) {
        snapshotFlow { textFieldState.text.toString() }
            .collectLatest { query ->
                if (query.isNotBlank()) {
                    delay(minOf(50L + (query.count() * 50L), 300L).milliseconds)
                }
                search(query)
            }
    }

    val colors = SearchBarDefaults.containedColors(state = searchBarState)
    val isLoading =
        when (scope) {
            SearchScope.LIBRARY -> searchState.loading
            SearchScope.REQUESTS -> exploreState.isSearching
        }

    val inputField: @Composable () -> Unit = {
        SearchBarDefaults.InputField(
            textFieldState = textFieldState,
            searchBarState = searchBarState,
            colors = colors.inputFieldColors,
            onSearch = {},
            placeholder = {
                Text(
                    text = stringResource(CoreR.string.search_placeholder),
                    overflow = TextOverflow.Ellipsis,
                    maxLines = 1,
                )
            },
            leadingIcon = {
                AnimatedContent(targetState = expanded, label = "search_to_back") { targetExpanded
                    ->
                    if (targetExpanded) {
                        IconButton(
                            onClick = {
                                coroutineScope.launch { searchBarState.animateToCollapsed() }
                            },
                            shapes = IconButtonDefaults.shapes(),
                        ) {
                            Icon(
                                painter = painterResource(CoreR.drawable.ic_arrow_left),
                                contentDescription = stringResource(CoreR.string.back),
                            )
                        }
                    } else {
                        Icon(
                            painter = painterResource(CoreR.drawable.ic_search),
                            contentDescription = null,
                        )
                    }
                }
            },
            trailingIcon = {
                if (isLoading) {
                    Box(modifier = Modifier.size(32.dp)) { LoadingIndicator() }
                } else if (textFieldState.text.isNotEmpty()) {
                    IconButton(
                        onClick = { textFieldState.clearText() },
                        shapes = IconButtonDefaults.shapes(),
                    ) {
                        Icon(
                            painter = painterResource(CoreR.drawable.ic_x),
                            contentDescription = stringResource(CoreR.string.seerr_clear_search),
                        )
                    }
                }
            },
        )
    }

    SearchBar(
        state = searchBarState,
        inputField = inputField,
        colors = colors,
        modifier = modifier.padding(start = searchBarPaddingStart, end = searchBarPaddingEnd),
    )

    ExpandedFullScreenContainedSearchBar(
        state = searchBarState,
        inputField = inputField,
        colors = colors,
    ) {
        if (canRequest) {
            SearchScopeButtons(
                scope = scope,
                onSelect = { selectedScope = it },
                modifier =
                    Modifier.align(Alignment.CenterHorizontally)
                        .widthIn(max = 480.dp)
                        .padding(start = Space.S24, top = Space.S8, end = Space.S24),
            )
        }
        Box(modifier = Modifier.fillMaxSize()) {
            when (scope) {
                SearchScope.LIBRARY ->
                    LibraryResults(
                        state = searchState,
                        hasQuery = textFieldState.text.isNotBlank(),
                        onAction = onSearchAction,
                    )
                SearchScope.REQUESTS -> MediaGrid(state = exploreState, onAction = onExploreAction)
            }
            SnackbarHost(
                hostState = LocalSnackbar.current,
                modifier = Modifier.align(Alignment.BottomCenter).navigationBarsPadding(),
            )
        }
    }
}

@Composable
internal fun SearchScopeButtons(
    scope: SearchScope,
    onSelect: (SearchScope) -> Unit,
    modifier: Modifier = Modifier,
) {
    val label = stringResource(CoreR.string.search_scope)
    ChoiceButtons(
        choices =
            listOf(
                Choice(
                    label = stringResource(CoreR.string.search_scope_library),
                    icon = painterResource(CoreR.drawable.ic_library),
                ),
                Choice(
                    label = stringResource(CoreR.string.search_scope_requests),
                    icon = painterResource(CoreR.drawable.ic_compass),
                ),
            ),
        selected = scope.ordinal,
        onSelect = { onSelect(SearchScope.entries[it]) },
        modifier = modifier.semantics { contentDescription = label },
    )
}

@Composable
private fun LibraryResults(
    state: SearchState,
    hasQuery: Boolean,
    onAction: (SearchAction) -> Unit,
) {
    LazyVerticalGrid(
        columns = GridCellsAdaptiveWithMinColumns(minSize = 160.dp, minColumns = 2),
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(all = Space.S24),
        horizontalArrangement = Arrangement.spacedBy(Space.S24),
        verticalArrangement = Arrangement.spacedBy(Space.S24),
    ) {
        items(items = state.items, key = { it.id }) { item ->
            ItemCard(
                item = item,
                direction = Direction.VERTICAL,
                onClick = { onAction(SearchAction.OnItemClick(item)) },
                modifier = Modifier.animateItem(),
            )
        }
        if (hasQuery && state.items.isEmpty() && state.searched && !state.loading) {
            item(key = "empty", span = { GridItemSpan(maxLineSpan) }) {
                Text(
                    text = stringResource(CoreR.string.no_search_results),
                    style = MaterialTheme.typography.bodyLarge,
                )
            }
        }
    }
}
