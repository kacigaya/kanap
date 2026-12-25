package app.kanap.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.SheetState
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.carousel.HorizontalMultiBrowseCarousel
import androidx.compose.material3.carousel.rememberCarouselState
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.painter.ColorPainter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.isTraversalGroup
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.traversalIndex
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewScreenSizes
import androidx.compose.ui.unit.dp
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
import app.kanap.data.KanapMovie
import app.kanap.data.KanapShow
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
import coil3.compose.AsyncImage
import java.util.UUID
import kotlinx.coroutines.launch

@Composable
fun HomeScreen(
    onLibraryClick: (library: KanapCollection) -> Unit,
    onSearchClick: () -> Unit,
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
                is HomeAction.OnSearchClick -> onSearchClick()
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
    val safePadding = rememberSafePadding(handleStartInsets = false)

    val paddingStart = safePadding.start + Space.S24
    val paddingTop = safePadding.top + Space.S8
    val paddingEnd = safePadding.end + Space.S24
    val paddingBottom = maxOf(safePadding.bottom, LocalBarSpace.current) + Space.S24

    val itemsPadding = PaddingValues(start = paddingStart, end = paddingEnd)

    val contentPaddingTop = safePadding.top + 88.dp

    var showErrorDialog by rememberSaveable { mutableStateOf(false) }
    val showServerSelectionSheetState =
        rememberBottomSheetState(
            initialValue = SheetValue.Hidden,
            enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
        )
    var showServerSelectionBottomSheet by remember { mutableStateOf(false) }

    Box(modifier = Modifier.fillMaxSize().semantics { isTraversalGroup = true }) {
        PullToRefreshBox(isRefreshing = false, onRefresh = { onAction(HomeAction.OnRetryClick) }) {
            LazyColumn(
                modifier = Modifier.fillMaxSize().semantics { traversalIndex = 1f },
                contentPadding = PaddingValues(top = contentPaddingTop, bottom = paddingBottom),
                verticalArrangement = Arrangement.spacedBy(Space.S16),
            ) {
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
                            modifier = Modifier.animateItem(),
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

        if (state.error != null && showErrorDialog) {
            ErrorDialog(exception = state.error!!, onDismissRequest = { showErrorDialog = false })
        }
    }

    HomeHeader(
        isLoading = state.isLoading,
        isError = state.error != null,
        onServerClick = { showServerSelectionBottomSheet = true },
        onErrorClick = { showErrorDialog = true },
        onRetryClick = { onAction(HomeAction.OnRetryClick) },
        onSearchClick = { onAction(HomeAction.OnSearchClick) },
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
    isError: Boolean,
    onServerClick: () -> Unit,
    onErrorClick: () -> Unit,
    onRetryClick: () -> Unit,
    onSearchClick: () -> Unit,
    onUserClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isOfflineMode = LocalOfflineMode.current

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
            AnimatedVisibility(visible = isError, enter = fadeIn(), exit = fadeOut()) {
                HeaderButton(
                    onClick = onErrorClick,
                    description = stringResource(CoreR.string.home_show_error),
                    containerColor = MaterialTheme.colorScheme.errorContainer,
                    contentColor = MaterialTheme.colorScheme.onErrorContainer,
                ) {
                    Icon(painterResource(CoreR.drawable.ic_alert_circle), contentDescription = null)
                }
            }
            AnimatedVisibility(visible = isLoading || isError, enter = fadeIn(), exit = fadeOut()) {
                HeaderButton(
                    onClick = onRetryClick,
                    description = stringResource(CoreR.string.retry),
                    enabled = !isLoading,
                ) {
                    if (isError) {
                        Icon(
                            painterResource(CoreR.drawable.ic_rotate_ccw),
                            contentDescription = null,
                        )
                    } else {
                        LoadingIndicator(modifier = Modifier.size(32.dp))
                    }
                }
            }
            if (!isOfflineMode) {
                HeaderButton(
                    onClick = onSearchClick,
                    description = stringResource(CoreR.string.search),
                ) {
                    Icon(painterResource(CoreR.drawable.ic_search), contentDescription = null)
                }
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
            isError = false,
            onServerClick = {},
            onErrorClick = {},
            onRetryClick = {},
            onSearchClick = {},
            onUserClick = {},
        )
    }
}

@Composable
@Preview(showBackground = true)
private fun HomeHeaderErrorPreview() {
    KanapTheme {
        HomeHeader(
            isLoading = false,
            isError = true,
            onServerClick = {},
            onErrorClick = {},
            onRetryClick = {},
            onSearchClick = {},
            onUserClick = {},
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeCarousel(
    items: List<KanapItem>,
    itemsPadding: PaddingValues,
    onAction: (HomeAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val carouselState = rememberCarouselState { items.size }

    Column(modifier = modifier) {
        Row(
            modifier = Modifier.fillMaxWidth().heightIn(min = 42.dp).padding(itemsPadding),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(CoreR.string.home_suggested),
                modifier = Modifier.semantics { heading() },
                style = MaterialTheme.typography.titleMedium,
            )
            Text(
                text =
                    stringResource(
                        CoreR.string.position_of,
                        carouselState.currentItem + 1,
                        items.size,
                    ),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodyMedium,
            )
        }
        Spacer(modifier = Modifier.height(Space.S4))
        BoxWithConstraints {
            val layoutDirection = LocalLayoutDirection.current
            val inset = Space.S24 - Space.S16
            val padding =
                PaddingValues(
                    start =
                        (itemsPadding.calculateStartPadding(layoutDirection) - inset).coerceAtLeast(
                            0.dp,
                        ),
                    end =
                        (itemsPadding.calculateEndPadding(layoutDirection) - inset).coerceAtLeast(
                            0.dp,
                        ),
                )
            val available =
                maxWidth -
                    padding.calculateStartPadding(layoutDirection) -
                    padding.calculateEndPadding(layoutDirection)
            HorizontalMultiBrowseCarousel(
                state = carouselState,
                preferredItemWidth = (available - PeekWidth - Space.S8).coerceAtMost(HeroMaxWidth),
                modifier = Modifier.fillMaxWidth(),
                itemSpacing = Space.S8,
                minSmallItemWidth = PeekWidth,
                maxSmallItemWidth = PeekWidth,
                contentPadding = padding,
            ) { index ->
                HomeCarouselItem(
                    item = items[index],
                    onAction = onAction,
                    modifier =
                        Modifier.height(HeroHeight).maskClip(MaterialTheme.shapes.extraLarge),
                    textAlpha = {
                        val info = carouselItemDrawInfo
                        ((info.size / info.maxSize - 0.8f) / 0.2f).coerceIn(0f, 1f)
                    },
                )
            }
        }
    }
}

private val PeekWidth = 56.dp
private val HeroHeight = 220.dp
private val HeroMaxWidth = 480.dp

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
) {
    val colorStops =
        arrayOf(
            0.0f to Color.Black.copy(alpha = 0.1f),
            0.5f to Color.Black.copy(alpha = 0.5f),
            1f to Color.Black.copy(alpha = 0.6f),
        )

    Box(modifier = modifier.clickable { onAction(HomeAction.OnItemClick(item)) }) {
        AsyncImage(
            model = item.images.backdrop,
            placeholder = ColorPainter(MaterialTheme.colorScheme.surfaceContainer),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawRect(brush = Brush.verticalGradient(colorStops = colorStops))
        }
        Column(
            verticalArrangement = Arrangement.spacedBy(Space.S8),
            modifier =
                Modifier.align(Alignment.BottomStart)
                    .graphicsLayer { alpha = textAlpha() }
                    .padding(horizontal = Space.S24, vertical = Space.S16),
        ) {
            val genres =
                when (item) {
                    is KanapMovie -> item.genres
                    is KanapShow -> item.genres
                    else -> emptyList()
                }
            if (genres.isNotEmpty()) {
                Text(
                    text = genres.joinToString(),
                    color = Color.LightGray,
                    overflow = TextOverflow.Ellipsis,
                    maxLines = 1,
                    style = MaterialTheme.typography.labelMedium,
                )
            }
            Text(
                text = item.name,
                color = Color.White,
                overflow = TextOverflow.Ellipsis,
                maxLines = 2,
                style = MaterialTheme.typography.titleLarge,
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
        Box(modifier = Modifier.fillMaxWidth().height(42.dp).padding(itemsPadding)) {
            Text(
                text = section.name.asString(),
                modifier = Modifier.align(Alignment.CenterStart),
                style = MaterialTheme.typography.titleMedium,
            )
        }
        Spacer(modifier = Modifier.height(Space.S4))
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
        Box(modifier = Modifier.fillMaxWidth().height(42.dp).padding(itemsPadding)) {
            Text(
                text = stringResource(CoreR.string.latest_library, view.view.name),
                modifier = Modifier.align(Alignment.CenterStart),
                style = MaterialTheme.typography.titleMedium,
            )
            IconButton(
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
                modifier = Modifier.align(Alignment.CenterEnd),
            ) {
                Icon(
                    painter = painterResource(CoreR.drawable.ic_arrow_right),
                    contentDescription = stringResource(CoreR.string.show_all, view.view.name),
                )
            }
        }
        Spacer(modifier = Modifier.height(Space.S4))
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
            verticalArrangement = Arrangement.spacedBy(Space.S16),
        ) {
            items(items = state.servers, key = { it.server.id }) { server ->
                ServerSelectionItem(
                    server = server,
                    selected = server.server.id == currentServerId,
                    onClick = { onAction(ServersAction.OnServerClick(server.server.id)) },
                    onClickAddress = { addressId ->
                        onAction(ServersAction.OnAddressClick(addressId = addressId))
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            item(key = "manage") {
                OutlinedButton(
                    onClick = onManage,
                    shapes = ButtonDefaults.shapes(),
                    modifier = Modifier.fillMaxWidth(),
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

@Composable
fun ServerSelectionItem(
    server: ServerWithAddresses,
    selected: Boolean,
    onClick: () -> Unit,
    onClickAddress: (addressId: UUID) -> Unit,
    modifier: Modifier = Modifier,
) {
    OutlinedCard(
        onClick = onClick,
        modifier = modifier,
        enabled = server.server.currentUserId != null,
    ) {
        Column(modifier = Modifier.padding(Space.S16)) {
            Row(modifier = Modifier.height(48.dp)) {
                Box(
                    modifier =
                        Modifier.size(48.dp)
                            .clip(CircleShape)
                            .background(
                                if (selected) MaterialTheme.colorScheme.primaryContainer
                                else Color.Transparent,
                            ),
                ) {
                    Icon(
                        painter = painterResource(CoreR.drawable.ic_server),
                        contentDescription = null,
                        modifier = Modifier.align(Alignment.Center),
                        tint =
                            if (selected) MaterialTheme.colorScheme.onPrimaryContainer
                            else LocalContentColor.current,
                    )
                }
                Spacer(modifier = Modifier.width(Space.S16))
                Column(
                    modifier = Modifier.fillMaxHeight(),
                    verticalArrangement = Arrangement.Center,
                ) {
                    Text(text = server.server.name, style = MaterialTheme.typography.titleMedium)
                    if (!selected || server.addresses.count() < 2) {
                        server.addresses
                            .firstOrNull { it.id == server.server.currentServerAddressId }
                            ?.let { address ->
                                Spacer(
                                    modifier = Modifier.height(Space.S4),
                                )
                                Text(
                                    text = address.address,
                                    style = MaterialTheme.typography.bodyMedium,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                    }
                }
            }
            if (selected && server.addresses.count() > 1) {
                Spacer(modifier = Modifier.height(Space.S8))
                server.addresses.forEach { address ->
                    Box(
                        modifier =
                            Modifier.fillMaxWidth()
                                .clip(RoundedCornerShape(Space.S16))
                                .clickable(onClick = { onClickAddress(address.id) }),
                    ) {
                        Row(
                            modifier = Modifier.padding(all = Space.S16),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier =
                                    Modifier.size(8.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (address.id == server.server.currentServerAddressId)
                                                MaterialTheme.colorScheme.primaryContainer
                                            else Color.Transparent,
                                        ),
                            )
                            Spacer(modifier = Modifier.width(Space.S16))
                            Text(
                                text = address.address,
                                style = MaterialTheme.typography.bodyMedium,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
@Preview
private fun ServerSelectionItemPreview() {
    KanapTheme {
        ServerSelectionItem(
            server =
                ServerWithAddresses(
                    server = dummyServer,
                    addresses = listOf(dummyServerAddress),
                    user = null,
                ),
            selected = false,
            onClick = {},
            onClickAddress = {},
        )
    }
}

@Composable
@Preview
private fun ServerSelectionItemSelectedPreview() {
    KanapTheme {
        ServerSelectionItem(
            server =
                ServerWithAddresses(
                    server = dummyServer,
                    addresses = listOf(dummyServerAddress, dummyServerAddress),
                    user = null,
                ),
            selected = true,
            onClick = {},
            onClickAddress = {},
        )
    }
}
