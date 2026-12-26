package io.github.m201200.anime365.series

import androidx.annotation.StringRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.m201200.anime365.components.BorderButton
import io.github.m201200.anime365.core.api.Genre
import io.github.m201200.anime365.core.api.Series
import io.github.m201200.anime365.core.seasonFilters
import io.github.m201200.anime365.shared.R
import io.github.m201200.anime365.shared.genreIcon
import io.github.m201200.anime365.shared.linkOpener
import io.github.m201200.anime365.shared.otherTitles
import io.github.m201200.anime365.shared.pageUrl
import io.github.m201200.anime365.shared.webLinks

@Composable
internal fun SeriesTags(
    series: Series,
    onGenre: (Genre) -> Unit,
    onSeason: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    FlowRow(modifier, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        if (seasonFilters(series.season) != null) {
            AssistChip(
                onClick = { onSeason(series.season) },
                label = { Text(series.season) },
                leadingIcon = {
                    Icon(Icons.Default.DateRange, contentDescription = null, Modifier.size(AssistChipDefaults.IconSize))
                },
            )
        }
        series.genres.forEach { genre ->
            AssistChip(
                onClick = { onGenre(genre) },
                label = { Text(genre.title) },
                leadingIcon = {
                    Icon(
                        painterResource(genreIcon(genre.id)),
                        contentDescription = null,
                        Modifier.size(AssistChipDefaults.IconSize),
                    )
                },
            )
        }
    }
}

@Composable
internal fun SeriesReferences(series: Series, isCollapsible: Boolean, modifier: Modifier = Modifier) {
    val openLink = linkOpener()
    val pageUrl = series.pageUrl
    Column(modifier.padding(start = 8.dp, end = 8.dp, top = 16.dp), Arrangement.spacedBy(16.dp)) {
        if (series.otherTitles.isNotEmpty()) {
            ReferenceBlock(R.string.series_other_titles, isCollapsible) {
                SelectionContainer {
                    Column {
                        series.otherTitles.forEach { Text(it, style = MaterialTheme.typography.bodyMedium) }
                    }
                }
            }
        }
        if (pageUrl != null || series.webLinks.isNotEmpty()) {
            ReferenceBlock(R.string.series_links, isCollapsible) {
                Column {
                    if (pageUrl != null) {
                        BorderButton({ openLink(pageUrl) }, Modifier.fillMaxWidth()) {
                            Text(stringResource(R.string.series_open_site))
                        }
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        series.webLinks.forEach { link ->
                            AssistChip(
                                onClick = { openLink(link.url) },
                                label = { Text(link.title) },
                                colors = AssistChipDefaults.assistChipColors(
                                    labelColor = MaterialTheme.colorScheme.tertiary,
                                ),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ReferenceBlock(@StringRes title: Int, isCollapsible: Boolean, content: @Composable () -> Unit) {
    var isOpened by rememberSaveable { mutableStateOf(false) }
    val isExpanded = isOpened || !isCollapsible
    val action = stringResource(if (isExpanded) R.string.collapse else R.string.expand)
    Surface(
        Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Column {
            Row(
                Modifier
                    .fillMaxWidth()
                    .clickable(enabled = isCollapsible, onClickLabel = action) { isOpened = !isOpened }
                    .heightIn(min = 56.dp)
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(stringResource(title), Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                if (isCollapsible) {
                    Icon(if (isExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown, action)
                }
            }
            if (isExpanded) Box(Modifier.padding(start = 16.dp, end = 16.dp, bottom = 16.dp)) { content() }
        }
    }
}
