package app.kanap.ui.player

import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalSlider
import androidx.compose.material3.rememberSliderState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import app.kanap.core.R as CoreR
import app.kanap.playback.PlayerItem
import app.kanap.ui.components.localImage
import app.kanap.ui.components.posterStack
import app.kanap.ui.navigation.barColor
import app.kanap.ui.navigation.barEdge
import app.kanap.ui.theme.rememberArtworkColor
import app.kanap.ui.theme.rememberArtworkColorReader
import app.kit.theme.Space
import coil3.compose.AsyncImage

@Composable
fun PlayerLevels(
    state: PlayerOverlayState,
    onVolumeChange: (Float) -> Unit,
    onBrightnessChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier.fillMaxSize().padding(horizontal = Space.S24)) {
        LevelSlider(
            visible = state.isVolumeVisible,
            level = state.volume,
            icon =
                when {
                    state.volume <= 0f -> CoreR.drawable.ic_volume_0
                    state.volume < 0.5f -> CoreR.drawable.ic_volume_50
                    else -> CoreR.drawable.ic_volume
                },
            label = stringResource(CoreR.string.player_volume),
            onLevelChange = onVolumeChange,
            modifier = Modifier.align(Alignment.CenterStart),
        )
        LevelSlider(
            visible = state.isBrightnessVisible,
            level = state.brightness,
            icon = CoreR.drawable.ic_sun,
            label = stringResource(CoreR.string.player_brightness),
            onLevelChange = onBrightnessChange,
            modifier = Modifier.align(Alignment.CenterEnd),
        )
    }
}

@Composable
private fun LevelSlider(
    visible: Boolean,
    level: Float,
    @DrawableRes icon: Int,
    label: String,
    onLevelChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    val effects = MaterialTheme.motionScheme.fastEffectsSpec<Float>()
    AnimatedVisibility(
        visible = visible,
        modifier = modifier,
        enter = fadeIn(effects),
        exit = fadeOut(effects),
    ) {
        val sliderState = rememberSliderState(value = level)
        LaunchedEffect(level) { sliderState.value = level }
        val iconSpace = 46.dp
        val isIconOnTrack = level * SliderHeight.value > iconSpace.value
        Column(
            modifier =
                Modifier.shadow(6.dp, RoundedCornerShape(Space.S32))
                    .background(barColor(), RoundedCornerShape(Space.S32))
                    .padding(start = Space.S8, top = Space.S16, end = Space.S8, bottom = Space.S12),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Space.S8),
        ) {
            Text(
                text = stringResource(CoreR.string.percent, (level * 100).toInt()),
                color = MaterialTheme.colorScheme.onSurface,
                style = MaterialTheme.typography.labelLarge,
            )
            Box(contentAlignment = Alignment.BottomCenter) {
                val interactionSource = remember { MutableInteractionSource() }
                VerticalSlider(
                    state = sliderState,
                    onValueChange = {
                        sliderState.value = it
                        onLevelChange(it)
                    },
                    modifier =
                        Modifier.height(SliderHeight).semantics { contentDescription = label },
                    topToBottom = false,
                    interactionSource = interactionSource,
                    thumb = {
                        SliderDefaults.Thumb(
                            interactionSource = interactionSource,
                            thumbSize = DpSize(52.dp, 4.dp),
                        )
                    },
                    track = {
                        SliderDefaults.Track(
                            sliderState = it,
                            modifier = Modifier.width(40.dp),
                            trackCornerSize = 12.dp,
                            drawStopIndicator = null,
                        )
                    },
                )
                Icon(
                    painter = painterResource(icon),
                    contentDescription = null,
                    modifier =
                        Modifier.offset(
                                y =
                                    if (isIconOnTrack) -Space.S12
                                    else -(SliderHeight * level + Space.S16),
                            )
                            .size(Space.S24),
                    tint =
                        if (isIconOnTrack) MaterialTheme.colorScheme.onPrimary
                        else MaterialTheme.colorScheme.onSecondaryContainer,
                )
            }
        }
    }
}

private val SliderHeight = 168.dp

private class LastValue<T>(var value: T?)

@Composable
internal fun <T : Any> lastValue(value: T?): T? {
    val last = remember { LastValue<T>(null) }
    if (value != null) last.value = value
    return last.value
}

@Composable
internal fun PlayerMessages(message: PlayerMessage?, modifier: Modifier = Modifier) {
    val shown = lastValue(message)
    val effects = MaterialTheme.motionScheme.fastEffectsSpec<Float>()
    AnimatedVisibility(
        visible = message != null,
        modifier = modifier.semantics { liveRegion = LiveRegionMode.Polite },
        enter = fadeIn(effects),
        exit = fadeOut(effects),
    ) {
        shown?.let { MessagePill(it) }
    }
}

