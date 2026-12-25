package app.kanap.ui

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.recalculateWindowInsets
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewScreenSizes
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import app.kanap.core.R as CoreR
import app.kanap.data.SeerrMedia
import app.kanap.data.SeerrMediaType
import app.kanap.data.SeerrRequest
import app.kanap.data.SeerrSeason
import app.kanap.data.SeerrSession
import app.kanap.data.SeerrStatus
import app.kanap.data.UiText
import app.kanap.util.ObserveAsEvents
import app.kanap.viewmodel.ExploreAction
import app.kanap.viewmodel.ExploreEvent
import app.kanap.viewmodel.ExploreList
import app.kanap.viewmodel.ExploreState
import app.kanap.viewmodel.ExploreViewModel
import app.kanap.viewmodel.RequestSheetState
import app.kit.theme.Space
import coil3.compose.AsyncImage
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun ExploreScreen(
    navigateToList: (ExploreList) -> Unit,
    viewModel: ExploreViewModel = viewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    LaunchedEffect(true) { viewModel.load() }
    RequestedSnackbar(viewModel)

    ExploreScreenLayout(
        state = state,
        onAction = { action ->
            if (action is ExploreAction.OnListClick) navigateToList(action.list)
            viewModel.onAction(action)
        },
    )
}

@Composable
private fun RequestedSnackbar(viewModel: ExploreViewModel) {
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

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun ExploreScreenLayout(state: ExploreState, onAction: (ExploreAction) -> Unit) {
    var showDisconnectDialog by rememberSaveable { mutableStateOf(false) }

    Scaffold(
        modifier = Modifier.fillMaxSize().recalculateWindowInsets(),
        topBar = {
            PageTopBar(title = stringResource(CoreR.string.title_explore)) {
                if (state.session != null) {
                    IconButton(
                        onClick = { showDisconnectDialog = true },
                        shapes = IconButtonDefaults.shapes(),
                    ) {
                        Icon(
                            painter = painterResource(CoreR.drawable.ic_log_out),
                            contentDescription = stringResource(CoreR.string.seerr_disconnect),
                        )
                    }
                }
            }
        },
        contentWindowInsets = WindowInsets.statusBars.union(WindowInsets.displayCutout),
    ) { innerPadding ->
        if (state.session == null) {
            ConnectForm(
                state = state,
                onAction = onAction,
                modifier = Modifier.padding(innerPadding),
            )
        } else {
            ExploreContent(
                state = state,
                onAction = onAction,
                modifier = Modifier.padding(innerPadding),
            )
        }
    }

    ExploreSheet(state = state, onAction = onAction)
    if (showDisconnectDialog && state.session != null) {
        DisconnectDialog(
            onDisconnect = {
                showDisconnectDialog = false
                onAction(ExploreAction.OnDisconnectClick)
            },
            onDismiss = { showDisconnectDialog = false },
        )
    }
}

@Composable
private fun ExploreSheet(state: ExploreState, onAction: (ExploreAction) -> Unit) {
    state.sheet?.let { sheet ->
        RequestSheet(
            state = sheet,
            onRequest = { seasons ->
                onAction(ExploreAction.OnRequestClick(sheet.media, seasons))
            },
            onDismiss = { onAction(ExploreAction.OnSheetDismiss) },
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun DisconnectDialog(onDisconnect: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(CoreR.string.seerr_disconnect_title)) },
        text = { Text(stringResource(CoreR.string.seerr_disconnect_text)) },
        confirmButton = {
            TextButton(onClick = onDisconnect, shapes = ButtonDefaults.shapes()) {
                Text(stringResource(CoreR.string.seerr_disconnect_confirm))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, shapes = ButtonDefaults.shapes()) {
                Text(stringResource(CoreR.string.cancel))
            }
        },
    )
}

@Composable
private fun ConnectForm(
    state: ExploreState,
    onAction: (ExploreAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    var address by rememberSaveable(state.address) { mutableStateOf(state.address) }
    val doConnect = { onAction(ExploreAction.OnConnectClick(address)) }

    Box(modifier = modifier.fillMaxSize().imePadding(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier =
                Modifier.widthIn(max = 480.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(Space.S24)
                    .padding(bottom = LocalBarSpace.current),
            verticalArrangement = Arrangement.spacedBy(Space.S16),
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
private fun ExploreContent(
    state: ExploreState,
    onAction: (ExploreAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    var query by rememberSaveable(state.session) { mutableStateOf("") }

    LaunchedEffect(query, state.session) {
        if (query.isNotBlank()) delay(300.milliseconds)
        onAction(ExploreAction.Search(query))
    }

    Column(modifier = modifier.fillMaxSize()) {
        SearchField(
            query = query,
            onQueryChange = { query = it },
            modifier =
                Modifier.fillMaxWidth().padding(horizontal = Space.S24).padding(bottom = Space.S8),
        )
        RefreshBox(state = state, onAction = onAction, modifier = Modifier.weight(1f)) {
            if (query.isBlank()) {
                ExploreRows(state = state, onAction = onAction)
            } else {
                MediaGrid(state = state, onAction = onAction)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun RefreshBox(
    state: ExploreState,
    onAction: (ExploreAction) -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    val pullToRefreshState = rememberPullToRefreshState()
    val isRefreshing = state.isLoading || state.isSearching
    PullToRefreshBox(
        isRefreshing = isRefreshing,
        onRefresh = { onAction(ExploreAction.OnRefresh) },
        modifier = modifier,
        state = pullToRefreshState,
        indicator = {
            PullToRefreshDefaults.LoadingIndicator(
                state = pullToRefreshState,
                isRefreshing = isRefreshing,
                modifier = Modifier.align(Alignment.TopCenter),
            )
        },
        content = content,
    )
}

@Composable
private fun ExploreRows(state: ExploreState, onAction: (ExploreAction) -> Unit) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = Space.S8, bottom = Space.S24 + LocalBarSpace.current),
        verticalArrangement = Arrangement.spacedBy(Space.S16),
    ) {
        state.error?.let { error ->
            item(key = "error") {
                ErrorText(error, Modifier.padding(horizontal = Space.S24))
            }
        }
        items(ExploreList.entries, key = { it.name }) { list ->
            val media = list.discovery?.let { state.lists[it] }
            val requests = state.requests.takeIf { list == ExploreList.REQUESTS }
            if (!media.isNullOrEmpty() || !requests.isNullOrEmpty()) {
                ExploreRow(
                    list = list,
                    onShowAll = { onAction(ExploreAction.OnListClick(list)) },
                ) {
                    items(media.orEmpty(), key = { "${it.type}-${it.id}" }) {
                        RequestCard(
                            media = it,
                            onClick = { onAction(ExploreAction.OnMediaClick(it)) },
                            modifier = Modifier.width(136.dp),
                        )
                    }
                    items(requests.orEmpty(), key = { it.id }) { request ->
                        RequestCard(
                            request = request,
                            onClick = { onAction(ExploreAction.OnMediaClick(it)) },
                            modifier = Modifier.width(136.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ExploreRow(
    list: ExploreList,
    onShowAll: () -> Unit,
    content: LazyListScope.() -> Unit,
) {
    val title = stringResource(list.title)
    Column {
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = Space.S24, end = Space.S12),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = title,
                modifier = Modifier.weight(1f).semantics { heading() },
                style = MaterialTheme.typography.titleLarge,
            )
            IconButton(onClick = onShowAll) {
                Icon(
                    painter = painterResource(CoreR.drawable.ic_arrow_right),
                    contentDescription = stringResource(CoreR.string.show_all, title),
                )
            }
        }
        LazyRow(
            contentPadding = PaddingValues(horizontal = Space.S24),
            horizontalArrangement = Arrangement.spacedBy(Space.S16),
            content = content,
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun MediaGrid(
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
private fun ErrorText(error: UiText, modifier: Modifier = Modifier) {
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
            state = state,
            onAction = onAction,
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
private fun ExploreScreenLayoutPreview() {
    KanapTheme {
        ExploreScreenLayout(
            state =
                ExploreState(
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
            onAction = {},
        )
    }
}

@PreviewScreenSizes
@Composable
private fun ExploreScreenLayoutConnectPreview() {
    KanapTheme {
        ExploreScreenLayout(
            state = ExploreState(),
            onAction = {},
        )
    }
}

@Composable
private fun mediaDetails(media: SeerrMedia): String {
    val type =
        if (media.type == SeerrMediaType.TV) CoreR.string.seerr_type_show
        else CoreR.string.seerr_type_movie
    return listOfNotNull(media.year, stringResource(type)).joinToString(" · ")
}

@Composable
fun RequestCard(media: SeerrMedia, onClick: () -> Unit, modifier: Modifier = Modifier) {
    RequestCard(
        title = media.title,
        details = mediaDetails(media),
        posterUrl = media.posterUrl,
        status = media.status,
        modifier = modifier.clip(MaterialTheme.shapes.small).clickable(onClick = onClick),
    )
}

@Composable
fun RequestCard(
    request: SeerrRequest,
    onClick: (SeerrMedia) -> Unit,
    modifier: Modifier = Modifier,
) {
    val details =
        listOfNotNull(
            request.seasons
                .takeIf { it.isNotEmpty() }
                ?.let { "${stringResource(CoreR.string.seasons)}: ${it.joinToString()}" },
            if (request.is4k) stringResource(CoreR.string.seerr_4k) else null,
        )
    RequestCard(
        title = request.title ?: stringResource(CoreR.string.seerr_no_title),
        details = details.joinToString(" · ").ifEmpty { null },
        posterUrl = request.posterUrl,
        status = request.status,
        modifier =
            request.media?.let {
                modifier.clip(MaterialTheme.shapes.small).clickable { onClick(it) }
            } ?: modifier,
    )
}

@Composable
private fun RequestCard(
    title: String,
    details: String?,
    posterUrl: String?,
    status: SeerrStatus,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        AsyncImage(
            model = posterUrl,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier =
                Modifier.fillMaxWidth()
                    .aspectRatio(0.66f)
                    .clip(MaterialTheme.shapes.small)
                    .background(MaterialTheme.colorScheme.surfaceContainer),
        )
        Spacer(modifier = Modifier.height(Space.S4))
        Text(
            text = title,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            style = MaterialTheme.typography.bodyMediumEmphasized,
        )
        if (details != null) {
            Text(
                text = details,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.bodySmall,
            )
        }
        StatusLabel(status)
    }
}

@Composable
private fun StatusLabel(status: SeerrStatus, modifier: Modifier = Modifier) {
    val label = status.labelRes ?: return
    val color =
        when (status) {
            SeerrStatus.AVAILABLE,
            SeerrStatus.PARTIALLY_AVAILABLE -> MaterialTheme.colorScheme.primary
            SeerrStatus.DECLINED,
            SeerrStatus.FAILED,
            SeerrStatus.BLOCKLISTED -> MaterialTheme.colorScheme.error
            else -> MaterialTheme.colorScheme.onSurfaceVariant
        }
    val icon =
        when (status) {
            SeerrStatus.AVAILABLE,
            SeerrStatus.PARTIALLY_AVAILABLE -> CoreR.drawable.ic_check
            SeerrStatus.DECLINED,
            SeerrStatus.FAILED,
            SeerrStatus.BLOCKLISTED -> CoreR.drawable.ic_x
            SeerrStatus.DELETED -> CoreR.drawable.ic_trash
            else -> CoreR.drawable.ic_clock
        }
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(Space.S4),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            painter = painterResource(icon),
            contentDescription = null,
            modifier = Modifier.size(16.dp),
            tint = color,
        )
        Text(
            text = stringResource(label),
            color = color,
            style = MaterialTheme.typography.labelMedium,
        )
    }
}

@get:StringRes
val SeerrStatus.labelRes: Int?
    get() =
        when (this) {
            SeerrStatus.NONE -> null
            SeerrStatus.PENDING -> CoreR.string.seerr_status_pending
            SeerrStatus.APPROVED -> CoreR.string.seerr_status_approved
            SeerrStatus.PROCESSING -> CoreR.string.seerr_status_processing
            SeerrStatus.PARTIALLY_AVAILABLE -> CoreR.string.seerr_status_partially_available
            SeerrStatus.AVAILABLE -> CoreR.string.seerr_status_available
            SeerrStatus.BLOCKLISTED -> CoreR.string.seerr_status_blocklisted
            SeerrStatus.DELETED -> CoreR.string.seerr_status_deleted
            SeerrStatus.DECLINED -> CoreR.string.seerr_status_declined
            SeerrStatus.FAILED -> CoreR.string.seerr_status_failed
        }

@Preview(showBackground = true)
@Composable
private fun RequestCardPreview() {
    KanapTheme {
        RequestCard(
            media =
                SeerrMedia(
                    id = 1,
                    type = SeerrMediaType.MOVIE,
                    title = "Dune",
                    year = "2021",
                    overview = null,
                    posterUrl = null,
                    status = SeerrStatus.AVAILABLE,
                ),
            onClick = {},
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RequestSheet(
    state: RequestSheetState,
    onRequest: (seasons: List<Int>) -> Unit,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState =
            rememberBottomSheetState(
                initialValue = SheetValue.Hidden,
                enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
            ),
    ) {
        RequestSheetContent(state = state, onRequest = onRequest)
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun RequestSheetContent(
    state: RequestSheetState,
    onRequest: (seasons: List<Int>) -> Unit,
) {
    val media = state.media
    val isShow = media.type == SeerrMediaType.TV
    var selectedSeasons by rememberSaveable(media.id) { mutableStateOf(emptyList<Int>()) }
    val requestable =
        if (media.status == SeerrStatus.BLOCKLISTED) emptyList()
        else state.seasons.orEmpty().filter { it.status.canRequest }.map { it.number }
    val canRequest = if (isShow) requestable.isNotEmpty() else media.status.canRequest

    Column(modifier = Modifier.fillMaxWidth().padding(bottom = Space.S24)) {
        Column(
            modifier = Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()),
        ) {
            Row(
                modifier = Modifier.padding(start = Space.S24, end = Space.S24, bottom = Space.S16),
                horizontalArrangement = Arrangement.spacedBy(Space.S16),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AsyncImage(
                    model = media.posterUrl,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier =
                        Modifier.size(width = 72.dp, height = 108.dp)
                            .clip(MaterialTheme.shapes.medium)
                            .background(MaterialTheme.colorScheme.surfaceContainerHighest),
                )
                Column(verticalArrangement = Arrangement.spacedBy(Space.S4)) {
                    Text(
                        text = media.title,
                        modifier = Modifier.semantics { heading() },
                        style = MaterialTheme.typography.headlineSmallEmphasized,
                    )
                    Text(
                        text = mediaDetails(media),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    StatusLabel(media.status)
                }
            }
            media.overview?.let { overview ->
                Text(
                    text = overview,
                    modifier =
                        Modifier.padding(start = Space.S24, end = Space.S24, bottom = Space.S16),
                    maxLines = 6,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
            if (isShow && state.seasons != null) {
                Row(
                    modifier =
                        Modifier.heightIn(min = 48.dp).padding(start = Space.S24, end = Space.S12),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(CoreR.string.seasons),
                        modifier = Modifier.weight(1f).semantics { heading() },
                        style = MaterialTheme.typography.titleMedium,
                    )
                    if (requestable.isNotEmpty()) {
                        val allSelected = selectedSeasons.size == requestable.size
                        TextButton(
                            onClick = {
                                selectedSeasons = if (allSelected) emptyList() else requestable
                            },
                            shapes = ButtonDefaults.shapes(),
                            enabled = !state.isLoading,
                        ) {
                            Text(
                                stringResource(
                                    if (allSelected) CoreR.string.seerr_clear_all
                                    else CoreR.string.seerr_select_all,
                                ),
                            )
                        }
                    }
                }
                state.seasons!!.forEach { season ->
                    SeasonRow(
                        season = season,
                        checked = season.number in selectedSeasons,
                        enabled = season.number in requestable && !state.isLoading,
                        onCheckedChange = { checked ->
                            selectedSeasons =
                                if (checked) selectedSeasons + season.number
                                else selectedSeasons - season.number
                        },
                    )
                }
            }
            if (state.isLoading) {
                LoadingIndicator(
                    modifier = Modifier.size(48.dp).align(Alignment.CenterHorizontally),
                )
            }
            state.error?.let { ErrorText(it, Modifier.padding(horizontal = Space.S24)) }
        }
        if (canRequest) {
            val height = ButtonDefaults.MediumContainerHeight
            Button(
                onClick = { onRequest(selectedSeasons.sorted()) },
                shapes = ButtonDefaults.shapesFor(height),
                modifier =
                    Modifier.fillMaxWidth()
                        .padding(start = Space.S24, top = Space.S16, end = Space.S24)
                        .heightIn(min = height),
                enabled = !state.isLoading && (!isShow || selectedSeasons.isNotEmpty()),
                contentPadding = ButtonDefaults.contentPaddingFor(height),
            ) {
                Text(
                    text =
                        when {
                            !isShow -> stringResource(CoreR.string.seerr_request)
                            selectedSeasons.isEmpty() ->
                                stringResource(CoreR.string.seerr_choose_seasons)
                            else ->
                                pluralStringResource(
                                    CoreR.plurals.seerr_request_seasons,
                                    selectedSeasons.size,
                                    selectedSeasons.size,
                                )
                        },
                    style = ButtonDefaults.textStyleFor(height),
                )
            }
        }
    }
}

@Composable
private fun SeasonRow(
    season: SeerrSeason,
    checked: Boolean,
    enabled: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier =
            Modifier.fillMaxWidth()
                .heightIn(min = 56.dp)
                .toggleable(
                    value = checked,
                    enabled = enabled,
                    role = Role.Checkbox,
                    onValueChange = onCheckedChange,
                )
                .padding(horizontal = Space.S24),
        horizontalArrangement = Arrangement.spacedBy(Space.S16),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (season.status.canRequest) {
            Checkbox(checked = checked, onCheckedChange = null, enabled = enabled)
        }
        Text(
            text = season.name ?: stringResource(CoreR.string.season_number, season.number),
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.bodyLarge,
        )
        StatusLabel(season.status)
    }
}

@Preview(showBackground = true)
@Composable
private fun RequestSheetPreview() {
    KanapTheme {
        RequestSheetContent(
            state =
                RequestSheetState(
                    media =
                        SeerrMedia(
                            id = 1,
                            type = SeerrMediaType.TV,
                            title = "Severance",
                            year = "2022",
                            overview = "Mark leads a team of office workers.",
                            posterUrl = null,
                            status = SeerrStatus.PARTIALLY_AVAILABLE,
                        ),
                    seasons =
                        listOf(
                            SeerrSeason(1, "Season 1", SeerrStatus.AVAILABLE),
                            SeerrSeason(2, "Season 2", SeerrStatus.NONE),
                        ),
                ),
            onRequest = {},
        )
    }
}
