package app.kanap.tv.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.dropUnlessResumed
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import app.kanap.data.model.CollectionType
import app.kanap.tv.ui.detail.MovieScreen
import app.kanap.tv.ui.detail.SeasonScreen
import app.kanap.tv.ui.detail.ShowScreen
import app.kanap.tv.ui.home.MainScreen
import app.kanap.tv.ui.library.LibraryScreen
import app.kanap.tv.ui.player.PlayerScreen
import app.kanap.tv.ui.settings.SettingsScreen
import app.kanap.tv.ui.setup.AddServerScreen
import app.kanap.tv.ui.setup.LoginScreen
import app.kanap.tv.ui.setup.PermissionScreen
import app.kanap.tv.ui.setup.ServersScreen
import app.kanap.tv.ui.setup.UsersScreen
import app.kanap.tv.ui.setup.WelcomeScreen
import app.kanap.util.navigateOrReuse
import app.kanap.util.resumedAction
import app.kanap.viewmodel.MainState
import app.kanap.viewmodel.setup.PermissionAction
import app.kanap.viewmodel.setup.PermissionViewModel
import java.util.UUID
import org.jellyfin.sdk.model.api.BaseItemKind

@Composable
fun TvRoot(state: MainState) {
    val setupComplete = state.hasServers && state.hasCurrentServer && state.hasCurrentUser

    val startRoute: NavKey =
        when {
            setupComplete -> MainRoute
            state.hasServers && state.hasCurrentServer -> UsersRoute
            state.hasServers -> ServersRoute
            else -> WelcomeRoute
        }

    val backStack = rememberNavBackStack(startRoute)

    // The entry decorators hold the per-entry SavedState and ViewModel stores. They must be
    // hoisted here so the retained state survives the setup/main switch.
    val saveableStateHolderDecorator = rememberSaveableStateHolderNavEntryDecorator<NavKey>()
    val viewModelStoreDecorator = rememberViewModelStoreNavEntryDecorator<NavKey>()
    val entryDecorators =
        remember(saveableStateHolderDecorator, viewModelStoreDecorator) {
            listOf(saveableStateHolderDecorator, viewModelStoreDecorator)
        }

    // Live setup condition: reset the stack when the app enters or leaves the setup flow. The
    // reset happens during composition (rather than in a LaunchedEffect, which only runs after
    // the first frame has been composed) so the first frame of the new mode already shows the
    // right screen.
    val appliedSetupMode = remember { AppliedSetupMode(setupComplete) }
    if (appliedSetupMode.setupComplete != setupComplete) {
        backStack.clear()
        backStack.add(startRoute)
        appliedSetupMode.setupComplete = setupComplete
    }

    // The activity-scoped permission ViewModel is shared by the interstitial and the setup screen.
    val permissionViewModel: PermissionViewModel = viewModel()
    val permissionState by permissionViewModel.state.collectAsStateWithLifecycle()

    // Upgrader interstitial: shown before the home screen until the user decides or
    // dismisses it for this session.
    if (setupComplete && permissionState.showInterstitial) {
        PermissionScreen(
            viewModel = permissionViewModel,
            onDecided = {},
            onBackPressed = { permissionViewModel.onAction(PermissionAction.OnDismiss) },
        )
    } else {
        NavDisplay(
            backStack = backStack,
            onBack = { backStack.removeLastOrNull() },
            entryDecorators = entryDecorators,
            entryProvider =
                entryProvider {
                    tvEntries(
                        backStack = backStack,
                        inMainMode = setupComplete,
                        permissionViewModel = permissionViewModel,
                        permissionApplicable = permissionState.currentRequest != null,
                    )
                },
        )
    }
}

/**
 * Remembers the setup mode that the back stack was last reconciled for. Deliberately not observable
 * state: it is written during composition, which must not schedule recompositions.
 */
private class AppliedSetupMode(var setupComplete: Boolean)

