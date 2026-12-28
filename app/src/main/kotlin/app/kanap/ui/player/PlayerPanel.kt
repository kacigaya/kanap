package app.kanap.ui.player

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.SheetValue
import androidx.compose.material3.ShortNavigationBar
import androidx.compose.material3.ShortNavigationBarItem
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.material3.rememberSliderState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import app.kanap.core.R as CoreR
import app.kanap.ui.components.IconAction
import app.kanap.ui.components.SectionHeader
import app.kit.theme.Space

internal class PlayerPanelActions(
    val onPanelChange: (PlayerPanel) -> Unit,
    val onChapterSelect: (Long) -> Unit,
    val onSpeedSelect: (Float) -> Unit,
    val onAudioSelect: (Int) -> Unit,
    val onSubtitleSelect: (Int) -> Unit,
    val onClose: () -> Unit,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun BoxScope.PlayerPanelHost(
    panel: PlayerPanel?,
    pane: PlayerPane?,
    content: @Composable (panel: PlayerPanel, isPane: Boolean) -> Unit,
    onClose: () -> Unit,
) {
    if (pane == null) {
        if (panel == null) return
        ModalBottomSheet(
            onDismissRequest = onClose,
            sheetState =
                rememberBottomSheetState(
                    initialValue = SheetValue.Hidden,
                    enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
                ),
        ) {
            content(panel, false)
        }
        return
    }
    BackHandler(enabled = panel != null, onBack = onClose)
    val shown = lastValue(panel)
    val spatial = MaterialTheme.motionScheme.defaultSpatialSpec<IntOffset>()
    AnimatedVisibility(
        visible = panel != null,
        modifier = Modifier.align(AbsoluteAlignment.CenterRight),
        enter = slideInHorizontally(spatial) { it },
        exit = slideOutHorizontally(spatial) { it },
    ) {
        Surface(
            modifier =
                Modifier.windowInsetsPadding(
                        WindowInsets.displayCutout
                            .union(WindowInsets(12.dp, 12.dp, 12.dp, 12.dp))
                            .only(WindowInsetsSides.Right + WindowInsetsSides.Vertical),
                    )
                    .width(PlayerPanelWidth)
                    .fillMaxHeight()
                    .pointerInput(Unit) { detectTapGestures {} },
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
        ) {
            shown?.let { content(it, true) }
        }
    }
}

@Composable
internal fun PlayerPanelContent(
    panel: PlayerPanel,
    options: PlayerOptionsState,
    controls: PlayerControlsState,
    actions: PlayerPanelActions,
    isPane: Boolean,
) {
    Column {
        SectionHeader(
            title = stringResource(panel.title),
            modifier = Modifier.padding(start = Space.S16, top = Space.S8, end = Space.S8),
            trailing = {
                IconAction(
                    icon = CoreR.drawable.ic_x,
                    label = stringResource(CoreR.string.close),
                    onClick = actions.onClose,
                )
            },
        )
        val body = Modifier.weight(1f, fill = isPane).padding(horizontal = Space.S16)
        if (panel == PlayerPanel.CHAPTERS) {
            ChapterList(controls, actions.onChapterSelect, body)
        } else {
            Column(
                modifier = body.verticalScroll(rememberScrollState()).padding(vertical = Space.S8),
                verticalArrangement =
                    if (panel == PlayerPanel.SPEED) Arrangement.Center else Arrangement.Top,
            ) {
                when (panel) {
                    PlayerPanel.AUDIO ->
                        TrackList(options.audioTracks, options.selectedAudio, actions.onAudioSelect)
                    PlayerPanel.SUBTITLES ->
                        TrackList(
                            options.subtitles,
                            options.selectedSubtitle,
                            actions.onSubtitleSelect,
                        )
                    else ->
                        SpeedControl(
                            speed = options.speed,
                            remaining = controls.duration - controls.position,
                            onSelect = actions.onSpeedSelect,
                        )
                }
            }
        }
        PanelTabs(controls.panels, panel, actions.onPanelChange)
    }
}

internal val PlayerControlsState.panels: List<PlayerPanel>
    get() = PlayerPanel.entries.filter { it != PlayerPanel.CHAPTERS || chapters.isNotEmpty() }

private const val LARGE_TEXT = 1.3f

@Composable
private fun PanelTabs(
    panels: List<PlayerPanel>,
    selected: PlayerPanel,
    onSelect: (PlayerPanel) -> Unit,
) {
    val description = stringResource(CoreR.string.player_options)
    val showLabels = LocalDensity.current.fontScale < LARGE_TEXT
    ShortNavigationBar(
        modifier =
            Modifier.padding(start = Space.S8, end = Space.S8, bottom = Space.S8).semantics {
                contentDescription = description
            },
        containerColor = Color.Transparent,
        windowInsets = WindowInsets(0),
    ) {
        panels.forEach { panel ->
            val title = stringResource(panel.title)
            val isSelected = panel == selected
            val label: @Composable () -> Unit = {
                Text(
                    text = title,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    fontWeight = if (isSelected) FontWeight.Bold else null,
                )
            }
            ShortNavigationBarItem(
                selected = isSelected,
                onClick = { onSelect(panel) },
                icon = { Icon(painterResource(panel.icon), title.takeUnless { showLabels }) },
                label = if (showLabels) label else null,
            )
        }
    }
}

@Composable
private fun ChapterList(
    controls: PlayerControlsState,
    onSelect: (Long) -> Unit,
    modifier: Modifier,
) {
    val chapters = controls.chapters
    val current = chapters.indexOfLast { it.startPosition <= controls.position }
    val listState =
        rememberLazyListState(initialFirstVisibleItemIndex = (current - 1).coerceAtLeast(0))
    LazyColumn(
        modifier = modifier,
        state = listState,
        contentPadding = PaddingValues(bottom = Space.S16),
    ) {
        itemsIndexed(chapters) { index, chapter ->
            val isCurrent = index == current
            Row(
                modifier =
                    Modifier.fillMaxWidth()
                        .clip(MaterialTheme.shapes.large)
                        .background(
                            if (isCurrent) MaterialTheme.colorScheme.secondaryContainer
                            else Color.Transparent,
                        )
                        .selectable(selected = isCurrent) { onSelect(chapter.startPosition) }
                        .heightIn(min = 56.dp)
                        .padding(Space.S8),
                horizontalArrangement = Arrangement.spacedBy(Space.S12),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Thumbnail(
                    image = controls.trickplay?.imageAt(chapter.startPosition),
                    modifier = Modifier.size(96.dp, 54.dp).clip(MaterialTheme.shapes.small),
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = chapterTitle(chapters, index),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = if (isCurrent) FontWeight.Bold else null,
                    )
                    Text(
                        text = playerTime(chapter.startPosition, controls.duration),
                        color =
                            if (isCurrent) MaterialTheme.colorScheme.onSecondaryContainer
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
        }
    }
}

private val PlaybackSpeeds = listOf(0.5f, 0.75f, 1f, 1.25f, 1.5f, 1.75f, 2f)
private const val SPEED_STEP = 0.25f
private val SpeedThumb = DpSize(4.dp, 52.dp)

@Composable
private fun SpeedControl(speed: Float, remaining: Long, onSelect: (Float) -> Unit) {
    val value = speedText(speed)

    @Composable
    fun StepButton(faster: Boolean) {
        val icon = if (faster) CoreR.drawable.ic_plus else CoreR.drawable.ic_minus
        val label =
            if (faster) CoreR.string.player_speed_faster else CoreR.string.player_speed_slower
        FilledTonalIconButton(
            onClick = { onSelect(if (faster) speed + SPEED_STEP else speed - SPEED_STEP) },
            shapes = IconButtonDefaults.shapes(),
            modifier = Modifier.size(48.dp).semantics { stateDescription = value },
            enabled = if (faster) speed < PlaybackSpeeds.last() else speed > PlaybackSpeeds.first(),
            colors =
                IconButtonDefaults.filledTonalIconButtonColors(
                    MaterialTheme.colorScheme.surfaceContainerHigh,
                ),
        ) {
            Icon(painterResource(icon), stringResource(label))
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(Space.S24)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            StepButton(faster = false)
            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                val style = MaterialTheme.typography.displayMediumEmphasized
                Text(
                    text = value,
                    autoSize = TextAutoSize.StepBased(maxFontSize = style.fontSize),
                    maxLines = 1,
                    style = style,
                )
                if (remaining > 0) {
                    val left = (remaining / speed).toLong()
                    Text(
                        text = stringResource(CoreR.string.player_ends_in, playerTime(left, left)),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
            StepButton(faster = true)
        }
        SpeedSlider(speed, onSelect)
    }
}

@Composable
private fun SpeedSlider(speed: Float, onSelect: (Float) -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val interactionSource = remember { MutableInteractionSource() }
    val state =
        rememberSliderState(
            value = speed,
            steps = PlaybackSpeeds.size - 2,
            trackRange = PlaybackSpeeds.first()..PlaybackSpeeds.last(),
        )
    LaunchedEffect(speed) { state.value = speed }
    val labelStep = if (LocalDensity.current.fontScale >= LARGE_TEXT) 2 else 1
    Column(verticalArrangement = Arrangement.spacedBy(Space.S8)) {
        Slider(
            state = state,
            onValueChange = {
                state.value = it
                onSelect(state.value)
            },
            modifier = Modifier.speedSemantics(speedText(speed)),
            interactionSource = interactionSource,
            thumb = {
                SliderDefaults.Thumb(interactionSource = interactionSource, thumbSize = SpeedThumb)
            },
            track = { PlayerSliderTrack(it, Modifier.height(40.dp)) },
        )
        Row(
            modifier = Modifier.fillMaxWidth().clearAndSetSemantics {},
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            for (index in PlaybackSpeeds.indices step labelStep) {
                val value = PlaybackSpeeds[index]
                val isSelected = value == speed
                Text(
                    text = speedFormat.format(value),
                    modifier =
                        Modifier.width(PlayerTrackCorner * 2 + SpeedThumb.width)
                            .wrapContentWidth(unbounded = true),
                    color = if (isSelected) scheme.onSurface else scheme.onSurfaceVariant,
                    fontWeight = if (isSelected) FontWeight.Bold else null,
                    style = MaterialTheme.typography.labelMedium,
                )
            }
        }
    }
}

@Composable
private fun TrackList(tracks: List<String>, selected: Int, onSelect: (Int) -> Unit) {
    val names = listOf(stringResource(CoreR.string.none)) + tracks
    Column(
        modifier = Modifier.selectableGroup(),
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

@Composable
internal fun Modifier.speedSemantics(text: String): Modifier {
    val label = stringResource(CoreR.string.player_speed)
    return semantics {
        contentDescription = label
        stateDescription = text
    }
}

private val speedFormat = java.text.DecimalFormat("0.##")

internal fun speedText(speed: Float): String = "${speedFormat.format(speed)}×"
