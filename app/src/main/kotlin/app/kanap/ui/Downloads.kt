package app.kanap.ui

import android.app.DownloadManager
import android.text.format.Formatter
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.recalculateWindowInsets
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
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
import app.kit.ui.StatusMessage

@Composable
fun DownloadsScreen(
    onItemClick: (item: KanapItem) -> Unit,
    viewModel: DownloadsViewModel = viewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    LifecycleStartEffect(viewModel) {
        viewModel.start()
        onStopOrDispose { viewModel.stop() }
    }

    DownloadsScreenLayout(
        state = state,
        onAction = { action ->
            if (action is DownloadsAction.OnItemClick) onItemClick(action.item)
            viewModel.onAction(action)
        },
    )
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun DownloadsScreenLayout(state: DownloadsState, onAction: (DownloadsAction) -> Unit) {
    val context = LocalContext.current
    var cancelItem by remember { mutableStateOf<KanapItem?>(null) }
    var deleteDownload by remember { mutableStateOf<ReadyDownload?>(null) }

    Scaffold(
        modifier = Modifier.fillMaxSize().recalculateWindowInsets(),
        topBar = {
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
        },
        contentWindowInsets = WindowInsets.statusBars.union(WindowInsets.displayCutout),
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier.padding(innerPadding).fillMaxSize(),
            contentPadding = PaddingValues(bottom = Space.S24 + LocalBarSpace.current),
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
                            if (state.error == null) stringResource(CoreR.string.no_downloads_text)
                            else null,
                        iconShape = MaterialShapes.Cookie9Sided.toShape(),
                    )
                }
            }
            items(state.active, key = { "active-${it.item.id}" }) { download ->
                ActiveDownloadRow(
                    download = download,
                    onClick = { onAction(DownloadsAction.OnItemClick(download.item)) },
                    onCancelClick = { cancelItem = download.item },
                    modifier = Modifier.animateItem(),
                )
            }
            if (state.ready.isNotEmpty()) {
                item(key = "ready") {
                    SectionHeader(
                        title = stringResource(CoreR.string.downloads_ready),
                        modifier = Modifier.padding(horizontal = Space.S24).padding(top = Space.S8),
                    )
                }
            }
            items(state.ready, key = { "ready-${it.item.id}" }) { download ->
                ReadyDownloadRow(
                    download = download,
                    onClick = { onAction(DownloadsAction.OnItemClick(download.item)) },
                    onDeleteClick = { deleteDownload = download },
                    modifier = Modifier.animateItem(),
                )
            }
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
    deleteDownload?.let { download ->
        DeleteDownloadDialog(
            onDelete = {
                deleteDownload = null
                onAction(DownloadsAction.OnDeleteClick(download))
            },
            onDismiss = { deleteDownload = null },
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
    details: @Composable ColumnScope.() -> Unit,
) {
    Row(
        modifier = modifier.fillMaxWidth().padding(end = Space.S12),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            modifier =
                Modifier.weight(1f)
                    .clickable(onClick = onClick)
                    .padding(start = Space.S24, top = Space.S8, bottom = Space.S8),
            horizontalArrangement = Arrangement.spacedBy(Space.S12),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ItemPoster(
                item = item,
                direction = Direction.VERTICAL,
                modifier = Modifier.width(56.dp).clip(MaterialTheme.shapes.small),
            )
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
        IconButton(shapes = IconButtonDefaults.shapes(), onClick = onActionClick) {
            Icon(
                painter = painterResource(actionIcon),
                contentDescription = actionDescription,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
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
    onClick: () -> Unit,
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
    AlertDialog(
        title = { Text(text = stringResource(CoreR.string.cancel_download)) },
        text = { Text(text = stringResource(CoreR.string.cancel_download_message)) },
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = onCancel) {
                Text(text = stringResource(CoreR.string.stop_download))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(text = stringResource(CoreR.string.cancel)) }
        },
    )
}

@Composable
@Preview
private fun CancelDownloadDialogPreview() {
    KanapTheme { CancelDownloadDialog(onCancel = {}, onDismiss = {}) }
}

@Composable
fun DeleteDownloadDialog(onDelete: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        title = { Text(text = stringResource(CoreR.string.delete_download)) },
        text = { Text(text = stringResource(CoreR.string.delete_download_message)) },
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = onDelete) {
                Text(text = stringResource(CoreR.string.delete_download))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(text = stringResource(CoreR.string.cancel)) }
        },
    )
}

@Composable
@Preview
private fun DeleteDownloadDialogPreview() {
    KanapTheme { DeleteDownloadDialog(onDelete = {}, onDismiss = {}) }
}

@Composable
fun StorageSelectionDialog(
    storageLocations: List<String>,
    onSelect: (storageIndex: Int) -> Unit,
    onDismiss: () -> Unit,
) {
    BaseDialog(
        title = stringResource(CoreR.string.select_storage_location),
        onDismiss = onDismiss,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(bottom = Space.S24),
        ) {
            storageLocations.forEachIndexed { i, storageLocation ->
                Row(
                    modifier =
                        Modifier.fillMaxWidth()
                            .height(48.dp)
                            .clickable { onSelect(i) }
                            .padding(horizontal = Space.S24),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(text = storageLocation, color = MaterialTheme.colorScheme.onSurface)
                }
            }
        }
    }
}

@Composable
@Preview
private fun StorageSelectionDialogPreview() {
    KanapTheme {
        StorageSelectionDialog(
            storageLocations = listOf("Internal", "External"),
            onSelect = {},
            onDismiss = {},
        )
    }
}
