package app.kanap.ui.downloads

import android.text.format.Formatter
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.recalculateWindowInsets
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FloatingToolbarDefaults
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.tooling.preview.PreviewScreenSizes
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import app.kanap.core.R as CoreR
import app.kanap.data.model.KanapItem
import app.kanap.data.model.KanapShow
import app.kanap.preview.dummyEpisode
import app.kanap.preview.dummyMovie
import app.kanap.startPlayer
import app.kanap.ui.components.CancelDownloadDialog
import app.kanap.ui.components.DeleteDownloadDialog
import app.kanap.ui.components.LocalBarSpace
import app.kanap.ui.components.LocalSnackbar
import app.kanap.ui.components.PageTopBar
import app.kanap.ui.components.SectionHeader
import app.kanap.ui.components.floatingNavBarSpace
import app.kanap.ui.theme.KanapTheme
import app.kanap.viewmodel.downloads.ActiveDownload
import app.kanap.viewmodel.downloads.DownloadsAction
import app.kanap.viewmodel.downloads.DownloadsState
import app.kanap.viewmodel.downloads.DownloadsViewModel
import app.kanap.viewmodel.downloads.ReadyDownload
import app.kit.theme.Space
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
