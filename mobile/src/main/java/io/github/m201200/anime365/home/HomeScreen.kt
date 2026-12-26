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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import io.github.m201200.anime365.components.BorderButton
import io.github.m201200.anime365.components.LocalPosterAttempt
import io.github.m201200.anime365.components.MainButton
import io.github.m201200.anime365.components.PlainButton
import io.github.m201200.anime365.components.hasSideRail
import io.github.m201200.anime365.core.api.Series
import io.github.m201200.anime365.core.api.Translation
import io.github.m201200.anime365.core.api.WatchNextItem
import io.github.m201200.anime365.core.downloads.DownloadStatus
import io.github.m201200.anime365.shared.AppServices
import io.github.m201200.anime365.shared.Palette
import io.github.m201200.anime365.shared.R
import io.github.m201200.anime365.shared.home.HomeSection
import io.github.m201200.anime365.shared.home.HomeViewModel
import io.github.m201200.anime365.shared.loading.LoadState
import io.github.m201200.anime365.shared.loading.connectionFailure

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    services: AppServices,
    homeOwner: ViewModelStoreOwner,
    onSeries: (Int) -> Unit,
    onEpisode: (Int) -> Unit,
    onAllWatchNext: () -> Unit,
    onAllOngoing: () -> Unit,
    onAllRecent: () -> Unit,
    onProfile: () -> Unit,
    onLogin: () -> Unit,
    onSettings: () -> Unit,
    onDownloads: () -> Unit,
) {
    val model = viewModel(homeOwner) { HomeViewModel(services) }
    val isGuest = !services.session.isSignedIn
    val downloads by services.downloads.episodes.collectAsStateWithLifecycle()
    var posterAttempt by remember { mutableIntStateOf(0) }

    LifecycleResumeEffect(Unit) {
        model.onShown()
        onPauseOrDispose {}
    }

    PullToRefreshBox(
        isRefreshing = model.recent.isRefreshing && model.recent.value != null,
        onRefresh = {
            posterAttempt++
            model.refresh()
        },
    ) {
        CompositionLocalProvider(LocalPosterAttempt provides posterAttempt) {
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
                onSettings = onSettings,
                onUpdate = services.updates.takeIf { it.available != null }?.let { it::open },
                onDownloads = onDownloads.takeUnless { isGuest },
                hasDownloads = downloads.orEmpty().any { it.download.status == DownloadStatus.DONE },
                onSeries = onSeries,
                onEpisode = onEpisode,
                onAllWatchNext = onAllWatchNext,
                onAllOngoing = onAllOngoing,
                onAllRecent = onAllRecent,
            )
        }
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
    onSettings: () -> Unit,
    onUpdate: (() -> Unit)?,
    onDownloads: (() -> Unit)?,
    hasDownloads: Boolean,
    onSeries: (Int) -> Unit,
    onEpisode: (Int) -> Unit,
    onAllWatchNext: () -> Unit,
    onAllOngoing: () -> Unit,
    onAllRecent: () -> Unit,
) {
    val hasRail = hasSideRail()
    Column(if (hasRail) Modifier.fillMaxSize().statusBarsPadding() else Modifier.fillMaxSize()) {
        if (!hasRail) {
            TopAppBar(
                title = {
                    Image(painterResource(R.drawable.logo), stringResource(R.string.app_name), Modifier.height(28.dp))
                },
                actions = {
                    if (onUpdate != null) {
                        IconButton(onUpdate) {
                            Icon(
                                painterResource(R.drawable.update),
                                stringResource(R.string.update_available),
                                tint = Palette.accent,
                            )
                        }
                    }
                    if (isGuest) {
                        PlainButton(onAccount) { Text(stringResource(R.string.login_action)) }
                    } else {
                        IconButton(onAccount) { Icon(Icons.Default.Person, stringResource(R.string.profile)) }
                    }
                    IconButton(onSettings) { Icon(Icons.Default.Settings, stringResource(R.string.settings)) }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Palette.bar),
            )
        }
        if (connectionFailure(watchNext, ongoing, recent) != null) {
            OfflineContent(onRetry, onDownloads.takeIf { hasDownloads })
            return@Column
        }
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).navigationBarsPadding().padding(8.dp),
            Arrangement.spacedBy(16.dp),
        ) {
            if (watchNext != null) {
                val isCards = HomeSection.WATCH_NEXT in shownAsCards
                ShelfSection(
                    title = R.string.home_watch_next,
                    state = watchNext,
                    emptyText = R.string.home_watch_next_empty,
                    isCollapsed = HomeSection.WATCH_NEXT in collapsed,
                    onToggle = { onToggle(HomeSection.WATCH_NEXT) },
                    onRetry = onRetry,
                    isCards = isCards,
                    onToggleView = { onToggleView(HomeSection.WATCH_NEXT) },
                    cardSkeleton = { WatchNextCardSkeleton(isCards, it) },
                    onShowAll = onAllWatchNext,
                ) { item, modifier ->
                    WatchNextCard(item, isCards, onEpisode, modifier)
                }
            }
            val isOngoingCards = HomeSection.ONGOING in shownAsCards
            ShelfSection(
                title = R.string.home_ongoing,
                state = ongoing,
                emptyText = R.string.nothing_found,
                isCollapsed = HomeSection.ONGOING in collapsed,
                onToggle = { onToggle(HomeSection.ONGOING) },
                onRetry = onRetry,
                isCards = isOngoingCards,
                onToggleView = { onToggleView(HomeSection.ONGOING) },
                cardSkeleton = { OngoingCardSkeleton(isOngoingCards, it) },
                onShowAll = onAllOngoing,
            ) { series, modifier ->
                OngoingCard(series, isOngoingCards, onSeries, modifier, genreLines = 1)
            }
            val isRecentCards = HomeSection.RECENT in shownAsCards
            ShelfSection(
                title = R.string.home_recent,
                state = recent,
                emptyText = R.string.nothing_found,
                isCollapsed = HomeSection.RECENT in collapsed,
                onToggle = { onToggle(HomeSection.RECENT) },
                onRetry = onRetry,
                isCards = isRecentCards,
                onToggleView = { onToggleView(HomeSection.RECENT) },
                cardSkeleton = { RecentCardSkeleton(isRecentCards, it) },
                onShowAll = onAllRecent,
            ) { translation, modifier ->
                RecentCard(translation, isRecentCards, onEpisode, modifier, hasDate = true)
            }
        }
    }
}

@Composable
private fun OfflineContent(onRetry: () -> Unit, onDownloads: (() -> Unit)?) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).navigationBarsPadding().padding(24.dp),
        Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
        Alignment.CenterHorizontally,
    ) {
        Text(
            stringResource(if (onDownloads == null) R.string.error_network else R.string.downloads_offline),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        if (onDownloads != null) MainButton(onDownloads) { Text(stringResource(R.string.downloads)) }
        BorderButton(onRetry) { Text(stringResource(R.string.retry)) }
    }
}
