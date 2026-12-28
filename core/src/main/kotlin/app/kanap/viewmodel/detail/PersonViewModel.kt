package app.kanap.viewmodel.detail

import android.app.Application
import app.kanap.data.model.KanapItem
import app.kanap.data.model.KanapMovie
import app.kanap.data.model.KanapPerson
import app.kanap.data.model.KanapShow
import java.util.UUID

sealed interface PersonAction {
    data object NavigateBack : PersonAction

    data object NavigateHome : PersonAction

    data class NavigateToItem(val item: KanapItem) : PersonAction
}

data class PersonState(
    val person: KanapPerson? = null,
    val starredInMovies: List<KanapMovie> = emptyList(),
    val starredInShows: List<KanapShow> = emptyList(),
)

class PersonViewModel(application: Application) :
    ItemViewModel<PersonState>(application, PersonState()) {
    override suspend fun fetch(itemId: UUID): PersonState {
        val person = repository.getPerson(itemId)
        val items = repository.getPersonItems(itemId)
        return PersonState(
            person = person,
            starredInMovies = items.filterIsInstance<KanapMovie>(),
            starredInShows = items.filterIsInstance<KanapShow>(),
        )
    }
}
