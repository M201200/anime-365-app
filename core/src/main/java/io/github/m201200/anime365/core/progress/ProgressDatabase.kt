package io.github.m201200.anime365.core.progress

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import io.github.m201200.anime365.core.auth.UNKNOWN_USER_ID

@Entity(primaryKeys = ["userId", "episodeId"])
data class SavedPosition(
    val userId: Int,
    val episodeId: Int,
    val translationId: Int,
    val positionMs: Long,
    val durationMs: Long,
    val watched: Boolean,
    val updatedAt: Long,
)

@Entity(primaryKeys = ["userId", "translationId"])
data class PendingWatch(val userId: Int, val translationId: Int, val createdAt: Long)

@Dao
interface ProgressDao {
    @Query("SELECT * FROM SavedPosition WHERE userId = :userId AND episodeId = :episodeId")
    suspend fun position(userId: Int, episodeId: Int): SavedPosition?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun save(position: SavedPosition)

    @Query("SELECT * FROM PendingWatch WHERE userId = :userId ORDER BY createdAt")
    suspend fun pending(userId: Int): List<PendingWatch>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun enqueue(watch: PendingWatch)

    @Query("DELETE FROM PendingWatch WHERE userId = :userId AND translationId = :translationId")
    suspend fun dequeue(userId: Int, translationId: Int)

    @Query("UPDATE OR REPLACE SavedPosition SET userId = :userId WHERE userId = $UNKNOWN_USER_ID")
    suspend fun claimPositions(userId: Int)

    @Query("UPDATE OR REPLACE PendingWatch SET userId = :userId WHERE userId = $UNKNOWN_USER_ID")
    suspend fun claimPending(userId: Int)
}

@Database(entities = [SavedPosition::class, PendingWatch::class], version = 2, exportSchema = false)
abstract class ProgressDatabase : RoomDatabase() {
    abstract fun progress(): ProgressDao
}

val userIdMigration = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE SavedPosition RENAME TO OldPosition")
        db.execSQL(
            "CREATE TABLE SavedPosition (userId INTEGER NOT NULL, episodeId INTEGER NOT NULL, " +
                "translationId INTEGER NOT NULL, positionMs INTEGER NOT NULL, durationMs INTEGER NOT NULL, " +
                "watched INTEGER NOT NULL, updatedAt INTEGER NOT NULL, PRIMARY KEY(userId, episodeId))",
        )
        db.execSQL(
            "INSERT INTO SavedPosition SELECT $UNKNOWN_USER_ID, episodeId, translationId, positionMs, durationMs, " +
                "watched, updatedAt FROM OldPosition",
        )
        db.execSQL("DROP TABLE OldPosition")
        db.execSQL("ALTER TABLE PendingWatch RENAME TO OldWatch")
        db.execSQL(
            "CREATE TABLE PendingWatch (userId INTEGER NOT NULL, translationId INTEGER NOT NULL, " +
                "createdAt INTEGER NOT NULL, PRIMARY KEY(userId, translationId))",
        )
        db.execSQL("INSERT INTO PendingWatch SELECT $UNKNOWN_USER_ID, translationId, createdAt FROM OldWatch")
        db.execSQL("DROP TABLE OldWatch")
    }
}
