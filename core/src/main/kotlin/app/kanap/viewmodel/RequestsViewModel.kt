package app.kanap.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import app.kanap.core.R
import app.kanap.data.SeerrError
import app.kanap.data.SeerrException
import app.kanap.data.SeerrMedia
import app.kanap.data.SeerrMediaType
import app.kanap.data.SeerrRequest
import app.kanap.data.SeerrSeason
import app.kanap.data.SeerrSession
import app.kanap.data.UiText
import app.kanap.kanap
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelChildren
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import timber.log.Timber

sealed interface RequestsAction {
    data class OnConnectClick(val address: String) : RequestsAction

    data object OnDisconnectClick : RequestsAction

    data class Search(val query: String) : RequestsAction

    data object OnLoadMoreClick : RequestsAction

    data object OnRefresh : RequestsAction

    data class OnMediaClick(val media: SeerrMedia) : RequestsAction

    data class OnRequestClick(val media: SeerrMedia, val seasons: List<Int>) : RequestsAction

    data object OnDialogDismiss : RequestsAction
}

sealed interface RequestsEvent {
    data class Requested(val title: String) : RequestsEvent
}

data class RequestsState(
    val session: SeerrSession? = null,
    val address: String = "",
    val isLoading: Boolean = false,
    val requests: List<SeerrRequest>? = null,
    val isSearching: Boolean = false,
    val results: List<SeerrMedia>? = null,
    val hasMoreResults: Boolean = false,
    val dialog: RequestDialogState? = null,
    val error: UiText? = null,
)

data class RequestDialogState(
    val media: SeerrMedia,
    val seasons: List<SeerrSeason>? = null,
    val isLoading: Boolean = false,
    val error: UiText? = null,
)

class RequestsViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = application.kanap.seerr
    private var session = repository.getSession()
    private var query = ""
    private var page = 1
    private var searchJob: Job? = null
    private var dialogJob: Job? = null

    private val _state = MutableStateFlow(RequestsState(session = session))
    val state = _state.asStateFlow()

    private val eventsChannel = Channel<RequestsEvent>()
    val events = eventsChannel.receiveAsFlow()

    fun load() {
        val currentSession = repository.getSession()
        if (currentSession != session) {
            viewModelScope.coroutineContext.cancelChildren()
            session = currentSession
            query = ""
            _state.value = RequestsState(session = currentSession)
        }
        loadRequests()
    }

    private fun loadRequests() {
        val session = session ?: return
        launchCatching(onError = { error -> copy(isLoading = false, error = error) }) {
            _state.update { it.copy(isLoading = true, error = null) }
            val requests = repository.getRequests(session)
            _state.update { it.copy(session = session, isLoading = false, requests = requests) }
        }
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
                val result = repository.search(session, query, newPage)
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

    private fun openDialog(media: SeerrMedia) {
        val session = session ?: return
        dialogJob?.cancel()
        _state.update { it.copy(dialog = RequestDialogState(media)) }
        if (media.type != SeerrMediaType.TV) return
        dialogJob =
            launchCatching(
                onError = { error -> copy(dialog = RequestDialogState(media, error = error)) },
            ) {
                _state.update { it.copy(dialog = RequestDialogState(media, isLoading = true)) }
                val seasons = repository.getSeasons(session, media.id)
                _state.update { it.copy(dialog = RequestDialogState(media, seasons)) }
            }
    }

    private fun request(media: SeerrMedia, seasons: List<Int>) {
        val session = session ?: return
        launchCatching(
            onError = { error ->
                if (dialog?.media == media) {
                    copy(dialog = dialog.copy(isLoading = false, error = error))
                } else {
                    copy(error = error)
                }
            },
        ) {
            _state.update {
                it.copy(dialog = it.dialog?.copy(isLoading = true, error = null))
            }
            val status = repository.request(session, media, seasons)
            _state.update { state ->
                state.copy(
                    dialog = state.dialog?.takeIf { it.media != media },
                    results =
                        state.results?.map { if (it == media) it.copy(status = status) else it },
                )
            }
            loadRequests()
            eventsChannel.send(RequestsEvent.Requested(media.title))
        }
    }

    private fun launchCatching(
        onError: RequestsState.(UiText) -> RequestsState,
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
                _state.value = RequestsState(address = expiredSession.address, error = e.toUiText())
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

    fun onAction(action: RequestsAction) {
        when (action) {
            is RequestsAction.OnConnectClick -> connect(action.address)
            is RequestsAction.OnDisconnectClick -> disconnect()
            is RequestsAction.Search -> search(action.query)
            is RequestsAction.OnLoadMoreClick -> loadPage(page + 1)
            is RequestsAction.OnRefresh -> {
                loadRequests()
                if (query.isNotBlank()) search(query)
            }
            is RequestsAction.OnMediaClick -> openDialog(action.media)
            is RequestsAction.OnRequestClick -> request(action.media, action.seasons)
            is RequestsAction.OnDialogDismiss -> {
                dialogJob?.cancel()
                _state.update { it.copy(dialog = null) }
            }
        }
    }
}
