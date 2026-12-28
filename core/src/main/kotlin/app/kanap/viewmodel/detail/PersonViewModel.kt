package app.kanap.viewmodel.detail

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import app.kanap.data.model.KanapItem
import app.kanap.data.model.KanapMovie
import app.kanap.data.model.KanapPerson
import app.kanap.data.model.KanapShow
import app.kanap.kanap
import java.util.UUID
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.jellyfin.sdk.model.api.BaseItemKind

sealed interface PersonAction {
    data object NavigateBack : PersonAction

    data object NavigateHome : PersonAction

    data class NavigateToItem(val item: KanapItem) : PersonAction
}

data class PersonState(
    val person: KanapPerson? = null,
    val starredInMovies: List<KanapMovie> = emptyList(),
    val starredInShows: List<KanapShow> = emptyList(),
    val error: Exception? = null,
)

class PersonViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = application.kanap.repository
    private val _state = MutableStateFlow(PersonState())
    val state = _state.asStateFlow()

    fun loadPerson(personId: UUID) {
        viewModelScope.launch {
            try {
                val person = repository.getPerson(personId)

                val items =
                    repository.getPersonItems(
                        personIds = listOf(personId),
                        includeTypes = listOf(BaseItemKind.MOVIE, BaseItemKind.SERIES),
                        recursive = true,
                    )

                val movies = items.filterIsInstance<KanapMovie>()
                val shows = items.filterIsInstance<KanapShow>()

                _state.emit(
                    _state.value.copy(
                        person = person,
                        starredInMovies = movies,
                        starredInShows = shows,
                    ),
                )
            } catch (e: Exception) {
                _state.emit(_state.value.copy(error = e))
            }
        }
    }
}
