package app.kanap.playback

import android.content.Context
import android.media.AudioManager
import android.os.Handler
import android.os.Looper
import android.view.Surface
import android.view.SurfaceHolder
import android.view.SurfaceView
import android.view.TextureView
import androidx.core.content.getSystemService
import androidx.media3.common.AdPlaybackState
import androidx.media3.common.AudioAttributes
import androidx.media3.common.BasePlayer
import androidx.media3.common.C
import androidx.media3.common.DeviceInfo
import androidx.media3.common.FlagSet
import androidx.media3.common.Format
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.Player.Commands
import androidx.media3.common.Timeline
import androidx.media3.common.TrackGroup
import androidx.media3.common.TrackSelectionParameters
import androidx.media3.common.Tracks
import androidx.media3.common.VideoSize
import androidx.media3.common.audio.AudioFocusRequestCompat
import androidx.media3.common.audio.AudioManagerCompat
import androidx.media3.common.text.CueGroup
import androidx.media3.common.util.Clock
import androidx.media3.common.util.ListenerSet
import androidx.media3.common.util.Size
import androidx.media3.common.util.Util
import app.kanap.core.BuildConfig
import dev.jdtech.mpv.MPVLib
import dev.jdtech.mpv.MPVLib.MpvEvent
import dev.jdtech.mpv.MPVLib.MpvFormat
import java.io.File
import java.io.IOException
import java.util.concurrent.CopyOnWriteArraySet
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject
import timber.log.Timber

