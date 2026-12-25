package io.github.m201200.anime365.core

import io.github.m201200.anime365.core.progress.PendingWatch
import io.github.m201200.anime365.core.progress.Progress
import io.github.m201200.anime365.core.progress.ProgressDao
import io.github.m201200.anime365.core.progress.SavedPosition
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test

class ProgressTest {
    @get:Rule
    val test = TestServer()

    private val dao = object : ProgressDao {
        val positions = mutableMapOf<Int, SavedPosition>()
        val queue = mutableMapOf<Int, PendingWatch>()

        override suspend fun position(episodeId: Int) = positions[episodeId]
        override suspend fun save(position: SavedPosition) {
            positions[position.episodeId] = position
        }
        override suspend fun pending() = queue.values.sortedBy { it.createdAt }
        override suspend fun enqueue(watch: PendingWatch) {
            queue[watch.translationId] = watch
        }
        override suspend fun dequeue(translationId: Int) {
            queue.remove(translationId)
        }
        override suspend fun clearPositions() = positions.clear()
        override suspend fun clearPending() = queue.clear()
    }

    private val progress by lazy { Progress(dao, test.api, test.account) }

    @Before
    fun signIn() {
        test.tokens.write(TEST_TOKEN)
    }

    @Test
    fun restoresPosition() = runBlocking {
        progress.save(1, 10, positionMs = 400_000, durationMs = 1_000_000)
        assertEquals(400_000, progress.resumePosition(1))
        assertEquals(0, progress.resumePosition(2))
        assertEquals(0, test.server.requestCount)
    }

    @Test
    fun justBelowThresholdIsNotWatched() = runBlocking {
        progress.save(1, 10, positionMs = 899_999, durationMs = 1_000_000)
        assertEquals(0, test.server.requestCount)
        assertEquals(899_999, progress.resumePosition(1))
    }

    @Test
    fun thresholdMarksWatchedOnce() = runBlocking {
        test.replyFile("watched")
        progress.save(1, 10, positionMs = 900_000, durationMs = 1_000_000)
        progress.save(1, 10, positionMs = 910_000, durationMs = 1_000_000)
        val request = test.request()
        assertEquals("POST", request.method)
        assertEquals("/api/translations/10/watched", request.url.encodedPath)
        assertEquals(1, test.server.requestCount)
        assertEquals(0, progress.resumePosition(1))
    }

    @Test
    fun markPublishesUpdatedListEntry() = runBlocking {
        test.replyFile("watched")
        val update = async(start = CoroutineStart.UNDISPATCHED) { progress.listUpdates.first() }
        progress.save(1, 10, positionMs = 900_000, durationMs = 1_000_000)
        val entry = withTimeout(5.seconds) { update.await() }
        assertEquals(43686, entry.seriesId)
        assertEquals(1, entry.episodes)
        assertEquals(1, test.server.requestCount)
    }

    @Test
    fun rewatchingRestoresPositionWithoutMarkingAgain() = runBlocking {
        test.replyFile("watched")
        progress.save(1, 10, positionMs = 950_000, durationMs = 1_000_000)
        progress.save(1, 10, positionMs = 300_000, durationMs = 1_000_000)
        progress.save(1, 10, positionMs = 950_000, durationMs = 1_000_000)
        assertEquals(1, test.server.requestCount)
        progress.save(1, 10, positionMs = 300_000, durationMs = 1_000_000)
        assertEquals(300_000, progress.resumePosition(1))
    }

    @Test
    fun unknownDurationIsIgnored() = runBlocking {
        progress.save(1, 10, positionMs = 5_000, durationMs = 0)
        assertTrue(dao.positions.isEmpty())
    }

    @Test
    fun failedMarkIsSentLater() = runBlocking {
        test.reply("", 503)
        progress.save(1, 10, positionMs = 950_000, durationMs = 1_000_000)
        assertEquals(setOf(10), dao.queue.keys)
        test.replyFile("watched")
        progress.sendPending()
        assertTrue(dao.queue.isEmpty())
    }

    @Test
    fun rejectedMarksAreDroppedAndTheRestSent() = runBlocking {
        dao.enqueue(PendingWatch(1, createdAt = 1))
        dao.enqueue(PendingWatch(2, createdAt = 2))
        dao.enqueue(PendingWatch(3, createdAt = 3))
        test.replyError(422, status = 422)
        test.replyError(404, status = 404)
        test.replyFile("watched")
        progress.sendPending()
        assertTrue(dao.queue.isEmpty())
        assertEquals(3, test.server.requestCount)
    }

    @Test
    fun signedOutMarkStaysQueued() = runBlocking {
        test.tokens.clear()
        progress.save(1, 10, positionMs = 950_000, durationMs = 1_000_000)
        assertEquals(setOf(10), dao.queue.keys)
        assertEquals(0, test.server.requestCount)
    }
}
