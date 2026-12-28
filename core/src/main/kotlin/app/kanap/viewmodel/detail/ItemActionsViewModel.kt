package app.kanap.viewmodel.detail

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import app.kanap.core.R
import app.kanap.data.model.KanapEpisode
import app.kanap.data.model.KanapItem
import app.kanap.data.model.KanapMovie
import app.kanap.data.model.KanapSourceType
import app.kanap.data.model.UiText
import app.kanap.data.model.isDownloaded
import app.kanap.data.model.isDownloading
import app.kanap.kanap
import java.util.UUID
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import timber.log.Timber

data class ItemChange(val played: Boolean? = null, val favorite: Boolean? = null)

class ItemActionsViewModel(application: Application) : AndroidViewModel(application) {
    private val kanap = application.kanap

    private val _changes = MutableStateFlow(emptyMap<UUID, ItemChange>())
    val changes = _changes.asStateFlow()

    private val messageChannel = Channel<UiText>(Channel.BUFFERED)
    val messages = messageChannel.receiveAsFlow()

    fun setFavorite(item: KanapItem, favorite: Boolean) = launchCatching {
        if (favorite) kanap.repository.markAsFavorite(item.id)
        else kanap.repository.unmarkAsFavorite(item.id)
        change(item.id) { it.copy(favorite = favorite) }
        messageChannel.send(
            UiText.StringResource(
                if (favorite) R.string.added_to_favorites else R.string.removed_from_favorites,
            ),
        )
    }

    fun setPlayed(item: KanapItem, played: Boolean) = launchCatching {
        if (played) kanap.repository.markAsPlayed(item.id)
        else kanap.repository.markAsUnplayed(item.id)
        change(item.id) { it.copy(played = played) }
        messageChannel.send(
            UiText.StringResource(
                if (played) R.string.marked_as_watched else R.string.marked_as_not_watched,
            ),
        )
    }

    fun download(item: KanapItem, storageIndex: Int) = launchCatching {
        val current =
            when (item) {
                is KanapMovie -> kanap.repository.getMovie(item.id)
                is KanapEpisode -> kanap.repository.getEpisode(item.id)
                else -> return@launchCatching
            }
        val message =
            when {
                current.isDownloaded() || current.isDownloading() ->
                    UiText.StringResource(R.string.already_downloaded)
                else -> {
                    val source = current.sources.first { it.type == KanapSourceType.REMOTE }
                    val (id, error) =
                        kanap.downloader.downloadItem(current, source.id, storageIndex)
                    if (id != -1L) UiText.StringResource(R.string.download_started)
                    else error ?: UiText.StringResource(R.string.download_failed)
                }
            }
        messageChannel.send(message)
    }

    fun forget(itemId: UUID) = _changes.update { it - itemId }

    private fun change(itemId: UUID, change: (ItemChange) -> ItemChange) = _changes.update {
        it + (itemId to change(it[itemId] ?: ItemChange()))
    }

    private fun launchCatching(block: suspend () -> Unit) {
        viewModelScope.launch {
            try {
                block()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Timber.e(e)
                messageChannel.send(UiText.StringResource(R.string.unknown_error))
            }
        }
    }
}
