package app.kanap.ui

import android.app.DownloadManager
import android.text.format.Formatter
import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.recalculateWindowInsets
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FloatingToolbarDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProgressIndicatorDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxState
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewScreenSizes
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import app.kanap.core.R as CoreR
import app.kanap.data.KanapEpisode
import app.kanap.data.KanapItem
import app.kanap.data.KanapMovie
import app.kanap.data.KanapShow
import app.kanap.data.UiText
import app.kanap.download.DownloadProgress
import app.kanap.preview.dummyEpisode
import app.kanap.preview.dummyMovie
import app.kanap.startPlayer
import app.kanap.viewmodel.ActiveDownload
import app.kanap.viewmodel.DownloaderState
import app.kanap.viewmodel.DownloadsAction
import app.kanap.viewmodel.DownloadsState
import app.kanap.viewmodel.DownloadsViewModel
import app.kanap.viewmodel.ReadyDownload
import app.kanap.viewmodel.StorageSpace
import app.kit.theme.Space
import app.kit.ui.ConfirmDialog
import app.kit.ui.SelectionToolbar
import app.kit.ui.SheetAction
import app.kit.ui.StatusMessage
import java.util.UUID
import kotlinx.coroutines.launch

@Composable
fun DownloadsScreen(
    onItemClick: (item: KanapItem) -> Unit,
    onSelectingChange: (Boolean) -> Unit,
    onContentChange: () -> Unit,
    viewModel: DownloadsViewModel = viewModel(),
) {
    val context = LocalContext.current
    val resources = LocalResources.current
    val snackbar = LocalSnackbar.current
    val scope = rememberCoroutineScope()
    val state by viewModel.state.collectAsStateWithLifecycle()
    var swiped by remember { mutableStateOf<ReadyDownload?>(null) }

    DisposableEffect(viewModel) {
        onDispose { swiped?.let { viewModel.onAction(DownloadsAction.OnSwipeCommit(it)) } }
    }
    LifecycleStartEffect(viewModel) {
        viewModel.start()
        onStopOrDispose { viewModel.stop() }
    }
    LaunchedEffect(state.active.size, state.ready.size) { onContentChange() }

    DownloadsScreenLayout(
        state = state,
        onAction = { action ->
            when (action) {
                is DownloadsAction.OnItemClick -> onItemClick(action.item)
                is DownloadsAction.OnPlayClick -> context.startPlayer(action.item)
                is DownloadsAction.OnSwipe -> {
                    swiped = action.download
                    snackbar.currentSnackbarData?.dismiss()
                    scope.launch {
                        val result =
                            snackbar.showSnackbar(
                                message = resources.getString(CoreR.string.download_deleted),
                                actionLabel = resources.getString(CoreR.string.undo),
                                duration = SnackbarDuration.Long,
                            )
                        viewModel.onAction(
                            if (result == SnackbarResult.ActionPerformed) {
                                DownloadsAction.OnSwipeUndo(action.download)
                            } else {
                                DownloadsAction.OnSwipeCommit(action.download)
                            },
                        )
                        if (swiped == action.download) swiped = null
                    }
                }
                else -> Unit
            }
            viewModel.onAction(action)
        },
        onSelectingChange = onSelectingChange,
    )
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun DownloadsScreenLayout(
    state: DownloadsState,
    onAction: (DownloadsAction) -> Unit,
    onSelectingChange: (Boolean) -> Unit = {},
    initialSelection: Set<UUID> = emptySet(),
) {
    val context = LocalContext.current
    var cancelItem by remember { mutableStateOf<KanapItem?>(null) }
    var deleteDownloads by remember { mutableStateOf(emptyList<ReadyDownload>()) }
    var selectedIds by remember { mutableStateOf(initialSelection) }
    var expandedIds by rememberSaveable { mutableStateOf(emptyList<String>()) }
    val selected = state.ready.filter { it.item.id in selectedIds }
    val selecting = selected.isNotEmpty()
    val endSelection = { selectedIds = emptySet() }
    val toggle = { download: ReadyDownload ->
        val id = download.item.id
        selectedIds = if (id in selectedIds) selectedIds - id else selectedIds + id
    }
    val currentOnSelectingChange by rememberUpdatedState(onSelectingChange)

    LaunchedEffect(selecting) { currentOnSelectingChange(selecting) }
    DisposableEffect(Unit) { onDispose { currentOnSelectingChange(false) } }
    BackHandler(selecting) { endSelection() }

    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            modifier = Modifier.fillMaxSize().recalculateWindowInsets(),
            topBar = {
                if (selecting) {
                    PageTopBar(
                        title =
                            pluralStringResource(
                                CoreR.plurals.downloads_selected,
                                selected.size,
                                selected.size,
                            ),
                        details =
                            Formatter.formatShortFileSize(context, selected.sumOf { it.bytes }),
                        onClose = endSelection,
                    )
                } else {
                    PageTopBar(
                        title = stringResource(CoreR.string.title_download),
                        details =
                            state.readyBytes
                                .takeIf { it > 0 && state.storage == null }
                                ?.let {
                                    stringResource(
                                        CoreR.string.downloads_total,
                                        Formatter.formatShortFileSize(context, it),
                                    )
                                },
                    )
                }
            },
            contentWindowInsets = WindowInsets.statusBars.union(WindowInsets.displayCutout),
        ) { innerPadding ->
            LazyColumn(
                modifier = Modifier.padding(innerPadding).fillMaxSize(),
                contentPadding =
                    PaddingValues(
                        bottom =
                            Space.S24 +
                                if (selecting) floatingNavBarSpace() else LocalBarSpace.current,
                    ),
            ) {
                if (!state.isLoading && state.active.isEmpty() && state.ready.isEmpty()) {
                    item(key = "empty") {
                        StatusMessage(
                            title =
                                state.error?.localizedMessage
                                    ?: stringResource(CoreR.string.no_downloads),
                            modifier = Modifier.padding(top = 80.dp),
                            icon =
                                painterResource(
                                    if (state.error == null) CoreR.drawable.ic_download
                                    else CoreR.drawable.ic_alert_circle,
                                ),
                            body =
                                if (state.error == null)
                                    stringResource(CoreR.string.no_downloads_text)
                                else null,
                            iconShape = MaterialShapes.Cookie9Sided.toShape(),
                        )
                    }
                }
                if (!selecting) {
                    state.storage?.let { storage ->
                        item(key = "storage") {
                            StorageBar(storage = storage, kanapBytes = state.readyBytes)
                        }
                    }
                    state.active.firstOrNull()?.let { download ->
                        item(key = "active-${download.item.id}") {
                            ActiveDownloadCard(
                                download = download,
                                onClick = { onAction(DownloadsAction.OnItemClick(download.item)) },
                                onCancelClick = { cancelItem = download.item },
                                modifier = Modifier.animateItem(),
                            )
                        }
                    }
                    items(state.active.drop(1), key = { "active-${it.item.id}" }) { download ->
                        ActiveDownloadRow(
                            download = download,
                            onClick = { onAction(DownloadsAction.OnItemClick(download.item)) },
                            onCancelClick = { cancelItem = download.item },
                            modifier = Modifier.animateItem(),
                        )
                    }
                }
                if (state.ready.isNotEmpty()) {
                    item(key = "ready") {
                        SectionHeader(
                            title = stringResource(CoreR.string.downloads_ready),
                            modifier =
                                Modifier.padding(horizontal = Space.S24).padding(top = Space.S8),
                        )
                    }
                }
                state.ready.forEach { download ->
                    val id = download.item.id
                    val expanded = !selecting && id.toString() in expandedIds
                    item(key = "ready-$id") {
                        ReadyDownloadRow(
                            download = download,
                            selected = if (selecting) id in selectedIds else null,
                            onClick = {
                                if (selecting) toggle(download)
                                else onAction(DownloadsAction.OnItemClick(download.item))
                            },
                            onLongClick = { toggle(download) },
                            onPlayClick = { onAction(DownloadsAction.OnPlayClick(download.item)) },
                            onSwipe = { onAction(DownloadsAction.OnSwipe(download)) },
                            modifier = Modifier.animateItem(),
                            expanded = expanded.takeIf { download.item is KanapShow },
                            onExpandClick = {
                                expandedIds =
                                    if (expanded) expandedIds - id.toString()
                                    else expandedIds + id.toString()
                            },
                        )
                    }
                    if (expanded) {
                        items(download.files, key = { "file-${it.id}" }) { file ->
                            val episode = ReadyDownload(file, listOf(file))
                            EpisodeDownloadRow(
                                download = episode,
                                onClick = { onAction(DownloadsAction.OnItemClick(file)) },
                                onPlayClick = { onAction(DownloadsAction.OnPlayClick(file)) },
                                onSwipe = { onAction(DownloadsAction.OnSwipe(episode)) },
                                modifier = Modifier.animateItem(),
                            )
                        }
                    }
                }
            }
        }

        if (selecting) {
            SelectionToolbar(
                actions =
                    listOf(
                        SheetAction(
                            label = stringResource(CoreR.string.seerr_select_all),
                            icon = painterResource(CoreR.drawable.ic_list_checks),
                            enabled = selected.size < state.ready.size,
                            onClick = {
                                selectedIds = state.ready.mapTo(mutableSetOf()) { it.item.id }
                            },
                        ),
                        SheetAction(
                            label = stringResource(CoreR.string.delete_download),
                            icon = painterResource(CoreR.drawable.ic_trash),
                            onClick = { deleteDownloads = selected },
                        ),
                    ),
                modifier =
                    Modifier.align(Alignment.BottomCenter)
                        .navigationBarsPadding()
                        .padding(bottom = FloatingToolbarDefaults.ScreenOffset),
            )
        }
    }

    cancelItem?.let { item ->
        CancelDownloadDialog(
            onCancel = {
                cancelItem = null
                onAction(DownloadsAction.OnCancelClick(item))
            },
            onDismiss = { cancelItem = null },
        )
    }
    if (deleteDownloads.isNotEmpty()) {
        DeleteDownloadDialog(
            count = deleteDownloads.size,
            onDelete = {
                onAction(DownloadsAction.OnDeleteClick(deleteDownloads))
                deleteDownloads = emptyList()
                endSelection()
            },
            onDismiss = { deleteDownloads = emptyList() },
        )
    }
}

