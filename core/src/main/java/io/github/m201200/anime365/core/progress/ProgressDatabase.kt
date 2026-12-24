package io.github.m201200.anime365.core.progress

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.RoomDatabase

@Entity
data class SavedPosition(
    @PrimaryKey val episodeId: Int,
    val translationId: Int,
    val positionMs: Long,
    val durationMs: Long,
    val watched: Boolean,
    val updatedAt: Long,
)

@Entity
data class PendingWatch(@PrimaryKey val translationId: Int, val createdAt: Long)

@Dao
interface ProgressDao {
    @Query("SELECT * FROM SavedPosition WHERE episodeId = :episodeId")
    suspend fun position(episodeId: Int): SavedPosition?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun save(position: SavedPosition)

    @Query("SELECT * FROM PendingWatch ORDER BY createdAt")
    suspend fun pending(): List<PendingWatch>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun enqueue(watch: PendingWatch)

    @Query("DELETE FROM PendingWatch WHERE translationId = :translationId")
    suspend fun dequeue(translationId: Int)

    @Query("DELETE FROM SavedPosition")
    suspend fun clearPositions()

    @Query("DELETE FROM PendingWatch")
    suspend fun clearPending()
}

@Database(entities = [SavedPosition::class, PendingWatch::class], version = 1, exportSchema = false)
abstract class ProgressDatabase : RoomDatabase() {
    abstract fun progress(): ProgressDao
}
