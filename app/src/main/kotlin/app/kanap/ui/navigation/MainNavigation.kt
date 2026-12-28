package app.kanap.ui.navigation

import android.animation.ValueAnimator
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.FloatingToolbarDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfo
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteItem
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteScaffold
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteType
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation3.runtime.NavEntryDecorator
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.ui.NavDisplay
import androidx.navigationevent.NavigationEventTransitionState
import androidx.navigationevent.compose.LocalNavigationEventDispatcherOwner
import androidx.window.core.layout.WindowSizeClass
import app.kanap.core.R as CoreR
import app.kanap.data.model.KanapItem
import app.kanap.startPlayer
import app.kanap.ui.CollectionRoute
import app.kanap.ui.DownloadsRoute
import app.kanap.ui.EpisodeRoute
import app.kanap.ui.HomeRoute
import app.kanap.ui.MediaRoute
import app.kanap.ui.MovieRoute
import app.kanap.ui.SearchRoute
import app.kanap.ui.SeasonRoute
import app.kanap.ui.SettingsFileEditRoute
import app.kanap.ui.ShowRoute
import app.kanap.ui.components.ArtworkTransitions
import app.kanap.ui.components.LiftMenu
import app.kanap.ui.components.LiftState
import app.kanap.ui.components.LocalArtworkTransitions
import app.kanap.ui.components.LocalBarSpace
import app.kanap.ui.components.LocalItemChanges
import app.kanap.ui.components.LocalLift
import app.kanap.ui.components.LocalNavigationRail
import app.kanap.ui.components.LocalRecede
import app.kanap.ui.components.LocalSnackbar
import app.kanap.ui.components.Recede
import app.kanap.ui.components.StorageSheet
import app.kanap.ui.components.floatingNavBarSpace
import app.kanap.ui.components.storageLocations
import app.kanap.ui.explore.step
import app.kanap.util.ObserveAsEvents
import app.kanap.viewmodel.detail.ItemActionsViewModel
import app.kanap.viewmodel.setup.PermissionViewModel
import app.kit.ui.BackCardTransform
import java.util.UUID
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

private const val STEP_BACK_SCALE = 0.97f
private const val BACK_SETTLE_MILLIS = 500L

private val PUSH =
    fadeIn(tween(300)) togetherWith fadeOut(tween(300)) + scaleOut(targetScale = STEP_BACK_SCALE)

private val POP =
    fadeIn(tween(300)) + scaleIn(initialScale = STEP_BACK_SCALE) togetherWith fadeOut(tween(300))

val homeTab =
    TabBarItem(title = CoreR.string.title_home, icon = CoreR.drawable.ic_home, route = HomeRoute)

val mediaTab =
    TabBarItem(
        title = CoreR.string.title_media,
        icon = CoreR.drawable.ic_library,
        route = MediaRoute,
    )

val downloadsTab =
    TabBarItem(
        title = CoreR.string.title_download,
        icon = CoreR.drawable.ic_download,
        route = DownloadsRoute,
    )

