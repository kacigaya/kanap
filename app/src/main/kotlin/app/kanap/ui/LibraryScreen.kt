package app.kanap.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.recalculateWindowInsets
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.DropdownMenuGroup
import androidx.compose.material3.DropdownMenuPopup
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.MenuItemShapes
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SelectableDropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewScreenSizes
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.paging.CombinedLoadStates
import androidx.paging.LoadState
import androidx.paging.PagingData
import androidx.paging.compose.collectAsLazyPagingItems
import androidx.paging.compose.itemKey
import app.kanap.core.R as CoreR
import app.kanap.data.CollectionType
import app.kanap.data.KanapItem
import app.kanap.data.SortBy
import app.kanap.data.SortOrder
import app.kanap.preview.dummyMovies
import app.kanap.viewmodel.LibraryAction
import app.kanap.viewmodel.LibraryState
import app.kanap.viewmodel.LibraryViewModel
import app.kit.theme.Space
import java.util.UUID
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

@Composable
fun LibraryScreen(
    libraryId: UUID,
    libraryName: String,
    libraryType: CollectionType,
    onItemClick: (item: KanapItem) -> Unit,
    navigateBack: () -> Unit,
    viewModel: LibraryViewModel = viewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    var initialLoad by rememberSaveable { mutableStateOf(true) }

    LaunchedEffect(true) {
        viewModel.setup(parentId = libraryId, libraryType = libraryType)
        if (initialLoad) {
            viewModel.loadItems()
            initialLoad = false
        }
    }

    LibraryScreenLayout(
        libraryName = libraryName,
        state = state,
        onAction = { action ->
            when (action) {
                is LibraryAction.OnItemClick -> onItemClick(action.item)
                is LibraryAction.OnBackClick -> navigateBack()
                else -> Unit
            }
            viewModel.onAction(action)
        },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun LibraryScreenLayout(
    libraryName: String,
    state: LibraryState,
    onAction: (LibraryAction) -> Unit,
) {
    val contentPadding = PaddingValues(all = Space.S24)

    val items = state.items.collectAsLazyPagingItems()

    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()

    Scaffold(
        modifier =
            Modifier.fillMaxSize()
                .recalculateWindowInsets()
                .nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            CollapsingTopBar(
                title = libraryName,
                onBack = { onAction(LibraryAction.OnBackClick) },
                scrollBehavior = scrollBehavior,
                actions = {
                    SortMenu(
                        sortBy = state.sortBy,
                        sortOrder = state.sortOrder,
                        onUpdate = { sortBy, sortOrder ->
                            onAction(LibraryAction.ChangeSorting(sortBy, sortOrder))
                        },
                    )
                },
            )
        },
    ) { innerPadding ->
        Column {
            ErrorGroup(
                loadStates = items.loadState,
                isEmpty = items.itemCount == 0,
                onRefresh = { items.refresh() },
                modifier = Modifier.fillMaxWidth().padding(innerPadding),
            )
            LazyVerticalGrid(
                columns = GridCellsAdaptiveWithMinColumns(minSize = 160.dp, minColumns = 2),
                modifier = Modifier.fillMaxSize(),
                contentPadding = contentPadding + innerPadding,
                horizontalArrangement = Arrangement.spacedBy(Space.S24),
                verticalArrangement = Arrangement.spacedBy(Space.S24),
            ) {
                items(count = items.itemCount, key = items.itemKey { it.id }) {
                    val item = items[it]
                    item?.let { item ->
                        ItemCard(
                            item = item,
                            direction = Direction.VERTICAL,
                            onClick = { onAction(LibraryAction.OnItemClick(item)) },
                            modifier = Modifier.animateItem(),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ErrorGroup(
    loadStates: CombinedLoadStates,
    isEmpty: Boolean,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var showErrorDialog by rememberSaveable { mutableStateOf(false) }

    val loadStateError =
        when {
            loadStates.refresh is LoadState.Error -> {
                loadStates.refresh as LoadState.Error
            }
            loadStates.prepend is LoadState.Error -> {
                loadStates.prepend as LoadState.Error
            }
            loadStates.append is LoadState.Error -> {
                loadStates.append as LoadState.Error
            }
            else -> null
        }

    loadStateError?.let {
        if (isEmpty) {
            ErrorMessage(
                onRetryClick = onRefresh,
                onDetailsClick = { showErrorDialog = true },
                modifier = modifier.padding(top = 80.dp),
            )
        } else {
            ErrorCard(
                onShowStacktrace = { showErrorDialog = true },
                onRetryClick = onRefresh,
                modifier = modifier.padding(Space.S24),
            )
        }
        if (showErrorDialog) {
            ErrorDialog(exception = it.error, onDismissRequest = { showErrorDialog = false })
        }
    }
}

@PreviewScreenSizes
@Composable
private fun LibraryScreenLayoutPreview() {
    val items: Flow<PagingData<KanapItem>> = flowOf(PagingData.from(dummyMovies))
    KanapTheme {
        LibraryScreenLayout(
            libraryName = "Movies",
            state = LibraryState(items = items),
            onAction = {},
        )
    }
}

@Composable
private fun SortMenu(
    sortBy: SortBy,
    sortOrder: SortOrder,
    onUpdate: (sortBy: SortBy, sortOrder: SortOrder) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    val options = SortBy.entries.zip(stringArrayResource(CoreR.array.sort_by_options))
    val orders = SortOrder.entries.zip(stringArrayResource(CoreR.array.sort_order_options))

    Box {
        IconButton(onClick = { expanded = true }, shapes = IconButtonDefaults.shapes()) {
            Icon(
                painter = painterResource(CoreR.drawable.ic_arrow_down_up),
                contentDescription = stringResource(CoreR.string.sort_by),
            )
        }
        DropdownMenuPopup(expanded = expanded, onDismissRequest = { expanded = false }) {
            DropdownMenuGroup(shapes = MenuDefaults.groupShape(index = 0, count = 2)) {
                options.forEachIndexed { index, (value, name) ->
                    SortMenuItem(
                        text = name,
                        selected = value == sortBy,
                        shapes = MenuDefaults.itemShape(index = index, count = options.size),
                        onClick = {
                            expanded = false
                            onUpdate(value, sortOrder)
                        },
                    )
                }
            }
            Spacer(modifier = Modifier.height(MenuDefaults.GroupSpacing))
            DropdownMenuGroup(shapes = MenuDefaults.groupShape(index = 1, count = 2)) {
                orders.forEachIndexed { index, (value, name) ->
                    SortMenuItem(
                        text = name,
                        selected = value == sortOrder,
                        shapes = MenuDefaults.itemShape(index = index, count = orders.size),
                        onClick = {
                            expanded = false
                            onUpdate(sortBy, value)
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun SortMenuItem(
    text: String,
    selected: Boolean,
    shapes: MenuItemShapes,
    onClick: () -> Unit,
) {
    SelectableDropdownMenuItem(
        selected = selected,
        onClick = onClick,
        text = { Text(text = text) },
        shapes = shapes,
        trailingContent =
            if (selected) {
                {
                    Icon(
                        painter = painterResource(CoreR.drawable.ic_check),
                        contentDescription = null,
                        modifier = Modifier.size(MenuDefaults.TrailingIconSize),
                    )
                }
            } else {
                null
            },
    )
}
