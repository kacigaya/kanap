package app.kanap.ui.library

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewScreenSizes
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import app.kanap.core.R as CoreR
import app.kanap.data.model.KanapItem
import app.kanap.preview.dummyCollections
import app.kanap.ui.components.Direction
import app.kanap.ui.components.ErrorBanner
import app.kanap.ui.components.ErrorDialog
import app.kanap.ui.components.ErrorMessage
import app.kanap.ui.components.ItemCard
import app.kanap.ui.components.LocalBarSpace
import app.kanap.ui.components.PageTopBar
import app.kanap.ui.components.RevealErrorBanner
import app.kanap.ui.components.TopFade
import app.kanap.ui.explore.DisconnectDialog
import app.kanap.ui.explore.ExploreSheet
import app.kanap.ui.explore.RequestedSnackbar
import app.kanap.ui.explore.SeerrConnectRow
import app.kanap.ui.explore.exploreSections
import app.kanap.ui.theme.KanapTheme
import app.kanap.viewmodel.ExploreAction
import app.kanap.viewmodel.ExploreList
import app.kanap.viewmodel.ExploreState
import app.kanap.viewmodel.ExploreViewModel
import app.kanap.viewmodel.library.MediaAction
import app.kanap.viewmodel.library.MediaState
import app.kanap.viewmodel.library.MediaViewModel
import app.kit.theme.Space
import app.kit.ui.RefreshBox
import app.kit.ui.RefreshButton

