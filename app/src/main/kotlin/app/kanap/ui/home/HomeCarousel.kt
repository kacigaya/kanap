package app.kanap.ui.home

import android.animation.ValueAnimator
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.carousel.HorizontalMultiBrowseCarousel
import androidx.compose.material3.carousel.rememberCarouselState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.painter.ColorPainter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import app.kanap.core.R as CoreR
import app.kanap.data.model.KanapItem
import app.kanap.preview.dummyMovie
import app.kanap.preview.dummyMovies
import app.kanap.ui.components.DeckCorner
import app.kanap.ui.components.DeckMaxWidth
import app.kanap.ui.components.Direction
import app.kanap.ui.components.HeroDeck
import app.kanap.ui.components.ItemTitle
import app.kanap.ui.components.LocalArtworkTransitions
import app.kanap.ui.components.SectionHeader
import app.kanap.ui.components.artworkSource
import app.kanap.ui.components.blend
import app.kanap.ui.components.rememberArtworkToken
import app.kanap.ui.theme.KanapTheme
import app.kanap.ui.theme.artworkWash
import app.kanap.ui.theme.rememberArtworkColorReader
import app.kanap.ui.theme.washAlpha
import app.kanap.viewmodel.HomeAction
import app.kit.theme.Space
import coil3.compose.AsyncImage
import java.util.UUID
import kotlin.math.abs

@Composable
fun HomeCarousel(
    items: List<KanapItem>,
    itemsPadding: PaddingValues,
    onAction: (HomeAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    BoxWithConstraints(modifier = modifier) {
        if (maxWidth < DeckMaxWidth) SuggestedDeck(items, itemsPadding, onAction)
        else SuggestedCarousel(items, itemsPadding, onAction)
    }
}

@Composable
private fun SuggestedHeader(position: Int, count: Int, itemsPadding: PaddingValues) {
    SectionHeader(
        title = stringResource(CoreR.string.home_suggested),
        modifier = Modifier.padding(itemsPadding),
    ) {
        Text(
            text = stringResource(CoreR.string.position_of, position + 1, count),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}

@Composable
private fun SuggestedDeck(
    items: List<KanapItem>,
    itemsPadding: PaddingValues,
    onAction: (HomeAction) -> Unit,
) {
    val pagerState = rememberPagerState { items.size }
    val colors = remember { mutableStateMapOf<UUID, Color>() }
    Column(
        modifier =
            Modifier.artworkWash(washAlpha()) {
                pagerState.blend(items.size) { colors[items[it].id] }
            },
    ) {
        SuggestedHeader(pagerState.currentPage, items.size, itemsPadding)
        HeroDeck(items = items, state = pagerState, itemsPadding = itemsPadding) {
            item,
            front,
            offset ->
            HomeCarouselItem(
                item = item,
                onAction = onAction,
                modifier = Modifier.fillMaxSize(),
                enabled = front,
                textAlpha = { (1f - abs(offset()) * 1.6f).coerceIn(0f, 1f) },
                parallax = {
                    if (ValueAnimator.areAnimatorsEnabled()) -offset().coerceIn(-1f, 1f) / 2f
                    else 0f
                },
                onColor = { colors[item.id] = it },
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SuggestedCarousel(
    items: List<KanapItem>,
    itemsPadding: PaddingValues,
    onAction: (HomeAction) -> Unit,
) {
    val carouselState = rememberCarouselState { items.size }

    Column {
        SuggestedHeader(carouselState.currentItem, items.size, itemsPadding)
        BoxWithConstraints {
            HorizontalMultiBrowseCarousel(
                state = carouselState,
                preferredItemWidth = (maxWidth - PeekWidth - Space.S32).coerceAtMost(HeroMaxWidth),
                modifier = Modifier.fillMaxWidth(),
                itemSpacing = Space.S16,
                minSmallItemWidth = PeekWidth,
                maxSmallItemWidth = PeekWidth,
                contentPadding = itemsPadding,
            ) { index ->
                HomeCarouselItem(
                    item = items[index],
                    onAction = onAction,
                    modifier = Modifier.height(HeroHeight).maskClip(MaterialTheme.shapes.small),
                    textAlpha = {
                        val info = carouselItemDrawInfo
                        ((info.size / info.maxSize - 0.8f) / 0.2f).coerceIn(0f, 1f)
                    },
                    parallax = {
                        val info = carouselItemDrawInfo
                        if (info.maxSize > 0f && ValueAnimator.areAnimatorsEnabled()) {
                            info.size / info.maxSize - 1f
                        } else {
                            0f
                        }
                    },
                )
            }
        }
    }
}

private val PeekWidth = 56.dp
private val HeroHeight = 176.dp
private val HeroMaxWidth = 480.dp
private const val PARALLAX_ZOOM = 1.2f
private const val PARALLAX_SHIFT = 0.1f

@Composable
@Preview(showBackground = true)
private fun HomeCarouselPreview() {
    KanapTheme {
        HomeCarousel(
            items = dummyMovies,
            itemsPadding = PaddingValues(horizontal = 0.dp),
            onAction = {},
        )
    }
}

@Composable
fun HomeCarouselItem(
    item: KanapItem,
    onAction: (HomeAction) -> Unit,
    modifier: Modifier = Modifier,
    textAlpha: () -> Float = { 1f },
    parallax: () -> Float = { 0f },
    enabled: Boolean = true,
    onColor: (Color) -> Unit = {},
) {
    val token = rememberArtworkToken()
    val transitions = LocalArtworkTransitions.current
    var hasLogo by remember(item.images.logo) { mutableStateOf(item.images.logo != null) }
    val colorStops =
        if (hasLogo) {
            arrayOf(0.4f to Color.Transparent, 1f to Color.Black.copy(alpha = 0.6f))
        } else {
            arrayOf(
                0f to Color.Black.copy(alpha = 0.2f),
                0.45f to Color.Black.copy(alpha = 0.55f),
                1f to Color.Black.copy(alpha = 0.75f),
            )
        }

    Box(
        modifier =
            modifier.clickable(enabled = enabled) {
                transitions?.open(item, token, Direction.HORIZONTAL)
                onAction(HomeAction.OnItemClick(item))
            },
    ) {
        AsyncImage(
            model = item.images.backdrop,
            onSuccess = rememberArtworkColorReader(onColor),
            placeholder = ColorPainter(MaterialTheme.colorScheme.surfaceContainer),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier =
                Modifier.then(
                        if (enabled) {
                            Modifier.artworkSource(
                                token,
                                Direction.HORIZONTAL,
                                RoundedCornerShape(DeckCorner),
                            )
                        } else {
                            Modifier
                        },
                    )
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = PARALLAX_ZOOM
                        scaleY = PARALLAX_ZOOM
                        translationX = size.width * PARALLAX_SHIFT * parallax()
                    },
        )
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawRect(brush = Brush.verticalGradient(colorStops = colorStops))
        }
        CompositionLocalProvider(LocalContentColor provides Color.White) {
            ItemTitle(
                title = item.name,
                logo = item.images.logo,
                modifier =
                    Modifier.align(Alignment.BottomStart)
                        .graphicsLayer { alpha = textAlpha() }
                        .padding(horizontal = Space.S16, vertical = Space.S12),
                maxWidth = 180.dp,
                maxHeight = 56.dp,
                style = MaterialTheme.typography.headlineSmallEmphasized,
                onLogoMissing = { hasLogo = false },
            )
        }
    }
}

@Composable
@Preview(showBackground = true)
private fun HomeCarouselItemPreview() {
    KanapTheme { HomeCarouselItem(item = dummyMovie, onAction = {}) }
}
