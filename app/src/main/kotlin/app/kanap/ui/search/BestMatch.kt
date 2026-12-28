package app.kanap.ui.search

import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.dp
import app.kanap.core.R as CoreR
import app.kanap.data.model.KanapEpisode
import app.kanap.data.model.KanapItem
import app.kanap.data.model.KanapMovie
import app.kanap.data.model.KanapShow
import app.kanap.data.seerr.SeerrMedia
import app.kanap.data.seerr.SeerrStatus
import app.kanap.ui.components.DeckCorner
import app.kanap.ui.components.Direction
import app.kanap.ui.components.ItemTitle
import app.kanap.ui.components.LocalArtworkTransitions
import app.kanap.ui.components.artworkSource
import app.kanap.ui.components.rememberArtworkToken
import app.kanap.ui.explore.HeroScrim
import app.kanap.ui.explore.mediaDetails
import app.kanap.viewmodel.SearchAction
import app.kit.theme.Space
import coil3.compose.AsyncImage

private val BestHeight = 160.dp

@Composable
private fun BestCard(
    title: String,
    logo: Uri?,
    details: String?,
    onClick: () -> Unit,
    background: @Composable () -> Unit,
    button: @Composable () -> Unit,
) {
    val shape = RoundedCornerShape(DeckCorner)
    Box(
        modifier =
            Modifier.padding(horizontal = Space.S24)
                .padding(bottom = Space.S8)
                .widthIn(max = 480.dp)
                .fillMaxWidth()
                .heightIn(min = BestHeight)
                .shadow(3.dp, shape)
                .clip(shape)
                .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                .clickable(onClick = onClick),
    ) {
        Box(modifier = Modifier.matchParentSize()) {
            background()
            HeroScrim()
        }
        Row(
            modifier = Modifier.align(Alignment.BottomStart).fillMaxWidth().padding(Space.S16),
            horizontalArrangement = Arrangement.spacedBy(Space.S12),
            verticalAlignment = Alignment.Bottom,
        ) {
            CompositionLocalProvider(LocalContentColor provides Color.White) {
                Column(modifier = Modifier.weight(1f)) {
                    ItemTitle(
                        title = title,
                        logo = logo,
                        maxWidth = 180.dp,
                        maxHeight = 64.dp,
                        style = MaterialTheme.typography.headlineSmallEmphasized,
                        maxLines = 2,
                    )
                    details?.let {
                        Spacer(Modifier.height(Space.S4))
                        Text(text = it, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
            button()
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun BestMatch(item: KanapItem, onAction: (SearchAction) -> Unit) {
    val token = rememberArtworkToken()
    val transitions = LocalArtworkTransitions.current
    BestCard(
        title = item.name,
        logo = item.images.logo,
        details = itemDetails(item),
        onClick = {
            transitions?.open(item, token, Direction.HORIZONTAL)
            onAction(SearchAction.OnItemClick(item))
        },
        background = {
            AsyncImage(
                model = item.images.backdrop ?: item.images.primary,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier =
                    Modifier.artworkSource(
                            token,
                            Direction.HORIZONTAL,
                            RoundedCornerShape(DeckCorner),
                        )
                        .fillMaxSize(),
            )
        },
        button = {
            if (item is KanapMovie || item is KanapShow || item is KanapEpisode) {
                CardButton(
                    label =
                        stringResource(
                            if (item.playbackPositionTicks > 0) CoreR.string.resume
                            else CoreR.string.play,
                        ),
                    icon = CoreR.drawable.ic_play,
                    onClick = { onAction(SearchAction.OnPlayClick(item)) },
                )
            }
        },
    )
}

@Composable
internal fun BestRequest(media: SeerrMedia, onClick: () -> Unit) {
    BestCard(
        title = media.title,
        logo = null,
        details = mediaDetails(media),
        onClick = onClick,
        background = {
            AsyncImage(
                model = media.backdropUrl ?: media.posterUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        },
        button = {
            if (media.status.canRequest || media.status == SeerrStatus.PARTIALLY_AVAILABLE) {
                CardButton(
                    label = stringResource(CoreR.string.seerr_request),
                    icon = CoreR.drawable.ic_plus,
                    onClick = onClick,
                )
            }
        },
    )
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun CardButton(label: String, icon: Int, onClick: () -> Unit) {
    Button(onClick = onClick, shapes = ButtonDefaults.shapes()) {
        Icon(
            painter = painterResource(icon),
            contentDescription = null,
            modifier = Modifier.size(ButtonDefaults.IconSize),
        )
        Spacer(Modifier.width(ButtonDefaults.IconSpacing))
        Text(label)
    }
}
