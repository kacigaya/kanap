package app.kanap.ui

import android.graphics.Bitmap
import android.net.Uri
import androidx.annotation.DrawableRes
import androidx.annotation.OptIn
import androidx.annotation.StringRes
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.absolutePadding
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonGroup
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.ButtonGroupScope
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledIconToggleButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.IconButtonDefaults.IconButtonWidthOption
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.rememberSliderState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import androidx.media3.common.C
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.common.util.Util
import app.kanap.core.R as CoreR
import app.kanap.playback.PlayerChapter
import app.kanap.playback.PlayerItem
import app.kanap.playback.Trickplay
import app.kit.theme.Space
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.delay

data class PlayerControlsState(
    val title: String = "",
    val isReady: Boolean = false,
    val showPlay: Boolean = true,
    val position: Long = 0,
    val buffered: Long = 0,
    val duration: Long = 0,
    val canPrevious: Boolean = false,
    val canRewind: Boolean = false,
    val canForward: Boolean = false,
    val canNext: Boolean = false,
    val canPip: Boolean = false,
    val chapters: List<PlayerChapter> = emptyList(),
    val showChapterMarkers: Boolean = true,
    val trickplay: Trickplay? = null,
    val episode: String? = null,
    val logo: Uri? = null,
    val isBuffering: Boolean = false,
    val seekBack: Long = 0,
    val seekForward: Long = 0,
    val speed: Float = 1f,
)

sealed interface PlayerControlsAction {
    data object Back : PlayerControlsAction

    data object Lock : PlayerControlsAction

    data object PictureInPicture : PlayerControlsAction

    data object Unlock : PlayerControlsAction

    data class OpenPanel(val panel: PlayerPanel) : PlayerControlsAction

    data object PlayPause : PlayerControlsAction

    data object Previous : PlayerControlsAction

    data object Rewind : PlayerControlsAction

    data object Forward : PlayerControlsAction

    data object Next : PlayerControlsAction

    data object ScrubStart : PlayerControlsAction

    data class Seek(val position: Long) : PlayerControlsAction
}

@OptIn(UnstableApi::class)
@Composable
fun rememberPlayerControlsState(player: Player): PlayerControlsState {
    var state by remember(player) { mutableStateOf(player.controlsState()) }
    DisposableEffect(player) {
        val listener =
            object : Player.Listener {
                override fun onEvents(player: Player, events: Player.Events) {
                    state = player.controlsState()
                }
            }
        player.addListener(listener)
        onDispose { player.removeListener(listener) }
    }
    LaunchedEffect(player) {
        while (true) {
            state = player.controlsState()
            delay(250.milliseconds)
        }
    }
    return state
}

@OptIn(UnstableApi::class)
private fun Player.controlsState() =
    PlayerControlsState(
        showPlay = Util.shouldShowPlayButton(this),
        position = currentPosition.coerceAtLeast(0),
        buffered = bufferedPosition.coerceAtLeast(0),
        duration = duration.takeIf { it != C.TIME_UNSET }?.coerceAtLeast(0) ?: 0,
        canPrevious = isCommandAvailable(Player.COMMAND_SEEK_TO_PREVIOUS),
        canRewind = isCommandAvailable(Player.COMMAND_SEEK_BACK),
        canForward = isCommandAvailable(Player.COMMAND_SEEK_FORWARD),
        canNext = isCommandAvailable(Player.COMMAND_SEEK_TO_NEXT),
        isBuffering = playbackState == Player.STATE_BUFFERING,
        seekBack = seekBackIncrement,
        seekForward = seekForwardIncrement,
        speed = playbackParameters.speed,
    )

@OptIn(UnstableApi::class)
fun Player.onControlsAction(action: PlayerControlsAction) {
    when (action) {
        is PlayerControlsAction.PlayPause -> Util.handlePlayPauseButtonAction(this)
        is PlayerControlsAction.Previous -> seekToPrevious()
        is PlayerControlsAction.Rewind -> seekBack()
        is PlayerControlsAction.Forward -> seekForward()
        is PlayerControlsAction.Next -> seekToNext()
        is PlayerControlsAction.Seek -> seekTo(action.position)
        else -> Unit
    }
}

