package app.kanap.ui.player

import android.net.Uri
import androidx.annotation.OptIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.media3.common.C
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.common.util.Util
import app.kanap.playback.PlayerChapter
import app.kanap.playback.Trickplay
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.delay

data class PlayerControlsState(
    val title: String = "",
    val isReady: Boolean = false,
    val showPlay: Boolean = true,
    val position: Long = 0,
    val buffered: Long = 0,
    val duration: Long = 0,
    val canPrevious: Boolean = false,
    val canRewind: Boolean = false,
    val canForward: Boolean = false,
    val canNext: Boolean = false,
    val canPip: Boolean = false,
    val chapters: List<PlayerChapter> = emptyList(),
    val showChapterMarkers: Boolean = true,
    val trickplay: Trickplay? = null,
    val episode: String? = null,
    val logo: Uri? = null,
    val isBuffering: Boolean = false,
    val seekBack: Long = 0,
    val seekForward: Long = 0,
    val speed: Float = 1f,
)

sealed interface PlayerControlsAction {
    data object Back : PlayerControlsAction

    data object Lock : PlayerControlsAction

    data object PictureInPicture : PlayerControlsAction

    data object Unlock : PlayerControlsAction

    data class OpenPanel(val panel: PlayerPanel) : PlayerControlsAction

    data object PlayPause : PlayerControlsAction

    data object Previous : PlayerControlsAction

    data object Rewind : PlayerControlsAction

    data object Forward : PlayerControlsAction

    data object Next : PlayerControlsAction

    data object ScrubStart : PlayerControlsAction

    data class Seek(val position: Long) : PlayerControlsAction
}

@OptIn(UnstableApi::class)
@Composable
fun rememberPlayerControlsState(player: Player): PlayerControlsState {
    var state by remember(player) { mutableStateOf(player.controlsState()) }
    DisposableEffect(player) {
        val listener =
            object : Player.Listener {
                override fun onEvents(player: Player, events: Player.Events) {
                    state = player.controlsState()
                }
            }
        player.addListener(listener)
        onDispose { player.removeListener(listener) }
    }
    LaunchedEffect(player) {
        while (true) {
            state = player.controlsState()
            delay(250.milliseconds)
        }
    }
    return state
}

@OptIn(UnstableApi::class)
private fun Player.controlsState() =
    PlayerControlsState(
        showPlay = Util.shouldShowPlayButton(this),
        position = currentPosition.coerceAtLeast(0),
        buffered = bufferedPosition.coerceAtLeast(0),
        duration = duration.takeIf { it != C.TIME_UNSET }?.coerceAtLeast(0) ?: 0,
        canPrevious = isCommandAvailable(Player.COMMAND_SEEK_TO_PREVIOUS),
        canRewind = isCommandAvailable(Player.COMMAND_SEEK_BACK),
        canForward = isCommandAvailable(Player.COMMAND_SEEK_FORWARD),
        canNext = isCommandAvailable(Player.COMMAND_SEEK_TO_NEXT),
        isBuffering = playbackState == Player.STATE_BUFFERING,
        seekBack = seekBackIncrement,
        seekForward = seekForwardIncrement,
        speed = playbackParameters.speed,
    )

@OptIn(UnstableApi::class)
fun Player.onControlsAction(action: PlayerControlsAction) {
    when (action) {
        is PlayerControlsAction.PlayPause -> Util.handlePlayPauseButtonAction(this)
        is PlayerControlsAction.Previous -> seekToPrevious()
        is PlayerControlsAction.Rewind -> seekBack()
        is PlayerControlsAction.Forward -> seekForward()
        is PlayerControlsAction.Next -> seekToNext()
        is PlayerControlsAction.Seek -> seekTo(action.position)
        else -> Unit
    }
}
