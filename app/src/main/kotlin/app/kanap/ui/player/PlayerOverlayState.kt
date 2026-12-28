package app.kanap.ui.player

import android.graphics.Bitmap
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.media3.common.C
import androidx.media3.common.Player
import androidx.media3.common.Tracks
import app.kanap.core.R as CoreR
import app.kanap.playback.getTrackNames

enum class PlayerPanel(@param:StringRes val title: Int, @param:DrawableRes val icon: Int) {
    CHAPTERS(CoreR.string.player_chapters, CoreR.drawable.ic_film),
    AUDIO(CoreR.string.audio, CoreR.drawable.ic_speaker),
    SUBTITLES(CoreR.string.subtitles, CoreR.drawable.ic_closed_caption),
    SPEED(CoreR.string.player_speed, CoreR.drawable.ic_gauge),
}

class PlayerMessage(
    val text: String,
    @param:DrawableRes val icon: Int? = null,
    val image: Bitmap? = null,
)

data class PlayerJump(val isForward: Boolean, val seconds: Int)

@Stable
class PlayerOverlayState {
    var controlsVisible by mutableStateOf(false)
    var isLocked by mutableStateOf(false)
    var isScrubbing by mutableStateOf(false)
    var isCardVisible by mutableStateOf(false)
    var scrubPosition by mutableStateOf<Long?>(null)
    var panel by mutableStateOf<PlayerPanel?>(null)
    var message by mutableStateOf<PlayerMessage?>(null)
    var jump by mutableStateOf<PlayerJump?>(null)
    var volume by mutableFloatStateOf(0f)
    var brightness by mutableFloatStateOf(0f)
    var isVolumeVisible by mutableStateOf(false)
    var isBrightnessVisible by mutableStateOf(false)
}

data class PlayerOptionsState(
    val speed: Float = 1f,
    val audioTracks: List<String> = emptyList(),
    val selectedAudio: Int = -1,
    val subtitles: List<String> = emptyList(),
    val selectedSubtitle: Int = -1,
)

@Composable
fun rememberPlayerOptionsState(player: Player): PlayerOptionsState =
    rememberPlayerState(player) { optionsState() }.value

@Composable
internal fun <T> rememberPlayerState(player: Player, read: Player.() -> T): MutableState<T> {
    val state = remember(player) { mutableStateOf(player.read()) }
    DisposableEffect(player) {
        val listener =
            object : Player.Listener {
                override fun onEvents(player: Player, events: Player.Events) {
                    state.value = player.read()
                }
            }
        player.addListener(listener)
        onDispose { player.removeListener(listener) }
    }
    return state
}

private fun Player.optionsState(): PlayerOptionsState {
    val audio = supportedTracks(C.TRACK_TYPE_AUDIO)
    val subtitles = supportedTracks(C.TRACK_TYPE_TEXT)
    return PlayerOptionsState(
        speed = playbackParameters.speed,
        audioTracks = audio.getTrackNames(),
        selectedAudio = audio.indexOfFirst { it.isSelected },
        subtitles = subtitles.getTrackNames(),
        selectedSubtitle = subtitles.indexOfFirst { it.isSelected },
    )
}

private fun Player.supportedTracks(type: @C.TrackType Int): List<Tracks.Group> =
    currentTracks.groups.filter { it.type == type && it.isSupported }
