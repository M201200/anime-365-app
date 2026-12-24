package io.github.m201200.anime365.core

import io.github.m201200.anime365.core.api.ApiErrorKind
import io.github.m201200.anime365.core.api.ApiException
import io.github.m201200.anime365.core.api.ListStatus
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Before
import org.junit.Rule
import org.junit.Test

class UserListTest {
    @get:Rule
    val test = TestServer()

    private val userList by lazy { UserList(test.api, test.account) }

    @Before
    fun signIn() {
        test.tokens.write(TEST_TOKEN)
    }

    @Test
    fun parsesWatchNext() = runBlocking {
        test.replyFile("watch_next")
        val item = userList.watchNext().single()
        assertEquals(TEST_TOKEN, test.request().url.queryParameter("access_token"))
        assertEquals(386194, item.episode.id)
        assertEquals("вышла 02.12.26", item.displayDate.text)
        assertEquals(ListStatus.WATCHING, item.status)
    }

    @Test
    fun watchNextLoadsEveryPage() = runBlocking {
        val item = """{"episode":{"id":1},"series":{"id":1}}"""
        test.reply("""{"data":[${List(100) { item }.joinToString(",")}]}""")
        test.reply("""{"data":[$item]}""")
        assertEquals(101, userList.watchNext().size)
        assertEquals("0", test.request().url.queryParameter("offset"))
        assertEquals("100", test.request().url.queryParameter("offset"))
    }

    @Test
    fun filtersEntriesByStatus() = runBlocking {
        test.replyFile("entries")
        val entry = userList.entries(ListStatus.ON_HOLD).single()
        assertEquals("on_hold", test.request().url.queryParameter("status"))
        assertEquals(43686, entry.seriesId)
        assertNull(entry.comment)
    }

    @Test
    fun missingEntryIsNull() = runBlocking {
        test.replyError(404, status = 404)
        assertNull(userList.entry(43686))
    }

    @Test
    fun otherEntryErrorsAreReported() {
        test.replyError(403, status = 403)
        val error = assertThrows(ApiException::class.java) { runBlocking { userList.entry(43686) } }
        assertEquals(ApiErrorKind.ACCESS_DENIED, error.kind)
    }

    @Test
    fun addsSeriesWithStatus() = runBlocking {
        test.replyFile("entry", 201)
        userList.add(43686, ListStatus.PLANNED)
        val request = test.request()
        assertEquals("POST", request.method)
        assertEquals("""{"seriesId":43686,"status":"planned"}""", request.body?.utf8())
    }

    @Test
    fun sendsOnlyChangedFields() = runBlocking {
        test.replyFile("entry")
        userList.change(43686, episodes = 0)
        val request = test.request()
        assertEquals("PATCH", request.method)
        assertEquals("/api/me/anime-list/43686", request.url.encodedPath)
        assertEquals("""{"episodes":0}""", request.body?.utf8())
    }

    @Test
    fun emptyCommentClearsIt() = runBlocking {
        test.replyFile("entry")
        userList.change(43686, status = ListStatus.COMPLETED, score = 9, comment = "")
        assertEquals("""{"status":"completed","score":9,"comment":null}""", test.request().body?.utf8())
    }

    @Test
    fun removesSeries() = runBlocking {
        test.reply("""{"data":{"seriesId":43686,"deleted":true}}""")
        userList.remove(43686)
        assertEquals("DELETE", test.request().method)
    }

    @Test
    fun signedOutUserSendsNothing() {
        test.tokens.clear()
        val error = assertThrows(ApiException::class.java) { runBlocking { userList.watchNext() } }
        assertEquals(ApiErrorKind.ACCESS_DENIED, error.kind)
        assertEquals(0, test.server.requestCount)
    }
}