private fun EntryProviderScope<NavKey>.tvEntries(
    backStack: NavBackStack<NavKey>,
    inMainMode: Boolean,
    permissionViewModel: PermissionViewModel,
    permissionApplicable: Boolean,
) {
    val navigate: (NavKey) -> Unit = backStack::add

    @Composable
    fun navigateToMain(): () -> Unit =
        if (inMainMode) {
            // Switching users does not change the setup condition: navigate to Main.
            dropUnlessResumed {
                backStack.clear()
                backStack.add(MainRoute)
            }
        } else {
            // Selecting a user or logging in completes the setup: the live condition switches to
            // Main.
            {}
        }

    @Composable
    fun navigateToLibrary() =
        resumedAction { libraryId: UUID, libraryName: String, libraryType: CollectionType ->
            navigate(
                LibraryRoute(
                    libraryId = libraryId.toString(),
                    libraryName = libraryName,
                    libraryType = libraryType,
                ),
            )
        }

    @Composable
    fun navigateToPlayer(itemKind: BaseItemKind) = resumedAction { itemId: UUID ->
        navigate(PlayerRoute(itemId = itemId.toString(), itemKind = itemKind.serialName))
    }

    @Composable
    fun Settings(indexes: List<Int>) {
        SettingsScreen(
            indexes = indexes,
            navigateToUsers = dropUnlessResumed { navigate(UsersRoute) },
            navigateToServers = dropUnlessResumed { navigate(ServersRoute) },
            navigateToSubSettings =
                resumedAction { subIndexes -> navigate(SettingsSubRoute(indexes = subIndexes)) },
        )
    }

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
                    backStack.removeLastOrNull()
                    navigate(ServersRoute)
                },
        )
    }
    entry<ServersRoute> {
        ServersScreen(
            navigateToUsers = dropUnlessResumed { backStack.navigateOrReuse(UsersRoute) },
            onAddClick = dropUnlessResumed { navigate(AddServerRoute) },
        )
    }
    entry<AddServerRoute> {
        AddServerScreen(onSuccess = dropUnlessResumed { backStack.navigateOrReuse(UsersRoute) })
    }
    entry<UsersRoute> {
        UsersScreen(
            navigateToHome = navigateToMain(),
            onAddClick = dropUnlessResumed { navigate(LoginRoute()) },
            onPublicUserClick =
                resumedAction { username -> navigate(LoginRoute(username = username)) },
        )
    }
    entry<LoginRoute> { key ->
        LoginScreen(
            onSuccess = navigateToMain(),
            onChangeServerClick = dropUnlessResumed { backStack.navigateOrReuse(ServersRoute) },
            prefilledUsername = key.username,
        )
    }
    entry<MainRoute> {
        MainScreen(
            navigateToSettings = dropUnlessResumed { navigate(SettingsRoute) },
            navigateToLibrary = navigateToLibrary(),
            navigateToMovie = resumedAction { itemId -> navigate(MovieRoute(itemId.toString())) },
            navigateToShow = resumedAction { itemId -> navigate(ShowRoute(itemId.toString())) },
            navigateToPlayer =
                resumedAction { itemId, itemKind ->
                    navigate(
                        PlayerRoute(itemId = itemId.toString(), itemKind = itemKind.serialName),
                    )
                },
        )
    }
    entry<LibraryRoute> { key ->
        LibraryScreen(
            libraryId = UUID.fromString(key.libraryId),
            libraryName = key.libraryName,
            libraryType = key.libraryType,
            navigateToLibrary = navigateToLibrary(),
            navigateToMovie = resumedAction { itemId -> navigate(MovieRoute(itemId.toString())) },
            navigateToShow = resumedAction { itemId -> navigate(ShowRoute(itemId.toString())) },
        )
    }
    entry<MovieRoute> { key ->
        MovieScreen(
            movieId = UUID.fromString(key.itemId),
            navigateToPlayer = navigateToPlayer(BaseItemKind.MOVIE),
        )
    }
    entry<ShowRoute> { key ->
        ShowScreen(
            showId = UUID.fromString(key.itemId),
            navigateToSeason =
                resumedAction { itemId -> navigate(SeasonRoute(seasonId = itemId.toString())) },
            navigateToPlayer = navigateToPlayer(BaseItemKind.SERIES),
        )
    }
    entry<SeasonRoute> { key ->
        SeasonScreen(
            seasonId = UUID.fromString(key.seasonId),
            navigateToPlayer = navigateToPlayer(BaseItemKind.SEASON),
        )
    }
    entry<PlayerRoute> { key ->
        PlayerScreen(
            itemId = UUID.fromString(key.itemId),
            itemKind = key.itemKind,
        )
    }
    entry<SettingsRoute> { Settings(indexes = emptyList()) }
    entry<SettingsSubRoute> { key -> Settings(indexes = key.indexes) }
}
