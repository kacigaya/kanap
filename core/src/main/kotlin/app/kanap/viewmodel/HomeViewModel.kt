package app.kanap.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import app.kanap.core.R
import app.kanap.data.Preference
import app.kanap.data.model.CollectionType
import app.kanap.data.model.HomeSection
import app.kanap.data.model.HomeSuggestions
import app.kanap.data.model.KanapCollection
import app.kanap.data.model.KanapItem
import app.kanap.data.model.Server
import app.kanap.data.model.UiText
import app.kanap.data.model.View
import app.kanap.kanap
import app.kanap.util.toView
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import timber.log.Timber

sealed interface HomeAction {
    data class OnItemClick(val item: KanapItem) : HomeAction

    data class OnPlayClick(val item: KanapItem) : HomeAction

    data class OnLibraryClick(val library: KanapCollection) : HomeAction

    data object OnRetryClick : HomeAction

    data object OnSettingsClick : HomeAction

    data object OnManageServers : HomeAction
}

data class HomeState(
    val server: Server? = null,
    val suggestionsSection: HomeSuggestions? = null,
    val resumeSection: HomeSection? = null,
    val nextUpSection: HomeSection? = null,
    val views: List<View> = emptyList(),
    val isLoading: Boolean = false,
    val error: Exception? = null,
)

class HomeViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = application.kanap.repository
    private val appPreferences = application.kanap.preferences
    private val database = application.kanap.database
    private val _state = MutableStateFlow(HomeState())
    val state = _state.asStateFlow()

    private val uuidSuggestions = UUID.fromString("31e47044-9b79-4bb0-99d0-0e477ed65420")
    private val uuidContinueWatching =
        UUID(4937169328197226115, -4704919157662094443) // 44845958-8326-4e83-beb4-c4f42e9eeb95
    private val uuidNextUp =
        UUID(1783371395749072194, -6164625418200444295) // 18bfced5-f237-4d42-aa72-d9d7fed19279

    private val uiTextContinueWatching = UiText.StringResource(R.string.continue_watching)
    private val uiTextNextUp = UiText.StringResource(R.string.next_up)

    private var suggestionsBaseUrl: String? = null

    fun loadData(refresh: Boolean = false) {
        Timber.i("Loading data")
        viewModelScope.launch(Dispatchers.Default) {
            _state.emit(_state.value.copy(isLoading = true, error = null))
            try {
                appPreferences.getValue(appPreferences.currentServer)?.let { serverId ->
                    database.getServer(serverId)?.let { server ->
                        _state.update {
                            if (it.server?.currentUserId == server.currentUserId) it.copy(server)
                            else HomeState(server, isLoading = true)
                        }
                    }
                }

                loadSection { loadSuggestions(refresh) }
                loadSection { loadResumeItems() }
                loadSection { loadNextUpItems() }
                loadSection { loadViews() }
            } catch (e: Exception) {
                _state.emit(_state.value.copy(error = e))
            }
            _state.emit(_state.value.copy(isLoading = false))
        }
    }

    private suspend fun loadSection(load: suspend () -> Unit) {
        try {
            load()
        } catch (e: Exception) {
            _state.update { it.copy(error = it.error ?: e) }
        }
    }

    private suspend fun loadSuggestions(refresh: Boolean) {
        Timber.i("Loading suggestions")
        val baseUrl = repository.getBaseUrl()
        val userId = _state.value.server?.currentUserId
        val section =
            ifEnabled(appPreferences.homeSuggestions) {
                    _state.value.suggestionsSection?.items?.takeUnless {
                        refresh || baseUrl != suggestionsBaseUrl
                    } ?: repository.getSuggestions().also { suggestionsBaseUrl = baseUrl }
                }
                ?.let { HomeSuggestions(id = uuidSuggestions, items = it) }
        _state.update {
            if (it.server?.currentUserId == userId) it.copy(suggestionsSection = section) else it
        }
    }

    private suspend fun loadResumeItems() {
        Timber.i("Loading resume items")
        val section =
            ifEnabled(appPreferences.homeContinueWatching) { repository.getResumeItems() }
                ?.let { HomeSection(uuidContinueWatching, uiTextContinueWatching, it) }
        _state.emit(_state.value.copy(resumeSection = section))
    }

    private suspend fun loadNextUpItems() {
        Timber.i("Loading next up items")
        val section =
            ifEnabled(appPreferences.homeNextUp) { repository.getNextUp() }
                ?.let { HomeSection(uuidNextUp, uiTextNextUp, it) }
        _state.emit(_state.value.copy(nextUpSection = section))
    }

    private suspend fun loadViews() {
        Timber.i("Loading views")
        val items =
            ifEnabled(appPreferences.homeLatest) { repository.getUserViews() }
                .orEmpty()
                .filter { view ->
                    CollectionType.fromString(view.collectionType?.serialName) in
                        CollectionType.supported
                }
                .map { view -> view to repository.getLatestMedia(view.id) }
                .filter { (_, latest) -> latest.isNotEmpty() }
                .map { (view, latest) -> view.toView(latest) }
        _state.emit(_state.value.copy(views = items))
    }

    private suspend fun <T> ifEnabled(
        preference: Preference<Boolean>,
        load: suspend () -> List<T>,
    ): List<T>? =
        if (appPreferences.getValue(preference)) load().takeIf { it.isNotEmpty() } else null
}
