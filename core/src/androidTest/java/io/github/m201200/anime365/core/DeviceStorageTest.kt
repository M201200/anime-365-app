package io.github.m201200.anime365.core

import android.content.Context
import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import io.github.m201200.anime365.core.auth.TokenStore
import io.github.m201200.anime365.core.downloads.Download
import io.github.m201200.anime365.core.downloads.DownloadDatabase
import io.github.m201200.anime365.core.downloads.DownloadStatus
import io.github.m201200.anime365.core.downloads.qualityMigration
import io.github.m201200.anime365.core.progress.PendingWatch
import io.github.m201200.anime365.core.progress.ProgressDatabase
import io.github.m201200.anime365.core.progress.SavedPosition
import io.github.m201200.anime365.core.progress.userIdMigration
import java.io.File
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class DeviceStorageTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext

    @After
    fun removeToken() = TokenStore(context).clear()

    @Test
    fun tokenSurvivesRestartAndIsEncrypted() {
        TokenStore(context).write("v2.secret-token")
        assertEquals("v2.secret-token", TokenStore(context).read())
        val stored = File(context.noBackupFilesDir, "token").readBytes().toString(Charsets.ISO_8859_1)
        assertFalse(stored.contains("secret"))
    }

    @Test
    fun databaseStoresPositionsAndQueue() = runBlocking {
        val database = Room.inMemoryDatabaseBuilder(context, ProgressDatabase::class.java).build()
        val dao = database.progress()
        val position = SavedPosition(7, 1, 10, 500_000, 1_000_000, watched = true, updatedAt = 2)
        dao.save(position.copy(positionMs = 400_000, watched = false, updatedAt = 1))
        dao.save(position)
        assertEquals(position, dao.position(7, 1))
        assertNull(dao.position(7, 2))
        assertNull(dao.position(8, 1))
        dao.enqueue(PendingWatch(7, 2, createdAt = 20))
        dao.enqueue(PendingWatch(7, 1, createdAt = 10))
        assertEquals(listOf(1, 2), dao.pending(7).map { it.translationId })
        assertTrue(dao.pending(8).isEmpty())
        dao.dequeue(7, 1)
        assertEquals(listOf(2), dao.pending(7).map { it.translationId })
        database.close()
    }

    @Test
    fun olderDatabaseIsMovedToTheAccount() = runBlocking {
        context.deleteDatabase("old.db")
        context.openOrCreateDatabase("old.db", Context.MODE_PRIVATE, null).use {
            it.execSQL(
                "CREATE TABLE SavedPosition (episodeId INTEGER NOT NULL, translationId INTEGER NOT NULL, " +
                    "positionMs INTEGER NOT NULL, durationMs INTEGER NOT NULL, watched INTEGER NOT NULL, " +
                    "updatedAt INTEGER NOT NULL, PRIMARY KEY(episodeId))",
            )
            it.execSQL(
                "CREATE TABLE PendingWatch (translationId INTEGER NOT NULL, createdAt INTEGER NOT NULL, " +
                    "PRIMARY KEY(translationId))",
            )
            it.execSQL("INSERT INTO SavedPosition VALUES (1, 10, 400000, 1000000, 0, 5)")
            it.execSQL("INSERT INTO PendingWatch VALUES (20, 6)")
            it.version = 1
        }
        val database = Room
            .databaseBuilder(context, ProgressDatabase::class.java, "old.db")
            .addMigrations(userIdMigration)
            .build()
        val dao = database.progress()
        dao.claimPositions(7)
        dao.claimPending(7)
        assertEquals(
            SavedPosition(7, 1, 10, 400_000, 1_000_000, watched = false, updatedAt = 5),
            dao.position(7, 1),
        )
        assertEquals(listOf(PendingWatch(7, 20, createdAt = 6)), dao.pending(7))
        database.close()
        context.deleteDatabase("old.db")
        Unit
    }

    @Test
    fun olderDownloadsAreKeptAndGetMoreQualities() = runBlocking {
        context.deleteDatabase("old.db")
        context.openOrCreateDatabase("old.db", Context.MODE_PRIVATE, null).use {
            it.execSQL(
                "CREATE TABLE Download (translationId INTEGER NOT NULL, translationType TEXT NOT NULL, " +
                    "authors TEXT NOT NULL, height INTEGER NOT NULL, episodeId INTEGER NOT NULL, " +
                    "episodeTitle TEXT NOT NULL, episodeNumber REAL NOT NULL, episodeType TEXT NOT NULL, " +
                    "seriesId INTEGER NOT NULL, seriesTitle TEXT NOT NULL, folder TEXT, queuedAt INTEGER NOT NULL, " +
                    "status TEXT NOT NULL, error TEXT, videoUri TEXT, totalBytes INTEGER NOT NULL, " +
                    "subtitlesUri TEXT, hasStyledSubtitles INTEGER NOT NULL, PRIMARY KEY(translationId))",
            )
            it.execSQL(
                "INSERT INTO Download VALUES (10, 'voiceRu', 'AniLibria', 720, 1, '1 серия', 1.0, 'tv', 5, 'Аниме', " +
                    "NULL, 3, 'DONE', NULL, 'file:///video.mp4', 100, NULL, 0)",
            )
            it.version = 1
        }
        val database = Room
            .databaseBuilder(context, DownloadDatabase::class.java, "old.db")
            .addMigrations(qualityMigration)
            .build()
        val dao = database.downloads()
        val kept = Download(
            id = 1,
            translationId = 10,
            translationType = "voiceRu",
            authors = "AniLibria",
            height = 720,
            isHeightExact = true,
            episodeId = 1,
            episodeTitle = "1 серия",
            episodeNumber = 1.0,
            episodeType = "tv",
            seriesId = 5,
            seriesTitle = "Аниме",
            folder = null,
            queuedAt = 3,
            status = DownloadStatus.DONE,
            videoUri = "file:///video.mp4",
            totalBytes = 100,
        )
        assertEquals(listOf(kept), dao.all().first())
        val queued = kept.copy(id = 0, height = 1080, isHeightExact = false, status = DownloadStatus.QUEUED)
        dao.add(listOf(queued))
        assertEquals(listOf(1080, 720), dao.all().first().map { it.height })
        assertEquals(listOf(kept), dao.finishedQualities(10))
        dao.setHeight(dao.next().first()!!, 720)
        assertEquals(listOf(DownloadStatus.QUEUED), dao.all().first().map { it.status })
        database.close()
        context.deleteDatabase("old.db")
        Unit
    }
}
