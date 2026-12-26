package io.github.m201200.anime365.core

import io.github.m201200.anime365.core.api.Genre
import io.github.m201200.anime365.core.api.ListStatus
import io.github.m201200.anime365.core.api.Series
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CatalogFiltersTest {
    private val series = Series(
        1,
        myAnimeListScore = 7.5,
        season = "Зима 2025",
        year = 2024,
        type = "tv",
        isAiring = 1,
        isActive = 1,
        genres = listOf(Genre(1, "a"), Genre(2, "b")),
    )

    private fun genres(vararg ids: Int) = ids.map { Genre(it, "") }.toSet()

    private fun assertMatches(filters: CatalogFilters) = assertTrue(filters.matches(series, ListStatus.WATCHING))

    private fun assertHidden(filters: CatalogFilters) = assertFalse(filters.matches(series, ListStatus.WATCHING))

    @Test
    fun emptyFiltersAskForEverything() {
        assertNull(CatalogFilters().chips(2027))
        assertMatches(CatalogFilters())
    }

    @Test
    fun seasonTitleBecomesFilters() {
        val filters = CatalogFilters(seasons = setOf(Season.AUTUMN), firstYear = 2026, lastYear = 2026)
        assertEquals(filters, seasonFilters("Осень 2026"))
        assertNull(seasonFilters("2026"))
        assertNull(seasonFilters(""))
    }

    @Test
    fun openedGenreKeepsItsReadableTitle() {
        assertEquals("Драма", genreFilters(8, "").genres.single().title)
        val unknown = genreFilters(99999, "Новый жанр")
        assertEquals("Новый жанр", unknown.genres.single().title)
        assertEquals("genre@=99999;genre_op=and", unknown.chips(2027))
    }

    @Test
    fun everyFilterIsSent() {
        val filters = CatalogFilters(
            genres = genres(8, 35),
            excludedGenres = genres(1),
            types = setOf(SeriesType.TV, SeriesType.PROMO),
            excludedTypes = setOf(SeriesType.OVA),
            seasons = setOf(Season.WINTER, Season.AUTUMN),
            firstYear = 2025,
            lastYear = 2026,
            minRating = 7.0,
            maxRating = 8.5,
            statuses = setOf(ListStatus.PLANNED, ListStatus.DROPPED),
            isAiring = true,
            isAvailable = true,
        )
        val expected = listOf(
            "genre@=8,35",
            "genre_op=and",
            "genre!=1",
            "type=tv,pv",
            "type!=ova",
            "yearseason=winter_2025,autumn_2025,winter_2026,autumn_2026",
            "rating=7.0-8.54",
            "status=0,4",
            "isAiring=1",
            "isActive=1",
        )
        assertEquals(expected.joinToString(";"), filters.chips(2027))
    }

    @Test
    fun missingYearsAreFilledIn() {
        assertEquals("yearseason=2020-2027", CatalogFilters(firstYear = 2020).chips(2027))
        assertEquals("yearseason=1958-1990", CatalogFilters(lastYear = 1990).chips(2027))
        val everySummer = checkNotNull(CatalogFilters(seasons = setOf(Season.SUMMER)).chips(2027))
        assertTrue(everySummer.startsWith("yearseason=summer_1958,summer_1959,"))
        assertTrue(everySummer.endsWith(",summer_2027"))
    }

    @Test
    fun genresAndTypesAreCheckedLocally() {
        assertMatches(CatalogFilters(genres = genres(1, 2)))
        assertHidden(CatalogFilters(genres = genres(1, 3)))
        assertHidden(CatalogFilters(excludedGenres = genres(2)))
        assertMatches(CatalogFilters(types = setOf(SeriesType.TV, SeriesType.OVA)))
        assertHidden(CatalogFilters(types = setOf(SeriesType.OVA)))
        assertHidden(CatalogFilters(excludedTypes = setOf(SeriesType.TV)))
    }

    @Test
    fun winterBelongsToTheYearInItsName() {
        assertMatches(CatalogFilters(firstYear = 2024, lastYear = 2024))
        assertHidden(CatalogFilters(firstYear = 2025))
        assertMatches(CatalogFilters(seasons = setOf(Season.WINTER), firstYear = 2025))
        assertHidden(CatalogFilters(seasons = setOf(Season.WINTER), lastYear = 2024))
        assertHidden(CatalogFilters(seasons = setOf(Season.AUTUMN)))
    }

    @Test
    fun otherFiltersAreCheckedLocally() {
        assertMatches(CatalogFilters(isAiring = true, isAvailable = true))
        assertFalse(CatalogFilters(isAiring = true).matches(Series(1), null))
        assertFalse(CatalogFilters(isAvailable = true).matches(Series(1), null))
        assertMatches(CatalogFilters(statuses = setOf(ListStatus.WATCHING)))
        assertHidden(CatalogFilters(statuses = setOf(ListStatus.PLANNED)))
        assertFalse(CatalogFilters(statuses = setOf(ListStatus.PLANNED)).matches(series, null))
    }

    @Test
    fun ratingRangeCoversEverythingShownAsItsMaximum() {
        assertEquals("rating=7.5-", CatalogFilters(minRating = 7.5).chips(2027))
        assertEquals("rating=1.0-8.04", CatalogFilters(maxRating = 8.0).chips(2027))
        assertMatches(CatalogFilters(minRating = 7.5, maxRating = 7.5))
        assertHidden(CatalogFilters(minRating = 7.6))
        assertHidden(CatalogFilters(maxRating = 7.4))
        val upToEight = CatalogFilters(maxRating = 8.0)
        assertTrue(upToEight.matches(Series(1, myAnimeListScore = 8.04), null))
        assertFalse(upToEight.matches(Series(1, myAnimeListScore = 8.05), null))
        assertFalse(upToEight.matches(Series(1), null))
    }

    @Test
    fun reversedRatingsAreSwapped() {
        val range = CatalogFilters(minRating = 7.0, maxRating = 9.0)
        assertEquals(range, CatalogFilters(minRating = 9.0, maxRating = 7.0).withOrderedRatings())
        assertEquals(range, range.withOrderedRatings())
        assertEquals(CatalogFilters(minRating = 9.0), CatalogFilters(minRating = 9.0).withOrderedRatings())
    }

    @Test
    fun includingAndExcludingReplaceEachOther() {
        val included = CatalogFilters(genres = genres(1), types = setOf(SeriesType.TV))
        val excluded = CatalogFilters(excludedGenres = genres(1), excludedTypes = setOf(SeriesType.TV))
        assertEquals(included, CatalogFilters().includeGenre(Genre(1, "")).includeType(SeriesType.TV))
        assertEquals(excluded, included.excludeGenre(Genre(1, "")).excludeType(SeriesType.TV))
        assertEquals(included, excluded.includeGenre(Genre(1, "")).includeType(SeriesType.TV))
    }

    @Test
    fun secondTapClears() {
        val included = CatalogFilters(genres = genres(1), types = setOf(SeriesType.TV))
        val excluded = CatalogFilters(excludedGenres = genres(1), excludedTypes = setOf(SeriesType.TV))
        assertEquals(CatalogFilters(), included.includeGenre(Genre(1, "")).includeType(SeriesType.TV))
        assertEquals(CatalogFilters(), excluded.excludeGenre(Genre(1, "")).excludeType(SeriesType.TV))
    }

    @Test
    fun filtersSurviveSaving() {
        val filters = CatalogFilters(
            genres = genres(1),
            excludedTypes = setOf(SeriesType.OVA),
            seasons = setOf(Season.WINTER),
            minRating = 7.5,
            statuses = setOf(ListStatus.ON_HOLD),
            isAiring = true,
        )
        assertEquals(filters, CatalogFilters.fromJson(filters.toJson()))
        assertNull(CatalogFilters.fromJson("{"))
    }
}