internal val PlayerPanelWidth = 320.dp
private val PaneMargin = 12.dp
private val PaneMinWidth = 720.dp

internal class PlayerPane(val left: Dp, val top: Dp, val scale: Float, private val window: DpSize) {
    val width = window.width * scale
    val height = window.height * scale
    val end = window.width - left - width
}

@Composable
internal fun rememberPlayerPane(): PlayerPane? {
    val density = LocalDensity.current
    val container = LocalWindowInfo.current.containerSize
    val direction = LocalLayoutDirection.current
    val cutout = WindowInsets.displayCutout.asPaddingValues()
    val window = with(density) { DpSize(container.width.toDp(), container.height.toDp()) }
    if (window.width < PaneMinWidth) return null
    val left = maxOf(PaneMargin, cutout.calculateLeftPadding(direction))
    val right = maxOf(PaneMargin, cutout.calculateRightPadding(direction))
    val width = window.width - left - PaneMargin - PlayerPanelWidth - right
    return PlayerPane(
        left = left,
        top = maxOf(PaneMargin, cutout.calculateTopPadding()),
        scale = width / window.width,
        window = window,
    )
}

@Composable
internal fun PlayerControls(
    state: PlayerControlsState,
    onAction: (PlayerControlsAction) -> Unit,
    modifier: Modifier = Modifier,
    locked: Boolean = false,
    scrubPosition: Long? = null,
    isCardVisible: Boolean = false,
    pane: PlayerPane? = null,
    paneProgress: Float = 0f,
) {
    var isDragging by remember { mutableStateOf(false) }
    val effects = MaterialTheme.motionScheme.fastEffectsSpec<Float>()
    val chrome by
        animateFloatAsState(
            targetValue = if (isDragging || scrubPosition != null) 0f else 1f,
            animationSpec = effects,
            label = "chrome",
        )
    val cardSpace by
        animateDpAsState(
            targetValue = if (isCardVisible && pane != null) NextCardWidth + Space.S8 else 0.dp,
            animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec(),
            label = "card space",
        )
    val progress = if (pane == null) 0f else paneProgress.coerceIn(0f, 1f)
    CompositionLocalProvider(LocalContentColor provides Color.White) {
        BoxWithConstraints(modifier = modifier.fillMaxSize()) {
            if (locked) {
                UnlockButton(
                    onClick = { onAction(PlayerControlsAction.Unlock) },
                    modifier = Modifier.align(Alignment.BottomCenter).padding(Space.S24),
                )
                return@BoxWithConstraints
            }
            PlayerScrim(pane, progress)
            val paneCenter = pane?.let { it.top + it.height / 2 - maxHeight / 2 } ?: 0.dp
            Box(
                modifier =
                    Modifier.fillMaxSize()
                        .absolutePadding(right = (pane?.end ?: 0.dp) * progress)
                        .windowInsetsPadding(
                            WindowInsets.displayCutout.only(
                                if (progress < 1f) {
                                    WindowInsetsSides.Horizontal + WindowInsetsSides.Top
                                } else {
                                    WindowInsetsSides.Left + WindowInsetsSides.Top
                                },
                            ),
                        ),
            ) {
                PlayerTopBar(
                    state = state,
                    onAction = onAction,
                    modifier =
                        Modifier.align(Alignment.TopCenter)
                            .padding(horizontal = Space.S16, vertical = Space.S8)
                            .padding(top = Space.S8 * progress, start = Space.S8 * progress)
                            .graphicsLayer { alpha = chrome },
                )
                PlayerButtons(
                    state = state,
                    onAction = onAction,
                    modifier =
                        Modifier.align(Alignment.Center)
                            .padding(end = cardSpace.coerceAtLeast(0.dp) * (1f - progress))
                            .offset(y = lerp(-Space.S16, paneCenter, progress))
                            .graphicsLayer { alpha = chrome },
                )
                PlayerSeekBar(
                    state = state,
                    scrubPosition = scrubPosition,
                    showTools = progress < 0.5f,
                    onDraggingChange = { isDragging = it },
                    onAction = onAction,
                    modifier =
                        Modifier.align(Alignment.BottomCenter)
                            .padding(horizontal = Space.S24, vertical = Space.S8),
                )
            }
        }
    }
}

