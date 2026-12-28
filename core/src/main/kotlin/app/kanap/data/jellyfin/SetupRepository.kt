package app.kanap.data.jellyfin

import app.kanap.core.R
import app.kanap.data.AppPreferences
import app.kanap.data.database.ServerDatabaseDao
import app.kanap.data.model.ExceptionUiText
import app.kanap.data.model.ExceptionUiTexts
import app.kanap.data.model.Server
import app.kanap.data.model.ServerAddress
import app.kanap.data.model.ServerWithAddresses
import app.kanap.data.model.UiText
import app.kanap.data.model.User
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import org.jellyfin.sdk.api.client.extensions.authenticationApi
import org.jellyfin.sdk.api.client.extensions.brandingApi
import org.jellyfin.sdk.api.client.extensions.imageApi
import org.jellyfin.sdk.api.client.extensions.userApi
import org.jellyfin.sdk.discovery.RecommendedServerInfo
import org.jellyfin.sdk.discovery.RecommendedServerInfoScore
import org.jellyfin.sdk.discovery.RecommendedServerIssue
import org.jellyfin.sdk.model.api.AuthenticateUserByName
import org.jellyfin.sdk.model.api.AuthenticationResult
import org.jellyfin.sdk.model.api.QuickConnectDto
import org.jellyfin.sdk.model.api.QuickConnectResult
import org.jellyfin.sdk.model.api.ServerDiscoveryInfo
import timber.log.Timber

