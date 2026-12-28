package app.kanap.ui.downloads

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import app.kanap.core.R as CoreR
import app.kanap.data.model.KanapMovie
import app.kanap.ui.components.DeckCorner
import app.kanap.ui.components.Direction
import app.kanap.ui.components.DownloadStatus
import app.kanap.ui.components.ItemPoster
import app.kanap.ui.components.ItemTitle
import app.kanap.ui.components.LocalArtworkTransitions
import app.kanap.ui.components.artworkSource
import app.kanap.ui.components.rememberArtworkToken
import app.kanap.ui.explore.HeroScrim
import app.kanap.viewmodel.downloads.ActiveDownload
import app.kit.theme.Space

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun ActiveDownloadCard(
    download: ActiveDownload,
    onClick: () -> Unit,
    onCancelClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val item = download.item
    val shape = RoundedCornerShape(DeckCorner)
    val token = rememberArtworkToken()
    val transitions = LocalArtworkTransitions.current
    Box(
        modifier =
            modifier
                .padding(horizontal = Space.S24)
                .padding(bottom = Space.S8)
                .widthIn(max = 480.dp)
                .fillMaxWidth()
                .heightIn(min = 200.dp)
                .shadow(3.dp, shape)
                .clip(shape)
                .clickable {
                    transitions?.open(item, token, Direction.HORIZONTAL)
                    onClick()
                },
    ) {
        Box(modifier = Modifier.matchParentSize()) {
            ItemPoster(
                item = item,
                direction = Direction.HORIZONTAL,
                modifier = Modifier.artworkSource(token, Direction.HORIZONTAL, shape).fillMaxSize(),
            )
            HeroScrim()
        }
        IconButton(
            onClick = onCancelClick,
            shapes = IconButtonDefaults.shapes(),
            modifier = Modifier.align(Alignment.TopEnd).padding(Space.S8),
            colors =
                IconButtonDefaults.iconButtonColors(
                    containerColor = Color.Black.copy(alpha = 0.6f),
                    contentColor = Color.White,
                ),
        ) {
            Icon(
                painter = painterResource(CoreR.drawable.ic_x),
                contentDescription =
                    stringResource(CoreR.string.download_cancel_item, itemTitle(item)),
            )
        }
        CompositionLocalProvider(LocalContentColor provides Color.White) {
            Column(
                modifier =
                    Modifier.align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .padding(
                            start = Space.S16,
                            top = 56.dp,
                            end = Space.S16,
                            bottom = Space.S12,
                        ),
            ) {
                ItemTitle(
                    title = itemTitle(item),
                    logo = (item as? KanapMovie)?.images?.logo,
                    maxWidth = 200.dp,
                    maxHeight = 64.dp,
                    style = MaterialTheme.typography.headlineSmallEmphasized,
                    maxLines = 2,
                )
                DownloadStatus(download.progress, onArtwork = true)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun ActiveDownloadRow(
    download: ActiveDownload,
    onClick: () -> Unit,
    onCancelClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    DownloadRow(
        item = download.item,
        onClick = onClick,
        action = {
            IconButton(shapes = IconButtonDefaults.shapes(), onClick = onCancelClick) {
                Icon(
                    painter = painterResource(CoreR.drawable.ic_x),
                    contentDescription =
                        stringResource(
                            CoreR.string.download_cancel_item,
                            itemTitle(download.item),
                        ),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        modifier = modifier.padding(horizontal = Space.S8),
    ) {
        DownloadStatus(download.progress)
    }
}