@Composable
internal fun MainNavigation(
    navigationState: NavigationState,
    navigator: Navigator,
    entryDecorators: List<NavEntryDecorator<NavKey>>,
    isOfflineMode: Boolean,
    permissionViewModel: PermissionViewModel,
    permissionApplicable: Boolean,
) {
    val navigationItems =
        when (isOfflineMode) {
            false -> listOf(homeTab, mediaTab, downloadsTab)
            true -> listOf(homeTab, downloadsTab)
        }
    val tabRoutes = navigationItems.map { it.route }

    val topLevelRoute = navigationState.topLevelRoute
    val atTabRoot = navigationState.currentBackStack().last() == topLevelRoute
    var selectingDownloads by remember { mutableStateOf(false) }
    val showBottomBar = atTabRoot && !selectingDownloads && topLevelRoute in tabRoutes

    val snackbar = remember { SnackbarHostState() }

    val wide =
        currentWindowAdaptiveInfo()
            .windowSizeClass
            .isWidthAtLeastBreakpoint(WindowSizeClass.WIDTH_DP_MEDIUM_LOWER_BOUND)
    val showRail = wide && navigationState.currentBackStack().last() !is SettingsFileEditRoute
    val barSpace = if (wide) 0.dp else floatingNavBarSpace()
    var scrolledDown by remember { mutableStateOf(false) }
    val barScroll = remember {
        object : NestedScrollConnection {
            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource,
            ): Offset {
                scrolledDown = compactAfterScroll(scrolledDown, consumed.y, available.y)
                return Offset.Zero
            }
        }
    }
    val compactBar = scrolledDown && !rememberTouchExploration()
    val expandBar = { scrolledDown = false }

    LaunchedEffect(topLevelRoute, showBottomBar) { expandBar() }

    val onTabClick: (TabBarItem) -> Unit = { item -> navigator.navigate(item.route) }
    val openSearch = {
        if (navigationState.currentBackStack().last() != SearchRoute) {
            navigator.navigate(SearchRoute)
        }
    }

    val context = LocalContext.current
    val lift = remember { LiftState() }
    val recede = remember { Recede() }
    val itemActions: ItemActionsViewModel = viewModel()
    val itemChanges by itemActions.changes.collectAsStateWithLifecycle()
    var storageItem by remember { mutableStateOf<KanapItem?>(null) }
    val currentRoute = navigationState.currentBackStack().last()
    LaunchedEffect(currentRoute) { currentRoute.itemId?.let(itemActions::forget) }
    val messageScope = rememberCoroutineScope()
    ObserveAsEvents(itemActions.messages) { message ->
        messageScope.launch { snackbar.showSnackbar(message.asString(context.resources)) }
    }

    val entryProvider = entryProvider {
        mainEntries(
            navigator = navigator,
            permissionViewModel = permissionViewModel,
            permissionApplicable = permissionApplicable,
            onDownloadsSelectingChange = { selectingDownloads = it },
            onContentChange = expandBar,
        )
    }

    NavigationSuiteScaffold(
        navigationItems = {
            navigationItems.forEach { item ->
                NavigationSuiteItem(
                    navigationSuiteType = NavigationSuiteType.WideNavigationRailCollapsed,
                    selected = topLevelRoute == item.route,
                    onClick = { onTabClick(item) },
                    icon = {
                        Icon(
                            painter = painterResource(item.icon),
                            contentDescription = null,
                        )
                    },
                    enabled = item.enabled,
                    label = { Text(text = stringResource(item.title)) },
                )
            }
        },
        navigationSuiteType =
            if (showRail) NavigationSuiteType.WideNavigationRailCollapsed
            else NavigationSuiteType.None,
        primaryActionContent = {
            if (showRail && !isOfflineMode) {
                FloatingActionButton(
                    onClick = openSearch,
                    elevation = FloatingActionButtonDefaults.loweredElevation(),
                ) {
                    Icon(
                        painter = painterResource(CoreR.drawable.ic_search),
                        contentDescription = stringResource(CoreR.string.search),
                    )
                }
            }
        },
    ) {
        Box(modifier = Modifier.fillMaxSize().nestedScroll(barScroll)) {
            CompositionLocalProvider(
                LocalBarSpace provides barSpace,
                LocalNavigationRail provides showRail,
                LocalSnackbar provides snackbar,
                LocalLift provides lift,
                LocalRecede provides recede,
                LocalItemChanges provides itemChanges,
            ) {
                SharedTransitionLayout(modifier = Modifier.stepBack(recede)) {
                    val transitions = remember(this) { ArtworkTransitions(this) }
                    TrackBackGesture(transitions)
                    CompositionLocalProvider(LocalArtworkTransitions provides transitions) {
                        NavDisplay(
                            entries =
                                navigationState.toDecoratedEntries(
                                    withBackCard(entryDecorators) { navigationState.depth },
                                    entryProvider,
                                ),
                            onBack = { navigator.goBack() },
                            transitionSpec = { PUSH },
                            popTransitionSpec = { POP },
                            predictivePopTransitionSpec = { _ -> BackCardTransform },
                        )
                    }
                }
            }
            if (!wide) {
                KanapNavBar(
                    items = navigationItems,
                    selectedRoute = topLevelRoute,
                    visible = showBottomBar,
                    onSelect = { item -> if (compactBar) expandBar() else onTabClick(item) },
                    modifier = Modifier.align(Alignment.BottomCenter),
                    compact = compactBar,
                    onSearch = openSearch.takeUnless { isOfflineMode },
                )
            }
            SnackbarHost(
                hostState = snackbar,
                modifier =
                    Modifier.align(Alignment.BottomCenter)
                        .navigationBarsPadding()
                        .padding(
                            bottom =
                                if (!wide && showBottomBar) {
                                    FloatingToolbarDefaults.ContainerSize +
                                        FloatingToolbarDefaults.ScreenOffset
                                } else {
                                    0.dp
                                },
                        ),
            )
        }
    }

    lift.lifted?.let { lifted ->
        CompositionLocalProvider(
            LocalRecede provides recede,
            LocalItemChanges provides itemChanges,
        ) {
            LiftMenu(
                lifted = lifted,
                onPlay = {
                    itemActions.forget(lifted.item.id)
                    context.startPlayer(lifted.item)
                },
                onFavorite = { itemActions.setFavorite(lifted.item, it) },
                onPlayed = { itemActions.setPlayed(lifted.item, it) },
                onDownload = {
                    if (context.storageLocations().size > 1) storageItem = lifted.item
                    else itemActions.download(lifted.item, 0)
                },
                onDismiss = { lift.lifted = null },
            )
        }
    }
    storageItem?.let { item ->
        StorageSheet(
            onPick = { itemActions.download(item, it) },
            onDismiss = { storageItem = null },
        )
    }
}

@Composable
private fun Modifier.stepBack(recede: Recede): Modifier {
    val amount by
        animateFloatAsState(
            targetValue = if (recede.modals > 0 && ValueAnimator.areAnimatorsEnabled()) 1f else 0f,
            animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec(),
            label = "step back",
        )
    return graphicsLayer {
        val step = amount.coerceIn(0f, 1f)
        scaleX = 1f - (1f - STEP_BACK_SCALE) * step
        scaleY = scaleX
        shape = RoundedCornerShape(28.dp * step)
        clip = step > 0f
    }
}

@Composable
private fun TrackBackGesture(transitions: ArtworkTransitions) {
    val dispatcher =
        checkNotNull(LocalNavigationEventDispatcherOwner.current).navigationEventDispatcher
    LaunchedEffect(dispatcher, transitions) {
        dispatcher.transitionState.collectLatest { state ->
            if (state is NavigationEventTransitionState.InProgress) {
                transitions.backGesture = true
            } else if (transitions.backGesture) {
                delay(BACK_SETTLE_MILLIS)
                transitions.backGesture = false
            }
        }
    }
}

private val NavKey.itemId: UUID?
    get() =
        when (this) {
            is MovieRoute -> movieId
            is ShowRoute -> showId
            is SeasonRoute -> seasonId
            is EpisodeRoute -> episodeId
            is CollectionRoute -> collectionId
            else -> null
        }?.let(UUID::fromString)
