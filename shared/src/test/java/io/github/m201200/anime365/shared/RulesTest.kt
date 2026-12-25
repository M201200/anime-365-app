package io.github.m201200.anime365.shared

import io.github.m201200.anime365.core.api.Episode
import io.github.m201200.anime365.core.api.Link
import io.github.m201200.anime365.core.api.ListEntry
import io.github.m201200.anime365.core.api.ListSeries
import io.github.m201200.anime365.core.api.Series
import io.github.m201200.anime365.core.api.Translation
import io.github.m201200.anime365.core.api.User
import io.github.m201200.anime365.core.api.VideoQuality
import io.github.m201200.anime365.core.api.genres
import io.github.m201200.anime365.shared.episode.EpisodePage
import io.github.m201200.anime365.shared.episode.preferredQuality
import io.github.m201200.anime365.shared.episode.preferredTranslation
import io.github.m201200.anime365.shared.episode.preferredType
import io.github.m201200.anime365.shared.home.newEpisodes
import io.github.m201200.anime365.shared.list.sortedByTitle
import io.github.m201200.anime365.shared.series.isWatched
import io.github.m201200.anime365.shared.series.nextEpisode
import java.time.LocalDate
import java.time.Period
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RulesTest {
    private fun episode(id: Int, number: Double = id.toDouble(), type: String = "tv", active: Int = 1) =
        Episode(id, episodeInt = number, episodeType = type, isActive = active)

    @Test
    fun titlePrefersRussian() {
        assertEquals("Имя", Series(1, title = "Имя / Name", titles = mapOf("ru" to "Имя")).displayTitle)
        assertEquals("Name", Series(1, title = "Name", titleLines = listOf("Name")).displayTitle)
        assertEquals("Имя", ListSeries(1, "Имя / Name").displayTitle)
    }

    @Test
    fun originalTitleMayBeMissing() {
        assertEquals("Name", Series(1, titles = mapOf("romaji" to "Name")).originalTitle)
        assertEquals("", Series(1).originalTitle)
        assertEquals("Name", ListSeries(1, "Имя / Name").originalTitle)
        assertEquals("", ListSeries(1, "Name").originalTitle)
    }

    @Test
    fun uploadDateAndTimeAreReadable() {
        val episode = Episode(1, firstUploadedDateTime = "2026-12-24 11:18:16")
        assertEquals("24.12.2026", episode.uploadDate)
        assertEquals("11:18", episode.uploadTime)
        assertEquals("", Episode(1).uploadDate)
        assertEquals("", Episode(1).uploadTime)
    }

    @Test
    fun listIsSortedByRussianAlphabet() {
        val titles = listOf("Яблоко", "Name", "ёжик", "Жук", "Ель", "арка")
        val entries = titles.mapIndexed { id, title -> ListEntry(id, id, series = ListSeries(id, title)) }
        assertEquals(
            listOf("арка", "ёжик", "Ель", "Жук", "Яблоко"),
            sortedByTitle(entries).map { it.series.title } - "Name",
        )
    }

    @Test
    fun newEpisodesSkipOldOnesWithFreshTranslations() {
        fun translation(id: Int, episodeId: Int, active: String, uploaded: String) = Translation(
            id,
            episodeId = episodeId,
            activeDateTime = "2026-12-$active:00",
            episode = Episode(episodeId, firstUploadedDateTime = "2026-12-$uploaded:00"),
        )
        val feed = listOf(
            translation(1, episodeId = 10, active = "24 13:00", uploaded = "01 20:00"),
            translation(2, episodeId = 20, active = "24 12:00", uploaded = "23 09:00"),
            translation(3, episodeId = 30, active = "24 11:00", uploaded = "24 11:00"),
            translation(4, episodeId = 20, active = "23 09:00", uploaded = "23 09:00"),
        )
        assertEquals(listOf(30, 20), newEpisodes(feed).map { it.episodeId })
        assertTrue(newEpisodes(emptyList()).isEmpty())
    }

    @Test
    fun unknownRatingIsHidden() {
        assertNull(Series(1).rating)
        assertEquals("7.8", Series(1, myAnimeListScore = 7.83).rating)
    }

    @Test
    fun premiumDateIsReadable() {
        assertEquals("05.01.2027", User(premiumUntil = "2027-01-05 10:00:00").premiumEndDate)
        assertEquals("", User().premiumEndDate)
    }

    @Test
    fun premiumTimeLeftIsCounted() {
        val today = LocalDate.of(2026, 12, 24)
        assertEquals(Period.of(3, 2, 6), User(premiumUntil = "2030-03-02 12:15:00").premiumLeft(today))
        assertNull(User(premiumUntil = "").premiumLeft(today))
        assertNull(User().premiumLeft(today))
    }

    @Test
    fun watchedMarksFollowListProgress() {
        val series = Series(1, type = "tv")
        val entry = ListEntry(1, 1, episodes = 2, series = ListSeries(1))
        assertTrue(isWatched(episode(2), series, entry))
        assertFalse(isWatched(episode(3), series, entry))
        assertFalse(isWatched(episode(1, type = "preview"), series, entry))
        assertFalse(isWatched(episode(1), series, null))
    }

    @Test
    fun watchingContinuesFromFirstUnwatchedEpisode() {
        val episodes = listOf(
            episode(9, number = 1.0, type = "preview"),
            episode(3),
            episode(2, active = 0),
            episode(1),
            episode(8, number = 0.0),
        )
        val series = Series(1, type = "tv", episodes = episodes)
        fun entry(watched: Int) = ListEntry(1, 1, episodes = watched, series = ListSeries(1))
        assertEquals(1, nextEpisode(series, null)?.id)
        assertEquals(1, nextEpisode(series, entry(0))?.id)
        assertEquals(3, nextEpisode(series, entry(1))?.id)
        assertNull(nextEpisode(series, entry(3)))
        assertNull(nextEpisode(Series(1), null))
    }

    @Test
    fun otherTitlesSkipShownAndServiceOnes() {
        val titles = mapOf("ru" to "Имя", "romaji" to "Namae", "en" to "Name", "ja" to "名前", "short" to "N")
        assertEquals(listOf("Name", "名前"), Series(1, titles = titles).otherTitles)
        assertTrue(Series(1, titles = mapOf("romaji" to "Name", "en" to "Name")).otherTitles.isEmpty())
    }

    @Test
    fun onlyWorkingLinksAreShown() {
        val links = listOf(Link("AniDb ", "https://example.com"), Link("a", ""), Link("", "https://example.com"))
        assertEquals(listOf(Link("AniDb", "https://example.com")), Series(1, links = links).webLinks)
        assertEquals(1, Series(1, links = links + links).webLinks.size)
    }

    @Test
    fun linksToTheSamePageAreShownOnce() {
        val page = Link("AniList", "https://example.com/anime/15")
        val otherPages = listOf(
            Link("AniList", "https://example.com/anime/154"),
            Link("Blog", "https://example.com/anime/15/blog"),
        )
        val repeated = Link("anilist", "https://example.com/anime/15/Name")
        assertEquals(otherPages + page, Series(1, links = listOf(repeated) + otherPages + page).webLinks)
    }

    @Test
    fun pageOpensOnTheMainDomain() {
        val series = Series(1, url = "https://smotret-anime.co/catalog/name-1")
        assertEquals("https://smotret-anime.com/catalog/name-1", series.pageUrl)
        assertNull(Series(1).pageUrl)
    }

    @Test
    fun neighbouringEpisodesSkipInactive() {
        val series = Series(1, episodes = listOf(episode(1), episode(2, active = 0), episode(3), episode(4)))
        val page = EpisodePage(series, episode(3))
        assertEquals(1, page.previous?.id)
        assertEquals(4, page.next?.id)
        val first = EpisodePage(series, episode(1))
        assertNull(first.previous)
        val unknown = EpisodePage(series, episode(99))
        assertNull(unknown.previous)
        assertNull(unknown.next)
    }

    @Test
    fun translationsAreGroupedAndOrdered() {
        val translations = listOf(
            Translation(1, type = "raw", isActive = 1),
            Translation(2, type = "voiceRu", isActive = 1, priority = 1),
            Translation(3, type = "voiceRu", isActive = 1, priority = 5),
            Translation(4, type = "subRu", isActive = 1),
            Translation(5, type = "subRu", isActive = 0),
            Translation(6, type = "newType", isActive = 1),
        )
        val page = EpisodePage(Series(1), Episode(1, translations = translations))
        assertEquals(listOf("subRu", "voiceRu", "raw", "newType"), page.translations.keys.toList())
        assertEquals(listOf(3, 2), page.translations["voiceRu"]?.map { it.id })
        assertEquals(listOf(4), page.translations["subRu"]?.map { it.id })
    }

    @Test
    fun translationTypesFollowDefaultOrder() {
        val types = listOf("raw", "subUk", "subJa", "voiceEn", "subEn", "voiceRu", "subRu")
        val translations = types.mapIndexed { id, type -> Translation(id, type = type, isActive = 1) }
        val page = EpisodePage(Series(1), Episode(1, translations = translations))
        assertEquals(
            listOf("subRu", "voiceRu", "subEn", "voiceEn", "subJa", "raw", "subUk"),
            page.translations.keys.toList(),
        )
    }

    @Test
    fun translationTypeOfTheSeriesWins() {
        val available = linkedSetOf("subRu", "voiceRu", "raw")
        assertEquals("subRu", preferredType(available, seriesType = null, lastType = null))
        assertEquals("voiceRu", preferredType(available, seriesType = null, lastType = "voiceRu"))
        assertEquals("raw", preferredType(available, seriesType = "raw", lastType = "voiceRu"))
        assertEquals("voiceRu", preferredType(available, seriesType = "subJa", lastType = "voiceRu"))
        assertEquals("subRu", preferredType(available, seriesType = "subJa", lastType = "subEn"))
        assertNull(preferredType(emptySet(), seriesType = "raw", lastType = "raw"))
    }

    @Test
    fun chosenTeamIsKeptWhileItExists() {
        val teams = listOf("AniLiberty", "Dream Cast [A & B]", "", "Dream Cast (A & C)")
        val translations = teams.mapIndexed { id, team -> Translation(id, authorsSummary = team) }
        assertEquals(0, preferredTranslation(translations, team = null)?.id)
        assertEquals(3, preferredTranslation(translations, "Dream Cast (A & C)")?.id)
        assertEquals(1, preferredTranslation(translations, "Dream Cast (D)")?.id)
        assertEquals(2, preferredTranslation(translations, "")?.id)
        assertEquals(0, preferredTranslation(translations, "AniDUB")?.id)
        assertNull(preferredTranslation(emptyList(), "AniDUB"))
    }

    @Test
    fun blurayTranslationsAreMarkedOnce() {
        fun authors(
            name: String,
            quality: String,
        ) = Translation(1, authorsSummary = name, qualityType = quality).authors
        assertEquals("Crunchyroll (BD)", authors("Crunchyroll", "bd"))
        assertEquals("Crunchyroll (BD)", authors("Crunchyroll (BD)", "bd"))
        assertEquals("Crunchyroll", authors("Crunchyroll", "tv"))
        assertEquals("", authors("", "bd"))
    }

    @Test
    fun everyGenreHasItsOwnIcon() {
        val icons = genres.map { genreIcon(it.id) }.toSet()
        assertEquals(genres.size, icons.size)
        assertFalse(R.drawable.genre_other in icons)
    }

    @Test
    fun qualityFallsBackToTheNearestLowerOne() {
        val qualities = listOf(1080, 720, 480).map { VideoQuality(it, listOf("link")) }
        assertEquals(1080, preferredQuality(qualities, 2160)?.height)
        assertEquals(720, preferredQuality(qualities, 720)?.height)
        assertEquals(480, preferredQuality(qualities, 360)?.height)
        assertNull(preferredQuality(emptyList(), 1080))
    }

    @Test
    fun subtitleOffsetIsShownInSeconds() {
        assertEquals("0,0", offsetSeconds(0))
        assertEquals("+0,1", offsetSeconds(100))
        assertEquals("−12,3", offsetSeconds(-12_300))
    }

    @Test
    fun playbackTimeShowsHoursOnlyWhenNeeded() {
        assertEquals("0:00", playbackTime(0))
        assertEquals("23:40", playbackTime(1_420_999))
        assertEquals("1:02:03", playbackTime(3_723_000))
    }
}
