package app.kanap.viewmodel

import android.app.Application
import android.app.DownloadManager
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.getValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import app.kanap.data.KanapEpisode
import app.kanap.data.KanapItem
import app.kanap.data.KanapMovie
import app.kanap.data.KanapShow
import app.kanap.data.KanapSource
import app.kanap.data.KanapSourceType
import app.kanap.data.isDownloaded
import app.kanap.data.isDownloading
import app.kanap.data.toKanapEpisode
import app.kanap.download.DownloadProgress
import app.kanap.kanap
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

sealed interface DownloadsAction {
    data class OnItemClick(val item: KanapItem) : DownloadsAction

    data class OnCancelClick(val item: KanapItem) : DownloadsAction

    data class OnDeleteClick(val downloads: List<ReadyDownload>) : DownloadsAction
}

data class ActiveDownload(val item: KanapItem, val progress: DownloadProgress? = null)

data class ReadyDownload(val item: KanapItem, val files: List<KanapItem>) {
    val bytes: Long
        get() = files.sumOf { it.localSource?.size ?: 0 }
}

data class DownloadsState(
    val isLoading: Boolean = true,
    val active: List<ActiveDownload> = emptyList(),
    val ready: List<ReadyDownload> = emptyList(),
    val error: Exception? = null,
) {
    val readyBytes: Long
        get() = ready.sumOf { it.bytes }
}

class DownloadsViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = application.kanap.repository
    private val database = application.kanap.database
    private val preferences = application.kanap.preferences
    private val downloader = application.kanap.downloader
    private var job: Job? = null

    private val _state = MutableStateFlow(DownloadsState())
    val state = _state.asStateFlow()

    fun start() {
        job?.cancel()
        job = viewModelScope.launch {
            try {
                do {
                    val state = load()
                    _state.value = state
                    while (_state.value.active.isNotEmpty()) {
                        val active =
                            state.active.map {
                                val id = it.item.localSource?.downloadId
                                it.copy(progress = downloader.getProgress(id))
                            }
                        _state.update { it.copy(active = active) }
                        delay(1.seconds)
                        if (
                            active.any {
                                it.progress?.status == DownloadManager.STATUS_SUCCESSFUL
                            }
                        ) {
                            break
                        }
                    }
                } while (_state.value.active.isNotEmpty())
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.update { it.copy(isLoading = false, error = e) }
            }
        }
    }

    fun stop() {
        job?.cancel()
    }

    private suspend fun load(): DownloadsState =
        withContext(Dispatchers.IO) {
            val serverId = preferences.getValue(preferences.currentServer)
            val userId = repository.getUserId()
            val episodes =
                serverId
                    ?.let { database.getEpisodesByServerId(it) }
                    .orEmpty()
                    .map { it.toKanapEpisode(database, userId) }
            downloadsState(repository.getDownloads(), episodes)
        }

    private fun delete(files: List<KanapItem>) {
        viewModelScope.launch {
            stop()
            files.forEach { item ->
                val source = item.localSource ?: return@forEach
                val downloadId = source.downloadId
                if (downloadId != null && item.isDownloading()) {
                    downloader.cancelDownload(item, downloadId)
                } else {
                    downloader.deleteItem(item, source)
                }
            }
            start()
        }
    }

    fun onAction(action: DownloadsAction) {
        when (action) {
            is DownloadsAction.OnItemClick -> Unit
            is DownloadsAction.OnCancelClick -> delete(listOf(action.item))
            is DownloadsAction.OnDeleteClick -> delete(action.downloads.flatMap { it.files })
        }
    }
}

private val KanapItem.localSource: KanapSource?
    get() = sources.firstOrNull { it.type == KanapSourceType.LOCAL }

internal fun downloadsState(items: List<KanapItem>, episodes: List<KanapEpisode>): DownloadsState {
    val movies = items.filterIsInstance<KanapMovie>()
    val shows =
        items.filterIsInstance<KanapShow>().map { show ->
            ReadyDownload(show, episodes.filter { it.seriesId == show.id && it.isDownloaded() })
        }
    return DownloadsState(
        isLoading = false,
        active = (movies + episodes).filter { it.isDownloading() }.map { ActiveDownload(it) },
        ready =
            movies.filter { it.isDownloaded() }.map { ReadyDownload(it, listOf(it)) } +
                shows.filter { it.files.isNotEmpty() },
    )
}
