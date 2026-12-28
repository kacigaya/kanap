package app.kanap.ui.components

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.material3.FloatingToolbarDefaults
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.kit.theme.Space

/**
 * Based on [GridCells.Adaptive] with the added [minColumns] variable. [minColumns] takes precedence
 * over [minSize].
 */
data class GridCellsAdaptiveWithMinColumns(private val minSize: Dp, private val minColumns: Int) :
    GridCells {
    init {
        require(minSize > 0.dp) { "Provided min size $minSize should be larger than zero." }
        require(minColumns > 0) { "Provided min columns $minColumns should be larger than zero." }
    }

    override fun Density.calculateCrossAxisCellSizes(availableSize: Int, spacing: Int): List<Int> {
        val count = maxOf((availableSize + spacing) / (minSize.roundToPx() + spacing), minColumns)
        val sizeWithoutSpacing = availableSize - spacing * (count - 1)
        val slotSize = sizeWithoutSpacing / count
        val remainingPixels = sizeWithoutSpacing % count
        return List(count) { slotSize + if (it < remainingPixels) 1 else 0 }
    }
}

val LocalBarSpace = compositionLocalOf { 0.dp }

val LocalNavigationRail = compositionLocalOf { false }

val LocalSnackbar = staticCompositionLocalOf { SnackbarHostState() }

val LocalOfflineMode = compositionLocalOf<Boolean> { error("Offline mode not defined") }

fun Modifier.parallaxLayoutModifier(scroll: () -> Int, rate: Int) =
    layout { measurable, constraints ->
        val height = constraints.maxHeight
        val shift = scroll().coerceAtMost(height) / rate
        val placeable = measurable.measure(constraints.copy(maxHeight = height - shift))
        layout(placeable.width, height) { placeable.place(0, shift) }
    }

data class SafePadding(val start: Dp, val top: Dp, val end: Dp, val bottom: Dp) {
    val sides: PaddingValues
        get() = PaddingValues(start = start + Space.S24, end = end + Space.S24)
}

@Composable
fun rememberSafePadding(): SafePadding {
    val layoutDirection = LocalLayoutDirection.current
    val insets = WindowInsets.safeDrawing.asPaddingValues()
    return SafePadding(
        start =
            if (LocalNavigationRail.current) 0.dp else insets.calculateLeftPadding(layoutDirection),
        top = insets.calculateTopPadding(),
        end = insets.calculateRightPadding(layoutDirection),
        bottom = insets.calculateBottomPadding(),
    )
}

@Composable
internal fun floatingNavBarSpace(): Dp =
    FloatingToolbarDefaults.ContainerSize +
        FloatingToolbarDefaults.ScreenOffset +
        WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
