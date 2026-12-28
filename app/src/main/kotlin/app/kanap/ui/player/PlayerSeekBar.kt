package app.kanap.ui.player

import android.graphics.Bitmap
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.rememberSliderState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.kanap.core.R as CoreR
import app.kanap.data.model.KanapChapter
import app.kanap.playback.Trickplay
import app.kanap.ui.navigation.barColor
import app.kanap.ui.navigation.barEdge
import app.kit.theme.Space
import kotlin.time.Duration.Companion.milliseconds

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
            modifier = Modifier.height(TimeRowHeight).padding(horizontal = Space.S4),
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
            state.panels.forEach { panel ->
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
    val text = speedText(speed)
    TextButton(
        onClick = onClick,
        shapes = ButtonDefaults.shapes(),
        modifier = Modifier.heightIn(min = 48.dp).speedSemantics(text),
        enabled = enabled,
        colors = ButtonDefaults.textButtonColors(contentColor = LocalContentColor.current),
        contentPadding = PaddingValues(horizontal = Space.S12),
    ) {
        Text(text = text, modifier = Modifier.clearAndSetSemantics {})
    }
}

@Composable
internal fun PlayerSeekBar(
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
                modifier = Modifier.fillMaxWidth().heightIn(min = TimeRowHeight),
                horizontalArrangement = Arrangement.spacedBy(Space.S16),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text =
                        buildAnnotatedString {
                            append(time)
                            if (!showTools) return@buildAnnotatedString
                            withStyle(SpanStyle(fontWeight = FontWeight.Medium)) {
                                append(" / $total")
                                chapter?.let { append(" · $it") }
                            }
                        },
                    modifier = Modifier.weight(1f),
                    autoSize =
                        if (showTools) null
                        else
                            TextAutoSize.StepBased(
                                minFontSize = 8.sp,
                                maxFontSize = MaterialTheme.typography.labelLarge.fontSize,
                            ),
                    maxLines = 1,
                    overflow = if (showTools) TextOverflow.Ellipsis else TextOverflow.Clip,
                    style = MaterialTheme.typography.labelLarge,
                )
                if (showTools) {
                    PlayerTools(state = state, onAction = onAction)
                } else {
                    Spacer(Modifier.width(PaneButtonsWidth - Space.S16))
                    Text(
                        text = total,
                        modifier = Modifier.weight(1f),
                        autoSize =
                            TextAutoSize.StepBased(
                                minFontSize = 8.sp,
                                maxFontSize = MaterialTheme.typography.labelLarge.fontSize,
                            ),
                        textAlign = TextAlign.End,
                        maxLines = 1,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Medium,
                    )
                }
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
                onAction(PlayerControlsAction.Seek((sliderState.value * state.duration).toLong()))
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
                Thumbnail(image, Modifier.fillMaxWidth().height(108.dp))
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

@Composable
internal fun Thumbnail(image: Bitmap?, modifier: Modifier) {
    if (image == null) return
    Image(
        bitmap = image.asImageBitmap(),
        contentDescription = null,
        modifier = modifier,
        contentScale = ContentScale.Crop,
    )
}

internal fun Trickplay.imageAt(position: Long): Bitmap? =
    images.getOrNull((position / interval).toInt())

@Composable
internal fun chapterTitle(chapters: List<KanapChapter>, index: Int): String =
    chapters[index].name?.ifBlank { null } ?: stringResource(CoreR.string.player_chapter, index + 1)

@Composable
private fun chapterName(chapters: List<KanapChapter>, position: Long): String? {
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
