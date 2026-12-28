package app.kanap.tv.ui.home

import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.ColorPainter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.tv.material3.Carousel
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.ClickableSurfaceScale
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import app.kanap.core.R as CoreR
import app.kanap.data.model.KanapEpisode
import app.kanap.data.model.KanapItem
import app.kanap.data.model.KanapMovie
import app.kanap.data.model.KanapShow
import app.kanap.preview.dummyHomeSection
import app.kanap.preview.dummyHomeSuggestions
import app.kanap.preview.dummyHomeView
import app.kanap.preview.dummyMovie
import app.kanap.preview.dummyMovies
import app.kanap.tv.ui.components.Direction
import app.kanap.tv.ui.components.ItemCard
import app.kanap.tv.ui.components.KanapTheme
import app.kanap.tv.ui.components.focusBorder
import app.kanap.viewmodel.HomeState
import app.kanap.viewmodel.HomeViewModel
import app.kit.theme.Space
import coil3.compose.AsyncImage
import java.util.UUID
import org.jellyfin.sdk.model.api.BaseItemKind

@Composable
fun HomeScreen(
    navigateToMovie: (itemId: UUID) -> Unit,
    navigateToShow: (itemId: UUID) -> Unit,
    navigateToPlayer: (itemId: UUID, itemKind: BaseItemKind) -> Unit,
    viewModel: HomeViewModel = viewModel(),
    isLoading: (Boolean) -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    LaunchedEffect(true) { viewModel.loadData() }

    LaunchedEffect(state.isLoading) { isLoading(state.isLoading) }

    HomeScreenLayout(
        state = state,
        onItemClick = { item ->
            when (item) {
                is KanapMovie -> navigateToMovie(item.id)
                is KanapShow -> navigateToShow(item.id)
                is KanapEpisode -> navigateToPlayer(item.id, BaseItemKind.EPISODE)
            }
        },
    )
}

@Composable
private fun HomeScreenLayout(state: HomeState, onItemClick: (KanapItem) -> Unit) {
    val itemsPadding = PaddingValues(horizontal = Space.S32)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = Space.S4, bottom = Space.S32),
        verticalArrangement = Arrangement.spacedBy(Space.S32),
    ) {
        state.suggestionsSection?.let { section ->
            item(key = section.id) {
                HomeCarousel(
                    items = section.items,
                    onItemClick = onItemClick,
                    modifier = Modifier.animateItem().padding(itemsPadding),
                )
            }
        }
        listOfNotNull(state.resumeSection, state.nextUpSection).forEach { section ->
            item(key = section.id) {
                HomeRow(
                    title = section.homeSection.name.asString(),
                    items = section.homeSection.items,
                    direction = Direction.HORIZONTAL,
                    itemsPadding = itemsPadding,
                    onItemClick = onItemClick,
                    modifier = Modifier.animateItem(),
                )
            }
        }
        items(state.views, key = { it.id }) { view ->
            HomeRow(
                title = stringResource(id = CoreR.string.latest_library, view.view.name),
                items = view.view.items,
                direction = Direction.VERTICAL,
                itemsPadding = itemsPadding,
                onItemClick = onItemClick,
                modifier = Modifier.animateItem(),
            )
        }
    }
}

@Preview(device = "id:tv_1080p")
@Composable
private fun HomeScreenLayoutPreview() {
    KanapTheme {
        HomeScreenLayout(
            state =
                HomeState(
                    suggestionsSection = dummyHomeSuggestions,
                    resumeSection = dummyHomeSection,
                    views = listOf(dummyHomeView),
                ),
            onItemClick = {},
        )
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun HomeCarousel(
    items: List<KanapItem>,
    onItemClick: (KanapItem) -> Unit,
    modifier: Modifier = Modifier,
) {
    Carousel(
        itemCount = items.size,
        modifier = modifier.height(300.dp).fillMaxWidth(),
        contentTransformEndToStart = fadeIn(tween(1000)).togetherWith(fadeOut(tween(1000))),
        contentTransformStartToEnd = fadeIn(tween(1000)).togetherWith(fadeOut(tween(1000))),
    ) { itemIndex ->
        HomeCarouselItem(item = items[itemIndex], onItemClick = onItemClick)
    }
}

@Composable
@Preview(showBackground = true)
private fun HomeCarouselPreview() {
    KanapTheme { HomeCarousel(items = dummyMovies, onItemClick = {}) }
}

@Composable
fun HomeCarouselItem(item: KanapItem, onItemClick: (KanapItem) -> Unit) {
    val colorStops =
        arrayOf(
            0.0f to Color.Black.copy(alpha = 0.1f),
            0.5f to Color.Black.copy(alpha = 0.5f),
            1f to Color.Black.copy(alpha = 0.6f),
        )

    Surface(
        onClick = { onItemClick(item) },
        shape = ClickableSurfaceDefaults.shape(shape = MaterialTheme.shapes.large),
        border = focusBorder(MaterialTheme.shapes.large),
        scale = ClickableSurfaceScale.None,
    ) {
        Box {
            AsyncImage(
                model = item.images.backdrop,
                placeholder = ColorPainter(MaterialTheme.colorScheme.surface),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxWidth(),
            )
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawRect(brush = Brush.verticalGradient(colorStops = colorStops))
            }
            Column(
                verticalArrangement = Arrangement.spacedBy(Space.S16),
                modifier =
                    Modifier.padding(horizontal = Space.S24, vertical = Space.S24)
                        .align(Alignment.BottomStart),
            ) {
                val genres =
                    when (item) {
                        is KanapMovie -> item.genres
                        is KanapShow -> item.genres
                        else -> emptyList()
                    }
                Text(
                    text = genres.joinToString(),
                    color = Color.LightGray,
                    overflow = TextOverflow.Ellipsis,
                    maxLines = 1,
                    style = MaterialTheme.typography.labelMedium,
                )
                Text(
                    text = item.name,
                    color = Color.White,
                    overflow = TextOverflow.Ellipsis,
                    maxLines = 2,
                    style = MaterialTheme.typography.titleLarge,
                )
                Text(
                    text = item.overview,
                    modifier = Modifier.width(640.dp),
                    color = Color.LightGray,
                    overflow = TextOverflow.Ellipsis,
                    maxLines = 3,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }
    }
}

@Composable
@Preview(showBackground = true)
private fun HomeCarouselItemPreview() {
    KanapTheme { HomeCarouselItem(item = dummyMovie, onItemClick = {}) }
}

@Composable
fun HomeRow(
    title: String,
    items: List<KanapItem>,
    direction: Direction,
    itemsPadding: PaddingValues,
    onItemClick: (KanapItem) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        Text(
            text = title,
            style = MaterialTheme.typography.headlineMedium,
            modifier = Modifier.padding(itemsPadding),
        )
        Spacer(modifier = Modifier.height(Space.S16))
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(Space.S24),
            contentPadding = itemsPadding,
        ) {
            items(items, key = { it.id }) { item ->
                ItemCard(
                    item = item,
                    direction = direction,
                    showSeriesName = direction == Direction.VERTICAL,
                    onClick = onItemClick,
                )
            }
        }
    }
}
