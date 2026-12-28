package app.kanap.ui.components

import android.content.Context
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.graphics.scale
import app.kanap.core.R as CoreR
import app.kanap.data.model.CollectionSection
import app.kanap.data.model.KanapBoxSet
import app.kanap.data.model.KanapEpisode
import app.kanap.data.model.KanapItem
import app.kanap.data.model.KanapMovie
import app.kanap.data.model.KanapSeason
import app.kanap.data.model.KanapShow
import app.kanap.data.model.isDownloaded
import app.kanap.preview.dummyEpisode
import app.kanap.preview.dummyMovie
import app.kanap.ui.theme.KanapTheme
import app.kanap.ui.theme.rememberArtworkColor
import app.kanap.ui.theme.rememberArtworkColorReader
import app.kanap.viewmodel.library.CollectionAction
import app.kit.theme.Space
import coil3.compose.AsyncImage

private val StackColorFallback = Color(0xFF8A8580)

internal fun Modifier.posterStack(color: Color?, surface: Color): Modifier =
    posterStack(color, surface, scale = 1f)

internal fun Modifier.scaledPosterStack(color: Color?, surface: Color): Modifier =
    posterStack(color, surface, scale = 0.7f)

private class StackLayer(val rise: Dp, val inset: Dp, val mix: Float)

private val StackLayers = listOf(StackLayer(10.dp, 14.dp, 0.34f), StackLayer(5.dp, 7.dp, 0.62f))

private fun Modifier.posterStack(color: Color?, surface: Color, scale: Float): Modifier =
    drawBehind {
        StackLayers.forEach { layer ->
            val inset = layer.inset.toPx() * scale
            drawRoundRect(
                color = lerp(surface, color ?: StackColorFallback, layer.mix),
                topLeft = Offset(inset, -layer.rise.toPx() * scale),
                size = Size(size.width - 2 * inset, 48.dp.toPx() * scale),
                cornerRadius = CornerRadius(12.dp.toPx() * scale),
            )
        }
    }

