package app.kanap.data.model

import kotlinx.serialization.Serializable
import org.jellyfin.sdk.model.api.MediaStreamType
import org.jellyfin.sdk.model.api.VideoRangeType

interface KanapSources {
    val sources: List<KanapSource>
    val runtimeTicks: Long
    val trickplayInfo: Map<String, KanapTrickplayInfo>?
}

data class KanapSource(
    val id: String,
    val name: String,
    val type: KanapSourceType,
    val path: String,
    val size: Long,
    val mediaStreams: List<KanapMediaStream>,
    val downloadId: Long? = null,
)

enum class KanapSourceType {
    REMOTE,
    LOCAL,
}

data class KanapMediaStream(
    val title: String,
    val displayTitle: String?,
    val language: String,
    val type: MediaStreamType,
    val codec: String,
    val isExternal: Boolean,
    val path: String?,
    val channelLayout: String?,
    val videoRangeType: VideoRangeType?,
    val height: Int?,
    val width: Int?,
    val videoDoViTitle: String?,
)

@Serializable
data class KanapChapter(
    /** The start position. */
    val startPosition: Long,
    /** The name. */
    val name: String? = null,
)

enum class KanapSegmentType {
    INTRO,
    OUTRO,
    RECAP,
    PREVIEW,
    COMMERCIAL,
    UNKNOWN,
}

data class KanapSegment(val type: KanapSegmentType, val startTicks: Long, val endTicks: Long)

data class KanapTrickplayInfo(
    val width: Int,
    val height: Int,
    val tileWidth: Int,
    val tileHeight: Int,
    val thumbnailCount: Int,
    val interval: Int,
    val bandwidth: Int,
)
