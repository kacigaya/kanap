package app.kanap.ui

import android.animation.ValueAnimator
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.ListItemShapes
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.SheetState
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.carousel.HorizontalMultiBrowseCarousel
import androidx.compose.material3.carousel.rememberCarouselState
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.painter.ColorPainter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.isTraversalGroup
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.traversalIndex
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewScreenSizes
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.core.view.isVisible
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import app.kanap.core.R as CoreR
import app.kanap.data.HomeItem
import app.kanap.data.HomeSection
import app.kanap.data.KanapCollection
import app.kanap.data.KanapEpisode
import app.kanap.data.KanapImages
import app.kanap.data.KanapItem
import app.kanap.data.ServerWithAddresses
import app.kanap.preview.dummyHomeSection
import app.kanap.preview.dummyHomeSuggestions
import app.kanap.preview.dummyHomeView
import app.kanap.preview.dummyMovie
import app.kanap.preview.dummyMovies
import app.kanap.preview.dummyServer
import app.kanap.preview.dummyServerAddress
import app.kanap.startPlayer
import app.kanap.util.ObserveAsEvents
import app.kanap.viewmodel.HomeAction
import app.kanap.viewmodel.HomeState
import app.kanap.viewmodel.HomeViewModel
import app.kanap.viewmodel.ServersAction
import app.kanap.viewmodel.ServersEvent
import app.kanap.viewmodel.ServersState
import app.kanap.viewmodel.ServersViewModel
import app.kit.theme.Space
import app.kit.ui.RefreshBox
import coil3.compose.AsyncImage
import java.util.UUID
import kotlin.math.abs
import kotlinx.coroutines.launch

