package io.github.m201200.anime365.core

import io.github.m201200.anime365.core.api.ApiErrorKind
import io.github.m201200.anime365.core.api.ApiException
import io.github.m201200.anime365.core.api.ListStatus
import io.github.m201200.anime365.core.api.SITE_URL
import io.github.m201200.anime365.core.api.apiCall
import io.github.m201200.anime365.core.api.createAnimeApi
import io.github.m201200.anime365.core.auth.Account
import io.github.m201200.anime365.core.auth.TokenStore
import java.io.File
import java.time.LocalDate
import javax.crypto.KeyGenerator
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

private const val TEST_SERIES = 43686
private const val TEST_EPISODE = 385481

class LiveSiteTest {
    @get:Rule
    val folder = TemporaryFolder()

    private val token = System.getenv("ANIME365_TOKEN").orEmpty()
    private val api = createAnimeApi()
    private val key = KeyGenerator.getInstance("AES").generateKey()
    private val tokens by lazy { TokenStore(File(folder.root, "token")) { key } }
    private val account by lazy { Account(api, tokens) }
    private val catalog by lazy { Catalog(api, account) }
    private val userList by lazy { UserList(api, account) }

    @Before
    fun signIn() {
        assumeTrue(token.isNotEmpty())
        tokens.write(token)
    }

    @Test
    fun readsAccount() = runBlocking {
        assertTrue(checkNotNull(account.user()).isPremium)
        tokens.write("wrong")
        assertNull(account.user())
    }

    @Test
    fun rejectsUnknownLogin() {
        val error = assertThrows(ApiException::class.java) {
            runBlocking { account.login("nobody@example.invalid", "wrong") }
        }
        assertEquals(ApiErrorKind.ACCESS_DENIED, error.kind)
    }

    @Test
    fun readsCatalog() = runBlocking {
        assertTrue(catalog.search("Фрирен").any { "Фрирен" in it.title })
        assertTrue(
            catalog.byGenres(listOf(8, 35)).all { series ->
                series.genres.map { it.id }.containsAll(listOf(8, 35))
            },
        )
        val newOngoing = catalog.newOngoing(LocalDate.now().year)
        assertTrue(newOngoing.isNotEmpty())
        assertTrue(newOngoing.all { it.isAiring == 1 })
        assertTrue(catalog.recentTranslations().all { it.series != null && it.episode != null })
        assertEquals(12, catalog.series(TEST_SERIES).numberOfEpisodes)
        val error = assertThrows(ApiException::class.java) { runBlocking { catalog.series(999_999_999) } }
        assertEquals(ApiErrorKind.NOT_FOUND, error.kind)
    }

    @Test
    fun readsVideoLinks() = runBlocking {
        val translations = catalog.episode(TEST_EPISODE).translations
        val video = catalog.video(translations.first { it.type == "subRu" }.id)
        assertTrue(video.qualities.isNotEmpty())
        assertTrue(checkNotNull(video.assUrl).startsWith(SITE_URL))
    }

    @Test
    fun readsUserList() = runBlocking {
        assertTrue(userList.watchNext().isNotEmpty())
        val entries = userList.entries()
        assertTrue(entries.isNotEmpty())
        assertEquals(entries, userList.entries())
        assertEquals(mapOf(TEST_SERIES to 12), catalog.episodeTotals(listOf(TEST_SERIES)))
    }

    @Test
    fun changesOnlyTheTestSeries() = runBlocking {
        assumeTrue(userList.entry(TEST_SERIES) == null)
        try {
            assertEquals(ListStatus.PLANNED, userList.add(TEST_SERIES, ListStatus.PLANNED).status)
            val changed = userList.change(TEST_SERIES, score = 7, comment = "test")
            assertEquals(7, changed.score)
            assertEquals("test", changed.comment)
            assertNull(userList.change(TEST_SERIES, score = 0, comment = "").comment)
            val translation = catalog.episode(TEST_EPISODE).translations.first { it.type == "subRu" }
            val mark = apiCall { api.markWatched(translation.id, account.token()) }
            assertEquals(TEST_EPISODE, mark.episodeId)
            assertEquals(1, checkNotNull(userList.entry(TEST_SERIES)).episodes)
        } finally {
            if (userList.entry(TEST_SERIES) != null) userList.remove(TEST_SERIES)
        }
        assertNull(userList.entry(TEST_SERIES))
        assertNotNull(account.user())
    }
}
