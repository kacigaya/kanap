package app.kanap.ui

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
import androidx.lifecycle.compose.dropUnlessResumed
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavEntryDecorator
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import androidx.navigationevent.NavigationEventTransitionState
import androidx.navigationevent.compose.LocalNavigationEventDispatcherOwner
import androidx.window.core.layout.WindowSizeClass
import app.kanap.core.R as CoreR
import app.kanap.data.CollectionType
import app.kanap.data.KanapBoxSet
import app.kanap.data.KanapCollection
import app.kanap.data.KanapEpisode
import app.kanap.data.KanapFolder
import app.kanap.data.KanapItem
import app.kanap.data.KanapMovie
import app.kanap.data.KanapSeason
import app.kanap.data.KanapShow
import app.kanap.startPlayer
import app.kanap.util.ObserveAsEvents
import app.kanap.util.navigateOrReuse
import app.kanap.util.resumedAction
import app.kanap.viewmodel.ItemActionsViewModel
import app.kanap.viewmodel.PermissionAction
import app.kanap.viewmodel.PermissionViewModel
import app.kit.ui.BackCardPage
import app.kit.ui.BackCardTransform
import app.kit.ui.rememberBackCard
import java.util.UUID
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

private val TOP_LEVEL_ROUTES = setOf(HomeRoute, MediaRoute, DownloadsRoute)
private const val STEP_BACK_SCALE = 0.97f
private const val BACK_SETTLE_MILLIS = 500L
private val FADE = fadeIn(tween(300)) togetherWith fadeOut(tween(300))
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
fun KanapRoot(
    hasServers: Boolean,
    hasCurrentServer: Boolean,
    hasCurrentUser: Boolean,
) {
    val setupComplete = hasServers && hasCurrentServer && hasCurrentUser

    val setupStartRoute: NavKey =
        when {
            hasServers && hasCurrentServer -> UsersRoute
            hasServers -> ServersRoute
            else -> WelcomeRoute
        }

    // Navigation state for both modes is hoisted so that it survives switching between them.
    val setupBackStack = rememberNavBackStack(setupStartRoute)
    val navigationState =
        rememberNavigationState(
            startRoute = HomeRoute,
            topLevelRoutes = TOP_LEVEL_ROUTES,
        )
    val navigator = remember(navigationState) { Navigator(navigationState) }

    // The entry decorators hold the per-entry SavedState and ViewModel stores. They must be
    // hoisted as well, otherwise the retained state would be discarded when switching modes.
    val saveableStateHolderDecorator = rememberSaveableStateHolderNavEntryDecorator<NavKey>()
    val viewModelStoreDecorator = rememberViewModelStoreNavEntryDecorator<NavKey>()
    val entryDecorators =
        remember(saveableStateHolderDecorator, viewModelStoreDecorator) {
            listOf(saveableStateHolderDecorator, viewModelStoreDecorator)
        }

    // Live setup condition: keep the back stacks in a consistent state across mode switches. The
    // stacks are reconciled during composition (rather than in a LaunchedEffect, which only runs
    // after the first frame has been composed) so the first frame of the new mode already shows
    // the right screen.
    val appliedSetupMode = remember { AppliedSetupMode(setupComplete) }
    if (appliedSetupMode.setupComplete != setupComplete) {
        if (setupComplete) {
            // Setup completed: discard the setup flow and land on Home.
            navigator.navigateHome()
        } else {
            // Setup became incomplete: restart the setup flow at the appropriate screen.
            setupBackStack.clear()
            setupBackStack.add(setupStartRoute)
        }
        appliedSetupMode.setupComplete = setupComplete
    }

    // The activity-scoped permission ViewModel is shared by the interstitial and the setup screen.
    val permissionViewModel: PermissionViewModel = viewModel()
    val permissionState by permissionViewModel.state.collectAsStateWithLifecycle()

    if (setupComplete) {
        // Upgrader interstitial: shown before the home screen until the user decides or
        // dismisses it for this session.
        if (permissionState.showInterstitial) {
            PermissionScreen(
                viewModel = permissionViewModel,
                onDecided = {},
                onBackPressed = { permissionViewModel.onAction(PermissionAction.OnDismiss) },
            )
        } else {
            MainNavigation(
                navigationState = navigationState,
                navigator = navigator,
                entryDecorators = entryDecorators,
                isOfflineMode = LocalOfflineMode.current,
                permissionViewModel = permissionViewModel,
                permissionApplicable = permissionState.currentRequest != null,
            )
        }
    } else {
        SetupNavigation(
            backStack = setupBackStack,
            entryDecorators = entryDecorators,
            permissionViewModel = permissionViewModel,
            permissionApplicable = permissionState.currentRequest != null,
        )
    }
}

