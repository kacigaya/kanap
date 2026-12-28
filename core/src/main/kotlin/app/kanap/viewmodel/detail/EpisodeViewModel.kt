package app.kanap.viewmodel.detail

import android.app.Application
import app.kanap.data.model.KanapEpisode
import app.kanap.data.model.KanapItemPerson
import app.kanap.data.model.VideoMetadata
import app.kanap.data.model.VideoMetadataParser
import app.kanap.kanap
import java.util.UUID

sealed interface EpisodeAction {
    data class Play(val startFromBeginning: Boolean = false) : EpisodeAction

    data object MarkAsPlayed : EpisodeAction

    data object UnmarkAsPlayed : EpisodeAction

    data object MarkAsFavorite : EpisodeAction

    data object UnmarkAsFavorite : EpisodeAction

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

    fun loadEpisode(episodeId: UUID) = load(episodeId)

    override suspend fun fetch(itemId: UUID): EpisodeState {
        val episode = repository.getEpisode(itemId)
        return EpisodeState(
            episode = episode,
            videoMetadata = VideoMetadataParser.parse(episode.sources.first()),
            actors = episode.people.actors(),
            displayExtraInfo = appPreferences.getValue(appPreferences.displayExtraInfo),
        )
    }

    fun onAction(action: EpisodeAction) {
        when (action) {
            is EpisodeAction.MarkAsPlayed -> change { markAsPlayed(it) }
            is EpisodeAction.UnmarkAsPlayed -> change { markAsUnplayed(it) }
            is EpisodeAction.MarkAsFavorite -> change { markAsFavorite(it) }
            is EpisodeAction.UnmarkAsFavorite -> change { unmarkAsFavorite(it) }
            else -> Unit
        }
    }
}
