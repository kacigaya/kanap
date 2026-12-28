package app.kanap.ui.player

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import app.kanap.core.R as CoreR
import app.kanap.ui.components.SectionHeader
import app.kanap.ui.components.Segment
import app.kanap.ui.components.SegmentedChoice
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
    content: @Composable (PlayerPanel, Modifier) -> Unit,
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
            content(panel, Modifier)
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
            contentColor = MaterialTheme.colorScheme.onSurface,
        ) {
            shown?.let { content(it, Modifier.fillMaxHeight()) }
        }
    }
}

@Composable
internal fun PlayerPanelContent(
    panel: PlayerPanel,
    options: PlayerOptionsState,
    controls: PlayerControlsState,
    actions: PlayerPanelActions,
    modifier: Modifier = Modifier,
) {
    val panels =
        PlayerPanel.entries.filter {
            it != PlayerPanel.CHAPTERS || controls.chapters.isNotEmpty()
        }
    Column(modifier = modifier.padding(horizontal = Space.S16)) {
        Row(
            modifier = Modifier.padding(top = Space.S8),
            horizontalArrangement = Arrangement.spacedBy(Space.S4),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SegmentedChoice(
                options = panels.map { Segment(stringResource(it.title), it.icon) },
                selected = panels.indexOf(panel),
                onSelect = { actions.onPanelChange(panels[it]) },
                description = stringResource(CoreR.string.player_options),
                modifier = Modifier.weight(1f),
                iconsOnly = true,
            )
            IconButton(onClick = actions.onClose, shapes = IconButtonDefaults.shapes()) {
                Icon(
                    painter = painterResource(CoreR.drawable.ic_x),
                    contentDescription = stringResource(CoreR.string.close),
                )
            }
        }
        SectionHeader(title = stringResource(panel.title))
        if (panel == PlayerPanel.CHAPTERS) {
            ChapterList(controls, actions.onChapterSelect)
            return@Column
        }
        Column(
            modifier = Modifier.verticalScroll(rememberScrollState()).padding(bottom = Space.S16),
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
                else -> SpeedGrid(options.speed, actions.onSpeedSelect)
            }
        }
    }
}

@Composable
private fun ChapterList(controls: PlayerControlsState, onSelect: (Long) -> Unit) {
    val chapters = controls.chapters
    val current = chapters.indexOfLast { it.startPosition <= controls.position }
    val listState =
        rememberLazyListState(initialFirstVisibleItemIndex = (current - 1).coerceAtLeast(0))
    LazyColumn(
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
                controls.trickplay?.imageAt(chapter.startPosition)?.let {
                    Image(
                        bitmap = it.asImageBitmap(),
                        contentDescription = null,
                        modifier = Modifier.size(96.dp, 54.dp).clip(MaterialTheme.shapes.small),
                        contentScale = ContentScale.Crop,
                    )
                }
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

private const val SPEED_COLUMNS = 4

@Composable
private fun SpeedGrid(speed: Float, onSelect: (Float) -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Column(
        modifier = Modifier.selectableGroup(),
        verticalArrangement = Arrangement.spacedBy(Space.S4),
    ) {
        PlaybackSpeeds.chunked(SPEED_COLUMNS).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(Space.S4)) {
                row.forEach { value ->
                    ToggleButton(
                        checked = value == speed,
                        onCheckedChange = { onSelect(value) },
                        modifier =
                            Modifier.weight(1f).heightIn(min = 48.dp).semantics {
                                role = Role.RadioButton
                                selected = value == speed
                            },
                        shapes =
                            ButtonGroupDefaults.connectedMiddleButtonShapes(
                                shape = MaterialTheme.shapes.small,
                            ),
                        colors =
                            ToggleButtonDefaults.colors(
                                containerColor = scheme.surfaceContainerHigh,
                                contentColor = scheme.onSurfaceVariant,
                                checkedContainerColor = scheme.primaryContainer,
                                checkedContentColor = scheme.onPrimaryContainer,
                            ),
                        contentPadding = PaddingValues(horizontal = Space.S4),
                    ) {
                        Text(text = speedText(value), maxLines = 1)
                    }
                }
                repeat(SPEED_COLUMNS - row.size) { Spacer(Modifier.weight(1f)) }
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

private val PlaybackSpeeds = listOf(0.5f, 0.75f, 1f, 1.25f, 1.5f, 1.75f, 2f)
private val speedFormat = java.text.DecimalFormat("0.##")

internal fun speedText(speed: Float): String = "${speedFormat.format(speed)}×"
