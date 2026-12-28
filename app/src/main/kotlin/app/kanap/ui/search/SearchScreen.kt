package app.kanap.ui.search

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import app.kanap.core.R as CoreR
import app.kanap.data.model.KanapItem
import app.kanap.startPlayer
import app.kanap.ui.components.Segment
import app.kanap.ui.components.SegmentedChoice
import app.kanap.ui.components.rememberSafePadding
import app.kanap.ui.explore.ExploreSheet
import app.kanap.ui.explore.RequestedSnackbar
import app.kanap.viewmodel.ExploreAction
import app.kanap.viewmodel.ExploreState
import app.kanap.viewmodel.ExploreViewModel
import app.kanap.viewmodel.SearchAction
import app.kanap.viewmodel.SearchState
import app.kanap.viewmodel.SearchViewModel
import app.kit.theme.Space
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
