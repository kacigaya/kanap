package app.kanap.data

import java.io.File
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import org.jellyfin.sdk.model.api.BaseItemDto
import org.jellyfin.sdk.model.api.MediaProtocol
import org.jellyfin.sdk.model.api.MediaSegmentDto
import org.jellyfin.sdk.model.api.MediaSegmentType
import org.jellyfin.sdk.model.api.MediaSourceInfo
import org.jellyfin.sdk.model.api.MediaStream
import org.jellyfin.sdk.model.api.MediaStreamType
import org.jellyfin.sdk.model.api.TrickplayInfoDto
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

@Serializable
data class KanapChapter(
    /** The start position. */
    val startPosition: Long,
    /** The name. */
    val name: String? = null,
)

fun BaseItemDto.toKanapChapters(): List<KanapChapter> {
    return chapters?.map { chapter ->
        KanapChapter(startPosition = chapter.startPositionTicks / 10000, name = chapter.name)
    } ?: emptyList()
}

enum class KanapSegmentType {
    INTRO,
    OUTRO,
    RECAP,
    PREVIEW,
    COMMERCIAL,
    UNKNOWN,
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

data class KanapSegment(val type: KanapSegmentType, val startTicks: Long, val endTicks: Long)

fun KanapSegmentDto.toKanapSegment(): KanapSegment {
    return KanapSegment(type = type, startTicks = startTicks, endTicks = endTicks)
}

fun MediaSegmentDto.toKanapSegment(): KanapSegment {
    return KanapSegment(
        type = type.toKanapSegmentType(),
        startTicks = startTicks / 10000,
        endTicks = endTicks / 10000,
    )
}

data class KanapTrickplayInfo(
    val width: Int,
    val height: Int,
    val tileWidth: Int,
    val tileHeight: Int,
    val thumbnailCount: Int,
    val interval: Int,
    val bandwidth: Int,
)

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

data class VideoMetadata(
    val size: Long,
    val videoTracks: List<String>,
    val audioTracks: List<String>,
    val subtitleTracks: List<String>,
    val resolution: List<Resolution>,
    val videoCodecs: List<VideoCodec?>,
    val displayProfiles: List<DisplayProfile>,
    val audioChannels: List<AudioChannel>,
    val audioCodecs: List<AudioCodec?>,
    val isAtmos: List<Boolean>,
)

enum class Resolution(val raw: String) {
    SD("SD"),
    HD("HD"),
    UHD("4K"),
}

enum class VideoCodec(val raw: String) {
    H264("H.264"),
    HEVC("HEVC"),
    VVC("VVC"),
    AV1("AV1");

    override fun toString() = super.toString().lowercase()
}

enum class DisplayProfile(val raw: String) {
    SDR("SDR"),
    HDR10("HDR10"),
    HDR10_PLUS("HDR10+"),
    DOLBY_VISION("Vision"),
    HLG("HLG"),
}

enum class AudioChannel(val raw: String) {
    CH_2_0("2.0"),
    CH_2_1("2.1"),
    CH_5_1("5.1"),
    CH_7_1("7.1"),
}

enum class AudioCodec(val raw: String) {
    FLAC("FLAC"),
    MP3("MP3"),
    AAC("AAC"),
    AC3("Digital"),
    EAC3("Digital+"),
    VORBIS("VORBIS"),
    DTS("DTS"),
    TRUEHD("TrueHD"),
    OPUS("OPUS");

