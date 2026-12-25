package app.kanap.ui

import android.app.DownloadManager
import android.net.Uri
import android.os.Environment
import android.os.StatFs
import android.text.format.Formatter
import androidx.annotation.DrawableRes
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonGroup
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalToggleButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.painter.ColorPainter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import app.kanap.core.R as CoreR
import app.kanap.data.AudioCodec
import app.kanap.data.DisplayProfile
import app.kanap.data.KanapEpisode
import app.kanap.data.KanapItem
import app.kanap.data.KanapItemPerson
import app.kanap.data.KanapMovie
import app.kanap.data.KanapSeason
import app.kanap.data.KanapShow
import app.kanap.data.VideoMetadata
import app.kanap.data.isDownloaded
import app.kanap.data.isDownloading
import app.kanap.preview.dummyEpisode
import app.kanap.preview.dummyMovie
import app.kanap.preview.dummyPerson
import app.kanap.preview.dummyVideoMetadata
import app.kanap.viewmodel.DownloaderState
import app.kit.theme.Space
import coil3.compose.AsyncImage
import java.io.File
import java.util.UUID
import kotlinx.coroutines.launch

@Composable
fun ItemHeader(
    item: KanapItem,
    scrollState: ScrollState,
    showLogo: Boolean = false,
    content: @Composable (BoxScope.() -> Unit) = {},
) {
    val context = LocalContext.current
    var backdropUri =
        when (item) {
            is KanapEpisode -> item.images.primary
            else -> item.images.backdrop
        }

    // Ugly workaround to append the files directory when loading local images
    if (backdropUri?.scheme == null) {
        backdropUri =
            Uri.Builder()
                .appendEncodedPath("${context.filesDir}")
                .appendEncodedPath(backdropUri?.path)
                .build()
    }

    ItemHeaderBase(
        item = item,
        showLogo = showLogo,
        backdropImage = {
            AsyncImage(
                model = backdropUri,
                contentDescription = null,
                modifier =
                    Modifier.fillMaxSize()
                        .parallaxLayoutModifier(scrollState = scrollState, rate = 2),
                placeholder = ColorPainter(MaterialTheme.colorScheme.surfaceContainer),
                contentScale = ContentScale.Crop,
            )
        },
        content = content,
    )
}

@Composable
fun ItemHeader(
    item: KanapItem,
    lazyListState: LazyListState,
    showLogo: Boolean = false,
    content: @Composable (BoxScope.() -> Unit) = {},
) {
    val context = LocalContext.current
    var backdropUri =
        when (item) {
            is KanapEpisode -> item.images.primary
            is KanapSeason -> item.images.showBackdrop
            else -> item.images.backdrop
        }

    // Ugly workaround to append the files directory when loading local images
    if (backdropUri?.scheme == null) {
        backdropUri =
            Uri.Builder()
                .appendEncodedPath("${context.filesDir}")
                .appendEncodedPath(backdropUri?.path)
                .build()
    }

    ItemHeaderBase(
        item = item,
        showLogo = showLogo,
        backdropImage = {
            AsyncImage(
                model = backdropUri,
                contentDescription = null,
                modifier =
                    Modifier.fillMaxSize()
                        .parallaxLayoutModifier(lazyListState = lazyListState, rate = 2),
                placeholder = ColorPainter(MaterialTheme.colorScheme.surfaceContainer),
                contentScale = ContentScale.Crop,
            )
        },
        content = content,
    )
}