private fun DrawScope.drawScrims(alpha: Float) {
    drawRect(
        Brush.verticalGradient(
            0f to Color.Black.copy(alpha = 0.72f),
            0.16f to Color.Black.copy(alpha = 0.45f),
            0.32f to Color.Transparent,
        ),
        alpha = alpha,
    )
    drawRect(
        Brush.verticalGradient(
            0.5f to Color.Transparent,
            0.74f to Color.Black.copy(alpha = 0.62f),
            1f to Color.Black.copy(alpha = 0.82f),
        ),
        alpha = alpha,
    )
}

@Composable
private fun PlayerScrim(pane: PlayerPane?, progress: Float) {
    Canvas(modifier = Modifier.fillMaxSize()) {
        if (pane == null || progress == 0f) {
            drawScrims(1f)
            return@Canvas
        }
        val left = pane.left.toPx() * progress
        val top = pane.top.toPx() * progress
        val scale = lerp(1f, pane.scale, progress)
        val picture = Rect(Offset(left, top), size * scale)
        val outside =
            Path().apply {
                fillType = PathFillType.EvenOdd
                addRect(Rect(Offset.Zero, size))
                addRoundRect(
                    RoundRect(picture, CornerRadius(PaneCorner.toPx() * progress)),
                )
            }
        drawScrims(1f - progress)
        drawPath(outside, Color.Black)
        drawRect(
            brush =
                Brush.verticalGradient(
                    0f to Color.Black.copy(alpha = 0.72f),
                    1f to Color.Transparent,
                    startY = picture.top,
                    endY = picture.top + picture.height / 2,
                ),
            topLeft = picture.topLeft,
            size = Size(picture.width, picture.height / 2),
            alpha = progress,
        )
    }
}

private val PaneCorner = 20.dp

@Composable
private fun UnlockButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    Surface(
        onClick = onClick,
        modifier = modifier.barEdge(),
        shape = CircleShape,
        color = barColor(),
        contentColor = MaterialTheme.colorScheme.onSurface,
        shadowElevation = 6.dp,
    ) {
        Row(
            modifier = Modifier.heightIn(min = 56.dp).padding(horizontal = Space.S24),
            horizontalArrangement = Arrangement.spacedBy(Space.S12),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(painter = painterResource(CoreR.drawable.ic_lock), contentDescription = null)
            Text(
                text = stringResource(CoreR.string.player_controls_unlock),
                style = MaterialTheme.typography.labelLarge,
            )
        }
    }
}

