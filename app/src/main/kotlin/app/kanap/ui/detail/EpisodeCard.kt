package app.kanap.ui.detail

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import app.kanap.core.R as CoreR
import app.kanap.data.model.KanapEpisode
import app.kanap.data.model.isDownloaded
import app.kanap.preview.dummyEpisode
import app.kanap.ui.components.Direction
import app.kanap.ui.components.DownloadedBadge
import app.kanap.ui.components.ItemPoster
import app.kanap.ui.components.LocalArtworkTransitions
import app.kanap.ui.components.PlayedBadge
import app.kanap.ui.components.artworkSource
import app.kanap.ui.components.rememberArtworkToken
import app.kanap.ui.components.runtimeText
import app.kanap.ui.components.timeLeftText
import app.kanap.ui.theme.KanapTheme
import app.kit.theme.Space

@Composable
fun NextUpRow(episode: KanapEpisode, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .clip(MaterialTheme.shapes.small)
                .clickable(onClick = onClick)
                .padding(vertical = Space.S8),
        horizontalArrangement = Arrangement.spacedBy(Space.S12),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ItemPoster(
            item = episode,
            direction = Direction.HORIZONTAL,
            modifier = Modifier.width(100.dp).clip(MaterialTheme.shapes.small),
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(CoreR.string.next_up),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodySmall,
            )
            Text(
                text =
                    stringResource(
                        CoreR.string.episode_name_extended,
                        episode.parentIndexNumber,
                        episode.indexNumber,
                        episode.name,
                    ),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.bodyLarge,
            )
            val time =
                if (episode.playbackPositionTicks > 0) timeLeftText(episode)
                else runtimeText(episode.runtimeTicks)
            time?.let {
                Text(
                    text = it,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }
    }
}

@Composable
fun EpisodeCard(episode: KanapEpisode, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val backgroundColor = MaterialTheme.colorScheme.background
    val token = rememberArtworkToken()
    val transitions = LocalArtworkTransitions.current

    Row(
        modifier =
            modifier.height(84.dp).fillMaxWidth().clip(MaterialTheme.shapes.medium).clickable {
                transitions?.open(episode, token, Direction.HORIZONTAL)
                onClick()
            },
    ) {
        Box {
            ItemPoster(
                item = episode,
                direction = Direction.HORIZONTAL,
                modifier =
                    Modifier.artworkSource(
                            token,
                            Direction.HORIZONTAL,
                            MaterialTheme.shapes.small,
                        )
                        .clip(MaterialTheme.shapes.small),
            )
            Row(
                modifier = Modifier.align(Alignment.TopEnd).padding(Space.S8),
                horizontalArrangement = Arrangement.spacedBy(Space.S8),
            ) {
                if (episode.isDownloaded()) DownloadedBadge()
                if (episode.played) PlayedBadge()
            }
        }
        Spacer(Modifier.width(Space.S24 / 2))
        Box(modifier = Modifier.fillMaxHeight()) {
            Column {
                Text(
                    text =
                        stringResource(
                            id = CoreR.string.episode_name,
                            episode.indexNumber,
                            episode.name,
                        ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.bodyMedium,
                )
                Text(
                    text = episode.overview,
                    modifier = Modifier.alpha(0.7f),
                    maxLines = 5,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            Canvas(
                modifier = Modifier.align(Alignment.BottomStart).fillMaxWidth().height(Space.S24),
            ) {
                drawRect(
                    brush =
                        Brush.verticalGradient(
                            colors = listOf(Color.Transparent, backgroundColor),
                            startY = 0f,
                        ),
                )
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun EpisodeCardPreview() {
    KanapTheme { EpisodeCard(episode = dummyEpisode, onClick = {}) }
}
