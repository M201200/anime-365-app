package io.github.m201200.anime365.core

import io.github.m201200.anime365.core.api.ApiErrorKind
import io.github.m201200.anime365.core.api.ApiException
import io.github.m201200.anime365.core.updates.AppUpdate
import io.github.m201200.anime365.core.updates.Releases
import io.github.m201200.anime365.core.updates.isNewerVersion
import java.io.File
import kotlinx.coroutines.test.runTest
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

private const val RELEASE = """{"tag_name":"v1.1","body":"- Новое","draft":false,"assets":[
    {"name":"anime-365-mobile.apk","size":5,"browser_download_url":"https://example.com/mobile.apk"},
    {"name":"anime-365-tv.apk","size":7,"browser_download_url":"https://example.com/tv.apk"}]}"""

class ReleasesTest {
    @get:Rule
    val folder = TemporaryFolder()

    @get:Rule
    val site = TestServer()

    private val server: MockWebServer
        get() = site.server
    private val releases by lazy { Releases(server.url("/latest").toString()) }

    @Test
    fun `each app gets its own file`() = runTest {
        site.reply(RELEASE)
        assertEquals(
            AppUpdate("1.1", "- Новое", "https://example.com/tv.apk", 7),
            releases.latest("anime-365-tv.apk"),
        )
    }

    @Test
    fun `there is no update without a release, a file or notes`() = runTest {
        site.reply("{}", 404)
        assertNull(releases.latest("anime-365-tv.apk"))
        site.reply("""{"tag_name":"v1.1","body":null,"assets":[]}""")
        assertNull(releases.latest("anime-365-tv.apk"))
    }

    @Test
    fun `failures are reported`() = runTest {
        site.reply("{}", 403)
        assertEquals(ApiErrorKind.SERVER, failure { releases.latest("anime-365-tv.apk") })
        site.reply("not json")
        assertEquals(ApiErrorKind.UNEXPECTED, failure { releases.latest("anime-365-tv.apk") })
        server.close()
        assertEquals(ApiErrorKind.NETWORK, failure { releases.latest("anime-365-tv.apk") })
    }

    @Test
    fun `an interrupted download continues`() = runTest {
        val file = File(folder.root, "1.1.apk").apply { writeText("abc") }
        val update = AppUpdate("1.1", "", server.url("/tv.apk").toString(), 7)
        server.enqueue(
            MockResponse.Builder().code(206).addHeader("Content-Range", "bytes 3-6/7").body("defg").build(),
        )
        var saved = 0L
        releases.download(update, file) { saved = it }
        assertEquals("bytes=3-", site.request().headers["Range"])
        assertEquals("abcdefg", file.readText())
        assertEquals(7L, saved)
        releases.download(update, file) {}
        assertEquals(1, server.requestCount)
    }

    @Test
    fun `a found update survives saving`() {
        val update = AppUpdate("1.1", "- Новое", "https://example.com/tv.apk", 7)
        assertEquals(update, AppUpdate.fromJson(update.toJson()))
        assertNull(AppUpdate.fromJson("broken"))
    }

    @Test
    fun `versions are compared by numbers`() {
        assertTrue(isNewerVersion("1.10", "1.9"))
        assertTrue(isNewerVersion("2.0", "1.9"))
        assertFalse(isNewerVersion("1.1", "1.1"))
        assertFalse(isNewerVersion("1.0", "1.1"))
    }

    private suspend fun failure(block: suspend () -> Unit): ApiErrorKind? = try {
        block()
        fail("Nothing failed")
        null
    } catch (error: ApiException) {
        error.kind
    }
}
