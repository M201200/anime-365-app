package io.github.m201200.anime365.core

import io.github.m201200.anime365.core.api.ApiErrorKind
import io.github.m201200.anime365.core.api.ApiException
import io.github.m201200.anime365.core.api.Genre
import io.github.m201200.anime365.core.api.ListStatus
import io.github.m201200.anime365.core.api.genres
import java.io.File
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class CatalogTest {
    @get:Rule
    val test = TestServer()

    @get:Rule
    val folder = TemporaryFolder()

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
        catalog.filtered(CatalogFilters(genres = setOf(Genre(8, "Драма"), Genre(35, "Гарем"))), offset = 50)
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
    fun seriesTranslationsStopAtTheLastPage() = runBlocking {
        val fullPage = (1..1000).joinToString(",") { """{"id":$it,"episodeId":5,"type":"voiceRu"}""" }
        test.reply("""{"data":[$fullPage]}""")
        test.reply("""{"data":[{"id":1001,"episodeId":6,"type":"subRu"}]}""")
        val translations = catalog.seriesTranslations(14302)
        assertEquals(1001, translations.size)
        assertEquals(6, translations.last().episodeId)
        assertEquals("14302", test.request().url.queryParameter("seriesId"))
        assertEquals("1000", test.request().url.queryParameter("offset"))
        assertEquals(2, test.server.requestCount)
    }

    @Test
    fun genreListMatchesSite() {
        assertEquals(genres.size, genres.map { it.id }.toSet().size)
        assertEquals("Экшен", genres.single { it.id == 1 }.title)
        assertEquals("Исекай", genres.single { it.id == 62 }.title)
    }

    @Test
    fun subtitlesAreDownloadedOnceAndOldOnesRemoved() = runBlocking {
        val old = File(folder.root, "1.ass").apply { writeText("old") }
        old.setLastModified(System.currentTimeMillis() - TimeUnit.DAYS.toMillis(2))
        test.reply("[Script Info]")
        val url = test.server.url("/2.ass").toString()
        repeat(2) { assertEquals("[Script Info]", catalog.subtitles(url, folder.root, "2.ass").readText()) }
        assertEquals(1, test.server.requestCount)
        assertEquals(listOf("2.ass"), folder.root.list().orEmpty().toList())
    }

    @Test
    fun adjustedSubtitlesKeepTheirTextAndTheSourceFile() = runBlocking {
        val source = File(folder.root, "2.ass").apply { writeText("Dialogue: 0,0:00:01.00,0:00:02.00,Main,Привет") }
        val shifted = catalog.adjustedSubtitles(source, 300, 100)
        assertEquals("Dialogue: 0,0:00:01.30,0:00:02.30,Main,Привет", shifted.readText())
        assertEquals("Dialogue: 0,0:00:01.00,0:00:02.00,Main,Привет", source.readText())
        assertEquals(source, catalog.adjustedSubtitles(source, 0, 100))
    }

    @Test
    fun failedSubtitlesAreNotKept() = runBlocking {
        test.reply("", 404)
        val url = test.server.url("/2.ass").toString()
        val failure = runCatching { catalog.subtitles(url, folder.root, "2.ass") }.exceptionOrNull() as ApiException
        assertEquals(ApiErrorKind.NOT_FOUND, failure.kind)
        assertTrue(folder.root.list().orEmpty().isEmpty())
    }
}
