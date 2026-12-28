package app.kanap.data.jellyfin

import app.kanap.data.model.KanapChapter
import app.kanap.data.model.KanapMediaStream
import app.kanap.data.model.KanapSegment
import app.kanap.data.model.KanapSegmentType
import app.kanap.data.model.KanapSource
import app.kanap.data.model.KanapSourceType
import app.kanap.data.model.KanapTrickplayInfo
import java.util.UUID
import org.jellyfin.sdk.model.api.BaseItemDto
import org.jellyfin.sdk.model.api.MediaProtocol
import org.jellyfin.sdk.model.api.MediaSegmentDto
import org.jellyfin.sdk.model.api.MediaSegmentType
import org.jellyfin.sdk.model.api.MediaSourceInfo
import org.jellyfin.sdk.model.api.MediaStream
import org.jellyfin.sdk.model.api.TrickplayInfoDto

suspend fun MediaSourceInfo.toKanapSource(
    jellyfinRepository: JellyfinRepository,
    itemId: UUID,
    includePath: Boolean = false,
): KanapSource {
    val path =
        when (protocol) {
            MediaProtocol.FILE -> {
                try {
                    if (includePath) jellyfinRepository.getStreamUrl(itemId, id.orEmpty()) else ""
                } catch (_: Exception) {
                    ""
                }
            }
            MediaProtocol.HTTP -> this.path.orEmpty()
            else -> ""
        }
    return KanapSource(
        id = id.orEmpty(),
        name = name.orEmpty(),
        type = KanapSourceType.REMOTE,
        path = path,
        size = size ?: 0,
        mediaStreams =
            mediaStreams?.map { it.toKanapMediaStream(jellyfinRepository) } ?: emptyList(),
    )
}

fun MediaStream.toKanapMediaStream(jellyfinRepository: JellyfinRepository): KanapMediaStream {
    return KanapMediaStream(
        title = title.orEmpty(),
        displayTitle = displayTitle,
        language = language.orEmpty(),
        type = type,
        codec = codec.orEmpty(),
        isExternal = isExternal,
        path = jellyfinRepository.getBaseUrl() + deliveryUrl,
        channelLayout = channelLayout,
        videoRangeType = videoRangeType,
        height = height,
        width = width,
        videoDoViTitle = videoDoViTitle,
    )
}

fun BaseItemDto.toKanapChapters(): List<KanapChapter> {
    return chapters?.map { chapter ->
        KanapChapter(startPosition = chapter.startPositionTicks / 10000, name = chapter.name)
    } ?: emptyList()
}

private fun MediaSegmentType.toKanapSegmentType(): KanapSegmentType =
    when (this) {
        MediaSegmentType.UNKNOWN -> KanapSegmentType.UNKNOWN
        MediaSegmentType.INTRO -> KanapSegmentType.INTRO
        MediaSegmentType.OUTRO -> KanapSegmentType.OUTRO
        MediaSegmentType.RECAP -> KanapSegmentType.RECAP
        MediaSegmentType.PREVIEW -> KanapSegmentType.PREVIEW
        MediaSegmentType.COMMERCIAL -> KanapSegmentType.COMMERCIAL
    }

fun MediaSegmentDto.toKanapSegment(): KanapSegment {
    return KanapSegment(
        type = type.toKanapSegmentType(),
        startTicks = startTicks / 10000,
        endTicks = endTicks / 10000,
    )
}

fun TrickplayInfoDto.toKanapTrickplayInfo(): KanapTrickplayInfo {
    return KanapTrickplayInfo(
        width = width,
        height = height,
        tileWidth = tileWidth,
        tileHeight = tileHeight,
        thumbnailCount = thumbnailCount,
        interval = interval,
        bandwidth = bandwidth,
    )
}
