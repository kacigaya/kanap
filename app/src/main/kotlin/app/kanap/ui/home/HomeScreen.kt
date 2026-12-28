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
import androidx.compose.runtime.SideEffect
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
import app.kanap.data.model.HomeSection
import app.kanap.data.model.KanapCollection
import app.kanap.data.model.KanapEpisode
import app.kanap.data.model.KanapImages
import app.kanap.data.model.KanapItem
import app.kanap.data.model.View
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
                is HomeAction.OnRetryClick -> viewModel.loadData()
            }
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
    SideEffect {
        val scrolled = listState.firstVisibleItemIndex + listState.firstVisibleItemScrollOffset
        if (scrolled == 0) listState.requestScrollToItem(0)
    }
    RevealErrorBanner(
        hasError = state.error != null,
        firstVisibleItem = { listState.firstVisibleItemIndex },
        scrollToTop = { listState.requestScrollToItem(0) },
    )
    val hasRows =
        state.suggestionsSection != null ||
            state.resumeSection != null ||
            state.nextUpSection != null ||
            state.views.isNotEmpty()
    var pulled by remember { mutableStateOf(false) }
    var requested by remember { mutableStateOf(false) }
    LaunchedEffect(state.isLoading) {
        if (!state.isLoading) {
            pulled = false
            requested = false
        }
    }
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
                            onRetryClick = {
                                requested = true
                                onAction(HomeAction.OnRetryClick)
                            },
                            modifier = Modifier.padding(itemsPadding).animateItem(),
                        )
                    }
                }
                fun section(section: HomeSection?, resumable: Boolean) {
                    if (section == null) return
                    item(key = section.id) {
                        HomeRow(
                            title = section.name.asString(),
                            items = section.items,
                            itemsPadding = itemsPadding,
                            onAction = onAction,
                            modifier = Modifier.animateItem(),
                            resumable = resumable,
                        )
                    }
                }
                section(state.resumeSection, resumable = true)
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
                section(state.nextUpSection, resumable = false)
                items(state.views, key = { it.id }) { library ->
                    HomeRow(
                        title = stringResource(CoreR.string.latest_library, library.name),
                        items = library.items,
                        itemsPadding = itemsPadding,
                        onAction = onAction,
                        modifier = Modifier.animateItem(),
                        library = library,
                    )
                }
            }
        }
        TopFade {
            listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 0
        }
    }

    HomeHeader(
        isLoading = state.isLoading && !pulled && (requested || !hasRows),
        onServerClick = { showServerSelectionBottomSheet = true },
        onUserClick = { onAction(HomeAction.OnSettingsClick) },
        modifier = Modifier.padding(start = paddingStart, top = paddingTop, end = paddingEnd),
    )

    if (showServerSelectionBottomSheet) {
        ServerSelectionBottomSheet(
            currentServerId = state.server?.id ?: "",
            onUpdate = {
                requested = true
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
    content: @Composable () -> Unit,
) {
    FilledIconButton(
        onClick = onClick,
        modifier = Modifier.size(56.dp).semantics { contentDescription = description },
        shape = CircleShape,
        colors =
            IconButtonDefaults.filledIconButtonColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                contentColor = MaterialTheme.colorScheme.onSurface,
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
private fun HomeRow(
    title: String,
    items: List<KanapItem>,
    itemsPadding: PaddingValues,
    onAction: (HomeAction) -> Unit,
    modifier: Modifier = Modifier,
    resumable: Boolean = false,
    library: View? = null,
) {
    Column(modifier = modifier) {
        SectionHeader(title = title, modifier = Modifier.padding(itemsPadding)) {
            library?.let { view ->
                ShowAllButton(
                    title = view.name,
                    onClick = {
                        onAction(
                            HomeAction.OnLibraryClick(
                                KanapCollection(
                                    id = view.id,
                                    name = view.name,
                                    images = KanapImages(),
                                    type = view.type,
                                ),
                            ),
                        )
                    },
                )
            }
        }
        LazyRow(
            contentPadding = itemsPadding,
            horizontalArrangement = Arrangement.spacedBy(Space.S24),
        ) {
            items(items, key = { it.id }) { item ->
                if (resumable) {
                    ResumeCard(item = item, onAction = onAction)
                } else {
                    ItemCard(
                        item = item,
                        direction =
                            if (library == null) Direction.HORIZONTAL else Direction.VERTICAL,
                        showSeriesName = library != null,
                        onClick = { onAction(HomeAction.OnItemClick(item)) },
                    )
                }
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