@Composable
fun HomeScreen(
    onLibraryClick: (library: KanapCollection) -> Unit,
    onSettingsClick: () -> Unit,
    onManageServers: () -> Unit,
    onItemClick: (item: KanapItem) -> Unit,
    viewModel: HomeViewModel = viewModel(),
) {
    val context = LocalContext.current
    val state by viewModel.state.collectAsStateWithLifecycle()

    LifecycleStartEffect(viewModel) {
        viewModel.loadData()
        onStopOrDispose {}
    }

    HomeScreenLayout(
        state = state,
        onAction = { action ->
            when (action) {
                is HomeAction.OnItemClick -> onItemClick(action.item)
                is HomeAction.OnPlayClick -> context.startPlayer(action.item)
                is HomeAction.OnLibraryClick -> onLibraryClick(action.library)
                is HomeAction.OnSettingsClick -> onSettingsClick()
                is HomeAction.OnManageServers -> onManageServers()
                else -> Unit
            }
            viewModel.onAction(action)
        },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun HomeScreenLayout(state: HomeState, onAction: (HomeAction) -> Unit) {
    val scope = rememberCoroutineScope()
    val safePadding = rememberSafePadding()

    val paddingStart = safePadding.start + Space.S24
    val paddingTop = safePadding.top + Space.S8
    val paddingEnd = safePadding.end + Space.S24
    val paddingBottom = maxOf(safePadding.bottom, LocalBarSpace.current) + Space.S24

    val itemsPadding = PaddingValues(start = paddingStart, end = paddingEnd)

    val contentPaddingTop = safePadding.top + 88.dp

    val listState = rememberLazyListState()
    RevealErrorBanner(
        hasError = state.error != null,
        firstVisibleItem = { listState.firstVisibleItemIndex },
        scrollToTop = { listState.requestScrollToItem(0) },
    )
    var pulled by remember { mutableStateOf(false) }
    LaunchedEffect(state.isLoading) { if (!state.isLoading) pulled = false }
    val showServerSelectionSheetState =
        rememberBottomSheetState(
            initialValue = SheetValue.Hidden,
            enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
        )
    var showServerSelectionBottomSheet by remember { mutableStateOf(false) }

    Box(modifier = Modifier.fillMaxSize().semantics { isTraversalGroup = true }) {
        RefreshBox(
            refreshing = pulled && state.isLoading,
            onRefresh = {
                pulled = true
                onAction(HomeAction.OnRetryClick)
            },
        ) {
            LazyColumn(
                modifier = Modifier.fillMaxSize().semantics { traversalIndex = 1f },
                state = listState,
                contentPadding = PaddingValues(top = contentPaddingTop, bottom = paddingBottom),
                verticalArrangement = Arrangement.spacedBy(Space.S16),
            ) {
                state.error?.let { error ->
                    item(key = "error") {
                        ErrorBanner(
                            text = error.localizedMessage,
                            onRetryClick = { onAction(HomeAction.OnRetryClick) },
                            modifier = Modifier.padding(itemsPadding).animateItem(),
                        )
                    }
                }
                state.resumeSection?.let { section ->
                    item(key = section.id) {
                        HomeSection(
                            section = section.homeSection,
                            itemsPadding = itemsPadding,
                            onAction = onAction,
                            resumable = true,
                            modifier = Modifier.animateItem(),
                        )
                    }
                }
                state.suggestionsSection?.let { section ->
                    item(key = section.id) {
                        HomeCarousel(
                            items = section.items,
                            itemsPadding = itemsPadding,
                            onAction = onAction,
                            modifier = Modifier.zIndex(-1f).animateItem(),
                        )
                    }
                }
                state.nextUpSection?.let { section ->
                    item(key = section.id) {
                        HomeSection(
                            section = section.homeSection,
                            itemsPadding = itemsPadding,
                            onAction = onAction,
                            modifier = Modifier.animateItem(),
                        )
                    }
                }
                items(state.views, key = { it.id }) { view ->
                    HomeView(
                        view = view,
                        itemsPadding = itemsPadding,
                        onAction = onAction,
                        modifier = Modifier.animateItem(),
                    )
                }
            }
        }
        TopFade {
            listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 0
        }
    }

    HomeHeader(
        isLoading = state.isLoading && !pulled,
        onServerClick = { showServerSelectionBottomSheet = true },
        onUserClick = { onAction(HomeAction.OnSettingsClick) },
        modifier = Modifier.padding(start = paddingStart, top = paddingTop, end = paddingEnd),
    )

    if (showServerSelectionBottomSheet) {
        ServerSelectionBottomSheet(
            currentServerId = state.server?.id ?: "",
            onUpdate = {
                onAction(HomeAction.OnRetryClick)
                scope
                    .launch { showServerSelectionSheetState.hide() }
                    .invokeOnCompletion {
                        if (!showServerSelectionSheetState.isVisible) {
                            showServerSelectionBottomSheet = false
                        }
                    }
            },
            onManage = {
                onAction(HomeAction.OnManageServers)
                scope.launch { showServerSelectionSheetState.hide() }
            },
            onDismissRequest = { showServerSelectionBottomSheet = false },
            sheetState = showServerSelectionSheetState,
        )
    }
}

@PreviewScreenSizes
@Composable
private fun HomeScreenLayoutPreview() {
    KanapTheme {
        HomeScreenLayout(
            state =
                HomeState(
                    server = dummyServer,
                    suggestionsSection = dummyHomeSuggestions,
                    resumeSection = dummyHomeSection,
                    views = listOf(dummyHomeView),
                    error = Exception("Failed to load data"),
                ),
            onAction = {},
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun HomeHeader(
    isLoading: Boolean,
    onServerClick: () -> Unit,
    onUserClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(modifier = modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        HeaderButton(
            onClick = onServerClick,
            description = stringResource(CoreR.string.home_choose_server),
        ) {
            Icon(
                painter = painterResource(CoreR.drawable.ic_logo),
                contentDescription = null,
                modifier = Modifier.size(32.dp),
                tint = Color.Unspecified,
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(Space.S12)) {
            AnimatedVisibility(visible = isLoading, enter = fadeIn(), exit = fadeOut()) {
                LoadingIndicator(modifier = Modifier.padding(Space.S12).size(32.dp))
            }
            HeaderButton(
                onClick = onUserClick,
                description = stringResource(CoreR.string.title_settings),
            ) {
                Icon(painterResource(CoreR.drawable.ic_user), contentDescription = null)
            }
        }
    }
}

@Composable
private fun HeaderButton(
    onClick: () -> Unit,
    description: String,
    enabled: Boolean = true,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainerHigh,
    contentColor: Color = MaterialTheme.colorScheme.onSurface,
    content: @Composable () -> Unit,
) {
    FilledIconButton(
        onClick = onClick,
        modifier = Modifier.size(56.dp).semantics { contentDescription = description },
        enabled = enabled,
        shape = CircleShape,
        colors =
            IconButtonDefaults.filledIconButtonColors(
                containerColor = containerColor,
                contentColor = contentColor,
                disabledContainerColor = containerColor,
                disabledContentColor = contentColor,
            ),
        content = content,
    )
}

@Composable
@Preview(showBackground = true)
private fun HomeHeaderLoadingPreview() {
    KanapTheme {
        HomeHeader(
            isLoading = true,
            onServerClick = {},
            onUserClick = {},
        )
    }
}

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

@Composable
fun HomeSection(
    section: HomeSection,
    itemsPadding: PaddingValues,
    onAction: (HomeAction) -> Unit,
    modifier: Modifier = Modifier,
    resumable: Boolean = false,
) {
    Column(modifier = modifier) {
        SectionHeader(
            title = section.name.asString(),
            modifier = Modifier.padding(itemsPadding),
        )
        LazyRow(
            contentPadding = itemsPadding,
            horizontalArrangement = Arrangement.spacedBy(Space.S24),
        ) {
            items(section.items, key = { it.id }) { item ->
                if (resumable) {
                    ResumeCard(item = item, onAction = onAction)
                    return@items
                }
                ItemCard(
                    item = item,
                    direction = Direction.HORIZONTAL,
                    onClick = { onAction(HomeAction.OnItemClick(item)) },
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ResumeCard(item: KanapItem, onAction: (HomeAction) -> Unit) {
    val left = timeLeftText(item)
    val title = if (item is KanapEpisode) item.seriesName else item.name
    Box {
        ItemCard(
            item = item,
            direction = Direction.HORIZONTAL,
            onClick = { onAction(HomeAction.OnItemClick(item)) },
            details = if (item is KanapEpisode) "${item.number} · $left" else left,
        )
        FilledIconButton(
            onClick = { onAction(HomeAction.OnPlayClick(item)) },
            shapes = IconButtonDefaults.shapes(),
            modifier =
                Modifier.align(Alignment.TopEnd).padding(top = 82.dp, end = Space.S8).size(48.dp),
        ) {
            Icon(
                painter = painterResource(CoreR.drawable.ic_play),
                contentDescription = stringResource(CoreR.string.resume_item, title),
            )
        }
    }
}

@Composable
fun HomeView(
    view: HomeItem.ViewItem,
    itemsPadding: PaddingValues,
    onAction: (HomeAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        SectionHeader(
            title = stringResource(CoreR.string.latest_library, view.view.name),
            modifier = Modifier.padding(itemsPadding),
        ) {
            ShowAllButton(
                title = view.view.name,
                onClick = {
                    onAction(
                        HomeAction.OnLibraryClick(
                            KanapCollection(
                                id = view.view.id,
                                name = view.view.name,
                                images = KanapImages(),
                                type = view.view.type,
                            ),
                        ),
                    )
                },
            )
        }
        LazyRow(
            contentPadding = itemsPadding,
            horizontalArrangement = Arrangement.spacedBy(Space.S24),
        ) {
            items(view.view.items, key = { it.id }) { item ->
                ItemCard(
                    item = item,
                    direction = Direction.VERTICAL,
                    showSeriesName = true,
                    onClick = { onAction(HomeAction.OnItemClick(item)) },
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ServerSelectionBottomSheet(
    currentServerId: String,
    onUpdate: () -> Unit,
    onManage: () -> Unit,
    onDismissRequest: () -> Unit,
    sheetState: SheetState,
    viewModel: ServersViewModel = viewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    LaunchedEffect(true) { viewModel.loadServers() }

    ObserveAsEvents(viewModel.events) { event ->
        when (event) {
            is ServersEvent.ServerChanged -> onUpdate()
            is ServersEvent.AddressChanged -> onUpdate()
        }
    }

    ServerSelectionBottomSheetLayout(
        currentServerId = currentServerId,
        state = state,
        onManage = onManage,
        onAction = { action -> viewModel.onAction(action) },
        onDismissRequest = onDismissRequest,
        sheetState = sheetState,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ServerSelectionBottomSheetLayout(
    currentServerId: String,
    state: ServersState,
    onManage: () -> Unit,
    onAction: (action: ServersAction) -> Unit,
    onDismissRequest: () -> Unit,
    sheetState: SheetState,
) {
    ModalBottomSheet(onDismissRequest = onDismissRequest, sheetState = sheetState) {
        LazyColumn(
            contentPadding =
                PaddingValues(
                    start = Space.S16,
                    end = Space.S16,
                    bottom = Space.S24,
                ),
            verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap),
        ) {
            serverItems(
                servers = state.servers,
                currentServerId = currentServerId,
                onClick = { onAction(ServersAction.OnServerClick(it)) },
                onClickAddress = { onAction(ServersAction.OnAddressClick(addressId = it)) },
            )
            item(key = "manage") {
                OutlinedButton(
                    onClick = onManage,
                    shapes = ButtonDefaults.shapes(),
                    modifier = Modifier.fillMaxWidth().padding(top = Space.S16),
                ) {
                    Text(text = stringResource(CoreR.string.manage_servers))
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
@Preview
private fun ServerSelectionBottomSheetPreview() {
    KanapTheme {
        ServerSelectionBottomSheetLayout(
            currentServerId = "",
            state =
                ServersState(
                    servers =
                        listOf(
                            ServerWithAddresses(
                                server = dummyServer,
                                addresses = listOf(dummyServerAddress),
                                user = null,
                            ),
                        ),
                ),
            onManage = {},
            onAction = {},
            onDismissRequest = {},
            sheetState = rememberBottomSheetState(initialValue = SheetValue.Expanded),
        )
    }
}

private fun LazyListScope.serverItems(
    servers: List<ServerWithAddresses>,
    currentServerId: String,
    onClick: (serverId: String) -> Unit,
    onClickAddress: (addressId: UUID) -> Unit,
) {
    val rows = servers.flatMap { server ->
        val addresses =
            server.addresses.takeIf { server.server.id == currentServerId && it.size > 1 }.orEmpty()
        listOf(server to null) + addresses.map { server to it }
    }
    itemsIndexed(
        items = rows,
        key = { _, (server, address) -> address?.id?.toString() ?: server.server.id },
    ) { index, (server, address) ->
        val shapes = ListItemDefaults.segmentedShapes(index = index, count = rows.size)
        if (address == null) {
            ServerSelectionItem(
                server = server,
                selected = server.server.id == currentServerId,
                shapes = shapes,
                onClick = { onClick(server.server.id) },
            )
        } else {
            ServerAddressItem(
                address = address.address,
                selected = address.id == server.server.currentServerAddressId,
                shapes = shapes,
                onClick = { onClickAddress(address.id) },
            )
        }
    }
}

@Composable
private fun ServerSelectionItem(
    server: ServerWithAddresses,
    selected: Boolean,
    shapes: ListItemShapes,
    onClick: () -> Unit,
) {
    val address =
        server.addresses
            .firstOrNull { it.id == server.server.currentServerAddressId }
            ?.takeIf { !selected || server.addresses.size < 2 }
    SegmentedListItem(
        selected = selected,
        onClick = onClick,
        shapes = shapes,
        enabled = server.server.currentUserId != null,
        leadingContent = {
            Icon(painter = painterResource(CoreR.drawable.ic_server), contentDescription = null)
        },
        supportingContent =
            address?.let {
                { Text(text = it.address, maxLines = 1, overflow = TextOverflow.Ellipsis) }
            },
        trailingContent = selectedIcon(selected),
        colors = serverColors(),
    ) {
        Text(text = server.server.name, style = MaterialTheme.typography.titleMedium)
    }
}

@Composable
private fun ServerAddressItem(
    address: String,
    selected: Boolean,
    shapes: ListItemShapes,
    onClick: () -> Unit,
) {
    SegmentedListItem(
        selected = selected,
        onClick = onClick,
        shapes = shapes,
        leadingContent = { Spacer(modifier = Modifier.size(Space.S24)) },
        trailingContent = selectedIcon(selected),
        colors = serverColors(),
    ) {
        Text(text = address, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

private fun selectedIcon(selected: Boolean): (@Composable () -> Unit)? =
    if (selected) {
        { Icon(painter = painterResource(CoreR.drawable.ic_check), contentDescription = null) }
    } else {
        null
    }

@Composable
private fun serverColors() =
    ListItemDefaults.segmentedColors(
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
    )