@Composable
fun MediaScreen(
    onItemClick: (KanapItem) -> Unit,
    onFavoritesClick: () -> Unit,
    navigateToList: (ExploreList) -> Unit,
    navigateToConnect: (address: String) -> Unit,
    onContentChange: () -> Unit,
    viewModel: MediaViewModel = viewModel(),
    exploreViewModel: ExploreViewModel = viewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val exploreState by exploreViewModel.state.collectAsStateWithLifecycle()

    LaunchedEffect(true) {
        viewModel.loadData()
        exploreViewModel.load()
    }
    LaunchedEffect(exploreState.session == null) { onContentChange() }
    RequestedSnackbar(exploreViewModel)

    MediaScreenLayout(
        state = state,
        exploreState = exploreState,
        onAction = { action ->
            when (action) {
                is MediaAction.OnItemClick -> onItemClick(action.item)
                is MediaAction.OnFavoritesClick -> onFavoritesClick()
                is MediaAction.OnRetryClick -> Unit
            }
            viewModel.onAction(action)
        },
        onExploreAction = { action ->
            if (action is ExploreAction.OnListClick) navigateToList(action.list)
            exploreViewModel.onAction(action)
        },
        onConnectClick = { navigateToConnect(exploreState.address) },
    )
    ExploreSheet(state = exploreState, onAction = exploreViewModel::onAction)
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun MediaScreenLayout(
    state: MediaState,
    exploreState: ExploreState,
    onAction: (MediaAction) -> Unit,
    onExploreAction: (ExploreAction) -> Unit,
    onConnectClick: () -> Unit,
) {
    val listState = rememberLazyListState()
    RevealErrorBanner(
        hasError = state.error != null || exploreState.error != null,
        firstVisibleItem = { listState.firstVisibleItemIndex },
        scrollToTop = { listState.requestScrollToItem(0) },
    )
    var showErrorDialog by rememberSaveable { mutableStateOf(false) }
    var showDisconnectDialog by rememberSaveable { mutableStateOf(false) }
    var popular by rememberSaveable { mutableStateOf(ExploreList.MOVIES) }
    val connected = exploreState.session != null
    val loading = state.isLoading || exploreState.isLoading
    var pulled by remember { mutableStateOf(false) }
    LaunchedEffect(loading) { if (!loading) pulled = false }
    val refresh = {
        pulled = true
        onAction(MediaAction.OnRetryClick)
        onExploreAction(ExploreAction.OnRefresh)
    }

    Box(modifier = Modifier.fillMaxSize()) {
        RefreshBox(refreshing = pulled && loading, onRefresh = refresh) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                state = listState,
                contentPadding = PaddingValues(bottom = Space.S24 + LocalBarSpace.current),
                verticalArrangement = Arrangement.spacedBy(Space.S16),
            ) {
                item(key = "title") {
                    PageTopBar(title = stringResource(CoreR.string.title_media)) {
                        RefreshButton(
                            refreshing = loading,
                            onRefresh = refresh,
                            icon = painterResource(CoreR.drawable.ic_rotate_ccw),
                            label = stringResource(CoreR.string.refresh),
                        )
                        if (connected) {
                            IconButton(
                                onClick = { showDisconnectDialog = true },
                                shapes = IconButtonDefaults.shapes(),
                            ) {
                                Icon(
                                    painter = painterResource(CoreR.drawable.ic_log_out),
                                    contentDescription =
                                        stringResource(CoreR.string.seerr_disconnect),
                                )
                            }
                        }
                    }
                }
                if (state.error != null && state.libraries.isEmpty()) {
                    item(key = "error") {
                        ErrorMessage(
                            onRetryClick = refresh,
                            onDetailsClick = { showErrorDialog = true },
                            modifier = Modifier.padding(top = 56.dp),
                        )
                    }
                } else {
                    state.error?.let { error ->
                        item(key = "error") {
                            ErrorBanner(
                                text = error.localizedMessage,
                                onRetryClick = refresh,
                                modifier = Modifier.padding(horizontal = Space.S24),
                            )
                        }
                    }
                    item(key = "favorites") {
                        FavoritesRow(onClick = { onAction(MediaAction.OnFavoritesClick) })
                    }
                    item(key = "libraries") {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = Space.S24),
                            horizontalArrangement = Arrangement.spacedBy(Space.S16),
                        ) {
                            items(state.libraries, key = { it.id }) { library ->
                                ItemCard(
                                    item = library,
                                    direction = Direction.HORIZONTAL,
                                    onClick = { onAction(MediaAction.OnItemClick(library)) },
                                    width = 152.dp,
                                )
                            }
                        }
                    }
                }
                if (connected) {
                    exploreState.error?.let { error ->
                        item(key = "explore-error") {
                            ErrorBanner(
                                text = error.asString(),
                                onRetryClick = { onExploreAction(ExploreAction.OnRefresh) },
                                modifier = Modifier.padding(horizontal = Space.S24),
                            )
                        }
                    }
                    exploreSections(
                        state = exploreState,
                        popular = popular,
                        onPopularChange = { popular = it },
                        onAction = onExploreAction,
                    )
                } else {
                    item(key = "connect") {
                        SeerrConnectRow(error = exploreState.error, onClick = onConnectClick)
                    }
                }
            }
        }
        TopFade {
            listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 0
        }
    }

    if (state.error != null && showErrorDialog) {
        ErrorDialog(exception = state.error!!, onDismissRequest = { showErrorDialog = false })
    }
    if (showDisconnectDialog && connected) {
        DisconnectDialog(
            onDisconnect = {
                showDisconnectDialog = false
                onExploreAction(ExploreAction.OnDisconnectClick)
            },
            onDismiss = { showDisconnectDialog = false },
        )
    }
}

@PreviewScreenSizes
@Composable
private fun MediaScreenLayoutPreview() {
    KanapTheme {
        MediaScreenLayout(
            state = MediaState(libraries = dummyCollections),
            exploreState = ExploreState(),
            onAction = {},
            onExploreAction = {},
            onConnectClick = {},
        )
    }
}

@Composable
fun FavoritesRow(onClick: () -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .clickable(onClick = onClick)
                .padding(horizontal = Space.S24)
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
    KanapTheme { FavoritesRow(onClick = {}) }
}