@Composable
private fun ItemHeaderBase(
    item: KanapItem,
    showLogo: Boolean = false,
    backdropImage: @Composable (() -> Unit),
    content: @Composable (BoxScope.() -> Unit) = {},
) {
    val backgroundColor = MaterialTheme.colorScheme.background

    val logoUri =
        when (item) {
            is KanapEpisode -> item.images.showLogo
            else -> item.images.logo
        }

    Box(modifier = Modifier.height(288.dp).clipToBounds()) {
        backdropImage()
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawRect(Color.Black.copy(alpha = 0.1f))
            drawRect(
                brush =
                    Brush.verticalGradient(
                        colors = listOf(Color.Transparent, backgroundColor),
                        startY = 0f,
                    ),
            )
        }
        content()
        if (showLogo) {
            AsyncImage(
                model = logoUri,
                contentDescription = null,
                modifier =
                    Modifier.align(Alignment.BottomCenter)
                        .padding(Space.S24)
                        .height(100.dp)
                        .fillMaxWidth(),
                contentScale = ContentScale.Fit,
            )
        }
    }
}

@Composable
fun ItemTopBar(
    hasBackButton: Boolean,
    hasHomeButton: Boolean,
    onBackClick: () -> Unit = {},
    onHomeClick: () -> Unit = {},
    content: @Composable (RowScope.() -> Unit) = {},
) {
    val safePadding = rememberSafePadding()

    Row(
        modifier =
            Modifier.fillMaxWidth()
                .padding(
                    start = safePadding.start + Space.S8,
                    top = safePadding.top + Space.S8,
                    end = safePadding.end + Space.S8,
                ),
    ) {
        if (hasBackButton) {
            IconButton(
                onClick = onBackClick,
                modifier = Modifier.alpha(0.7f),
                colors =
                    IconButtonDefaults.iconButtonColors(
                        containerColor = Color.Black,
                        contentColor = Color.White,
                    ),
            ) {
                Icon(
                    painter = painterResource(CoreR.drawable.ic_arrow_left),
                    contentDescription = stringResource(CoreR.string.back),
                )
            }
        }
        if (hasHomeButton) {
            IconButton(
                onClick = onHomeClick,
                modifier = Modifier.alpha(0.7f),
                colors =
                    IconButtonDefaults.iconButtonColors(
                        containerColor = Color.Black,
                        contentColor = Color.White,
                    ),
            ) {
                Icon(
                    painter = painterResource(CoreR.drawable.ic_home),
                    contentDescription = stringResource(CoreR.string.title_home),
                )
            }
        }
        content()
    }
}

