package io.github.m201200.anime365.core

import io.github.m201200.anime365.core.api.Genre
import io.github.m201200.anime365.core.api.ListStatus
import io.github.m201200.anime365.core.api.Series
import io.github.m201200.anime365.core.api.apiJson
import io.github.m201200.anime365.core.api.genres
import java.time.LocalDate
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException

private const val FIRST_CATALOG_YEAR = 1958
private const val LOWEST_RATING = 1.0
private const val RATING_ROUNDING = 0.045

private val statusesByNumber =
    listOf(ListStatus.PLANNED, ListStatus.WATCHING, ListStatus.COMPLETED, ListStatus.ON_HOLD, ListStatus.DROPPED)

enum class SeriesType(val value: String) {
    TV("tv"),
    MOVIE("movie"),
    OVA("ova"),
    ONA("ona"),
    SPECIAL("special"),
    TV_SPECIAL("tv_special"),
    MUSIC("music"),
    PROMO("pv"),
    COMMERCIAL("cm"),
}

enum class Season(val value: String, val title: String) {
    WINTER("winter", "Зима"),
    SPRING("spring", "Весна"),
    SUMMER("summer", "Лето"),
    AUTUMN("autumn", "Осень"),
}

@Serializable
data class CatalogFilters(
    val genres: Set<Genre> = emptySet(),
    val excludedGenres: Set<Genre> = emptySet(),
    val types: Set<SeriesType> = emptySet(),
    val excludedTypes: Set<SeriesType> = emptySet(),
    val seasons: Set<Season> = emptySet(),
    val firstYear: Int? = null,
    val lastYear: Int? = null,
    val minRating: Double? = null,
    val maxRating: Double? = null,
    val statuses: Set<ListStatus> = emptySet(),
    val isAiring: Boolean = false,
    val isAvailable: Boolean = false,
) {
    fun toJson(): String = apiJson.encodeToString(this)

    fun includeGenre(genre: Genre): CatalogFilters = copy(
        genres = if (genre in genres) genres - genre else genres + genre,
        excludedGenres = excludedGenres - genre,
    )

    fun excludeGenre(genre: Genre): CatalogFilters = copy(
        genres = genres - genre,
        excludedGenres = if (genre in excludedGenres) excludedGenres - genre else excludedGenres + genre,
    )

    fun includeType(type: SeriesType): CatalogFilters =
        copy(types = if (type in types) types - type else types + type, excludedTypes = excludedTypes - type)

    fun excludeType(type: SeriesType): CatalogFilters = copy(
        types = types - type,
        excludedTypes = if (type in excludedTypes) excludedTypes - type else excludedTypes + type,
    )

    fun withOrderedRatings(): CatalogFilters =
        if (minRating != null && maxRating != null && minRating > maxRating) {
            copy(minRating = maxRating, maxRating = minRating)
        } else {
            this
        }

    fun matches(series: Series, status: ListStatus?): Boolean {
        val genreIds = series.genres.map { it.id }
        return genres.all { it.id in genreIds } &&
            excludedGenres.none { it.id in genreIds } &&
            (types.isEmpty() || types.any { it.value == series.type }) &&
            excludedTypes.none { it.value == series.type } &&
            matchesDate(series) &&
            matchesRating(series.myAnimeListScore) &&
            (statuses.isEmpty() || status in statuses) &&
            (!isAiring || series.isAiring == 1) &&
            (!isAvailable || series.isActive == 1)
    }

    private fun matchesDate(series: Series): Boolean {
        if (seasons.isEmpty() && firstYear == null && lastYear == null) return true
        val year = if (seasons.isEmpty()) series.year else series.season.substringAfter(" ").toIntOrNull() ?: 0
        return year in (firstYear ?: FIRST_CATALOG_YEAR)..(lastYear ?: Int.MAX_VALUE) &&
            (seasons.isEmpty() || seasons.any { it.title == series.season.substringBefore(" ") })
    }

    private fun matchesRating(score: Double): Boolean {
        if (minRating == null && maxRating == null) return true
        return score >= (minRating ?: LOWEST_RATING) && (maxRating == null || score < maxRating + RATING_ROUNDING)
    }

    internal fun chips(newestYear: Int): String? = buildList {
        if (genres.isNotEmpty()) {
            add("genre@=${genres.joinToString(",") { "${it.id}" }}")
            add("genre_op=and")
        }
        if (excludedGenres.isNotEmpty()) add("genre!=${excludedGenres.joinToString(",") { "${it.id}" }}")
        if (types.isNotEmpty()) add("type=${types.joinToString(",") { it.value }}")
        if (excludedTypes.isNotEmpty()) add("type!=${excludedTypes.joinToString(",") { it.value }}")
        val years = (firstYear ?: FIRST_CATALOG_YEAR)..(lastYear ?: newestYear)
        if (seasons.isNotEmpty()) {
            add("yearseason=${years.flatMap { year -> seasons.map { "${it.value}_$year" } }.joinToString(",")}")
        } else if (firstYear != null || lastYear != null) {
            add("yearseason=${years.first}-${years.last}")
        }
        if (minRating != null || maxRating != null) {
            val maxWithHundredths = maxRating?.let { "${it}4" }.orEmpty()
            add("rating=${minRating ?: LOWEST_RATING}-$maxWithHundredths")
        }
        if (statuses.isNotEmpty()) add("status=${statuses.joinToString(",") { "${statusesByNumber.indexOf(it)}" }}")
        if (isAiring) add("isAiring=1")
        if (isAvailable) add("isActive=1")
    }.joinToString(";").ifEmpty { null }

    companion object {
        fun fromJson(json: String): CatalogFilters? = try {
            apiJson.decodeFromString(json)
        } catch (_: SerializationException) {
            null
        }
    }
}

fun genreFilters(id: Int, siteTitle: String): CatalogFilters =
    CatalogFilters(genres = setOf(genres.find { it.id == id } ?: Genre(id, siteTitle)))

fun seasonFilters(title: String): CatalogFilters? {
    val season = Season.entries.find { it.title == title.substringBefore(" ") } ?: return null
    val year = title.substringAfter(" ").toIntOrNull() ?: return null
    return CatalogFilters(seasons = setOf(season), firstYear = year, lastYear = year)
}

fun catalogYears(): IntRange = FIRST_CATALOG_YEAR..LocalDate.now().year + 1
