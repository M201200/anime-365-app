package io.github.m201200.anime365.catalog

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.m201200.anime365.components.MainButton
import io.github.m201200.anime365.components.PlainButton
import io.github.m201200.anime365.core.CatalogFilters
import io.github.m201200.anime365.core.Season
import io.github.m201200.anime365.core.catalogYears
import io.github.m201200.anime365.list.statusTabs
import io.github.m201200.anime365.shared.R
import io.github.m201200.anime365.shared.catalog.genreTitle
import io.github.m201200.anime365.shared.statusText
import io.github.m201200.anime365.shared.typeText
import kotlinx.coroutines.launch

private val minRatings = 5..9

private enum class FilterPage { ALL, GENRES, TYPES }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun FilterSheet(
    initial: CatalogFilters,
    isSignedIn: Boolean,
    onApply: (CatalogFilters) -> Unit,
    onDismiss: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    val sheet = rememberBottomSheetState(SheetValue.Hidden, setOf(SheetValue.Hidden, SheetValue.Expanded))
    val apply: (CatalogFilters) -> Unit = { filters ->
        onApply(filters)
        scope.launch { sheet.hide() }.invokeOnCompletion { onDismiss() }
    }
    ModalBottomSheet(onDismiss, sheetState = sheet) { FilterPicker(initial, isSignedIn, apply) }
}

@Composable
internal fun FilterPicker(initial: CatalogFilters, isSignedIn: Boolean, onApply: (CatalogFilters) -> Unit) {
    var draft by remember { mutableStateOf(initial) }
    var page by remember { mutableStateOf(FilterPage.ALL) }
    val back = { page = FilterPage.ALL }
    BackHandler(page != FilterPage.ALL, back)
    Column(Modifier.padding(horizontal = 16.dp).imePadding()) {
        when (page) {
            FilterPage.ALL -> Column(
                Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                FilterSections(draft, isSignedIn, { draft = it }, { page = it })
            }

            FilterPage.GENRES -> GenreList(draft, { draft = it }, back, Modifier.weight(1f))

            FilterPage.TYPES -> TypeList(draft, { draft = it }, back, Modifier.weight(1f, fill = false))
        }
        Row(
            Modifier.fillMaxWidth().padding(vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (page == FilterPage.ALL) {
                PlainButton({ onApply(CatalogFilters()) }, Modifier.weight(1f)) {
                    Text(stringResource(R.string.filter_reset))
                }
                MainButton({ onApply(draft.withOrderedRatings()) }, Modifier.weight(1f)) {
                    Text(stringResource(R.string.filter_apply))
                }
            } else {
                MainButton(back, Modifier.weight(1f)) { Text(stringResource(R.string.filter_done)) }
            }
        }
    }
}

@Composable
private fun FilterSections(
    filters: CatalogFilters,
    isSignedIn: Boolean,
    onChange: (CatalogFilters) -> Unit,
    onOpen: (FilterPage) -> Unit,
) {
    Column {
        PageRow(
            title = stringResource(R.string.filter_genres),
            included = filters.genres.map(::genreTitle),
            excluded = filters.excludedGenres.map(::genreTitle),
            emptyText = stringResource(R.string.filter_genres_any),
            onClick = { onOpen(FilterPage.GENRES) },
        )
        PageRow(
            title = stringResource(R.string.filter_type),
            included = filters.types.map { stringResource(typeText(it)) },
            excluded = filters.excludedTypes.map { stringResource(typeText(it)) },
            emptyText = stringResource(R.string.filter_type_any),
            onClick = { onOpen(FilterPage.TYPES) },
        )
    }
    ChipSection(stringResource(R.string.filter_season)) {
        Season.entries.forEach { season ->
            val isSelected = season in filters.seasons
            val changed = if (isSelected) filters.seasons - season else filters.seasons + season
            FilterChip(
                selected = isSelected,
                onClick = { onChange(filters.copy(seasons = changed)) },
                label = { Text(season.title) },
            )
        }
    }
    ChipSection(stringResource(R.string.filter_year)) {
        YearMenu(filters.firstYear, R.string.filter_year_from, R.string.filter_year_from_any) { year ->
            onChange(filters.copy(firstYear = year, lastYear = filters.lastYear?.coerceAtLeast(year ?: 0)))
        }
        YearMenu(filters.lastYear, R.string.filter_year_to, R.string.filter_year_to_any) { year ->
            onChange(
                filters.copy(firstYear = filters.firstYear?.coerceAtMost(year ?: Int.MAX_VALUE), lastYear = year),
            )
        }
    }
    Column {
        ChipSection(stringResource(R.string.filter_rating)) {
            minRatings.forEach { rating ->
                val isSelected = rating.toDouble() == filters.minRating
                FilterChip(
                    selected = isSelected,
                    onClick = { onChange(filters.copy(minRating = if (isSelected) null else rating.toDouble())) },
                    label = { Text(stringResource(R.string.filter_rating_from, rating)) },
                )
            }
        }
        RatingFields(filters, onChange)
    }
    if (isSignedIn) {
        ChipSection(stringResource(R.string.filter_list)) {
            statusTabs.forEach { status ->
                val isSelected = status in filters.statuses
                val changed = if (isSelected) filters.statuses - status else filters.statuses + status
                FilterChip(
                    selected = isSelected,
                    onClick = { onChange(filters.copy(statuses = changed)) },
                    label = { Text(stringResource(statusText(status))) },
                )
            }
        }
    }
    Column {
        SwitchRow(stringResource(R.string.filter_airing), filters.isAiring) {
            onChange(filters.copy(isAiring = it))
        }
        SwitchRow(stringResource(R.string.filter_available), filters.isAvailable) {
            onChange(filters.copy(isAvailable = it))
        }
    }
}

@Composable
private fun PageRow(
    title: String,
    included: List<String>,
    excluded: List<String>,
    emptyText: String,
    onClick: () -> Unit,
) {
    val summary = included + excluded.map { stringResource(R.string.filter_excluded, it) }
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(
                summary.joinToString(", ").ifEmpty { emptyText },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null)
    }
}

@Composable
private fun ChipSection(title: String, chips: @Composable () -> Unit) {
    Column {
        Text(title, style = MaterialTheme.typography.titleMedium)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) { chips() }
    }
}

@Composable
private fun YearMenu(selected: Int?, selectedText: Int, anyText: Int, onSelect: (Int?) -> Unit) {
    var isOpen by remember { mutableStateOf(false) }
    val select: (Int?) -> Unit = {
        isOpen = false
        onSelect(it)
    }
    Box {
        FilterChip(
            selected = selected != null,
            onClick = { isOpen = true },
            label = { Text(if (selected == null) stringResource(anyText) else stringResource(selectedText, selected)) },
            trailingIcon = {
                Icon(Icons.Default.ArrowDropDown, contentDescription = null, Modifier.size(FilterChipDefaults.IconSize))
            },
        )
        DropdownMenu(
            isOpen,
            { isOpen = false },
            Modifier.heightIn(max = 264.dp),
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        ) {
            DropdownMenuItem({ Text(stringResource(R.string.filter_year_any)) }, { select(null) })
            catalogYears().reversed().forEach { year -> DropdownMenuItem({ Text("$year") }, { select(year) }) }
        }
    }
}

@Composable
private fun SwitchRow(title: String, isOn: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().toggleable(isOn, role = Role.Switch, onValueChange = onChange).padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(title, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
        Switch(isOn, onCheckedChange = null)
    }
}
