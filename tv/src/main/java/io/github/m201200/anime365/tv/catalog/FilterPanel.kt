package io.github.m201200.anime365.tv.catalog

import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Border
import androidx.tv.material3.Checkbox
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.Icon
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Surface
import androidx.tv.material3.Switch
import androidx.tv.material3.Text
import io.github.m201200.anime365.core.CatalogFilters
import io.github.m201200.anime365.core.Season
import io.github.m201200.anime365.core.SeriesType
import io.github.m201200.anime365.core.api.ListStatus
import io.github.m201200.anime365.core.api.genres
import io.github.m201200.anime365.core.catalogYears
import io.github.m201200.anime365.shared.R
import io.github.m201200.anime365.shared.catalog.ratingNumber
import io.github.m201200.anime365.shared.genreIcon
import io.github.m201200.anime365.shared.statusText
import io.github.m201200.anime365.shared.typeText
import io.github.m201200.anime365.tv.components.ChoiceRow
import io.github.m201200.anime365.tv.components.MainButton
import io.github.m201200.anime365.tv.components.PanelRow
import io.github.m201200.anime365.tv.components.PlainButton
import io.github.m201200.anime365.tv.components.SidePanel
import io.github.m201200.anime365.tv.components.focusBorderWidth

private const val ROWS_ABOVE_FOCUSED = 3
private val rowSpacing = 4.dp
private val ratings = (19 downTo 2).map { it / 2.0 }

private enum class FilterPage(@get:StringRes val title: Int, val needsAccount: Boolean = false) {
    GENRES(R.string.filter_genres),
    TYPES(R.string.filter_type),
    SEASONS(R.string.filter_season),
    FIRST_YEAR(R.string.filter_first_year),
    LAST_YEAR(R.string.filter_last_year),
    LOWEST_RATING(R.string.filter_lowest_rating),
    HIGHEST_RATING(R.string.filter_highest_rating),
    STATUSES(R.string.filter_list, needsAccount = true),
}

@Composable
internal fun FilterPanel(
    initial: CatalogFilters,
    isSignedIn: Boolean,
    onApply: (CatalogFilters) -> Unit,
    onClose: () -> Unit,
) {
    var draft by remember { mutableStateOf(initial) }
    var page by remember { mutableStateOf<FilterPage?>(null) }
    var lastPage by remember { mutableStateOf(FilterPage.GENRES) }
    val focus = remember(page) { FocusRequester() }

    fun apply(filters: CatalogFilters) {
        onApply(filters)
        onClose()
    }

    SidePanel(
        title = stringResource(page?.title ?: R.string.filters),
        onBack = { if (page == null) apply(draft.withOrderedRatings()) else page = null },
    ) {
        val openPage = page
        if (openPage == null) {
            AllFilters(
                filters = draft,
                isSignedIn = isSignedIn,
                focusedPage = lastPage,
                focus = focus,
                onChange = { draft = it },
                onOpen = {
                    lastPage = it
                    page = it
                },
                onApply = ::apply,
            )
        } else {
            FilterPageContent(openPage, draft, focus, onChange = { draft = it }, onClose = { page = null })
        }
        LaunchedEffect(focus) {
            withFrameNanos {}
            focus.requestFocus()
        }
    }
}

@Composable
private fun ColumnScope.AllFilters(
    filters: CatalogFilters,
    isSignedIn: Boolean,
    focusedPage: FilterPage,
    focus: FocusRequester,
    onChange: (CatalogFilters) -> Unit,
    onOpen: (FilterPage) -> Unit,
    onApply: (CatalogFilters) -> Unit,
) {
    val applyFocus = remember { FocusRequester() }
    Column(
        Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(bottom = 24.dp),
        Arrangement.spacedBy(rowSpacing),
    ) {
        FilterPage.entries.filter { isSignedIn || !it.needsAccount }.forEach { page ->
            PanelRow(
                text = stringResource(page.title),
                onClick = { onOpen(page) },
                modifier = if (page == focusedPage) Modifier.focusRequester(focus) else Modifier,
                details = chosenText(page, filters),
                trailing = { Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null) },
            )
        }
        PanelRow(
            text = stringResource(R.string.filter_airing),
            onClick = { onChange(filters.copy(isAiring = !filters.isAiring)) },
            trailing = { Switch(filters.isAiring, onCheckedChange = null) },
        )
        PanelRow(
            text = stringResource(R.string.filter_available),
            onClick = { onChange(filters.copy(isAvailable = !filters.isAvailable)) },
            modifier = Modifier.focusProperties { down = applyFocus },
            trailing = { Switch(filters.isAvailable, onCheckedChange = null) },
        )
        Row(Modifier.padding(start = 12.dp, top = 12.dp), Arrangement.spacedBy(16.dp)) {
            MainButton({ onApply(filters.withOrderedRatings()) }, Modifier.focusRequester(applyFocus)) {
                Text(stringResource(R.string.filter_apply))
            }
            PlainButton({ onApply(CatalogFilters()) }) { Text(stringResource(R.string.filter_reset)) }
        }
    }
}

