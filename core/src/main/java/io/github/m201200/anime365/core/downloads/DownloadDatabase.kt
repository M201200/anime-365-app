package io.github.m201200.anime365.core.downloads

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.RoomDatabase
import androidx.room.Transaction
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.flow.Flow

enum class DownloadStatus { QUEUED, PAUSED, FAILED, DONE }

enum class DownloadError(val canRetry: Boolean, val stopsQueue: Boolean) {
    NETWORK(canRetry = true, stopsQueue = true),
    SERVER(canRetry = true, stopsQueue = true),
    VIDEO(canRetry = true, stopsQueue = false),
    ACCESS_DENIED(canRetry = false, stopsQueue = true),
    NOT_FOUND(canRetry = false, stopsQueue = false),
    UNEXPECTED(canRetry = false, stopsQueue = false),
    NO_SPACE(canRetry = false, stopsQueue = true),
    FOLDER(canRetry = false, stopsQueue = true),
}

@Entity(indices = [Index("translationId", "height", unique = true)])
data class Download(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val translationId: Int,
    val translationType: String,
    val authors: String,
    val height: Int,
    val isHeightExact: Boolean,
    val episodeId: Int,
    val episodeTitle: String,
    val episodeNumber: Double,
    val episodeType: String,
    val seriesId: Int,
    val seriesTitle: String,
    val folder: String?,
    val queuedAt: Long,
    val status: DownloadStatus = DownloadStatus.QUEUED,
    val error: DownloadError? = null,
    val videoUri: String? = null,
    val totalBytes: Long = 0,
    val subtitlesUri: String? = null,
    val hasStyledSubtitles: Boolean = false,
)

@Dao
interface DownloadDao {
    @Query(
        "SELECT * FROM Download " +
            "ORDER BY seriesTitle, seriesId, episodeNumber, episodeId, translationId, height DESC",
    )
    fun all(): Flow<List<Download>>

    @Query("SELECT id FROM Download WHERE status = 'QUEUED' ORDER BY queuedAt, id LIMIT 1")
    fun next(): Flow<Int?>

    @Query("SELECT * FROM Download WHERE id = :id")
    suspend fun find(id: Int): Download?

    @Query("SELECT * FROM Download WHERE status = 'DONE' AND translationId = :translationId ORDER BY height DESC")
    suspend fun finishedQualities(translationId: Int): List<Download>

    @Query("SELECT * FROM Download WHERE status = 'DONE' AND seriesId = :seriesId ORDER BY episodeNumber, episodeId")
    suspend fun finished(seriesId: Int): List<Download>

    @Query("SELECT * FROM Download WHERE status = 'DONE' AND episodeId = :episodeId")
    suspend fun finishedOf(episodeId: Int): List<Download>

    @Query("SELECT * FROM Download WHERE status IN ('PAUSED', 'FAILED')")
    suspend fun unfinished(): List<Download>

    @Query("SELECT seriesId FROM Download WHERE episodeId = :episodeId LIMIT 1")
    suspend fun seriesOf(episodeId: Int): Int?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun add(downloads: List<Download>)

    @Query("UPDATE Download SET status = 'PAUSED' WHERE status = 'QUEUED' AND id = :id")
    suspend fun pause(id: Int)

    @Query("UPDATE Download SET status = 'PAUSED' WHERE status = 'QUEUED'")
    suspend fun pauseAll()

    @Query(
        "UPDATE Download SET status = 'QUEUED', error = NULL, queuedAt = :now " +
            "WHERE status IN ('PAUSED', 'FAILED') AND id = :id",
    )
    suspend fun resume(id: Int, now: Long)

    @Query("UPDATE Download SET status = 'QUEUED', error = NULL WHERE status IN ('PAUSED', 'FAILED')")
    suspend fun resumeAll()

    @Query("UPDATE Download SET status = 'FAILED', error = :error WHERE status = 'QUEUED' AND id = :id")
    suspend fun fail(id: Int, error: DownloadError)

    @Query("UPDATE Download SET status = 'FAILED', error = :error WHERE status = 'QUEUED'")
    suspend fun failAll(error: DownloadError)

    @Query("UPDATE OR REPLACE Download SET height = :height, isHeightExact = 1 WHERE id = :id")
    suspend fun setHeight(id: Int, height: Int)

    @Query("UPDATE Download SET subtitlesUri = :uri, hasStyledSubtitles = :isStyled WHERE id = :id")
    suspend fun setSubtitles(id: Int, uri: String, isStyled: Boolean): Int

    @Query("UPDATE Download SET videoUri = :uri WHERE id = :id")
    suspend fun setVideo(id: Int, uri: String): Int

    @Query("UPDATE Download SET totalBytes = :totalBytes WHERE id = :id")
    suspend fun setTotal(id: Int, totalBytes: Long)

    @Query("UPDATE Download SET status = 'DONE', error = NULL, videoUri = :uri WHERE id = :id")
    suspend fun finish(id: Int, uri: String): Int

    @Query(
        "UPDATE Download SET folder = :folder, videoUri = :videoUri, subtitlesUri = :subtitlesUri WHERE id = :id",
    )
    suspend fun move(id: Int, folder: String?, videoUri: String, subtitlesUri: String?): Int

    @Query(
        "UPDATE Download SET folder = :folder " +
            "WHERE status != 'DONE' AND videoUri IS NULL AND subtitlesUri IS NULL AND id IS NOT " +
            "(SELECT id FROM Download WHERE status = 'QUEUED' ORDER BY queuedAt, id LIMIT 1)",
    )
    suspend fun setFolderOfUnstarted(folder: String?)

    @Query("DELETE FROM Download WHERE id IN (:ids)")
    suspend fun remove(ids: List<Int>)

    @Transaction
    suspend fun take(ids: List<Int>): List<Download> {
        val taken = ids.mapNotNull { find(it) }
        remove(ids)
        return taken
    }
}

@Database(entities = [Download::class], version = 2, exportSchema = false)
abstract class DownloadDatabase : RoomDatabase() {
    abstract fun downloads(): DownloadDao
}

private const val KEPT_COLUMNS =
    "translationId, translationType, authors, height, episodeId, episodeTitle, episodeNumber, episodeType, " +
        "seriesId, seriesTitle, folder, queuedAt, status, error, videoUri, totalBytes, subtitlesUri, hasStyledSubtitles"

val qualityMigration = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE Download RENAME TO OldDownload")
        db.execSQL(
            "CREATE TABLE Download (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, translationId INTEGER NOT NULL, " +
                "translationType TEXT NOT NULL, authors TEXT NOT NULL, height INTEGER NOT NULL, " +
                "isHeightExact INTEGER NOT NULL, episodeId INTEGER NOT NULL, episodeTitle TEXT NOT NULL, " +
                "episodeNumber REAL NOT NULL, episodeType TEXT NOT NULL, seriesId INTEGER NOT NULL, " +
                "seriesTitle TEXT NOT NULL, folder TEXT, queuedAt INTEGER NOT NULL, status TEXT NOT NULL, " +
                "error TEXT, videoUri TEXT, totalBytes INTEGER NOT NULL, subtitlesUri TEXT, hasStyledSubtitles INTEGER NOT NULL)",
        )
        db.execSQL(
            "INSERT INTO Download ($KEPT_COLUMNS, isHeightExact) " +
                "SELECT $KEPT_COLUMNS, status = 'DONE' FROM OldDownload",
        )
        db.execSQL("DROP TABLE OldDownload")
        db.execSQL(
            "CREATE UNIQUE INDEX index_Download_translationId_height ON Download (translationId, height)",
        )
    }
}
