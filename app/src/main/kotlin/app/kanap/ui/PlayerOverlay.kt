package app.kanap.ui

import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.SheetValue
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalSlider
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.material3.rememberSliderState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.media3.common.C
import androidx.media3.common.Player
import androidx.media3.common.Tracks
import app.kanap.core.R as CoreR
import app.kanap.playback.getTrackNames
import app.kit.theme.Space
import app.kit.ui.Choice
import app.kit.ui.ChoiceButtons

class PlayerOverlayState {
    var volume by mutableFloatStateOf(0f)
    var brightness by mutableFloatStateOf(0f)
    var isVolumeVisible by mutableStateOf(false)
    var isBrightnessVisible by mutableStateOf(false)
}

data class PlayerOptionsState(
    val speed: Float = 1f,
    val audioTracks: List<String> = emptyList(),
    val selectedAudio: Int = -1,
    val subtitles: List<String> = emptyList(),
    val selectedSubtitle: Int = -1,
)

@Composable
fun rememberPlayerOptionsState(player: Player): PlayerOptionsState {
    var state by remember(player) { mutableStateOf(player.optionsState()) }
    DisposableEffect(player) {
        val listener =
            object : Player.Listener {
                override fun onEvents(player: Player, events: Player.Events) {
                    state = player.optionsState()
                }
            }
        player.addListener(listener)
        onDispose { player.removeListener(listener) }
    }
    return state
}

private fun Player.optionsState(): PlayerOptionsState {
    val audio = supportedTracks(C.TRACK_TYPE_AUDIO)
    val subtitles = supportedTracks(C.TRACK_TYPE_TEXT)
    return PlayerOptionsState(
        speed = playbackParameters.speed,
        audioTracks = audio.getTrackNames().toList(),
        selectedAudio = audio.indexOfFirst { it.isSelected },
        subtitles = subtitles.getTrackNames().toList(),
        selectedSubtitle = subtitles.indexOfFirst { it.isSelected },
    )
}

private fun Player.supportedTracks(type: @C.TrackType Int): List<Tracks.Group> =
    currentTracks.groups.filter { it.type == type && it.isSupported }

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
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Space.S8),
        ) {
            Text(
                text = stringResource(CoreR.string.percent, (level * 100).toInt()),
                color = Color.White,
                style = MaterialTheme.typography.titleMediumEmphasized,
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlayerOptionsSheet(
    state: PlayerOptionsState,
    onSpeedSelect: (Float) -> Unit,
    onAudioSelect: (Int) -> Unit,
    onSubtitleSelect: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState =
            rememberBottomSheetState(
                initialValue = SheetValue.Hidden,
                enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
            ),
    ) {
        PlayerOptions(
            state = state,
            onSpeedSelect = onSpeedSelect,
            onAudioSelect = onAudioSelect,
            onSubtitleSelect = onSubtitleSelect,
            modifier = Modifier.verticalScroll(rememberScrollState()),
        )
    }
}

@Composable
internal fun PlayerOptions(
    state: PlayerOptionsState,
    onSpeedSelect: (Float) -> Unit,
    onAudioSelect: (Int) -> Unit,
    onSubtitleSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.padding(start = Space.S24, end = Space.S24, bottom = Space.S24),
        verticalArrangement = Arrangement.spacedBy(Space.S16),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(Space.S8)) {
            OptionsHeader(stringResource(CoreR.string.player_speed))
            ChoiceButtons(
                choices =
                    PlaybackSpeeds.map {
                        val text = "%s×".format(speedFormat.format(it))
                        Choice(label = text)
                    },
                selected = PlaybackSpeeds.indexOf(state.speed),
                onSelect = { onSpeedSelect(PlaybackSpeeds[it]) },
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(Space.S16)) {
            TrackList(
                title = stringResource(CoreR.string.audio),
                tracks = state.audioTracks,
                selected = state.selectedAudio,
                onSelect = onAudioSelect,
                modifier = Modifier.weight(1f),
            )
            TrackList(
                title = stringResource(CoreR.string.subtitles),
                tracks = state.subtitles,
                selected = state.selectedSubtitle,
                onSelect = onSubtitleSelect,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun OptionsHeader(title: String) {
    Text(
        text = title,
        modifier = Modifier.semantics { heading() },
        style = MaterialTheme.typography.titleSmallEmphasized,
    )
}

@Composable
private fun TrackList(
    title: String,
    tracks: List<String>,
    selected: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val names = listOf(stringResource(CoreR.string.none)) + tracks
    Column(modifier = modifier) {
        OptionsHeader(title)
        Column(
            modifier = Modifier.padding(top = Space.S8).selectableGroup(),
            verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap),
        ) {
            names.forEachIndexed { index, name ->
                val isSelected = index == selected + 1
                SegmentedListItem(
                    selected = isSelected,
                    onClick = { onSelect(index - 1) },
                    shapes = ListItemDefaults.segmentedShapes(index = index, count = names.size),
                    trailingContent =
                        if (isSelected) {
                            {
                                Icon(
                                    painter = painterResource(CoreR.drawable.ic_check),
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        } else {
                            null
                        },
                    colors =
                        ListItemDefaults.segmentedColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        ),
                ) {
                    Text(text = name)
                }
            }
        }
    }
}

private val PlaybackSpeeds = listOf(0.5f, 0.75f, 1f, 1.25f, 1.5f, 1.75f, 2f)
private val speedFormat = java.text.DecimalFormat("0.##")
