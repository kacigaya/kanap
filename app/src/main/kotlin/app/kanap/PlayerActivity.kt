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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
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
import app.kanap.playback.MPVPlayer
import app.kanap.ui.player.NextEpisodeCard
import app.kanap.ui.player.PaneControlsHeight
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
import app.kanap.ui.player.fit
import app.kanap.ui.player.onControlsAction
import app.kanap.ui.player.rememberPlayerControlsState
import app.kanap.ui.player.rememberPlayerOptionsState
import app.kanap.ui.player.rememberPlayerPane
import app.kanap.ui.player.restoreBrightness
import app.kanap.ui.player.setBrightness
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

fun Context.startPlayer(item: KanapItem, startFromBeginning: Boolean = false) {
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
            .putExtra("itemKind", kind.serialName)
            .putExtra("startFromBeginning", startFromBeginning),
    )
}

private const val SUBTITLES_ABOVE_TOOLS = 0.32f

class PlayerActivity : AppCompatActivity() {

    private val appPreferences by lazy { kanap.preferences }

    lateinit var binding: ActivityPlayerBinding
    private var playerGestureHelper: PlayerGestureHelper? = null
    val viewModel: PlayerViewModel by viewModels()
    private val overlayState = PlayerOverlayState()
    private var isPip by mutableStateOf(false)
    private var wasZoom: Boolean = false
    private lateinit var mediaSession: MediaSession
    private var wasPip: Boolean = false
    private var pictureScale = 1f
    private var pictureOffset = Offset.Zero
    private var pictureBounds by mutableStateOf<IntRect?>(null)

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
        WindowCompat.setDecorFitsSystemWindows(window, false)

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

        contentFrame?.addOnLayoutChangeListener { _, left, top, right, bottom, _, _, _, _ ->
            pictureBounds = IntRect(left, top, right, bottom)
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
                        playerGestureHelper?.currentTrickplay = uiState.currentTrickplay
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

        initializePlayer()
        hideSystemUI()
    }

    private fun initializePlayer() {
        val extras = intent.extras!!
        viewModel.initializePlayer(
            itemId = UUID.fromString(extras.getString("itemId")),
            itemKind = extras.getString("itemKind") ?: "",
            startFromBeginning = extras.getBoolean("startFromBeginning"),
        )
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
                chapters = uiState.currentItem?.chapters.orEmpty(),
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
        val pane = rememberPlayerPane(visiblePicture())
        val isPaneOpen = overlayState.panel != null && pane != null
        val progress by
            animateFloatAsState(
                targetValue = if (isPaneOpen) 1f else 0f,
                animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec(),
                label = "pane",
            )
        SideEffect {
            val amount = progress.coerceIn(0f, 1f)
            movePicture(pane?.scaleAt(amount) ?: 1f, pane?.offsetAt(amount) ?: Offset.Zero)
            keepSubtitlesInside(if (isPaneOpen) pane?.picture else null)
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
                content = { panel, isPane ->
                    PlayerPanelContent(
                        panel = panel,
                        options = rememberPlayerOptionsState(viewModel.player),
                        controls = controlsState(),
                        actions =
                            PlayerPanelActions(
                                onPanelChange = { overlayState.panel = it },
                                onChapterSelect = viewModel.player::seekTo,
                                onSpeedSelect = viewModel.player::setPlaybackSpeed,
                                onAudioSelect = {
                                    viewModel.switchToTrack(C.TRACK_TYPE_AUDIO, it)
                                },
                                onSubtitleSelect = {
                                    viewModel.switchToTrack(C.TRACK_TYPE_TEXT, it)
                                },
                                onClose = ::closePanel,
                            ),
                        isPane = isPane,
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
        val end = if (overlayState.panel != null) pane?.end ?: 0.dp else 0.dp
        val bottom by
            animateDpAsState(
                targetValue =
                    when {
                        !controlsVisible -> 24.dp
                        end > 0.dp -> PaneControlsHeight + 12.dp
                        else -> 124.dp
                    },
                animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec(),
                label = "skip",
            )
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

    private fun visiblePicture(): IntRect? {
        val player = viewModel.player
        val isZoomed = playerGestureHelper?.isZoomEnabled == true
        if (player !is MPVPlayer || isZoomed) return pictureBounds
        return pictureBounds?.fit(player.videoSize.run { IntSize(width, height) })
    }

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

    private fun keepSubtitlesInside(picture: IntRect?) {
        val view = binding.playerView.subtitleView ?: return
        val inside = picture ?: IntRect(0, 0, view.width, view.height)
        view.setPadding(
            inside.left,
            inside.top,
            (view.width - inside.right).coerceAtLeast(0),
            (view.height - inside.bottom).coerceAtLeast(0),
        )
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

        initializePlayer()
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
        val view = binding.playerView
        val displayAspectRatio = Rational(view.width, view.height)

        val video = view.player!!.videoSize
        val aspectRatio =
            Rational(
                video.width.coerceAtMost((video.height * 2.39f).toInt()),
                video.height.coerceAtMost((video.width * 2.39f).toInt()),
            )

        val sourceRectHint =
            if (displayAspectRatio < aspectRatio) {
                val height = view.width / aspectRatio.toFloat()
                val space = ((view.height - height) / 2).toInt()
                Rect(0, space, view.width, height.toInt() + space)
            } else {
                val width = view.height * aspectRatio.toFloat()
                val space = ((view.width - width) / 2).toInt()
                Rect(space, 0, width.toInt() + space, view.height)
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
        if (isInPictureInPictureMode) {
            binding.playerView.useController = false
            overlayState.message = null
            if (overlayState.panel != null) closePanel()

            wasZoom = playerGestureHelper?.isZoomEnabled == true
            playerGestureHelper?.updateZoomMode(false)

            // Brightness mode Auto
            window.setBrightness(WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE)
        } else {
            binding.playerView.useController = true
            playerGestureHelper?.updateZoomMode(wasZoom)

            // Override auto brightness
            window.restoreBrightness(appPreferences)
        }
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

    private fun hideSystemUI() {
        WindowCompat.getInsetsController(window, window.decorView).apply {
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            hide(WindowInsetsCompat.Type.systemBars())
        }

        window.attributes.layoutInDisplayCutoutMode =
            WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
    }
}
