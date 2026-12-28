package app.kanap.ui.components

import android.net.Uri
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.kanap.core.R as CoreR
import app.kanap.data.model.KanapEpisode
import app.kanap.data.model.KanapItem
import coil3.compose.AsyncImage

@Composable
fun ItemTitle(
    title: String,
    logo: Uri?,
    modifier: Modifier = Modifier,
    maxWidth: Dp = 280.dp,
    maxHeight: Dp = 96.dp,
    style: TextStyle = MaterialTheme.typography.headlineMediumEmphasized,
    maxLines: Int = 3,
    onLogoMissing: () -> Unit = {},
) {
    var showLogo by remember(logo) { mutableStateOf(logo != null) }
    if (showLogo) {
        AsyncImage(
            model = logo,
            contentDescription = title,
            modifier = modifier.size(maxWidth, maxHeight).semantics { heading() },
            onError = {
                showLogo = false
                onLogoMissing()
            },
            alignment = Alignment.BottomStart,
            contentScale = ContentScale.Fit,
        )
    } else {
        Text(
            text = title,
            modifier = modifier.semantics { heading() },
            overflow = TextOverflow.Ellipsis,
            maxLines = maxLines,
            style = style,
        )
    }
}

@Composable
fun HeaderTitle(title: String, logo: Uri?) =
    ItemTitle(
        title = title,
        logo = logo,
        maxWidth = 220.dp,
        maxHeight = 72.dp,
        style = MaterialTheme.typography.headlineSmallEmphasized,
    )

private const val TICKS_PER_MINUTE = 600_000_000L

val KanapItem.playedFraction: Float
    get() = if (runtimeTicks > 0) playbackPositionTicks.toFloat() / runtimeTicks else 0f

val KanapEpisode.number: String
    @Composable get() = stringResource(CoreR.string.episode_code, parentIndexNumber, indexNumber)

@Composable
fun timeLeftText(item: KanapItem): String =
    stringResource(
        CoreR.string.runtime_minutes_left,
        ((item.runtimeTicks - item.playbackPositionTicks) / TICKS_PER_MINUTE).coerceAtLeast(1),
    )

@Composable
fun runtimeText(ticks: Long): String? {
    val minutes = ticks / TICKS_PER_MINUTE
    return when {
        minutes <= 0 -> null
        minutes < 60 -> stringResource(CoreR.string.runtime_minutes, minutes)
        else -> stringResource(CoreR.string.runtime_hours_minutes, minutes / 60, minutes % 60)
    }
}
