package app.kanap.ui.player

import androidx.annotation.DrawableRes
import androidx.annotation.OptIn
import androidx.annotation.StringRes
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import app.kanap.core.R as CoreR
import app.kanap.playback.PlayerItem
import app.kanap.ui.components.ItemTitle
import app.kanap.ui.navigation.barColor
import app.kanap.ui.navigation.barEdge
import app.kit.theme.Space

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
internal fun PlayerIconButton(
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

internal val PreviewWidth = 192.dp

@Composable
internal fun PlayerItem.episodeCode(): String? {
    val season = parentIndexNumber ?: return null
    val episode = indexNumber ?: return null
    val code = stringResource(CoreR.string.episode_code, season, episode)
    return indexNumberEnd?.let { "$code-$it" } ?: code
}
