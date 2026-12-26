package app.kanap.ui

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.FloatingToolbarDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SearchBarState
import androidx.compose.material3.SearchBarValue
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfo
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteItem
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteScaffold
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteScaffoldDefaults
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteType
import androidx.compose.material3.adaptive.navigationsuite.rememberNavigationSuiteScaffoldState
import androidx.compose.material3.rememberSearchBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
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
import app.kanap.util.navigateOrReuse
import app.kanap.util.resumedAction
import app.kanap.viewmodel.PermissionAction
import app.kanap.viewmodel.PermissionViewModel
import app.kit.ui.BackCardPage
import app.kit.ui.BackCardTransform
import app.kit.ui.FloatingNavBar
import app.kit.ui.rememberBackCard
import java.util.UUID
import kotlinx.coroutines.launch
import kotlinx.serialization.json.add

private val TOP_LEVEL_ROUTES = setOf(HomeRoute, MediaRoute, ExploreRoute, DownloadsRoute)
private val GLOBAL_TRANSITION_SPEC = fadeIn(tween(300)) togetherWith fadeOut(tween(300))

data class TabBarItem(
    @param:StringRes val title: Int,
    @param:DrawableRes val icon: Int,
    val route: NavKey,
    val enabled: Boolean = true,
)

val homeTab =
    TabBarItem(title = CoreR.string.title_home, icon = CoreR.drawable.ic_home, route = HomeRoute)

val mediaTab =
    TabBarItem(
        title = CoreR.string.title_media,
        icon = CoreR.drawable.ic_library,
        route = MediaRoute,
    )