class MPVPlayer(
    context: Context,
    private val audioAttributes: AudioAttributes,
    private var trackSelectionParameters: TrackSelectionParameters,
    private val seekBackIncrement: Long,
    private val seekForwardIncrement: Long,
    videoOutput: String,
    audioOutput: String,
    hwDec: String,
) : BasePlayer(), MPVLib.EventObserver, AudioManager.OnAudioFocusChangeListener {
    private val mpvLib: MPVLib
    private val workingVideoOutput: String

    /** Runs every libmpv call after init on a thread of its own, in order. */
    private val calls = MpvCallQueue()

    /**
     * Every [MPVLib] call after init goes through this, so the main thread never waits for mpv's
     * core: commands and setters are posted in order, getters wait a bounded time.
     */
    private val mpv = MpvCalls()

    private inner class MpvCalls {
        fun command(command: Array<String>) =
            calls.post("command ${command.firstOrNull()}") { mpvLib.command(command) }

        fun setOptionString(name: String, value: String) =
            calls.post("setOptionString $name=$value") { mpvLib.setOptionString(name, value) }

        fun setPropertyBoolean(name: String, value: Boolean) =
            calls.post("set $name=$value") { mpvLib.setPropertyBoolean(name, value) }

        fun setPropertyString(name: String, value: String) =
            calls.post("set $name=$value") { mpvLib.setPropertyString(name, value) }

        fun setPropertyDouble(name: String, value: Double) =
            calls.post("set $name=$value") { mpvLib.setPropertyDouble(name, value) }

        fun setPropertyInt(name: String, value: Int) =
            calls.post("set $name=$value") { mpvLib.setPropertyInt(name, value) }

        fun attachSurface(surface: Surface) =
            calls.post("attachSurface") { mpvLib.attachSurface(surface) }

        fun detachSurface() = calls.post("detachSurface") { mpvLib.detachSurface() }

        fun getPropertyBoolean(name: String): Boolean? =
            calls.read("get $name") { mpvLib.getPropertyBoolean(name) }

        fun getPropertyInt(name: String): Int? =
            calls.read("get $name") { mpvLib.getPropertyInt(name) }

        fun getPropertyDouble(name: String): Double? =
            calls.read("get $name") { mpvLib.getPropertyDouble(name) }
    }

    private val audioManager: AudioManager by lazy { context.getSystemService()!! }
    private var audioFocusCallback: () -> Unit = {}
    private val audioFocusRequest: AudioFocusRequestCompat
    private val handler: Handler = Handler(context.mainLooper)

    init {
        val workingAudioOutput = MPVDeviceWorkarounds.getWorkingAudioOutput(audioOutput)
        val (vo, workingHwDec) = MPVDeviceWorkarounds.getWorkingVideoConfig(videoOutput, hwDec)
        workingVideoOutput = vo

        val configDir = File(context.filesDir, "mpv")
        val cacheDir = File(context.cacheDir, "mpv")

        setupDirectories(context, configDir, cacheDir)

        mpvLib =
            MPVLib.create(context) ?: throw IllegalStateException("MPVLib.create() returned null")

        // Only forward info, warning and error messages to logcat on release builds. Debug builds
        // keep mpv's verbose default.
        if (!BuildConfig.DEBUG) {
            mpvLib.requestLogMessages("info")
        }

        // General
        mpvLib.setOptionString("config", "yes")
        mpvLib.setOptionString("config-dir", configDir.path)
        for (opt in arrayOf("gpu-shader-cache-dir", "icc-cache-dir")) mpvLib.setOptionString(
            opt,
            cacheDir.path,
        )
        mpvLib.setOptionString("profile", "fast")
        mpvLib.setOptionString("vo", workingVideoOutput)
        mpvLib.setOptionString("ao", workingAudioOutput)
        mpvLib.setOptionString("gpu-context", "android")
        mpvLib.setOptionString("opengl-es", "yes")

        // Hardware video decoding
        mpvLib.setOptionString("hwdec", workingHwDec)
        mpvLib.setOptionString("hwdec-codecs", "h264,hevc,mpeg4,mpeg2video,vp8,vp9,av1")

        // TLS
        mpvLib.setOptionString("tls-verify", "no")

        // Cache
        mpvLib.setOptionString("cache", "yes")
        mpvLib.setOptionString("cache-pause-initial", "yes")
        mpvLib.setOptionString("demuxer-max-bytes", "64MiB")
        mpvLib.setOptionString("demuxer-max-back-bytes", "32MiB")

        // Subs
        mpvLib.setOptionString("sub-scale-with-window", "yes")
        mpvLib.setOptionString("sub-use-margins", "no")

        // Language
        // Split on "-" and use last part because media3 does some weird mapping
        // See
        // https://github.com/androidx/media/blob/1.4.0/libraries/common/src/main/java/androidx/media3/common/util/Util.java#L3742
        trackSelectionParameters.preferredAudioLanguages.firstOrNull()?.let {
            mpvLib.setOptionString("alang", it.split("-").last())
        }
        trackSelectionParameters.preferredTextLanguages.firstOrNull()?.let {
            mpvLib.setOptionString("slang", it.split("-").last())
        }

        // Other options
        mpvLib.setOptionString("force-window", "no")
        mpvLib.setOptionString("keep-open", "always")
        mpvLib.setOptionString("save-position-on-quit", "no")
        mpvLib.setOptionString("ytdl", "no")
        mpvLib.setOptionString("audio-set-media-role", "yes")

        mpvLib.init()

        mpvLib.addObserver(this)

        // Observe properties
        data class Property(val name: String, val format: Int)
        arrayOf(
                Property("track-list", MpvFormat.MPV_FORMAT_STRING),
                Property("paused-for-cache", MpvFormat.MPV_FORMAT_FLAG),
                Property("eof-reached", MpvFormat.MPV_FORMAT_FLAG),
                Property("seekable", MpvFormat.MPV_FORMAT_FLAG),
                Property("time-pos", MpvFormat.MPV_FORMAT_INT64),
                Property("duration", MpvFormat.MPV_FORMAT_INT64),
                Property("demuxer-cache-time", MpvFormat.MPV_FORMAT_INT64),
                Property("dwidth", MpvFormat.MPV_FORMAT_INT64),
                Property("dheight", MpvFormat.MPV_FORMAT_INT64),
                Property("speed", MpvFormat.MPV_FORMAT_DOUBLE),
                Property("playlist-count", MpvFormat.MPV_FORMAT_INT64),
                Property("playlist-current-pos", MpvFormat.MPV_FORMAT_INT64),
            )
            .forEach { (name, format) -> mpvLib.observeProperty(name, format) }

        val audioSessionId = audioManager.generateAudioSessionId()
        if (audioSessionId != AudioManager.ERROR) {
            mpvLib.setPropertyInt("audiotrack-session-id", audioSessionId)
            mpvLib.setPropertyInt("aaudio-session-id", audioSessionId)
        }

        audioFocusRequest =
            AudioFocusRequestCompat.Builder(AudioManagerCompat.AUDIOFOCUS_GAIN)
                .setAudioAttributes(audioAttributes)
                .setOnAudioFocusChangeListener(this)
                .build()
        if (!requestAudioFocus()) {
            mpvLib.setPropertyBoolean("pause", true)
        }
    }

    private fun requestAudioFocus(): Boolean =
        AudioManagerCompat.requestAudioFocus(audioManager, audioFocusRequest) ==
            AudioManager.AUDIOFOCUS_REQUEST_GRANTED

    private fun setupDirectories(context: Context, configDir: File, cacheDir: File) {
        Timber.i("mpv config dir: $configDir")
        Timber.i("mpv cache dir: $cacheDir")

        if (!configDir.exists()) configDir.mkdirs()
        if (!cacheDir.exists()) cacheDir.mkdirs()

        writeFontsConf(context, configDir)
    }

    private fun writeFontsConf(context: Context, configDir: File) {
        val configFile = File(configDir, "fonts.conf")
        if (configFile.exists()) return

        val cacheDir = File(context.cacheDir, "fontconfig")
        if (!cacheDir.exists()) cacheDir.mkdirs()

        val config =
            """
            <fontconfig>
                <dir>/system/fonts/</dir>
                <dir>/product/fonts/</dir>

                <cachedir>${cacheDir.path}</cachedir>

                <alias>
                    <family>serif</family>
                    <prefer><family>Noto Serif</family></prefer>
                </alias>

                <alias>
                    <family>sans-serif</family>
                    <prefer>
                        <family>Roboto</family>
                        <family>Noto Sans</family>
                    </prefer>
                </alias>

                <alias>
                    <family>monospace</family>
                    <prefer><family>Droid Sans Mono</family></prefer>
                </alias>

            </fontconfig>
        """
                .trimIndent()

        try {
            configFile.writeText(config)
        } catch (e: IOException) {
            Timber.w("Failed to write fonts.conf: $e")
        }
    }

    // Listeners and notification.
    private val listeners: ListenerSet<Player.Listener> =
        ListenerSet(context.mainLooper, Clock.DEFAULT) { listener: Player.Listener, flags: FlagSet
            ->
            listener.onEvents(this, Player.Events(flags))
        }
    private val videoListeners = CopyOnWriteArraySet<Player.Listener>()

    // Internal state.
    private var internalMediaItems = mutableListOf<MediaItem>()

    @Player.State private var playbackState: Int = STATE_IDLE
    private var currentPlayWhenReady: Boolean = false

    @Player.RepeatMode private var repeatMode: Int = REPEAT_MODE_OFF
    private var currentTracks: Tracks = Tracks.EMPTY
    private var playbackParameters: PlaybackParameters = PlaybackParameters.DEFAULT

    // MPV Custom
    private var isPlayerReady: Boolean = false
    private var released: Boolean = false
    private var currentSurfaceView: SurfaceView? = null
    private var currentSurfaceSize: Size = Size.UNKNOWN
    private var currentVideoSize: VideoSize = VideoSize.UNKNOWN
    private var isSeekable: Boolean = false
    private var currentMediaItemIndex: Int = 0
    private var currentPositionMs: Long? = null
    private var currentDurationMs: Long? = null
    private var currentCacheDurationMs: Long? = null
    private var initialCommands = mutableListOf<Array<String>>()
    private var initialIndex: Int = 0
    private var initialSeekTo: Long = 0L
    private var oldMediaItem: MediaItem? = null

    // mpv events
    override fun eventProperty(property: String) = Unit

    override fun eventProperty(property: String, value: String) {
        handler.post {
            if (released || property != "track-list") return@post
            currentTracks = getTracks(value)
            listeners.sendEvent(EVENT_TRACKS_CHANGED) { listener ->
                listener.onTracksChanged(currentTracks)
            }
        }
    }

    override fun eventProperty(property: String, value: Boolean) {
        handler.post {
            if (released) return@post
            when (property) {
                "eof-reached" -> {
                    if (value && isPlayerReady) {
                        val hasNext = currentMediaItemIndex < (internalMediaItems.size - 1)
                        setPlayerStateAndNotifyIfChanged(
                            playWhenReady = false,
                            playWhenReadyChangeReason =
                                PLAY_WHEN_READY_CHANGE_REASON_END_OF_MEDIA_ITEM,
                            playbackState = if (hasNext) STATE_READY else STATE_ENDED,
                        )
                        if (!hasNext) resetInternalState()
                    }
                }
                "paused-for-cache" -> {
                    if (isPlayerReady) {
                        setPlayerStateAndNotifyIfChanged(
                            playbackState = if (value) STATE_BUFFERING else STATE_READY,
                        )
                    }
                }
                "seekable" -> isSeekable = value
            }
        }
    }

    override fun eventProperty(property: String, value: Long) {
        handler.post {
            if (released) return@post
            when (property) {
                "time-pos" -> currentPositionMs = value * C.MILLIS_PER_SECOND
                "duration" -> currentDurationMs = value * C.MILLIS_PER_SECOND
                "demuxer-cache-time" -> currentCacheDurationMs = value * C.MILLIS_PER_SECOND
                "dwidth" -> currentVideoSize = VideoSize(value.toInt(), currentVideoSize.height)
                "dheight" -> currentVideoSize = VideoSize(currentVideoSize.width, value.toInt())
                "playlist-count" -> {
                    listeners.sendEvent(EVENT_TIMELINE_CHANGED) { listener ->
                        listener.onTimelineChanged(
                            timeline,
                            TIMELINE_CHANGE_REASON_PLAYLIST_CHANGED,
                        )
                    }
                }
                "playlist-current-pos" -> {
                    if (value < 0) {
                        return@post
                    }
                    currentMediaItemIndex = value.toInt()
                    val newMediaItem = currentMediaItem
                    if (oldMediaItem?.mediaId != newMediaItem?.mediaId) {
                        oldMediaItem = newMediaItem
                        listeners.sendEvent(EVENT_MEDIA_ITEM_TRANSITION) { listener ->
                            listener.onMediaItemTransition(
                                newMediaItem,
                                MEDIA_ITEM_TRANSITION_REASON_AUTO,
                            )
                        }
                    }
                }
            }
        }
    }

    override fun eventProperty(property: String, value: Double) {
        handler.post {
            if (released || property != "speed") return@post
            playbackParameters = playbackParameters.withSpeed(value.toFloat())
            listeners.sendEvent(EVENT_PLAYBACK_PARAMETERS_CHANGED) { listener ->
                listener.onPlaybackParametersChanged(playbackParameters)
            }
        }
    }

    override fun event(eventId: Int) {
        handler.post {
            if (released) return@post
            when (eventId) {
                MpvEvent.MPV_EVENT_START_FILE -> {
                    if (!isPlayerReady) initialCommands.forEach { mpv.command(it) }
                }
                MpvEvent.MPV_EVENT_FILE_LOADED -> {
                    isSeekable = mpv.getPropertyBoolean("seekable") == true
                    currentDurationMs =
                        (mpv.getPropertyDouble("duration")?.times(C.MILLIS_PER_SECOND))?.toLong()
                }
                MpvEvent.MPV_EVENT_SEEK -> {
                    setPlayerStateAndNotifyIfChanged(playbackState = STATE_BUFFERING)
                    listeners.sendEvent(EVENT_POSITION_DISCONTINUITY) { listener ->
                        @Suppress("DEPRECATION")
                        listener.onPositionDiscontinuity(DISCONTINUITY_REASON_SEEK)
                    }
                }
                MpvEvent.MPV_EVENT_PLAYBACK_RESTART -> {
                    if (!isPlayerReady) {
                        isPlayerReady = true
                        seekTo(C.TIME_UNSET)
                        if (playWhenReady) {
                            Timber.d("Starting playback...")
                            mpv.setPropertyBoolean("pause", false)
                        }
                        videoListeners.forEach { it.onRenderedFirstFrame() }
                    } else {
                        setPlayerStateAndNotifyIfChanged(playbackState = STATE_READY)
                    }
                }
            }
        }
    }

    private fun setPlayerStateAndNotifyIfChanged(
        playWhenReady: Boolean = getPlayWhenReady(),
        @Player.PlayWhenReadyChangeReason
        playWhenReadyChangeReason: Int = PLAY_WHEN_READY_CHANGE_REASON_USER_REQUEST,
        @Player.State playbackState: Int = getPlaybackState(),
    ) {
        val wasPlaying = isPlaying
        if (playbackState != getPlaybackState()) {
            this.playbackState = playbackState
            listeners.queueEvent(EVENT_PLAYBACK_STATE_CHANGED) { listener ->
                listener.onPlaybackStateChanged(playbackState)
            }
        }
        if (playWhenReady != getPlayWhenReady()) {
            this.currentPlayWhenReady = playWhenReady
            listeners.queueEvent(EVENT_PLAY_WHEN_READY_CHANGED) { listener ->
                listener.onPlayWhenReadyChanged(playWhenReady, playWhenReadyChangeReason)
            }
        }
        if (wasPlaying != isPlaying) {
            listeners.queueEvent(EVENT_IS_PLAYING_CHANGED) { listener ->
                listener.onIsPlayingChanged(isPlaying)
            }
        }
        listeners.flushEvents()
    }

    // Timeline wrapper
    private val timeline: Timeline =
        object : Timeline() {
            override fun getWindowCount(): Int = internalMediaItems.size

            override fun getWindow(
                windowIndex: Int,
                window: Window,
                defaultPositionProjectionUs: Long,
            ): Window {
                val currentMediaItem =
                    internalMediaItems.getOrNull(windowIndex) ?: MediaItem.Builder().build()
                return window.set(
                    /* uid = */ windowIndex,
                    /* mediaItem = */ currentMediaItem,
                    /* manifest = */ null,
                    /* presentationStartTimeMs = */ C.TIME_UNSET,
                    /* windowStartTimeMs = */ C.TIME_UNSET,
                    /* elapsedRealtimeEpochOffsetMs = */ C.TIME_UNSET,
                    /* isSeekable = */ isSeekable,
                    /* isDynamic = */ false,
                    /* liveConfiguration = */ currentMediaItem.liveConfiguration,
                    /* defaultPositionUs = */ 0,
                    /* durationUs = */ Util.msToUs(currentDurationMs ?: C.TIME_UNSET),
                    /* firstPeriodIndex = */ windowIndex,
                    /* lastPeriodIndex = */ windowIndex,
                    /* positionInFirstPeriodUs = */ 0,
                )
            }

            override fun getPeriodCount(): Int = internalMediaItems.size

            override fun getPeriod(periodIndex: Int, period: Period, setIds: Boolean): Period {
                return period.set(
                    periodIndex,
                    periodIndex,
                    periodIndex,
                    Util.msToUs(currentDurationMs ?: C.TIME_UNSET),
                    0,
                    AdPlaybackState.NONE,
                    false,
                )
            }

            override fun getIndexOfPeriod(uid: Any): Int = uid as Int

            override fun getUidOfPeriod(periodIndex: Int): Any = periodIndex
        }

    // OnAudioFocusChangeListener implementation.

    override fun onAudioFocusChange(focusChange: Int) {
        when (focusChange) {
            AudioManager.AUDIOFOCUS_LOSS,
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT -> {
                val oldAudioFocusCallback = audioFocusCallback
                val wasPlaying = isPlaying
                mpv.setPropertyBoolean("pause", true)
                setPlayerStateAndNotifyIfChanged(
                    playWhenReady = false,
                    playWhenReadyChangeReason = PLAY_WHEN_READY_CHANGE_REASON_AUDIO_FOCUS_LOSS,
                )
                audioFocusCallback = {
                    oldAudioFocusCallback()
                    if (wasPlaying) mpv.setPropertyBoolean("pause", false)
                }
            }
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK -> {
                mpv.command(arrayOf("multiply", "volume", "$AUDIO_FOCUS_DUCKING"))
                audioFocusCallback = {
                    mpv.command(arrayOf("multiply", "volume", "${1f / AUDIO_FOCUS_DUCKING}"))
                }
            }
            AudioManager.AUDIOFOCUS_GAIN -> {
                audioFocusCallback()
                audioFocusCallback = {}
            }
        }
    }

    // Player implementation.

    override fun getApplicationLooper(): Looper = handler.looper

    override fun addListener(listener: Player.Listener) {
        listeners.add(listener)
        videoListeners.add(listener)
    }

    override fun removeListener(listener: Player.Listener) {
        listeners.remove(listener)
        videoListeners.remove(listener)
    }

    override fun setMediaItems(mediaItems: MutableList<MediaItem>, resetPosition: Boolean) {
        mpv.command(arrayOf("playlist-clear"))
        mpv.command(arrayOf("playlist-remove", "current"))
        internalMediaItems = mediaItems
    }

    override fun setMediaItems(
        mediaItems: MutableList<MediaItem>,
        startWindowIndex: Int,
        startPositionMs: Long,
    ) {
        setMediaItems(mediaItems, false)
        initialIndex = startWindowIndex
        initialSeekTo = startPositionMs
    }

    override fun addMediaItems(index: Int, mediaItems: MutableList<MediaItem>) {
        internalMediaItems.addAll(index, mediaItems)
        mediaItems.forEach { mediaItem ->
            mpv.command(
                arrayOf(
                    "loadfile",
                    "${mediaItem.localConfiguration?.uri}",
                    "insert-at",
                    index.toString(),
                ),
            )
        }
    }

    override fun moveMediaItems(fromIndex: Int, toIndex: Int, newIndex: Int): Unit =
        TODO("Not yet implemented")

    override fun replaceMediaItems(
        fromIndex: Int,
        toIndex: Int,
        mediaItems: MutableList<MediaItem>,
    ): Unit = TODO("Not yet implemented")

    override fun removeMediaItems(fromIndex: Int, toIndex: Int): Unit = TODO("Not yet implemented")

    override fun getAvailableCommands(): Commands =
        Util.getAvailableCommands(this, permanentAvailableCommands)

    private fun resetInternalState() {
        isPlayerReady = false
        isSeekable = false
        playbackState = STATE_IDLE
        currentPlayWhenReady = false
        currentPositionMs = null
        currentDurationMs = null
        currentCacheDurationMs = null
        currentTracks = Tracks.EMPTY
        playbackParameters = PlaybackParameters.DEFAULT
        initialCommands.clear()
    }

    override fun prepare() {
        internalMediaItems.forEachIndexed { index, mediaItem ->
            mpv.command(
                arrayOf(
                    "loadfile",
                    "${mediaItem.localConfiguration?.uri}",
                    if (index == 0) "replace" else "append",
                ),
            )
        }
        prepareMediaItem(initialIndex)
    }

    override fun getPlaybackState(): Int = playbackState

    override fun getPlaybackSuppressionReason(): Int = PLAYBACK_SUPPRESSION_REASON_NONE

    override fun getPlayerError(): PlaybackException? = null

    override fun setPlayWhenReady(playWhenReady: Boolean) {
        if (currentPlayWhenReady != playWhenReady) {
            setPlayerStateAndNotifyIfChanged(playWhenReady = playWhenReady)
            if (isPlayerReady) {
                // Request audio focus when starting playback
                mpv.setPropertyBoolean("pause", !playWhenReady || !requestAudioFocus())
            }
        }
    }

    override fun getPlayWhenReady(): Boolean = currentPlayWhenReady

    override fun setRepeatMode(repeatMode: Int) {
        this.repeatMode = repeatMode
        mpv.setOptionString("loop-file", if (repeatMode == REPEAT_MODE_ONE) "inf" else "no")
        mpv.setOptionString("loop-playlist", if (repeatMode == REPEAT_MODE_ALL) "inf" else "no")
    }

    override fun getRepeatMode(): Int = repeatMode

    override fun setShuffleModeEnabled(shuffleModeEnabled: Boolean): Unit =
        TODO("Not yet implemented")

    override fun getShuffleModeEnabled(): Boolean = false

    override fun isLoading(): Boolean = false

    override fun seekTo(
        mediaItemIndex: Int,
        positionMs: Long,
        @Player.Command seekCommand: Int,
        isRepeatingCurrentItem: Boolean,
    ) {
        if (mediaItemIndex == currentMediaItemIndex) {
            val seekTo = if (positionMs != C.TIME_UNSET) positionMs else initialSeekTo
            initialSeekTo =
                if (isPlayerReady) {
                    mpv.command(
                        arrayOf(
                            "seek",
                            "${seekTo.toDouble().div(C.MILLIS_PER_SECOND)}",
                            "absolute",
                        ),
                    )
                    0L
                } else {
                    seekTo
                }
        } else {
            prepareMediaItem(mediaItemIndex)
            play()
        }
    }

    private fun prepareMediaItem(index: Int) {
        internalMediaItems.getOrNull(index)?.let { mediaItem ->
            resetInternalState()
            mediaItem.localConfiguration?.subtitleConfigurations?.forEach { subtitle ->
                initialCommands.add(
                    arrayOf(
                        /* command= */ "sub-add",
                        /* url= */ "${subtitle.uri}",
                        /* flags= */ "auto",
                        /* title= */ "${subtitle.label}",
                        /* lang= */ "${subtitle.language}",
                    ),
                )
            }
            // Only set the playlist index when the index is not the currently playing item.
            // Otherwise
            // playback will be restarted.
            // This is a problem on initial load when the first item is still loading causing
            // duplicate
            // external subtitle entries.
            if (currentMediaItemIndex != index) {
                mpv.command(arrayOf("playlist-play-index", "$index"))
            }
            setPlayerStateAndNotifyIfChanged(playbackState = STATE_BUFFERING)
        }
    }

    override fun getSeekBackIncrement(): Long = seekBackIncrement

    override fun getSeekForwardIncrement(): Long = seekForwardIncrement

    override fun getMaxSeekToPreviousPosition(): Long = C.DEFAULT_MAX_SEEK_TO_PREVIOUS_POSITION_MS

    override fun setPlaybackParameters(playbackParameters: PlaybackParameters) {
        if (getPlaybackParameters().speed != playbackParameters.speed) {
            mpv.setPropertyDouble("speed", playbackParameters.speed.toDouble())
        }
    }

    override fun getPlaybackParameters(): PlaybackParameters = playbackParameters

    override fun stop() {
        mpv.command(arrayOf("stop", "keep-playlist"))
    }

    override fun release() {
        AudioManagerCompat.abandonAudioFocusRequest(audioManager, audioFocusRequest)
        resetInternalState()
        released = true
        // Remove the surface callbacks before destroying mpv.
        currentSurfaceView?.holder?.removeCallback(surfaceHolder)
        currentSurfaceView = null
        // Pure Java: removes this from the observer list, no libmpv call.
        mpvLib.removeObserver(this)
        // destroy() waits for mpv's core to quit, and a core stuck on a wedged decoder or a dead
        // connection never does. It runs on the mpv thread, after the calls queued before it, and
        // this returns at once.
        calls.close { mpvLib.destroy() }
    }

    override fun getCurrentTracks(): Tracks = currentTracks

    override fun getTrackSelectionParameters(): TrackSelectionParameters = trackSelectionParameters

    override fun setTrackSelectionParameters(parameters: TrackSelectionParameters) {
        trackSelectionParameters = parameters

        // Disabled track types
        val disabledTrackTypes =
            parameters.disabledTrackTypes.map { MPVTrackType.fromMedia3TrackType(it) }

        // Overrides
        val notOverriddenTypes =
            mutableSetOf(MPVTrackType.VIDEO, MPVTrackType.AUDIO, MPVTrackType.SUBTITLE)
        for ((key) in parameters.overrides) {
            val trackType = MPVTrackType.fromMedia3TrackType(key.type)
            notOverriddenTypes.remove(trackType)
            val id = key.getFormat(0).id ?: continue

            mpv.setPropertyString(trackType.type, id)
        }
        for (trackType in notOverriddenTypes) {
            mpv.setPropertyString(
                trackType.type,
                if (trackType in disabledTrackTypes) "no" else "auto",
            )
        }
    }

    override fun getMediaMetadata(): MediaMetadata = MediaMetadata.EMPTY

    override fun getPlaylistMetadata(): MediaMetadata = MediaMetadata.EMPTY

    override fun setPlaylistMetadata(mediaMetadata: MediaMetadata): Unit =
        TODO("Not yet implemented")

    override fun getCurrentTimeline(): Timeline = timeline

    override fun getCurrentPeriodIndex(): Int = currentMediaItemIndex

    override fun getCurrentMediaItemIndex(): Int = currentMediaItemIndex

    override fun getDuration(): Long = timeline.getWindow(currentMediaItemIndex, window).durationMs

    override fun getCurrentPosition(): Long = currentPositionMs ?: C.TIME_UNSET

    override fun getBufferedPosition(): Long = currentCacheDurationMs ?: contentPosition

    override fun getTotalBufferedDuration(): Long = bufferedPosition

    override fun isPlayingAd(): Boolean = false

    override fun getCurrentAdGroupIndex(): Int = C.INDEX_UNSET

    override fun getCurrentAdIndexInAdGroup(): Int = C.INDEX_UNSET

    override fun getContentPosition(): Long = currentPosition

    override fun getContentBufferedPosition(): Long = bufferedPosition

    override fun getAudioAttributes(): AudioAttributes = audioAttributes

    override fun setVolume(audioVolume: Float): Unit = TODO("Not yet implemented")

    override fun getVolume(): Float = mpv.getPropertyInt("volume")?.div(100f) ?: 0f

    override fun clearVideoSurface(): Unit = TODO("Not yet implemented")

    override fun clearVideoSurface(surface: Surface?): Unit = TODO("Not yet implemented")

    override fun setVideoSurface(surface: Surface?): Unit = TODO("Not yet implemented")

    override fun setVideoSurfaceHolder(surfaceHolder: SurfaceHolder?): Unit =
        TODO("Not yet implemented")

    override fun clearVideoSurfaceHolder(surfaceHolder: SurfaceHolder?): Unit =
        TODO("Not yet implemented")

    override fun setVideoSurfaceView(surfaceView: SurfaceView?) {
        currentSurfaceView?.holder?.removeCallback(surfaceHolder)
        currentSurfaceView = surfaceView
        surfaceView?.holder?.addCallback(surfaceHolder)
    }

    override fun clearVideoSurfaceView(surfaceView: SurfaceView?) {
        if (surfaceView === currentSurfaceView) {
            surfaceView?.holder?.removeCallback(surfaceHolder)
            currentSurfaceView = null
        }
    }

    override fun setVideoTextureView(textureView: TextureView?): Unit = TODO("Not yet implemented")

    override fun clearVideoTextureView(textureView: TextureView?): Unit =
        TODO("Not yet implemented")

    override fun getVideoSize(): VideoSize = currentVideoSize

    override fun getSurfaceSize(): Size {
        // Cached from surfaceChanged: the values are its arguments, and a read from mpv could
        // block the caller on a stuck core.
        return currentSurfaceSize
    }

    override fun getCurrentCues(): CueGroup = CueGroup(emptyList(), 0)

    override fun getDeviceInfo(): DeviceInfo =
        DeviceInfo.Builder(DeviceInfo.PLAYBACK_TYPE_LOCAL).setMaxVolume(100).build()

    override fun getDeviceVolume(): Int = mpv.getPropertyInt("volume") ?: 0

    override fun isDeviceMuted(): Boolean = mpv.getPropertyBoolean("mute") ?: false

    private fun useSystemVolume(): Nothing =
        throw IllegalArgumentException(
            "You should use global volume controls. Check out AUDIO_SERVICE.",
        )

    @Deprecated("Deprecated in Java")
    override fun setDeviceVolume(volume: Int): Unit = useSystemVolume()

    override fun setDeviceVolume(volume: Int, flags: Int) {
        mpv.setPropertyInt("volume", volume)
    }

    @Deprecated("Deprecated in Java") override fun increaseDeviceVolume(): Unit = useSystemVolume()

    override fun increaseDeviceVolume(flags: Int): Unit = useSystemVolume()

    @Deprecated("Deprecated in Java") override fun decreaseDeviceVolume(): Unit = useSystemVolume()

    override fun decreaseDeviceVolume(flags: Int): Unit = useSystemVolume()

    @Deprecated("Deprecated in Java")
    override fun setDeviceMuted(muted: Boolean): Unit = useSystemVolume()

    override fun setDeviceMuted(muted: Boolean, flags: Int) {
        mpv.setPropertyBoolean("mute", muted)
    }

    override fun mute() {
        mpv.setPropertyBoolean("mute", true)
    }

    override fun unmute() {
        mpv.setPropertyBoolean("mute", false)
    }

    override fun setAudioAttributes(
        audioAttributes: AudioAttributes,
        handleAudioFocus: Boolean,
    ): Unit = TODO("Not yet implemented")

    fun updateZoomMode(enabled: Boolean) {
        val margins = if (enabled) "yes" else "no"
        mpv.setOptionString("panscan", if (enabled) "1" else "0")
        mpv.setOptionString("sub-use-margins", margins)
        mpv.setOptionString("sub-ass-force-margins", margins)
    }

    private val surfaceHolder: SurfaceHolder.Callback =
        object : SurfaceHolder.Callback {
            override fun surfaceCreated(holder: SurfaceHolder) {
                mpv.attachSurface(holder.surface)
                mpv.setOptionString("force-window", "yes")
                mpv.setOptionString("vo", workingVideoOutput)
            }

            override fun surfaceChanged(
                holder: SurfaceHolder,
                format: Int,
                width: Int,
                height: Int,
            ) {
                currentSurfaceSize = Size(width, height)
                mpv.setPropertyString("android-surface-size", "${width}x$height")
            }

            override fun surfaceDestroyed(holder: SurfaceHolder) {
                mpv.setOptionString("vo", "null")
                mpv.setOptionString("force-window", "no")
                mpv.detachSurface()
                // The surface goes away when this returns, so wait for mpv to let go of it, but
                // not into an ANR when mpv's core is stuck. If it is, mpv detaches when it gets
                // to it; until then it renders into a surface that is gone, which fails without
                // harm.
                if (calls.read("drain", SURFACE_DETACH_TIMEOUT_MS) { true } != true) {
                    Timber.w("mpv did not detach the surface within $SURFACE_DETACH_TIMEOUT_MS ms")
                }
            }
        }

    companion object {
        /** Fraction to which audio volume is ducked on loss of audio focus */
        private const val AUDIO_FOCUS_DUCKING = 0.5f

        /** How long the main thread waits for mpv to detach a surface that goes away. */
        private const val SURFACE_DETACH_TIMEOUT_MS = 2_000L

        private val permanentAvailableCommands: Commands =
            Commands.Builder()
                .addAll(
                    COMMAND_PLAY_PAUSE,
                    COMMAND_SET_SPEED_AND_PITCH,
                    COMMAND_GET_CURRENT_MEDIA_ITEM,
                    COMMAND_GET_METADATA,
                    COMMAND_CHANGE_MEDIA_ITEMS,
                    COMMAND_SET_VIDEO_SURFACE,
                    COMMAND_GET_TRACKS,
                    COMMAND_SET_TRACK_SELECTION_PARAMETERS,
                )
                .build()

        private fun JSONObject.optNullableString(name: String): String? =
            if (isNull(name)) null else getString(name)

        private fun createTracksGroupfromMpvJson(json: JSONObject): Tracks.Group {
            val trackType = MPVTrackType.entries.first { it.type == json.optString("type") }

            // Base format shared between video, audio and subtitles
            val baseFormat =
                Format.Builder()
                    .setId(json.optInt("id"))
                    .setLabel(json.optNullableString("title"))
                    .setLanguage(json.optNullableString("lang"))
                    .setSelectionFlags(
                        if (json.optBoolean("default")) C.SELECTION_FLAG_DEFAULT else 0,
                    )
                    .setCodecs(json.optNullableString("codec"))
                    .build()

            // Video, audio and subtitle specific values
            val format = baseFormat.buildUpon()
            when (trackType) {
                MPVTrackType.VIDEO ->
                    format
                        .setSampleMimeType("video/${baseFormat.codecs}")
                        .setWidth(json.optInt("demux-w", Format.NO_VALUE))
                        .setHeight(json.optInt("demux-h", Format.NO_VALUE))
                        .setFrameRate(
                            if (json.isNull("demux-fps")) Format.NO_VALUE.toFloat()
                            else json.getDouble("demux-fps").toFloat(),
                        )

                MPVTrackType.AUDIO ->
                    format
                        .setSampleMimeType("audio/${baseFormat.codecs}")
                        .setChannelCount(json.optInt("demux-channel-count", Format.NO_VALUE))
                        .setSampleRate(json.optInt("demux-samplerate", Format.NO_VALUE))

                MPVTrackType.SUBTITLE -> format.setSampleMimeType("text/${baseFormat.codecs}")
            }

            val trackGroup = TrackGroup(format.build())

            return Tracks.Group(
                trackGroup,
                false,
                IntArray(trackGroup.length) { C.FORMAT_HANDLED },
                BooleanArray(trackGroup.length) { json.optBoolean("selected") },
            )
        }

        private fun getTracks(trackList: String): Tracks =
            try {
                val tracks = JSONArray(trackList)
                Tracks(
                    List(tracks.length()) {
                        createTracksGroupfromMpvJson(tracks.getJSONObject(it))
                    },
                )
            } catch (_: JSONException) {
                Tracks.EMPTY
            }
    }
}

enum class MPVTrackType(val type: String) {
    VIDEO("video"),
    AUDIO("audio"),
    SUBTITLE("sub");

    companion object {
        fun fromMedia3TrackType(trackType: Int): MPVTrackType =
            when (trackType) {
                C.TRACK_TYPE_VIDEO -> VIDEO
                C.TRACK_TYPE_AUDIO -> AUDIO
                else -> SUBTITLE
            }
    }
}
