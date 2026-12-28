package app.kanap.ui.detail

import android.app.DownloadManager
import androidx.annotation.DrawableRes
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonGroup
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.DropdownMenuGroup
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.DropdownMenuPopup
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalToggleButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.SplitButtonDefaults
import androidx.compose.material3.SplitButtonLayout
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import app.kanap.core.R as CoreR
import app.kanap.data.model.KanapEpisode
import app.kanap.data.model.KanapItem
import app.kanap.data.model.KanapMovie
import app.kanap.data.model.KanapShow
import app.kanap.data.model.isDownloaded
import app.kanap.download.DownloadProgress
import app.kanap.preview.dummyEpisode
import app.kanap.preview.dummyMovie
import app.kanap.ui.components.CancelDownloadDialog
import app.kanap.ui.components.DeleteDownloadDialog
import app.kanap.ui.components.DownloadError
import app.kanap.ui.components.DownloadStatus
import app.kanap.ui.components.LocalSnackbar
import app.kanap.ui.components.StorageSheet
import app.kanap.ui.components.number
import app.kanap.ui.components.playedFraction
import app.kanap.ui.components.storageLocations
import app.kanap.ui.components.timeLeftText
import app.kanap.ui.theme.KanapTheme
import app.kanap.viewmodel.downloads.DownloaderState
import app.kit.theme.Space
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ItemButtonsBar(
    item: KanapItem,
    onPlayClick: (startFromBeginning: Boolean) -> Unit,
    onPlayedChange: (Boolean) -> Unit,
    onFavoriteChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    nextUp: KanapEpisode? = null,
    onTrailerClick: (uri: String) -> Unit = {},
    onDownloadClick: (storageIndex: Int) -> Unit = {},
    onDownloadCancelClick: () -> Unit = {},
    onDownloadDeleteClick: () -> Unit = {},
    downloaderState: DownloaderState? = null,
    canPlay: Boolean = true,
) {
    val context = LocalContext.current
    val resources = LocalResources.current
    val snackbar = LocalSnackbar.current
    val scope = rememberCoroutineScope()
    val currentOnPlayedChange by rememberUpdatedState(onPlayedChange)

    var storageSelectionDialogOpen by remember { mutableStateOf(false) }
    var cancelDownloadDialogOpen by remember { mutableStateOf(false) }
    var deleteDownloadDialogOpen by remember { mutableStateOf(false) }
    var selectedStorageIndex by remember { mutableIntStateOf(0) }

    val startDownload = {
        if (context.storageLocations().size > 1) {
            storageSelectionDialogOpen = true
        } else {
            selectedStorageIndex = 0
            onDownloadClick(selectedStorageIndex)
        }
    }

    val trailer =
        when (item) {
            is KanapMovie -> item.trailer
            is KanapShow -> item.trailer
            else -> null
        }
    val actions = buildList {
        add(
            ItemAction(
                label = stringResource(CoreR.string.action_favorite),
                icon =
                    if (item.favorite) CoreR.drawable.ic_heart_filled else CoreR.drawable.ic_heart,
                checked = item.favorite,
                onClick = { onFavoriteChange(!item.favorite) },
            ),
        )
        add(
            ItemAction(
                label = stringResource(CoreR.string.action_watched),
                icon = CoreR.drawable.ic_check,
                checked = item.played,
                onClick = {
                    val played = !item.played
                    onPlayedChange(played)
                    scope.launch {
                        val result =
                            snackbar.showSnackbar(
                                message =
                                    resources.getString(
                                        if (played) CoreR.string.marked_as_watched
                                        else CoreR.string.marked_as_not_watched,
                                    ),
                                actionLabel = resources.getString(CoreR.string.undo),
                                duration = SnackbarDuration.Short,
                            )
                        if (result == SnackbarResult.ActionPerformed) currentOnPlayedChange(!played)
                    }
                },
            ),
        )
        if (downloaderState != null) {
            val failed = downloaderState.status == DownloadManager.STATUS_FAILED
            when {
                downloaderState.isDownloading && !failed -> {
                    add(
                        ItemAction(
                            label = stringResource(CoreR.string.cancel),
                            icon = CoreR.drawable.ic_x,
                            description = stringResource(CoreR.string.cancel_download),
                            onClick = { cancelDownloadDialogOpen = true },
                        ),
                    )
                }
                item.isDownloaded() ->
                    add(
                        ItemAction(
                            label = stringResource(CoreR.string.action_downloaded),
                            icon = CoreR.drawable.ic_download,
                            checked = true,
                            onClick = { deleteDownloadDialogOpen = true },
                        ),
                    )
                item.canDownload && !failed ->
                    add(
                        ItemAction(
                            label = stringResource(CoreR.string.action_download),
                            icon = CoreR.drawable.ic_download,
                            onClick = startDownload,
                        ),
                    )
            }
        }
        trailer?.let { uri ->
            add(
                ItemAction(
                    label = stringResource(CoreR.string.action_trailer),
                    icon = CoreR.drawable.ic_film,
                    onClick = { onTrailerClick(uri) },
                ),
            )
        }
    }
    val columns = if (LocalDensity.current.fontScale >= 1.5f) 1 else 2

    Column(modifier = modifier) {
        PlayButton(
            item = item,
            nextUp = nextUp,
            onClick = onPlayClick,
            modifier = Modifier.widthIn(max = 480.dp).fillMaxWidth(),
            enabled = item.canPlay && canPlay,
        )
        if (
            downloaderState?.isDownloading == true &&
                downloaderState.status != DownloadManager.STATUS_FAILED
        ) {
            Column(modifier = Modifier.widthIn(max = 480.dp).padding(top = Space.S8)) {
                DownloadStatus(
                    DownloadProgress(
                        downloaderState.status,
                        downloaderState.downloadedBytes,
                        downloaderState.totalBytes,
                    ),
                )
            }
        }
        Spacer(Modifier.height(Space.S8))
        Column(
            verticalArrangement = Arrangement.spacedBy(if (columns == 1) Space.S8 else 0.dp),
        ) {
            actions.chunked(columns).forEach { row ->
                ItemActionRow(row, Modifier.widthIn(max = 480.dp).fillMaxWidth())
            }
        }
        if (downloaderState?.status == DownloadManager.STATUS_FAILED) {
            DownloadError(
                state = downloaderState,
                onRetryClick = { onDownloadClick(selectedStorageIndex) },
            )
        }
    }

    if (storageSelectionDialogOpen) {
        StorageSheet(
            onPick = { index ->
                selectedStorageIndex = index
                onDownloadClick(index)
            },
            onDismiss = { storageSelectionDialogOpen = false },
        )
    }
    if (cancelDownloadDialogOpen) {
        CancelDownloadDialog(
            onCancel = {
                onDownloadCancelClick()
                cancelDownloadDialogOpen = false
            },
            onDismiss = { cancelDownloadDialogOpen = false },
        )
    }
    if (deleteDownloadDialogOpen) {
        DeleteDownloadDialog(
            onDelete = {
                onDownloadDeleteClick()
                deleteDownloadDialogOpen = false
            },
            onDismiss = { deleteDownloadDialogOpen = false },
        )
    }
}

