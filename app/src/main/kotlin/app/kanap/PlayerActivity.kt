package app.kanap

import android.app.AppOpsManager
import android.app.PictureInPictureParams
import android.content.Context
import android.content.Intent
import android.content.pm.ActivityInfo
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.graphics.Rect
import android.media.AudioManager
import android.os.Build
import android.os.Bundle
import android.os.Process
import android.util.Rational
import android.view.SurfaceView
import android.view.View
import android.view.WindowManager
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.absolutePadding
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.media3.common.C
import androidx.media3.session.MediaSession
import androidx.media3.ui.PlayerControlView
import androidx.media3.ui.PlayerView
import androidx.media3.ui.R as Media3R
import androidx.media3.ui.SubtitleView
import app.kanap.core.R as CoreR
import app.kanap.data.model.KanapEpisode
import app.kanap.data.model.KanapItem
import app.kanap.data.model.KanapSeason
import app.kanap.data.model.KanapShow
import app.kanap.databinding.ActivityPlayerBinding
import app.kanap.ui.player.NextEpisodeCard
import app.kanap.ui.player.PlayerControls
import app.kanap.ui.player.PlayerControlsAction
import app.kanap.ui.player.PlayerControlsState
import app.kanap.ui.player.PlayerGestureHelper
import app.kanap.ui.player.PlayerJumpFeedback
import app.kanap.ui.player.PlayerLevels
import app.kanap.ui.player.PlayerMessage
import app.kanap.ui.player.PlayerMessages
import app.kanap.ui.player.PlayerOverlayState
import app.kanap.ui.player.PlayerPane
import app.kanap.ui.player.PlayerPanel
import app.kanap.ui.player.PlayerPanelActions
import app.kanap.ui.player.PlayerPanelContent
import app.kanap.ui.player.PlayerPanelHost
import app.kanap.ui.player.SkipButton
import app.kanap.ui.player.episodeCode
import app.kanap.ui.player.onControlsAction
import app.kanap.ui.player.rememberPlayerControlsState
import app.kanap.ui.player.rememberPlayerOptionsState
import app.kanap.ui.player.rememberPlayerPane
import app.kanap.ui.theme.KanapTheme
import app.kanap.viewmodel.PlayerEvents
import app.kanap.viewmodel.PlayerViewModel
import app.kit.theme.ThemeMode
import java.util.UUID
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.jellyfin.sdk.model.api.BaseItemKind
import timber.log.Timber

var isControlsLocked: Boolean = false

fun Context.startPlayer(item: KanapItem) {
    val kind =
        when (item) {
            is KanapEpisode -> BaseItemKind.EPISODE
            is KanapSeason -> BaseItemKind.SEASON
            is KanapShow -> BaseItemKind.SERIES
            else -> BaseItemKind.MOVIE
        }
    startActivity(
        Intent(this, PlayerActivity::class.java)
            .putExtra("itemId", item.id.toString())
            .putExtra("itemKind", kind.serialName),
    )
}

private const val SUBTITLES_ABOVE_TOOLS = 0.32f

class PlayerActivity : BasePlayerActivity() {

    private val appPreferences by lazy { kanap.preferences }

    lateinit var binding: ActivityPlayerBinding
    private var playerGestureHelper: PlayerGestureHelper? = null
    override val viewModel: PlayerViewModel by viewModels()
    private val overlayState = PlayerOverlayState()
    private var isPip by mutableStateOf(false)
    private var wasZoom: Boolean = false
    private var pictureScale = 1f
    private var pictureOffset = Offset.Zero

