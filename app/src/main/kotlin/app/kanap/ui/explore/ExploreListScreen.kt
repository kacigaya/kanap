package app.kanap.ui.explore

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.recalculateWindowInsets
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import app.kanap.core.R as CoreR
import app.kanap.data.model.UiText
import app.kanap.data.seerr.SeerrRequest
import app.kanap.ui.components.GridCellsAdaptiveWithMinColumns
import app.kanap.ui.components.LocalBarSpace
import app.kanap.ui.components.PageTopBar
import app.kanap.ui.components.plus
import app.kanap.viewmodel.ExploreAction
import app.kanap.viewmodel.ExploreList
import app.kanap.viewmodel.ExploreState
import app.kanap.viewmodel.ExploreViewModel
import app.kit.theme.Space
import app.kit.ui.RefreshBox

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun MediaGrid(
    state: ExploreState,
    onAction: (ExploreAction) -> Unit,
    requests: List<SeerrRequest>? = null,
) {
    LazyVerticalGrid(
        columns = GridCellsAdaptiveWithMinColumns(minSize = 160.dp, minColumns = 2),
        modifier = Modifier.fillMaxSize(),
        contentPadding =
            PaddingValues(all = Space.S24) + PaddingValues(bottom = LocalBarSpace.current),
        horizontalArrangement = Arrangement.spacedBy(Space.S24),
        verticalArrangement = Arrangement.spacedBy(Space.S24),
    ) {
        state.error?.let { error ->
            item(span = { GridItemSpan(maxLineSpan) }) { ErrorText(error) }
        }
        items(items = requests.orEmpty(), key = { it.id }) { request ->
            RequestCard(
                request = request,
                onClick = { onAction(ExploreAction.OnMediaClick(it)) },
                modifier = Modifier.animateItem(),
            )
        }
        items(items = state.results.orEmpty(), key = { "${it.type}-${it.id}" }) { media ->
            RequestCard(
                media = media,
                onClick = { onAction(ExploreAction.OnMediaClick(media)) },
                modifier = Modifier.animateItem(),
            )
        }
        if (state.results?.isEmpty() == true && !state.isSearching && !state.hasMoreResults) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Text(
                    text = stringResource(CoreR.string.no_search_results),
                    style = MaterialTheme.typography.bodyLarge,
                )
            }
        }
        if (state.hasMoreResults && !state.isSearching) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                FilledTonalButton(
                    onClick = { onAction(ExploreAction.OnLoadMoreClick) },
                    shapes = ButtonDefaults.shapes(),
                ) {
                    Text(text = stringResource(CoreR.string.seerr_load_more))
                }
            }
        }
    }
}

@Composable
internal fun ErrorText(error: UiText, modifier: Modifier = Modifier) {
    Text(
        text = error.asString(),
        modifier = modifier,
        color = MaterialTheme.colorScheme.error,
        style = MaterialTheme.typography.bodyLarge,
    )
}

@Composable
fun ExploreListScreen(
    list: ExploreList,
    navigateBack: () -> Unit,
    viewModel: ExploreViewModel = viewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    LaunchedEffect(list) { viewModel.loadList(list) }
    LaunchedEffect(state.session) { if (state.session == null) navigateBack() }
    RequestedSnackbar(viewModel)

    ExploreListScreenLayout(
        list = list,
        state = state,
        onAction = { action ->
            if (action is ExploreAction.OnBackClick) navigateBack()
            viewModel.onAction(action)
        },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ExploreListScreenLayout(
    list: ExploreList,
    state: ExploreState,
    onAction: (ExploreAction) -> Unit,
) {
    Scaffold(
        modifier = Modifier.fillMaxSize().recalculateWindowInsets(),
        topBar = {
            PageTopBar(
                title = stringResource(list.title),
                onBack = { onAction(ExploreAction.OnBackClick) },
            )
        },
    ) { innerPadding ->
        RefreshBox(
            refreshing = state.isLoading,
            onRefresh = { onAction(ExploreAction.OnRefresh) },
            modifier = Modifier.padding(innerPadding).fillMaxSize(),
        ) {
            MediaGrid(
                state = state,
                onAction = onAction,
                requests = state.requests.takeIf { list == ExploreList.REQUESTS },
            )
        }
    }
    ExploreSheet(state = state, onAction = onAction)
}
