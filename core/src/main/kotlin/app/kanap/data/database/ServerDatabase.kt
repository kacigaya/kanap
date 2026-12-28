package app.kanap.data.database

import androidx.room3.AutoMigration
import androidx.room3.ColumnTypeConverter
import androidx.room3.ColumnTypeConverters
import androidx.room3.Database
import androidx.room3.DeleteTable
import androidx.room3.RoomDatabase
import androidx.room3.migration.AutoMigrationSpec
import androidx.room3.migration.Migration
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL
import app.kanap.data.model.KanapChapter
import app.kanap.data.model.Server
import app.kanap.data.model.ServerAddress
import app.kanap.data.model.User
import java.time.ZoneOffset
import java.util.UUID
import kotlinx.serialization.json.Json
import org.jellyfin.sdk.model.DateTime

@Database(
    entities =
        [
            Server::class,
            ServerAddress::class,
            User::class,
            KanapMovieDto::class,
            KanapShowDto::class,
            KanapSeasonDto::class,
            KanapEpisodeDto::class,
            KanapSourceDto::class,
            KanapMediaStreamDto::class,
            KanapUserDataDto::class,
            KanapTrickplayInfoDto::class,
            KanapSegmentDto::class,
        ],
    version = 8,
    autoMigrations =
        [
            AutoMigration(from = 2, to = 3),
            AutoMigration(from = 3, to = 4),
            AutoMigration(from = 4, to = 5, spec = ServerDatabase.TrickplayMigration::class),
            AutoMigration(from = 5, to = 6, spec = ServerDatabase.IntrosMigration::class),
            AutoMigration(from = 7, to = 8),
        ],
)
@ColumnTypeConverters(Converters::class)
abstract class ServerDatabase : RoomDatabase() {
    abstract fun getServerDatabaseDao(): ServerDatabaseDao

    @DeleteTable(tableName = "trickPlayManifests") class TrickplayMigration : AutoMigrationSpec

    @DeleteTable(tableName = "intros") class IntrosMigration : AutoMigrationSpec
}

val MIGRATION_6_7 =
    object : Migration(startVersion = 6, endVersion = 7) {
        override suspend fun migrate(connection: SQLiteConnection) {
            connection.execSQL("DROP TABLE segments")
            connection.execSQL(
                "CREATE TABLE segments (`itemId` TEXT NOT NULL, `type` TEXT NOT NULL, `startTicks` INTEGER NOT NULL, `endTicks` INTEGER NOT NULL, PRIMARY KEY(`itemId`, `type`), FOREIGN KEY(`itemId`) REFERENCES `episodes`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )",
            )
        }
    }

class Converters {
    @ColumnTypeConverter
    fun fromStringToUUID(value: String?): UUID? {
        return value?.let { UUID.fromString(it) }
    }

    @ColumnTypeConverter
    fun fromUUIDToString(value: UUID?): String? {
        return value?.toString()
    }

    @ColumnTypeConverter
    fun fromDateTimeToLong(value: DateTime?): Long? {
        return value?.toEpochSecond(ZoneOffset.UTC)
    }

    @ColumnTypeConverter
    fun fromLongToDatetime(value: Long?): DateTime? {
        return value?.let { DateTime.ofEpochSecond(it, 0, ZoneOffset.UTC) }
    }

    @ColumnTypeConverter
    fun fromKanapChaptersToString(value: List<KanapChapter>?): String? {
        return value?.let { Json.encodeToString(value) }
    }

    @ColumnTypeConverter
    fun fromStringToKanapChapters(value: String?): List<KanapChapter>? {
        return value?.let { Json.decodeFromString(value) }
    }
}