@Composable
private fun PlayerTopBar(
    state: PlayerControlsState,
    onAction: (PlayerControlsAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(modifier = modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        PlayerIconButton(
            icon = CoreR.drawable.ic_arrow_left,
            label = CoreR.string.player_controls_exit,
            onClick = { onAction(PlayerControlsAction.Back) },
        )
        Column(modifier = Modifier.weight(1f).padding(horizontal = Space.S12)) {
            ItemTitle(
                title = state.title,
                logo = state.logo,
                maxWidth = 180.dp,
                maxHeight = if (state.episode == null) 48.dp else 32.dp,
                style = MaterialTheme.typography.headlineSmallEmphasized,
                maxLines = 1,
            )
            state.episode?.let {
                Text(
                    text = it,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }
        PlayerIconButton(
            icon = CoreR.drawable.ic_lock,
            label = CoreR.string.player_controls_lock,
            onClick = { onAction(PlayerControlsAction.Lock) },
            enabled = state.isReady,
        )
        if (state.canPip) {
            PlayerIconButton(
                icon = CoreR.drawable.ic_picture_in_picture,
                label = CoreR.string.player_controls_picture_in_picture,
                onClick = { onAction(PlayerControlsAction.PictureInPicture) },
                enabled = state.isReady,
            )
        }
    }
}

@Composable
private fun PlayerIconButton(
    @DrawableRes icon: Int,
    @StringRes label: Int,
    onClick: () -> Unit,
    enabled: Boolean = true,
) {
    IconButton(
        onClick = onClick,
        shapes = IconButtonDefaults.shapes(),
        enabled = enabled,
        colors =
            IconButtonDefaults.iconButtonColors(
                contentColor = LocalContentColor.current,
                disabledContentColor = LocalContentColor.current.copy(alpha = 0.38f),
            ),
    ) {
        Icon(painter = painterResource(icon), contentDescription = stringResource(label))
    }
}

@kotlin.OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun PlayerButtons(
    state: PlayerControlsState,
    onAction: (PlayerControlsAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val playLabel =
        stringResource(
            if (state.showPlay) CoreR.string.player_controls_play
            else CoreR.string.player_controls_pause,
        )
    val back = (state.seekBack / 1000).toInt()
    val forward = (state.seekForward / 1000).toInt()
    val backLabel = pluralStringResource(CoreR.plurals.player_jump_back, back, back)
    val forwardLabel = pluralStringResource(CoreR.plurals.player_jump_forward, forward, forward)
    ButtonGroup(
        overflowIndicator = { menuState ->
            ButtonGroupDefaults.OverflowIndicator(menuState = menuState)
        },
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(Space.S32),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        jumpButton(
            icon = CoreR.drawable.ic_jump_back,
            seconds = back,
            label = backLabel,
            enabled = state.canRewind,
            onClick = { onAction(PlayerControlsAction.Rewind) },
        )
        customItem(
            buttonGroupContent = {
                val interactionSource = remember { MutableInteractionSource() }
                FilledIconToggleButton(
                    checked = !state.showPlay,
                    onCheckedChange = { onAction(PlayerControlsAction.PlayPause) },
                    shapes =
                        IconButtonDefaults.toggleableShapes(
                            shape = IconButtonDefaults.largeRoundShape,
                            pressedShape = IconButtonDefaults.largePressedShape,
                            checkedShape = IconButtonDefaults.largeSelectedRoundShape,
                        ),
                    modifier =
                        Modifier.size(
                                IconButtonDefaults.largeContainerSize(IconButtonWidthOption.Wide),
                            )
                            .animateWidth(interactionSource),
                    colors =
                        IconButtonDefaults.filledIconToggleButtonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                            checkedContentColor = MaterialTheme.colorScheme.onPrimary,
                        ),
                    interactionSource = interactionSource,
                ) {
                    if (state.isBuffering) {
                        LoadingIndicator(
                            modifier =
                                Modifier.size(PlayIconSize).semantics {
                                    contentDescription = playLabel
                                },
                            color = MaterialTheme.colorScheme.onPrimary,
                        )
                    } else {
                        Icon(
                            painter =
                                painterResource(
                                    if (state.showPlay) CoreR.drawable.ic_play_filled
                                    else CoreR.drawable.ic_pause,
                                ),
                            contentDescription = playLabel,
                            modifier = Modifier.size(PlayIconSize),
                        )
                    }
                }
            },
            menuContent = { menuState ->
                DropdownMenuItem(
                    text = { Text(text = playLabel) },
                    onClick = {
                        onAction(PlayerControlsAction.PlayPause)
                        menuState.dismiss()
                    },
                )
            },
        )
        jumpButton(
            icon = CoreR.drawable.ic_jump_forward,
            seconds = forward,
            label = forwardLabel,
            enabled = state.canForward,
            onClick = { onAction(PlayerControlsAction.Forward) },
        )
    }
}

private val PlayIconSize = 48.dp
private val JumpButtonSize = 64.dp

private fun ButtonGroupScope.jumpButton(
    @DrawableRes icon: Int,
    seconds: Int,
    label: String,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    customItem(
        buttonGroupContent = {
            val interactionSource = remember { MutableInteractionSource() }
            FilledTonalIconButton(
                onClick = onClick,
                shapes =
                    IconButtonDefaults.shapes(
                        shape = IconButtonDefaults.mediumRoundShape,
                        pressedShape = IconButtonDefaults.mediumPressedShape,
                    ),
                modifier = Modifier.size(JumpButtonSize).animateWidth(interactionSource),
                enabled = enabled,
                colors =
                    IconButtonDefaults.filledTonalIconButtonColors(
                        containerColor = barColor(),
                        contentColor = MaterialTheme.colorScheme.onSurface,
                        disabledContentColor = Color.White.copy(alpha = 0.38f),
                    ),
                interactionSource = interactionSource,
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        painter = painterResource(icon),
                        contentDescription = label,
                        modifier = Modifier.size(36.dp),
                    )
                    Text(
                        text = "$seconds",
                        modifier = Modifier.clearAndSetSemantics {},
                        fontSize =
                            with(LocalDensity.current) {
                                (if (seconds < 100) 12.dp else 9.dp).toSp()
                            },
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.sp,
                    )
                }
            }
        },
        menuContent = { menuState ->
            DropdownMenuItem(
                text = { Text(text = label) },
                onClick = {
                    onClick()
                    menuState.dismiss()
                },
                enabled = enabled,
            )
        },
    )
}

@Composable
private fun PlayerTools(
    state: PlayerControlsState,
    onAction: (PlayerControlsAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.barEdge(),
        shape = CircleShape,
        color = barColor(),
        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        shadowElevation = 6.dp,
    ) {
        Row(
            modifier = Modifier.height(56.dp).padding(horizontal = Space.S4),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            PlayerIconButton(
                icon = CoreR.drawable.ic_skip_back,
                label = CoreR.string.player_controls_skip_back,
                onClick = { onAction(PlayerControlsAction.Previous) },
                enabled = state.canPrevious,
            )
            PlayerIconButton(
                icon = CoreR.drawable.ic_skip_forward,
                label = CoreR.string.player_controls_skip_forward,
                onClick = { onAction(PlayerControlsAction.Next) },
                enabled = state.canNext,
            )
            VerticalDivider(modifier = Modifier.height(Space.S24).padding(horizontal = Space.S4))
            PlayerPanel.entries
                .filter { it != PlayerPanel.CHAPTERS || state.chapters.isNotEmpty() }
                .forEach { panel ->
                    val open = { onAction(PlayerControlsAction.OpenPanel(panel)) }
                    if (panel == PlayerPanel.SPEED) {
                        SpeedButton(speed = state.speed, enabled = state.isReady, onClick = open)
                    } else {
                        PlayerIconButton(
                            icon = panel.icon,
                            label = panel.title,
                            onClick = open,
                            enabled = state.isReady,
                        )
                    }
                }
        }
    }
}

@Composable
private fun SpeedButton(speed: Float, enabled: Boolean, onClick: () -> Unit) {
    val label = stringResource(CoreR.string.player_speed)
    val text = speedText(speed)
    TextButton(
        onClick = onClick,
        shapes = ButtonDefaults.shapes(),
        modifier =
            Modifier.heightIn(min = 48.dp).semantics {
                contentDescription = label
                stateDescription = text
            },
        enabled = enabled,
        colors = ButtonDefaults.textButtonColors(contentColor = LocalContentColor.current),
        contentPadding = PaddingValues(horizontal = Space.S12),
    ) {
        Text(text = text, modifier = Modifier.clearAndSetSemantics {})
    }
}

@Composable
private fun PlayerSeekBar(
    state: PlayerControlsState,
    scrubPosition: Long?,
    showTools: Boolean,
    onDraggingChange: (Boolean) -> Unit,
    onAction: (PlayerControlsAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val sliderState = rememberSliderState()
    var isDragging by remember { mutableStateOf(false) }
    val shownPosition = scrubPosition ?: state.position
    val currentFraction = fraction(shownPosition, state.duration)
    LaunchedEffect(currentFraction, isDragging) {
        if (!isDragging) sliderState.value = currentFraction
    }
    val isScrubbing = isDragging || scrubPosition != null
    val position = if (isDragging) (sliderState.value * state.duration).toLong() else shownPosition
    val time = playerTime(position, state.duration)
    val total = playerTime(state.duration, state.duration)
    val chapter = chapterName(state.chapters, position)
    val label = stringResource(CoreR.string.player_controls_progress)

    Column(modifier = modifier.fillMaxWidth()) {
        if (isScrubbing) {
            ScrubPreview(
                time = time,
                chapter = chapter,
                fraction = fraction(position, state.duration),
                image = state.trickplay?.imageAt(position),
            )
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(Space.S16),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text =
                        buildAnnotatedString {
                            append(time)
                            withStyle(SpanStyle(fontWeight = FontWeight.Medium)) {
                                append(" / $total")
                                chapter?.let { append(" · $it") }
                            }
                        },
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.labelLarge,
                )
                if (showTools) PlayerTools(state = state, onAction = onAction)
            }
        }
        Slider(
            state = sliderState,
            onValueChange = {
                if (!isDragging) {
                    isDragging = true
                    onDraggingChange(true)
                    onAction(PlayerControlsAction.ScrubStart)
                }
                sliderState.value = it
            },
            onValueChangeFinished = {
                onAction(
                    PlayerControlsAction.Seek((sliderState.value * state.duration).toLong()),
                )
                isDragging = false
                onDraggingChange(false)
            },
            modifier =
                Modifier.fillMaxWidth().semantics {
                    contentDescription = label
                    stateDescription = listOfNotNull("$time / $total", chapter).joinToString()
                },
            enabled = state.duration > 0,
            track = {
                ChapterTrack(
                    value = it.value,
                    buffered = fraction(state.buffered, state.duration),
                    starts =
                        chapterStarts(
                            if (state.showChapterMarkers) {
                                state.chapters.map { c -> c.startPosition }
                            } else {
                                emptyList()
                            },
                            state.duration,
                        ),
                    isScrubbing = isScrubbing,
                )
            },
        )
    }
}

