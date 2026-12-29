package app.kanap.ui.detail

import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ButtonColors
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.painter.ColorPainter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.kanap.core.R as CoreR
import app.kanap.data.model.KanapEpisode
import app.kanap.data.model.KanapItem
import app.kanap.data.model.KanapItemPerson
import app.kanap.data.model.KanapSeason
import app.kanap.data.model.KanapShow
import app.kanap.data.model.VideoMetadata
import app.kanap.ui.components.Direction
import app.kanap.ui.components.HeaderTitle
import app.kanap.ui.components.ItemPoster
import app.kanap.ui.components.artworkTarget
import app.kanap.ui.components.localImage
import app.kanap.ui.components.parallaxLayoutModifier
import app.kanap.ui.components.rememberSafePadding
import app.kanap.ui.theme.rememberArtworkColor
import app.kanap.ui.theme.rememberArtworkColorReader
import app.kanap.ui.theme.washAlpha
import app.kit.theme.Space
import app.kit.ui.Bone
import app.kit.ui.Skeleton
import coil3.compose.AsyncImage
import java.util.UUID

internal val HeaderHeight = 320.dp
internal val HeaderSheetCorner = 28.dp
private val HeaderPosterWidth = 112.dp

private val HeaderPosterSink = 74.dp

@Composable
internal fun <T : KanapItem> ItemPage(
    item: T?,
    onBackClick: () -> Unit,
    onHomeClick: () -> Unit,
    actors: List<KanapItemPerson>,
    onActorClick: (personId: UUID) -> Unit,
    details: @Composable (T) -> Unit,
    buttons: @Composable (T) -> Unit,
    title: String? = null,
    header: @Composable (T) -> Unit = { ItemNames(it) },
    videoMetadata: VideoMetadata? = null,
    displayExtraInfo: Boolean = false,
    overviewLines: Int = 3,
    credits: @Composable (T) -> Unit = {},
    rows: @Composable (sides: PaddingValues) -> Unit = {},
    barContent: @Composable RowScope.(colors: ButtonColors) -> Unit = {},
) {
    val safePadding = rememberSafePadding()
    val sides = safePadding.sides
    val scrollState = rememberScrollState()
    val color = rememberArtworkColor(item?.id)

    Box(modifier = Modifier.fillMaxSize()) {
        if (item == null) {
            DetailsSkeleton()
        } else {
            Column(modifier = Modifier.fillMaxWidth().verticalScroll(scrollState)) {
                ItemHeader(
                    item = item,
                    scroll = { scrollState.value },
                    onColor = { color.value = it },
                ) {
                    header(item)
                }
                ItemSheet(item = item, color = color.value, details = { details(item) }) {
                    Column(modifier = Modifier.padding(sides)) {
                        if (item !is KanapShow) {
                            Crossfade(videoMetadata, label = "badges") { VideoMetadataBar(it) }
                            Spacer(Modifier.height(Space.S16))
                        }
                        buttons(item)
                        Spacer(Modifier.height(Space.S8))
                        if (displayExtraInfo && videoMetadata != null) {
                            ExtraInfoText(videoMetadata)
                            Spacer(Modifier.height(Space.S16))
                        }
                        OverviewText(text = item.overview, maxCollapsedLines = overviewLines)
                        Spacer(Modifier.height(Space.S16))
                        credits(item)
                    }
                    rows(sides)
                    ActorsRow(actors = actors, onActorClick = onActorClick, contentPadding = sides)
                    Spacer(Modifier.height(safePadding.bottom + Space.S24))
                }
            }
        }

        ItemTopBar(
            title = title,
            scroll = { scrollState.value },
            onBackClick = onBackClick,
            onHomeClick = onHomeClick,
            content = barContent,
        )
    }
}

