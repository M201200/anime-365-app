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

    private fun replyWatchNext(ids: Iterable<Int>) = test.reply(
        ids.joinToString(",", """{"data":[""", "]}") { """{"episode":{"id":$it},"series":{"id":1}}""" },
    )

    @Test
    fun watchNextLoadsEveryPage() = runBlocking {
        replyWatchNext(1..100)
        replyWatchNext(100..101)
        assertEquals((1..101).toList(), userList.watchNext().map { it.episode.id })
        assertEquals("0", test.request().url.queryParameter("offset"))
        assertEquals("100", test.request().url.queryParameter("offset"))
    }

    @Test
    fun repeatedPagesStopLoading() = runBlocking {
        repeat(2) { replyWatchNext(1..100) }
        assertEquals((1..100).toList(), userList.watchNext().map { it.episode.id })
        assertEquals(2, test.server.requestCount)
        repeat(2) { replyEntries(1..100) }
        assertEquals((1..100).toList(), userList.entries().map { it.seriesId })
        assertEquals(4, test.server.requestCount)
    }

    @Test
    fun pageWithOneNewEntryKeepsLoading() = runBlocking {
        replyEntries(1..100)
        replyEntries((1..99) + 101)
        replyEntries(emptyList())
        assertEquals((1..101).toList(), userList.entries().map { it.seriesId })
        assertEquals(3, test.server.requestCount)
    }

    @Test
    fun parsesEntries() = runBlocking {
        test.replyFile("entries")
        val entry = userList.entries().single()
        assertEquals(TEST_TOKEN, test.request().url.queryParameter("access_token"))
        assertEquals(43686, entry.seriesId)
        assertNull(entry.comment)
    }

    private fun replyEntries(ids: Iterable<Int>, episodes: Int = 0) = test.reply(
        ids.joinToString(",", """{"data":[""", "]}") {
            """{"id":$it,"seriesId":$it,"episodes":$episodes,"series":{"id":$it}}"""
        },
    )

    @Test
    fun entriesLoadEveryPageOnce() = runBlocking {
        replyEntries(1..100)
        replyEntries(101..150)
        assertEquals((1..150).toList(), userList.entries().map { it.seriesId })
        assertEquals("0", test.request().url.queryParameter("offset"))
        assertEquals("100", test.request().url.queryParameter("offset"))
    }

    @Test
    fun refreshStopsAtUnchangedEntries() = runBlocking {
        replyEntries(1..100)
        replyEntries(101..150)
        userList.entries()
        replyEntries(listOf(200) + (1..99))
        assertEquals(listOf(200) + (1..150), userList.entries().map { it.seriesId })
        assertEquals(3, test.server.requestCount)
    }

    @Test
    fun refreshContinuesWhileEverythingChanged() = runBlocking {
        replyEntries(1..100)
        replyEntries(101..150)
        userList.entries()
        replyEntries(1..100, episodes = 1)
        replyEntries(101..120)
        assertEquals((1..120).toList(), userList.entries().map { it.seriesId })
        assertEquals(4, test.server.requestCount)
    }

    @Test
    fun removedEntryDoesNotComeBackAfterRefresh() = runBlocking {
        replyEntries(1..100)
        replyEntries(101..150)
        userList.entries()
        test.reply("""{"data":{"seriesId":140,"deleted":true}}""")
        userList.remove(140)
        replyEntries(1..100)
        assertEquals((1..150) - 140, userList.entries().map { it.seriesId })
    }

    @Test
    fun anotherAccountStartsWithAnEmptyList() = runBlocking {
        replyEntries(1..100)
        replyEntries(101..150)
        userList.entries()
        test.tokens.write("other")
        replyEntries(1..100)
        replyEntries(emptyList())
        assertEquals((1..100).toList(), userList.entries().map { it.seriesId })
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
