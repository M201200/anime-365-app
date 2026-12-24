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
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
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
import io.github.m201200.anime365.shared.originalTitle
import io.github.m201200.anime365.shared.rating
import io.github.m201200.anime365.shared.uploadDate
import io.github.m201200.anime365.shared.uploadTime
import io.github.m201200.anime365.tv.components.PosterCard
import io.github.m201200.anime365.tv.components.PosterGrid
import io.github.m201200.anime365.tv.components.icon

private const val WATCH_NEXT_DETAIL_LINES = 2
private const val ONGOING_DETAIL_LINES = 2
private const val RECENT_DETAIL_LINES = 2

@Composable
fun HomeScreen(
    services: AppServices,
    section: HomeSection?,
    onSection: (HomeSection) -> Unit,
    onSeries: (Int) -> Unit,
    onEpisode: (Int) -> Unit,
) {
    val model = viewModel { HomeViewModel(services) }
    LifecycleResumeEffect(Unit) {
        model.onShown()
        onPauseOrDispose {}
    }
    rememberSaveableStateHolder().SaveableStateProvider(section ?: "all") {
        if (section == null) {
            HomeContent(
                watchNext = model.watchNext?.state,
                ongoing = model.ongoing.state,
                recent = model.recent.state,
                onRetry = model::refresh,
                onSection = onSection,
                onSeries = onSeries,
                onEpisode = onEpisode,
            )
        } else {
            SectionContent(section, model, onSeries, onEpisode)
        }
    }
}

@Composable
private fun SectionContent(
    section: HomeSection,
    model: HomeViewModel,
    onSeries: (Int) -> Unit,
    onEpisode: (Int) -> Unit,
) {
    when (section) {
        HomeSection.WATCH_NEXT -> PosterGrid(
            icon = painterResource(section.icon),
            title = stringResource(R.string.home_watch_next),
            state = model.watchNext?.state ?: LoadState.Ready(emptyList()),
            emptyText = R.string.home_watch_next_empty,
            detailLines = WATCH_NEXT_DETAIL_LINES,
            onRetry = model::refresh,
        ) { item, modifier -> WatchNextCard(item, onEpisode, modifier) }

        HomeSection.ONGOING -> PosterGrid(
            icon = painterResource(section.icon),
            title = stringResource(R.string.home_ongoing),
            state = model.ongoing.state,
            emptyText = R.string.nothing_found,
            detailLines = ONGOING_DETAIL_LINES,
            onRetry = model::refresh,
        ) { series, modifier -> OngoingCard(series, onSeries, modifier) }

        HomeSection.RECENT -> PosterGrid(
            icon = painterResource(section.icon),
            title = stringResource(R.string.home_recent),
            state = model.recent.state,
            emptyText = R.string.nothing_found,
            detailLines = RECENT_DETAIL_LINES,
            onRetry = model::refresh,
            groupTitle = { it.episode?.uploadDate.orEmpty() },
        ) { translation, modifier ->
            RecentCard(translation, translation.episode?.uploadTime.orEmpty(), onEpisode, modifier)
        }
    }
}

