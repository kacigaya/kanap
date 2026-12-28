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
