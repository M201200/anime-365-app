package io.github.m201200.anime365.catalog

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.IconToggleButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.m201200.anime365.core.CatalogFilters
import io.github.m201200.anime365.core.SeriesType
import io.github.m201200.anime365.core.api.genres
import io.github.m201200.anime365.shared.R
import io.github.m201200.anime365.shared.genreIcon
import io.github.m201200.anime365.shared.typeText

@Composable
internal fun GenreList(
    filters: CatalogFilters,
    onChange: (CatalogFilters) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var query by remember { mutableStateOf("") }
    val shownGenres = remember { (genres + filters.genres + filters.excludedGenres).distinct() }
    val found = shownGenres.filter { searchable(query) in searchable(it.title) }
    Column(modifier) {
        ListHeader(stringResource(R.string.filter_genres), onBack)
        OutlinedTextField(
            query,
            { query = it },
            Modifier.fillMaxWidth().padding(bottom = 8.dp),
            placeholder = { Text(stringResource(R.string.filter_find_genre)) },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            trailingIcon = {
                if (query.isNotEmpty()) {
                    IconButton({ query = "" }) { Icon(Icons.Default.Close, stringResource(R.string.search_clear)) }
                }
            },
            singleLine = true,
        )
        if (found.isEmpty()) Text(stringResource(R.string.nothing_found), Modifier.padding(vertical = 12.dp))
        LazyColumn {
            items(found, key = { it.id }) { genre ->
                ExcludableRow(
                    title = genre.title,
                    isIncluded = genre in filters.genres,
                    isExcluded = genre in filters.excludedGenres,
                    onInclude = { onChange(filters.includeGenre(genre)) },
                    onExclude = { onChange(filters.excludeGenre(genre)) },
                    icon = genreIcon(genre.id),
                )
            }
        }
    }
}

@Composable
internal fun TypeList(
    filters: CatalogFilters,
    onChange: (CatalogFilters) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier) {
        ListHeader(stringResource(R.string.filter_type), onBack)
        LazyColumn {
            items(SeriesType.entries) { type ->
                ExcludableRow(
                    title = stringResource(typeText(type)),
                    isIncluded = type in filters.types,
                    isExcluded = type in filters.excludedTypes,
                    onInclude = { onChange(filters.includeType(type)) },
                    onExclude = { onChange(filters.excludeType(type)) },
                )
            }
        }
    }
}

private fun searchable(text: String) = text.trim().lowercase().replace('ё', 'е')

@Composable
private fun ListHeader(title: String, onBack: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        IconButton(onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.back)) }
        Text(title, style = MaterialTheme.typography.titleLarge)
    }
}

@Composable
private fun ExcludableRow(
    title: String,
    isIncluded: Boolean,
    isExcluded: Boolean,
    onInclude: () -> Unit,
    onExclude: () -> Unit,
    icon: Int? = null,
) {
    val colors = MaterialTheme.colorScheme
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onInclude).heightIn(min = 48.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Icon(painterResource(icon), contentDescription = null, Modifier.size(24.dp), tint = colors.primary)
        }
        Text(title, Modifier.weight(1f))
        MarkButton(
            icon = Icons.Default.Check,
            description = stringResource(R.string.filter_include, title),
            isOn = isIncluded,
            onClick = onInclude,
            containerColor = colors.primaryContainer,
            contentColor = colors.onPrimaryContainer,
        )
        MarkButton(
            icon = Icons.Default.Close,
            description = stringResource(R.string.filter_exclude, title),
            isOn = isExcluded,
            onClick = onExclude,
            containerColor = colors.errorContainer,
            contentColor = colors.onErrorContainer,
        )
    }
}

@Composable
private fun MarkButton(
    icon: ImageVector,
    description: String,
    isOn: Boolean,
    onClick: () -> Unit,
    containerColor: Color,
    contentColor: Color,
) {
    IconToggleButton(
        isOn,
        { onClick() },
        colors = IconButtonDefaults.iconToggleButtonColors(
            contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            checkedContainerColor = containerColor,
            checkedContentColor = contentColor,
        ),
    ) { Icon(icon, description) }
}
