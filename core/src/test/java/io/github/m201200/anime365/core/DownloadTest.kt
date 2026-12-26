package io.github.m201200.anime365.core

import io.github.m201200.anime365.core.downloads.Download
import io.github.m201200.anime365.core.downloads.FileTransfer
import io.github.m201200.anime365.core.downloads.directoryName
import io.github.m201200.anime365.core.downloads.fileName
import java.io.File
import java.io.IOException
import java.io.RandomAccessFile
import java.util.concurrent.TimeUnit
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import mockwebserver3.MockResponse
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class DownloadTest {
    @get:Rule
    val test = TestServer()

    @get:Rule
    val folder = TemporaryFolder()

    private val file by lazy { File(folder.root, "video.mp4.part") }
    private val url by lazy { test.server.url("/video.mp4").toString() }
    private val totals = mutableListOf<Long>()
    private var saved = 0L

    private suspend fun download(knownTotal: Long = 0, onProgress: () -> Unit = {}) =
        RandomAccessFile(file, "rw").use {
            FileTransfer().download(url, it.channel, knownTotal, totals::add) { bytes, _ ->
                saved = bytes
                onProgress()
            }
        }

    private fun replyPart(body: String, range: String) = test.server.enqueue(
        MockResponse.Builder().code(206).body(body).addHeader("Content-Range", range).build(),
    )

    @Test
    fun newFileIsSavedWhole() = runBlocking {
        test.reply("0123456789")
        download()
        assertEquals("0123456789", file.readText())
        assertEquals(listOf(10L), totals)
        assertEquals(10, saved)
        assertNull(test.request().headers["Range"])
    }

    @Test
    fun unfinishedFileIsContinued() = runBlocking {
        file.writeText("01234")
        replyPart("56789", "bytes 5-9/10")
        download(knownTotal = 10)
        assertEquals("0123456789", file.readText())
        assertEquals("bytes=5-", test.request().headers["Range"])
    }

    @Test
    fun anotherVideoIsLoadedFromTheStart() = runBlocking {
        file.writeText("01234")
        replyPart("fghijkl", "bytes 5-11/12")
        test.reply("abcdefghijkl")
        download(knownTotal = 10)
        assertEquals("abcdefghijkl", file.readText())
        assertEquals(listOf(12L), totals)
        assertEquals(2, test.server.requestCount)
    }

    @Test
    fun finishedFileNeedsNoRequest() = runBlocking {
        file.writeText("0123456789")
        download(knownTotal = 10)
        assertEquals(0, test.server.requestCount)
    }

    @Test
    fun sizeIsKnownWithoutTheVideo() = runBlocking {
        replyPart("0", "bytes 0-0/354000000")
        test.reply("", 403)
        assertEquals(354_000_000, FileTransfer().size(url))
        assertEquals("bytes=0-0", test.request().headers["Range"])
        assertEquals(0, FileTransfer().size(url))
    }

    @Test
    fun errorPageIsNotSaved() = runBlocking {
        test.server.enqueue(MockResponse.Builder().body("<html>").addHeader("Content-Type", "text/html").build())
        test.reply("", 403)
        repeat(2) { assertTrue(runCatching { download() }.exceptionOrNull() is IOException) }
        assertEquals(0, file.length())
    }

    @Test
    fun malformedLinkIsAFailedAddress() = runBlocking {
        val results = listOf(
            runCatching { FileTransfer().size("wrong link") },
            RandomAccessFile(file, "rw").use {
                runCatching { FileTransfer().download("wrong link", it.channel, 0, {}, { _, _ -> }) }
            },
        )
        assertTrue(results.all { it.exceptionOrNull() is IOException })
    }

    @Test
    fun cancellingStopsASlowDownload() = runBlocking {
        test.server.enqueue(
            MockResponse.Builder().body("0".repeat(1_000_000)).throttleBody(300_000, 60, TimeUnit.SECONDS).build(),
        )
        val started = CompletableDeferred<Unit>()
        val loading = launch { download { started.complete(Unit) } }
        withTimeout(5.seconds) {
            started.await()
            loading.cancelAndJoin()
        }
        assertTrue(file.length() in 1 until 1_000_000)
    }

    @Test
    fun namesFitTheFileSystem() {
        val download = Download(
            translationId = 1234567,
            translationType = "voiceRu",
            authors = "AniLibria (Aemi & Dejz & Reni) и другие",
            height = 1080,
            isHeightExact = true,
            episodeId = 1,
            episodeTitle = "1 серия",
            episodeNumber = 1.0,
            episodeType = "tv",
            seriesId = 5,
            seriesTitle = "Во всеоружии: \"Сила\" / артефактов?",
            folder = null,
            queuedAt = 0,
        )
        assertEquals("Во всеоружии Сила артефактов", directoryName(download))
        assertEquals("Во всеоружии Сила артефактов - 1 серия (AniLibria, 1080p, t1234567)", fileName(download))
        val long = download.copy(
            seriesTitle = "Ж".repeat(300),
            episodeTitle = "Ж".repeat(300),
            authors = "Ж".repeat(300),
        )
        assertTrue("${fileName(long)}.mp4.part".toByteArray().size <= 255)
        assertTrue(directoryName(long).toByteArray().size <= 255)
        assertEquals("5", directoryName(download.copy(seriesTitle = "...")))
    }
}
