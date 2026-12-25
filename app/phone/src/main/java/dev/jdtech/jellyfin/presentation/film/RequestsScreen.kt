package dev.jdtech.jellyfin.presentation.film

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.recalculateWindowInsets
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.PreviewScreenSizes
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.jdtech.jellyfin.core.R as CoreR
import dev.jdtech.jellyfin.film.presentation.requests.RequestsAction
import dev.jdtech.jellyfin.film.presentation.requests.RequestsEvent
import dev.jdtech.jellyfin.film.presentation.requests.RequestsState
import dev.jdtech.jellyfin.film.presentation.requests.RequestsViewModel
import dev.jdtech.jellyfin.presentation.film.components.RequestCard
import dev.jdtech.jellyfin.presentation.film.components.RequestDialog
import dev.jdtech.jellyfin.presentation.setup.components.LoadingButton
import dev.jdtech.jellyfin.presentation.theme.FindroidTheme
import dev.jdtech.jellyfin.presentation.theme.spacings
import dev.jdtech.jellyfin.presentation.utils.GridCellsAdaptiveWithMinColumns
import dev.jdtech.jellyfin.seerr.SeerrMediaType
import dev.jdtech.jellyfin.seerr.SeerrRequest
import dev.jdtech.jellyfin.seerr.SeerrSession
import dev.jdtech.jellyfin.seerr.SeerrStatus
import dev.jdtech.jellyfin.utils.ObserveAsEvents
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun RequestsScreen(viewModel: RequestsViewModel = hiltViewModel()) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(true) { viewModel.load() }

    ObserveAsEvents(viewModel.events) { event ->
        when (event) {
            is RequestsEvent.Requested ->
                scope.launch {
                    snackbarHostState.showSnackbar(
                        context.resources.getString(CoreR.string.seerr_requested, event.title),
                    )
                }
        }
    }

    RequestsScreenLayout(
        state = state,
        snackbarHostState = snackbarHostState,
        onAction = viewModel::onAction,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RequestsScreenLayout(
    state: RequestsState,
    snackbarHostState: SnackbarHostState,
    onAction: (RequestsAction) -> Unit,
) {
    val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()

    Scaffold(
        modifier =
            Modifier.fillMaxSize()
                .recalculateWindowInsets()
                .nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            TopAppBar(
                title = { Text(text = stringResource(CoreR.string.title_requests)) },
                actions = {
                    if (state.session != null) {
                        IconButton(
                            onClick = { onAction(RequestsAction.OnDisconnectClick) },
                            shapes = IconButtonDefaults.shapes(),
                        ) {
                            Icon(
                                painter = painterResource(CoreR.drawable.ic_log_out),
                                contentDescription = stringResource(CoreR.string.seerr_disconnect),
                            )
                        }
                    }
                },
                windowInsets = WindowInsets.statusBars.union(WindowInsets.displayCutout),
                scrollBehavior = scrollBehavior,
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        contentWindowInsets = WindowInsets.statusBars.union(WindowInsets.displayCutout),
    ) { innerPadding ->
        if (state.session == null) {
            ConnectForm(
                state = state,
                onAction = onAction,
                modifier = Modifier.padding(innerPadding),
            )
        } else {
            RequestsContent(
                state = state,
                onAction = onAction,
                modifier = Modifier.padding(innerPadding),
            )
        }
    }

    state.dialog?.let { dialog ->
        RequestDialog(
            state = dialog,
            onRequest = { seasons ->
                onAction(RequestsAction.OnRequestClick(dialog.media, seasons))
            },
            onDismiss = { onAction(RequestsAction.OnDialogDismiss) },
        )
    }
}

@Composable
private fun ConnectForm(
    state: RequestsState,
    onAction: (RequestsAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    var address by rememberSaveable(state.address) { mutableStateOf(state.address) }
    val doConnect = { onAction(RequestsAction.OnConnectClick(address)) }

    Box(modifier = modifier.fillMaxSize().imePadding(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier =
                Modifier.widthIn(max = 480.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(MaterialTheme.spacings.default),
            verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacings.medium),
        ) {
            Text(
                text = stringResource(CoreR.string.seerr_connect_title),
                style = MaterialTheme.typography.headlineMediumEmphasized,
            )
            Text(
                text = stringResource(CoreR.string.seerr_connect_text),
                style = MaterialTheme.typography.bodyLarge,
            )
            OutlinedTextField(
                value = address,
                onValueChange = { address = it },
                modifier = Modifier.fillMaxWidth(),
                enabled = !state.isLoading,
                label = { Text(text = stringResource(CoreR.string.seerr_address)) },
                leadingIcon = {
                    Icon(
                        painter = painterResource(CoreR.drawable.ic_server),
                        contentDescription = null,
                    )
                },
                supportingText = state.error?.let { error -> { Text(text = error.asString()) } },
                isError = state.error != null,
                keyboardOptions =
                    KeyboardOptions(
                        autoCorrectEnabled = false,
                        keyboardType = KeyboardType.Uri,
                        imeAction = ImeAction.Go,
                    ),
                keyboardActions = KeyboardActions(onGo = { doConnect() }),
                singleLine = true,
            )
            LoadingButton(
                text = stringResource(CoreR.string.seerr_connect),
                onClick = doConnect,
                isLoading = state.isLoading,
                modifier = Modifier.fillMaxWidth(),
            )
            Text(
                text = stringResource(CoreR.string.seerr_connect_notice),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun RequestsContent(
    state: RequestsState,
    onAction: (RequestsAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    var query by rememberSaveable(state.session) { mutableStateOf("") }
    val pullToRefreshState = rememberPullToRefreshState()
    val isRefreshing = state.isLoading || state.isSearching

    LaunchedEffect(query, state.session) {
        if (query.isNotBlank()) delay(300.milliseconds)
        onAction(RequestsAction.Search(query))
    }

    Column(modifier = modifier.fillMaxSize()) {
        SearchField(
            query = query,
            onQueryChange = { query = it },
            modifier =
                Modifier.fillMaxWidth()
                    .padding(horizontal = MaterialTheme.spacings.default)
                    .padding(bottom = MaterialTheme.spacings.small),
        )
        PullToRefreshBox(
            isRefreshing = isRefreshing,
            onRefresh = { onAction(RequestsAction.OnRefresh) },
            modifier = Modifier.weight(1f),
            state = pullToRefreshState,
            indicator = {
                PullToRefreshDefaults.LoadingIndicator(
                    state = pullToRefreshState,
                    isRefreshing = isRefreshing,
                    modifier = Modifier.align(Alignment.TopCenter),
                )
            },
        ) {
            LazyVerticalGrid(
                columns = GridCellsAdaptiveWithMinColumns(minSize = 160.dp, minColumns = 2),
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(all = MaterialTheme.spacings.default),
                horizontalArrangement = Arrangement.spacedBy(MaterialTheme.spacings.default),
                verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacings.default),
            ) {
                state.error?.let { error ->
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        Text(
                            text = error.asString(),
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodyLarge,
                        )
                    }
                }
                if (query.isBlank()) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        Text(
                            text = stringResource(CoreR.string.seerr_your_requests),
                            style = MaterialTheme.typography.titleLargeEmphasized,
                        )
                    }
                    items(items = state.requests.orEmpty(), key = { it.id }) { request ->
                        RequestCard(request = request, modifier = Modifier.animateItem())
                    }
                    if (state.requests?.isEmpty() == true) {
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            Text(
                                text = stringResource(CoreR.string.seerr_no_requests),
                                style = MaterialTheme.typography.bodyLarge,
                            )
                        }
                    }
                } else {
                    items(
                        items = state.results.orEmpty(),
                        key = { "${it.type}-${it.id}" },
                    ) { media ->
                        RequestCard(
                            media = media,
                            onClick = { onAction(RequestsAction.OnMediaClick(media)) },
                            modifier = Modifier.animateItem(),
                        )
                    }
                    if (
                        state.results?.isEmpty() == true &&
                            !state.isSearching &&
                            !state.hasMoreResults
                    ) {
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
                                onClick = { onAction(RequestsAction.OnLoadMoreClick) },
                                shapes = ButtonDefaults.shapes(),
                            ) {
                                Text(text = stringResource(CoreR.string.seerr_load_more))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    TextField(
        value = query,
        onValueChange = onQueryChange,
        modifier = modifier,
        placeholder = { Text(text = stringResource(CoreR.string.seerr_search_hint)) },
        leadingIcon = {
            Icon(painter = painterResource(CoreR.drawable.ic_search), contentDescription = null)
        },
        trailingIcon = {
            if (query.isNotEmpty()) {
                IconButton(onClick = { onQueryChange("") }, shapes = IconButtonDefaults.shapes()) {
                    Icon(
                        painter = painterResource(CoreR.drawable.ic_x),
                        contentDescription = stringResource(CoreR.string.seerr_clear_search),
                    )
                }
            }
        },
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        singleLine = true,
        shape = MaterialTheme.shapes.extraLarge,
        colors =
            TextFieldDefaults.colors(
                focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                focusedIndicatorColor = Color.Transparent,
                unfocusedIndicatorColor = Color.Transparent,
            ),
    )
}

@PreviewScreenSizes
@Composable
private fun RequestsScreenLayoutPreview() {
    FindroidTheme {
        RequestsScreenLayout(
            state =
                RequestsState(
                    session = SeerrSession("https://seerr.example.com", "", 1),
                    requests =
                        listOf(
                            SeerrRequest(
                                id = 1,
                                type = SeerrMediaType.TV,
                                title = "Severance",
                                posterUrl = null,
                                seasons = listOf(1, 2),
                                is4k = false,
                                status = SeerrStatus.PROCESSING,
                            ),
                        ),
                ),
            snackbarHostState = remember { SnackbarHostState() },
            onAction = {},
        )
    }
}

@PreviewScreenSizes
@Composable
private fun RequestsScreenLayoutConnectPreview() {
    FindroidTheme {
        RequestsScreenLayout(
            state = RequestsState(),
            snackbarHostState = remember { SnackbarHostState() },
            onAction = {},
        )
    }
}
