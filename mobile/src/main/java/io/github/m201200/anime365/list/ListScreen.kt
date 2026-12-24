package io.github.m201200.anime365.list

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.viewmodel.compose.viewModel
import io.github.m201200.anime365.components.EpisodeCardSkeleton
import io.github.m201200.anime365.components.PagerStatus
import io.github.m201200.anime365.components.Poster
import io.github.m201200.anime365.components.episodePosterWidth
import io.github.m201200.anime365.core.api.ListEntry
import io.github.m201200.anime365.core.api.ListStatus
import io.github.m201200.anime365.core.api.PAGE_SIZE
import io.github.m201200.anime365.shared.AppServices
import io.github.m201200.anime365.shared.R
import io.github.m201200.anime365.shared.displayTitle
import io.github.m201200.anime365.shared.list.ListViewModel
import io.github.m201200.anime365.shared.statusText

private val statusTabs =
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
        entries = model.entries.items,
        isLoading = model.entries.isLoadingItems,
        onSelect = model::select,
        onSeries = onSeries,
        onEdit = model::edit,
    ) {
        LaunchedEffect(model.entries.items.size, model.entries.isLoading) { model.entries.loadMore() }
        PagerStatus(model.entries, model.entries.items.isEmpty(), stringResource(R.string.list_empty))
    }
    model.editor?.let { ListEditor(it, model::closeEditor) }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GuestListScreen(onLogin: () -> Unit) {
    Column(Modifier.fillMaxSize()) {
        TopAppBar(title = { Text(stringResource(R.string.tab_list)) })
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
            Button(onLogin) { Text(stringResource(R.string.login_action)) }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ListContent(
    selected: ListStatus,
    entries: List<ListEntry>,
    isLoading: Boolean,
    onSelect: (ListStatus) -> Unit,
    onSeries: (Int) -> Unit,
    onEdit: (ListEntry) -> Unit,
    footer: @Composable () -> Unit,
) {
    Column(Modifier.fillMaxSize()) {
        TopAppBar(title = { Text(stringResource(R.string.tab_list)) })
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(statusTabs) { status ->
                FilterChip(
                    selected = status == selected,
                    onClick = { onSelect(status) },
                    label = { Text(stringResource(statusText(status))) },
                )
            }
        }
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(vertical = 8.dp)) {
            items(entries, key = { it.seriesId }) { entry ->
                ListRow(entry, { onSeries(entry.seriesId) }, { onEdit(entry) })
            }
            if (isLoading) {
                items(PAGE_SIZE) { EpisodeCardSkeleton(Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) }
            }
            item { footer() }
        }
    }
}

@Composable
private fun ListRow(entry: ListEntry, onClick: () -> Unit, onEdit: () -> Unit) {
    Row(
        Modifier.clickable(onClick = onClick).padding(start = 16.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Poster(entry.series.posterUrl, Modifier.width(episodePosterWidth))
        Column(Modifier.weight(1f)) {
            Text(entry.series.displayTitle, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(
                listEntryDetails(entry),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        IconButton(onEdit) { Icon(Icons.Default.Edit, stringResource(R.string.list_edit)) }
    }
}

@Composable
internal fun listEntryDetails(entry: ListEntry): String {
    val episodes = stringResource(R.string.list_episodes, entry.episodes)
    return if (entry.score > 0) "$episodes · ★ ${entry.score}" else episodes
}
