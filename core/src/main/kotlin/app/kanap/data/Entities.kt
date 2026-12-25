package app.kanap.data

import androidx.room3.ColumnInfo
import androidx.room3.Embedded
import androidx.room3.Entity
import androidx.room3.ForeignKey
import androidx.room3.Index
import androidx.room3.PrimaryKey
import androidx.room3.Relation
import java.time.LocalDateTime
import java.util.UUID
import org.jellyfin.sdk.model.api.MediaStreamType

@Entity(tableName = "servers")
data class Server(
    @PrimaryKey val id: String,
    val name: String,
    var currentServerAddressId: UUID?,
    var currentUserId: UUID?,
)

@Entity(
    tableName = "serverAddresses",
    foreignKeys =
        [
            ForeignKey(
                entity = Server::class,
                parentColumns = arrayOf("id"),
                childColumns = arrayOf("serverId"),
                onDelete = ForeignKey.CASCADE,
            ),
        ],
)
data class ServerAddress(
    @PrimaryKey val id: UUID,
    @ColumnInfo(index = true) val serverId: String,
    val address: String,
)

@Entity(
    tableName = "users",
    foreignKeys =
        [
            ForeignKey(
                entity = Server::class,
                parentColumns = arrayOf("id"),
                childColumns = arrayOf("serverId"),
                onDelete = ForeignKey.CASCADE,
            ),
        ],
)
data class User(
    @PrimaryKey val id: UUID,
    val name: String,
    @ColumnInfo(index = true) val serverId: String,
    val accessToken: String? = null,
)

data class ServerWithAddresses(
    @Embedded val server: Server,
    @Relation(parentColumns = ["id"], entityColumns = ["serverId"])
    val addresses: List<ServerAddress>,
    @Relation(parentColumns = ["currentUserId"], entityColumns = ["id"]) val user: User?,
)

data class ServerWithAddressesAndUsers(
    @Embedded val server: Server,
    @Relation(parentColumns = ["id"], entityColumns = ["serverId"])
    val addresses: List<ServerAddress>,
    @Relation(parentColumns = ["id"], entityColumns = ["serverId"]) val users: List<User>,
)

data class ServerWithAddressAndUser(
    @Embedded val server: Server,
    @Relation(parentColumns = ["currentServerAddressId"], entityColumns = ["id"])
    val address: ServerAddress?,
    @Relation(parentColumns = ["currentUserId"], entityColumns = ["id"]) val user: User?,
)

@Entity(tableName = "movies")
data class KanapMovieDto(
    @PrimaryKey val id: UUID,
    val serverId: String?,
    val name: String,
    val originalTitle: String?,
    val overview: String,
    val runtimeTicks: Long,
    val premiereDate: LocalDateTime?,
    val communityRating: Float?,
    val officialRating: String?,
    val status: String,
    val productionYear: Int?,
    val endDate: LocalDateTime?,
    val chapters: List<KanapChapter>?,
)

fun KanapMovie.toKanapMovieDto(serverId: String? = null): KanapMovieDto {
    return KanapMovieDto(
        id = id,
        serverId = serverId,
        name = name,
        originalTitle = originalTitle,
        overview = overview,
        runtimeTicks = runtimeTicks,
        premiereDate = premiereDate,
        communityRating = communityRating,
        officialRating = officialRating,
        status = status,
        productionYear = productionYear,
        endDate = endDate,
        chapters = chapters,
    )
}

@Entity(tableName = "shows")
data class KanapShowDto(
    @PrimaryKey val id: UUID,
    val serverId: String?,
    val name: String,
    val originalTitle: String?,
    val overview: String,
    val runtimeTicks: Long,
    val communityRating: Float?,
    val officialRating: String?,
    val status: String,
    val productionYear: Int?,
    val endDate: LocalDateTime?,
)

fun KanapShow.toKanapShowDto(serverId: String? = null): KanapShowDto {
    return KanapShowDto(
        id = id,
        serverId = serverId,
        name = name,
        originalTitle = originalTitle,
        overview = overview,
        runtimeTicks = runtimeTicks,
        communityRating = communityRating,
        officialRating = officialRating,
        status = status,
        productionYear = productionYear,
        endDate = endDate,
    )
}

@Entity(
    tableName = "seasons",
    foreignKeys =
        [
            ForeignKey(
                entity = KanapShowDto::class,
                parentColumns = arrayOf("id"),
                childColumns = arrayOf("seriesId"),
                onDelete = ForeignKey.CASCADE,
            ),
        ],
    indices = [Index("seriesId")],
)
data class KanapSeasonDto(
    @PrimaryKey val id: UUID,
    val seriesId: UUID,
    val name: String,
    val seriesName: String,
    val overview: String,
    val indexNumber: Int,
)

fun KanapSeason.toKanapSeasonDto(): KanapSeasonDto {
    return KanapSeasonDto(
        id = id,
        seriesId = seriesId,
        name = name,
        seriesName = seriesName,
        overview = overview,
        indexNumber = indexNumber,
    )
}

