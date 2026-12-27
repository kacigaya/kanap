package app.kanap.playback

import android.graphics.Bitmap
import android.net.Uri
import android.os.Parcelable
import java.util.UUID
import kotlinx.parcelize.Parcelize

@Parcelize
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
    val trickplayInfo: TrickplayInfo? = null,
    val seriesName: String? = null,
    val logo: Uri? = null,
    val image: Uri? = null,
) : Parcelable

@Parcelize
class ExternalSubtitle(
    val title: String,
    val language: String,
    val uri: Uri,
    val mimeType: String,
) : Parcelable

@Parcelize
data class PlayerChapter(
    /** The start position. */
    val startPosition: Long,
    /** The name. */
    val name: String? = null,
) : Parcelable

@Parcelize
data class Track(
    val id: Int,
    val label: String?,
    val language: String?,
    val codec: String?,
    val selected: Boolean,
    val supported: Boolean,
) : Parcelable

data class Trickplay(val interval: Int, val images: List<Bitmap>)

@Parcelize
data class TrickplayInfo(
    val width: Int,
    val height: Int,
    val tileWidth: Int,
    val tileHeight: Int,
    val thumbnailCount: Int,
    val interval: Int,
    val bandwidth: Int,
) : Parcelable
