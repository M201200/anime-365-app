package io.github.m201200.anime365.core

import io.github.m201200.anime365.core.api.ApiException
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.async
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.yield
import mockwebserver3.MockResponse
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Before
import org.junit.Rule
import org.junit.Test

class WatchNextTest {
    @get:Rule
    val test = TestServer()

    private val watchNext by lazy { WatchNext(UserList(test.api, test.account), test.account) }

    @Before
    fun signIn() {
        test.tokens.write(TEST_TOKEN)
    }

    @Test
    fun reportsTheLoadedList() = runBlocking {
        test.replyFile("watch_next")
        val loaded = watchNext.load()
        assertEquals(386194, loaded.single().episode.id)
        assertEquals(listOf(loaded), watchNext.updates.replayCache)
    }

    @Test
    fun reportsNothingAfterAFailure() {
        test.replyError(403)
        assertThrows(ApiException::class.java) { runBlocking { watchNext.load() } }
        assertEquals(emptyList<Any>(), watchNext.updates.replayCache)
    }

    @Test
    fun ignoresAnAnswerThatComesAfterLogout() = runBlocking {
        val body = checkNotNull(javaClass.getResource("/watch_next.json")).readText()
        test.server.enqueue(MockResponse.Builder().body(body).headersDelay(300, TimeUnit.MILLISECONDS).build())
        val loading = async { watchNext.load() }
        while (test.server.requestCount == 0) yield()
        test.account.logout()
        watchNext.clear()
        loading.await()
        assertEquals(listOf(null), watchNext.updates.replayCache)
    }
}
