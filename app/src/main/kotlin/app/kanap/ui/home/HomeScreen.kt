package app.kanap.ui.home

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SheetValue
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.isTraversalGroup
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.traversalIndex
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewScreenSizes
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.core.view.isVisible
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import app.kanap.core.R as CoreR
import app.kanap.data.model.HomeItem
import app.kanap.data.model.HomeSection
import app.kanap.data.model.KanapCollection
import app.kanap.data.model.KanapEpisode
import app.kanap.data.model.KanapImages
import app.kanap.data.model.KanapItem
import app.kanap.preview.dummyHomeSection
import app.kanap.preview.dummyHomeSuggestions
import app.kanap.preview.dummyHomeView
import app.kanap.preview.dummyServer
import app.kanap.startPlayer
import app.kanap.ui.components.Direction
import app.kanap.ui.components.ErrorBanner
import app.kanap.ui.components.ItemCard
import app.kanap.ui.components.LocalBarSpace
import app.kanap.ui.components.RevealErrorBanner
import app.kanap.ui.components.SectionHeader
import app.kanap.ui.components.ShowAllButton
import app.kanap.ui.components.TopFade
import app.kanap.ui.components.number
import app.kanap.ui.components.rememberSafePadding
import app.kanap.ui.components.timeLeftText
import app.kanap.ui.theme.KanapTheme
import app.kanap.viewmodel.HomeAction
import app.kanap.viewmodel.HomeState
import app.kanap.viewmodel.HomeViewModel
import app.kit.theme.Space
import app.kit.ui.RefreshBox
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
