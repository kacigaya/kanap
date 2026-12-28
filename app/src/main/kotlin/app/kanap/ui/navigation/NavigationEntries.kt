package app.kanap.ui.navigation

import androidx.lifecycle.compose.dropUnlessResumed
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import app.kanap.core.R as CoreR
import app.kanap.data.model.CollectionType
import app.kanap.data.model.KanapBoxSet
import app.kanap.data.model.KanapCollection
import app.kanap.data.model.KanapEpisode
import app.kanap.data.model.KanapFolder
import app.kanap.data.model.KanapItem
import app.kanap.data.model.KanapMovie
import app.kanap.data.model.KanapSeason
import app.kanap.data.model.KanapShow
import app.kanap.ui.AboutRoute
import app.kanap.ui.AddServerRoute
import app.kanap.ui.CollectionRoute
import app.kanap.ui.DownloadsRoute
import app.kanap.ui.EpisodeRoute
import app.kanap.ui.ExploreListRoute
import app.kanap.ui.FavoritesRoute
import app.kanap.ui.HomeRoute
import app.kanap.ui.LibraryRoute
import app.kanap.ui.LicenseRoute
import app.kanap.ui.LicensesRoute
import app.kanap.ui.LoginRoute
import app.kanap.ui.MediaRoute
import app.kanap.ui.MovieRoute
import app.kanap.ui.PermissionRoute
import app.kanap.ui.PersonRoute
import app.kanap.ui.SearchRoute
import app.kanap.ui.SeasonRoute
import app.kanap.ui.SeerrConnectRoute
import app.kanap.ui.ServerAddressesRoute
import app.kanap.ui.ServersRoute
import app.kanap.ui.SettingsFileEditRoute
import app.kanap.ui.SettingsRoute
import app.kanap.ui.ShowRoute
import app.kanap.ui.UsersRoute
import app.kanap.ui.WelcomeRoute
import app.kanap.ui.detail.EpisodeScreen
import app.kanap.ui.detail.MovieScreen
import app.kanap.ui.detail.PersonScreen
import app.kanap.ui.detail.SeasonScreen
import app.kanap.ui.detail.ShowScreen
import app.kanap.ui.downloads.DownloadsScreen
import app.kanap.ui.explore.ExploreListScreen
import app.kanap.ui.explore.SeerrConnectScreen
import app.kanap.ui.home.HomeScreen
import app.kanap.ui.library.CollectionScreen
import app.kanap.ui.library.FavoritesScreen
import app.kanap.ui.library.LibraryScreen
import app.kanap.ui.library.MediaScreen
import app.kanap.ui.search.SearchScreen
import app.kanap.ui.settings.AboutPage
import app.kanap.ui.settings.LicenseTextPage
import app.kanap.ui.settings.LicensesPage
import app.kanap.ui.settings.SettingsFileEditScreen
import app.kanap.ui.settings.SettingsScreen
import app.kanap.ui.setup.AddServerScreen
import app.kanap.ui.setup.LoginScreen
import app.kanap.ui.setup.PermissionScreen
import app.kanap.ui.setup.ServerAddressesScreen
import app.kanap.ui.setup.ServersScreen
import app.kanap.ui.setup.UsersScreen
import app.kanap.ui.setup.WelcomeScreen
import app.kanap.util.navigateOrReuse
import app.kanap.util.resumedAction
import app.kanap.viewmodel.setup.PermissionViewModel
import java.util.UUID

/**
 * Registers the setup flow entries.
 *
 * The same entries serve both the dedicated setup mode and the setup flow reached from the main UI
 * (e.g. via "manage servers" in Settings). [onSetupComplete] captures the difference: in setup mode
 * completing the flow flips the live condition to the main UI (a no-op), while in the main UI it
 * navigates home. It is invoked through the nearest entry's RESUMED guard.
 */
internal fun EntryProviderScope<NavKey>.setupEntries(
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

internal fun EntryProviderScope<NavKey>.mainEntries(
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
