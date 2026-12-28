package app.kanap.viewmodel.detail

import android.app.Application
import app.kanap.data.model.KanapItemPerson
import app.kanap.data.model.KanapMovie
import app.kanap.data.model.VideoMetadata
import app.kanap.data.model.VideoMetadataParser
import app.kanap.kanap
import java.util.UUID

sealed interface MovieAction {
    data class Play(val startFromBeginning: Boolean = false) : MovieAction

    data class PlayTrailer(val trailer: String) : MovieAction

    data object MarkAsPlayed : MovieAction

    data object UnmarkAsPlayed : MovieAction

    data object MarkAsFavorite : MovieAction

    data object UnmarkAsFavorite : MovieAction

    data object OnBackClick : MovieAction

    data object OnHomeClick : MovieAction

    data class NavigateToPerson(val personId: UUID) : MovieAction
}

data class MovieState(
    val movie: KanapMovie? = null,
    val videoMetadata: VideoMetadata? = null,
    val actors: List<KanapItemPerson> = emptyList(),
    val director: KanapItemPerson? = null,
    val writers: List<KanapItemPerson> = emptyList(),
    val displayExtraInfo: Boolean = false,
)

class MovieViewModel(application: Application) :
    ItemViewModel<MovieState>(application, MovieState()) {
    private val appPreferences = application.kanap.preferences

    fun loadMovie(movieId: UUID) = load(movieId)

    override suspend fun fetch(itemId: UUID): MovieState {
        val movie = repository.getMovie(itemId)
        return MovieState(
            movie = movie,
            videoMetadata = VideoMetadataParser.parse(movie.sources.first()),
            actors = movie.people.actors(),
            director = movie.people.director(),
            writers = movie.people.writers(),
            displayExtraInfo = appPreferences.getValue(appPreferences.displayExtraInfo),
        )
    }

    fun onAction(action: MovieAction) {
        when (action) {
            is MovieAction.MarkAsPlayed -> change { markAsPlayed(it) }
            is MovieAction.UnmarkAsPlayed -> change { markAsUnplayed(it) }
            is MovieAction.MarkAsFavorite -> change { markAsFavorite(it) }
            is MovieAction.UnmarkAsFavorite -> change { unmarkAsFavorite(it) }
            else -> Unit
        }
    }
}