@Composable
private fun chosenText(page: FilterPage, filters: CatalogFilters): String {
    val chosen = when (page) {
        FilterPage.GENRES ->
            filters.genres.map { it.title } +
                filters.excludedGenres.map { stringResource(R.string.filter_excluded, it.title) }

        FilterPage.TYPES ->
            filters.types.map { stringResource(typeText(it)) } +
                filters.excludedTypes.map { stringResource(R.string.filter_excluded, stringResource(typeText(it))) }

        FilterPage.SEASONS -> filters.seasons.map { it.title }

        FilterPage.FIRST_YEAR -> listOfNotNull(filters.firstYear?.toString())

        FilterPage.LAST_YEAR -> listOfNotNull(filters.lastYear?.toString())

        FilterPage.LOWEST_RATING -> listOfNotNull(filters.minRating?.let(::ratingNumber))

        FilterPage.HIGHEST_RATING -> listOfNotNull(filters.maxRating?.let(::ratingNumber))

        FilterPage.STATUSES -> filters.statuses.map { stringResource(statusText(it)) }
    }
    val emptyText = when (page) {
        FilterPage.GENRES -> R.string.filter_genres_any
        FilterPage.STATUSES -> R.string.filter_list_any
        else -> R.string.filter_type_any
    }
    return chosen.joinToString(", ").ifEmpty { stringResource(emptyText) }
}

@Composable
private fun ColumnScope.FilterPageContent(
    page: FilterPage,
    filters: CatalogFilters,
    focus: FocusRequester,
    onChange: (CatalogFilters) -> Unit,
    onClose: () -> Unit,
) {
    val choose = { changed: CatalogFilters ->
        onChange(changed)
        onClose()
    }
    val years = remember { listOf(null) + catalogYears().reversed() }
    val shownGenres = remember { (genres + filters.genres + filters.excludedGenres).distinct() }
    when (page) {
        FilterPage.GENRES -> OptionList(
            shownGenres,
            focus,
            isChosen = { it in filters.genres || it in filters.excludedGenres },
        ) { genre, modifier ->
            ExcludableRow(
                title = genre.title,
                isIncluded = genre in filters.genres,
                isExcluded = genre in filters.excludedGenres,
                onInclude = { onChange(filters.includeGenre(genre)) },
                onExclude = { onChange(filters.excludeGenre(genre)) },
                modifier = modifier,
                icon = genreIcon(genre.id),
            )
        }

        FilterPage.TYPES -> OptionList(
            SeriesType.entries,
            focus,
            isChosen = { it in filters.types || it in filters.excludedTypes },
        ) { type, modifier ->
            ExcludableRow(
                title = stringResource(typeText(type)),
                isIncluded = type in filters.types,
                isExcluded = type in filters.excludedTypes,
                onInclude = { onChange(filters.includeType(type)) },
                onExclude = { onChange(filters.excludeType(type)) },
                modifier = modifier,
            )
        }

        FilterPage.SEASONS -> OptionList(Season.entries, focus, { it in filters.seasons }) { season, modifier ->
            CheckRow(season.title, season in filters.seasons, modifier) { isChecked ->
                onChange(
                    filters.copy(
                        seasons = with(filters) {
                            if (isChecked) seasons + season else seasons - season
                        },
                    ),
                )
            }
        }

        FilterPage.STATUSES -> OptionList(
            ListStatus.entries - ListStatus.REWATCHING,
            focus,
            isChosen = { it in filters.statuses },
        ) { status, modifier ->
            CheckRow(stringResource(statusText(status)), status in filters.statuses, modifier) { isChecked ->
                onChange(
                    filters.copy(statuses = with(filters) { if (isChecked) statuses + status else statuses - status }),
                )
            }
        }

        FilterPage.FIRST_YEAR -> ValueList(years, filters.firstYear, focus, Int::toString) { year ->
            choose(filters.copy(firstYear = year, lastYear = filters.lastYear?.coerceAtLeast(year ?: 0)))
        }

        FilterPage.LAST_YEAR -> ValueList(years, filters.lastYear, focus, Int::toString) { year ->
            choose(filters.copy(firstYear = filters.firstYear?.coerceAtMost(year ?: Int.MAX_VALUE), lastYear = year))
        }

        FilterPage.LOWEST_RATING -> ValueList(listOf(null) + ratings, filters.minRating, focus, ::ratingNumber) {
            choose(filters.copy(minRating = it))
        }

        FilterPage.HIGHEST_RATING -> ValueList(listOf(null) + ratings, filters.maxRating, focus, ::ratingNumber) {
            choose(filters.copy(maxRating = it))
        }
    }
}