@Composable
private fun MessagePill(message: PlayerMessage) {
    Surface(
        modifier = Modifier.barEdge(),
        shape = CircleShape,
        color = barColor(),
        contentColor = MaterialTheme.colorScheme.onSurface,
        shadowElevation = 6.dp,
    ) {
        Row(
            modifier =
                Modifier.heightIn(min = 56.dp)
                    .padding(start = if (message.image == null) 20.dp else 6.dp, end = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(Space.S12),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            message.image?.let {
                Image(
                    bitmap = it.asImageBitmap(),
                    contentDescription = null,
                    modifier = Modifier.size(80.dp, 45.dp).clip(RoundedCornerShape(22.dp)),
                    contentScale = ContentScale.Crop,
                )
            }
            message.icon?.let {
                Icon(painter = painterResource(it), contentDescription = null)
            }
            Text(
                text = message.text,
                modifier = Modifier.widthIn(max = 320.dp),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}

@Composable
internal fun PlayerJumpFeedback(jump: PlayerJump?, modifier: Modifier = Modifier) {
    val shown = lastValue(jump) ?: return
    val effects = MaterialTheme.motionScheme.defaultEffectsSpec<Float>()
    Box(modifier = modifier.fillMaxSize()) {
        AnimatedVisibility(
            visible = jump != null,
            modifier =
                Modifier.align(
                        if (shown.isForward) AbsoluteAlignment.CenterRight
                        else AbsoluteAlignment.CenterLeft,
                    )
                    .fillMaxHeight()
                    .fillMaxWidth(0.4f),
            enter = fadeIn(effects),
            exit = fadeOut(effects),
        ) {
            Column(
                modifier =
                    Modifier.fillMaxSize().clipToBounds().drawBehind {
                        drawOval(
                            color = Color.White.copy(alpha = 0.16f),
                            topLeft =
                                Offset(
                                    if (shown.isForward) 0f else -size.width,
                                    -size.height * 0.2f,
                                ),
                            size = Size(size.width * 2, size.height * 1.4f),
                        )
                    },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Icon(
                    painter =
                        painterResource(
                            if (shown.isForward) CoreR.drawable.ic_fast_forward
                            else CoreR.drawable.ic_rewind,
                        ),
                    contentDescription = null,
                    modifier = Modifier.size(40.dp),
                    tint = Color.White,
                )
                Text(
                    text =
                        stringResource(
                            if (shown.isForward) CoreR.string.player_jumped_forward
                            else CoreR.string.player_jumped_back,
                            shown.seconds,
                        ),
                    color = Color.White,
                    style =
                        MaterialTheme.typography.headlineSmallEmphasized.copy(
                            shadow = Shadow(Color.Black.copy(alpha = 0.6f), blurRadius = 8f),
                        ),
                )
            }
        }
    }
}

@Composable
internal fun SkipButton(
    label: String,
    progress: () -> Float,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val fill = MaterialTheme.colorScheme.primaryContainer
    Surface(
        onClick = onClick,
        modifier = modifier.barEdge(),
        shape = CircleShape,
        color = barColor(),
        contentColor = MaterialTheme.colorScheme.onSurface,
        shadowElevation = 6.dp,
    ) {
        Row(
            modifier =
                Modifier.drawBehind {
                        drawRect(fill, size = Size(size.width * progress(), size.height))
                    }
                    .heightIn(min = 48.dp)
                    .padding(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(Space.S8),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(text = label, style = MaterialTheme.typography.labelLarge)
            Icon(
                painter = painterResource(CoreR.drawable.ic_skip_forward),
                contentDescription = null,
            )
        }
    }
}

internal val NextCardWidth = 376.dp

@Composable
internal fun NextEpisodeCard(
    item: PlayerItem,
    onPlay: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val artwork = rememberArtworkColor(item.itemId)
    val surface = MaterialTheme.colorScheme.surfaceContainerLow
    val shape = MaterialTheme.shapes.small
    Surface(
        modifier = modifier.width(NextCardWidth),
        shape = RoundedCornerShape(Space.S24),
        color = surface,
        contentColor = MaterialTheme.colorScheme.onSurface,
        shadowElevation = 6.dp,
    ) {
        Row(
            modifier = Modifier.padding(Space.S12),
            horizontalArrangement = Arrangement.spacedBy(Space.S16),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AsyncImage(
                model = context.localImage(item.image),
                contentDescription = null,
                modifier =
                    Modifier.size(128.dp, 72.dp)
                        .posterStack(artwork.value, surface)
                        .clip(shape)
                        .background(MaterialTheme.colorScheme.surfaceContainerHighest),
                onSuccess = rememberArtworkColorReader { artwork.value = it },
                contentScale = ContentScale.Crop,
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text =
                        stringResource(CoreR.string.player_up_next, item.episodeCode().orEmpty()),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    style = MaterialTheme.typography.bodySmall,
                )
                Text(
                    text = item.name,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
                FlowRow(modifier = Modifier.padding(top = Space.S4)) {
                    Button(
                        onClick = onPlay,
                        shapes = ButtonDefaults.shapes(),
                        contentPadding = PaddingValues(horizontal = Space.S12),
                    ) {
                        Icon(
                            painter = painterResource(CoreR.drawable.ic_play_filled),
                            contentDescription = null,
                            modifier = Modifier.size(ButtonDefaults.IconSize),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(CoreR.string.play))
                    }
                    TextButton(
                        onClick = onDismiss,
                        shapes = ButtonDefaults.shapes(),
                        contentPadding = PaddingValues(horizontal = Space.S8),
                    ) {
                        Text(stringResource(CoreR.string.player_watch_credits), maxLines = 1)
                    }
                }
            }
        }
    }
}