    private val isPipSupported by lazy {
        // Check if device has PiP feature
        if (!packageManager.hasSystemFeature(PackageManager.FEATURE_PICTURE_IN_PICTURE)) {
            return@lazy false
        }

        // Check if PiP is enabled for the app
        val appOps = getSystemService(APP_OPS_SERVICE) as AppOpsManager?
        appOps?.checkOpNoThrow(
            AppOpsManager.OPSTR_PICTURE_IN_PICTURE,
            Process.myUid(),
            packageName,
        ) == AppOpsManager.MODE_ALLOWED
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val itemId = UUID.fromString(intent.extras!!.getString("itemId"))
        val itemKind = intent.extras!!.getString("itemKind")
        val startFromBeginning = intent.extras!!.getBoolean("startFromBeginning")

        binding = ActivityPlayerBinding.inflate(layoutInflater)
        setContentView(binding.root)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        binding.playerView.player = viewModel.player
        binding.playerView.setControllerVisibilityListener(
            PlayerView.ControllerVisibilityListener { visibility ->
                val isVisible = visibility == View.VISIBLE
                overlayState.controlsVisible = isVisible
                if (!isVisible) hideSystemUI()
                binding.playerView.setShowBuffering(
                    if (isVisible) PlayerView.SHOW_BUFFERING_NEVER
                    else PlayerView.SHOW_BUFFERING_ALWAYS,
                )
                placeSubtitles()
            },
        )

        isControlsLocked = false

        if (appPreferences.getValue(appPreferences.playerGestures)) {
            playerGestureHelper =
                PlayerGestureHelper(
                    appPreferences,
                    this,
                    binding.playerView,
                    getSystemService(AUDIO_SERVICE) as AudioManager,
                    overlayState,
                )
        }

        contentFrame?.addOnLayoutChangeListener { _, _, _, _, _, _, _, _, _ ->
            movePicture(pictureScale, pictureOffset)
        }
        binding.playerView.findViewById<ComposeView>(R.id.player_controls).setContent {
            Controls()
        }
        binding.playerOverlay.setContent { Overlay() }

        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    viewModel.uiState.collect { uiState ->
                        Timber.d("$uiState")
                        playerGestureHelper?.let {
                            it.currentTrickplay = uiState.currentTrickplay
                        }
                    }
                }

                launch {
                    viewModel.eventsChannelFlow.collect { event ->
                        when (event) {
                            is PlayerEvents.NavigateBack -> finishPlayback()
                            is PlayerEvents.IsPlayingChanged -> {
                                if (event.isPlaying) {
                                    window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                                } else {
                                    window.clearFlags(
                                        WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON,
                                    )
                                }

                                if (appPreferences.getValue(appPreferences.playerPipGesture)) {
                                    try {
                                        setPictureInPictureParams(pipParams(event.isPlaying))
                                    } catch (_: IllegalArgumentException) {}
                                }
                            }
                        }
                    }
                }

                launch {
                    while (true) {
                        viewModel.updatePlaybackProgress()
                        delay(5000L)
                    }
                }

