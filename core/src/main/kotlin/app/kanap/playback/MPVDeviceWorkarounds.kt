package app.kanap.playback

import android.os.Build
import timber.log.Timber

/**
 * Replaces mpv configurations that are known to be broken on certain devices with working
 * alternatives, because some manufacturers ship broken implementations of the Android APIs mpv
 * builds on.
 */
internal object MPVDeviceWorkarounds {
    private val brokenPixels =
        listOf(
            "Pixel 11",
            "Pixel 11 Pro",
            "Pixel 11 Pro XL",
            "Pixel 11 Pro Fold",
        )

    /**
     * Returns [audioOutput], or a working alternative when it is known to be broken on this device.
     *
     * Samsung devices are known to have a broken AAudio implementation, which freezes playback upon
     * seeking.
     *
     * See https://github.com/mpv-android/mpv-android/issues/1283
     */
    fun getWorkingAudioOutput(audioOutput: String): String {
        if (
            !"samsung".equals(Build.MANUFACTURER, ignoreCase = true) ||
                !"aaudio".equals(audioOutput, ignoreCase = true)
        ) {
            return audioOutput
        }
        Timber.i(
            "Audio output 'aaudio' is known to be broken on samsung devices, using 'audiotrack' instead",
        )
        return "audiotrack"
    }

    /**
     * Returns [videoOutput] and [hwDec], or working alternatives when they are known to be broken
     * on this device.
     *
     * Pixel 11 devices are known to have a broken zero-copy MediaCodec implementation, which
     * permanently freezes playback when switching subtitle tracks. Copy-back decoding avoids the
     * broken zero-copy path.
     *
     * Confirmed on a Pixel 11 Pro with the Android 17 DP11 beta; the whole family shares the same
     * Tensor G6 codec stack. Re-test with stable Android 17 and remove when fixed.
     */
    fun getWorkingVideoConfig(videoOutput: String, hwDec: String): Pair<String, String> {
        if (
            !"Google".equals(Build.MANUFACTURER, ignoreCase = true) ||
                brokenPixels.none { it.equals(Build.MODEL, ignoreCase = true) } ||
                !"mediacodec".equals(hwDec, ignoreCase = true)
        ) {
            return Pair(videoOutput, hwDec)
        }
        Timber.i(
            "Video output '$videoOutput' with hardware decoding '$hwDec' is known to be broken on Google devices (${brokenPixels.joinToString()}), using '$videoOutput' with 'mediacodec-copy' instead",
        )
        return Pair(videoOutput, "mediacodec-copy")
    }
}
