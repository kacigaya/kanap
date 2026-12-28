package app.kanap.ui.theme

import android.graphics.Bitmap
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.dp
import androidx.core.graphics.scale
import coil3.compose.AsyncImagePainter
import coil3.toBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val SAMPLE_SIZE = 16
private const val HUE_BINS = 12
private const val MIN_CHROMA = 6f

/**
 * Returns the average color of the most colorful hue in [pixels] (ARGB), or null if the picture is
 * close to gray.
 */
internal fun artworkColor(pixels: IntArray): Int? {
    val weights = FloatArray(HUE_BINS)
    val sums = Array(HUE_BINS) { FloatArray(3) }
    for (pixel in pixels) {
        val red = (pixel shr 16 and 0xFF) / 255f
        val green = (pixel shr 8 and 0xFF) / 255f
        val blue = (pixel and 0xFF) / 255f
        val high = maxOf(red, green, blue)
        val chroma = high - minOf(red, green, blue)
        if (chroma == 0f) continue
        val hue =
            when (high) {
                red -> ((green - blue) / chroma + 6f) % 6f
                green -> (blue - red) / chroma + 2f
                else -> (red - green) / chroma + 4f
            }
        val bin = (hue / 6f * HUE_BINS).toInt().coerceIn(0, HUE_BINS - 1)
        weights[bin] += chroma
        sums[bin][0] += red * chroma
        sums[bin][1] += green * chroma
        sums[bin][2] += blue * chroma
    }
    val best = weights.indices.maxBy { weights[it] }
    if (weights[best] < MIN_CHROMA * pixels.size / (SAMPLE_SIZE * SAMPLE_SIZE)) return null
    val (red, green, blue) = sums[best].map { (it / weights[best] * 255f).toInt() }
    return 0xFF shl 24 or (red shl 16) or (green shl 8) or blue
}

private suspend fun Bitmap.artworkColor(): Color? =
    withContext(Dispatchers.Default) {
        val readable =
            if (config == Bitmap.Config.HARDWARE) copy(Bitmap.Config.ARGB_8888, false)
            else this@artworkColor
        val pixels = IntArray(SAMPLE_SIZE * SAMPLE_SIZE)
        readable
            ?.scale(SAMPLE_SIZE, SAMPLE_SIZE)
            ?.getPixels(pixels, 0, SAMPLE_SIZE, 0, 0, SAMPLE_SIZE, SAMPLE_SIZE)
        artworkColor(pixels)?.let { Color(it) }
    }

@Composable
internal fun rememberArtworkColorReader(
    onColor: (Color) -> Unit,
): (AsyncImagePainter.State.Success) -> Unit {
    val scope = rememberCoroutineScope()
    return { success ->
        scope.launch { success.result.image.toBitmap().artworkColor()?.let(onColor) }
    }
}

@Composable
internal fun washAlpha(): Float =
    if (MaterialTheme.colorScheme.surface.luminance() < 0.5f) 0.16f else 0.1f

private val WashAbove = 64.dp
private val WashBelow = 96.dp

internal fun Modifier.artworkWash(alpha: Float, color: () -> Color?): Modifier = drawBehind {
    val tint = color()?.copy(alpha = alpha) ?: return@drawBehind
    val above = WashAbove.toPx()
    val height = size.height + above + WashBelow.toPx()
    drawRect(
        brush =
            Brush.verticalGradient(
                0f to tint.copy(alpha = 0f),
                (above + 48.dp.toPx()) / height to tint,
                1f - WashBelow.toPx() / height to tint,
                1f to tint.copy(alpha = 0f),
                startY = -above,
                endY = height - above,
            ),
        topLeft = Offset(0f, -above),
        size = Size(size.width, height),
    )
}

@Composable
internal fun rememberArtworkColor(key: Any?): ArtworkColorState =
    remember(key) { ArtworkColorState() }

@Stable
internal class ArtworkColorState {
    var value by mutableStateOf<Color?>(null)
}
