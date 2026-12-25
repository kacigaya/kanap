package app.kanap.tv.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.dropUnlessResumed
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import app.kanap.data.CollectionType
import app.kanap.data.KanapSeason
import app.kanap.util.navigateOrReuse
import app.kanap.util.resumedAction
import app.kanap.viewmodel.PermissionAction
import app.kanap.viewmodel.PermissionViewModel
import java.util.UUID
import kotlinx.serialization.Serializable
import org.jellyfin.sdk.model.api.BaseItemKind

@Composable
fun TvRoot(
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

    val backStack = rememberNavBackStack(if (setupComplete) MainRoute else setupStartRoute)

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
        backStack.add(if (setupComplete) MainRoute else setupStartRoute)
        appliedSetupMode.setupComplete = setupComplete
    }

    val navigate: (NavKey) -> Unit = backStack::add
    val navigateToMain: () -> Unit = {
        backStack.clear()
        backStack.add(MainRoute)
    }
    val navigateOrReuse: (NavKey) -> Unit = backStack::navigateOrReuse
    val goBack: () -> Unit = { backStack.removeLastOrNull() }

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
                        inMainMode = setupComplete,
                        navigate = navigate,
                        navigateToMain = navigateToMain,
                        navigateOrReuse = navigateOrReuse,
                        goBack = goBack,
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
    inMainMode: Boolean,
    navigate: (NavKey) -> Unit,
    navigateToMain: () -> Unit,
    navigateOrReuse: (NavKey) -> Unit,
    goBack: () -> Unit,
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
            onAddClick = dropUnlessResumed { navigate(AddServerRoute) },
        )
    }
    entry<AddServerRoute> {
        AddServerScreen(onSuccess = dropUnlessResumed { navigateOrReuse(UsersRoute) })
    }
    entry<UsersRoute> {
        UsersScreen(
            navigateToHome =
                if (inMainMode) {
                    // Switching users does not change the setup condition: navigate to Main.
                    dropUnlessResumed { navigateToMain() }
                } else {
                    // Selecting a user completes the setup: the live condition switches to Main.
                    {}
                },
            onChangeServerClick = dropUnlessResumed { navigateOrReuse(ServersRoute) },
            onAddClick = dropUnlessResumed { navigate(LoginRoute()) },
            onPublicUserClick =
                resumedAction { username -> navigate(LoginRoute(username = username)) },
        )
    }
    entry<LoginRoute> { key ->
        LoginScreen(
            onSuccess =
                if (inMainMode) {
                    dropUnlessResumed { navigateToMain() }
                } else {
                    // A successful login completes the setup: the live condition switches to Main.
                    {}
                },
            onChangeServerClick = dropUnlessResumed { navigateOrReuse(ServersRoute) },
            prefilledUsername = key.username,
        )
    }
    entry<MainRoute> {
        MainScreen(
            navigateToSettings = dropUnlessResumed { navigate(SettingsRoute) },
            navigateToLibrary =
                resumedAction { libraryId, libraryName, libraryType ->
                    navigate(
                        LibraryRoute(
                            libraryId = libraryId.toString(),
                            libraryName = libraryName,
                            libraryType = libraryType,
                        ),
                    )
                },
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
            navigateToLibrary =
                resumedAction { libraryId, libraryName, libraryType ->
                    navigate(
                        LibraryRoute(
                            libraryId = libraryId.toString(),
                            libraryName = libraryName,
                            libraryType = libraryType,
                        ),
                    )
                },
            navigateToMovie = resumedAction { itemId -> navigate(MovieRoute(itemId.toString())) },
            navigateToShow = resumedAction { itemId -> navigate(ShowRoute(itemId.toString())) },
        )
    }
    entry<MovieRoute> { key ->
        MovieScreen(
            movieId = UUID.fromString(key.itemId),
            navigateToPlayer =
                resumedAction { itemId ->
                    navigate(
                        PlayerRoute(
                            itemId = itemId.toString(),
                            itemKind = BaseItemKind.MOVIE.serialName,
                        ),
                    )
                },
        )
    }
    entry<ShowRoute> { key ->
        ShowScreen(
            showId = UUID.fromString(key.itemId),
            navigateToItem =
                resumedAction { item ->
                    when (item) {
                        is KanapSeason -> navigate(SeasonRoute(seasonId = item.id.toString()))
                        else -> Unit
                    }
                },
            navigateToPlayer =
                resumedAction { itemId ->
                    navigate(
                        PlayerRoute(
                            itemId = itemId.toString(),
                            itemKind = BaseItemKind.SERIES.serialName,
                        ),
                    )
                },
        )
    }
    entry<SeasonRoute> { key ->
        SeasonScreen(
            seasonId = UUID.fromString(key.seasonId),
            navigateToPlayer =
                resumedAction { itemId ->
                    navigate(
                        PlayerRoute(
                            itemId = itemId.toString(),
                            itemKind = BaseItemKind.SEASON.serialName,
                        ),
                    )
                },
        )
    }
    entry<PlayerRoute> { key ->
        PlayerScreen(
            itemId = UUID.fromString(key.itemId),
            itemKind = key.itemKind,
            startFromBeginning = false,
        )
    }
    entry<SettingsRoute> {
        SettingsScreen(
            navigateToUsers = dropUnlessResumed { navigate(UsersRoute) },
            navigateToServers = dropUnlessResumed { navigate(ServersRoute) },
            navigateToSubSettings =
                resumedAction { indexes -> navigate(SettingsSubRoute(indexes = indexes)) },
        )
    }
    entry<SettingsSubRoute> { key ->
        SettingsSubScreen(
            indexes = key.indexes,
            navigateToUsers = dropUnlessResumed { navigate(UsersRoute) },
            navigateToServers = dropUnlessResumed { navigate(ServersRoute) },
            navigateToSubSettings =
                resumedAction { indexes -> navigate(SettingsSubRoute(indexes = indexes)) },
        )
    }
}

@Serializable data object WelcomeRoute : NavKey

@Serializable data object PermissionRoute : NavKey

@Serializable data object ServersRoute : NavKey

@Serializable data object AddServerRoute : NavKey

@Serializable data object UsersRoute : NavKey

@Serializable data class LoginRoute(val username: String? = null) : NavKey

@Serializable data object MainRoute : NavKey

@Serializable
data class LibraryRoute(
    val libraryId: String,
    val libraryName: String,
    val libraryType: CollectionType,
) : NavKey

@Serializable data class MovieRoute(val itemId: String) : NavKey

@Serializable data class ShowRoute(val itemId: String) : NavKey

@Serializable data class SeasonRoute(val seasonId: String) : NavKey

@Serializable data class PlayerRoute(val itemId: String, val itemKind: String) : NavKey

@Serializable data object SettingsRoute : NavKey

@Serializable data class SettingsSubRoute(val indexes: List<Int>) : NavKey
