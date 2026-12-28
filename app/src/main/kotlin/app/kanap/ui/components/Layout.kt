package app.kanap.ui.components

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.material3.FloatingToolbarDefaults
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Based on [GridCells.Adaptive] with the added [minColumns] variable. [minColumns] takes precedence
 * over [minSize].
 */
class GridCellsAdaptiveWithMinColumns(private val minSize: Dp, private val minColumns: Int) :
    GridCells {
    init {
        require(minSize > 0.dp) { "Provided min size $minSize should be larger than zero." }
        require(minColumns > 0) { "Provided min columns $minColumns should be larger than zero." }
    }

    override fun Density.calculateCrossAxisCellSizes(availableSize: Int, spacing: Int): List<Int> {
        val count = maxOf((availableSize + spacing) / (minSize.roundToPx() + spacing), minColumns)
        return calculateCellsCrossAxisSizeImpl(availableSize, count, spacing)
    }

    private fun calculateCellsCrossAxisSizeImpl(
        gridSize: Int,
        slotCount: Int,
        spacing: Int,
    ): List<Int> {
        val gridSizeWithoutSpacing = gridSize - spacing * (slotCount - 1)
        val slotSize = gridSizeWithoutSpacing / slotCount
        val remainingPixels = gridSizeWithoutSpacing % slotCount
        return List(slotCount) { slotSize + if (it < remainingPixels) 1 else 0 }
    }

    override fun hashCode(): Int {
        return minSize.hashCode()
    }

    override fun equals(other: Any?): Boolean {
        return other is GridCellsAdaptiveWithMinColumns &&
            minSize == other.minSize &&
            minColumns == other.minColumns
    }
}

val LocalBarSpace = compositionLocalOf { 0.dp }

val LocalNavigationRail = compositionLocalOf { false }

val LocalSnackbar = staticCompositionLocalOf { SnackbarHostState() }

val LocalOfflineMode = compositionLocalOf<Boolean> { error("Offline mode not defined") }

@Composable
operator fun PaddingValues.plus(other: PaddingValues): PaddingValues {
    val layoutDirection = LocalLayoutDirection.current
    return PaddingValues(
        start =
            this.calculateStartPadding(layoutDirection) +
                other.calculateStartPadding(layoutDirection),
        top = this.calculateTopPadding() + other.calculateTopPadding(),
        end =
            this.calculateEndPadding(layoutDirection) + other.calculateEndPadding(layoutDirection),
        bottom = this.calculateBottomPadding() + other.calculateBottomPadding(),
    )
}

fun Modifier.parallaxLayoutModifier(scroll: () -> Int, rate: Int) =
    layout { measurable, constraints ->
        val placeable = measurable.measure(constraints)
        layout(placeable.width, placeable.height) { placeable.place(0, scroll() / rate) }
    }

data class SafePadding(val start: Dp, val top: Dp, val end: Dp, val bottom: Dp)

@Composable
fun rememberSafePadding(): SafePadding {
    val density = LocalDensity.current
    val layoutDirection = LocalLayoutDirection.current

    val safePaddingStart =
        if (LocalNavigationRail.current) 0.dp
        else with(density) { WindowInsets.safeDrawing.getLeft(this, layoutDirection).toDp() }

    val safePaddingTop = with(density) { WindowInsets.safeDrawing.getTop(this).toDp() }
    val safePaddingEnd =
        with(density) { WindowInsets.safeDrawing.getRight(this, layoutDirection).toDp() }
    val safePaddingBottom = with(density) { WindowInsets.safeDrawing.getBottom(this).toDp() }

    return SafePadding(
        start = safePaddingStart,
        top = safePaddingTop,
        end = safePaddingEnd,
        bottom = safePaddingBottom,
    )
}

@Composable
internal fun floatingNavBarSpace(): Dp =
    FloatingToolbarDefaults.ContainerSize +
        FloatingToolbarDefaults.ScreenOffset +
        WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
