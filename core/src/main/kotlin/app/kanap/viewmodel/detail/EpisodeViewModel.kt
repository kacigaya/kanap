package app.kanap.viewmodel.detail

import android.app.Application
import app.kanap.data.model.KanapEpisode
import app.kanap.data.model.KanapItemPerson
import app.kanap.data.model.VideoMetadata
import app.kanap.data.model.VideoMetadataParser
import app.kanap.kanap
import java.util.UUID

sealed interface EpisodeAction {
    data object OnBackClick : EpisodeAction

    data object OnHomeClick : EpisodeAction

    data class NavigateToPerson(val personId: UUID) : EpisodeAction

    data class NavigateToSeason(val seasonId: UUID) : EpisodeAction
}

data class EpisodeState(
    val episode: KanapEpisode? = null,
    val videoMetadata: VideoMetadata? = null,
    val actors: List<KanapItemPerson> = emptyList(),
    val displayExtraInfo: Boolean = false,
)

class EpisodeViewModel(application: Application) :
    ItemViewModel<EpisodeState>(application, EpisodeState()) {
    private val appPreferences = application.kanap.preferences

    override suspend fun fetch(itemId: UUID): EpisodeState {
        val episode = repository.getEpisode(itemId)
        return EpisodeState(
            episode = episode,
            videoMetadata = VideoMetadataParser.parse(episode.sources.first()),
            actors = episode.people.actors(),
            displayExtraInfo = appPreferences.getValue(appPreferences.displayExtraInfo),
        )
    }
}