private const val MIN_CHAPTER_FRACTION = 0.01f

internal fun chapterStarts(chapters: List<Long>, duration: Long): List<Float> {
    val starts = mutableListOf(0f)
    chapters.sorted().forEach { chapter ->
        val start = fraction(chapter, duration)
        if (start - starts.last() >= MIN_CHAPTER_FRACTION && 1f - start >= MIN_CHAPTER_FRACTION) {
            starts += start
        }
    }
    return starts
}

@Composable
private fun ChapterTrack(value: Float, buffered: Float, starts: List<Float>, isScrubbing: Boolean) {
    val scheme = MaterialTheme.colorScheme
    val growth by
        animateDpAsState(
            targetValue = if (isScrubbing) Space.S8 else 0.dp,
            animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
            label = "chapter",
        )
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    Canvas(modifier = Modifier.fillMaxWidth().height(Space.S24)) {
        val gap = 1.5.dp.toPx()
        val thumbGap = Space.S8.toPx()
        val thumb = size.width * value
        val current = starts.indexOfLast { it <= value }
        withTransform({ if (rtl) scale(-1f, 1f) }) {
            clipRect(thumb - thumbGap, 0f, thumb + thumbGap, size.height, ClipOp.Difference) {
                starts.forEachIndexed { index, start ->
                    val isFirst = index == 0
                    val isLast = index == starts.lastIndex
                    val left = size.width * start + if (isFirst) 0f else gap
                    val end = size.width * (starts.getOrNull(index + 1) ?: 1f)
                    val right = end - if (isLast) 0f else gap
                    val height =
                        Space.S16.toPx() +
                            if (index == current && starts.size > 1) growth.toPx() else 0f
                    val top = (size.height - height) / 2
                    val outer = CornerRadius(Space.S8.toPx())
                    val inner = CornerRadius(Space.S4.toPx())
                    val part =
                        Path().apply {
                            addRoundRect(
                                RoundRect(
                                    rect = Rect(left, top, right, top + height),
                                    topLeft = if (isFirst) outer else inner,
                                    bottomLeft = if (isFirst) outer else inner,
                                    topRight = if (isLast) outer else inner,
                                    bottomRight = if (isLast) outer else inner,
                                ),
                            )
                        }
                    clipPath(part) {
                        drawRect(scheme.secondaryContainer)
                        drawRect(
                            color = scheme.onSecondaryContainer.copy(alpha = 0.24f),
                            size = Size(size.width * buffered, size.height),
                        )
                        drawRect(color = scheme.primary, size = Size(thumb, size.height))
                    }
                }
            }
        }
    }
}

