package io.github.m201200.anime365.core

import io.github.m201200.anime365.core.api.ListStatus
import io.github.m201200.anime365.core.api.genres
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class CatalogTest {
    @get:Rule
    val test = TestServer()

    private val catalog by lazy { Catalog(test.api, test.account) }

    @Test
    fun searchEncodesCyrillic() = runBlocking {
        test.reply("""{"data":[{"id":1,"title":"Фрирен","unknown":{"a":1}}]}""")
        val series = catalog.search("Фрирен & Ко", offset = 50)
        val url = test.request().url
        assertEquals("Фрирен & Ко", url.queryParameter("query"))
        assertEquals("50", url.queryParameter("offset"))
        assertNull(url.queryParameter("access_token"))
        assertEquals("Фрирен", series.single().title)
        assertTrue(series.single().genres.isEmpty())
    }

    @Test
    fun tokenIsSentOnlyWithTheListFilter() = runBlocking {
        test.tokens.write(TEST_TOKEN)
        repeat(2) { test.reply("""{"data":[]}""") }
        catalog.filtered(CatalogFilters(genres = setOf(8, 35)), offset = 50)
        val byGenre = test.request().url
        assertEquals("genre@=8,35;genre_op=and", byGenre.queryParameter("chips"))
        assertEquals("50", byGenre.queryParameter("offset"))
        assertNull(byGenre.queryParameter("access_token"))
        catalog.filtered(CatalogFilters(statuses = setOf(ListStatus.WATCHING)))
        val byStatus = test.request().url
        assertEquals("status=1", byStatus.queryParameter("chips"))
        assertEquals(TEST_TOKEN, byStatus.queryParameter("access_token"))
    }

    @Test
    fun newOngoingMatchesTheSiteRating() = runBlocking {
        test.reply("""{"data":[]}""")
        catalog.newOngoing(currentYear = 2026)
        assertEquals(
            "isAiring=1;isActive=1;type=tv,ona;genre!=15;yearseason=2025-2026",
            test.request().url.queryParameter("chips"),
        )
    }

    @Test
    fun episodeTotalsAreAskedInOneRequest() = runBlocking {
        test.reply("""{"data":[{"id":1,"numberOfEpisodes":12},{"id":2}]}""")
        assertEquals(mapOf(1 to 12, 2 to 0), catalog.episodeTotals(listOf(1, 2, 3)))
        val url = test.request().url
        assertEquals(listOf("1", "2", "3"), url.queryParameterValues("id[]"))
        assertEquals("3", url.queryParameter("limit"))
    }

    @Test
    fun parsesSeries() = runBlocking {
        test.replyFile("series")
        val series = catalog.series(43686)
        assertEquals("/api/series/43686", test.request().url.encodedPath)
        assertEquals("Во всеоружии: Сила артефактов", series.titles["ru"])
        assertEquals(listOf(1, 10, 79), series.genres.map { it.id })
        assertEquals(2, series.episodes.size)
        assertEquals(385481, series.episodes.first().id)
        assertTrue(series.descriptions.isNotEmpty())
    }

    @Test
    fun parsesEpisodeWithTranslations() = runBlocking {
        test.replyFile("episode")
        val episode = catalog.episode(385481)
        assertEquals(43686, episode.seriesId)
        val translation = episode.translations.first()
        assertEquals("subRu", translation.type)
        assertEquals("Crunchyroll", translation.authorsSummary)
        assertEquals(1080, translation.height)
    }

    @Test
    fun parsesOngoingFeed() = runBlocking {
        test.replyFile("recent")
        val translation = catalog.recentTranslations().single()
        assertEquals("recent", test.request().url.queryParameter("feed"))
        assertTrue(checkNotNull(translation.series).title.isNotEmpty())
        assertEquals(translation.episodeId, checkNotNull(translation.episode).id)
    }

    @Test
    fun videoIsOrderedAndSubtitleLinkIsAbsolute() = runBlocking {
        test.tokens.write(TEST_TOKEN)
        test.replyFile("embed")
        val video = catalog.video(6163888)
        assertEquals(TEST_TOKEN, test.request().url.queryParameter("access_token"))
        assertEquals(listOf(1080, 720, 480), video.qualities.map { it.height })
        assertEquals(2, video.qualities.first().urls.size)
        assertEquals("https://smotret-anime.com/episodeTranslations/6163888.ass?sign=example", video.assUrl)
        assertEquals("https://smotret-anime.com/translations/vtt/6163888", video.vttUrl)
    }

    @Test
    fun voicedVideoHasNoSubtitles() = runBlocking {
        test.tokens.write(TEST_TOKEN)
        test.replyFile("embed_voice")
        val video = catalog.video(1)
        assertNull(video.assUrl)
        assertNull(video.vttUrl)
    }

    @Test
    fun genreListMatchesSite() {
        assertEquals(genres.size, genres.map { it.id }.toSet().size)
        assertEquals("Экшен", genres.single { it.id == 1 }.title)
        assertEquals("Исекай", genres.single { it.id == 62 }.title)
    }
}
