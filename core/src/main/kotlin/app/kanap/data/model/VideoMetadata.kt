package app.kanap.data.model

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.jellyfin.sdk.model.api.MediaStreamType
import org.jellyfin.sdk.model.api.VideoRangeType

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
    suspend fun parse(source: KanapSource): VideoMetadata =
        withContext(Dispatchers.Default) {
            val video = source.mediaStreams.filter { it.type == MediaStreamType.VIDEO }
            val audio = source.mediaStreams.filter { it.type == MediaStreamType.AUDIO }
            val subtitles = source.mediaStreams.filter { it.type == MediaStreamType.SUBTITLE }
            VideoMetadata(
                size = source.size,
                videoTracks = video.mapNotNull { it.displayTitle },
                audioTracks = audio.mapNotNull { it.displayTitle },
                subtitleTracks = subtitles.mapNotNull { it.displayTitle },
                resolution = video.map { it.resolution() },
                videoCodecs =
                    video
                        .map { stream ->
                            VideoCodec.entries.find {
                                it.toString() == stream.codec.lowercase()
                            }
                        }
                        .distinct(),
                displayProfiles = video.mapNotNull { it.displayProfile() }.distinct(),
                audioChannels =
                    audio
                        .map { stream ->
                            AudioChannel.entries.find { it.raw == stream.channelLayout }
                                ?: AudioChannel.CH_2_0
                        }
                        .distinct(),
                audioCodecs =
                    audio
                        .map { stream ->
                            AudioCodec.entries.find {
                                it.toString() == stream.codec.lowercase()
                            }
                        }
                        .distinct(),
                isAtmos = audio.mapNotNull { it.displayTitle?.contains("ATMOS", true) },
            )
        }

    /** The height and the width of a [MediaStreamType.VIDEO] stream are not null. */
    private fun KanapMediaStream.resolution(): Resolution =
        when {
            height!! <= 1080 && width!! <= 1920 -> Resolution.HD
            height!! <= 2160 && width!! <= 3840 -> Resolution.UHD
            else -> Resolution.SD
        }

    private fun KanapMediaStream.displayProfile(): DisplayProfile? =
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
        }
}