@Composable
fun ItemCard(
    item: KanapItem,
    direction: Direction,
    onClick: (KanapItem) -> Unit,
    modifier: Modifier = Modifier,
    showSeriesName: Boolean = false,
    details: String? = null,
    width: Dp = if (direction == Direction.HORIZONTAL) 260.dp else 150.dp,
) {
    val token = rememberArtworkToken()
    val transitions = LocalArtworkTransitions.current
    val lift = LocalLift.current?.takeIf { item.canLift }
    val change = LocalItemChanges.current[item.id]
    val shape = MaterialTheme.shapes.small
    val poster = remember { arrayOfNulls<LayoutCoordinates>(1) }
    val grouped = direction == Direction.VERTICAL && (item is KanapShow || item is KanapBoxSet)
    val artwork = rememberArtworkColor(item.id)
    val surface = MaterialTheme.colorScheme.surface
    val onLift: () -> Unit = {
        val coordinates = poster[0]
        if (coordinates != null && coordinates.isAttached) {
            lift?.lifted = Lifted(item, direction, token, coordinates.boundsInWindow())
        }
    }
    Column(
        modifier =
            modifier
                .width(width)
                .then(
                    if (grouped) Modifier.posterStack(artwork.value, surface) else Modifier,
                )
                .clip(shape)
                .combinedClickable(
                    onLongClickLabel = stringResource(CoreR.string.item_actions),
                    onLongClick = if (lift == null) null else onLift,
                    onClick = {
                        transitions?.open(item, token, direction)
                        onClick(item)
                    },
                ),
    ) {
        Box(
            modifier =
                Modifier.onGloballyPositioned { poster[0] = it }
                    .graphicsLayer { alpha = if (lift?.lifted?.token == token) 0f else 1f },
        ) {
            Box {
                ItemPoster(
                    item = item,
                    direction = direction,
                    modifier = Modifier.artworkSource(token, direction, shape).clip(shape),
                    onColor = if (grouped) ({ artwork.value = it }) else null,
                )
                Row(
                    modifier = Modifier.align(Alignment.TopEnd).padding(Space.S8),
                    horizontalArrangement = Arrangement.spacedBy(Space.S8),
                ) {
                    if (item.isDownloaded()) DownloadedBadge()
                    if (change?.played ?: item.played) PlayedBadge()
                    item.unplayedItemCount
                        ?.takeIf { it > 0 && change?.played == null }
                        ?.let { ItemCountBadge(it) }
                }
                if (direction == Direction.HORIZONTAL) {
                    ProgressBar(
                        item = item,
                        modifier = Modifier.align(Alignment.BottomStart).padding(Space.S8),
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(Space.S4))
        val title =
            when (item) {
                is KanapEpisode -> item.seriesName
                is KanapSeason -> if (showSeriesName) item.seriesName else item.name
                else -> item.name
            }
        val subtitle =
            details
                ?: when (item) {
                    is KanapEpisode ->
                        stringResource(
                            id = CoreR.string.episode_name_extended,
                            item.parentIndexNumber,
                            item.indexNumber,
                            item.name,
                        )
                    is KanapSeason -> if (showSeriesName) item.name else null
                    else -> null
                }
        Text(
            text = title,
            style = MaterialTheme.typography.bodyMedium,
            maxLines = if (subtitle == null) 2 else 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (subtitle != null) {
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.8f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(Modifier.height(2.dp))
    }
}

@Preview(showBackground = true)
@Composable
private fun ItemCardPreviewMovie() {
    KanapTheme { ItemCard(item = dummyMovie, direction = Direction.HORIZONTAL, onClick = {}) }
}

@Preview(showBackground = true)
@Composable
private fun ItemCardPreviewMovieVertical() {
    KanapTheme { ItemCard(item = dummyMovie, direction = Direction.VERTICAL, onClick = {}) }
}

@Preview(showBackground = true)
@Composable
private fun ItemCardPreviewEpisode() {
    KanapTheme { ItemCard(item = dummyEpisode, direction = Direction.HORIZONTAL, onClick = {}) }
}

@Preview(showBackground = true)
@Composable
private fun ItemCardPreviewEpisodeVertical() {
    KanapTheme { ItemCard(item = dummyEpisode, direction = Direction.VERTICAL, onClick = {}) }
}

enum class Direction {
    HORIZONTAL,
    VERTICAL,
}

internal fun Context.localImage(uri: Uri?): Uri? =
    if (uri == null || uri.scheme != null) uri
    else Uri.Builder().appendEncodedPath("$filesDir").appendEncodedPath(uri.path).build()

@Composable
fun ItemPoster(
    item: KanapItem,
    direction: Direction,
    modifier: Modifier = Modifier,
    onColor: ((Color) -> Unit)? = null,
) {
    val readColor = onColor?.let { rememberArtworkColorReader(it) }
    val context = LocalContext.current
    var imageUri = item.images.primary

    when (direction) {
        Direction.HORIZONTAL -> {
            if (item is KanapMovie) imageUri = item.images.backdrop
        }
        Direction.VERTICAL -> {
            when (item) {
                is KanapEpisode -> imageUri = item.images.showPrimary
            }
        }
    }

    AsyncImage(
        model = context.localImage(imageUri),
        contentDescription = null,
        contentScale = ContentScale.Crop,
        onSuccess = readColor,
        modifier =
            modifier
                .aspectRatio(if (direction == Direction.HORIZONTAL) 1.77f else 0.66f)
                .background(MaterialTheme.colorScheme.surfaceContainer),
    )
}

@Composable
fun CollectionGrid(
    sections: List<CollectionSection>,
    innerPadding: PaddingValues,
    onAction: (CollectionAction) -> Unit,
) {
    LazyVerticalGrid(
        columns = GridCellsAdaptiveWithMinColumns(minSize = 160.dp, minColumns = 2),
        modifier = Modifier.padding(innerPadding).fillMaxSize(),
        contentPadding = PaddingValues(all = Space.S24),
        horizontalArrangement = Arrangement.spacedBy(Space.S24),
        verticalArrangement = Arrangement.spacedBy(Space.S24),
    ) {
        sections.forEach { section ->
            item(key = "header-${section.id}", span = { GridItemSpan(maxLineSpan) }) {
                SectionHeader(title = section.name.asString())
            }
            items(items = section.items, key = { it.id }) { item ->
                ItemCard(
                    item = item,
                    direction =
                        if (item is KanapEpisode) Direction.HORIZONTAL else Direction.VERTICAL,
                    onClick = { onAction(CollectionAction.OnItemClick(item)) },
                    modifier = Modifier.animateItem(),
                )
            }
        }
    }
}