private val PreviewWidth = 192.dp

@Composable
private fun ScrubPreview(time: String, chapter: String?, fraction: Float, image: Bitmap?) {
    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        Surface(
            modifier =
                Modifier.width(PreviewWidth)
                    .offset(
                        x =
                            (maxWidth * fraction - PreviewWidth / 2).coerceIn(
                                0.dp,
                                (maxWidth - PreviewWidth).coerceAtLeast(0.dp),
                            ),
                    ),
            shape = MaterialTheme.shapes.large,
            color = barColor(),
            contentColor = MaterialTheme.colorScheme.onSurface,
            shadowElevation = 6.dp,
        ) {
            Column {
                image?.let {
                    Image(
                        bitmap = it.asImageBitmap(),
                        contentDescription = null,
                        modifier = Modifier.fillMaxWidth().height(108.dp),
                        contentScale = ContentScale.Crop,
                    )
                }
                Row(
                    modifier =
                        Modifier.fillMaxWidth()
                            .padding(horizontal = Space.S12, vertical = Space.S8),
                    horizontalArrangement = Arrangement.spacedBy(Space.S8),
                ) {
                    Text(
                        text = chapter.orEmpty(),
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Text(
                        text = time,
                        maxLines = 1,
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            }
        }
    }
}

internal fun Trickplay.imageAt(position: Long): Bitmap? =
    images.getOrNull((position / interval).toInt())

@Composable
internal fun PlayerItem.episodeCode(): String? {
    val season = parentIndexNumber ?: return null
    val episode = indexNumber ?: return null
    val code = stringResource(CoreR.string.episode_code, season, episode)
    return indexNumberEnd?.let { "$code-$it" } ?: code
}

@Composable
internal fun chapterTitle(chapters: List<PlayerChapter>, index: Int): String =
    chapters[index].name?.ifBlank { null } ?: stringResource(CoreR.string.player_chapter, index + 1)

@Composable
private fun chapterName(chapters: List<PlayerChapter>, position: Long): String? {
    val index = chapters.indexOfLast { it.startPosition <= position }
    return if (index < 0) null else chapterTitle(chapters, index)
}

private fun fraction(position: Long, duration: Long): Float =
    if (duration > 0) (position.toFloat() / duration).coerceIn(0f, 1f) else 0f

internal fun playerTime(milliseconds: Long, duration: Long): String {
    val seconds = milliseconds / 1000
    val minutes = seconds / 60
    return if (duration >= 3_600_000) {
        "%d:%02d:%02d".format(minutes / 60, minutes % 60, seconds % 60)
    } else {
        "%d:%02d".format(minutes, seconds % 60)
    }
}
