package app.kanap.ui

import android.net.Uri
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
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
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.painter.ColorPainter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewScreenSizes
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import app.kanap.core.R as CoreR
import app.kanap.data.SeerrDiscovery
import app.kanap.data.SeerrMedia
import app.kanap.data.SeerrMediaType
import app.kanap.data.SeerrRequest
import app.kanap.data.SeerrSeason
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
import app.kit.ui.ConfirmDialog
import app.kit.ui.RefreshBox
import coil3.compose.AsyncImage
import kotlin.math.abs
import kotlinx.coroutines.launch

@Composable
internal fun RequestedSnackbar(viewModel: ExploreViewModel) {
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

@Composable
fun SeerrConnectScreen(
    address: String,
    navigateBack: () -> Unit,
    viewModel: ExploreViewModel = viewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    LaunchedEffect(state.session) { if (state.session != null) navigateBack() }

    SeerrConnectLayout(
        state = state.copy(address = state.address.ifEmpty { address }),
        onAction = viewModel::onAction,
        onBack = navigateBack,
    )
}

@Composable
internal fun SeerrConnectLayout(
    state: ExploreState,
    onAction: (ExploreAction) -> Unit,
    onBack: () -> Unit,
) {
    Scaffold(
        modifier = Modifier.fillMaxSize().recalculateWindowInsets(),
        topBar = {
            PageTopBar(title = stringResource(CoreR.string.seerr_connect_title), onBack = onBack)
        },
        contentWindowInsets = WindowInsets.statusBars.union(WindowInsets.displayCutout),
    ) { innerPadding ->
        ConnectForm(
            state = state,
            onAction = onAction,
            modifier = Modifier.padding(innerPadding),
        )
    }
}

@Composable
internal fun SeerrConnectRow(error: UiText?, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .clickable(onClick = onClick)
                .padding(horizontal = Space.S24, vertical = Space.S16),
        horizontalArrangement = Arrangement.spacedBy(Space.S12),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(painter = painterResource(CoreR.drawable.ic_compass), contentDescription = null)
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(CoreR.string.seerr_connect_title),
                style = MaterialTheme.typography.bodyLarge,
            )
            Text(
                text = error?.asString() ?: stringResource(CoreR.string.seerr_connect_text),
                color =
                    if (error == null) MaterialTheme.colorScheme.onSurfaceVariant
                    else MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodyMedium,
            )
        }
        Icon(painter = painterResource(CoreR.drawable.ic_arrow_right), contentDescription = null)
    }
}

