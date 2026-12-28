package app.kanap.ui.components

import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.spring
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Shape
import androidx.navigation3.ui.LocalNavAnimatedContentScope
import app.kanap.data.model.KanapItem
import java.util.UUID

internal class OpenedItem(val item: KanapItem, val key: String)

@Stable
internal class ArtworkTransitions(val scope: SharedTransitionScope) {
    val opened = mutableStateMapOf<UUID, OpenedItem>()
    var backGesture by mutableStateOf(false)

    fun open(item: KanapItem, token: String, direction: Direction) {
        opened[item.id] = OpenedItem(item, artworkKey(token, direction))
    }
}

internal val LocalArtworkTransitions = staticCompositionLocalOf<ArtworkTransitions?> { null }

private fun artworkKey(token: String, direction: Direction) = "$token-$direction"

@Composable
internal fun rememberArtworkToken(): String = rememberSaveable { UUID.randomUUID().toString() }

@Composable
internal fun Modifier.artworkSource(token: String, direction: Direction, shape: Shape): Modifier =
    sharedArtwork(artworkKey(token, direction), shape)

@Composable
internal fun Modifier.artworkTarget(itemId: UUID, direction: Direction, shape: Shape): Modifier {
    val key = LocalArtworkTransitions.current?.opened?.get(itemId)?.key ?: return this
    return if (key.endsWith("-$direction")) sharedArtwork(key, shape) else this
}

@Composable
private fun Modifier.sharedArtwork(key: String, shape: Shape): Modifier {
    val transitions = LocalArtworkTransitions.current ?: return this
    if (transitions.backGesture) return this
    val content = LocalNavAnimatedContentScope.current
    return with(transitions.scope) {
        this@sharedArtwork.sharedElement(
            sharedContentState = rememberSharedContentState(key),
            animatedVisibilityScope = content,
            boundsTransform = { _, _ ->
                spring(
                    dampingRatio = 0.85f,
                    stiffness = 380f,
                    visibilityThreshold = Rect(1f, 1f, 1f, 1f),
                )
            },
            clipInOverlayDuringTransition = OverlayClip(shape),
        )
    }
}

@Composable
internal inline fun <reified T : KanapItem> openedItem(itemId: UUID): T? =
    LocalArtworkTransitions.current?.opened?.get(itemId)?.item as? T
