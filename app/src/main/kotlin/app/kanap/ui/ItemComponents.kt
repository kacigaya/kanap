package app.kanap.ui

import android.app.Activity
import android.app.DownloadManager
import android.content.Context
import android.content.ContextWrapper
import android.net.Uri
import android.text.format.Formatter
import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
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
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonColors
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
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.SplitButtonDefaults
import androidx.compose.material3.SplitButtonLayout
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.derivedStateOf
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.painter.ColorPainter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.LifecycleResumeEffect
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
import app.kanap.download.DownloadProgress
import app.kanap.preview.dummyEpisode
import app.kanap.preview.dummyMovie
import app.kanap.preview.dummyPerson
import app.kanap.preview.dummyVideoMetadata
import app.kanap.viewmodel.DownloaderState
import app.kit.theme.Space
import app.kit.ui.Bone
import app.kit.ui.Skeleton
import coil3.compose.AsyncImage
import java.util.UUID
import kotlinx.coroutines.launch

private val HeaderHeight = 320.dp
private val HeaderSheetCorner = 28.dp
private val HeaderPosterWidth = 112.dp
private val HeaderPosterRise = 96.dp
private val HeaderPosterSink = 74.dp

@Composable
fun ItemHeader(
    item: KanapItem,
    scroll: () -> Int,
    onColor: (Color) -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    val context = LocalContext.current
    val safePadding = rememberSafePadding()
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

    Box(modifier = modifier.fillMaxWidth().height(HeaderHeight).clipToBounds()) {
        AsyncImage(
            model = backdropUri,
            contentDescription = null,
            onSuccess = rememberArtworkColorReader(onColor),
            modifier =
                Modifier.artworkTarget(item.id, Direction.HORIZONTAL, RectangleShape)
                    .fillMaxSize()
                    .parallaxLayoutModifier(scroll = scroll, rate = 2),
            placeholder = ColorPainter(MaterialTheme.colorScheme.surfaceContainer),
            contentScale = ContentScale.Crop,
        )
        Canvas(modifier = Modifier.fillMaxSize()) {
            val status = safePadding.top.toPx()
            val end = status + 56.dp.toPx()
            drawRect(
                brush =
                    Brush.verticalGradient(
                        0f to Color.Black.copy(alpha = 0.6f),
                        status / end to Color.Black.copy(alpha = 0.6f),
                        1f to Color.Transparent,
                        endY = end,
                    ),
                size = Size(size.width, end),
            )
            drawRect(
                brush =
                    Brush.verticalGradient(
                        0.36f to Color.Transparent,
                        0.64f to Color.Black.copy(alpha = 0.62f),
                        1f to Color.Black.copy(alpha = 0.68f),
                    ),
            )
            drawRect(
                Color.Black.copy(alpha = (scroll() / size.height * 0.6f).coerceIn(0f, 0.5f)),
            )
        }
        CompositionLocalProvider(LocalContentColor provides Color.White) {
            Box(
                modifier = Modifier.fillMaxSize().padding(bottom = HeaderSheetCorner + Space.S16),
            ) {
                Box(
                    modifier =
                        Modifier.align(Alignment.BottomStart)
                            .padding(
                                start = safePadding.start + Space.S24 + HeaderPosterWidth + 20.dp,
                                end = safePadding.end + Space.S24,
                            ),
                    content = content,
                )
            }
        }
    }
}

@Composable
fun ItemSheet(
    item: KanapItem,
    color: Color?,
    details: @Composable ColumnScope.() -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    val safePadding = rememberSafePadding()
    val surface = MaterialTheme.colorScheme.surface
    val tint by
        animateColorAsState(
            targetValue = color?.copy(alpha = washAlpha()) ?: Color.Transparent,
            animationSpec = MaterialTheme.motionScheme.slowEffectsSpec(),
            label = "tint",
        )
    val tintEnd = with(LocalDensity.current) { 144.dp.toPx() }
    val shape = RoundedCornerShape(topStart = HeaderSheetCorner, topEnd = HeaderSheetCorner)
    val posterShape = MaterialTheme.shapes.small
    Column(
        modifier =
            Modifier.fillMaxWidth()
                .layout { measurable, constraints ->
                    val overlap = HeaderSheetCorner.roundToPx()
                    val placeable = measurable.measure(constraints)
                    layout(placeable.width, placeable.height - overlap) {
                        placeable.place(0, -overlap)
                    }
                }
                .background(surface, shape)
                .background(
                    Brush.verticalGradient(listOf(tint, tint.copy(alpha = 0f)), endY = tintEnd),
                    shape,
                )
                .padding(top = Space.S16),
    ) {
        Box(
            modifier =
                Modifier.fillMaxWidth()
                    .padding(
                        start = safePadding.start + Space.S24,
                        end = safePadding.end + Space.S24,
                        bottom = Space.S16,
                    ),
        ) {
            Box(
                modifier =
                    Modifier.width(HeaderPosterWidth)
                        .height(HeaderPosterSink - Space.S16)
                        .wrapContentHeight(Alignment.Bottom, unbounded = true),
            ) {
                ItemPoster(
                    item = item,
                    direction = Direction.VERTICAL,
                    modifier =
                        Modifier.artworkTarget(item.id, Direction.VERTICAL, posterShape)
                            .shadow(6.dp, posterShape)
                            .clip(posterShape),
                )
            }
            Column(
                modifier =
                    Modifier.padding(start = HeaderPosterWidth + 20.dp)
                        .heightIn(min = HeaderPosterSink - Space.S16),
                content = details,
            )
        }
        content()
    }
}

