package app.kanap.ui

import androidx.annotation.DrawableRes
import androidx.annotation.OptIn
import androidx.annotation.StringRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ButtonGroup
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.ButtonGroupScope
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledIconToggleButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.IconButtonDefaults.IconButtonWidthOption
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.media3.common.C
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.common.util.Util
import app.kanap.core.R as CoreR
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
    val chapters: List<Long> = emptyList(),
    val trickplay: Trickplay? = null,
)

sealed interface PlayerControlsAction {
    data object Back : PlayerControlsAction

    data object Lock : PlayerControlsAction

    data object PictureInPicture : PlayerControlsAction

    data object Options : PlayerControlsAction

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

@Composable
fun PlayerControls(
    state: PlayerControlsState,
    onAction: (PlayerControlsAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    CompositionLocalProvider(LocalContentColor provides Color.White) {
        Box(modifier = modifier.fillMaxSize()) {
            PlayerTopBar(
                state = state,
                onAction = onAction,
                modifier = Modifier.align(Alignment.TopCenter).padding(Space.S8),
            )
            PlayerButtons(
                state = state,
                onAction = onAction,
                modifier = Modifier.align(Alignment.Center),
            )
            PlayerSeekBar(
                state = state,
                onAction = onAction,
                modifier =
                    Modifier.align(Alignment.BottomCenter)
                        .padding(horizontal = Space.S24, vertical = Space.S8),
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
        Text(
            text = state.title,
            modifier = Modifier.weight(1f).padding(horizontal = Space.S12),
            overflow = TextOverflow.Ellipsis,
            maxLines = 1,
            style = MaterialTheme.typography.titleLarge,
        )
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
        PlayerIconButton(
            icon = CoreR.drawable.ic_sliders,
            label = CoreR.string.player_options,
            onClick = { onAction(PlayerControlsAction.Options) },
            enabled = state.isReady,
        )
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
                contentColor = Color.White,
                disabledContentColor = Color.White.copy(alpha = 0.38f),
            ),
    ) {
        Icon(painter = painterResource(icon), contentDescription = stringResource(label))
    }
}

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
    ButtonGroup(
        overflowIndicator = { menuState ->
            ButtonGroupDefaults.OverflowIndicator(menuState = menuState)
        },
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(Space.S12),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        seekButton(
            icon = CoreR.drawable.ic_skip_back,
            label = CoreR.string.player_controls_skip_back,
            enabled = state.canPrevious,
            onClick = { onAction(PlayerControlsAction.Previous) },
        )
        seekButton(
            icon = CoreR.drawable.ic_rewind,
            label = CoreR.string.player_controls_rewind,
            enabled = state.canRewind,
            width = IconButtonWidthOption.Wide,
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
                    Icon(
                        painter =
                            painterResource(
                                if (state.showPlay) CoreR.drawable.ic_play
                                else CoreR.drawable.ic_pause,
                            ),
                        contentDescription = playLabel,
                        modifier = Modifier.size(IconButtonDefaults.largeIconSize),
                    )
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
        seekButton(
            icon = CoreR.drawable.ic_fast_forward,
            label = CoreR.string.player_controls_fast_forward,
            enabled = state.canForward,
            width = IconButtonWidthOption.Wide,
            onClick = { onAction(PlayerControlsAction.Forward) },
        )
        seekButton(
            icon = CoreR.drawable.ic_skip_forward,
            label = CoreR.string.player_controls_skip_forward,
            enabled = state.canNext,
            onClick = { onAction(PlayerControlsAction.Next) },
        )
    }
}

private fun ButtonGroupScope.seekButton(
    @DrawableRes icon: Int,
    @StringRes label: Int,
    enabled: Boolean,
    onClick: () -> Unit,
    width: IconButtonWidthOption = IconButtonWidthOption.Uniform,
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
                modifier =
                    Modifier.size(IconButtonDefaults.mediumContainerSize(width))
                        .animateWidth(interactionSource),
                enabled = enabled,
                colors =
                    IconButtonDefaults.filledTonalIconButtonColors(
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                        disabledContentColor = Color.White.copy(alpha = 0.38f),
                    ),
                interactionSource = interactionSource,
            ) {
                Icon(painter = painterResource(icon), contentDescription = stringResource(label))
            }
        },
        menuContent = { menuState ->
            DropdownMenuItem(
                text = { Text(text = stringResource(label)) },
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
private fun PlayerSeekBar(
    state: PlayerControlsState,
    onAction: (PlayerControlsAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val sliderState = rememberSliderState()
    var isScrubbing by remember { mutableStateOf(false) }
    val currentFraction = fraction(state.position, state.duration)
    LaunchedEffect(currentFraction, isScrubbing) {
        if (!isScrubbing) sliderState.value = currentFraction
    }
    val position =
        if (isScrubbing) (sliderState.value * state.duration).toLong() else state.position
    val time = playerTime(position, state.duration)
    val total = playerTime(state.duration, state.duration)
    val label = stringResource(CoreR.string.player_controls_progress)

    Column(modifier = modifier.fillMaxWidth()) {
        if (isScrubbing) {
            ScrubPreview(
                time = time,
                fraction = sliderState.value,
                image =
                    state.trickplay?.let { it.images.getOrNull((position / it.interval).toInt()) },
            )
        }
        Text(text = "$time – $total", style = MaterialTheme.typography.labelLarge)
        Slider(
            state = sliderState,
            onValueChange = {
                if (!isScrubbing) {
                    isScrubbing = true
                    onAction(PlayerControlsAction.ScrubStart)
                }
                sliderState.value = it
            },
            onValueChangeFinished = {
                onAction(
                    PlayerControlsAction.Seek((sliderState.value * state.duration).toLong()),
                )
                isScrubbing = false
            },
            modifier =
                Modifier.fillMaxWidth().semantics {
                    contentDescription = label
                    stateDescription = "$time / $total"
                },
            enabled = state.duration > 0,
            track = {
                val scheme = MaterialTheme.colorScheme
                SliderDefaults.Track(
                    sliderState = it,
                    modifier =
                        Modifier.drawWithContent {
                            drawContent()
                            val gap = 10.dp.toPx()
                            val start = size.width * it.value + gap
                            val end = size.width * fraction(state.buffered, state.duration)
                            if (end > start) {
                                drawRect(
                                    color = scheme.onSecondaryContainer.copy(alpha = 0.24f),
                                    topLeft = Offset(start, 0f),
                                    size = Size(end - start, size.height),
                                )
                            }
                            state.chapters.forEach { chapter ->
                                val at = fraction(chapter, state.duration)
                                val x = size.width * at
                                if (
                                    chapter > 0 && kotlin.math.abs(x - size.width * it.value) > gap
                                ) {
                                    drawCircle(
                                        color =
                                            if (at < it.value) scheme.onPrimary
                                            else scheme.onSecondaryContainer,
                                        radius = 2.dp.toPx(),
                                        center = Offset(x, center.y),
                                    )
                                }
                            }
                        },
                )
            },
        )
    }
}

@Composable
private fun ScrubPreview(time: String, fraction: Float, image: android.graphics.Bitmap?) {
    val width = if (image != null) 160.dp else 96.dp
    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier =
                Modifier.width(width)
                    .offset(
                        x = (maxWidth * fraction - width / 2).coerceIn(0.dp, maxWidth - width),
                    ),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Space.S8),
        ) {
            image?.let {
                Image(
                    bitmap = it.asImageBitmap(),
                    contentDescription = null,
                    modifier =
                        Modifier.fillMaxWidth().height(90.dp).clip(MaterialTheme.shapes.small),
                    contentScale = ContentScale.Crop,
                )
            }
            Text(
                text = time,
                modifier =
                    Modifier.clip(CircleShape)
                        .background(MaterialTheme.colorScheme.inverseSurface)
                        .padding(horizontal = Space.S16, vertical = Space.S8),
                color = MaterialTheme.colorScheme.inverseOnSurface,
                maxLines = 1,
                style = MaterialTheme.typography.labelLarge,
            )
        }
    }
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
