package app.kanap.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import app.kanap.core.R as CoreR
import app.kanap.data.model.KanapItem
import app.kanap.preview.dummyMovie
import app.kanap.ui.theme.KanapTheme
import app.kit.theme.Space

@Composable
private fun BaseBadge(content: @Composable BoxScope.() -> Unit) {
    Box(
        modifier =
            Modifier.defaultMinSize(minWidth = 24.dp, minHeight = 24.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(MaterialTheme.colorScheme.primary),
        contentAlignment = Alignment.Center,
        content = content,
    )
}

@Composable
private fun IconBadge(@DrawableRes icon: Int) {
    BaseBadge {
        Icon(
            painter = painterResource(icon),
            contentDescription = "",
            tint = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier.size(16.dp),
        )
    }
}

@Composable fun DownloadedBadge() = IconBadge(CoreR.drawable.ic_download)

@Composable
@Preview
private fun DownloadedBadgePreview() {
    KanapTheme { DownloadedBadge() }
}

@Composable fun PlayedBadge() = IconBadge(CoreR.drawable.ic_check)

@Composable
@Preview
private fun PlayedBadgePreview() {
    KanapTheme { PlayedBadge() }
}

@Composable
fun ItemCountBadge(unplayedItemCount: Int) {
    BaseBadge {
        Text(
            text = unplayedItemCount.toString(),
            color = MaterialTheme.colorScheme.onPrimary,
            style = MaterialTheme.typography.labelMedium,
            modifier = Modifier.padding(horizontal = Space.S4),
        )
    }
}

@Composable
@Preview
private fun ItemCountBadgePreview() {
    KanapTheme { ItemCountBadge(110) }
}

@Composable
fun ProgressBar(item: KanapItem, modifier: Modifier = Modifier) {
    if (item.playbackPositionTicks <= 0) return
    Box(
        modifier =
            modifier
                .fillMaxWidth()
                .height(4.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.35f)),
    ) {
        Box(
            modifier =
                Modifier.fillMaxWidth(item.playedFraction.coerceIn(0f, 1f))
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(Color.White),
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun ProgressBarPreview() {
    KanapTheme { ProgressBar(item = dummyMovie) }
}
