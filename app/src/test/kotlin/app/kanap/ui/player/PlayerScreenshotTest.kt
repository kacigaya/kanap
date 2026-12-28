package app.kanap.ui.player

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import app.kanap.core.R as CoreR
import app.kanap.fixtures.ScreenshotTestBase
import app.kanap.playback.PlayerChapter
import app.kanap.playback.PlayerItem
import java.util.UUID
import org.junit.Test
import org.robolectric.annotation.Config

class PlayerScreenshotTest : ScreenshotTestBase("player") {
    @Test
    @Config(qualifiers = PLAYER)
    fun playerPaused() = capture("player-paused") { Player(playerState) }

    @Test
    @Config(qualifiers = PLAYER)
    fun playerPlaying() =
        capture("player-playing") {
            Player(
                playerState.copy(
                    title = "Oshi no Ko",
                    episode = "S1:E1 · Mother and Children",
                    showPlay = false,
                    canNext = false,
                ),
            )
        }

    @Test
    @Config(qualifiers = PLAYER)
    fun playerLevels() =
        capture("player-levels") {
            Box(modifier = Modifier.background(Color.Black)) {
                PlayerLevels(
                    state =
                        PlayerOverlayState().apply {
                            volume = 0.6f
                            brightness = 0.1f
                            isVolumeVisible = true
                            isBrightnessVisible = true
                        },
                    onVolumeChange = {},
                    onBrightnessChange = {},
                )
            }
        }

    @Test @Config(qualifiers = PLAYER) fun playerOptions() = capture("player-options") { Options() }

    @Test
    @Config(qualifiers = PLAYER, fontScale = 2f)
    fun playerOptionsFont200() = capture("player-options-font200") { Options() }

    @Test
    @Config(qualifiers = PLAYER)
    fun playerScrub() =
        capture("player-scrub") { Player(playerState, scrubPosition = 65 * 60_000L) }

    @Test
    @Config(qualifiers = PLAYER)
    fun playerPanel() =
        capture("player-panel") {
            val pane = rememberPlayerPane()
            Player(playerState, pane = pane) {
                PlayerPanelHost(
                    panel = PlayerPanel.CHAPTERS,
                    pane = pane,
                    content = { panel, modifier -> Panel(panel, modifier) },
                    onClose = {},
                )
            }
        }

    @Test
    @Config(qualifiers = PLAYER)
    fun playerNextEpisode() =
        capture("player-next-episode") {
            Player(playerState, isCardVisible = true, pane = rememberPlayerPane(), progress = 0f) {
                NextEpisodeCard(
                    item =
                        PlayerItem(
                            name = "Third Option",
                            itemId = UUID(0, 2),
                            mediaSourceId = "",
                            playbackPosition = 0,
                            parentIndexNumber = 1,
                            indexNumber = 2,
                        ),
                    onPlay = {},
                    onDismiss = {},
                    modifier =
                        Modifier.align(Alignment.BottomEnd).padding(end = 24.dp, bottom = 124.dp),
                )
            }
        }

    @Test
    @Config(qualifiers = PLAYER)
    fun playerFeedback() =
        capture("player-feedback") {
            Box(modifier = Modifier.fillMaxSize().background(Color.DarkGray)) {
                PlayerJumpFeedback(PlayerJump(isForward = true, seconds = 30))
                PlayerMessages(
                    message = PlayerMessage("2×", CoreR.drawable.ic_speed_forward),
                    modifier = Modifier.align(Alignment.TopCenter).padding(top = 16.dp),
                )
                SkipButton(
                    label = "Skip intro",
                    progress = { 0.6f },
                    onClick = {},
                    modifier = Modifier.align(Alignment.BottomEnd).padding(24.dp),
                )
            }
        }

    @Composable
    private fun Player(
        state: PlayerControlsState,
        scrubPosition: Long? = null,
        isCardVisible: Boolean = false,
        pane: PlayerPane? = null,
        progress: Float = if (pane == null) 0f else 1f,
        overlay: @Composable BoxScope.() -> Unit = {},
    ) {
        Box(modifier = Modifier.background(Color.DarkGray)) {
            PlayerControls(
                state = state,
                onAction = {},
                scrubPosition = scrubPosition,
                isCardVisible = isCardVisible,
                pane = pane,
                paneProgress = progress,
            )
            overlay()
        }
    }

    @Composable private fun Options() = Panel(PlayerPanel.AUDIO, Modifier)

    @Composable
    private fun Panel(panel: PlayerPanel, modifier: Modifier) =
        PlayerPanelContent(
            panel = panel,
            options =
                PlayerOptionsState(
                    audioTracks = listOf("English - 5.1", "French - 5.1"),
                    selectedAudio = 0,
                    subtitles = listOf("English", "French"),
                ),
            controls = playerState,
            actions = PlayerPanelActions({}, {}, {}, {}, {}, {}),
            modifier = modifier,
        )
}

private const val PLAYER = "en-rUS-w848dp-h392dp-land-night-xxhdpi"

private val playerState =
    PlayerControlsState(
        title = "Alita: Battle Angel",
        isReady = true,
        position = 47 * 60_000L,
        buffered = 60 * 60_000L,
        duration = 118 * 60_000L,
        canPrevious = true,
        canRewind = true,
        canForward = true,
        canNext = true,
        canPip = true,
        chapters = List(6) { PlayerChapter(it * 20 * 60_000L, "Part ${it + 1}") },
        seekBack = 5_000,
        seekForward = 15_000,
    )