@Entity(
    tableName = "episodes",
    foreignKeys =
        [
            ForeignKey(
                entity = KanapSeasonDto::class,
                parentColumns = arrayOf("id"),
                childColumns = arrayOf("seasonId"),
                onDelete = ForeignKey.CASCADE,
            ),
            ForeignKey(
                entity = KanapShowDto::class,
                parentColumns = arrayOf("id"),
                childColumns = arrayOf("seriesId"),
                onDelete = ForeignKey.CASCADE,
            ),
        ],
    indices = [Index("seasonId"), Index("seriesId")],
)
data class KanapEpisodeDto(
    @PrimaryKey val id: UUID,
    val serverId: String?,
    val seasonId: UUID,
    val seriesId: UUID,
    val name: String,
    val seriesName: String,
    val overview: String,
    val indexNumber: Int,
    val indexNumberEnd: Int?,
    val parentIndexNumber: Int,
    val runtimeTicks: Long,
    val premiereDate: LocalDateTime?,
    val communityRating: Float?,
    val chapters: List<KanapChapter>?,
)

fun KanapEpisode.toKanapEpisodeDto(serverId: String? = null): KanapEpisodeDto {
    return KanapEpisodeDto(
        id = id,
        serverId = serverId,
        seasonId = seasonId,
        seriesId = seriesId,
        name = name,
        seriesName = seriesName,
        overview = overview,
        indexNumber = indexNumber,
        indexNumberEnd = indexNumberEnd,
        parentIndexNumber = parentIndexNumber,
        runtimeTicks = runtimeTicks,
        premiereDate = premiereDate,
        communityRating = communityRating,
        chapters = chapters,
    )
}

@Entity(tableName = "sources")
data class KanapSourceDto(
    @PrimaryKey val id: String,
    val itemId: UUID,
    val name: String,
    val type: KanapSourceType,
    val path: String,
    val downloadId: Long? = null,
)

fun KanapSource.toKanapSourceDto(itemId: UUID, path: String): KanapSourceDto {
    return KanapSourceDto(
        id = id,
        itemId = itemId,
        name = name,
        type = KanapSourceType.LOCAL,
        path = path,
    )
}

@Entity(tableName = "mediastreams")
data class KanapMediaStreamDto(
    @PrimaryKey val id: UUID,
    val sourceId: String,
    val title: String,
    val displayTitle: String?,
    val language: String,
    val type: MediaStreamType,
    val codec: String,
    val isExternal: Boolean,
    val path: String,
    val channelLayout: String?,
    val videoRangeType: String?,
    val height: Int?,
    val width: Int?,
    val videoDoViTitle: String?,
    val downloadId: Long? = null,
)

fun KanapMediaStream.toKanapMediaStreamDto(
    id: UUID,
    sourceId: String,
    path: String,
): KanapMediaStreamDto {
    return KanapMediaStreamDto(
        id = id,
        sourceId = sourceId,
        title = title,
        displayTitle = displayTitle,
        language = language,
        type = type,
        codec = codec,
        isExternal = isExternal,
        path = path,
        channelLayout = channelLayout,
        videoRangeType = videoRangeType?.name,
        height = height,
        width = width,
        videoDoViTitle = videoDoViTitle,
    )
}

@Entity(tableName = "segments", primaryKeys = ["itemId", "type"])
data class KanapSegmentDto(
    val itemId: UUID,
    val type: KanapSegmentType,
    val startTicks: Long,
    val endTicks: Long,
)

fun KanapSegment.toKanapSegmentsDto(itemId: UUID): KanapSegmentDto {
    return KanapSegmentDto(
        itemId = itemId,
        type = type,
        startTicks = startTicks,
        endTicks = endTicks,
    )
}

@Entity(
    tableName = "trickplayInfos",
    foreignKeys =
        [
            ForeignKey(
                entity = KanapSourceDto::class,
                parentColumns = arrayOf("id"),
                childColumns = arrayOf("sourceId"),
                onDelete = ForeignKey.CASCADE,
            ),
        ],
)
data class KanapTrickplayInfoDto(
    @PrimaryKey val sourceId: String,
    val width: Int,
    val height: Int,
    val tileWidth: Int,
    val tileHeight: Int,
    val thumbnailCount: Int,
    val interval: Int,
    val bandwidth: Int,
)

fun KanapTrickplayInfo.toKanapTrickplayInfoDto(sourceId: String): KanapTrickplayInfoDto {
    return KanapTrickplayInfoDto(
        sourceId = sourceId,
        width = width,
        height = height,
        tileWidth = tileWidth,
        tileHeight = tileHeight,
        thumbnailCount = thumbnailCount,
        interval = interval,
        bandwidth = bandwidth,
    )
}

@Entity(tableName = "userdata", primaryKeys = ["userId", "itemId"])
data class KanapUserDataDto(
    val userId: UUID,
    val itemId: UUID,
    val played: Boolean,
    val favorite: Boolean,
    val playbackPositionTicks: Long,
    val toBeSynced: Boolean = false,
)

fun KanapItem.toKanapUserDataDto(userId: UUID): KanapUserDataDto {
    return KanapUserDataDto(
        userId = userId,
        itemId = id,
        played = played,
        favorite = favorite,
        playbackPositionTicks = playbackPositionTicks,
    )
}
