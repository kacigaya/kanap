package app.kanap.ui.player

import android.content.res.Resources
import android.media.AudioManager
import android.os.Build
import android.os.SystemClock
import android.provider.Settings
import android.view.GestureDetector
import android.view.MotionEvent
import android.view.ScaleGestureDetector
import android.view.WindowInsets
import android.view.WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_FULL
import android.view.WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_OFF
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import app.kanap.PlayerActivity
import app.kanap.core.R as CoreR
import app.kanap.data.AppPreferences
import app.kanap.isControlsLocked
import app.kanap.playback.MPVPlayer
import app.kanap.playback.PlayerChapter
import app.kanap.playback.Trickplay
import app.kanap.util.Constants
import app.kanap.util.dip
import kotlin.math.abs
import timber.log.Timber

private const val JUMP_WINDOW = 900L
private const val MESSAGE_TIME = 1_200L

class PlayerGestureHelper(
    private val appPreferences: AppPreferences,
    private val activity: PlayerActivity,
    private val playerView: PlayerView,
    private val audioManager: AudioManager,
    private val overlay: PlayerOverlayState,
) {
    /**
     * Tracks whether video content should fill the screen, cutting off unwanted content on the
     * sides. Useful on wide-screen phones to remove black bars from some movies.
     */
    var isZoomEnabled = false

    /**
     * Tracks a value during a swipe gesture (between multiple onScroll calls). When the gesture
     * starts it's reset to an initial value and gets increased or decreased (depending on the
     * direction) as the gesture progresses.
     */
    private var swipeGestureValueTrackerVolume = -1f
    private var swipeGestureValueTrackerBrightness = -1f
    private var swipeGestureValueTrackerProgress = -1L

    private var swipeGestureVolumeOpen = false
    private var swipeGestureBrightnessOpen = false
    private var swipeGestureProgressOpen = false

    private var lastScaleEvent: Long = 0

    private var playbackSpeedIncrease: Float = 2f
    private var lastPlaybackSpeed: Float = 0f

    private val screenWidth = Resources.getSystem().displayMetrics.widthPixels
    private val screenHeight = Resources.getSystem().displayMetrics.heightPixels

    var currentTrickplay: Trickplay? = null
    private var wereControlsVisible = false
    private var lastJump = 0L
    private var isJumpTap = false

    private var currentNumberOfPointers: Int = 0

    private val tapGestureDetector =
        GestureDetector(
            playerView.context,
            object : GestureDetector.SimpleOnGestureListener() {
                override fun onSingleTapUp(e: MotionEvent): Boolean {
                    val isJumping = SystemClock.uptimeMillis() - lastJump < JUMP_WINDOW
                    isJumpTap = !isControlsLocked && isJumping && jump(e)
                    return isJumpTap
                }

                override fun onSingleTapConfirmed(e: MotionEvent): Boolean {
                    if (isJumpTap) return true
                    playerView.apply {
                        if (!isControllerFullyVisible) showController() else hideController()
                    }

                    return true
                }

                override fun onLongPress(e: MotionEvent) {
                    // Disables long press gesture if view is locked
                    if (isControlsLocked) return

                    // Stop long press gesture when more than 1 pointer
                    if (currentNumberOfPointers > 1) return

                    // This is a temporary solution for chapter skipping.
                    // TODO: Remove this after implementing #636
                    if (appPreferences.getValue(appPreferences.playerGesturesChapterSkip)) {
                        handleChapterSkip(e)
                    } else {
                        enableSpeedIncrease()
                    }
                }

                override fun onDoubleTap(e: MotionEvent): Boolean {
                    // Disables double tap gestures if view is locked
                    if (isControlsLocked) return false

                    if (!jump(e)) togglePlayback()
                    return true
                }
            },
        )

    private fun jump(event: MotionEvent): Boolean {
        val isForward = tappedSide(event) ?: return false
        if (isForward) fastForward() else rewind()
        return true
    }

    private fun tappedSide(event: MotionEvent): Boolean? {
        val area = playerView.measuredWidth / 5
        return when {
            event.x < area * 2 -> false
            event.x >= area * 3 -> true
            else -> null
        }
    }

    private fun enableSpeedIncrease() {
        playerView.player?.let {
            if (it.isPlaying) {
                lastPlaybackSpeed = it.playbackParameters.speed
                it.setPlaybackSpeed(playbackSpeedIncrease)
                playerView.removeCallbacks(hideMessageAction)
                overlay.message =
                    PlayerMessage(speedText(playbackSpeedIncrease), CoreR.drawable.ic_speed_forward)
            }
        }
    }

    private fun handleChapterSkip(e: MotionEvent) {
        if (isControlsLocked) {
            return
        }

        when (tappedSide(e)) {
            false -> activity.viewModel.seekToPreviousChapter()?.let(::displayChapter)
            true ->
                if (activity.viewModel.isLastChapter()) {
                    playerView.player?.seekToNextMediaItem()
                } else {
                    activity.viewModel.seekToNextChapter()?.let(::displayChapter)
                }
            null -> Unit
        }
    }

    private fun displayChapter(chapter: PlayerChapter) {
        val duration = playerView.player?.duration ?: 0
        showMessage(
            PlayerMessage(
                text =
                    chapter.name?.ifBlank { null } ?: playerTime(chapter.startPosition, duration),
                image = currentTrickplay?.imageAt(chapter.startPosition),
            ),
        )
    }

    fun showMessage(message: PlayerMessage) {
        overlay.message = message
        playerView.removeCallbacks(hideMessageAction)
        playerView.postDelayed(hideMessageAction, MESSAGE_TIME)
    }

    private fun fastForward() =
        jumpBy(appPreferences.getValue(appPreferences.playerSeekForwardInc), isForward = true)

    private fun rewind() =
        jumpBy(appPreferences.getValue(appPreferences.playerSeekBackInc), isForward = false)

    private fun jumpBy(milliseconds: Long, isForward: Boolean) {
        val player = playerView.player ?: return
        val offset = if (isForward) milliseconds else -milliseconds
        player.seekTo((player.currentPosition + offset).coerceAtLeast(0))
        val previous = overlay.jump?.takeIf { it.isForward == isForward }?.seconds ?: 0
        overlay.jump = PlayerJump(isForward, previous + (milliseconds / 1000).toInt())
        lastJump = SystemClock.uptimeMillis()
        playerView.removeCallbacks(hideJumpAction)
        playerView.postDelayed(hideJumpAction, JUMP_WINDOW)
    }

    private fun togglePlayback() {
        val player = playerView.player ?: return
        player.playWhenReady = !player.playWhenReady
        val (label, icon) =
            if (player.playWhenReady) {
                CoreR.string.player_controls_play to CoreR.drawable.ic_play_filled
            } else {
                CoreR.string.player_controls_pause to CoreR.drawable.ic_pause
            }
        showMessage(PlayerMessage(activity.getString(label), icon))
    }

    private val seekGestureDetector =
        GestureDetector(
            playerView.context,
            object : GestureDetector.SimpleOnGestureListener() {
                override fun onScroll(
                    firstEvent: MotionEvent?,
                    currentEvent: MotionEvent,
                    distanceX: Float,
                    distanceY: Float,
                ): Boolean {
                    if (firstEvent == null) return false
                    // Excludes area where app gestures conflicting with system gestures
                    if (inExclusionArea(firstEvent)) return false
                    // Disables seek gestures if view is locked
                    if (isControlsLocked) return false

                    // Check whether swipe was oriented vertically
                    if (abs(distanceY / distanceX) < 2) {
                        return if (
                            (abs(currentEvent.x - firstEvent.x) > 50 || swipeGestureProgressOpen) &&
                                !swipeGestureBrightnessOpen &&
                                !swipeGestureVolumeOpen &&
                                (SystemClock.elapsedRealtime() - lastScaleEvent) > 200
                        ) {
                            val currentPos = playerView.player?.currentPosition ?: 0
                            val vidDuration = (playerView.player?.duration ?: 0).coerceAtLeast(0)

                            val difference = ((currentEvent.x - firstEvent.x) * 90).toLong()
                            val newPos = (currentPos + difference).coerceIn(0, vidDuration)

                            swipeGestureValueTrackerProgress = newPos
                            if (overlay.scrubPosition == null) {
                                wereControlsVisible = overlay.controlsVisible
                                activity.keepControls(true)
                            }
                            overlay.scrubPosition = newPos

                            swipeGestureProgressOpen = true
                            true
                        } else {
                            false
                        }
                    }
                    return true
                }
            },
        )

    private val vbGestureDetector =
        GestureDetector(
            playerView.context,
            object : GestureDetector.SimpleOnGestureListener() {
                override fun onScroll(
                    firstEvent: MotionEvent?,
                    currentEvent: MotionEvent,
                    distanceX: Float,
                    distanceY: Float,
                ): Boolean {
                    if (firstEvent == null) return false
                    // Excludes area where app gestures conflicting with system gestures
                    if (inExclusionArea(firstEvent)) return false
                    // Disables volume gestures when player is locked
                    if (isControlsLocked) return false

                    if (abs(distanceY / distanceX) < 2) return false

                    if (swipeGestureValueTrackerProgress > -1 || swipeGestureProgressOpen) {
                        return false
                    }

                    val viewCenterX = playerView.measuredWidth / 2

                    // Distance to swipe to go from min to max
                    val distanceFull =
                        playerView.measuredHeight * Constants.FULL_SWIPE_RANGE_SCREEN_RATIO
                    val ratioChange = distanceY / distanceFull

                    if (firstEvent.x.toInt() > viewCenterX) {
                        // Swiping on the right, change volume

                        val currentVolume = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
                        if (swipeGestureValueTrackerVolume == -1f)
                            swipeGestureValueTrackerVolume = currentVolume.toFloat()

                        changeVolume(swipeGestureValueTrackerVolume / maxVolume + ratioChange)

                        swipeGestureVolumeOpen = true
                    } else {
                        // Swiping on the left, change brightness
                        val window = activity.window
                        val brightnessRange = BRIGHTNESS_OVERRIDE_OFF..BRIGHTNESS_OVERRIDE_FULL

                        // Initialize on first swipe
                        if (swipeGestureValueTrackerBrightness == -1f) {
                            val brightness = window.attributes.screenBrightness
                            Timber.d(
                                "Brightness ${Settings.System.getFloat(activity.contentResolver, Settings.System.SCREEN_BRIGHTNESS)}",
                            )
                            swipeGestureValueTrackerBrightness =
                                when (brightness) {
                                    in brightnessRange -> brightness
                                    else ->
                                        Settings.System.getFloat(
                                            activity.contentResolver,
                                            Settings.System.SCREEN_BRIGHTNESS,
                                        ) / 255
                                }
                        }
                        changeBrightness(swipeGestureValueTrackerBrightness + ratioChange)

                        swipeGestureBrightnessOpen = true
                    }
                    return true
                }
            },
        )

    private val maxVolume
        get() = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC)

    private fun changeVolume(level: Float) {
        swipeGestureValueTrackerVolume = level.coerceIn(0f, 1f) * maxVolume
        audioManager.setStreamVolume(
            AudioManager.STREAM_MUSIC,
            swipeGestureValueTrackerVolume.toInt(),
            0,
        )
        overlay.volume = level.coerceIn(0f, 1f)
        overlay.isVolumeVisible = true
    }

    private fun changeBrightness(level: Float) {
        swipeGestureValueTrackerBrightness =
            level.coerceIn(BRIGHTNESS_OVERRIDE_OFF, BRIGHTNESS_OVERRIDE_FULL)
        activity.window.attributes =
            activity.window.attributes.apply {
                screenBrightness = swipeGestureValueTrackerBrightness
            }
        overlay.brightness = swipeGestureValueTrackerBrightness
        overlay.isBrightnessVisible = true
    }

    fun setVolume(level: Float) {
        changeVolume(level)
        hideVolumeLater()
    }

    fun setBrightness(level: Float) {
        changeBrightness(level)
        hideBrightnessLater()
    }

    private fun hideVolumeLater() {
        playerView.removeCallbacks(hideGestureVolumeIndicatorOverlayAction)
        playerView.postDelayed(hideGestureVolumeIndicatorOverlayAction, 1000)
    }

    private fun hideBrightnessLater() {
        playerView.removeCallbacks(hideGestureBrightnessIndicatorOverlayAction)
        playerView.postDelayed(hideGestureBrightnessIndicatorOverlayAction, 1000)
    }

    private val hideGestureVolumeIndicatorOverlayAction = Runnable {
        overlay.isVolumeVisible = false
    }

    private val hideGestureBrightnessIndicatorOverlayAction = Runnable {
        overlay.isBrightnessVisible = false
        if (appPreferences.getValue(appPreferences.playerGesturesBrightnessRemember)) {
            appPreferences.setValue(
                appPreferences.playerBrightness,
                activity.window.attributes.screenBrightness,
            )
        }
    }

    private val hideMessageAction = Runnable { overlay.message = null }

    private val hideJumpAction = Runnable { overlay.jump = null }

    /** Handles scale/zoom gesture */
    private val zoomGestureDetector =
        ScaleGestureDetector(
                playerView.context,
                object : ScaleGestureDetector.OnScaleGestureListener {
                    override fun onScaleBegin(detector: ScaleGestureDetector): Boolean = true

                    override fun onScale(detector: ScaleGestureDetector): Boolean {
                        // Disables zoom gesture if view is locked
                        if (isControlsLocked) return false
                        lastScaleEvent = SystemClock.elapsedRealtime()
                        val scaleFactor = detector.scaleFactor
                        if (
                            abs(scaleFactor - Constants.ZOOM_SCALE_BASE) >
                                Constants.ZOOM_SCALE_THRESHOLD
                        ) {
                            val enableZoom = scaleFactor > 1
                            updateZoomMode(enableZoom)
                        }
                        return true
                    }

                    override fun onScaleEnd(detector: ScaleGestureDetector) = Unit
                },
            )
            .apply { isQuickScaleEnabled = false }

    fun updateZoomMode(enabled: Boolean) {
        if (playerView.player is MPVPlayer) {
            (playerView.player as MPVPlayer).updateZoomMode(enabled)
        } else {
            playerView.resizeMode =
                if (enabled) AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                else AspectRatioFrameLayout.RESIZE_MODE_FIT
        }
        isZoomEnabled = enabled
    }

    private fun releaseAction(event: MotionEvent) {
        if (event.action == MotionEvent.ACTION_UP || event.action == MotionEvent.ACTION_CANCEL) {
            if (overlay.isVolumeVisible) {
                hideVolumeLater()
                swipeGestureVolumeOpen = false
            }
            if (overlay.isBrightnessVisible) {
                hideBrightnessLater()
                swipeGestureBrightnessOpen = false
            }
            overlay.scrubPosition?.let { position ->
                playerView.player?.seekTo(position)
                overlay.scrubPosition = null
                swipeGestureProgressOpen = false
                swipeGestureValueTrackerProgress = -1L
                activity.keepControls(false)
                if (!wereControlsVisible) playerView.hideController()
            }
            currentNumberOfPointers = 0
        }
        if (
            lastPlaybackSpeed > 0 &&
                (event.action == MotionEvent.ACTION_UP || event.action == MotionEvent.ACTION_CANCEL)
        ) {
            playerView.player?.setPlaybackSpeed(lastPlaybackSpeed)
            lastPlaybackSpeed = 0f
            overlay.message = null
        }
    }

    /** Check if [firstEvent] is in the gesture exclusion area */
    private fun inExclusionArea(firstEvent: MotionEvent): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val insets =
                playerView.rootWindowInsets.getInsetsIgnoringVisibility(
                    WindowInsets.Type.systemGestures(),
                )

            if (
                (firstEvent.x < insets.left) ||
                    (firstEvent.x > (screenWidth - insets.right)) ||
                    (firstEvent.y < insets.top) ||
                    (firstEvent.y > (screenHeight - insets.bottom))
            ) {
                return true
            }
        } else if (
            firstEvent.y < playerView.resources.dip(Constants.GESTURE_EXCLUSION_AREA_VERTICAL) ||
                firstEvent.y >
                    screenHeight -
                        playerView.resources.dip(Constants.GESTURE_EXCLUSION_AREA_VERTICAL) ||
                firstEvent.x <
                    playerView.resources.dip(Constants.GESTURE_EXCLUSION_AREA_HORIZONTAL) ||
                firstEvent.x >
                    screenWidth -
                        playerView.resources.dip(Constants.GESTURE_EXCLUSION_AREA_HORIZONTAL)
        ) {
            return true
        }
        return false
    }

    init {
        if (
            appPreferences.getValue(appPreferences.playerGesturesVB) &&
                appPreferences.getValue(appPreferences.playerGesturesBrightnessRemember)
        ) {
            activity.window.attributes =
                activity.window.attributes.apply {
                    screenBrightness = appPreferences.getValue(appPreferences.playerBrightness)
                }
        }

        updateZoomMode(appPreferences.getValue(appPreferences.playerGesturesStartMaximized))

        @Suppress("ClickableViewAccessibility")
        playerView.setOnTouchListener { _, event ->
            if (overlay.panel != null) {
                if (event.action == MotionEvent.ACTION_UP) activity.closePanel()
                return@setOnTouchListener true
            }
            if (playerView.useController) {
                currentNumberOfPointers = event.pointerCount
                when (event.pointerCount) {
                    1 -> {
                        tapGestureDetector.onTouchEvent(event)
                        if (appPreferences.getValue(appPreferences.playerGesturesVB))
                            vbGestureDetector.onTouchEvent(event)
                        if (appPreferences.getValue(appPreferences.playerGesturesSeek))
                            seekGestureDetector.onTouchEvent(event)
                    }
                    2 -> {
                        if (appPreferences.getValue(appPreferences.playerGesturesZoom))
                            zoomGestureDetector.onTouchEvent(event)
                    }
                }
            }
            releaseAction(event)
            true
        }
    }
}