    override fun toString() = super.toString().lowercase()
}

object VideoMetadataParser {
    suspend fun parse(source: KanapSource): VideoMetadata {
        val videoTracks = mutableListOf<String>()
        val audioTracks = mutableListOf<String>()
        val subtitleTracks = mutableListOf<String>()
        val resolution = mutableListOf<Resolution>()
        val videoCodecs = mutableListOf<VideoCodec?>()
        val audioChannels = mutableListOf<AudioChannel>()
        val displayProfiles = mutableListOf<DisplayProfile>()
        val audioCodecs = mutableListOf<AudioCodec?>()
        val isAtmosAudio = mutableListOf<Boolean>()

        withContext(Dispatchers.Default) {
            source.mediaStreams.forEach { stream ->
                when (stream.type) {
                    MediaStreamType.AUDIO -> {
                        stream.displayTitle?.let { audioTracks.add(it) }

                        /**
                         * Match audio profile from
                         * [org.jellyfin.sdk.model.api.MediaStream.channelLayout]
                         */
                        audioChannels.add(
                            when (stream.channelLayout) {
                                AudioChannel.CH_2_1.raw -> AudioChannel.CH_2_1
                                AudioChannel.CH_5_1.raw -> AudioChannel.CH_5_1
                                AudioChannel.CH_7_1.raw -> AudioChannel.CH_7_1
                                else -> AudioChannel.CH_2_0
                            },
                        )

                        /**
                         * Match [org.jellyfin.sdk.model.api.MediaStream.displayTitle] for Dolby
                         * Atmos
                         */
                        stream.displayTitle?.apply { isAtmosAudio.add(contains("ATMOS", true)) }

                        /** Match audio codec from [org.jellyfin.sdk.model.api.MediaStream.codec] */
                        audioCodecs.add(
                            when (stream.codec.lowercase()) {
                                AudioCodec.FLAC.toString() -> AudioCodec.FLAC
                                AudioCodec.MP3.toString() -> AudioCodec.MP3
                                AudioCodec.AAC.toString() -> AudioCodec.AAC
                                AudioCodec.AC3.toString() -> AudioCodec.AC3
                                AudioCodec.EAC3.toString() -> AudioCodec.EAC3
                                AudioCodec.VORBIS.toString() -> AudioCodec.VORBIS
                                AudioCodec.OPUS.toString() -> AudioCodec.OPUS
                                AudioCodec.TRUEHD.toString() -> AudioCodec.TRUEHD
                                AudioCodec.DTS.toString() -> AudioCodec.DTS
                                else -> null
                            },
                        )
                    }

                    MediaStreamType.VIDEO -> {
                        with(stream) {
                            displayTitle?.let { videoTracks.add(it) }

                            /**
                             * Match dynamic range from
                             * [org.jellyfin.sdk.model.api.MediaStream.videoRangeType]
                             */
                            when (videoRangeType) {
                                VideoRangeType.SDR -> DisplayProfile.SDR
                                VideoRangeType.HDR10 -> DisplayProfile.HDR10
                                VideoRangeType.HDR10_PLUS -> DisplayProfile.HDR10_PLUS
                                VideoRangeType.HLG -> DisplayProfile.HLG
                                VideoRangeType.DOVI,
                                VideoRangeType.DOVI_WITH_EL,
                                VideoRangeType.DOVI_WITH_ELHDR10_PLUS,
                                VideoRangeType.DOVI_WITH_HLG,
                                VideoRangeType.DOVI_WITH_SDR,
                                VideoRangeType.DOVI_WITH_HDR10,
                                VideoRangeType.DOVI_WITH_HDR10_PLUS -> DisplayProfile.DOLBY_VISION
                                else -> null
                            }?.let { displayProfiles.add(it) }

                            /**
                             * Force stream [org.jellyfin.sdk.model.api.MediaStream.height] and
                             * [org.jellyfin.sdk.model.api.MediaStream.width] as not null since we
                             * are inside [MediaStreamType.VIDEO] block
                             */
                            resolution.add(
                                when {
                                    height!! <= 1080 && width!! <= 1920 -> {
                                        Resolution.HD
                                    }

                                    height!! <= 2160 && width!! <= 3840 -> {
                                        Resolution.UHD
                                    }

                                    else -> Resolution.SD
                                },
                            )

                            videoCodecs.add(
                                when (stream.codec.lowercase()) {
                                    VideoCodec.H264.toString() -> VideoCodec.H264
                                    VideoCodec.HEVC.toString() -> VideoCodec.HEVC
                                    VideoCodec.VVC.toString() -> VideoCodec.VVC
                                    VideoCodec.AV1.toString() -> VideoCodec.AV1
                                    else -> null
                                },
                            )
                        }
                    }

                    MediaStreamType.SUBTITLE -> {
                        stream.displayTitle?.let { subtitleTracks.add(it) }
                    }

                    else -> {}
                }
            }
        }

        return VideoMetadata(
            size = source.size,
            videoTracks = videoTracks,
            audioTracks = audioTracks,
            subtitleTracks = subtitleTracks,
            resolution = resolution,
            videoCodecs = videoCodecs.toSet().toList(),
            displayProfiles = displayProfiles.toSet().toList(),
            audioChannels = audioChannels.toSet().toList(),
            audioCodecs = audioCodecs.toSet().toList(),
            isAtmos = isAtmosAudio,
        )
    }
}