private class ItemAction(
    val label: String,
    @param:DrawableRes val icon: Int,
    val checked: Boolean? = null,
    val description: String? = null,
    val onClick: () -> Unit,
)

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ItemActionRow(actions: List<ItemAction>, modifier: Modifier = Modifier) {
    ButtonGroup(
        overflowIndicator = { menuState ->
            ButtonGroupDefaults.OverflowIndicator(menuState = menuState)
        },
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(Space.S12),
    ) {
        actions.forEach { action ->
            customItem(
                buttonGroupContent = {
                    val interactionSource = remember { MutableInteractionSource() }
                    val buttonModifier =
                        Modifier.weight(1f).animateWidth(interactionSource).semantics {
                            action.description?.let { contentDescription = it }
                        }
                    val content: @Composable RowScope.() -> Unit = {
                        Icon(
                            painter = painterResource(action.icon),
                            contentDescription = null,
                            modifier = Modifier.size(ButtonDefaults.IconSize),
                        )
                        Spacer(Modifier.width(ButtonDefaults.IconSpacing))
                        Text(action.label, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    if (action.checked == null) {
                        FilledTonalButton(
                            onClick = action.onClick,
                            shapes = ButtonDefaults.shapes(),
                            modifier = buttonModifier,
                            interactionSource = interactionSource,
                            content = content,
                        )
                    } else {
                        FilledTonalToggleButton(
                            checked = action.checked,
                            onCheckedChange = { action.onClick() },
                            modifier = buttonModifier,
                            interactionSource = interactionSource,
                            content = content,
                        )
                    }
                },
                menuContent = { menuState ->
                    DropdownMenuItem(
                        text = { Text(action.label) },
                        onClick = {
                            action.onClick()
                            menuState.dismiss()
                        },
                    )
                },
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun ItemButtonsBarPreview() {
    KanapTheme {
        ItemButtonsBar(
            item = dummyEpisode,
            onPlayClick = {},
            onPlayedChange = {},
            onFavoriteChange = {},
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun ItemButtonsBarDownloadingPreview() {
    KanapTheme {
        ItemButtonsBar(
            item = dummyEpisode,
            downloaderState =
                DownloaderState(
                    status = DownloadManager.STATUS_RUNNING,
                    progress = 0.3f,
                    downloadedBytes = 1_260_000_000,
                    totalBytes = 4_200_000_000,
                ),
            onPlayClick = {},
            onPlayedChange = {},
            onFavoriteChange = {},
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun PlayButton(
    item: KanapItem,
    onClick: (startFromBeginning: Boolean) -> Unit,
    modifier: Modifier = Modifier,
    nextUp: KanapEpisode? = null,
    enabled: Boolean = true,
) {
    val height = ButtonDefaults.MediumContainerHeight
    if (nextUp != null || item.playbackPositionTicks <= 0) {
        val label =
            nextUp?.let {
                stringResource(
                    if (it.playbackPositionTicks > 0) CoreR.string.resume_item
                    else CoreR.string.play_item,
                    it.number,
                )
            } ?: stringResource(CoreR.string.play)
        Button(
            onClick = { onClick(false) },
            shapes = ButtonDefaults.shapesFor(height),
            modifier = modifier.heightIn(min = height),
            enabled = enabled,
            contentPadding = ButtonDefaults.contentPaddingFor(height, hasStartIcon = true),
        ) {
            PlayLabel(label)
        }
        return
    }

    var menuOpen by remember { mutableStateOf(false) }
    val menuState =
        stringResource(if (menuOpen) CoreR.string.menu_expanded else CoreR.string.menu_collapsed)
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(Space.S12)) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(Space.S12),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            LinearProgressIndicator(
                progress = { item.playedFraction },
                modifier = Modifier.weight(1f).clearAndSetSemantics {},
                drawStopIndicator = {},
            )
            Text(
                text = timeLeftText(item),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodyMedium,
            )
        }
        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.TopEnd) {
            SplitButtonLayout(
                leadingButton = {
                    SplitButtonDefaults.LeadingButton(
                        onClick = { onClick(false) },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = enabled,
                    ) {
                        Icon(
                            painter = painterResource(CoreR.drawable.ic_play),
                            contentDescription = null,
                            modifier =
                                Modifier.padding(end = ButtonDefaults.IconSpacing)
                                    .size(ButtonDefaults.IconSize),
                        )
                        Text(stringResource(CoreR.string.resume))
                    }
                },
                trailingButton = {
                    SplitButtonDefaults.TrailingButton(
                        checked = menuOpen,
                        onCheckedChange = { menuOpen = it },
                        modifier = Modifier.semantics { stateDescription = menuState },
                        enabled = enabled,
                    ) {
                        val rotation by
                            animateFloatAsState(if (menuOpen) 180f else 0f, label = "arrow")
                        Icon(
                            painter = painterResource(CoreR.drawable.ic_chevron_down),
                            contentDescription = stringResource(CoreR.string.more_play_options),
                            modifier =
                                Modifier.size(SplitButtonDefaults.TrailingIconSize).graphicsLayer {
                                    rotationZ = rotation
                                },
                        )
                    }
                },
            )
            DropdownMenuPopup(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                DropdownMenuGroup(shapes = MenuDefaults.groupShape(index = 0, count = 1)) {
                    DropdownMenuItem(
                        onClick = {
                            menuOpen = false
                            onClick(true)
                        },
                        text = { Text(stringResource(CoreR.string.play_from_start)) },
                        shape = MenuDefaults.itemShape(index = 0, count = 1).shape,
                        leadingIcon = {
                            Icon(
                                painter = painterResource(CoreR.drawable.ic_rotate_ccw),
                                contentDescription = null,
                                modifier = Modifier.size(20.dp),
                            )
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun PlayLabel(text: String) {
    val height = ButtonDefaults.MediumContainerHeight
    Icon(
        painter = painterResource(CoreR.drawable.ic_play),
        contentDescription = null,
        modifier = Modifier.size(ButtonDefaults.iconSizeFor(height)),
    )
    Spacer(modifier = Modifier.width(ButtonDefaults.iconSpacingFor(height)))
    Text(
        text = text,
        fontWeight = FontWeight.Bold,
        style = ButtonDefaults.textStyleFor(height),
    )
}

@Preview(showBackground = true)
@Composable
private fun PlayButtonMoviePreview() {
    KanapTheme { PlayButton(item = dummyMovie, onClick = {}) }
}

@Preview(showBackground = true)
@Composable
private fun PlayButtonEpisodePreview() {
    KanapTheme { PlayButton(item = dummyEpisode, onClick = {}) }
}
