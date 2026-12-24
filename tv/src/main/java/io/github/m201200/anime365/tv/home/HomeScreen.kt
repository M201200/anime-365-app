package io.github.m201200.anime365.tv.home

import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.viewmodel.compose.viewModel
import io.github.m201200.anime365.core.api.Series
import io.github.m201200.anime365.core.api.Translation
import io.github.m201200.anime365.core.api.WatchNextItem
import io.github.m201200.anime365.shared.AppServices
import io.github.m201200.anime365.shared.R
import io.github.m201200.anime365.shared.displayTitle
import io.github.m201200.anime365.shared.home.HomeSection
import io.github.m201200.anime365.shared.home.HomeViewModel
import io.github.m201200.anime365.shared.loading.LoadState
import io.github.m201200.anime365.shared.rating
import io.github.m201200.anime365.shared.uploadDate
import io.github.m201200.anime365.shared.uploadTime
import io.github.m201200.anime365.tv.components.PosterCard

@Composable
fun HomeScreen(services: AppServices, onSeries: (Int) -> Unit, onEpisode: (Int) -> Unit) {
    val model = viewModel { HomeViewModel(services) }
    LifecycleResumeEffect(Unit) {
        model.onShown()
        onPauseOrDispose {}
    }
    HomeContent(model.watchNext?.state, model.ongoing.state, model.recent.state, model::refresh, onSeries, onEpisode)
}

@Composable
internal fun HomeContent(
    watchNext: LoadState<List<WatchNextItem>>?,
    ongoing: LoadState<List<Series>>,
    recent: LoadState<List<Translation>>,
    onRetry: () -> Unit,
    onSeries: (Int) -> Unit,
    onEpisode: (Int) -> Unit,
) {
    var lastRow by rememberSaveable { mutableStateOf<HomeSection?>(null) }
    val lastRowFocus = remember { FocusRequester() }
    val rowModifier = { row: HomeSection ->
        val modifier = Modifier.onFocusChanged { if (it.hasFocus) lastRow = row }
        if (row == lastRow) modifier.focusRequester(lastRowFocus) else modifier
    }
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .focusRestorer(if (lastRow == null) FocusRequester.Default else lastRowFocus)
            .focusGroup()
            .padding(vertical = 24.dp),
        Arrangement.spacedBy(28.dp),
    ) {
        if (watchNext != null) {
            HomeRow(
                title = R.string.home_watch_next,
                state = watchNext,
                emptyText = R.string.home_watch_next_empty,
                detailLines = 2,
                onRetry = onRetry,
                modifier = rowModifier(HomeSection.WATCH_NEXT),
            ) { item, modifier ->
                PosterCard(
                    posterUrl = item.series.posterUrl,
                    title = item.series.displayTitle,
                    details = listOf(item.episode.episodeFull, item.displayDate.text),
                    onClick = { onEpisode(item.episode.id) },
                    modifier = modifier,
                )
            }
        }
        HomeRow(
            title = R.string.home_ongoing,
            state = ongoing,
            emptyText = R.string.nothing_found,
            detailLines = 1,
            onRetry = onRetry,
            modifier = rowModifier(HomeSection.ONGOING),
        ) { series, modifier ->
            PosterCard(
                posterUrl = series.posterUrlSmall,
                title = series.displayTitle,
                details = listOf(listOfNotNull(series.rating?.let { "★ $it" }, series.season).joinToString(" · ")),
                onClick = { onSeries(series.id) },
                modifier = modifier,
                fullPosterUrl = series.posterUrl,
            )
        }
        HomeRow(
            title = R.string.home_recent,
            state = recent,
            emptyText = R.string.nothing_found,
            detailLines = 2,
            onRetry = onRetry,
            modifier = rowModifier(HomeSection.RECENT),
        ) { translation, modifier ->
            val episode = translation.episode
            PosterCard(
                posterUrl = translation.series?.posterUrlSmall.orEmpty(),
                title = translation.series?.displayTitle.orEmpty(),
                details = listOf(
                    episode?.episodeFull.orEmpty(),
                    "${episode?.uploadDate.orEmpty()} ${episode?.uploadTime.orEmpty()}",
                ),
                onClick = { onEpisode(translation.episodeId) },
                modifier = modifier,
                fullPosterUrl = translation.series?.posterUrl.orEmpty(),
            )
        }
    }
}