@Composable
@Preview(showBackground = true)
private fun ItemTopBarPreview() {
    KanapTheme { ItemTopBar(hasBackButton = true, hasHomeButton = true) }
}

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
    var storageLocations by remember { mutableStateOf(emptyList<File>()) }

    val startDownload = {
        storageLocations = context.getExternalFilesDirs(null).filterNotNull()
        if (storageLocations.size > 1) {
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
                    val percent = (downloaderState.progress * 100).toInt()
                    add(
                        ItemAction(
                            label = stringResource(CoreR.string.percent, percent),
                            icon = CoreR.drawable.ic_download,
                            description = stringResource(CoreR.string.downloading_percent, percent),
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
        val locations =
            remember(storageLocations) {
                storageLocations.map { dir ->
                    val location =
                        if (Environment.isExternalStorageRemovable(dir)) CoreR.string.external
                        else CoreR.string.internal
                    val availableMegaBytes = StatFs(dir.path).availableBytes.div(1000000)
                    resources.getString(
                        CoreR.string.storage_name,
                        resources.getString(location),
                        availableMegaBytes,
                    )
                }
            }
        StorageSelectionDialog(
            storageLocations = locations,
            onSelect = { storageIndex ->
                selectedStorageIndex = storageIndex
                onDownloadClick(selectedStorageIndex)
                storageSelectionDialogOpen = false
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
                DownloaderState(status = DownloadManager.STATUS_RUNNING, progress = 0.3f),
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
                        modifier = Modifier.fillMaxWidth().heightIn(min = height),
                        enabled = enabled,
                        shapes = SplitButtonDefaults.leadingButtonShapesFor(height),
                        contentPadding = SplitButtonDefaults.leadingButtonContentPaddingFor(height),
                    ) {
                        PlayLabel(stringResource(CoreR.string.resume))
                    }
                },
                trailingButton = {
                    SplitButtonDefaults.TrailingButton(
                        checked = menuOpen,
                        onCheckedChange = { menuOpen = it },
                        modifier =
                            Modifier.heightIn(min = height).semantics {
                                stateDescription = menuState
                            },
                        enabled = enabled,
                        shapes = SplitButtonDefaults.trailingButtonShapesFor(height),
                        contentPadding =
                            SplitButtonDefaults.trailingButtonContentPaddingFor(height),
                    ) {
                        val rotation by
                            animateFloatAsState(if (menuOpen) 180f else 0f, label = "arrow")
                        Icon(
                            painter = painterResource(CoreR.drawable.ic_chevron_down),
                            contentDescription = stringResource(CoreR.string.more_play_options),
                            modifier =
                                Modifier.size(SplitButtonDefaults.trailingButtonIconSizeFor(height))
                                    .graphicsLayer { rotationZ = rotation },
                        )
                    }
                },
            )
            DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                DropdownMenuItem(
                    text = { Text(stringResource(CoreR.string.play_from_start)) },
                    onClick = {
                        menuOpen = false
                        onClick(true)
                    },
                    leadingIcon = {
                        Icon(
                            painter = painterResource(CoreR.drawable.ic_rotate_ccw),
                            contentDescription = null,
                        )
                    },
                )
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
    Text(text = text, style = ButtonDefaults.textStyleFor(height))
}

private const val TICKS_PER_MINUTE = 600_000_000L

val KanapItem.playedFraction: Float
    get() = if (runtimeTicks > 0) playbackPositionTicks.toFloat() / runtimeTicks else 0f

val KanapEpisode.number: String
    @Composable get() = stringResource(CoreR.string.episode_code, parentIndexNumber, indexNumber)

@Composable
fun timeLeftText(item: KanapItem): String =
    stringResource(
        CoreR.string.runtime_minutes_left,
        ((item.runtimeTicks - item.playbackPositionTicks) / TICKS_PER_MINUTE).coerceAtLeast(1),
    )

@Composable
fun runtimeText(ticks: Long): String? {
    val minutes = ticks / TICKS_PER_MINUTE
    return when {
        minutes <= 0 -> null
        minutes < 60 -> stringResource(CoreR.string.runtime_minutes, minutes)
        else -> stringResource(CoreR.string.runtime_hours_minutes, minutes / 60, minutes % 60)
    }
}

@Composable
fun NextUpRow(episode: KanapEpisode, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .clip(MaterialTheme.shapes.small)
                .clickable(onClick = onClick)
                .padding(vertical = Space.S8),
        horizontalArrangement = Arrangement.spacedBy(Space.S12),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ItemPoster(
            item = episode,
            direction = Direction.HORIZONTAL,
            modifier = Modifier.width(100.dp).clip(MaterialTheme.shapes.small),
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(CoreR.string.next_up),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodySmall,
            )
            Text(
                text =
                    stringResource(
                        CoreR.string.episode_name_extended,
                        episode.parentIndexNumber,
                        episode.indexNumber,
                        episode.name,
                    ),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.bodyLarge,
            )
            val time =
                if (episode.playbackPositionTicks > 0) timeLeftText(episode)
                else runtimeText(episode.runtimeTicks)
            time?.let {
                Text(
                    text = it,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }
    }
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

@Composable
fun InfoText(
    genres: List<String>,
    director: KanapItemPerson?,
    writers: List<KanapItemPerson>,
) {
    Column(verticalArrangement = Arrangement.spacedBy(Space.S8)) {
        if (genres.isNotEmpty()) {
            Text(
                text = "${stringResource(CoreR.string.genres)}: ${genres.joinToString()}",
                style = MaterialTheme.typography.bodyMedium,
            )
        }
        if (director != null) {
            Text(
                text = "${stringResource(CoreR.string.director)}: ${director.name}",
                style = MaterialTheme.typography.bodyMedium,
            )
        }
        if (writers.isNotEmpty()) {
            Text(
                text =
                    "${stringResource(CoreR.string.writers)}: ${writers.joinToString { it.name }}",
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
}

@Composable
fun ExtraInfoText(videoMetadata: VideoMetadata) {
    val context = LocalContext.current

    Column(verticalArrangement = Arrangement.spacedBy(Space.S8)) {
        Text(
            text =
                "${stringResource(CoreR.string.size)}: ${Formatter.formatFileSize(context, videoMetadata.size)}",
            style = MaterialTheme.typography.bodyMedium,
        )
        if (videoMetadata.videoTracks.isNotEmpty()) {
            Text(
                text =
                    "${stringResource(CoreR.string.video)}: ${videoMetadata.videoTracks.joinToString { it }}",
                style = MaterialTheme.typography.bodyMedium,
            )
        }
        if (videoMetadata.audioTracks.isNotEmpty()) {
            Text(
                text =
                    "${stringResource(CoreR.string.audio)}: ${videoMetadata.audioTracks.joinToString { it }}",
                style = MaterialTheme.typography.bodyMedium,
            )
        }
        if (videoMetadata.subtitleTracks.isNotEmpty()) {
            Text(
                text =
                    "${stringResource(CoreR.string.subtitle)}: ${videoMetadata.subtitleTracks.joinToString { it }}",
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
}

@Composable
fun OverviewText(text: String, maxCollapsedLines: Int = Int.MAX_VALUE) {
    var showChevron by remember { mutableStateOf(false) }
    var isOverviewExpanded by remember { mutableStateOf(false) }

    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = text,
            modifier =
                Modifier.then(
                        if (showChevron)
                            Modifier.clickable { isOverviewExpanded = !isOverviewExpanded }
                        else Modifier,
                    )
                    .animateContentSize(),
            overflow = TextOverflow.Ellipsis,
            maxLines = if (isOverviewExpanded) Int.MAX_VALUE else maxCollapsedLines,
            onTextLayout = { textLayoutResult ->
                if (!isOverviewExpanded) {
                    showChevron = textLayoutResult.hasVisualOverflow
                }
            },
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}

@Composable
@Preview(showBackground = true)
private fun OverviewTextPreview() {
    KanapTheme { OverviewText(text = dummyMovie.overview, maxCollapsedLines = 3) }
}

@Composable
fun VideoMetadataBar(videoMetadata: VideoMetadata) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(Space.S8),
        verticalArrangement = Arrangement.spacedBy(Space.S4),
    ) {
        videoMetadata.resolution.firstOrNull()?.apply { VideoMetadataBarItem(text = this.raw) }
        videoMetadata.videoCodecs.firstOrNull()?.apply { VideoMetadataBarItem(text = this.raw) }
        videoMetadata.displayProfiles.firstOrNull()?.apply {
            val icon =
                when (this) {
                    DisplayProfile.DOLBY_VISION -> CoreR.drawable.ic_dolby
                    else -> null
                }
            VideoMetadataBarItem(text = this.raw, icon = icon)
        }
        videoMetadata.audioCodecs.firstOrNull()?.apply {
            val icon =
                when (this) {
                    AudioCodec.AC3,
                    AudioCodec.EAC3,
                    AudioCodec.TRUEHD -> CoreR.drawable.ic_dolby
                    else -> null
                }
            VideoMetadataBarItem(text = this.raw, icon = icon)
        }
        videoMetadata.audioChannels.firstOrNull()?.apply { VideoMetadataBarItem(text = this.raw) }
    }
}

@Composable
fun VideoMetadataBarItem(text: String, @DrawableRes icon: Int? = null) {
    Row(
        modifier =
            Modifier.clip(MaterialTheme.shapes.small)
                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                .padding(
                    horizontal = Space.S8,
                    vertical = Space.S4,
                ),
        horizontalArrangement = Arrangement.spacedBy(Space.S4),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Icon(painter = painterResource(icon), contentDescription = null)
        }
        Text(text = text, style = MaterialTheme.typography.labelMedium)
    }
}

@Composable
@Preview(showBackground = true)
private fun VideoMetadataBarPreview() {
    KanapTheme { VideoMetadataBar(videoMetadata = dummyVideoMetadata) }
}

@Composable
fun ActorsRow(
    actors: List<KanapItemPerson>,
    onActorClick: (personId: UUID) -> Unit,
    contentPadding: PaddingValues,
) {
    Column(modifier = Modifier.padding(contentPadding)) {
        Text(
            text = stringResource(CoreR.string.cast_amp_crew),
            style = MaterialTheme.typography.titleMedium,
        )
        Spacer(Modifier.height(Space.S8))
    }
    LazyRow(
        contentPadding = contentPadding,
        horizontalArrangement = Arrangement.spacedBy(Space.S16),
    ) {
        items(items = actors, key = { person -> "${person.id}:${person.role}" }) { person ->
            PersonItem(person = person, onClick = { onActorClick(person.id) })
        }
    }
}

@Composable
fun PersonItem(person: KanapItemPerson, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier =
            modifier.width(110.dp).clip(MaterialTheme.shapes.small).clickable(onClick = onClick),
    ) {
        AsyncImage(
            model = person.image.uri,
            contentDescription = null,
            modifier =
                Modifier.clip(MaterialTheme.shapes.small)
                    .background(MaterialTheme.colorScheme.surfaceContainer)
                    .fillMaxWidth()
                    .height(160.dp),
            contentScale = ContentScale.Crop,
        )
        Spacer(Modifier.height(Space.S4))
        Text(
            text = person.name,
            overflow = TextOverflow.Ellipsis,
            maxLines = 1,
            style = MaterialTheme.typography.bodyMedium,
        )
        Text(
            text = person.role,
            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.8f),
            overflow = TextOverflow.Ellipsis,
            maxLines = 1,
            style = MaterialTheme.typography.bodySmall,
        )
        Spacer(Modifier.height(2.dp))
    }
}

@Composable
@Preview(showBackground = true)
private fun PersonItemPreview() {
    KanapTheme { PersonItem(person = dummyPerson, onClick = {}) }
}

@Composable
fun EpisodeCard(episode: KanapEpisode, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val backgroundColor = MaterialTheme.colorScheme.background

    Row(
        modifier =
            modifier
                .height(84.dp)
                .fillMaxWidth()
                .clip(MaterialTheme.shapes.medium)
                .clickable(onClick = onClick),
    ) {
        Box {
            ItemPoster(
                item = episode,
                direction = Direction.HORIZONTAL,
                modifier = Modifier.clip(MaterialTheme.shapes.small),
            )
            Row(
                modifier = Modifier.align(Alignment.TopEnd).padding(Space.S8),
                horizontalArrangement = Arrangement.spacedBy(Space.S8),
            ) {
                if (episode.isDownloaded()) DownloadedBadge()
                if (episode.played) PlayedBadge()
            }
        }
        Spacer(Modifier.width(Space.S24 / 2))
        Box(modifier = Modifier.fillMaxHeight()) {
            Column {
                Text(
                    text =
                        stringResource(
                            id = CoreR.string.episode_name,
                            episode.indexNumber,
                            episode.name,
                        ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.bodyMedium,
                )
                Text(
                    text = episode.overview,
                    modifier = Modifier.alpha(0.7f),
                    maxLines = 5,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            Canvas(
                modifier = Modifier.align(Alignment.BottomStart).fillMaxWidth().height(Space.S24),
            ) {
                drawRect(
                    brush =
                        Brush.verticalGradient(
                            colors = listOf(Color.Transparent, backgroundColor),
                            startY = 0f,
                        ),
                )
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun EpisodeCardPreview() {
    KanapTheme { EpisodeCard(episode = dummyEpisode, onClick = {}) }
}
