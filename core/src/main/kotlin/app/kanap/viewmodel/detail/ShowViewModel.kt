package app.kanap.viewmodel.detail

import android.app.Application
import app.kanap.data.model.KanapEpisode
import app.kanap.data.model.KanapItem
import app.kanap.data.model.KanapItemPerson
import app.kanap.data.model.KanapSeason
import app.kanap.data.model.KanapShow
import java.util.UUID

sealed interface ShowAction {
    data class Play(val startFromBeginning: Boolean = false) : ShowAction

    data class PlayTrailer(val trailer: String) : ShowAction

    data object MarkAsPlayed : ShowAction

    data object UnmarkAsPlayed : ShowAction

    data object MarkAsFavorite : ShowAction

    data object UnmarkAsFavorite : ShowAction

    data object OnBackClick : ShowAction

    data object OnHomeClick : ShowAction

    data class NavigateToItem(val item: KanapItem) : ShowAction

    data class NavigateToPerson(val personId: UUID) : ShowAction
}

data class ShowState(
    val show: KanapShow? = null,
    val nextUp: KanapEpisode? = null,
    val seasons: List<KanapSeason> = emptyList(),
    val actors: List<KanapItemPerson> = emptyList(),
    val director: KanapItemPerson? = null,
    val writers: List<KanapItemPerson> = emptyList(),
)

class ShowViewModel(application: Application) : ItemViewModel<ShowState>(application, ShowState()) {
    fun loadShow(showId: UUID) = load(showId)

    override suspend fun fetch(itemId: UUID): ShowState {
        val show = repository.getShow(itemId)
        return ShowState(
            show = show,
            nextUp = repository.getNextUp(itemId).firstOrNull(),
            seasons = repository.getSeasons(itemId),
            actors = show.people.actors(),
            director = show.people.director(),
            writers = show.people.writers(),
        )
    }

    fun onAction(action: ShowAction) {
        when (action) {
            is ShowAction.MarkAsPlayed -> change { markAsPlayed(it) }
            is ShowAction.UnmarkAsPlayed -> change { markAsUnplayed(it) }
            is ShowAction.MarkAsFavorite -> change { markAsFavorite(it) }
            is ShowAction.UnmarkAsFavorite -> change { unmarkAsFavorite(it) }
            else -> Unit
        }
    }
}
