package app.kanap.ui.components

import android.animation.ValueAnimator
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import kotlin.math.floor

internal val DeckMaxWidth = 600.dp
internal val DeckCorner = 20.dp
private val DeckHeight = 192.dp
private val DeckPeek = 20.dp
private const val DECK_LAYERS = 2

/**
 * A pager that keeps the next pages behind the current one. Only the front card takes taps, and the
 * layers behind it are decoration.
 */
@Composable
internal fun <T> HeroDeck(
    items: List<T>,
    state: PagerState,
    itemsPadding: PaddingValues,
    modifier: Modifier = Modifier,
    card: @Composable (item: T, front: Boolean, offset: () -> Float) -> Unit,
) {
    val layoutDirection = LocalLayoutDirection.current
    val rtl = layoutDirection == LayoutDirection.Rtl
    val shape = RoundedCornerShape(DeckCorner)
    HorizontalPager(
        state = state,
        modifier = modifier.fillMaxWidth(),
        contentPadding =
            PaddingValues(
                start = itemsPadding.calculateStartPadding(layoutDirection),
                end = itemsPadding.calculateEndPadding(layoutDirection) + DeckPeek * DECK_LAYERS,
            ),
        beyondViewportPageCount = DECK_LAYERS,
    ) { page ->
        val offset = { page - state.currentPage - state.currentPageOffsetFraction }
        val front = page == state.currentPage
        Box(
            modifier =
                Modifier.zIndex(-page.toFloat())
                    .fillMaxWidth()
                    .height(DeckHeight)
                    .graphicsLayer {
                        val distance = offset()
                        val side = if (rtl) -1f else 1f
                        if (distance > 0f) {
                            val scale = 1f - 0.1f * distance
                            transformOrigin = TransformOrigin(if (rtl) 0f else 1f, 0.5f)
                            scaleX = scale
                            scaleY = scale
                            translationX = side * distance * (DeckPeek.toPx() - size.width)
                            alpha = ((DECK_LAYERS + 0.5f - distance) * 2f).coerceIn(0f, 1f)
                        } else if (ValueAnimator.areAnimatorsEnabled()) {
                            rotationZ = side * distance * 5f
                        }
                        this.shape = shape
                        clip = true
                        shadowElevation = 3.dp.toPx()
                    }
                    .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                    .drawWithContent {
                        drawContent()
                        drawRect(
                            Color.Black,
                            alpha = (offset() * 0.24f).coerceIn(0f, 0.6f),
                        )
                    }
                    .then(if (front) Modifier else Modifier.clearAndSetSemantics {}),
        ) {
            card(items[page], front, offset)
        }
    }
}

internal fun PagerState.blend(count: Int, color: (Int) -> Color?): Color? {
    if (count == 0) return null
    val position = (currentPage + currentPageOffsetFraction).coerceIn(0f, count - 1f)
    val from = floor(position).toInt()
    val to = (from + 1).coerceAtMost(count - 1)
    val start = color(from)
    val end = color(to)
    return if (start != null && end != null) lerp(start, end, position - from) else start ?: end
}
