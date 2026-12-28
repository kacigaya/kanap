package app.kanap.viewmodel.detail

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import app.kanap.data.jellyfin.JellyfinRepository
import app.kanap.data.model.KanapItemPerson
import app.kanap.kanap
import app.kanap.viewmodel.launchCatching
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.jellyfin.sdk.model.api.PersonKind

abstract class ItemViewModel<S>(application: Application, initialState: S) :
    AndroidViewModel(application) {
    protected val repository = application.kanap.repository
    private val _state = MutableStateFlow(initialState)
    val state = _state.asStateFlow()

    private lateinit var itemId: UUID

    protected abstract suspend fun fetch(itemId: UUID): S

    fun load(itemId: UUID) {
        this.itemId = itemId
        launchCatching { _state.emit(fetch(itemId)) }
    }

    fun change(change: ItemChange) {
        viewModelScope.launch {
            repository.change(itemId, change)
            load(itemId)
        }
    }
}

internal suspend fun JellyfinRepository.change(itemId: UUID, change: ItemChange) {
    change.played?.let { if (it) markAsPlayed(itemId) else markAsUnplayed(itemId) }
    change.favorite?.let { if (it) markAsFavorite(itemId) else unmarkAsFavorite(itemId) }
}

internal suspend fun List<KanapItemPerson>.actors() =
    withContext(Dispatchers.Default) {
        filter { it.type == PersonKind.ACTOR }
            // Jellyfin 12+ returns a person once per role, keep one card per role
            .distinctBy { it.id to it.role }
    }

internal suspend fun List<KanapItemPerson>.director() =
    withContext(Dispatchers.Default) { firstOrNull { it.type == PersonKind.DIRECTOR } }

internal suspend fun List<KanapItemPerson>.writers() =
    withContext(Dispatchers.Default) {
        filter { it.type == PersonKind.WRITER }.distinctBy { it.id }
    }
