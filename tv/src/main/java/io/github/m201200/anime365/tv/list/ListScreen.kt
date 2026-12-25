package io.github.m201200.anime365.tv.list

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.viewmodel.compose.viewModel
import io.github.m201200.anime365.core.api.ListEntry
import io.github.m201200.anime365.core.api.ListStatus
import io.github.m201200.anime365.shared.AppServices
import io.github.m201200.anime365.shared.R
import io.github.m201200.anime365.shared.displayTitle
import io.github.m201200.anime365.shared.list.ListViewModel
import io.github.m201200.anime365.shared.loading.LoadState
import io.github.m201200.anime365.shared.originalTitle
import io.github.m201200.anime365.shared.statusText
import io.github.m201200.anime365.tv.components.PosterCard
import io.github.m201200.anime365.tv.components.PosterGrid
import io.github.m201200.anime365.tv.components.cardFact
import io.github.m201200.anime365.tv.components.icon

private val statusOrder = listOf(
    ListStatus.WATCHING,
    ListStatus.PLANNED,
    ListStatus.COMPLETED,
    ListStatus.ON_HOLD,
    ListStatus.DROPPED,
    ListStatus.REWATCHING,
)

@Composable
fun ListScreen(services: AppServices, status: ListStatus?, onSeries: (Int) -> Unit) {
    val model = viewModel { ListViewModel(services) }
    LifecycleResumeEffect(Unit) {
        model.onShown()
        onPauseOrDispose {}
    }
    rememberSaveableStateHolder().SaveableStateProvider(status ?: "all") {
        ListContent(status, model.entries.state, model.episodeTotals, model.entries::refresh, onSeries)
    }
}

@Composable
internal fun ListContent(
    status: ListStatus?,
    entries: LoadState<List<ListEntry>>,
    episodeTotals: Map<Int, Int>,
    onRetry: () -> Unit,
    onSeries: (Int) -> Unit,
) {
    val shown = remember(status, entries) {
        when {
            entries !is LoadState.Ready -> entries
            status == null -> LoadState.Ready(entries.value.sortedBy { statusOrder.indexOf(it.status) })
            else -> LoadState.Ready(entries.value.filter { it.status == status })
        }
    }
    val statusTitles = statusOrder.associateWith { stringResource(statusText(it)) }
    PosterGrid(
        icon = status?.let { painterResource(it.icon) } ?: rememberVectorPainter(Icons.AutoMirrored.Filled.List),
        title = stringResource(status?.let(::statusText) ?: R.string.tab_list),
        state = shown,
        emptyText = R.string.list_empty,
        onRetry = onRetry,
        groupTitle = { if (status == null) it.status?.let(statusTitles::get).orEmpty() else "" },
        groupIcon = { it.status?.icon },
        hasGroups = status == null,
    ) { entry, modifier ->
        val total = episodeTotals[entry.seriesId]?.takeIf { it > 0 } ?: "?"
        val score = if (entry.score > 0) "★ ${entry.score}" else ""
        PosterCard(
            posterUrl = entry.series.posterUrl,
            title = entry.series.displayTitle,
            facts = cardFact("${entry.episodes} / $total", score),
            onClick = { onSeries(entry.seriesId) },
            modifier = modifier,
            originalTitle = entry.series.originalTitle,
        )
    }
}
