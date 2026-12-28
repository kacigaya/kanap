package app.kanap.data.model

import androidx.room3.ColumnInfo
import androidx.room3.Embedded
import androidx.room3.Entity
import androidx.room3.ForeignKey
import androidx.room3.PrimaryKey
import androidx.room3.Relation
import java.util.UUID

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

data class DiscoveredServer(val id: String, val name: String, val address: String)
