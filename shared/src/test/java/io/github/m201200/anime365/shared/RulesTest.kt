package io.github.m201200.anime365.shared

import io.github.m201200.anime365.core.api.Episode
import io.github.m201200.anime365.core.api.Genre
import io.github.m201200.anime365.core.api.ListEntry
import io.github.m201200.anime365.core.api.ListSeries
import io.github.m201200.anime365.core.api.Series
import io.github.m201200.anime365.core.api.Translation
import io.github.m201200.anime365.core.api.User
import io.github.m201200.anime365.shared.episode.EpisodePage
import io.github.m201200.anime365.shared.search.withGenres
import io.github.m201200.anime365.shared.series.isWatched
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
    fun localGenreFilterNeedsEveryGenre() {
        val both = Series(1, genres = listOf(Genre(1, "a"), Genre(2, "b")))
        val one = Series(2, genres = listOf(Genre(1, "a")))
        assertEquals(listOf(both), listOf(both, one).withGenres(setOf(1, 2)))
    }
}