@Composable
private fun <T : Any> ColumnScope.ValueList(
    values: List<T?>,
    chosen: T?,
    focus: FocusRequester,
    text: (T) -> String,
    onChoose: (T?) -> Unit,
) = OptionList(values, focus, { it == chosen }) { value, modifier ->
    ChoiceRow(
        text = value?.let(text) ?: stringResource(R.string.filter_year_any),
        isSelected = value == chosen,
        onClick = { onChoose(value) },
        modifier = modifier,
    )
}

@Composable
private fun <T> ColumnScope.OptionList(
    options: List<T>,
    focus: FocusRequester,
    isChosen: (T) -> Boolean,
    row: @Composable (T, Modifier) -> Unit,
) {
    val focusedIndex = remember { options.indexOfFirst(isChosen).coerceAtLeast(0) }
    val scroll = rememberLazyListState((focusedIndex - ROWS_ABOVE_FOCUSED).coerceAtLeast(0))
    LazyColumn(
        Modifier.weight(1f),
        scroll,
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(rowSpacing),
    ) {
        itemsIndexed(options) { index, option ->
            row(option, if (index == focusedIndex) Modifier.focusRequester(focus) else Modifier)
        }
    }
}

@Composable
private fun CheckRow(text: String, isChecked: Boolean, modifier: Modifier, onChange: (Boolean) -> Unit) = PanelRow(
    text = text,
    onClick = { onChange(!isChecked) },
    modifier = modifier,
    leading = { Checkbox(isChecked, onCheckedChange = null) },
)

@Composable
private fun ExcludableRow(
    title: String,
    isIncluded: Boolean,
    isExcluded: Boolean,
    onInclude: () -> Unit,
    onExclude: () -> Unit,
    modifier: Modifier,
    icon: Int? = null,
) {
    val colors = MaterialTheme.colorScheme
    var hasFocus by remember { mutableStateOf(false) }
    Row(
        Modifier.fillMaxWidth().onFocusChanged { hasFocus = it.hasFocus }.padding(horizontal = 12.dp),
        Arrangement.spacedBy(12.dp),
        Alignment.CenterVertically,
    ) {
        if (icon != null) Icon(painterResource(icon), contentDescription = null, Modifier.size(20.dp), colors.primary)
        Text(
            title,
            Modifier.weight(1f),
            color = if (hasFocus) colors.onSurface else colors.onSurfaceVariant,
            style = MaterialTheme.typography.titleSmall,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        MarkButton(
            icon = Icons.Default.Check,
            description = stringResource(R.string.filter_include, title),
            isOn = isIncluded,
            onColor = colors.primaryContainer,
            onClick = onInclude,
            modifier = modifier,
        )
        MarkButton(
            icon = Icons.Default.Close,
            description = stringResource(R.string.filter_exclude, title),
            isOn = isExcluded,
            onColor = colors.errorContainer,
            onClick = onExclude,
        )
    }
}

@Composable
private fun MarkButton(
    icon: ImageVector,
    description: String,
    isOn: Boolean,
    onColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val shape = MaterialTheme.shapes.small
    val containerColor = if (isOn) onColor else colors.surfaceVariant
    val contentColor = if (isOn) Color.White else colors.onSurfaceVariant
    Surface(
        onClick = onClick,
        modifier = modifier.size(width = 48.dp, height = 36.dp).semantics { selected = isOn },
        shape = ClickableSurfaceDefaults.shape(shape),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = containerColor,
            contentColor = contentColor,
            focusedContainerColor = containerColor,
            focusedContentColor = contentColor,
            pressedContainerColor = containerColor,
            pressedContentColor = contentColor,
        ),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1f),
        border = ClickableSurfaceDefaults.border(
            focusedBorder = Border(BorderStroke(focusBorderWidth, colors.onSurface), -focusBorderWidth / 2, shape),
        ),
    ) { Icon(icon, description, Modifier.align(Alignment.Center).size(20.dp)) }
}
