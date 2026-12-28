package app.kanap.viewmodel.detail

import android.app.Application
import app.kanap.data.model.KanapEpisode
import app.kanap.data.model.KanapItem
import app.kanap.data.model.KanapSeason
import java.util.UUID
import org.jellyfin.sdk.model.api.ItemFields

sealed interface SeasonAction {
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
}
