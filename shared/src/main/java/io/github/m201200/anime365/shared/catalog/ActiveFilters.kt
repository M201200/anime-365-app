package io.github.m201200.anime365.shared.catalog

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import io.github.m201200.anime365.core.CatalogFilters
import io.github.m201200.anime365.core.api.genres
import io.github.m201200.anime365.shared.R
import io.github.m201200.anime365.shared.statusText
import io.github.m201200.anime365.shared.typeText

data class ActiveFilter(val title: String, val filtersWithoutIt: CatalogFilters)

@Composable
fun activeFilters(filters: CatalogFilters): List<ActiveFilter> = buildList {
    with(filters) {
        genres.forEach { add(ActiveFilter(genreTitle(it), copy(genres = genres - it))) }
        excludedGenres.forEach {
            val title = stringResource(R.string.filter_excluded, genreTitle(it))
            add(ActiveFilter(title, copy(excludedGenres = excludedGenres - it)))
        }
        types.forEach { add(ActiveFilter(stringResource(typeText(it)), copy(types = types - it))) }
        excludedTypes.forEach {
            val title = stringResource(R.string.filter_excluded, stringResource(typeText(it)))
            add(ActiveFilter(title, copy(excludedTypes = excludedTypes - it)))
        }
        seasons.forEach { add(ActiveFilter(it.title, copy(seasons = seasons - it))) }
        yearsTitle(filters)?.let { add(ActiveFilter(it, copy(firstYear = null, lastYear = null))) }
        ratingsTitle(filters)?.let { add(ActiveFilter(it, copy(minRating = null, maxRating = null))) }
        statuses.forEach { add(ActiveFilter(stringResource(statusText(it)), copy(statuses = statuses - it))) }
        if (isAiring) add(ActiveFilter(stringResource(R.string.filter_airing), copy(isAiring = false)))
        if (isAvailable) add(ActiveFilter(stringResource(R.string.filter_available), copy(isAvailable = false)))
    }
}

@Composable
private fun yearsTitle(filters: CatalogFilters): String? {
    val first = filters.firstYear
    val last = filters.lastYear
    return when {
        first != null && last != null -> if (first == last) "$first" else "$first–$last"
        first != null -> stringResource(R.string.filter_year_from, first)
        last != null -> stringResource(R.string.filter_year_to, last)
        else -> null
    }
}

@Composable
private fun ratingsTitle(filters: CatalogFilters): String? {
    val min = filters.minRating?.let(::ratingNumber)
    val max = filters.maxRating?.let(::ratingNumber)
    return when {
        min != null && max != null -> if (min == max) "★ $min" else "★ $min–$max"
        min != null -> "★ $min+"
        max != null -> stringResource(R.string.filter_rating_up_to, max)
        else -> null
    }
}

fun ratingNumber(rating: Double): String = "$rating".removeSuffix(".0")

fun genreTitle(id: Int): String = genres.first { it.id == id }.title
