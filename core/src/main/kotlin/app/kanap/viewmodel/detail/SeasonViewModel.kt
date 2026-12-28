package app.kanap.viewmodel.detail

import android.app.Application
import app.kanap.data.model.KanapEpisode
import app.kanap.data.model.KanapItem
import app.kanap.data.model.KanapSeason
import java.util.UUID
import org.jellyfin.sdk.model.api.ItemFields

sealed interface SeasonAction {
    data class Play(val startFromBeginning: Boolean = false) : SeasonAction

    data object MarkAsPlayed : SeasonAction

    data object UnmarkAsPlayed : SeasonAction

    data object MarkAsFavorite : SeasonAction

    data object UnmarkAsFavorite : SeasonAction

    data object OnBackClick : SeasonAction

    data object OnHomeClick : SeasonAction

    data class NavigateToItem(val item: KanapItem) : SeasonAction

    data class NavigateToSeries(val seriesId: UUID) : SeasonAction
}

data class SeasonState(
    val season: KanapSeason? = null,
    val episodes: List<KanapEpisode> = emptyList(),
)

class SeasonViewModel(application: Application) :
    ItemViewModel<SeasonState>(application, SeasonState()) {
    fun loadSeason(seasonId: UUID) = load(seasonId)

    override suspend fun fetch(itemId: UUID): SeasonState {
        val season = repository.getSeason(itemId)
        return SeasonState(
            season = season,
            episodes =
                repository.getEpisodes(
                    seriesId = season.seriesId,
                    seasonId = itemId,
                    fields = listOf(ItemFields.OVERVIEW),
                ),
        )
    }

    fun onAction(action: SeasonAction) {
        when (action) {
            is SeasonAction.MarkAsPlayed -> change { markAsPlayed(it) }
            is SeasonAction.UnmarkAsPlayed -> change { markAsUnplayed(it) }
            is SeasonAction.MarkAsFavorite -> change { markAsFavorite(it) }
            is SeasonAction.UnmarkAsFavorite -> change { unmarkAsFavorite(it) }
            else -> Unit
        }
    }
}
