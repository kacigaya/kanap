package app.kanap.ui

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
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
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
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
import app.kanap.util.ObserveAsEvents
import app.kanap.viewmodel.RequestDialogState
import app.kanap.viewmodel.RequestsAction
import app.kanap.viewmodel.RequestsEvent
import app.kanap.viewmodel.RequestsState
import app.kanap.viewmodel.RequestsViewModel
import app.kit.theme.Space
import coil3.compose.AsyncImage
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun RequestsScreen(viewModel: RequestsViewModel = viewModel()) {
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
        snackbarHost = {
            SnackbarHost(
                snackbarHostState,
                modifier = Modifier.padding(bottom = LocalBarSpace.current),
            )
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
                Modifier.fillMaxWidth().padding(horizontal = Space.S24).padding(bottom = Space.S8),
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
                contentPadding =
                    PaddingValues(all = Space.S24) + PaddingValues(bottom = LocalBarSpace.current),
                horizontalArrangement = Arrangement.spacedBy(Space.S24),
                verticalArrangement = Arrangement.spacedBy(Space.S24),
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
    KanapTheme {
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
    KanapTheme {
        RequestsScreenLayout(
            state = RequestsState(),
            snackbarHostState = remember { SnackbarHostState() },
            onAction = {},
        )
    }
}

@Composable
fun RequestCard(media: SeerrMedia, onClick: () -> Unit, modifier: Modifier = Modifier) {
    RequestCard(
        title = media.title,
        details =
            stringResource(
                if (media.type == SeerrMediaType.TV) CoreR.string.shows_label
                else CoreR.string.movies_label,
            ) + media.year?.let { " · $it" }.orEmpty(),
        posterUrl = media.posterUrl,
        status = media.status,
        modifier = modifier.clip(MaterialTheme.shapes.small).clickable(onClick = onClick),
    )
}

@Composable
fun RequestCard(request: SeerrRequest, modifier: Modifier = Modifier) {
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
        modifier = modifier,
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
        status.labelRes?.let { labelRes ->
            Text(
                text = stringResource(labelRes),
                color =
                    if (status == SeerrStatus.DECLINED || status == SeerrStatus.FAILED) {
                        MaterialTheme.colorScheme.error
                    } else {
                        MaterialTheme.colorScheme.primary
                    },
                style = MaterialTheme.typography.labelMediumEmphasized,
            )
        }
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

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun RequestDialog(
    state: RequestDialogState,
    onRequest: (seasons: List<Int>) -> Unit,
    onDismiss: () -> Unit,
) {
    val media = state.media
    var selectedSeasons by rememberSaveable(media.id) { mutableStateOf(emptyList<Int>()) }
    val canRequest =
        if (media.type == SeerrMediaType.TV) {
            media.status != SeerrStatus.BLOCKLISTED &&
                state.seasons.orEmpty().any { it.status.canRequest }
        } else {
            media.status.canRequest
        }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = media.title) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(Space.S8),
            ) {
                media.status.labelRes?.let { labelRes ->
                    Text(
                        text = stringResource(labelRes),
                        color = MaterialTheme.colorScheme.primary,
                        style = MaterialTheme.typography.labelLargeEmphasized,
                    )
                }
                media.overview?.let { overview ->
                    Text(text = overview, maxLines = 6, overflow = TextOverflow.Ellipsis)
                }
                state.seasons?.forEach { season ->
                    SeasonRow(
                        season = season,
                        checked = season.number in selectedSeasons,
                        enabled =
                            season.status.canRequest &&
                                media.status != SeerrStatus.BLOCKLISTED &&
                                !state.isLoading,
                        onCheckedChange = { checked ->
                            selectedSeasons =
                                if (checked) selectedSeasons + season.number
                                else selectedSeasons - season.number
                        },
                    )
                }
                if (state.isLoading) {
                    LoadingIndicator(
                        modifier = Modifier.size(48.dp).align(Alignment.CenterHorizontally),
                    )
                }
                state.error?.let { error ->
                    Text(text = error.asString(), color = MaterialTheme.colorScheme.error)
                }
            }
        },
        confirmButton = {
            if (canRequest) {
                Button(
                    onClick = { onRequest(selectedSeasons.sorted()) },
                    shapes = ButtonDefaults.shapes(),
                    enabled =
                        !state.isLoading &&
                            (media.type == SeerrMediaType.MOVIE || selectedSeasons.isNotEmpty()),
                ) {
                    Text(text = stringResource(CoreR.string.seerr_request))
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, shapes = ButtonDefaults.shapes()) {
                Text(text = stringResource(CoreR.string.close))
            }
        },
    )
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
                .heightIn(min = 48.dp)
                .toggleable(
                    value = checked,
                    enabled = enabled,
                    role = Role.Checkbox,
                    onValueChange = onCheckedChange,
                ),
        horizontalArrangement = Arrangement.spacedBy(Space.S16),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Checkbox(checked = checked, onCheckedChange = null, enabled = enabled)
        Column {
            Text(
                text = season.name ?: stringResource(CoreR.string.season_number, season.number),
                color = MaterialTheme.colorScheme.onSurface,
                style = MaterialTheme.typography.bodyLarge,
            )
            season.status.labelRes?.let { labelRes ->
                Text(text = stringResource(labelRes), style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

@Preview
@Composable
private fun RequestDialogPreview() {
    KanapTheme {
        RequestDialog(
            state =
                RequestDialogState(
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
            onDismiss = {},
        )
    }
}
