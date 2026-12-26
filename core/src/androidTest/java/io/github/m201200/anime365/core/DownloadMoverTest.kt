package io.github.m201200.anime365.core

import android.net.Uri
import android.os.Environment
import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import io.github.m201200.anime365.core.downloads.Download
import io.github.m201200.anime365.core.downloads.DownloadDatabase
import io.github.m201200.anime365.core.downloads.DownloadError
import io.github.m201200.anime365.core.downloads.DownloadException
import io.github.m201200.anime365.core.downloads.DownloadFiles
import io.github.m201200.anime365.core.downloads.DownloadMover
import io.github.m201200.anime365.core.downloads.DownloadStatus
import java.io.File
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

private const val OLD_FOLDER = "content://com.android.externalstorage.documents/tree/primary%3AOld"

@RunWith(AndroidJUnit4::class)
class DownloadMoverTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val oldFolder = File(context.cacheDir, "old").apply { mkdirs() }
    private val newFolder = File(context.getExternalFilesDir(Environment.DIRECTORY_MOVIES), "Аниме")
    private val database = Room.inMemoryDatabaseBuilder(context, DownloadDatabase::class.java).build()
    private val dao = database.downloads()
    private val mover = DownloadMover(dao, DownloadFiles(context))
    private val video = File(oldFolder, "video.mp4")
    private val subtitles = File(oldFolder, "video.ass")
    private val content = ByteArray(3_000_000) { it.toByte() }
    private val download = Download(
        id = 1,
        translationId = 10,
        translationType = "subRu",
        authors = "Team",
        height = 720,
        isHeightExact = true,
        episodeId = 1,
        episodeTitle = "1 серия",
        episodeNumber = 1.0,
        episodeType = "tv",
        seriesId = 5,
        seriesTitle = "Аниме",
        folder = OLD_FOLDER,
        queuedAt = 3,
        status = DownloadStatus.DONE,
        videoUri = Uri.fromFile(video).toString(),
        totalBytes = content.size.toLong(),
        subtitlesUri = Uri.fromFile(subtitles).toString(),
        hasStyledSubtitles = true,
    )

    @After
    fun clean() {
        database.close()
        oldFolder.deleteRecursively()
        newFolder.deleteRecursively()
    }

    private fun prepare() = runBlocking {
        newFolder.deleteRecursively()
        video.writeBytes(content)
        subtitles.writeText("subtitles")
        dao.add(listOf(download))
    }

    private fun newFiles() = newFolder.list().orEmpty().toSet()

    @Test
    fun filesAreMovedAndRemembered() = runBlocking {
        prepare()
        var progress = 0L
        mover.move(download, null) { progress = it }
        val name = "Аниме - 1 серия (Team, 720p, t10)"
        assertEquals(setOf("$name.mp4", "$name.ass"), newFiles())
        assertArrayEquals(content, File(newFolder, "$name.mp4").readBytes())
        assertEquals("subtitles", File(newFolder, "$name.ass").readText())
        assertEquals(content.size.toLong(), progress)
        assertFalse(video.exists() || subtitles.exists())
        val moved = dao.find(1)!!
        assertEquals(null, moved.folder)
        assertEquals(Uri.fromFile(File(newFolder, "$name.mp4")).toString(), moved.videoUri)
        assertEquals(Uri.fromFile(File(newFolder, "$name.ass")).toString(), moved.subtitlesUri)
    }

    @Test
    fun missingSubtitlesAreStillRemembered() = runBlocking {
        prepare()
        subtitles.delete()
        mover.move(download, null) {}
        val moved = dao.find(1)!!
        assertEquals(null, moved.folder)
        assertEquals(download.subtitlesUri, moved.subtitlesUri)
    }

    @Test
    fun fileWithTheSameNameIsKept() = runBlocking {
        prepare()
        newFolder.mkdirs()
        val other = File(newFolder, "Аниме - 1 серия (Team, 720p, t10).mp4").apply { writeText("other") }
        mover.move(download, null) {}
        assertEquals("other", other.readText())
        assertTrue("Аниме - 1 серия (Team, 720p, t10) (1).mp4" in newFiles())
    }

    @Test
    fun stoppedMoveKeepsTheOldFiles() = runBlocking {
        prepare()
        val work = launch { mover.move(download, null) { Thread.sleep(100) } }
        Thread.sleep(50)
        kotlinx.coroutines.delay(50)
        work.cancelAndJoin()
        assertEquals(listOf(download), dao.all().first())
        assertArrayEquals(content, video.readBytes())
        assertTrue(subtitles.exists())
        assertFalse(newFolder.exists())
    }

    @Test
    fun removedDownloadLeavesNothingInTheNewFolder() = runBlocking {
        prepare()
        mover.move(download, null) { runBlocking { dao.take(listOf(1)) } }
        assertFalse(newFolder.exists())
    }

    @Test
    fun sameStorageNeedsSpaceForTheLargestFile() = runBlocking {
        val spare = 20 * 1024 * 1024L
        val other = download.copy(id = 2)
        val card = download.copy(
            id = 3,
            folder = "content://com.android.externalstorage.documents/tree/1A2B-3C4D%3AOld",
        )
        assertEquals(700 + spare, mover.space(mapOf(download to 500L, other to 700L), null).neededBytes)
        assertEquals(1000 + spare, mover.space(mapOf(download to 700L, card to 300L), null).neededBytes)
        assertEquals(0, mover.space(mapOf(download to 500L), null).missingBytes)
        assertTrue(mover.space(mapOf(download to Long.MAX_VALUE / 2), null).missingBytes > 0)
    }

    @Test
    fun anotherStorageNeedsSpaceForAllFiles() = runBlocking {
        prepare()
        val spare = 20 * 1024 * 1024L
        val card = "content://com.android.externalstorage.documents/tree/1A2B-3C4D%3A"
        val inApp = download.copy(id = 2, folder = null, subtitlesUri = null)
        val onCard = download.copy(id = 3, folder = "${card}Old")
        val toCard = mapOf(download to 500L, inApp to 700L, onCard to 900L)
        assertEquals(1200 + subtitles.length() + spare, mover.space(toCard, "${card}New").neededBytes)
        assertEquals(900 + subtitles.length() + spare, mover.space(mapOf(onCard to 900L), null).neededBytes)
        assertEquals(0, mover.space(mapOf(onCard to 900L), "${card}New").neededBytes)
    }

    @Test
    fun unfinishedCopyIsRemovedBeforeTheSpaceCheck() = runBlocking {
        newFolder.mkdirs()
        File(newFolder, "1.mp4.moving").writeText("part")
        mover.space(mapOf(download to 500L), null)
        assertFalse(newFolder.exists())
    }

    @Test
    fun missingFileIsReported() = runBlocking {
        prepare()
        video.delete()
        val error = try {
            mover.move(download, null) {}
            null
        } catch (failure: DownloadException) {
            failure.error
        }
        assertEquals(DownloadError.NOT_FOUND, error)
        assertEquals(listOf(download), dao.all().first())
        assertFalse(newFolder.exists())
    }

    @Test
    fun onlyUnstartedDownloadsGetTheNewFolder() = runBlocking {
        val waiting = download.copy(status = DownloadStatus.QUEUED, videoUri = null, subtitlesUri = null)
        dao.add(
            listOf(
                waiting.copy(id = 1, translationId = 1, queuedAt = 1),
                waiting.copy(id = 2, translationId = 2, queuedAt = 2),
                download.copy(id = 3, translationId = 3, status = DownloadStatus.PAUSED),
                download.copy(id = 4, translationId = 4),
            ),
        )
        dao.setFolderOfUnstarted("content://new")
        assertEquals(
            listOf(OLD_FOLDER, "content://new", OLD_FOLDER, OLD_FOLDER),
            listOf(1, 2, 3, 4).map { dao.find(it)!!.folder },
        )
    }
}