@Composable
private fun itemTitle(item: KanapItem): String =
    if (item is KanapEpisode) "${item.seriesName} · ${item.number}" else item.name

@Composable
private fun DownloadRow(
    item: KanapItem,
    onClick: () -> Unit,
    action: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    selected: Boolean? = null,
    onLongClick: (() -> Unit)? = null,
    details: @Composable ColumnScope.() -> Unit,
) {
    val containerColor by
        animateColorAsState(
            if (selected == true) MaterialTheme.colorScheme.secondaryContainer
            else MaterialTheme.colorScheme.surface,
            label = "selected",
        )
    val grouped = item is KanapShow
    val artwork = rememberArtworkColor(item.id)
    val surface = MaterialTheme.colorScheme.surface
    val token = rememberArtworkToken()
    val transitions = LocalArtworkTransitions.current
    val posterShape = MaterialTheme.shapes.small
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .clip(MaterialTheme.shapes.large)
                .background(containerColor)
                .padding(end = Space.S4),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            modifier =
                Modifier.weight(1f)
                    .combinedClickable(
                        onClick = {
                            if (selected == null) {
                                transitions?.open(item, token, Direction.VERTICAL)
                            }
                            onClick()
                        },
                        onLongClickLabel = stringResource(CoreR.string.select),
                        onLongClick = onLongClick,
                    )
                    .semantics { selected?.let { this.selected = it } }
                    .padding(start = Space.S16, top = Space.S8, bottom = Space.S8),
            horizontalArrangement = Arrangement.spacedBy(Space.S12),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box {
                ItemPoster(
                    item = item,
                    direction = Direction.VERTICAL,
                    modifier =
                        Modifier.width(56.dp)
                            .then(
                                if (grouped) {
                                    Modifier.scaledPosterStack(artwork.value, surface)
                                } else {
                                    Modifier
                                },
                            )
                            .artworkSource(token, Direction.VERTICAL, posterShape)
                            .clip(posterShape),
                    onColor = if (grouped) ({ artwork.value = it }) else null,
                )
                if (selected == true) {
                    Icon(
                        painter = painterResource(CoreR.drawable.ic_check),
                        contentDescription = null,
                        modifier =
                            Modifier.align(Alignment.BottomEnd)
                                .padding(Space.S4)
                                .background(MaterialTheme.colorScheme.primary, CircleShape)
                                .padding(Space.S4)
                                .size(16.dp),
                        tint = MaterialTheme.colorScheme.onPrimary,
                    )
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = itemTitle(item),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.bodyLarge,
                )
                details()
            }
        }
        if (selected == null) action()
    }
}

