package app.kanap.data.model

import android.net.Uri
import java.time.LocalDateTime
import java.util.UUID
import org.jellyfin.sdk.model.DateTime
import org.jellyfin.sdk.model.api.PersonKind

interface KanapItem {
    val id: UUID
    val name: String
    val originalTitle: String?
        get() = null

    val overview: String
        get() = ""

    val played: Boolean
        get() = false

    val favorite: Boolean
        get() = false

    val canPlay: Boolean
        get() = false

    val canDownload: Boolean
        get() = false

    val sources: List<KanapSource>
        get() = emptyList()

    val runtimeTicks: Long
        get() = 0L

    val playbackPositionTicks: Long
        get() = 0L

    val unplayedItemCount: Int?
        get() = null

    val images: KanapImages
    val chapters: List<KanapChapter>
        get() = emptyList()
}

fun KanapItem.isDownloading(): Boolean = sources.any {
    it.type == KanapSourceType.LOCAL && it.path.endsWith(".download")
}

fun KanapItem.isDownloaded(): Boolean = sources.any {
    it.type == KanapSourceType.LOCAL && !it.path.endsWith(".download")
}

data class KanapMovie(
    override val id: UUID,
    override val name: String,
    override val originalTitle: String?,
    override val overview: String,
    override val sources: List<KanapSource>,
    override val played: Boolean,
    override val favorite: Boolean,
    override val canPlay: Boolean,
    override val canDownload: Boolean,
    override val runtimeTicks: Long,
    override val playbackPositionTicks: Long,
    val premiereDate: LocalDateTime?,
    val people: List<KanapItemPerson>,
    val genres: List<String>,
    val communityRating: Float?,
    val officialRating: String?,
    val status: String,
    val productionYear: Int?,
    val endDate: LocalDateTime?,
    val trailer: String?,
    override val images: KanapImages,
    override val chapters: List<KanapChapter>,
    override val trickplayInfo: Map<String, KanapTrickplayInfo>?,
) : KanapItem, KanapSources

data class KanapShow(
    override val id: UUID,
    override val name: String,
    override val originalTitle: String?,
    override val overview: String,
    override val sources: List<KanapSource>,
    val seasons: List<KanapSeason>,
    override val played: Boolean,
    override val favorite: Boolean,
    override val canPlay: Boolean,
    override val canDownload: Boolean,
    override val unplayedItemCount: Int?,
    val genres: List<String>,
    val people: List<KanapItemPerson>,
    override val runtimeTicks: Long,
    val communityRating: Float?,
    val officialRating: String?,
    val status: String,
    val productionYear: Int?,
    val endDate: DateTime?,
    val trailer: String?,
    override val images: KanapImages,
) : KanapItem

data class KanapSeason(
    override val id: UUID,
    override val name: String,
    val seriesId: UUID,
    val seriesName: String,
    override val originalTitle: String?,
    override val overview: String,
    override val sources: List<KanapSource>,
    val indexNumber: Int,
    val episodes: Collection<KanapEpisode>,
    override val played: Boolean,
    override val favorite: Boolean,
    override val canPlay: Boolean,
    override val canDownload: Boolean,
    override val unplayedItemCount: Int?,
    override val images: KanapImages,
) : KanapItem

data class KanapEpisode(
    override val id: UUID,
    override val name: String,
    override val originalTitle: String?,
    override val overview: String,
    val indexNumber: Int,
    val indexNumberEnd: Int?,
    val parentIndexNumber: Int,
    override val sources: List<KanapSource>,
    override val played: Boolean,
    override val favorite: Boolean,
    override val canPlay: Boolean,
    override val canDownload: Boolean,
    override val runtimeTicks: Long,
    override val playbackPositionTicks: Long,
    val premiereDate: DateTime?,
    val seriesId: UUID,
    val seriesName: String,
    val seasonId: UUID,
    val seasonName: String?,
    val communityRating: Float?,
    val people: List<KanapItemPerson>,
    val missing: Boolean = false,
    override val images: KanapImages,
    override val chapters: List<KanapChapter>,
    override val trickplayInfo: Map<String, KanapTrickplayInfo>?,
) : KanapItem, KanapSources

data class KanapBoxSet(
    override val id: UUID,
    override val name: String,
    override val images: KanapImages,
) : KanapItem

data class KanapCollection(
    override val id: UUID,
    override val name: String,
    val type: CollectionType,
    override val images: KanapImages,
) : KanapItem

data class KanapFolder(
    override val id: UUID,
    override val name: String,
    override val played: Boolean,
    override val favorite: Boolean,
    override val unplayedItemCount: Int?,
    override val images: KanapImages,
) : KanapItem

enum class CollectionType(val type: String) {
    Movies("movies"),
    TvShows("tvshows"),
    HomeVideos("homevideos"),
    Music("music"),
    Playlists("playlists"),
    Books("books"),
    LiveTv("livetv"),
    BoxSets("boxsets"),
    Mixed("null"),
    Folders("folders"),
    Unknown("unknown");

    companion object {
        val supported = listOf(Movies, TvShows, BoxSets, Mixed, Folders)

        fun fromString(string: String?): CollectionType {
            // TODO jellyfin returns null as the collectiontype for mixed libraries. This is
            //  obviously wrong, but probably an upstream issue. Should be fixed whenever
            //  upstream fixes this
            if (string == null) return Mixed

            return entries.find { it.type == string } ?: Unknown
        }
    }
}

data class KanapPerson(
    val id: UUID,
    val name: String,
    val overview: String,
    val images: KanapImages,
)

data class KanapItemPersonImage(val uri: Uri?, val blurHash: String?)

data class KanapItemPerson(
    val id: UUID,
    val name: String,
    val type: PersonKind,
    val role: String,
    val image: KanapItemPersonImage,
)

data class KanapImages(
    val primary: Uri? = null,
    val backdrop: Uri? = null,
    val logo: Uri? = null,
    val showPrimary: Uri? = null,
    val showBackdrop: Uri? = null,
    val showLogo: Uri? = null,
)
