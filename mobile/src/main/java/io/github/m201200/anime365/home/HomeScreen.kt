package io.github.m201200.anime365.home

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.viewmodel.compose.viewModel
import io.github.m201200.anime365.components.EpisodeCard
import io.github.m201200.anime365.components.EpisodeCardSkeleton
import io.github.m201200.anime365.components.PlainButton
import io.github.m201200.anime365.components.PosterCard
import io.github.m201200.anime365.components.PosterCardSkeleton
import io.github.m201200.anime365.components.SeriesCard
import io.github.m201200.anime365.components.SeriesCardSkeleton
import io.github.m201200.anime365.components.hasSideRail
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
import java.time.LocalDate

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    services: AppServices,
    onSeries: (Int) -> Unit,
    onEpisode: (Int) -> Unit,
    onProfile: () -> Unit,
    onLogin: () -> Unit,
) {
    val model = viewModel { HomeViewModel(services) }
    val isGuest = !services.session.isSignedIn

    LifecycleResumeEffect(Unit) {
        model.onShown()
        onPauseOrDispose {}
    }

    PullToRefreshBox(
        isRefreshing = model.recent.isRefreshing && model.recent.value != null,
        onRefresh = model::refresh,
    ) {
        HomeContent(
            isGuest = isGuest,
            watchNext = model.watchNext?.state,
            ongoing = model.ongoing.state,
            recent = model.recent.state,
            collapsed = model.collapsed,
            onToggle = model::toggle,
            shownAsCards = model.shownAsCards,
            onToggleView = model::toggleView,
            onRetry = model::refresh,
            onAccount = if (isGuest) onLogin else onProfile,
            onSeries = onSeries,
            onEpisode = onEpisode,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun HomeContent(
    isGuest: Boolean,
    watchNext: LoadState<List<WatchNextItem>>?,
    ongoing: LoadState<List<Series>>,
    recent: LoadState<List<Translation>>,
    collapsed: Set<HomeSection>,
    onToggle: (HomeSection) -> Unit,
    shownAsCards: Set<HomeSection>,
    onToggleView: (HomeSection) -> Unit,
    onRetry: () -> Unit,
    onAccount: () -> Unit,
    onSeries: (Int) -> Unit,
    onEpisode: (Int) -> Unit,
) {
    val hasRail = hasSideRail()
    Column(if (hasRail) Modifier.fillMaxSize().statusBarsPadding() else Modifier.fillMaxSize()) {
        if (!hasRail) {
            TopAppBar(
                title = {
                    Image(painterResource(R.drawable.logo), stringResource(R.string.app_name), Modifier.height(28.dp))
                },
                actions = {
                    PlainButton(onAccount) {
                        Text(stringResource(if (isGuest) R.string.login_action else R.string.profile))
                    }
                },
            )
        }
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).navigationBarsPadding().padding(8.dp),
            Arrangement.spacedBy(16.dp),
        ) {
            if (watchNext != null) {
                val isCards = HomeSection.WATCH_NEXT in shownAsCards
                PagedSection(
                    title = R.string.home_watch_next,
                    state = watchNext,
                    emptyText = R.string.home_watch_next_empty,
                    isCollapsed = HomeSection.WATCH_NEXT in collapsed,
                    onToggle = { onToggle(HomeSection.WATCH_NEXT) },
                    onRetry = onRetry,
                    rows = 3,
                    isCards = isCards,
                    onToggleView = { onToggleView(HomeSection.WATCH_NEXT) },
                    cardSkeleton = {
                        if (isCards) PosterCardSkeleton(it, hasExtra = true) else EpisodeCardSkeleton(it)
                    },
                ) { item, modifier ->
                    if (isCards) {
                        PosterCard(
                            posterUrl = item.series.posterUrl,
                            title = item.series.displayTitle,
                            details = item.episode.episodeFull,
                            onClick = { onEpisode(item.episode.id) },
                            modifier = modifier,
                            extra = item.displayDate.text,
                        )
                    } else {
                        EpisodeCard(
                            posterUrl = item.series.posterUrl,
                            title = item.series.displayTitle,
                            originalTitle = item.series.originalTitle,
                            details = stringResource(
                                R.string.home_watch_next_episode,
                                item.episode.episodeFull,
                                item.displayDate.text,
                            ),
                            onClick = { onEpisode(item.episode.id) },
                            modifier = modifier,
                        )
                    }
                }
            }
            val isOngoingCards = HomeSection.ONGOING in shownAsCards
            PagedSection(
                title = R.string.home_ongoing,
                state = ongoing,
                emptyText = R.string.nothing_found,
                isCollapsed = HomeSection.ONGOING in collapsed,
                onToggle = { onToggle(HomeSection.ONGOING) },
                onRetry = onRetry,
                rows = 5,
                isCards = isOngoingCards,
                onToggleView = { onToggleView(HomeSection.ONGOING) },
                cardSkeleton = {
                    if (isOngoingCards) PosterCardSkeleton(it, hasGenres = true) else SeriesCardSkeleton(it)
                },
                hasTopPageBar = isOngoingCards,
            ) { series, modifier ->
                if (isOngoingCards) {
                    val facts = listOfNotNull(series.rating?.let { "★ $it" }, shortSeason(series))
                    PosterCard(
                        posterUrl = series.posterUrlSmall,
                        title = series.displayTitle,
                        details = facts.joinToString(" · "),
                        onClick = { onSeries(series.id) },
                        modifier = modifier,
                        genres = series.genres,
                        fullPosterUrl = series.posterUrl,
                    )
                } else {
                    SeriesCard(series, onClick = { onSeries(series.id) }, modifier = modifier)
                }
            }
            val isRecentCards = HomeSection.RECENT in shownAsCards
            PagedSection(
                title = R.string.home_recent,
                state = recent,
                emptyText = R.string.nothing_found,
                isCollapsed = HomeSection.RECENT in collapsed,
                onToggle = { onToggle(HomeSection.RECENT) },
                onRetry = onRetry,
                rows = 5,
                isCards = isRecentCards,
                onToggleView = { onToggleView(HomeSection.RECENT) },
                cardSkeleton = {
                    if (isRecentCards) PosterCardSkeleton(it, hasExtra = true) else EpisodeCardSkeleton(it)
                },
                hasTopPageBar = isRecentCards,
                groupTitle = { it.episode?.uploadDate.orEmpty() },
            ) { translation, modifier ->
                if (isRecentCards) {
                    PosterCard(
                        posterUrl = translation.series?.posterUrlSmall.orEmpty(),
                        title = translation.series?.displayTitle.orEmpty(),
                        details = translation.episode?.episodeFull.orEmpty(),
                        onClick = { onEpisode(translation.episodeId) },
                        modifier = modifier,
                        extra = translation.episode?.uploadTime.orEmpty(),
                        fullPosterUrl = translation.series?.posterUrl.orEmpty(),
                    )
                } else {
                    EpisodeCard(
                        posterUrl = translation.series?.posterUrlSmall.orEmpty(),
                        title = translation.series?.displayTitle.orEmpty(),
                        originalTitle = translation.series?.originalTitle.orEmpty(),
                        details = stringResource(
                            R.string.home_recent_episode,
                            translation.episode?.episodeFull.orEmpty(),
                            translation.episode?.uploadTime.orEmpty(),
                        ),
                        onClick = { onEpisode(translation.episodeId) },
                        modifier = modifier,
                        fullPosterUrl = translation.series?.posterUrl.orEmpty(),
                    )
                }
            }
        }
    }
}

private fun shortSeason(series: Series): String? {
    val year = series.season.substringAfter(" ")
    val isThisYear = year == LocalDate.now().year.toString()
    return (if (isThisYear) series.season.substringBefore(" ") else year).ifEmpty { null }
}