@Composable
fun ItemTitle(
    title: String,
    logo: Uri?,
    modifier: Modifier = Modifier,
    maxWidth: Dp = 280.dp,
    maxHeight: Dp = 96.dp,
    style: TextStyle = MaterialTheme.typography.headlineMediumEmphasized,
    maxLines: Int = 3,
    onLogoMissing: () -> Unit = {},
) {
    var showLogo by remember(logo) { mutableStateOf(logo != null) }
    if (showLogo) {
        AsyncImage(
            model = logo,
            contentDescription = title,
            modifier = modifier.size(maxWidth, maxHeight).semantics { heading() },
            onError = {
                showLogo = false
                onLogoMissing()
            },
            alignment = Alignment.BottomStart,
            contentScale = ContentScale.Fit,
        )
    } else {
        Text(
            text = title,
            modifier = modifier.semantics { heading() },
            overflow = TextOverflow.Ellipsis,
            maxLines = maxLines,
            style = style,
        )
    }
}

@Composable
fun HeaderTitle(title: String, logo: Uri?) =
    ItemTitle(
        title = title,
        logo = logo,
        maxWidth = 220.dp,
        maxHeight = 72.dp,
        style = MaterialTheme.typography.headlineSmallEmphasized,
    )

@Composable
fun DetailsRow(details: List<String>, rating: Float?, modifier: Modifier = Modifier) {
    FlowRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(Space.S12),
        itemVerticalAlignment = Alignment.CenterVertically,
    ) {
        details.forEach { Text(text = it, style = MaterialTheme.typography.bodyMedium) }
        rating?.let {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    painter = painterResource(CoreR.drawable.ic_star_filled),
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                    tint =
                        if (MaterialTheme.colorScheme.background.luminance() > 0.5f) RatingLight
                        else RatingDark,
                )
                Spacer(Modifier.width(Space.S4))
                Text(text = "%.1f".format(it), style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

private val RatingLight = Color(0xFFB07A00)
private val RatingDark = Color(0xFFF2C94C)

@Composable
fun DetailsSkeleton(modifier: Modifier = Modifier) {
    val safePadding = rememberSafePadding()
    Skeleton(label = stringResource(CoreR.string.loading), modifier = modifier) {
        Column {
            Bone(modifier = Modifier.fillMaxWidth().height(HeaderHeight), shape = RectangleShape)
            Column(
                modifier =
                    Modifier.padding(
                        start = safePadding.start + Space.S24,
                        top = Space.S8,
                        end = safePadding.end + Space.S24,
                    ),
                verticalArrangement = Arrangement.spacedBy(Space.S12),
            ) {
                Bone(modifier = Modifier.width(200.dp).height(Space.S24))
                Bone(modifier = Modifier.width(140.dp).height(Space.S24))
                Bone(modifier = Modifier.widthIn(max = 480.dp).fillMaxWidth().height(56.dp))
                Row(
                    modifier = Modifier.widthIn(max = 480.dp),
                    horizontalArrangement = Arrangement.spacedBy(Space.S12),
                ) {
                    Bone(modifier = Modifier.weight(1f).height(40.dp))
                    Bone(modifier = Modifier.weight(1f).height(40.dp))
                }
            }
        }
    }
}

@Composable
fun ItemTopBar(
    onBackClick: () -> Unit,
    onHomeClick: () -> Unit,
    title: String? = null,
    scroll: (() -> Int)? = null,
    content: @Composable RowScope.(colors: ButtonColors) -> Unit = {},
) {
    val safePadding = rememberSafePadding()
    val density = LocalDensity.current
    val barHeight = safePadding.top + 64.dp
    val collapseStart =
        with(density) {
                (HeaderHeight - HeaderSheetCorner - HeaderPosterRise - barHeight).toPx()
            }
            .coerceAtLeast(0f)
    val collapseRange = with(density) { 40.dp.toPx() }
    val titleStart =
        with(density) { (HeaderHeight - HeaderSheetCorner - Space.S16 - barHeight).toPx() }
    val progress = {
        scroll?.let { ((it() - collapseStart) / collapseRange).coerceIn(0f, 1f) } ?: 0f
    }
    val currentScroll by rememberUpdatedState(scroll)
    val covered by
        remember(collapseStart, collapseRange) {
            derivedStateOf {
                (currentScroll?.invoke() ?: 0) > collapseStart + collapseRange / 2
            }
        }
    val titled by
        remember(titleStart) {
            derivedStateOf { (currentScroll?.invoke() ?: 0) > titleStart }
        }
    val effects = MaterialTheme.motionScheme.defaultEffectsSpec<Color>()
    val container by
        animateColorAsState(
            if (covered) Color.Black.copy(alpha = 0f) else Color.Black.copy(alpha = 0.6f),
            effects,
            label = "button container",
        )
    val contentColor by
        animateColorAsState(
            if (covered) MaterialTheme.colorScheme.onSurface else Color.White,
            effects,
            label = "button content",
        )
    val bar = MaterialTheme.colorScheme.surfaceContainer
    if (scroll != null) HeaderStatusBarIcons(light = !covered)

    Row(
        modifier =
            Modifier.fillMaxWidth()
                .graphicsLayer { shadowElevation = 3.dp.toPx() * progress() }
                .drawBehind { drawRect(bar, alpha = progress()) }
                .padding(
                    start = safePadding.start + Space.S8,
                    top = safePadding.top + Space.S8,
                    end = safePadding.end + Space.S8,
                    bottom = Space.S8,
                ),
        horizontalArrangement = Arrangement.spacedBy(Space.S4),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val colors =
            IconButtonDefaults.iconButtonColors(
                containerColor = container,
                contentColor = contentColor,
            )
        IconButton(
            shapes = IconButtonDefaults.shapes(),
            onClick = onBackClick,
            colors = colors,
        ) {
            Icon(
                painter = painterResource(CoreR.drawable.ic_arrow_left),
                contentDescription = stringResource(CoreR.string.back),
            )
        }
        IconButton(
            shapes = IconButtonDefaults.shapes(),
            onClick = onHomeClick,
            colors = colors,
        ) {
            Icon(
                painter = painterResource(CoreR.drawable.ic_home),
                contentDescription = stringResource(CoreR.string.title_home),
            )
        }
        content(
            ButtonDefaults.buttonColors(containerColor = container, contentColor = contentColor),
        )
        title?.let {
            AnimatedVisibility(
                visible = titled,
                modifier = Modifier.weight(1f),
                enter = fadeIn() + slideInVertically { height -> height / 2 },
                exit = fadeOut() + slideOutVertically { height -> height / 2 },
            ) {
                Text(
                    text = it,
                    modifier = Modifier.padding(start = Space.S8).clearAndSetSemantics {},
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.titleLargeEmphasized,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}

@Composable
private fun HeaderStatusBarIcons(light: Boolean) {
    val view = LocalView.current
    val dark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    LifecycleResumeEffect(light, dark) {
        val window = view.context.findActivity()?.window
        val controller = window?.let { WindowCompat.getInsetsController(it, view) }
        controller?.isAppearanceLightStatusBars = !light && !dark
        onPauseOrDispose { controller?.isAppearanceLightStatusBars = !dark }
    }
}

private tailrec fun Context.findActivity(): Activity? =
    when (this) {
        is Activity -> this
        is ContextWrapper -> baseContext.findActivity()
        else -> null
    }

@Composable
@Preview(showBackground = true)
private fun ItemTopBarPreview() {
    KanapTheme { ItemTopBar(onBackClick = {}, onHomeClick = {}) }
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
    SectionHeader(
        title = stringResource(CoreR.string.cast_amp_crew),
        modifier = Modifier.padding(contentPadding),
    )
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
    val interactionSource = remember { MutableInteractionSource() }
    Column(
        modifier =
            modifier
                .width(110.dp)
                .clip(MaterialTheme.shapes.small)
                .clickable(
                    interactionSource = interactionSource,
                    indication = LocalIndication.current,
                    onClick = onClick,
                ),
    ) {
        AsyncImage(
            model = person.image.uri,
            contentDescription = null,
            modifier =
                Modifier.size(110.dp)
                    .clip(rememberPressedCookieShape(interactionSource))
                    .background(MaterialTheme.colorScheme.surfaceContainer),
            alignment = Alignment.TopCenter,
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
    val token = rememberArtworkToken()
    val transitions = LocalArtworkTransitions.current

    Row(
        modifier =
            modifier.height(84.dp).fillMaxWidth().clip(MaterialTheme.shapes.medium).clickable {
                transitions?.open(episode, token, Direction.HORIZONTAL)
                onClick()
            },
    ) {
        Box {
            ItemPoster(
                item = episode,
                direction = Direction.HORIZONTAL,
                modifier =
                    Modifier.artworkSource(
                            token,
                            Direction.HORIZONTAL,
                            MaterialTheme.shapes.small,
                        )
                        .clip(MaterialTheme.shapes.small),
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
