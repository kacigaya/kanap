package app.kanap.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import app.kanap.data.Preference
import app.kanap.data.model.KanapItem
import app.kanap.kanap
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import timber.log.Timber

sealed interface SearchAction {
    data class Search(val query: String) : SearchAction

    data class OnItemClick(val item: KanapItem) : SearchAction

    data class OnPlayClick(val item: KanapItem) : SearchAction

    data class OnTitleOpen(val title: String) : SearchAction

    data class OnRecentRemove(val title: String) : SearchAction

    data object OnRecentClear : SearchAction
}

data class SearchState(
    val items: List<KanapItem> = emptyList(),
    val loading: Boolean = false,
    val searched: Boolean = false,
    val recent: List<String> = emptyList(),
)

class SearchViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = application.kanap.repository
    private val preferences = application.kanap.preferences
    private val recentPreference: Preference<String?>? =
        application.kanap.api.userId?.let(preferences::recentSearches)
    private val _state = MutableStateFlow(SearchState(recent = loadRecent()))
    val state = _state.asStateFlow()

    var currentJob: Job? = null

    private fun search(query: String) {
        currentJob?.cancel()
        if (query.isBlank()) {
            _state.update { SearchState(recent = it.recent) }
            return
        }
        currentJob = viewModelScope.launch {
            try {
                _state.update { it.copy(loading = true) }
                val items = repository.getSearchItems(query).bestMatchFirst(query)
                _state.update { it.copy(items = items, loading = false, searched = true) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Timber.e(e)
                _state.update { it.copy(loading = false) }
            }
        }
    }

    private fun loadRecent(): List<String> =
        recentPreference
            ?.let { preferences.getValue(it) }
            ?.let { Json.decodeFromString<List<String>>(it) }
            .orEmpty()

    private fun saveRecent(recent: List<String>) {
        _state.update { it.copy(recent = recent) }
        recentPreference?.let { preferences.setValue(it, Json.encodeToString(recent)) }
    }

    fun onAction(action: SearchAction) {
        when (action) {
            is SearchAction.Search -> search(query = action.query)
            is SearchAction.OnTitleOpen -> saveRecent(state.value.recent.withRecent(action.title))
            is SearchAction.OnRecentRemove -> saveRecent(state.value.recent - action.title)
            is SearchAction.OnRecentClear -> saveRecent(emptyList())
            is SearchAction.OnItemClick,
            is SearchAction.OnPlayClick -> Unit
        }
    }
}

private const val RECENT_COUNT = 5

internal fun List<String>.withRecent(title: String): List<String> =
    (listOf(title) + (this - title)).take(RECENT_COUNT)

internal fun List<KanapItem>.bestMatchFirst(query: String): List<KanapItem> {
    val text = query.trim()
    return sortedBy { item ->
        when {
            item.name.equals(text, ignoreCase = true) -> 0
            item.name.startsWith(text, ignoreCase = true) -> 1
            item.name.split(' ').any { it.startsWith(text, ignoreCase = true) } -> 2
            else -> 3
        }
    }
}
