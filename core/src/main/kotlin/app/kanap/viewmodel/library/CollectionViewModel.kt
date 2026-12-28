package app.kanap.viewmodel.library

import android.app.Application
import androidx.lifecycle.AndroidViewModel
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
import app.kanap.viewmodel.launchCatching
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext

data class CollectionState(val sections: List<CollectionSection> = emptyList())

class CollectionViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = application.kanap.repository
    private val _state = MutableStateFlow(CollectionState())
    val state = _state.asStateFlow()

    fun loadItems(parentId: UUID?) {
        launchCatching {
            val items =
                if (parentId == null) repository.getFavoriteItems()
                else repository.getItems(parentId = parentId, sortBy = SortBy.RELEASE_DATE)
            _state.emit(CollectionState(items.toSections()))
        }
    }
}

private suspend fun List<KanapItem>.toSections() =
    withContext(Dispatchers.Default) {
        listOf(
                section<KanapMovie>(Constants.FAVORITE_TYPE_MOVIES, R.string.movies_label),
                section<KanapShow>(Constants.FAVORITE_TYPE_SHOWS, R.string.shows_label),
                section<KanapEpisode>(Constants.FAVORITE_TYPE_EPISODES, R.string.episodes_label),
            )
            .filter { it.items.isNotEmpty() }
    }

private inline fun <reified T : KanapItem> List<KanapItem>.section(id: Int, name: Int) =
    CollectionSection(id, UiText.StringResource(name), filterIsInstance<T>())
