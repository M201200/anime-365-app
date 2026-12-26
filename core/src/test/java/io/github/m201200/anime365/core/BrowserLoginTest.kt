package io.github.m201200.anime365.core

import io.github.m201200.anime365.core.api.ApiErrorKind
import io.github.m201200.anime365.core.api.ApiException
import io.github.m201200.anime365.core.auth.BrowserLogin
import io.github.m201200.anime365.core.auth.LoginConfirmation
import kotlinx.coroutines.runBlocking
import mockwebserver3.MockResponse
import okhttp3.Headers.Companion.headersOf
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Rule
import org.junit.Test

private const val PAGE = """<script>var config = {"csrfName":"csrf","csrf":"a\/b+c=="};</script>"""

class BrowserLoginTest {
    @get:Rule
    val test = TestServer()

    private val login by lazy { BrowserLogin(test.server.url("/").toString()) }

    private fun replyWithSession(body: String, session: String) {
        val headers = headersOf("Set-Cookie", "PHPSESSID=$session; path=/")
        test.server.enqueue(MockResponse(code = 200, headers = headers, body = body))
    }

    @Test
    fun confirmedLoginGivesToken() = runBlocking {
        replyWithSession(PAGE, "guest")
        test.reply("""{"url":"https:\/\/example.com\/confirm?t=1","code":"012345","remaining":300}""")
        val request = login.start()
        assertEquals("https://example.com/confirm?t=1", request.url)
        assertEquals("012345", request.code)
        assertEquals("/qrLogin/index", test.request().url.encodedPath)
        val start = test.request()
        assertEquals("/qrLogin/start", start.url.encodedPath)
        assertEquals("csrf=a%2Fb%2Bc%3D%3D", start.body?.utf8())
        assertEquals("PHPSESSID=guest", start.headers["Cookie"])

        test.reply("""{"status":"waiting"}""")
        assertEquals(LoginConfirmation.WAITING, login.confirmation())
        replyWithSession("""{"status":"signedIn","url":"\/users\/profile"}""", "user")
        assertEquals(LoginConfirmation.CONFIRMED, login.confirmation())
        repeat(2) { assertEquals("/qrLogin/status", test.request().url.encodedPath) }

        test.reply("""{"data":{"access_token":"$TEST_TOKEN"}}""")
        assertEquals(TEST_TOKEN, login.token())
        val token = test.request()
        assertEquals("/api/accessToken", token.url.encodedPath)
        assertEquals("app-16b8a00577ad03aa1f0a9f1a", token.url.queryParameter("app"))
        assertEquals("PHPSESSID=user", token.headers["Cookie"])
    }

    @Test
    fun expiredCodeIsReported() = runBlocking {
        test.reply("""{"status":"expired"}""")
        assertEquals(LoginConfirmation.EXPIRED, login.confirmation())
    }

    @Test
    fun changedPageIsAnError() {
        listOf("<html></html>", """{"csrf":"\x"}""").forEach { page ->
            test.reply(page)
            val error = assertThrows(ApiException::class.java) { runBlocking { login.start() } }
            assertEquals(ApiErrorKind.UNEXPECTED, error.kind)
        }
        assertEquals(2, test.server.requestCount)
    }
}