/**
 * Remembers the setup mode that the back stacks were last reconciled for. Deliberately not
 * observable state: it is written during composition, which must not schedule recompositions.
 */
private class AppliedSetupMode(var setupComplete: Boolean)

@Composable
private fun MainNavigation(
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

@Composable
private fun withBackCard(
    entryDecorators: List<NavEntryDecorator<NavKey>>,
    depth: () -> Int,
): List<NavEntryDecorator<NavKey>> {
    val backCard = rememberBackCard(depth)
    return remember(entryDecorators, backCard) {
        entryDecorators + NavEntryDecorator { entry -> BackCardPage(backCard) { entry.Content() } }
    }
}

@Composable
private fun SetupNavigation(
    backStack: NavBackStack<NavKey>,
    entryDecorators: List<NavEntryDecorator<NavKey>>,
    permissionViewModel: PermissionViewModel,
    permissionApplicable: Boolean,
) {
    val navigate: (NavKey) -> Unit = backStack::add
    val goBack: () -> Unit = { backStack.removeLastOrNull() }
    val navigateOrReuse: (NavKey) -> Unit = backStack::navigateOrReuse

    val entryProvider = entryProvider {
        setupEntries(
            navigate = navigate,
            goBack = goBack,
            navigateOrReuse = navigateOrReuse,
            showBack = backStack.size > 1,
            onSetupComplete = {},
            permissionViewModel = permissionViewModel,
            permissionApplicable = permissionApplicable,
        )
    }

    NavDisplay(
        backStack = backStack,
        onBack = goBack,
        entryDecorators = withBackCard(entryDecorators) { backStack.size },
        entryProvider = entryProvider,
        transitionSpec = { FADE },
        popTransitionSpec = { FADE },
        predictivePopTransitionSpec = { _ -> BackCardTransform },
    )
}

/**
 * Registers the setup flow entries.
 *
 * The same entries serve both the dedicated setup mode and the setup flow reached from the main UI
 * (e.g. via "manage servers" in Settings). [onSetupComplete] captures the difference: in setup mode
 * completing the flow flips the live condition to the main UI (a no-op), while in the main UI it
 * navigates home. It is invoked through the nearest entry's RESUMED guard.
 */
private fun EntryProviderScope<NavKey>.setupEntries(
    navigate: (NavKey) -> Unit,
    goBack: () -> Unit,
    navigateOrReuse: (NavKey) -> Unit,
    showBack: Boolean,
    onSetupComplete: () -> Unit,
    permissionViewModel: PermissionViewModel,
    permissionApplicable: Boolean,
) {
    entry<WelcomeRoute> {
        WelcomeScreen(
            onContinueClick =
                dropUnlessResumed {
                    navigate(if (permissionApplicable) PermissionRoute else ServersRoute)
                },
        )
    }
    entry<PermissionRoute> {
        PermissionScreen(
            viewModel = permissionViewModel,
            onDecided =
                dropUnlessResumed {
                    // Pop the permission entry so back from Servers returns to Welcome.
                    goBack()
                    navigate(ServersRoute)
                },
        )
    }
    entry<ServersRoute> {
        ServersScreen(
            navigateToUsers = dropUnlessResumed { navigateOrReuse(UsersRoute) },
            navigateToAddresses =
                resumedAction { serverId -> navigate(ServerAddressesRoute(serverId)) },
            onAddClick = dropUnlessResumed { navigate(AddServerRoute) },
            onBackClick = dropUnlessResumed { goBack() },
            showBack = showBack,
        )
    }
    entry<AddServerRoute> {
        AddServerScreen(
            onSuccess = dropUnlessResumed { navigateOrReuse(UsersRoute) },
            onBackClick = dropUnlessResumed { goBack() },
        )
    }
    entry<ServerAddressesRoute> { key ->
        ServerAddressesScreen(
            serverId = key.serverId,
            navigateBack = dropUnlessResumed { goBack() },
        )
    }
    entry<UsersRoute> {
        UsersScreen(
            navigateToHome = dropUnlessResumed { onSetupComplete() },
            onChangeServerClick = dropUnlessResumed { navigateOrReuse(ServersRoute) },
            onAddClick = dropUnlessResumed { navigate(LoginRoute()) },
            onBackClick = dropUnlessResumed { goBack() },
            onPublicUserClick =
                resumedAction { username -> navigate(LoginRoute(username = username)) },
            showBack = showBack,
        )
    }
    entry<LoginRoute> { key ->
        LoginScreen(
            onSuccess = dropUnlessResumed { onSetupComplete() },
            onChangeServerClick = dropUnlessResumed { navigateOrReuse(ServersRoute) },
            onBackClick = dropUnlessResumed { goBack() },
            prefilledUsername = key.username,
        )
    }
}

private fun EntryProviderScope<NavKey>.mainEntries(
    navigator: Navigator,
    permissionViewModel: PermissionViewModel,
    permissionApplicable: Boolean,
    onDownloadsSelectingChange: (Boolean) -> Unit,
    onContentChange: () -> Unit,
) {
    setupEntries(
        navigate = navigator::navigate,
        goBack = navigator::goBack,
        navigateOrReuse = navigator::navigateOrReuse,
        showBack = true,
        onSetupComplete = { navigator.navigateHome() },
        permissionViewModel = permissionViewModel,
        permissionApplicable = permissionApplicable,
    )
    entry<HomeRoute> {
        HomeScreen(
            onLibraryClick =
                resumedAction { library ->
                    navigator.navigate(
                        LibraryRoute(
                            libraryId = library.id.toString(),
                            libraryName = library.name,
                            libraryType = library.type,
                        ),
                    )
                },
            onSettingsClick =
                dropUnlessResumed {
                    navigator.navigate(SettingsRoute(indexes = listOf(CoreR.string.title_settings)))
                },
            onManageServers = dropUnlessResumed { navigator.navigate(ServersRoute) },
            onItemClick = resumedAction { item -> navigateToItem(navigator, item) },
        )
    }
    entry<MediaRoute> {
        MediaScreen(
            onItemClick = resumedAction { item -> navigateToItem(navigator, item) },
            onFavoritesClick = dropUnlessResumed { navigator.navigate(FavoritesRoute) },
            navigateToList = resumedAction { list -> navigator.navigate(ExploreListRoute(list)) },
            navigateToConnect =
                resumedAction { address -> navigator.navigate(SeerrConnectRoute(address)) },
            onContentChange = onContentChange,
        )
    }
    entry<SearchRoute> {
        SearchScreen(
            onItemClick = resumedAction { item -> navigateToItem(navigator, item) },
            navigateBack = dropUnlessResumed { navigator.goBack() },
        )
    }
    entry<SeerrConnectRoute> { route ->
        SeerrConnectScreen(
            address = route.address,
            navigateBack = dropUnlessResumed { navigator.goBack() },
        )
    }
    entry<ExploreListRoute> { route ->
        ExploreListScreen(
            list = route.list,
            navigateBack = dropUnlessResumed { navigator.goBack() },
        )
    }
    entry<DownloadsRoute> {
        DownloadsScreen(
            onItemClick =
                resumedAction { item ->
                    navigateToItem(
                        navigator,
                        item,
                    )
                },
            onSelectingChange = onDownloadsSelectingChange,
            onContentChange = onContentChange,
        )
    }
    entry<LibraryRoute> { key ->
        LibraryScreen(
            libraryId = UUID.fromString(key.libraryId),
            libraryName = key.libraryName,
            libraryType = key.libraryType,
            onItemClick = resumedAction { item -> navigateToItem(navigator, item) },
            navigateBack = dropUnlessResumed { navigator.goBack() },
        )
    }
    entry<CollectionRoute> { key ->
        CollectionScreen(
            collectionId = UUID.fromString(key.collectionId),
            collectionName = key.collectionName,
            onItemClick = resumedAction { item -> navigateToItem(navigator, item) },
            navigateBack = dropUnlessResumed { navigator.goBack() },
        )
    }
    entry<FavoritesRoute> {
        FavoritesScreen(
            onItemClick = resumedAction { item -> navigateToItem(navigator, item) },
            navigateBack = dropUnlessResumed { navigator.goBack() },
        )
    }
    entry<MovieRoute> { key ->
        MovieScreen(
            movieId = UUID.fromString(key.movieId),
            navigateBack = dropUnlessResumed { navigator.goBack() },
            navigateHome = dropUnlessResumed { navigator.navigateHome() },
            navigateToPerson =
                resumedAction { personId ->
                    navigator.navigate(PersonRoute(personId = personId.toString()))
                },
        )
    }
    entry<ShowRoute> { key ->
        ShowScreen(
            showId = UUID.fromString(key.showId),
            navigateBack = dropUnlessResumed { navigator.goBack() },
            navigateHome = dropUnlessResumed { navigator.navigateHome() },
            navigateToItem =
                resumedAction { item ->
                    navigateToItem(
                        navigator,
                        item,
                    )
                },
            navigateToPerson =
                resumedAction { personId ->
                    navigator.navigate(PersonRoute(personId = personId.toString()))
                },
        )
    }
    entry<SeasonRoute> { key ->
        SeasonScreen(
            seasonId = UUID.fromString(key.seasonId),
            navigateBack = dropUnlessResumed { navigator.goBack() },
            navigateHome = dropUnlessResumed { navigator.navigateHome() },
            navigateToItem =
                resumedAction { item ->
                    navigateToItem(
                        navigator,
                        item,
                    )
                },
            navigateToSeries =
                resumedAction { seriesId ->
                    navigator.navigateOrReuse(ShowRoute(showId = seriesId.toString()))
                },
        )
    }
    entry<EpisodeRoute> { key ->
        EpisodeScreen(
            episodeId = UUID.fromString(key.episodeId),
            navigateBack = dropUnlessResumed { navigator.goBack() },
            navigateHome = dropUnlessResumed { navigator.navigateHome() },
            navigateToPerson =
                resumedAction { personId ->
                    navigator.navigate(PersonRoute(personId = personId.toString()))
                },
            navigateToSeason =
                resumedAction { seasonId ->
                    navigator.navigateOrReuse(SeasonRoute(seasonId = seasonId.toString()))
                },
        )
    }
    entry<PersonRoute> { key ->
        PersonScreen(
            personId = UUID.fromString(key.personId),
            navigateBack = dropUnlessResumed { navigator.goBack() },
            navigateHome = dropUnlessResumed { navigator.navigateHome() },
            navigateToItem =
                resumedAction { item ->
                    navigateToItem(
                        navigator,
                        item,
                    )
                },
        )
    }
    entry<SettingsRoute> { key ->
        SettingsScreen(
            indexes = key.indexes,
            navigateToSettings =
                resumedAction { indexes -> navigator.navigate(SettingsRoute(indexes = indexes)) },
            navigateToSettingsFileEdit =
                resumedAction { filePath ->
                    navigator.navigate(SettingsFileEditRoute(filePath = filePath))
                },
            navigateToServers = dropUnlessResumed { navigator.navigate(ServersRoute) },
            navigateToUsers = dropUnlessResumed { navigator.navigate(UsersRoute) },
            navigateToAbout = dropUnlessResumed { navigator.navigate(AboutRoute) },
            navigateBack = dropUnlessResumed { navigator.goBack() },
        )
    }
    entry<SettingsFileEditRoute> { key ->
        SettingsFileEditScreen(
            filePath = key.filePath,
            navigateBack = dropUnlessResumed { navigator.goBack() },
        )
    }
    entry<AboutRoute> {
        AboutPage(
            onBack = dropUnlessResumed { navigator.goBack() },
            openLicenses = dropUnlessResumed { navigator.navigate(LicensesRoute) },
        )
    }
    entry<LicensesRoute> {
        LicensesPage(
            onBack = dropUnlessResumed { navigator.goBack() },
            openLicense = resumedAction { route -> navigator.navigate(route) },
        )
    }
    entry<LicenseRoute> { key ->
        LicenseTextPage(route = key, onBack = dropUnlessResumed { navigator.goBack() })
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

private fun navigateToItem(navigator: Navigator, item: KanapItem) {
    when (item) {
        is KanapBoxSet ->
            navigator.navigate(
                CollectionRoute(collectionId = item.id.toString(), collectionName = item.name),
            )
        is KanapMovie -> navigator.navigate(MovieRoute(movieId = item.id.toString()))
        is KanapShow -> navigator.navigate(ShowRoute(showId = item.id.toString()))
        is KanapSeason -> navigator.navigate(SeasonRoute(seasonId = item.id.toString()))
        is KanapEpisode -> navigator.navigate(EpisodeRoute(episodeId = item.id.toString()))
        is KanapCollection ->
            navigator.navigate(
                LibraryRoute(
                    libraryId = item.id.toString(),
                    libraryName = item.name,
                    libraryType = item.type,
                ),
            )
        is KanapFolder ->
            navigator.navigate(
                LibraryRoute(
                    libraryId = item.id.toString(),
                    libraryName = item.name,
                    libraryType = CollectionType.Folders,
                ),
            )
        else -> Unit
    }
}
