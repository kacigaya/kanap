package app.kanap.viewmodel.library

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import app.kanap.core.R
import app.kanap.data.model.CollectionSection
import app.kanap.data.model.KanapEpisode
import app.kanap.data.model.KanapItem
import app.kanap.data.model.KanapMovie
import app.kanap.data.model.KanapShow
import app.kanap.data.model.SortBy
import app.kanap.data.model.UiText
import app.kanap.kanap
import app.kanap.util.Constants
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

sealed interface CollectionAction {
    data class OnItemClick(val item: KanapItem) : CollectionAction

    data object OnBackClick : CollectionAction
}

data class CollectionState(
    val sections: List<CollectionSection> = emptyList(),
    val isLoading: Boolean = false,
    val error: Exception? = null,
)

class CollectionViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = application.kanap.repository
    private val _state = MutableStateFlow(CollectionState())
    val state = _state.asStateFlow()

    fun loadItems(parentId: UUID) {
        viewModelScope.launch {
            _state.emit(_state.value.copy(isLoading = true, error = null))

            try {
                val items = repository.getItems(parentId = parentId, sortBy = SortBy.RELEASE_DATE)

                val sections = withContext(Dispatchers.Default) { items.toSections() }

                _state.emit(_state.value.copy(isLoading = false, sections = sections))
            } catch (e: Exception) {
                _state.emit(_state.value.copy(isLoading = false, error = e))
            }
        }
    }
}

internal fun List<KanapItem>.toSections() =
    listOf(
            CollectionSection(
                Constants.FAVORITE_TYPE_MOVIES,
                UiText.StringResource(R.string.movies_label),
                filterIsInstance<KanapMovie>(),
            ),
            CollectionSection(
                Constants.FAVORITE_TYPE_SHOWS,
                UiText.StringResource(R.string.shows_label),
                filterIsInstance<KanapShow>(),
            ),
            CollectionSection(
                Constants.FAVORITE_TYPE_EPISODES,
                UiText.StringResource(R.string.episodes_label),
                filterIsInstance<KanapEpisode>(),
            ),
        )
        .filter { it.items.isNotEmpty() }
