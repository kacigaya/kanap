package app.kanap.viewmodel.downloads

import android.app.DownloadManager
import app.kanap.data.model.KanapSource
import app.kanap.data.model.KanapSourceType
import app.kanap.download.DownloadProgress
import app.kanap.preview.dummyEpisode
import app.kanap.preview.dummyMovie
import app.kanap.preview.dummyShow
import java.util.UUID
import org.junit.Assert.assertEquals
import org.junit.Test

class DownloadsStateTest {
    private fun local(path: String, size: Long) =
        listOf(KanapSource("s", "s", KanapSourceType.LOCAL, path, size, emptyList(), 1L))

    @Test
    fun splitsActiveAndReadyAndGroupsEpisodesByShow() {
        val active = dummyMovie.copy(id = UUID.randomUUID(), sources = local("a.download", 0))
        val ready = dummyMovie.copy(id = UUID.randomUUID(), sources = local("b", 5))
        val emptyShow = dummyShow.copy(id = UUID.randomUUID())
        val episodes =
            listOf(local("c", 10), local("d", 20), local("e.download", 0)).map {
                dummyEpisode.copy(
                    id = UUID.randomUUID(),
                    seriesId = dummyShow.id,
                    sources = it,
                )
            }

        val state = downloadsState(listOf(active, ready, dummyShow, emptyShow), episodes)

        assertEquals(listOf(active.id, episodes[2].id), state.active.map { it.item.id })
        assertEquals(listOf(ready.id, dummyShow.id), state.ready.map { it.item.id })
        assertEquals(episodes.take(2), state.ready.last().files)
        assertEquals(35, state.readyBytes)
    }

    @Test
    fun swipedFilesLeaveTheListAndAnEmptyShowGoesWithThem() {
        val movie = dummyMovie.copy(id = UUID.randomUUID())
        val episodes = List(2) { dummyEpisode.copy(id = UUID.randomUUID()) }
        val state =
            DownloadsState(
                ready =
                    listOf(ReadyDownload(movie, listOf(movie)), ReadyDownload(dummyShow, episodes)),
            )

        assertEquals(listOf(dummyShow.id), state.without(listOf(movie)).ready.map { it.item.id })
        assertEquals(
            listOf(episodes[1]),
            state.without(listOf(episodes[0])).ready.last().files,
        )
        assertEquals(listOf(movie.id), state.without(episodes).ready.map { it.item.id })
    }

    @Test
    fun progressHandlesUnknownSizesAndFinishedDownloads() {
        assertEquals(0f, DownloadProgress(DownloadManager.STATUS_PENDING, 0, -1).fraction)
        assertEquals(0.25f, DownloadProgress(DownloadManager.STATUS_RUNNING, 1, 4).fraction)
        assertEquals(1f, DownloadProgress(DownloadManager.STATUS_SUCCESSFUL).fraction)
    }
}