                if (
                    appPreferences.getValue(appPreferences.playerMediaSegmentsSkipButton) ||
                        appPreferences.getValue(appPreferences.playerMediaSegmentsAutoSkip)
                ) {
                    launch {
                        while (true) {
                            viewModel.updateCurrentSegment()
                            delay(1000L)
                        }
                    }
                }
            }
        }

        viewModel.initializePlayer(
            itemId = itemId,
            itemKind = itemKind ?: "",
            startFromBeginning = startFromBeginning,
        )
        hideSystemUI()
    }

    @Composable
    private fun PlayerTheme(content: @Composable () -> Unit) =
        KanapTheme(
            dynamicColor = appPreferences.getValue(appPreferences.dynamicColors),
            themeMode = ThemeMode.Dark,
            content = content,
        )

    @Composable
    private fun controlsState(): PlayerControlsState {
        val uiState by viewModel.uiState.collectAsStateWithLifecycle()
        val item = uiState.currentItem
        val code = item?.episodeCode()
        val isGesture = overlayState.scrubPosition != null
        return rememberPlayerControlsState(viewModel.player)
            .copy(
                title = item?.seriesName ?: item?.name.orEmpty(),
                episode = code?.let { "$it · ${item?.name}" },
                logo = item?.logo,
                isReady = uiState.fileLoaded,
                canPip = isPipSupported,
                chapters = uiState.currentChapters,
                showChapterMarkers = appPreferences.getValue(appPreferences.playerChapterMarkers),
                trickplay =
                    uiState.currentTrickplay.takeIf {
                        !isGesture ||
                            appPreferences.getValue(appPreferences.playerGesturesSeekTrickplay)
                    },
            )
    }

    @Composable
    private fun Controls() = PlayerTheme {
        val pane = rememberPlayerPane()
        val progress by
            animateFloatAsState(
                targetValue = if (overlayState.panel != null && pane != null) 1f else 0f,
                animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec(),
                label = "pane",
            )
        val density = LocalDensity.current
        LaunchedEffect(progress, pane, density) {
            val amount = if (pane == null) 0f else progress.coerceIn(0f, 1f)
            val target = with(density) { Offset(pane?.left?.toPx() ?: 0f, pane?.top?.toPx() ?: 0f) }
            movePicture(lerp(1f, pane?.scale ?: 1f, amount), target * amount)
        }
        PlayerControls(
            state = controlsState(),
            locked = overlayState.isLocked,
            scrubPosition = overlayState.scrubPosition,
            isCardVisible = overlayState.isCardVisible,
            pane = pane,
            paneProgress = progress,
            onAction = { action ->
                when (action) {
                    is PlayerControlsAction.Back -> finishPlayback()
                    is PlayerControlsAction.Lock -> setLocked(true)
                    is PlayerControlsAction.Unlock -> setLocked(false)
                    is PlayerControlsAction.PictureInPicture -> pictureInPicture()
                    is PlayerControlsAction.OpenPanel -> openPanel(action.panel)
                    is PlayerControlsAction.ScrubStart -> {
                        overlayState.isScrubbing = true
                        keepControls(true)
                    }
                    else -> {
                        overlayState.isScrubbing = false
                        viewModel.player.onControlsAction(action)
                        keepControls(false)
                    }
                }
            },
        )
    }

    @Composable
    private fun Overlay() = PlayerTheme {
        val pane = rememberPlayerPane()
        Box(modifier = Modifier.fillMaxSize()) {
            PlayerJumpFeedback(overlayState.jump)
            PlayerLevels(
                state = overlayState,
                onVolumeChange = { playerGestureHelper?.setVolume(it) },
                onBrightnessChange = { playerGestureHelper?.setBrightness(it) },
            )
            if (!isPip) SkipPrompt(pane)
            PlayerMessages(
                message = overlayState.message,
                modifier = Modifier.align(Alignment.TopCenter).padding(top = 16.dp),
            )
            PlayerPanelHost(
                panel = overlayState.panel,
                pane = pane,
                content = { panel, modifier ->
                    PlayerPanelContent(
                        panel = panel,
                        options = rememberPlayerOptionsState(viewModel.player),
                        controls = controlsState(),
                        actions =
                            PlayerPanelActions(
                                onPanelChange = { overlayState.panel = it },
                                onChapterSelect = viewModel.player::seekTo,
                                onSpeedSelect = viewModel::selectSpeed,
                                onAudioSelect = {
                                    viewModel.switchToTrack(C.TRACK_TYPE_AUDIO, it)
                                },
                                onSubtitleSelect = {
                                    viewModel.switchToTrack(C.TRACK_TYPE_TEXT, it)
                                },
                                onClose = ::closePanel,
                            ),
                        modifier = modifier,
                    )
                },
                onClose = ::closePanel,
            )
        }
    }

    @Composable
    private fun BoxScope.SkipPrompt(pane: PlayerPane?) {
        val uiState by viewModel.uiState.collectAsStateWithLifecycle()
        val segment = uiState.currentSegment
        val nextItem =
            uiState.nextItem.takeIf {
                uiState.currentSkipButtonStringRes == CoreR.string.player_controls_next_episode
            }
        var isDone by remember(segment, nextItem) { mutableStateOf(false) }
        val timer = remember(segment) { Animatable(1f) }
        val duration = viewModel.segmentsSkipButtonDuration * 1000
        LaunchedEffect(segment) {
            if (segment != null) timer.animateTo(0f, tween(duration.toInt(), easing = LinearEasing))
        }
        LaunchedEffect(segment, nextItem) {
            delay(duration)
            if (nextItem == null) isDone = true
        }
        val isFree = segment != null && !overlayState.isLocked && !overlayState.isScrubbing
        val controlsVisible = overlayState.controlsVisible
        val showCard =
            isFree &&
                nextItem != null &&
                !isDone &&
                overlayState.panel == null &&
                (pane != null || !controlsVisible)
        SideEffect { overlayState.isCardVisible = showCard }
        val bottom by
            animateDpAsState(
                targetValue = if (controlsVisible) 124.dp else 24.dp,
                animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec(),
                label = "skip",
            )
        val end = if (overlayState.panel != null) pane?.end ?: 0.dp else 0.dp
        val place =
            Modifier.align(Alignment.BottomEnd)
                .windowInsetsPadding(WindowInsets.displayCutout)
                .absolutePadding(right = end)
                .padding(end = 24.dp, bottom = bottom.coerceAtLeast(0.dp))
        if (segment == null || !isFree) return
        if (showCard) {
            NextEpisodeCard(
                item = nextItem,
                onPlay = { viewModel.skipSegment(segment) },
                onDismiss = { isDone = true },
                modifier = place,
            )
        } else if (nextItem == null && (!isDone || controlsVisible)) {
            SkipButton(
                label = stringResource(uiState.currentSkipButtonStringRes),
                progress = { timer.value },
                onClick = { viewModel.skipSegment(segment) },
                modifier = place,
            )
        }
    }

    private val contentFrame: View?
        get() = binding.playerView.findViewById(Media3R.id.exo_content_frame)

    private fun movePicture(scale: Float, offset: Offset) {
        pictureScale = scale
        pictureOffset = offset
        listOfNotNull(contentFrame, binding.playerView.subtitleView).forEach { view ->
            view.pivotX = -view.left.toFloat()
            view.pivotY = -view.top.toFloat()
            view.scaleX = scale
            view.scaleY = scale
            view.translationX = offset.x
            view.translationY = offset.y
        }
    }

    private fun placeSubtitles() {
        val isAboveTools =
            overlayState.controlsVisible && !overlayState.isLocked && overlayState.panel == null
        binding.playerView.subtitleView?.setBottomPaddingFraction(
            if (isAboveTools) SUBTITLES_ABOVE_TOOLS
            else SubtitleView.DEFAULT_BOTTOM_PADDING_FRACTION,
        )
    }

    internal fun openPanel(panel: PlayerPanel) {
        overlayState.panel = panel
        binding.playerView.controllerHideOnTouch = false
        keepControls(true)
        placeSubtitles()
    }

    internal fun closePanel() {
        overlayState.panel = null
        binding.playerView.controllerHideOnTouch = true
        keepControls(false)
        placeSubtitles()
        hideSystemUI()
    }

    internal fun keepControls(keep: Boolean) {
        binding.playerView.controllerShowTimeoutMs =
            if (keep || overlayState.panel != null) 0 else PlayerControlView.DEFAULT_SHOW_TIMEOUT_MS
        binding.playerView.showController()
    }

    internal fun setLocked(locked: Boolean) {
        if (locked && overlayState.panel != null) closePanel()
        requestedOrientation =
            if (locked) ActivityInfo.SCREEN_ORIENTATION_LOCKED
            else ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        isControlsLocked = locked
        overlayState.isLocked = locked
        placeSubtitles()
        if (locked) {
            playerGestureHelper?.showMessage(
                PlayerMessage(getString(CoreR.string.player_locked), CoreR.drawable.ic_lock),
            )
            binding.playerView.hideController()
        } else {
            keepControls(false)
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)

        val itemId = UUID.fromString(intent.extras!!.getString("itemId"))
        val itemKind = intent.extras!!.getString("itemKind")
        val startFromBeginning = intent.extras!!.getBoolean("startFromBeginning")

        viewModel.initializePlayer(
            itemId = itemId,
            itemKind = itemKind ?: "",
            startFromBeginning = startFromBeginning,
        )
    }

    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        if (
            Build.VERSION.SDK_INT < Build.VERSION_CODES.S &&
                appPreferences.getValue(appPreferences.playerPipGesture) &&
                viewModel.player.isPlaying &&
                !isControlsLocked
        ) {
            pictureInPicture()
        }
    }

    private fun finishPlayback() {
        try {
            viewModel.player.clearVideoSurfaceView(
                binding.playerView.videoSurfaceView as SurfaceView,
            )
        } catch (e: Exception) {
            Timber.e(e)
        }
        finish()
    }

    private fun pipParams(
        enableAutoEnter: Boolean = viewModel.player.isPlaying,
    ): PictureInPictureParams {
        val displayAspectRatio = Rational(binding.playerView.width, binding.playerView.height)

        val aspectRatio =
            binding.playerView.player?.videoSize?.let {
                Rational(
                    it.width.coerceAtMost((it.height * 2.39f).toInt()),
                    it.height.coerceAtMost((it.width * 2.39f).toInt()),
                )
            }

        val sourceRectHint =
            if (displayAspectRatio < aspectRatio!!) {
                val space =
                    ((binding.playerView.height -
                            (binding.playerView.width.toFloat() / aspectRatio.toFloat())) / 2)
                        .toInt()
                Rect(
                    0,
                    space,
                    binding.playerView.width,
                    (binding.playerView.width.toFloat() / aspectRatio.toFloat()).toInt() + space,
                )
            } else {
                val space =
                    ((binding.playerView.width -
                            (binding.playerView.height.toFloat() * aspectRatio.toFloat())) / 2)
                        .toInt()
                Rect(
                    space,
                    0,
                    (binding.playerView.height.toFloat() * aspectRatio.toFloat()).toInt() + space,
                    binding.playerView.height,
                )
            }

        val builder =
            PictureInPictureParams.Builder()
                .setAspectRatio(aspectRatio)
                .setSourceRectHint(sourceRectHint)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            builder.setAutoEnterEnabled(enableAutoEnter)
        }

        return builder.build()
    }

    private fun pictureInPicture() {
        if (!isPipSupported) {
            return
        }

        try {
            enterPictureInPictureMode(pipParams())
        } catch (_: IllegalArgumentException) {}
    }

    override fun onPictureInPictureModeChanged(
        isInPictureInPictureMode: Boolean,
        newConfig: Configuration,
    ) {
        super.onPictureInPictureModeChanged(isInPictureInPictureMode, newConfig)
        viewModel.isInPictureInPictureMode = isInPictureInPictureMode
        isPip = isInPictureInPictureMode
        when (isInPictureInPictureMode) {
            true -> {
                binding.playerView.useController = false
                overlayState.message = null
                if (overlayState.panel != null) closePanel()

                wasZoom = playerGestureHelper?.isZoomEnabled == true
                playerGestureHelper?.updateZoomMode(false)

                // Brightness mode Auto
                window.attributes =
                    window.attributes.apply {
                        screenBrightness = WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
                    }
            }

            false -> {
                binding.playerView.useController = true
                playerGestureHelper?.updateZoomMode(wasZoom)

                // Override auto brightness
                if (
                    appPreferences.getValue(appPreferences.playerGesturesVB) &&
                        appPreferences.getValue(appPreferences.playerGesturesBrightnessRemember)
                ) {
                    window.attributes =
                        window.attributes.apply {
                            screenBrightness =
                                appPreferences.getValue(appPreferences.playerBrightness)
                        }
                }
            }
        }
    }
}

abstract class BasePlayerActivity : AppCompatActivity() {

    abstract val viewModel: PlayerViewModel

    private lateinit var mediaSession: MediaSession
    private var wasPip: Boolean = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
    }

    override fun onStart() {
        super.onStart()

        mediaSession = MediaSession.Builder(this, viewModel.player).build()
    }

    override fun onResume() {
        super.onResume()

        if (wasPip) {
            wasPip = false
        } else {
            viewModel.player.playWhenReady = viewModel.playWhenReady
        }
        hideSystemUI()
    }

    override fun onPause() {
        super.onPause()

        if (isInPictureInPictureMode) {
            wasPip = true
        } else {
            viewModel.playWhenReady = viewModel.player.playWhenReady
            viewModel.player.playWhenReady = false
            viewModel.updatePlaybackProgress()
        }
    }

    override fun onStop() {
        super.onStop()

        mediaSession.release()

        if (wasPip) {
            finish()
        }
    }

    protected fun hideSystemUI() {
        WindowCompat.getInsetsController(window, window.decorView).apply {
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            hide(WindowInsetsCompat.Type.systemBars())
        }

        window.attributes.layoutInDisplayCutoutMode =
            WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
    }
}