@Composable
internal fun HomeContent(
    watchNext: LoadState<List<WatchNextItem>>?,
    ongoing: LoadState<List<Series>>,
    recent: LoadState<List<Translation>>,
    onRetry: () -> Unit,
    onSection: (HomeSection) -> Unit,
    onSeries: (Int) -> Unit,
    onEpisode: (Int) -> Unit,
) {
    val watchNextFocus = remember { RowFocus() }
    val ongoingFocus = remember { RowFocus() }
    val recentFocus = remember { RowFocus() }
    var lastRow by rememberSaveable {
        mutableStateOf(if (watchNext == null) HomeSection.ONGOING else HomeSection.WATCH_NEXT)
    }
    var wasButtonLast by rememberSaveable { mutableStateOf(false) }
    val lastFocus = when (lastRow) {
        HomeSection.WATCH_NEXT -> watchNextFocus
        HomeSection.ONGOING -> ongoingFocus
        HomeSection.RECENT -> recentFocus
    }
    val rememberFocus = { row: HomeSection, isButton: Boolean ->
        lastRow = row
        wasButtonLast = isButton
    }
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .focusRestorer(if (wasButtonLast) lastFocus.button else lastFocus.cards)
            .focusGroup()
            .padding(vertical = 24.dp),
        Arrangement.spacedBy(24.dp),
    ) {
        if (watchNext != null) {
            HomeRow(
                icon = HomeSection.WATCH_NEXT.icon,
                title = R.string.home_watch_next,
                state = watchNext,
                emptyText = R.string.home_watch_next_empty,
                detailLines = WATCH_NEXT_DETAIL_LINES,
                focus = watchNextFocus,
                focusAbove = null,
                focusBelow = ongoingFocus,
                onFocus = { rememberFocus(HomeSection.WATCH_NEXT, it) },
                onRetry = onRetry,
                onOpenList = { onSection(HomeSection.WATCH_NEXT) },
            ) { item, modifier -> WatchNextCard(item, onEpisode, modifier) }
        }
        HomeRow(
            icon = HomeSection.ONGOING.icon,
            title = R.string.home_ongoing,
            state = ongoing,
            emptyText = R.string.nothing_found,
            detailLines = ONGOING_DETAIL_LINES,
            focus = ongoingFocus,
            focusAbove = if (watchNext == null) null else watchNextFocus,
            focusBelow = recentFocus,
            onFocus = { rememberFocus(HomeSection.ONGOING, it) },
            onRetry = onRetry,
            onOpenList = { onSection(HomeSection.ONGOING) },
        ) { series, modifier -> OngoingCard(series, onSeries, modifier) }
        HomeRow(
            icon = HomeSection.RECENT.icon,
            title = R.string.home_recent,
            state = recent,
            emptyText = R.string.nothing_found,
            detailLines = RECENT_DETAIL_LINES,
            focus = recentFocus,
            focusAbove = ongoingFocus,
            focusBelow = null,
            onFocus = { rememberFocus(HomeSection.RECENT, it) },
            onRetry = onRetry,
            onOpenList = { onSection(HomeSection.RECENT) },
        ) { translation, modifier ->
            val uploaded = translation.episode?.let { "${it.uploadDate} ${it.uploadTime}" }.orEmpty()
            RecentCard(translation, uploaded, onEpisode, modifier)
        }
    }
}

@Composable
private fun WatchNextCard(item: WatchNextItem, onEpisode: (Int) -> Unit, modifier: Modifier) {
    PosterCard(
        posterUrl = item.series.posterUrl,
        title = item.series.displayTitle,
        originalTitle = item.series.originalTitle,
        details = listOf(item.episode.episodeFull, item.displayDate.text),
        onClick = { onEpisode(item.episode.id) },
        modifier = modifier,
    )
}

@Composable
private fun OngoingCard(series: Series, onSeries: (Int) -> Unit, modifier: Modifier) {
    PosterCard(
        posterUrl = series.posterUrl,
        title = series.displayTitle,
        originalTitle = series.originalTitle,
        details = listOf(listOfNotNull(series.rating?.let { "★ $it" }, series.season).joinToString(" · ")),
        onClick = { onSeries(series.id) },
        modifier = modifier,
        genres = series.genres,
    )
}

@Composable
private fun RecentCard(translation: Translation, uploaded: String, onEpisode: (Int) -> Unit, modifier: Modifier) {
    PosterCard(
        posterUrl = translation.series?.posterUrl.orEmpty(),
        title = translation.series?.displayTitle.orEmpty(),
        originalTitle = translation.series?.originalTitle.orEmpty(),
        details = listOf(translation.episode?.episodeFull.orEmpty(), uploaded),
        onClick = { onEpisode(translation.episodeId) },
        modifier = modifier,
    )
}
