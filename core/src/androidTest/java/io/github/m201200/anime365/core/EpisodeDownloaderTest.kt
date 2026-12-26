package io.github.m201200.anime365.core

import android.net.Uri
import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import io.github.m201200.anime365.core.api.AnimeApi
import io.github.m201200.anime365.core.api.ApiResponse
import io.github.m201200.anime365.core.api.Embed
import io.github.m201200.anime365.core.api.VideoQuality
import io.github.m201200.anime365.core.auth.Account
import io.github.m201200.anime365.core.auth.TokenStore
import io.github.m201200.anime365.core.downloads.Download
import io.github.m201200.anime365.core.downloads.DownloadDao
import io.github.m201200.anime365.core.downloads.DownloadDatabase
import io.github.m201200.anime365.core.downloads.DownloadError
import io.github.m201200.anime365.core.downloads.DownloadException
import io.github.m201200.anime365.core.downloads.DownloadFiles
import io.github.m201200.anime365.core.downloads.DownloadStatus
import io.github.m201200.anime365.core.downloads.EpisodeDownloader
import java.io.File
import java.lang.reflect.Proxy
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class EpisodeDownloaderTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val folder = File(context.cacheDir, "unfinished").apply { mkdirs() }
    private val part = File(folder, "video.mp4.part")
    private val database = Room.inMemoryDatabaseBuilder(context, DownloadDatabase::class.java).build()
    private val dao = database.downloads()
    private val tokens = TokenStore(context)
    private val api = Proxy.newProxyInstance(javaClass.classLoader, arrayOf(AnimeApi::class.java)) { _, _, _ ->
        ApiResponse(Embed(stream = listOf(VideoQuality(720, listOf("http://localhost/video.mp4")))))
    } as AnimeApi

    @After
    fun clean() {
        tokens.clear()
        database.close()
        folder.deleteRecursively()
    }

    private fun downloader(dao: DownloadDao): EpisodeDownloader {
        tokens.write("1 token")
        part.writeText("0123456789")
        runBlocking { this@EpisodeDownloaderTest.dao.add(listOf(download)) }
        return EpisodeDownloader(context, Catalog(api, Account(api, tokens)), dao, DownloadFiles(context))
    }

    private val download = Download(
        id = 1,
        translationId = 10,
        translationType = "voiceRu",
        authors = "Team",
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
        videoUri = Uri.fromFile(part).toString(),
        totalBytes = 10,
    )

    @Test
    fun loadedVideoIsFinished() = runBlocking {
        downloader(dao).download(1) { _, _ -> }
        assertEquals(DownloadStatus.DONE, dao.find(1)?.status)
        assertFalse(part.exists())
        assertEquals("0123456789", folder.listFiles()?.single()?.readText())
    }

    @Test
    fun removedFileFailsOnlyItsOwnEpisode() = runBlocking {
        val losing = object : DownloadDao by dao {
            override suspend fun setVideo(id: Int, uri: String): Int {
                assertTrue(part.delete())
                return dao.setVideo(id, uri)
            }
        }
        val failure = runCatching { downloader(losing).download(1) { _, _ -> } }.exceptionOrNull()
        assertEquals(DownloadError.UNEXPECTED, (failure as DownloadException).error)
        assertFalse(failure.error.stopsQueue)
    }
}