class SetupRepository(
    private val jellyfinApi: JellyfinApi,
    private val database: ServerDatabaseDao,
    private val appPreferences: AppPreferences,
) {
    private val api = jellyfinApi.api

    fun discoverServers(): Flow<ServerDiscoveryInfo> =
        jellyfinApi.jellyfin.discovery.discoverLocalServers()

    suspend fun getServers(): List<ServerWithAddresses> = database.getServersWithAddresses()

    suspend fun getCurrentServer(): Server? =
        appPreferences.getValue(appPreferences.currentServer)?.let { database.getServer(it) }

    suspend fun deleteServer(serverId: String) {
        database.getUsers(serverId).forEach { user ->
            appPreferences.setValue(appPreferences.seerrSession(user.id), null)
            appPreferences.setValue(appPreferences.recentSearches(user.id), null)
        }
        database.deleteServer(serverId)
    }

    suspend fun getIsQuickConnectEnabled(): Boolean =
        withContext(Dispatchers.IO) { api.authenticationApi.getQuickConnectEnabled().content }

    suspend fun initiateQuickConnect(): QuickConnectResult =
        withContext(Dispatchers.IO) { api.authenticationApi.initiateQuickConnect().content }

    suspend fun getQuickConnectState(secret: String): QuickConnectResult =
        withContext(Dispatchers.IO) { api.authenticationApi.getQuickConnectState(secret).content }

    suspend fun setCurrentServer(serverId: String) {
        val serverWithAddressAndUser = database.getServerWithAddressAndUser(serverId) ?: return
        val serverAddress = serverWithAddressAndUser.address ?: return
        val user = serverWithAddressAndUser.user

        api.update(baseUrl = serverAddress.address, accessToken = user?.accessToken)
        jellyfinApi.userId = user?.id
    }

    suspend fun addServer(address: String): Server {
        // Check if address is not blank
        if (address.isBlank()) {
            throw ExceptionUiText(
                UiText.StringResource(R.string.add_server_error_empty_address),
            )
        }

        val servers =
            jellyfinApi.jellyfin.discovery
                .getRecommendedServers(address, RecommendedServerInfoScore.OK)
                .groupBy { it.score }
        val goodServers =
            servers[RecommendedServerInfoScore.GREAT] ?: servers[RecommendedServerInfoScore.GOOD]
        if (goodServers != null) return saveServerInDatabase(goodServers.first())
        val okServers =
            servers[RecommendedServerInfoScore.OK]
                ?: throw ExceptionUiText(
                    UiText.StringResource(R.string.add_server_error_not_found),
                )
        throw ExceptionUiTexts(okServers.first().issues.map { it.toUiText() })
    }

    private suspend fun saveServerInDatabase(recommendedServerInfo: RecommendedServerInfo): Server {
        val serverInfo =
            recommendedServerInfo.systemInfo.getOrNull()
                ?: throw ExceptionUiText(
                    UiText.StringResource(R.string.add_server_error_no_id),
                )

        Timber.d("Connecting to server: ${serverInfo.serverName}")

        val serverAddress =
            ServerAddress(
                id = UUID.randomUUID(),
                serverId = serverInfo.id!!,
                address = recommendedServerInfo.address,
            )
        val serverInDatabase = database.getServer(serverAddress.serverId)

        // Check if server is already in the database
        // If so only add a new address to that server if it's different
        val server =
            if (serverInDatabase != null) {
                val addresses = database.getServerWithAddresses(serverInDatabase.id).addresses
                // If address is not in database, add it
                if (addresses.none { it.address == serverAddress.address }) {
                    database.insertServerAddress(serverAddress)
                }
                serverInDatabase
            } else {
                val server =
                    Server(
                        id = serverAddress.serverId,
                        name = serverInfo.serverName!!,
                        currentServerAddressId = serverAddress.id,
                        currentUserId = null,
                    )

                database.insertServer(server)
                database.insertServerAddress(serverAddress)
                server
            }

        api.update(baseUrl = serverAddress.address, accessToken = null)

        return server
    }

    private fun RecommendedServerIssue.toUiText(): UiText =
        when (this) {
            is RecommendedServerIssue.OutdatedServerVersion ->
                UiText.StringResource(R.string.add_server_error_outdated, version)
            is RecommendedServerIssue.InvalidProductName ->
                UiText.StringResource(R.string.add_server_error_not_jellyfin, productName ?: "")
            is RecommendedServerIssue.UnsupportedServerVersion ->
                UiText.StringResource(R.string.add_server_error_version, version)
            is RecommendedServerIssue.SlowResponse ->
                UiText.StringResource(R.string.add_server_error_slow, responseTime)
            else -> UiText.StringResource(R.string.unknown_error)
        }

    suspend fun loadDisclaimer(): String? =
        withContext(Dispatchers.IO) { api.brandingApi.getBrandingOptions().content.loginDisclaimer }

    suspend fun login(username: String, password: String) {
        withContext(Dispatchers.IO) {
            val authenticationResult by
                api.authenticationApi.authenticateUserByName(
                    data = AuthenticateUserByName(username = username, pw = password),
                )

            saveAuthenticationResult(authenticationResult)
        }
    }

    suspend fun loginWithSecret(secret: String) {
        withContext(Dispatchers.IO) {
            val authenticationResult by
                api.authenticationApi.authenticateWithQuickConnect(
                    data = QuickConnectDto(secret = secret),
                )

            saveAuthenticationResult(authenticationResult)
        }
    }

    private suspend fun saveAuthenticationResult(authenticationResult: AuthenticationResult) {
        val user =
            User(
                id = authenticationResult.user!!.id,
                name = authenticationResult.user!!.name!!,
                serverId = authenticationResult.serverId!!,
                accessToken = authenticationResult.accessToken!!,
            )

        database.insertUser(user)
        database.updateServerCurrentUser(user.serverId, user.id)

        api.update(accessToken = user.accessToken)
        jellyfinApi.userId = user.id
    }

    suspend fun getUsers(serverId: String): List<User> = database.getUsers(serverId)

    suspend fun getPublicUsers(serverId: String): List<User> =
        withContext(Dispatchers.IO) {
            api.userApi.getPublicUsers().content.mapNotNull {
                User(id = it.id, name = it.name ?: return@mapNotNull null, serverId = serverId)
            }
        }

    fun getUserImageUrl(userId: UUID): String = api.imageApi.getUserImageUrl(userId)

    suspend fun deleteUser(userId: UUID) {
        // Let the user delete the current active user for now
        appPreferences.setValue(appPreferences.seerrSession(userId), null)
        appPreferences.setValue(appPreferences.recentSearches(userId), null)
        database.deleteUser(userId)
    }

    suspend fun setCurrentUser(userId: UUID) {
        val server = getCurrentServer() ?: return
        val user = database.getUser(userId) ?: return
        server.currentUserId = user.id
        database.updateServer(server)

        api.update(accessToken = user.accessToken)
        jellyfinApi.userId = user.id
    }

    suspend fun setCurrentAddress(addressId: UUID) {
        val server = getCurrentServer() ?: return
        val address = database.getAddress(id = addressId)
        if (address.serverId != server.id) {
            return
        }
        server.currentServerAddressId = address.id
        database.updateServer(server)
        api.update(baseUrl = address.address)
    }
}
