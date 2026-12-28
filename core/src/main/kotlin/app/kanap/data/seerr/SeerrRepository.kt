package app.kanap.data.seerr

import app.kanap.data.AppPreferences
import app.kanap.data.jellyfin.JellyfinApi
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import org.jellyfin.sdk.api.client.exception.ApiClientException
import org.jellyfin.sdk.api.client.extensions.authenticationApi
import timber.log.Timber

class SeerrRepository(
    private val client: SeerrClient,
    private val jellyfinApi: JellyfinApi,
    private val appPreferences: AppPreferences,
) {
    fun getSession(): SeerrSession? {
        val userId = jellyfinApi.userId ?: return null
        val value = appPreferences.getValue(appPreferences.seerrSession(userId)) ?: return null
        return Json.decodeFromString<SeerrSession>(value)
    }

    suspend fun connect(address: String): Unit =
        withContext(Dispatchers.IO) {
            val userId = jellyfinApi.userId!!
            val server = client.findServer(address)
            val quickConnect = client.initiateQuickConnect(server)
            try {
                jellyfinApi.api.authenticationApi.authorizeQuickConnect(quickConnect.code, userId)
            } catch (e: ApiClientException) {
                Timber.e(e)
                throw SeerrException(SeerrError.QUICK_CONNECT)
            }
            val session = client.authenticate(server, quickConnect.secret)
            appPreferences.setValue(
                appPreferences.seerrSession(userId),
                Json.encodeToString(session),
            )
        }

    fun forgetSession(session: SeerrSession) {
        val userId = jellyfinApi.userId ?: return
        if (getSession() == session) {
            appPreferences.setValue(appPreferences.seerrSession(userId), null)
        }
    }

    suspend fun disconnect(session: SeerrSession): Unit =
        withContext(Dispatchers.IO) {
            forgetSession(session)
            try {
                client.logout(session)
            } catch (e: SeerrException) {
                Timber.e(e)
            } catch (e: IOException) {
                Timber.e(e)
            }
        }

    suspend fun search(session: SeerrSession, query: String, page: Int): SeerrSearchPage =
        withContext(Dispatchers.IO) { client.search(session, query, page) }

    suspend fun discover(
        session: SeerrSession,
        discovery: SeerrDiscovery,
        page: Int,
    ): SeerrSearchPage = withContext(Dispatchers.IO) { client.discover(session, discovery, page) }

    suspend fun getSeasons(session: SeerrSession, showId: Int): List<SeerrSeason> =
        withContext(Dispatchers.IO) { client.getSeasons(session, showId) }

    suspend fun getRequests(session: SeerrSession): List<SeerrRequest> =
        withContext(Dispatchers.IO) { client.getRequests(session) }

    suspend fun request(
        session: SeerrSession,
        media: SeerrMedia,
        seasons: List<Int>,
    ): SeerrStatus = withContext(Dispatchers.IO) { client.request(session, media, seasons) }
}
