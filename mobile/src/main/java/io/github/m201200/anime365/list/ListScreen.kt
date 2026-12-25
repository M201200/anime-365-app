package io.github.m201200.anime365.list

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.viewmodel.compose.viewModel
import io.github.m201200.anime365.components.Loaded
import io.github.m201200.anime365.components.MainButton
import io.github.m201200.anime365.components.MessageBox
import io.github.m201200.anime365.components.Poster
import io.github.m201200.anime365.components.RowCardSkeleton
import io.github.m201200.anime365.components.episodePosterWidth
import io.github.m201200.anime365.components.hasSideRail
import io.github.m201200.anime365.core.api.ListEntry
import io.github.m201200.anime365.core.api.ListStatus
import io.github.m201200.anime365.shared.AppServices
import io.github.m201200.anime365.shared.Palette
import io.github.m201200.anime365.shared.R
import io.github.m201200.anime365.shared.TextSkeleton
import io.github.m201200.anime365.shared.displayTitle
import io.github.m201200.anime365.shared.list.ListViewModel
import io.github.m201200.anime365.shared.list.listEntryDetails
import io.github.m201200.anime365.shared.loading.LoadState
import io.github.m201200.anime365.shared.rememberPulse
import io.github.m201200.anime365.shared.statusText
import io.github.m201200.anime365.shared.withColoredStars

private const val SKELETON_ROWS = 20
private val columns = GridCells.Adaptive(340.dp)

internal val statusTabs =
    listOf(ListStatus.WATCHING, ListStatus.PLANNED, ListStatus.COMPLETED, ListStatus.ON_HOLD, ListStatus.DROPPED)

@Composable
fun ListScreen(services: AppServices, onSeries: (Int) -> Unit) {
    val model = viewModel { ListViewModel(services) }

    LifecycleResumeEffect(Unit) {
        model.onShown()
        onPauseOrDispose {}
    }

    ListContent(
        selected = model.status,
        entries = model.entries.state,
        episodeTotals = model.episodeTotals,
        onSelect = model::select,
        onRetry = model.entries::refresh,
        onSeries = onSeries,
    )
}

@Composable
fun GuestListScreen(onLogin: () -> Unit) {
    ListPage {
        Column(
            Modifier.fillMaxSize().padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                stringResource(R.string.list_guest),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            MainButton(onLogin) { Text(stringResource(R.string.login_action)) }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ListPage(content: @Composable () -> Unit) {
    Column(Modifier.fillMaxSize()) {
        if (!hasSideRail()) {
            TopAppBar(
                title = { Text(stringResource(R.string.tab_list)) },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Palette.bar),
            )
        }
        content()
    }
}

@Composable
internal fun ListContent(
    selected: ListStatus?,
    entries: LoadState<List<ListEntry>>,
    episodeTotals: Map<Int, Int>,
    onSelect: (ListStatus?) -> Unit,
    onRetry: () -> Unit,
    onSeries: (Int) -> Unit,
) {
    ListPage {
        val headerModifier = Modifier.fillMaxWidth().background(Palette.bar)
        LazyRow(
            if (hasSideRail()) headerModifier.statusBarsPadding() else headerModifier,
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(listOf(null) + statusTabs) { status ->
                FilterChip(
                    selected = status == selected,
                    onClick = { onSelect(status) },
                    label = { Text(stringResource(status?.let(::statusText) ?: R.string.list_all)) },
                )
            }
        }
        Loaded(entries, onRetry, Modifier.fillMaxSize(), loading = {
            ListSkeleton(hasTitle = selected == null)
        }) { loaded ->
            key(selected) { ListRows(selected, loaded, episodeTotals, onSeries) }
        }
    }
}

@Composable
private fun ListSkeleton(hasTitle: Boolean) {
    val pulse = rememberPulse()
    LazyVerticalGrid(
        columns,
        Modifier.graphicsLayer { alpha = pulse.value }.fillMaxSize(),
        contentPadding = PaddingValues(vertical = 8.dp),
        userScrollEnabled = false,
    ) {
        if (hasTitle) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Box(Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 8.dp)) {
                    TextSkeleton(MaterialTheme.typography.titleLarge, Modifier.width(120.dp))
                }
            }
        }
        items(SKELETON_ROWS) {
            RowCardSkeleton(episodePosterWidth, Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) {
                TextSkeleton(MaterialTheme.typography.bodyLarge, Modifier.fillMaxWidth(0.8f))
                TextSkeleton(MaterialTheme.typography.bodySmall, Modifier.fillMaxWidth(0.5f))
            }
        }
    }
}

@Composable
private fun ListRows(
    selected: ListStatus?,
    entries: List<ListEntry>,
    episodeTotals: Map<Int, Int>,
    onSeries: (Int) -> Unit,
) {
    val sections = remember(entries) {
        val statuses = if (selected == null) statusTabs + ListStatus.REWATCHING else listOf(selected)
        statuses
            .map { status -> status to entries.filter { it.status == status } }
            .filter { (_, sectionEntries) -> sectionEntries.isNotEmpty() }
    }
    if (sections.isEmpty()) {
        MessageBox(stringResource(R.string.list_empty), Modifier.fillMaxSize())
        return
    }
    LazyVerticalGrid(columns, Modifier.fillMaxSize(), contentPadding = PaddingValues(vertical = 8.dp)) {
        sections.forEach { (status, sectionEntries) ->
            if (selected == null) {
                item(key = status, span = { GridItemSpan(maxLineSpan) }) {
                    Text(
                        stringResource(statusText(status)),
                        Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 8.dp),
                        style = MaterialTheme.typography.titleLarge,
                    )
                }
            }
            items(sectionEntries, key = { it.seriesId }) { entry ->
                ListRow(entry, episodeTotals[entry.seriesId] ?: 0) { onSeries(entry.seriesId) }
            }
        }
        item(span = { GridItemSpan(maxLineSpan) }) { Spacer(Modifier.navigationBarsPadding()) }
    }
}

@Composable
private fun ListRow(entry: ListEntry, episodeTotal: Int, onClick: () -> Unit) {
    Row(
        Modifier.clickable(onClick = onClick).padding(horizontal = 16.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Poster(entry.series.posterUrl, Modifier.width(episodePosterWidth))
        Column(Modifier.weight(1f)) {
            Text(entry.series.displayTitle, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(
                withColoredStars(listEntryDetails(entry, episodeTotal)),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
