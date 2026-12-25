package app.kanap.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import app.kanap.data.KanapItem
import app.kanap.kanap
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import timber.log.Timber

sealed interface SearchAction {
    data class Search(val query: String) : SearchAction

    data class OnItemClick(val item: KanapItem) : SearchAction
}

data class SearchState(
    val items: List<KanapItem> = emptyList(),
    val loading: Boolean = false,
    val searched: Boolean = false,
)

class SearchViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = application.kanap.repository
    private val _state = MutableStateFlow(SearchState())
    val state = _state.asStateFlow()

    var currentJob: Job? = null

    private fun search(query: String) {
        currentJob?.cancel()
        currentJob = viewModelScope.launch {
            try {
                if (query.isBlank()) {
                    _state.emit(SearchState(items = emptyList(), loading = false))
                    return@launch
                }

                _state.emit(_state.value.copy(loading = true))
                val items = repository.getSearchItems(query)

                _state.emit(SearchState(items = items, searched = true))
            } catch (_: CancellationException) {} catch (e: Exception) {
                Timber.e(e)
                _state.emit(_state.value.copy(loading = false))
            }
        }
    }

    fun onAction(action: SearchAction) {
        when (action) {
            is SearchAction.Search -> {
                search(query = action.query)
            }
            else -> Unit
        }
    }
}