@Composable
internal fun ExploreSheet(state: ExploreState, onAction: (ExploreAction) -> Unit) {
    state.sheet?.let { sheet ->
        RecedePage()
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
    ConfirmDialog(
        title = stringResource(CoreR.string.seerr_disconnect_title),
        text = stringResource(CoreR.string.seerr_disconnect_text),
        confirmLabel = stringResource(CoreR.string.seerr_disconnect_confirm),
        cancelLabel = stringResource(CoreR.string.cancel),
        onConfirm = onDisconnect,
        onDismiss = onDismiss,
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
                text = stringResource(CoreR.string.seerr_connect_text),
                style = MaterialTheme.typography.bodyLarge,
            )
            TextField(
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
                shape = TextFieldDefaults.roundedShape,
                colors = TextFieldDefaults.tonalColors(),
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

private const val SHOWN_REQUESTS = 3

internal fun LazyListScope.exploreSections(
    state: ExploreState,
    popular: ExploreList,
    onPopularChange: (ExploreList) -> Unit,
    onAction: (ExploreAction) -> Unit,
) {
    val trending = state.lists[SeerrDiscovery.TRENDING].orEmpty()
    if (trending.isNotEmpty()) {
        item(key = "trending") {
            TrendingSection(
                items = trending,
                onAction = onAction,
                modifier = Modifier.zIndex(-1f),
            )
        }
    }
    val requests = state.requests.orEmpty()
    if (requests.isNotEmpty()) {
        item(key = "requests") {
            Column {
                ExploreHeader(ExploreList.REQUESTS, onAction)
                requests.take(SHOWN_REQUESTS).forEach { request ->
                    RequestRow(
                        request = request,
                        onClick = { onAction(ExploreAction.OnMediaClick(it)) },
                    )
                }
            }
        }
    }
    val popularLists =
        listOf(ExploreList.MOVIES, ExploreList.SHOWS).filter {
            !state.lists[it.discovery].isNullOrEmpty()
        }
    if (popularLists.isNotEmpty()) {
        item(key = "popular") {
            PopularSection(
                lists = popularLists,
                selected = popular.takeIf { it in popularLists } ?: popularLists.first(),
                state = state,
                onSelect = onPopularChange,
                onAction = onAction,
            )
        }
    }
}

@Composable
private fun ExploreHeader(
    list: ExploreList,
    onAction: (ExploreAction) -> Unit,
    title: String = stringResource(list.title),
    position: String? = null,
) {
    SectionHeader(title = title, modifier = Modifier.padding(horizontal = Space.S24)) {
        position?.let {
            Text(
                text = it,
                modifier = Modifier.padding(end = Space.S8),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodyMedium,
            )
        }
        ShowAllButton(
            title = stringResource(list.title),
            onClick = { onAction(ExploreAction.OnListClick(list)) },
        )
    }
}

@Composable
private fun TrendingSection(
    items: List<SeerrMedia>,
    onAction: (ExploreAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    BoxWithConstraints(modifier = modifier) {
        if (maxWidth < DeckMaxWidth) {
            val pagerState = rememberPagerState { items.size }
            val colors = remember { mutableStateMapOf<Int, Color>() }
            Column(
                modifier =
                    Modifier.artworkWash(washAlpha()) {
                        pagerState.blend(items.size) { colors[items[it].id] }
                    },
            ) {
                ExploreHeader(
                    list = ExploreList.TRENDING,
                    onAction = onAction,
                    position =
                        stringResource(
                            CoreR.string.position_of,
                            pagerState.currentPage + 1,
                            items.size,
                        ),
                )
                HeroDeck(
                    items = items,
                    state = pagerState,
                    itemsPadding = PaddingValues(horizontal = Space.S24),
                ) { media, front, offset ->
                    TrendingCard(
                        media = media,
                        enabled = front,
                        textAlpha = { (1f - abs(offset()) * 1.6f).coerceIn(0f, 1f) },
                        onClick = { onAction(ExploreAction.OnMediaClick(media)) },
                        onColor = { colors[media.id] = it },
                    )
                }
            }
        } else {
            Column {
                ExploreHeader(ExploreList.TRENDING, onAction)
                MediaRow(items, onAction)
            }
        }
    }
}

@Composable
private fun TrendingCard(
    media: SeerrMedia,
    enabled: Boolean,
    textAlpha: () -> Float,
    onClick: () -> Unit,
    onColor: (Color) -> Unit,
) {
    val requestable = media.status.canRequest || media.status == SeerrStatus.PARTIALLY_AVAILABLE
    Box(modifier = Modifier.fillMaxSize().clickable(enabled = enabled, onClick = onClick)) {
        AsyncImage(
            model = media.backdropUrl ?: media.posterUrl,
            onSuccess = rememberArtworkColorReader(onColor),
            placeholder = ColorPainter(MaterialTheme.colorScheme.surfaceContainer),
            error = ColorPainter(MaterialTheme.colorScheme.surfaceContainerHighest),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
        HeroScrim()
        Row(
            modifier =
                Modifier.align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .graphicsLayer { alpha = textAlpha() }
                    .padding(horizontal = Space.S16, vertical = Space.S12),
            horizontalArrangement = Arrangement.spacedBy(Space.S12),
            verticalAlignment = Alignment.Bottom,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = media.title,
                    color = Color.White,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.headlineSmallEmphasized,
                )
                Text(
                    text = mediaDetails(media),
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            StatusPill(media.status, requestable)
        }
    }
}

@Composable
internal fun HeroScrim() {
    Canvas(modifier = Modifier.fillMaxSize()) {
        drawRect(
            brush =
                Brush.verticalGradient(
                    0f to Color.Black.copy(alpha = 0.2f),
                    0.45f to Color.Black.copy(alpha = 0.55f),
                    1f to Color.Black.copy(alpha = 0.75f),
                ),
        )
    }
}

@Composable
private fun StatusPill(status: SeerrStatus, requestable: Boolean) {
    val scheme = MaterialTheme.colorScheme
    val largeText = LocalDensity.current.fontScale >= 1.5f
    Surface(
        shape = CircleShape,
        color = if (requestable) scheme.primary else scheme.secondaryContainer,
        contentColor = if (requestable) scheme.onPrimary else scheme.onSecondaryContainer,
    ) {
        Row(
            modifier =
                Modifier.heightIn(min = 40.dp)
                    .widthIn(max = if (largeText) 200.dp else 160.dp)
                    .padding(horizontal = Space.S16),
            horizontalArrangement = Arrangement.spacedBy(Space.S8),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (!largeText) {
                Icon(
                    painter =
                        painterResource(
                            if (requestable) CoreR.drawable.ic_plus else status.iconRes,
                        ),
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
            }
            Text(
                text =
                    stringResource(
                        if (requestable) CoreR.string.seerr_request
                        else status.labelRes ?: CoreR.string.seerr_request,
                    ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.labelLarge,
            )
        }
    }
}

@Composable
private fun PopularSection(
    lists: List<ExploreList>,
    selected: ExploreList,
    state: ExploreState,
    onSelect: (ExploreList) -> Unit,
    onAction: (ExploreAction) -> Unit,
) {
    Column {
        ExploreHeader(
            list = selected,
            onAction = onAction,
            title = stringResource(CoreR.string.explore_popular),
        )
        if (lists.size > 1) {
            SegmentedChoice(
                options =
                    lists.map {
                        if (it == ExploreList.MOVIES) {
                            Segment(
                                stringResource(CoreR.string.movies_label),
                                CoreR.drawable.ic_film,
                            )
                        } else {
                            Segment(stringResource(CoreR.string.shows_label), CoreR.drawable.ic_tv)
                        }
                    },
                selected = lists.indexOf(selected),
                onSelect = { onSelect(lists[it]) },
                description = stringResource(CoreR.string.explore_popular),
                modifier =
                    Modifier.widthIn(max = 480.dp)
                        .padding(start = Space.S24, end = Space.S24, bottom = Space.S8),
            )
        }
        MediaRow(state.lists[selected.discovery].orEmpty(), onAction)
    }
}

@Composable
private fun MediaRow(items: List<SeerrMedia>, onAction: (ExploreAction) -> Unit) {
    LazyRow(
        contentPadding = PaddingValues(horizontal = Space.S24),
        horizontalArrangement = Arrangement.spacedBy(Space.S16),
    ) {
        items(items, key = { "${it.type}-${it.id}" }) { media ->
            RequestCard(
                media = media,
                onClick = { onAction(ExploreAction.OnMediaClick(media)) },
                modifier = Modifier.width(136.dp),
            )
        }
    }
}

internal class Segment(val label: String, @param:DrawableRes val icon: Int)

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun SegmentedChoice(
    options: List<Segment>,
    selected: Int,
    onSelect: (Int) -> Unit,
    description: String,
    modifier: Modifier = Modifier,
    iconsOnly: Boolean = false,
) {
    val scheme = MaterialTheme.colorScheme
    val largeText = LocalDensity.current.fontScale >= 1.5f && !iconsOnly
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .then(
                    if (largeText) Modifier.horizontalScroll(rememberScrollState()) else Modifier,
                )
                .selectableGroup()
                .semantics { contentDescription = description },
        horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
    ) {
        options.forEachIndexed { index, option ->
            ToggleButton(
                checked = index == selected,
                onCheckedChange = { onSelect(index) },
                modifier =
                    (if (largeText) Modifier else Modifier.weight(1f)).semantics {
                        role = Role.RadioButton
                        this.selected = index == selected
                    },
                shapes =
                    when (index) {
                        0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                        options.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                        else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
                    },
                colors =
                    ToggleButtonDefaults.colors(
                        containerColor = scheme.surfaceContainerHigh,
                        contentColor = scheme.onSurfaceVariant,
                        checkedContainerColor = scheme.primaryContainer,
                        checkedContentColor = scheme.onPrimaryContainer,
                    ),
                contentPadding = PaddingValues(horizontal = if (largeText) Space.S16 else Space.S4),
            ) {
                Icon(
                    painter = painterResource(option.icon),
                    contentDescription = option.label.takeIf { iconsOnly },
                    modifier = Modifier.size(if (iconsOnly) 20.dp else 18.dp),
                )
                if (!iconsOnly) {
                    Spacer(Modifier.width(6.dp))
                    Text(text = option.label, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

private const val REQUEST_STEPS = 4

internal val SeerrStatus.step: Int
    get() =
        when (this) {
            SeerrStatus.PENDING -> 1
            SeerrStatus.APPROVED -> 2
            SeerrStatus.PROCESSING -> 3
            SeerrStatus.PARTIALLY_AVAILABLE,
            SeerrStatus.AVAILABLE -> REQUEST_STEPS
            else -> 0
        }

@Composable
internal fun RequestRow(
    request: SeerrRequest,
    onClick: (SeerrMedia) -> Unit,
    modifier: Modifier = Modifier,
) {
    PosterRow(
        title = AnnotatedString(request.title ?: stringResource(CoreR.string.seerr_no_title)),
        details = requestDetails(request) ?: request.media?.let { mediaDetails(it) },
        onClick = request.media?.let { { onClick(it) } },
        modifier = modifier.widthIn(max = 640.dp),
        poster = {
            AsyncImage(
                model = request.posterUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        },
    ) {
        val step = request.status.step
        if (step > 0) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = Space.S8),
                horizontalArrangement = Arrangement.spacedBy(Space.S4),
            ) {
                repeat(REQUEST_STEPS) { index ->
                    Box(
                        modifier =
                            Modifier.weight(1f)
                                .height(Space.S4)
                                .background(
                                    if (index < step) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.secondaryContainer,
                                    CircleShape,
                                ),
                    )
                }
            }
        }
        StatusLabel(request.status, maxLines = 1)
    }
}

@Composable
internal fun PosterRow(
    title: AnnotatedString,
    details: String?,
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
    poster: @Composable () -> Unit,
    content: @Composable ColumnScope.() -> Unit = {},
) {
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .then(if (onClick == null) Modifier else Modifier.clickable(onClick = onClick))
                .padding(horizontal = Space.S24, vertical = Space.S8),
        horizontalArrangement = Arrangement.spacedBy(Space.S16),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier =
                Modifier.size(width = 56.dp, height = 84.dp)
                    .clip(MaterialTheme.shapes.small)
                    .background(MaterialTheme.colorScheme.surfaceContainer),
        ) {
            poster()
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.bodyLarge,
            )
            details?.let {
                Text(
                    text = it,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            content()
        }
    }
}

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

@PreviewScreenSizes
@Composable
private fun SeerrConnectLayoutPreview() {
    KanapTheme { SeerrConnectLayout(state = ExploreState(), onAction = {}, onBack = {}) }
}

@Composable
internal fun mediaDetails(media: SeerrMedia): String {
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
    RequestCard(
        title = request.title ?: stringResource(CoreR.string.seerr_no_title),
        details = requestDetails(request),
        posterUrl = request.posterUrl,
        status = request.status,
        modifier =
            request.media?.let {
                modifier.clip(MaterialTheme.shapes.small).clickable { onClick(it) }
            } ?: modifier,
    )
}

@Composable
private fun requestDetails(request: SeerrRequest): String? =
    listOfNotNull(
            if (request.is4k) stringResource(CoreR.string.seerr_4k) else null,
            request.seasons
                .takeIf { it.isNotEmpty() }
                ?.let { "${stringResource(CoreR.string.seasons)}: ${it.joinToString()}" },
        )
        .joinToString(" · ")
        .ifEmpty { null }

@Composable
private fun RequestCard(
    title: String,
    details: String?,
    posterUrl: String?,
    status: SeerrStatus,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.semantics(mergeDescendants = true) {}) {
        Box {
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
            StatusBadge(status, Modifier.align(Alignment.TopEnd).padding(Space.S8))
        }
        Spacer(modifier = Modifier.height(Space.S4))
        Text(
            text = title,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            style = MaterialTheme.typography.bodyMediumEmphasized,
        )
        Text(
            text = details.orEmpty(),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            style = MaterialTheme.typography.bodySmall,
        )
    }
}

@Composable
private fun StatusBadge(status: SeerrStatus, modifier: Modifier = Modifier) {
    val label = status.labelRes ?: return
    val scheme = MaterialTheme.colorScheme
    val (container, content) =
        when {
            status.isAvailable -> scheme.primary to scheme.onPrimary
            status.isRefused -> scheme.errorContainer to scheme.onErrorContainer
            else -> scheme.secondaryContainer to scheme.onSecondaryContainer
        }
    Surface(
        modifier = modifier.size(32.dp),
        shape = CircleShape,
        color = container,
        contentColor = content,
        shadowElevation = 3.dp,
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                painter = painterResource(status.iconRes),
                contentDescription = stringResource(label),
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

private val SeerrStatus.isAvailable
    get() = this == SeerrStatus.AVAILABLE || this == SeerrStatus.PARTIALLY_AVAILABLE

private val SeerrStatus.isRefused
    get() =
        this == SeerrStatus.DECLINED ||
            this == SeerrStatus.FAILED ||
            this == SeerrStatus.BLOCKLISTED

private val SeerrStatus.iconRes: Int
    get() =
        when {
            isAvailable -> CoreR.drawable.ic_check
            isRefused -> CoreR.drawable.ic_x
            this == SeerrStatus.DELETED -> CoreR.drawable.ic_trash
            else -> CoreR.drawable.ic_clock
        }

@Composable
internal fun StatusLabel(
    status: SeerrStatus,
    modifier: Modifier = Modifier,
    maxLines: Int = Int.MAX_VALUE,
) {
    val label = status.labelRes ?: return
    val color =
        when {
            status.isAvailable -> MaterialTheme.colorScheme.primary
            status.isRefused -> MaterialTheme.colorScheme.error
            else -> MaterialTheme.colorScheme.onSurfaceVariant
        }
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(Space.S4),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            painter = painterResource(status.iconRes),
            contentDescription = null,
            modifier = Modifier.size(16.dp),
            tint = color,
        )
        Text(
            text = stringResource(label),
            color = color,
            maxLines = maxLines,
            overflow = TextOverflow.Ellipsis,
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
        dragHandle = null,
    ) {
        RequestSheetContent(state = state, onRequest = onRequest)
    }
}

private val SheetBackdropHeight = 192.dp
private val SheetCorner = 28.dp
private val SheetPosterWidth = 104.dp
private val SheetPosterRise = 84.dp
private val SheetPosterSink = 73.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RequestSheetHeader(media: SeerrMedia, logo: Uri?) {
    val textStart = Space.S24 + SheetPosterWidth + Space.S16
    Box(modifier = Modifier.fillMaxWidth().height(SheetBackdropHeight)) {
        AsyncImage(
            model = media.backdropUrl ?: media.posterUrl,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier =
                Modifier.fillMaxSize()
                    .background(MaterialTheme.colorScheme.surfaceContainerHighest),
        )
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawRect(
                Brush.verticalGradient(
                    0f to Color.Black.copy(alpha = 0.45f),
                    0.4f to Color.Transparent,
                ),
            )
            drawRect(
                Brush.verticalGradient(
                    0.25f to Color.Transparent,
                    0.56f to Color.Black.copy(alpha = 0.62f),
                    1f to Color.Black.copy(alpha = 0.7f),
                ),
            )
        }
        Box(
            modifier =
                Modifier.align(Alignment.TopCenter)
                    .padding(top = 22.dp)
                    .size(width = 32.dp, height = Space.S4)
                    .background(Color.White, CircleShape),
        )
        CompositionLocalProvider(LocalContentColor provides Color.White) {
            ItemTitle(
                title = media.title,
                logo = logo,
                modifier =
                    Modifier.align(Alignment.BottomStart)
                        .padding(
                            start = textStart,
                            end = Space.S24,
                            bottom = SheetCorner + Space.S12,
                        ),
                maxWidth = 200.dp,
                maxHeight = 64.dp,
                style = MaterialTheme.typography.headlineSmallEmphasized,
                maxLines = 2,
            )
        }
    }
    Box(
        modifier =
            Modifier.fillMaxWidth()
                .layout { measurable, constraints ->
                    val overlap = SheetCorner.roundToPx()
                    val placeable = measurable.measure(constraints)
                    layout(placeable.width, placeable.height - overlap) {
                        placeable.place(0, -overlap)
                    }
                }
                .background(
                    BottomSheetDefaults.ContainerColor,
                    RoundedCornerShape(topStart = SheetCorner, topEnd = SheetCorner),
                )
                .padding(start = Space.S24, top = Space.S12, end = Space.S24, bottom = Space.S16),
    ) {
        Box(
            modifier =
                Modifier.width(SheetPosterWidth)
                    .height(SheetPosterSink - Space.S12)
                    .wrapContentHeight(Alignment.Bottom, unbounded = true),
        ) {
            AsyncImage(
                model = media.posterUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier =
                    Modifier.fillMaxWidth()
                        .height(SheetPosterRise + SheetPosterSink)
                        .shadow(6.dp, MaterialTheme.shapes.small)
                        .clip(MaterialTheme.shapes.small)
                        .background(MaterialTheme.colorScheme.surfaceContainerHighest),
            )
        }
        Column(
            modifier =
                Modifier.padding(start = SheetPosterWidth + Space.S16)
                    .heightIn(min = SheetPosterSink - Space.S12),
            verticalArrangement = Arrangement.spacedBy(Space.S4),
        ) {
            Text(
                text = mediaDetails(media),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodyMedium,
            )
            StatusLabel(media.status)
        }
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
            RequestSheetHeader(media = media, logo = state.logo)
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
                    fontWeight = FontWeight.Bold,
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
