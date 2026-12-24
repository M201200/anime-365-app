package io.github.m201200.anime365.catalog

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.InputChip
import androidx.compose.material3.InputChipDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.m201200.anime365.components.ViewToggle
import io.github.m201200.anime365.core.CatalogFilters
import io.github.m201200.anime365.core.api.genres
import io.github.m201200.anime365.shared.R
import io.github.m201200.anime365.shared.statusText
import io.github.m201200.anime365.shared.typeText

private data class ActiveFilter(val title: String, val filtersWithoutIt: CatalogFilters)

@Composable
internal fun FilterRow(
    filters: CatalogFilters,
    isCards: Boolean,
    onOpen: () -> Unit,
    onFilter: (CatalogFilters) -> Unit,
    onToggleView: () -> Unit,
) {
    val active = activeFilters(filters)
    Row(
        Modifier.fillMaxWidth().padding(start = 16.dp, end = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        FilterChip(
            selected = active.isNotEmpty(),
            onClick = onOpen,
            label = {
                Text(
                    if (active.isEmpty()) {
                        stringResource(R.string.filters)
                    } else {
                        stringResource(R.string.filters_count, active.size)
                    },
                )
            },
        )
        LazyRow(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(active) { filter ->
                InputChip(
                    selected = false,
                    onClick = { onFilter(filter.filtersWithoutIt) },
                    label = { Text(filter.title) },
                    trailingIcon = {
                        Icon(
                            Icons.Default.Close,
                            stringResource(R.string.filter_remove),
                            Modifier.size(InputChipDefaults.IconSize),
                        )
                    },
                )
            }
        }
        ViewToggle(isCards, onToggleView)
    }
}

@Composable
private fun activeFilters(filters: CatalogFilters): List<ActiveFilter> = buildList {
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

internal fun ratingNumber(rating: Double): String = "$rating".removeSuffix(".0")

internal fun genreTitle(id: Int): String = genres.first { it.id == id }.title
