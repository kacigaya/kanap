package app.kanap.viewmodel.downloads

import android.app.Application
import android.app.DownloadManager
import android.os.StatFs
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import app.kanap.data.database.toKanapEpisode
import app.kanap.data.model.KanapEpisode
import app.kanap.data.model.KanapItem
import app.kanap.data.model.KanapMovie
import app.kanap.data.model.KanapShow
import app.kanap.data.model.KanapSource
import app.kanap.data.model.KanapSourceType
import app.kanap.data.model.isDownloaded
import app.kanap.data.model.isDownloading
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

    data class OnPlayClick(val item: KanapItem) : DownloadsAction

    data class OnSwipe(val download: ReadyDownload) : DownloadsAction

    data class OnSwipeUndo(val download: ReadyDownload) : DownloadsAction

    data class OnSwipeCommit(val download: ReadyDownload) : DownloadsAction
}

data class StorageSpace(val free: Long, val total: Long)

data class ActiveDownload(val item: KanapItem, val progress: DownloadProgress? = null)

data class ReadyDownload(val item: KanapItem, val files: List<KanapItem>) {
    val bytes: Long
        get() = files.sumOf { it.localSource?.size ?: 0 }
}

data class DownloadsState(
    val isLoading: Boolean = true,
    val active: List<ActiveDownload> = emptyList(),
    val ready: List<ReadyDownload> = emptyList(),
    val storage: StorageSpace? = null,
    val error: Exception? = null,
) {
    val readyBytes: Long
        get() = ready.sumOf { it.bytes }

    fun without(files: List<KanapItem>): DownloadsState {
        val ids = files.map { it.id }.toSet()
        return copy(
            ready =
                ready
                    .map { download ->
                        download.copy(files = download.files.filter { it.id !in ids })
                    }
                    .filter { it.files.isNotEmpty() },
        )
    }
}

class DownloadsViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = application.kanap.repository
    private val database = application.kanap.database
    private val preferences = application.kanap.preferences
    private val downloader = application.kanap.downloader
    private var job: Job? = null
    private var swiped: ReadyDownload? = null
    private var visible = false

    private val _state = MutableStateFlow(DownloadsState())
    val state = _state.asStateFlow()

    fun start() {
        visible = true
        poll()
    }

    private fun poll() {
        job?.cancel()
        job = viewModelScope.launch {
            try {
                do {
                    val state = load().without(swiped?.files.orEmpty())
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
        visible = false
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
            downloadsState(repository.getDownloads(), episodes).copy(storage = storageSpace())
        }

    private fun storageSpace(): StorageSpace? =
        getApplication<Application>()
            .getExternalFilesDirs(null)
            .filterNotNull()
            .mapNotNull { directory ->
                try {
                    StatFs(directory.path)
                } catch (_: IllegalArgumentException) {
                    null
                }
            }
            .takeIf { it.isNotEmpty() }
            ?.let { stats ->
                StorageSpace(
                    free = stats.sumOf { it.availableBytes },
                    total = stats.sumOf { it.totalBytes },
                )
            }

    private fun swipe(download: ReadyDownload) {
        swiped?.let(::commitSwipe)
        swiped = download
        _state.update { it.without(download.files) }
    }

    private fun commitSwipe(download: ReadyDownload) {
        if (swiped != download) return
        swiped = null
        delete(download.files)
    }

    private fun undoSwipe(download: ReadyDownload) {
        if (swiped != download) return
        swiped = null
        poll()
    }

    private fun delete(files: List<KanapItem>) {
        viewModelScope.launch {
            job?.cancel()
            files.forEach { item ->
                val source = item.localSource ?: return@forEach
                val downloadId = source.downloadId
                if (downloadId != null && item.isDownloading()) {
                    downloader.cancelDownload(item, downloadId)
                } else {
                    downloader.deleteItem(item, source)
                }
            }
            if (visible) poll()
        }
    }

    fun onAction(action: DownloadsAction) {
        when (action) {
            is DownloadsAction.OnItemClick,
            is DownloadsAction.OnPlayClick -> Unit
            is DownloadsAction.OnCancelClick -> delete(listOf(action.item))
            is DownloadsAction.OnDeleteClick -> delete(action.downloads.flatMap { it.files })
            is DownloadsAction.OnSwipe -> swipe(action.download)
            is DownloadsAction.OnSwipeUndo -> undoSwipe(action.download)
            is DownloadsAction.OnSwipeCommit -> commitSwipe(action.download)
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
