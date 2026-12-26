package app.kanap.ui

import android.app.DownloadManager
import android.text.format.Formatter
import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.recalculateWindowInsets
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FloatingToolbarDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProgressIndicatorDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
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
import app.kanap.data.KanapShow
import app.kanap.data.UiText
import app.kanap.download.DownloadProgress
import app.kanap.preview.dummyEpisode
import app.kanap.preview.dummyMovie
import app.kanap.viewmodel.ActiveDownload
import app.kanap.viewmodel.DownloaderState
import app.kanap.viewmodel.DownloadsAction
import app.kanap.viewmodel.DownloadsState
import app.kanap.viewmodel.DownloadsViewModel
import app.kanap.viewmodel.ReadyDownload
import app.kit.theme.Space
import app.kit.ui.ConfirmDialog
import app.kit.ui.SelectionToolbar
import app.kit.ui.SheetAction
import app.kit.ui.StatusMessage
import java.util.UUID

@Composable
fun DownloadsScreen(
    onItemClick: (item: KanapItem) -> Unit,
    onSelectingChange: (Boolean) -> Unit,
    onContentChange: () -> Unit,
    viewModel: DownloadsViewModel = viewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    LifecycleStartEffect(viewModel) {
        viewModel.start()
        onStopOrDispose { viewModel.stop() }
    }
    LaunchedEffect(state.active.size, state.ready.size) { onContentChange() }

    DownloadsScreenLayout(
        state = state,
        onAction = { action ->
            if (action is DownloadsAction.OnItemClick) onItemClick(action.item)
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
                                .takeIf { it > 0 }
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
                    items(state.active, key = { "active-${it.item.id}" }) { download ->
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
                items(state.ready, key = { "ready-${it.item.id}" }) { download ->
                    ReadyDownloadRow(
                        download = download,
                        selected = if (selecting) download.item.id in selectedIds else null,
                        onClick = {
                            if (selecting) toggle(download)
                            else onAction(DownloadsAction.OnItemClick(download.item))
                        },
                        onLongClick = { toggle(download) },
                        onDeleteClick = { deleteDownloads = listOf(download) },
                        modifier = Modifier.animateItem(),
                    )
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
    actionIcon: Int,
    actionDescription: String,
    onActionClick: () -> Unit,
    modifier: Modifier = Modifier,
    selected: Boolean? = null,
    onLongClick: (() -> Unit)? = null,
    details: @Composable ColumnScope.() -> Unit,
) {
    val containerColor by
        animateColorAsState(
            if (selected == true) MaterialTheme.colorScheme.secondaryContainer
            else MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0f),
            label = "selected",
        )
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .padding(horizontal = Space.S8)
                .clip(MaterialTheme.shapes.large)
                .background(containerColor)
                .padding(end = Space.S4),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            modifier =
                Modifier.weight(1f)
                    .combinedClickable(
                        onClick = onClick,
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
                    modifier = Modifier.width(56.dp).clip(MaterialTheme.shapes.small),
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
        if (selected == null) {
            IconButton(shapes = IconButtonDefaults.shapes(), onClick = onActionClick) {
                Icon(
                    painter = painterResource(actionIcon),
                    contentDescription = actionDescription,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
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
        actionIcon = CoreR.drawable.ic_x,
        actionDescription =
            stringResource(CoreR.string.download_cancel_item, itemTitle(download.item)),
        onActionClick = onCancelClick,
        modifier = modifier,
    ) {
        DownloadStatus(download.progress)
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun DownloadStatus(progress: DownloadProgress?) {
    val context = LocalContext.current
    val failed = progress?.status == DownloadManager.STATUS_FAILED
    if (!failed) {
        val barModifier = Modifier.fillMaxWidth().padding(vertical = Space.S8)
        if (progress == null || progress.totalBytes <= 0) {
            LinearWavyProgressIndicator(modifier = barModifier)
        } else {
            val fraction by
                animateFloatAsState(
                    targetValue = progress.fraction,
                    animationSpec = ProgressIndicatorDefaults.ProgressAnimationSpec,
                    label = "download",
                )
            LinearWavyProgressIndicator(progress = { fraction }, modifier = barModifier)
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
            if (failed) MaterialTheme.colorScheme.error
            else MaterialTheme.colorScheme.onSurfaceVariant,
        style = MaterialTheme.typography.bodyMedium,
    )
}

@Composable
private fun ReadyDownloadRow(
    download: ReadyDownload,
    selected: Boolean?,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onDeleteClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val item = download.item
    val context = LocalContext.current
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
    DownloadRow(
        item = item,
        onClick = onClick,
        actionIcon = CoreR.drawable.ic_trash,
        actionDescription = stringResource(CoreR.string.download_delete_item, itemTitle(item)),
        onActionClick = onDeleteClick,
        modifier = modifier,
        selected = selected,
        onLongClick = onLongClick,
    ) {
        Text(
            text =
                listOfNotNull(length, Formatter.formatShortFileSize(context, download.bytes))
                    .joinToString(" · "),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodyMedium,
        )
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
