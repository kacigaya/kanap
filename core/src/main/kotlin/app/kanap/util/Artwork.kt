package app.kanap.util

import android.net.Uri
import app.kanap.data.model.KanapEpisode
import app.kanap.data.model.KanapItem
import app.kanap.data.model.KanapMovie

enum class Direction {
    HORIZONTAL,
    VERTICAL,
}

fun KanapItem.artwork(direction: Direction): Uri? =
    when {
        direction == Direction.HORIZONTAL && this is KanapMovie -> images.backdrop
        direction == Direction.VERTICAL && this is KanapEpisode -> images.showPrimary
        else -> images.primary
    }