@Composable
private fun StorageBar(storage: StorageSpace, kanapBytes: Long) {
    val context = LocalContext.current
    val other = (storage.total - storage.free - kanapBytes).coerceAtLeast(0)
    val scheme = MaterialTheme.colorScheme
    val parts =
        listOf(
            Triple(CoreR.string.storage_kanap, kanapBytes, scheme.primary),
            Triple(CoreR.string.storage_other, other, scheme.outline),
            Triple(CoreR.string.storage_free, storage.free, scheme.surfaceContainerHighest),
        )
    Column(
        modifier =
            Modifier.fillMaxWidth()
                .padding(start = Space.S24, end = Space.S24, bottom = Space.S16)
                .semantics(mergeDescendants = true) {},
        verticalArrangement = Arrangement.spacedBy(Space.S8),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().height(Space.S12),
            horizontalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            parts.forEach { (_, bytes, color) ->
                val share = bytes.toFloat() / storage.total.coerceAtLeast(1)
                Box(
                    modifier =
                        Modifier.weight(share.coerceAtLeast(MIN_STORAGE_SHARE))
                            .fillMaxHeight()
                            .background(color, CircleShape),
                )
            }
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(Space.S16)) {
            parts.forEach { (label, bytes, color) ->
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier =
                            Modifier.size(Space.S8)
                                .background(color, CircleShape)
                                .border(1.dp, scheme.outline, CircleShape),
                    )
                    Text(
                        text = stringResource(label, Formatter.formatShortFileSize(context, bytes)),
                        color = scheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
        }
    }
}

