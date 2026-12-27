package app.kanap.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSerializable
import androidx.compose.runtime.setValue
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavEntryDecorator
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.rememberDecoratedNavEntries
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.serialization.NavKeySerializer
import androidx.savedstate.compose.serialization.serializers.MutableStateSerializer
import app.kanap.data.CollectionType
import app.kanap.util.navigateOrReuse
import app.kanap.util.truncateTo
import app.kanap.viewmodel.ExploreList
import kotlinx.serialization.Serializable

@Serializable data object WelcomeRoute : NavKey

@Serializable data object PermissionRoute : NavKey

@Serializable data object ServersRoute : NavKey

@Serializable data object AddServerRoute : NavKey

@Serializable data class ServerAddressesRoute(val serverId: String) : NavKey

@Serializable data object UsersRoute : NavKey

@Serializable data class LoginRoute(val username: String? = null) : NavKey

@Serializable data object HomeRoute : NavKey

@Serializable data object MediaRoute : NavKey

@Serializable data object SearchRoute : NavKey

@Serializable data class SeerrConnectRoute(val address: String = "") : NavKey

@Serializable data class ExploreListRoute(val list: ExploreList) : NavKey

@Serializable data object DownloadsRoute : NavKey

@Serializable
data class LibraryRoute(
    val libraryId: String,
    val libraryName: String,
    val libraryType: CollectionType,
) : NavKey

@Serializable
data class CollectionRoute(val collectionId: String, val collectionName: String) : NavKey

@Serializable data object FavoritesRoute : NavKey

@Serializable data class MovieRoute(val movieId: String) : NavKey

@Serializable data class ShowRoute(val showId: String) : NavKey

@Serializable data class EpisodeRoute(val episodeId: String) : NavKey

@Serializable data class SeasonRoute(val seasonId: String) : NavKey

@Serializable data class PersonRoute(val personId: String) : NavKey

@Serializable data class SettingsRoute(val indexes: List<Int>) : NavKey

@Serializable data class SettingsFileEditRoute(val filePath: String) : NavKey

@Serializable data object AboutRoute : NavKey

@Serializable data object LicensesRoute : NavKey

@Serializable data class LicenseRoute(val component: String, val license: String) : NavKey

/**
 * Create a navigation state that persists config changes and process death.
 *
 * @param startRoute - the start route. The user will exit the app through this route.
 * @param topLevelRoutes - the top level routes, each with its own back stack.
 */
@Composable
fun rememberNavigationState(
    startRoute: NavKey,
    topLevelRoutes: Set<NavKey>,
): NavigationState {
    val topLevelRoute =
        rememberSerializable(
            startRoute,
            topLevelRoutes,
            serializer = MutableStateSerializer(NavKeySerializer()),
        ) {
            mutableStateOf(startRoute)
        }

    // Create a back stack for each top level route.
    val backStacks = topLevelRoutes.associateWith { key -> rememberNavBackStack(key) }

    return remember(startRoute, topLevelRoutes) {
        NavigationState(
            startRoute = startRoute,
            topLevelRoute = topLevelRoute,
            backStacks = backStacks,
        )
    }
}

/**
 * State holder for navigation state. This class does not modify its own state. It is designed to be
 * modified using the [Navigator] class.
 *
 * @param startRoute - the start route. The user will exit the app through this route.
 * @param topLevelRoute - the state object that backs the current top level route.
 * @param backStacks - the back stacks for each top level route.
 */
class NavigationState(
    val startRoute: NavKey,
    topLevelRoute: MutableState<NavKey>,
    val backStacks: Map<NavKey, NavBackStack<NavKey>>,
) {
    var topLevelRoute: NavKey by topLevelRoute

    val depth: Int
        get() = setOf(startRoute, topLevelRoute).sumOf { backStacks[it]?.size ?: 0 }

    /**
     * Convert the navigation state into [NavEntry]s decorated with [entryDecorators].
     *
     * Only the entries of the stacks that are currently in use are returned. The start route's
     * stack is always included so the user can exit the app through it. Even when a top level route
     * is not in use, its state is still retained.
     */
    @Composable
    fun toDecoratedEntries(
        entryDecorators: List<NavEntryDecorator<NavKey>>,
        entryProvider: (NavKey) -> NavEntry<NavKey>,
    ): List<NavEntry<NavKey>> {
        val decoratedEntries = backStacks.mapValues { (_, stack) ->
            rememberDecoratedNavEntries(
                backStack = stack,
                entryDecorators = entryDecorators,
                entryProvider = entryProvider,
            )
        }

        return if (topLevelRoute == startRoute) {
                listOf(startRoute)
            } else {
                listOf(startRoute, topLevelRoute)
            }
            .flatMap { decoratedEntries[it] ?: emptyList() }
    }

    /** Returns the back stack of the currently active top level route. */
    fun currentBackStack(): NavBackStack<NavKey> =
        backStacks[topLevelRoute] ?: error("Stack for $topLevelRoute not found")
}

/** Handles navigation events (forward and back) by updating the [NavigationState]. */
class Navigator(private val state: NavigationState) {
    /**
     * Navigates to [route]. If [route] is a top level route, the active back stack is switched to
     * its stack (state is retained), and the active route returns to its root. Otherwise, [route]
     * is pushed onto the active back stack.
     */
    fun navigate(route: NavKey) {
        if (route in state.backStacks.keys) {
            if (route == state.topLevelRoute) navigateToRoot(route) else state.topLevelRoute = route
        } else {
            state.backStacks[state.topLevelRoute]?.add(route)
        }
    }

    /** Switches to the top level [route], and returns its stack to the root. */
    fun navigateToRoot(route: NavKey) {
        state.backStacks[route]?.truncateTo(1)
        state.topLevelRoute = route
    }

    /**
     * Navigates back. If the active back stack is at its base (a top level route), switches to the
     * start route's stack instead.
     */
    fun goBack() {
        val currentStack =
            state.backStacks[state.topLevelRoute]
                ?: error("Stack for ${state.topLevelRoute} not found")
        val currentRoute = currentStack.last()

        if (currentRoute == state.topLevelRoute) {
            state.topLevelRoute = state.startRoute
        } else {
            currentStack.removeLastOrNull()
        }
    }

    /** Resets all back stacks to their roots and switches to the start route. */
    fun navigateHome() {
        state.backStacks.values.forEach { stack -> stack.truncateTo(1) }
        state.topLevelRoute = state.startRoute
    }

    /**
     * Navigates to [route], reusing an existing instance on the active back stack if present
     * (everything above it is popped). Otherwise, a new instance is pushed.
     */
    fun navigateOrReuse(route: NavKey) {
        val currentStack =
            state.backStacks[state.topLevelRoute]
                ?: error("Stack for ${state.topLevelRoute} not found")
        currentStack.navigateOrReuse(route)
    }
}
