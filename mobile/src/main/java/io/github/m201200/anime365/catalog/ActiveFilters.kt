package io.github.m201200.anime365.catalog

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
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
import io.github.m201200.anime365.core.CatalogFilters
import io.github.m201200.anime365.shared.R
import io.github.m201200.anime365.shared.catalog.activeFilters

@Composable
internal fun FilterRow(
    filters: CatalogFilters,
    onOpen: () -> Unit,
    onFilter: (CatalogFilters) -> Unit,
    modifier: Modifier = Modifier,
) {
    val active = activeFilters(filters)
    Row(
        modifier,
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
        LazyRow(Modifier.weight(1f, fill = false), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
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
    }
}
