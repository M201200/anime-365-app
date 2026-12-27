package io.github.m201200.anime365.core

import io.github.m201200.anime365.core.api.ApiErrorKind
import io.github.m201200.anime365.core.api.ApiException
import io.github.m201200.anime365.core.api.ApiResponse
import io.github.m201200.anime365.core.api.User
import io.github.m201200.anime365.core.api.WatchedMark
import io.github.m201200.anime365.core.api.apiCall
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class ApiCallTest {
    @get:Rule
    val test = TestServer()

    private fun failure(): ApiException = assertThrows(ApiException::class.java) {
        runBlocking { apiCall<User> { test.api.user(TEST_TOKEN) } }
    }

    @Test
    fun unwrapsData() = runBlocking {
        test.replyFile("user")
        assertEquals("Tester", apiCall { test.api.user(TEST_TOKEN) }.name)
    }

    @Test
    fun sendsAppNameAsUserAgent() = runBlocking {
        test.replyFile("user")
        apiCall { test.api.user(TEST_TOKEN) }
        assertTrue(checkNotNull(test.request().headers["User-Agent"]).startsWith("Anime365Android"))
    }

    @Test
    fun errorBodyWithSuccessStatusFails() {
        test.replyError(404)
        val error = failure()
        assertEquals(ApiErrorKind.NOT_FOUND, error.kind)
        assertEquals("Message 404", error.message)
    }

    @Test
    fun errorBodyWithErrorStatusFails() {
        test.replyError(403, status = 403)
        assertEquals(ApiErrorKind.ACCESS_DENIED, failure().kind)
    }

    @Test
    fun retriesGetOnceAfterServerError() = runBlocking {
        test.reply("error code: 502", 502)
        test.replyFile("user")
        assertEquals("Tester", apiCall { test.api.user(TEST_TOKEN) }.name)
        assertEquals(2, test.server.requestCount)
    }

    @Test
    fun secondServerErrorFails() {
        test.reply("error code: 502", 502)
        test.reply("error code: 502", 502)
        assertEquals(ApiErrorKind.SERVER, failure().kind)
        assertEquals(2, test.server.requestCount)
    }

    @Test
    fun overloadedServerIsNotAskedAgain() {
        test.reply("", 503)
        assertEquals(ApiErrorKind.SERVER, failure().kind)
        assertEquals(1, test.server.requestCount)
    }

    @Test
    fun tooManyRequestsCanBeRepeatedLater() {
        test.reply("", 429)
        assertEquals(ApiErrorKind.SERVER, failure().kind)
        assertEquals(1, test.server.requestCount)
    }

    @Test
    fun neverRetriesPost() {
        test.reply("error code: 502", 502)
        test.replyFile("watched")
        val error = assertThrows(ApiException::class.java) {
            runBlocking { apiCall<WatchedMark> { test.api.markWatched(1, TEST_TOKEN) } }
        }
        assertEquals(ApiErrorKind.SERVER, error.kind)
        assertEquals(1, test.server.requestCount)
    }

    @Test
    fun unreachableServerIsNetworkError() {
        test.api
        test.server.close()
        assertEquals(ApiErrorKind.NETWORK, failure().kind)
    }

    @Test
    fun emptyAnswerIsAnError() {
        test.reply("", 204)
        assertEquals(ApiErrorKind.UNEXPECTED, failure().kind)
    }

    @Test
    fun malformedLinkIsAnError() {
        val error = assertThrows(ApiException::class.java) {
            runBlocking { apiCall<String> { ApiResponse(test.api.file("https://exa mple").string()) } }
        }
        assertEquals(ApiErrorKind.UNEXPECTED, error.kind)
        assertEquals(0, test.server.requestCount)
    }

    @Test
    fun malformedResponseDoesNotLeakItsContent() {
        test.reply("""{"data":"$TEST_TOKEN"}""")
        val error = failure()
        assertEquals(ApiErrorKind.UNEXPECTED, error.kind)
        assertFalse(error.stackTraceToString().contains(TEST_TOKEN))
    }

    @Test
    fun failuresDoNotLeakToken() {
        test.replyError(403, status = 403)
        assertFalse(failure().stackTraceToString().contains(TEST_TOKEN))
        test.server.close()
        assertFalse(failure().stackTraceToString().contains(TEST_TOKEN))
    }
}