@Composable
private fun ItemNames(item: KanapItem) {
    HeaderTitle(title = item.name, logo = item.images.logo)
    item.originalTitle?.let { originalTitle ->
        if (originalTitle != item.name) {
            Text(
                text = originalTitle,
                overflow = TextOverflow.Ellipsis,
                maxLines = 1,
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
}

@Composable
fun ItemHeader(
    item: KanapItem,
    scroll: () -> Int,
    onColor: (Color) -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    val context = LocalContext.current
    val safePadding = rememberSafePadding()
    val backdropUri =
        when (item) {
            is KanapEpisode -> item.images.primary
            is KanapSeason -> item.images.showBackdrop
            else -> item.images.backdrop
        }

    Box(modifier = Modifier.fillMaxWidth().height(HeaderHeight).clipToBounds()) {
        AsyncImage(
            model = context.localImage(backdropUri),
            contentDescription = null,
            onSuccess = rememberArtworkColorReader(onColor),
            modifier =
                Modifier.parallaxLayoutModifier(scroll = scroll, rate = 2)
                    .artworkTarget(item.id, Direction.HORIZONTAL, MaterialTheme.shapes.small)
                    .fillMaxSize()
                    .wrapContentHeight(Alignment.Top, unbounded = true)
                    .height(HeaderHeight),
            placeholder = ColorPainter(MaterialTheme.colorScheme.surfaceContainer),
            contentScale = ContentScale.Crop,
        )
        Canvas(modifier = Modifier.fillMaxSize()) {
            val status = safePadding.top.toPx()
            val end = status + 56.dp.toPx()
            drawRect(
                brush =
                    Brush.verticalGradient(
                        0f to Color.Black.copy(alpha = 0.6f),
                        status / end to Color.Black.copy(alpha = 0.6f),
                        1f to Color.Transparent,
                        endY = end,
                    ),
                size = Size(size.width, end),
            )
            drawRect(
                brush =
                    Brush.verticalGradient(
                        0.36f to Color.Transparent,
                        0.64f to Color.Black.copy(alpha = 0.62f),
                        1f to Color.Black.copy(alpha = 0.68f),
                    ),
            )
            drawRect(
                Color.Black.copy(alpha = (scroll() / size.height * 0.6f).coerceIn(0f, 0.5f)),
            )
        }
        CompositionLocalProvider(LocalContentColor provides Color.White) {
            Column(
                modifier =
                    Modifier.align(Alignment.BottomStart)
                        .padding(
                            start = safePadding.start + Space.S24 + HeaderPosterWidth + 20.dp,
                            end = safePadding.end + Space.S24,
                            bottom = HeaderSheetCorner + Space.S16,
                        ),
                content = content,
            )
        }
    }
}

@Composable
fun ItemSheet(
    item: KanapItem,
    color: Color?,
    details: @Composable ColumnScope.() -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    val safePadding = rememberSafePadding()
    val surface = MaterialTheme.colorScheme.surface
    val tint by
        animateColorAsState(
            targetValue = color?.copy(alpha = washAlpha()) ?: Color.Transparent,
            animationSpec = MaterialTheme.motionScheme.slowEffectsSpec(),
            label = "tint",
        )
    val tintEnd = with(LocalDensity.current) { 144.dp.toPx() }
    val shape = RoundedCornerShape(topStart = HeaderSheetCorner, topEnd = HeaderSheetCorner)
    val posterShape = MaterialTheme.shapes.small
    Column(
        modifier =
            Modifier.fillMaxWidth()
                .layout { measurable, constraints ->
                    val overlap = HeaderSheetCorner.roundToPx()
                    val placeable = measurable.measure(constraints)
                    layout(placeable.width, placeable.height - overlap) {
                        placeable.place(0, -overlap)
                    }
                }
                .background(surface, shape)
                .background(
                    Brush.verticalGradient(listOf(tint, tint.copy(alpha = 0f)), endY = tintEnd),
                    shape,
                )
                .padding(top = Space.S16),
    ) {
        Box(
            modifier =
                Modifier.fillMaxWidth().padding(safePadding.sides).padding(bottom = Space.S16),
        ) {
            Box(
                modifier =
                    Modifier.width(HeaderPosterWidth)
                        .height(HeaderPosterSink - Space.S16)
                        .wrapContentHeight(Alignment.Bottom, unbounded = true),
            ) {
                ItemPoster(
                    item = item,
                    direction = Direction.VERTICAL,
                    modifier =
                        Modifier.artworkTarget(item.id, Direction.VERTICAL, posterShape)
                            .shadow(6.dp, posterShape)
                            .clip(posterShape),
                )
            }
            Column(
                modifier =
                    Modifier.padding(start = HeaderPosterWidth + 20.dp)
                        .heightIn(min = HeaderPosterSink - Space.S16),
                content = details,
            )
        }
        content()
    }
}

@Composable
fun DetailsSkeleton() {
    val safePadding = rememberSafePadding()
    Skeleton(label = stringResource(CoreR.string.loading)) {
        Column {
            Bone(modifier = Modifier.fillMaxWidth().height(HeaderHeight), shape = RectangleShape)
            Column(
                modifier = Modifier.padding(safePadding.sides).padding(top = Space.S8),
                verticalArrangement = Arrangement.spacedBy(Space.S12),
            ) {
                Bone(modifier = Modifier.width(200.dp).height(Space.S24))
                Bone(modifier = Modifier.width(140.dp).height(Space.S24))
                Bone(modifier = Modifier.widthIn(max = 480.dp).fillMaxWidth().height(56.dp))
                Row(
                    modifier = Modifier.widthIn(max = 480.dp),
                    horizontalArrangement = Arrangement.spacedBy(Space.S12),
                ) {
                    Bone(modifier = Modifier.weight(1f).height(40.dp))
                    Bone(modifier = Modifier.weight(1f).height(40.dp))
                }
            }
        }
    }
}
