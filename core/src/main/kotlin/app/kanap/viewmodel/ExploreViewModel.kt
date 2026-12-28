package app.kanap.viewmodel

import android.app.Application
import android.net.Uri
import androidx.annotation.StringRes
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import app.kanap.core.R
import app.kanap.data.jellyfin.logoUri
import app.kanap.data.model.UiText
import app.kanap.data.seerr.SeerrDiscovery
import app.kanap.data.seerr.SeerrError
import app.kanap.data.seerr.SeerrException
import app.kanap.data.seerr.SeerrMedia
import app.kanap.data.seerr.SeerrMediaType
import app.kanap.data.seerr.SeerrRequest
import app.kanap.data.seerr.SeerrSeason
import app.kanap.data.seerr.SeerrSession
import app.kanap.data.seerr.SeerrStatus
import app.kanap.kanap
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelChildren
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.joinAll
import kotlinx.coroutines.launch
import timber.log.Timber

enum class ExploreList(@param:StringRes val title: Int, val discovery: SeerrDiscovery? = null) {
    TRENDING(R.string.explore_trending, SeerrDiscovery.TRENDING),
    REQUESTS(R.string.seerr_your_requests),
    MOVIES(R.string.explore_popular_movies, SeerrDiscovery.MOVIES),
    SHOWS(R.string.explore_popular_shows, SeerrDiscovery.SHOWS),
}

sealed interface ExploreAction {
    data class OnConnectClick(val address: String) : ExploreAction

    data object OnDisconnectClick : ExploreAction

    data class Search(val query: String) : ExploreAction

    data object OnLoadMoreClick : ExploreAction

    data class OnListClick(val list: ExploreList) : ExploreAction

    data object OnBackClick : ExploreAction

    data object OnRefresh : ExploreAction

    data class OnMediaClick(val media: SeerrMedia) : ExploreAction

    data class OnRequestClick(val media: SeerrMedia, val seasons: List<Int>) : ExploreAction

    data object OnSheetDismiss : ExploreAction
}

sealed interface ExploreEvent {
    data class Requested(val title: String) : ExploreEvent
}

data class ExploreState(
    val session: SeerrSession? = null,
    val address: String = "",
    val isLoading: Boolean = false,
    val requests: List<SeerrRequest>? = null,
    val lists: Map<SeerrDiscovery, List<SeerrMedia>> = emptyMap(),
    val isSearching: Boolean = false,
    val results: List<SeerrMedia>? = null,
    val hasMoreResults: Boolean = false,
    val sheet: RequestSheetState? = null,
    val error: UiText? = null,
)

data class RequestSheetState(
    val media: SeerrMedia,
    val logo: Uri? = null,
    val seasons: List<SeerrSeason>? = null,
    val isLoading: Boolean = false,
    val error: UiText? = null,
)

class ExploreViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = application.kanap.seerr
    private val jellyfin = application.kanap.repository
    private var session = repository.getSession()
    private var query = ""
    private var list: SeerrDiscovery? = null
    private var page = 1
    private var searchJob: Job? = null
    private var sheetJob: Job? = null

    private val _state = MutableStateFlow(ExploreState(session = session))
    val state = _state.asStateFlow()

    private val eventsChannel = Channel<ExploreEvent>()
    val events = eventsChannel.receiveAsFlow()

    fun load() {
        refreshSession()
        loadLists()
    }

    fun refreshSession() {
        val currentSession = repository.getSession()
        if (currentSession != session) {
            viewModelScope.coroutineContext.cancelChildren()
            session = currentSession
            query = ""
            _state.value = ExploreState(session = currentSession)
        }
    }

    fun loadList(list: ExploreList) {
        val discovery = list.discovery
        if (discovery == null) {
            loadRequests()
        } else if (this.list != discovery) {
            this.list = discovery
            loadPage(1)
        }
    }

    private fun loadLists() {
        val session = session ?: return
        val jobs =
            SeerrDiscovery.entries.map { discovery ->
                launchCatching(onError = { error -> copy(error = error) }) {
                    val items =
                        repository.discover(session, discovery, 1).items.distinctBy {
                            it.type to it.id
                        }
                    _state.update { it.copy(lists = it.lists + (discovery to items)) }
                }
            } + loadRequests()
        _state.update { it.copy(isLoading = true, error = null) }
        viewModelScope.launch {
            jobs.joinAll()
            _state.update { it.copy(isLoading = false) }
        }
    }

    private fun loadRequests(): Job =
        launchCatching(onError = { error -> copy(error = error) }) {
            val session = session ?: return@launchCatching
            val requests = repository.getRequests(session)
            _state.update { it.copy(session = session, requests = requests) }
        }

    private fun connect(address: String) {
        launchCatching(onError = { error -> copy(isLoading = false, error = error) }) {
            _state.update { it.copy(isLoading = true, error = null) }
            repository.connect(address)
            _state.update { it.copy(isLoading = false) }
            load()
        }
    }

    private fun disconnect() {
        val session = session ?: return
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true) }
            repository.disconnect(session)
            load()
        }
    }

    private fun search(newQuery: String) {
        searchJob?.cancel()
        query = newQuery
        if (newQuery.isBlank()) {
            _state.update {
                it.copy(isSearching = false, results = null, hasMoreResults = false)
            }
            return
        }
        loadPage(1)
    }

    private fun loadPage(newPage: Int) {
        val session = session ?: return
        searchJob =
            launchCatching(onError = { error -> copy(isSearching = false, error = error) }) {
                _state.update { it.copy(isSearching = true, error = null) }
                val discovery = list
                val result =
                    if (discovery == null) repository.search(session, query, newPage)
                    else repository.discover(session, discovery, newPage)
                page = newPage
                _state.update { state ->
                    val previous = if (newPage == 1) emptyList() else state.results.orEmpty()
                    state.copy(
                        isSearching = false,
                        results = (previous + result.items).distinctBy { it.type to it.id },
                        hasMoreResults = result.hasMore,
                    )
                }
            }
    }

    private fun openSheet(media: SeerrMedia) {
        val session = session ?: return
        sheetJob?.cancel()
        val sheet = RequestSheetState(media, media.jellyfinId?.let(jellyfin::logoUri))
        _state.update { it.copy(sheet = sheet) }
        if (media.type != SeerrMediaType.TV) return
        sheetJob =
            launchCatching(
                onError = { error -> copy(sheet = sheet.copy(error = error)) },
            ) {
                _state.update { it.copy(sheet = sheet.copy(isLoading = true)) }
                val seasons = repository.getSeasons(session, media.id)
                _state.update { it.copy(sheet = sheet.copy(seasons = seasons)) }
            }
    }

    private fun request(media: SeerrMedia, seasons: List<Int>) {
        val session = session ?: return
        launchCatching(
            onError = { error ->
                if (sheet?.media == media) {
                    copy(sheet = sheet.copy(isLoading = false, error = error))
                } else {
                    copy(error = error)
                }
            },
        ) {
            _state.update {
                it.copy(sheet = it.sheet?.copy(isLoading = true, error = null))
            }
            val status = repository.request(session, media, seasons)
            _state.update { state ->
                state.copy(
                    sheet = state.sheet?.takeIf { it.media != media },
                    results = state.results?.withStatus(media, status),
                    lists = state.lists.mapValues { it.value.withStatus(media, status) },
                )
            }
            loadRequests()
            eventsChannel.send(ExploreEvent.Requested(media.title))
        }
    }

    private fun launchCatching(
        onError: ExploreState.(UiText) -> ExploreState,
        block: suspend () -> Unit,
    ): Job = viewModelScope.launch {
        try {
            block()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Timber.e(e)
            val expiredSession = session
            if (
                e is SeerrException &&
                    e.error == SeerrError.SESSION_EXPIRED &&
                    expiredSession != null
            ) {
                repository.forgetSession(expiredSession)
                session = null
                _state.value = ExploreState(address = expiredSession.address, error = e.toUiText())
            } else {
                _state.update { it.onError(e.toUiText()) }
            }
        }
    }

    private fun Exception.toUiText(): UiText {
        val resId =
            when ((this as? SeerrException)?.error) {
                SeerrError.NOT_SEERR -> R.string.seerr_error_not_seerr
                SeerrError.NOT_JELLYFIN -> R.string.seerr_error_not_jellyfin
                SeerrError.INSECURE_REDIRECT -> R.string.seerr_error_insecure_redirect
                SeerrError.OUTDATED -> R.string.seerr_error_outdated
                SeerrError.CSRF -> R.string.seerr_error_csrf
                SeerrError.QUICK_CONNECT -> R.string.seerr_error_quick_connect
                SeerrError.ACCESS_DENIED -> R.string.seerr_error_access_denied
                SeerrError.SESSION_EXPIRED -> R.string.seerr_error_session_expired
                SeerrError.NO_SEASONS -> R.string.seerr_error_no_seasons
                SeerrError.SERVER -> R.string.seerr_error_server
                null -> R.string.unknown_error
            }
        return message?.let(UiText::DynamicString) ?: UiText.StringResource(resId)
    }

    fun onAction(action: ExploreAction) {
        when (action) {
            is ExploreAction.OnConnectClick -> connect(action.address)
            is ExploreAction.OnDisconnectClick -> disconnect()
            is ExploreAction.Search -> search(action.query)
            is ExploreAction.OnLoadMoreClick -> loadPage(page + 1)
            is ExploreAction.OnRefresh -> {
                if (list == null) loadLists() else loadPage(1)
                if (query.isNotBlank()) search(query)
            }
            is ExploreAction.OnListClick,
            is ExploreAction.OnBackClick -> Unit
            is ExploreAction.OnMediaClick -> openSheet(action.media)
            is ExploreAction.OnRequestClick -> request(action.media, action.seasons)
            is ExploreAction.OnSheetDismiss -> {
                sheetJob?.cancel()
                _state.update { it.copy(sheet = null) }
            }
        }
    }
}

internal fun List<SeerrMedia>.withStatus(media: SeerrMedia, status: SeerrStatus) = map {
    if (it.id == media.id && it.type == media.type) it.copy(status = status) else it
}
