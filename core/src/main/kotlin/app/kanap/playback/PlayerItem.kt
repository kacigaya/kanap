package app.kanap.playback

import android.graphics.Bitmap
import android.net.Uri
import app.kanap.data.model.KanapChapter
import app.kanap.data.model.KanapTrickplayInfo
import java.util.UUID

data class PlayerItem(
    val name: String,
    val itemId: UUID,
    val mediaSourceId: String,
    val playbackPosition: Long,
    val mediaSourceUri: String = "",
    val parentIndexNumber: Int? = null,
    val indexNumber: Int? = null,
    val indexNumberEnd: Int? = null,
    val externalSubtitles: List<ExternalSubtitle> = emptyList(),
    val chapters: List<PlayerChapter> = emptyList(),
    val trickplayInfo: KanapTrickplayInfo? = null,
    val seriesName: String? = null,
    val logo: Uri? = null,
    val image: Uri? = null,
)

class ExternalSubtitle(
    val title: String,
    val language: String,
    val uri: Uri,
    val mimeType: String,
)

typealias PlayerChapter = KanapChapter

data class Track(
    val id: Int,
    val label: String?,
    val language: String?,
    val codec: String?,
    val selected: Boolean,
    val supported: Boolean,
)

data class Trickplay(val interval: Int, val images: List<Bitmap>)
