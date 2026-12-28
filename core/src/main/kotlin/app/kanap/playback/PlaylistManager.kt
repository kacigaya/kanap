package app.kanap.playback

import android.os.Build
import androidx.core.net.toUri
import androidx.media3.common.MimeTypes
import androidx.media3.common.Tracks
import app.kanap.data.jellyfin.JellyfinRepository
import app.kanap.data.model.KanapEpisode
import app.kanap.data.model.KanapItem
import app.kanap.data.model.KanapSourceType
import app.kanap.data.model.KanapSources
import java.util.Locale
import java.util.UUID
import org.jellyfin.sdk.model.api.BaseItemKind
import org.jellyfin.sdk.model.api.ItemFields
import org.jellyfin.sdk.model.api.MediaStreamType
import timber.log.Timber

class PlaylistManager(private val repository: JellyfinRepository) {
    private var startItem: KanapItem? = null
    private var items: List<KanapItem> = emptyList()
    private val playerItems: MutableList<PlayerItem> = mutableListOf()
    private var currentItemIndex: Int = 0

    suspend fun getInitialItem(
        itemId: UUID,
        itemKind: BaseItemKind,
        startFromBeginning: Boolean,
    ): PlayerItem? {
        Timber.d("Retrieving initial player item")

        val initialItem =
            when (itemKind) {
                BaseItemKind.MOVIE -> repository.getMovie(itemId).also { items = listOf(it) }
                BaseItemKind.SERIES -> {
                    val nextUpEpisode = repository.getNextUp(itemId).firstOrNull()

                    val season =
                        if (nextUpEpisode != null) {
                            repository.getSeason(nextUpEpisode.seasonId)
                        } else {
                            repository.getSeasons(itemId).firstOrNull() ?: return null
                        }

                    val episodes =
                        getEpisodes(itemId, season.id).ifEmpty {
                            return null
                        }

                    items = episodes
                    nextUpEpisode ?: episodes.first()
                }
                BaseItemKind.SEASON -> {
                    val season = repository.getSeason(itemId)
                    val episodes =
                        getEpisodes(season.seriesId, season.id).ifEmpty {
                            return null
                        }

                    items = episodes
                    episodes.first()
                }
                BaseItemKind.EPISODE ->
                    repository.getEpisode(itemId).also {
                        items = getEpisodes(it.seriesId, it.seasonId)
                    }
                else -> return null
            }

        startItem = initialItem

        currentItemIndex = items.indexOfFirst { it.id == initialItem.id }

        val playbackPosition =
            if (!startFromBeginning) initialItem.playbackPositionTicks.div(10000) else 0
        val playerItem = initialItem.toPlayerItem(playbackPosition)
        playerItems.add(playerItem)

        return playerItem
    }

    private suspend fun getEpisodes(seriesId: UUID, seasonId: UUID): List<KanapEpisode> =
        repository
            .getEpisodes(
                seriesId = seriesId,
                seasonId = seasonId,
                fields = listOf(ItemFields.CHAPTERS, ItemFields.TRICKPLAY),
            )
            .filter { !it.missing }

    suspend fun getPreviousPlayerItem(): PlayerItem? =
        getAdjacentPlayerItem("previous", offset = -1, lastIndex = 0)

    suspend fun getNextPlayerItem(): PlayerItem? =
        getAdjacentPlayerItem("next", offset = 1, lastIndex = items.lastIndex)

    private suspend fun getAdjacentPlayerItem(
        name: String,
        offset: Int,
        lastIndex: Int,
    ): PlayerItem? {
        Timber.d("Retrieving $name player item")

        if (startItem !is KanapEpisode || currentItemIndex == lastIndex) return null

        val item = items[currentItemIndex + offset]
        if (playerItems.any { it.itemId == item.id }) return null

        return try {
            item.toPlayerItem(0L).also { playerItems.add(it) }
        } catch (e: Exception) {
            Timber.e("Failed to retrieve $name player item: $e")
            null
        }
    }

    fun setCurrentMediaItemIndex(itemId: UUID) {
        currentItemIndex = items.indexOfFirst { it.id == itemId }
    }

    private suspend fun KanapItem.toPlayerItem(playbackPosition: Long): PlayerItem {
        Timber.d("Converting KanapItem ${this.id} to PlayerItem")

        val mediaSources = repository.getMediaSources(id, true)
        val mediaSource =
            mediaSources.firstOrNull { it.type == KanapSourceType.LOCAL } ?: mediaSources[0]
        val externalSubtitles =
            mediaSource.mediaStreams
                .filter { mediaStream ->
                    mediaStream.isExternal &&
                        mediaStream.type == MediaStreamType.SUBTITLE &&
                        !mediaStream.path.isNullOrBlank()
                }
                .map { mediaStream ->
                    ExternalSubtitle(
                        mediaStream.title,
                        mediaStream.language,
                        mediaStream.path!!.toUri(),
                        when (mediaStream.codec) {
                            "subrip",
                            "webvtt" -> MimeTypes.APPLICATION_SUBRIP
                            "ass" -> MimeTypes.TEXT_SSA
                            else -> MimeTypes.TEXT_UNKNOWN
                        },
                    )
                }
        return PlayerItem(
            name = name,
            itemId = id,
            mediaSourceId = mediaSource.id,
            mediaSourceUri = mediaSource.path,
            playbackPosition = playbackPosition,
            parentIndexNumber = if (this is KanapEpisode) parentIndexNumber else null,
            indexNumber = if (this is KanapEpisode) indexNumber else null,
            indexNumberEnd = if (this is KanapEpisode) indexNumberEnd else null,
            externalSubtitles = externalSubtitles,
            chapters = chapters,
            trickplayInfo = (this as? KanapSources)?.trickplayInfo?.get(mediaSource.id),
            seriesName = if (this is KanapEpisode) seriesName else null,
            logo = if (this is KanapEpisode) images.showLogo else images.logo,
            image = if (this is KanapEpisode) images.primary else images.backdrop,
        )
    }
}

fun List<Tracks.Group>.getTrackNames(): List<String> = map { group ->
    val format = group.mediaTrackGroup.getFormat(0)
    val language =
        format.language?.let {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.BAKLAVA) {
                Locale.of(it.split("-").last()).displayLanguage
            } else {
                @Suppress("DEPRECATION") Locale(it.split("-").last()).displayLanguage
            }
        }
    listOfNotNull(format.label, language, format.codecs).joinToString(separator = " - ")
}