private const val MIN_STORAGE_SHARE = 0.02f

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ActiveDownloadCard(
    download: ActiveDownload,
    onClick: () -> Unit,
    onCancelClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val item = download.item
    val shape = RoundedCornerShape(DeckCorner)
    val token = rememberArtworkToken()
    val transitions = LocalArtworkTransitions.current
    Box(
        modifier =
            modifier
                .padding(horizontal = Space.S24)
                .padding(bottom = Space.S8)
                .widthIn(max = 480.dp)
                .fillMaxWidth()
                .heightIn(min = 200.dp)
                .shadow(3.dp, shape)
                .clip(shape)
                .clickable {
                    transitions?.open(item, token, Direction.HORIZONTAL)
                    onClick()
                },
    ) {
        Box(modifier = Modifier.matchParentSize()) {
            ItemPoster(
                item = item,
                direction = Direction.HORIZONTAL,
                modifier = Modifier.artworkSource(token, Direction.HORIZONTAL, shape).fillMaxSize(),
            )
            HeroScrim()
        }
        IconButton(
            onClick = onCancelClick,
            shapes = IconButtonDefaults.shapes(),
            modifier = Modifier.align(Alignment.TopEnd).padding(Space.S8),
            colors =
                IconButtonDefaults.iconButtonColors(
                    containerColor = Color.Black.copy(alpha = 0.6f),
                    contentColor = Color.White,
                ),
        ) {
            Icon(
                painter = painterResource(CoreR.drawable.ic_x),
                contentDescription =
                    stringResource(CoreR.string.download_cancel_item, itemTitle(item)),
            )
        }
        CompositionLocalProvider(LocalContentColor provides Color.White) {
            Column(
                modifier =
                    Modifier.align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .padding(
                            start = Space.S16,
                            top = 56.dp,
                            end = Space.S16,
                            bottom = Space.S12,
                        ),
            ) {
                ItemTitle(
                    title = itemTitle(item),
                    logo = (item as? KanapMovie)?.images?.logo,
                    maxWidth = 200.dp,
                    maxHeight = 64.dp,
                    style = MaterialTheme.typography.headlineSmallEmphasized,
                    maxLines = 2,
                )
                DownloadStatus(download.progress, onArtwork = true)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ActiveDownloadRow(
    download: ActiveDownload,
    onClick: () -> Unit,
    onCancelClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    DownloadRow(
        item = download.item,
        onClick = onClick,
        action = {
            IconButton(shapes = IconButtonDefaults.shapes(), onClick = onCancelClick) {
                Icon(
                    painter = painterResource(CoreR.drawable.ic_x),
                    contentDescription =
                        stringResource(
                            CoreR.string.download_cancel_item,
                            itemTitle(download.item),
                        ),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        modifier = modifier.padding(horizontal = Space.S8),
    ) {
        DownloadStatus(download.progress)
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun DownloadStatus(progress: DownloadProgress?, onArtwork: Boolean = false) {
    val context = LocalContext.current
    val failed = progress?.status == DownloadManager.STATUS_FAILED
    if (!failed) {
        val barModifier = Modifier.fillMaxWidth().padding(vertical = Space.S8)
        val color = if (onArtwork) Color.White else ProgressIndicatorDefaults.linearColor
        val trackColor =
            if (onArtwork) Color.White.copy(alpha = 0.4f)
            else ProgressIndicatorDefaults.linearTrackColor
        if (progress == null || progress.totalBytes <= 0) {
            LinearWavyProgressIndicator(
                modifier = barModifier,
                color = color,
                trackColor = trackColor,
            )
        } else {
            val fraction by
                animateFloatAsState(
                    targetValue = progress.fraction,
                    animationSpec = ProgressIndicatorDefaults.ProgressAnimationSpec,
                    label = "download",
                )
            LinearWavyProgressIndicator(
                progress = { fraction },
                modifier = barModifier,
                color = color,
                trackColor = trackColor,
            )
        }
    }
    val status =
        when {
            failed -> stringResource(CoreR.string.download_failed)
            progress?.status == DownloadManager.STATUS_PAUSED ->
                stringResource(CoreR.string.download_paused)
            progress == null || progress.totalBytes <= 0 ->
                stringResource(CoreR.string.download_pending)
            else ->
                stringResource(
                    CoreR.string.download_progress,
                    (progress.fraction * 100).toInt(),
                    Formatter.formatShortFileSize(context, progress.downloadedBytes),
                    Formatter.formatShortFileSize(context, progress.totalBytes),
                )
        }
    Text(
        text = status,
        color =
            when {
                onArtwork -> Color.White
                failed -> MaterialTheme.colorScheme.error
                else -> MaterialTheme.colorScheme.onSurfaceVariant
            },
        style = MaterialTheme.typography.bodyMedium,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SwipeToDelete(
    title: String,
    enabled: Boolean,
    onSwipe: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val state = remember {
        SwipeToDismissBoxState(SwipeToDismissBoxValue.Settled) { distance -> distance * 0.35f }
    }
    val label = stringResource(CoreR.string.download_delete_item, title)
    SwipeToDismissBox(
        state = state,
        backgroundContent = {
            if (state.dismissDirection == SwipeToDismissBoxValue.EndToStart) {
                Box(
                    modifier =
                        Modifier.fillMaxSize()
                            .background(
                                MaterialTheme.colorScheme.errorContainer,
                                MaterialTheme.shapes.large,
                            )
                            .padding(end = Space.S24),
                    contentAlignment = Alignment.CenterEnd,
                ) {
                    Icon(
                        painter = painterResource(CoreR.drawable.ic_trash),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onErrorContainer,
                    )
                }
            }
        },
        modifier =
            modifier.padding(horizontal = Space.S8).semantics {
                if (enabled) {
                    customActions =
                        listOf(
                            CustomAccessibilityAction(label) {
                                onSwipe()
                                true
                            },
                        )
                }
            },
        enableDismissFromStartToEnd = false,
        gesturesEnabled = enabled,
        onDismiss = { onSwipe() },
    ) {
        content()
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun PlayIconButton(title: String, onClick: () -> Unit) {
    FilledTonalIconButton(onClick = onClick, shapes = IconButtonDefaults.shapes()) {
        Icon(
            painter = painterResource(CoreR.drawable.ic_play),
            contentDescription = stringResource(CoreR.string.play_item, title),
        )
    }
}

@Composable
private fun downloadDetails(length: String?, bytes: Long): String =
    listOfNotNull(length, Formatter.formatShortFileSize(LocalContext.current, bytes))
        .joinToString(" · ")

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ReadyDownloadRow(
    download: ReadyDownload,
    selected: Boolean?,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onPlayClick: () -> Unit,
    onSwipe: () -> Unit,
    modifier: Modifier = Modifier,
    expanded: Boolean? = null,
    onExpandClick: () -> Unit = {},
) {
    val item = download.item
    val title = itemTitle(item)
    val length =
        if (item is KanapShow) {
            pluralStringResource(
                CoreR.plurals.episode_count,
                download.files.size,
                download.files.size,
            )
        } else {
            runtimeText(item.runtimeTicks)
        }
    SwipeToDelete(
        title = title,
        enabled = selected == null,
        onSwipe = onSwipe,
        modifier = modifier,
    ) {
        DownloadRow(
            item = item,
            onClick = onClick,
            action = {
                if (expanded == null) {
                    PlayIconButton(title, onPlayClick)
                } else {
                    ExpandButton(title, expanded, onExpandClick)
                }
            },
            selected = selected,
            onLongClick = onLongClick,
        ) {
            Text(
                text = downloadDetails(length, download.bytes),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ExpandButton(title: String, expanded: Boolean, onClick: () -> Unit) {
    val rotation by animateFloatAsState(if (expanded) 180f else 0f, label = "expand")
    val stateText =
        stringResource(if (expanded) CoreR.string.menu_expanded else CoreR.string.menu_collapsed)
    IconButton(
        onClick = onClick,
        shapes = IconButtonDefaults.shapes(),
        modifier = Modifier.semantics { stateDescription = stateText },
    ) {
        Icon(
            painter = painterResource(CoreR.drawable.ic_chevron_down),
            contentDescription = stringResource(CoreR.string.download_episodes, title),
            modifier = Modifier.graphicsLayer { rotationZ = rotation },
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun EpisodeDownloadRow(
    download: ReadyDownload,
    onClick: () -> Unit,
    onPlayClick: () -> Unit,
    onSwipe: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val item = download.item
    val title = itemTitle(item)
    SwipeToDelete(title = title, enabled = true, onSwipe = onSwipe, modifier = modifier) {
        Row(
            modifier =
                Modifier.fillMaxWidth()
                    .clip(MaterialTheme.shapes.large)
                    .background(MaterialTheme.colorScheme.surface)
                    .clickable(onClick = onClick)
                    .heightIn(min = 60.dp)
                    .padding(start = 84.dp, end = Space.S4),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (item is KanapEpisode) "${item.number} · ${item.name}" else item.name,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.bodyLarge,
                )
                Text(
                    text = downloadDetails(runtimeText(item.runtimeTicks), download.bytes),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
            PlayIconButton(title, onPlayClick)
        }
    }
}

@PreviewScreenSizes
@Composable
private fun DownloadsScreenLayoutPreview() {
    KanapTheme {
        DownloadsScreenLayout(
            state =
                DownloadsState(
                    isLoading = false,
                    active = listOf(ActiveDownload(dummyEpisode)),
                    ready = listOf(ReadyDownload(dummyMovie, listOf(dummyMovie))),
                ),
            onAction = {},
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun DownloadError(
    state: DownloaderState,
    onRetryClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth().padding(top = Space.S8),
        horizontalArrangement = Arrangement.spacedBy(Space.S12),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = state.errorText?.asString() ?: stringResource(CoreR.string.download_failed),
            modifier = Modifier.weight(1f),
            color = MaterialTheme.colorScheme.error,
            style = MaterialTheme.typography.bodyMedium,
        )
        TextButton(onClick = onRetryClick, shapes = ButtonDefaults.shapes()) {
            Text(stringResource(CoreR.string.retry))
        }
    }
}

@Composable
@Preview
private fun DownloadErrorPreview() {
    KanapTheme {
        DownloadError(
            state =
                DownloaderState(
                    status = DownloadManager.STATUS_FAILED,
                    errorText = UiText.DynamicString("Not enough storage space"),
                ),
            onRetryClick = {},
        )
    }
}

@Composable
fun CancelDownloadDialog(onCancel: () -> Unit, onDismiss: () -> Unit) {
    ConfirmDialog(
        title = stringResource(CoreR.string.cancel_download),
        text = stringResource(CoreR.string.cancel_download_message),
        confirmLabel = stringResource(CoreR.string.stop_download),
        cancelLabel = stringResource(CoreR.string.cancel),
        onConfirm = onCancel,
        onDismiss = onDismiss,
    )
}

@Composable
@Preview
private fun CancelDownloadDialogPreview() {
    KanapTheme { CancelDownloadDialog(onCancel = {}, onDismiss = {}) }
}

@Composable
fun DeleteDownloadDialog(onDelete: () -> Unit, onDismiss: () -> Unit, count: Int = 1) {
    ConfirmDialog(
        title =
            if (count == 1) stringResource(CoreR.string.delete_download)
            else pluralStringResource(CoreR.plurals.delete_downloads, count, count),
        text = stringResource(CoreR.string.delete_download_message),
        confirmLabel = stringResource(CoreR.string.remove),
        cancelLabel = stringResource(CoreR.string.cancel),
        onConfirm = onDelete,
        onDismiss = onDismiss,
    )
}

@Composable
@Preview
private fun DeleteDownloadDialogPreview() {
    KanapTheme { DeleteDownloadDialog(onDelete = {}, onDismiss = {}) }
}