val exploreTab =
    TabBarItem(
        title = CoreR.string.title_explore,
        icon = CoreR.drawable.ic_compass,
        route = ExploreRoute,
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

    val searchBarState = rememberSearchBarState()
    val exploreSearchBarState = rememberSearchBarState()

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
                searchBarState = searchBarState,
                exploreSearchBarState = exploreSearchBarState,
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
    searchBarState: SearchBarState,
    exploreSearchBarState: SearchBarState,
    permissionViewModel: PermissionViewModel,
    permissionApplicable: Boolean,
) {
    val scope = rememberCoroutineScope()

    val navigationItems =
        when (isOfflineMode) {
            false -> listOf(homeTab, mediaTab, exploreTab, downloadsTab)
            true -> listOf(homeTab, downloadsTab)
        }
    val tabRoutes = navigationItems.map { it.route }

    val topLevelRoute = navigationState.topLevelRoute
    val atTabRoot = navigationState.currentBackStack().last() == topLevelRoute
    val showBottomBar =
        atTabRoot &&
            topLevelRoute in tabRoutes &&
            searchBarState.targetValue != SearchBarValue.Expanded &&
            exploreSearchBarState.targetValue != SearchBarValue.Expanded

    // Each search bar belongs to its tab: collapse it when the active top level route changes away
    // from the tab (e.g. via the home button on a detail screen) so that the bottom bar is shown
    // again.
    LaunchedEffect(topLevelRoute) {
        if (topLevelRoute != MediaRoute && searchBarState.targetValue == SearchBarValue.Expanded) {
            scope.launch { searchBarState.animateToCollapsed() }
        }
        if (
            topLevelRoute != ExploreRoute &&
                exploreSearchBarState.targetValue == SearchBarValue.Expanded
        ) {
            scope.launch { exploreSearchBarState.animateToCollapsed() }
        }
    }

    val navigationSuiteScaffoldState = rememberNavigationSuiteScaffoldState()
    val snackbar = remember { SnackbarHostState() }

    LaunchedEffect(showBottomBar) {
        if (showBottomBar) {
            navigationSuiteScaffoldState.show()
        } else {
            navigationSuiteScaffoldState.hide()
        }
    }

    val windowAdaptiveInfo = currentWindowAdaptiveInfo()
    val customNavSuiteType =
        with(windowAdaptiveInfo) {
            if (
                windowSizeClass.isWidthAtLeastBreakpoint(
                    WindowSizeClass.WIDTH_DP_EXPANDED_LOWER_BOUND,
                )
            ) {
                NavigationSuiteType.WideNavigationRailCollapsed
            } else {
                NavigationSuiteScaffoldDefaults.navigationSuiteType(this)
            }
        }

    val floatingBar =
        customNavSuiteType == NavigationSuiteType.NavigationBar ||
            customNavSuiteType == NavigationSuiteType.ShortNavigationBarCompact ||
            customNavSuiteType == NavigationSuiteType.ShortNavigationBarMedium
    val barSpace = if (floatingBar) floatingNavBarSpace() else 0.dp

    val onTabClick: (TabBarItem) -> Unit = { item ->
        if (item.route == MediaRoute && topLevelRoute == MediaRoute) {
            scope.launch { searchBarState.animateToExpanded() }
        }
        navigator.navigate(item.route)
    }

    val entryProvider = entryProvider {
        mainEntries(
            navigator = navigator,
            onSearchClick = {
                scope.launch { searchBarState.animateToExpanded() }
                navigator.navigate(MediaRoute)
            },
            searchBarState = searchBarState,
            exploreSearchBarState = exploreSearchBarState,
            permissionViewModel = permissionViewModel,
            permissionApplicable = permissionApplicable,
        )
    }

    NavigationSuiteScaffold(
        navigationItems = {
            navigationItems.forEach { item ->
                NavigationSuiteItem(
                    navigationSuiteType = customNavSuiteType,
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
        navigationSuiteType = if (floatingBar) NavigationSuiteType.None else customNavSuiteType,
        state = navigationSuiteScaffoldState,
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            CompositionLocalProvider(
                LocalBarSpace provides barSpace,
                LocalSnackbar provides snackbar,
            ) {
                NavDisplay(
                    entries =
                        navigationState.toDecoratedEntries(
                            withBackCard(entryDecorators) { navigationState.depth },
                            entryProvider,
                        ),
                    onBack = { navigator.goBack() },
                    transitionSpec = { GLOBAL_TRANSITION_SPEC },
                    popTransitionSpec = { GLOBAL_TRANSITION_SPEC },
                    predictivePopTransitionSpec = { _ -> BackCardTransform },
                )
            }
            if (floatingBar) {
                KanapNavBar(
                    items = navigationItems,
                    selectedRoute = topLevelRoute,
                    visible = showBottomBar,
                    onSelect = onTabClick,
                    modifier = Modifier.align(Alignment.BottomCenter),
                )
            }
            SnackbarHost(
                hostState = snackbar,
                modifier =
                    Modifier.align(Alignment.BottomCenter)
                        .navigationBarsPadding()
                        .padding(
                            bottom =
                                if (floatingBar && showBottomBar) {
                                    FloatingToolbarDefaults.ContainerSize +
                                        FloatingToolbarDefaults.ScreenOffset
                                } else {
                                    0.dp
                                },
                        ),
            )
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
private fun floatingNavBarSpace(): Dp =
    FloatingToolbarDefaults.ContainerSize +
        FloatingToolbarDefaults.ScreenOffset +
        WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

@Composable
internal fun KanapNavBar(
    items: List<TabBarItem>,
    selectedRoute: NavKey,
    visible: Boolean,
    onSelect: (TabBarItem) -> Unit,
    modifier: Modifier = Modifier,
) {
    val surface = MaterialTheme.colorScheme.surface
    val spatial = MaterialTheme.motionScheme.defaultSpatialSpec<IntOffset>()
    val effects = MaterialTheme.motionScheme.defaultEffectsSpec<Float>()
    AnimatedVisibility(
        visible = visible,
        modifier = modifier,
        enter = slideInVertically(spatial) { it } + fadeIn(effects),
        exit = slideOutVertically(spatial) { it } + fadeOut(effects),
    ) {
        Box(
            modifier =
                Modifier.fillMaxWidth()
                    .height(floatingNavBarSpace())
                    .background(
                        Brush.verticalGradient(
                            0f to surface.copy(alpha = 0f),
                            0.6f to surface.copy(alpha = 0.45f),
                            1f to surface.copy(alpha = 0.75f),
                        ),
                    ),
            contentAlignment = Alignment.TopCenter,
        ) {
            FloatingNavBar(
                tabs =
                    items.map { item ->
                        Triple(item, stringResource(item.title)) {
                            Icon(painterResource(item.icon), contentDescription = null)
                        }
                    },
                selected = items.firstOrNull { it.route == selectedRoute },
                onSelect = onSelect,
            )
        }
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
        transitionSpec = { GLOBAL_TRANSITION_SPEC },
        popTransitionSpec = { GLOBAL_TRANSITION_SPEC },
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
    onSearchClick: () -> Unit,
    searchBarState: SearchBarState,
    exploreSearchBarState: SearchBarState,
    permissionViewModel: PermissionViewModel,
    permissionApplicable: Boolean,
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
            onSearchClick = dropUnlessResumed { onSearchClick() },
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
            searchBarState = searchBarState,
        )
    }
    entry<ExploreRoute> {
        ExploreScreen(
            navigateToList = resumedAction { list -> navigator.navigate(ExploreListRoute(list)) },
            onItemClick = resumedAction { item -> navigateToItem(navigator, item) },
            searchBarState = exploreSearchBarState,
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
