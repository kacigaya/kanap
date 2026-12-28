package app.kanap.data.database

import app.kanap.data.model.KanapMediaStream
import app.kanap.data.model.KanapSegment
import app.kanap.data.model.KanapSource
import app.kanap.data.model.KanapTrickplayInfo
import java.io.File
import org.jellyfin.sdk.model.api.VideoRangeType

suspend fun KanapSourceDto.toKanapSource(
    serverDatabaseDao: ServerDatabaseDao,
): KanapSource {
    return KanapSource(
        id = id,
        name = name,
        type = type,
        path = path,
        size = File(path).length(),
        mediaStreams =
            serverDatabaseDao.getMediaStreamsBySourceId(id).map { it.toKanapMediaStream() },
        downloadId = downloadId,
    )
}

fun KanapMediaStreamDto.toKanapMediaStream(): KanapMediaStream {
    return KanapMediaStream(
        title = title,
        displayTitle = displayTitle,
        language = language,
        type = type,
        codec = codec,
        isExternal = isExternal,
        path = path,
        channelLayout = channelLayout,
        videoRangeType = VideoRangeType.fromNameOrNull(videoRangeType ?: ""),
        height = height,
        width = width,
        videoDoViTitle = videoDoViTitle,
    )
}

fun KanapSegmentDto.toKanapSegment(): KanapSegment {
    return KanapSegment(type = type, startTicks = startTicks, endTicks = endTicks)
}

fun KanapTrickplayInfoDto.toKanapTrickplayInfo(): KanapTrickplayInfo {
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
