package io.github.m201200.anime365.home

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.viewmodel.compose.viewModel
import io.github.m201200.anime365.components.Loaded
import io.github.m201200.anime365.components.MessageBox
import io.github.m201200.anime365.components.ViewToggle
import io.github.m201200.anime365.components.isTabletSize
import io.github.m201200.anime365.shared.AppServices
import io.github.m201200.anime365.shared.Palette
import io.github.m201200.anime365.shared.R
import io.github.m201200.anime365.shared.home.HomeSection
import io.github.m201200.anime365.shared.home.HomeViewModel
import io.github.m201200.anime365.shared.loading.LoadState
import io.github.m201200.anime365.shared.rememberPulse
import io.github.m201200.anime365.shared.uploadDate

private const val SKELETON_CARDS = 24
private val posterCardWidth = 96.dp
private val tabletPosterCardWidth = 140.dp

@Composable
fun WatchNextScreen(
    services: AppServices,
    homeOwner: ViewModelStoreOwner,
    onEpisode: (Int) -> Unit,
    onBack: () -> Unit,
) {
    val model = viewModel(homeOwner) { HomeViewModel(services) }
    val watchNext = model.watchNext ?: return
    val isCards = HomeSection.WATCH_NEXT in model.shownAsCards
    var wasShown by rememberSaveable { mutableStateOf(false) }
    LifecycleResumeEffect(Unit) {
        if (wasShown) watchNext.refresh()
        wasShown = true
        onPauseOrDispose {}
    }
    SectionPage(
        title = R.string.home_watch_next,
        state = watchNext.state,
        isCards = isCards,
        onToggleView = { model.toggleView(HomeSection.WATCH_NEXT) },
        onRetry = watchNext::refresh,
        onBack = onBack,
        cardSkeleton = { WatchNextCardSkeleton(isCards, it) },
        emptyText = R.string.home_watch_next_empty,
    ) { item, modifier ->
        WatchNextCard(item, isCards, onEpisode, modifier)
    }
}

@Composable
fun OngoingScreen(
    services: AppServices,
    homeOwner: ViewModelStoreOwner,
    onSeries: (Int) -> Unit,
    onBack: () -> Unit,
) {
    val model = viewModel(homeOwner) { HomeViewModel(services) }
    val isCards = HomeSection.ONGOING in model.shownAsCards
    SectionPage(
        title = R.string.home_ongoing,
        state = model.ongoing.state,
        isCards = isCards,
        onToggleView = { model.toggleView(HomeSection.ONGOING) },
        onRetry = model.ongoing::refresh,
        onBack = onBack,
        cardSkeleton = { OngoingCardSkeleton(isCards, it) },
    ) { series, modifier ->
        OngoingCard(series, isCards, onSeries, modifier)
    }
}

@Composable
fun RecentScreen(
    services: AppServices,
    homeOwner: ViewModelStoreOwner,
    onEpisode: (Int) -> Unit,
    onBack: () -> Unit,
) {
    val model = viewModel(homeOwner) { HomeViewModel(services) }
    val isCards = HomeSection.RECENT in model.shownAsCards
    SectionPage(
        title = R.string.home_recent,
        state = model.recent.state,
        isCards = isCards,
        onToggleView = { model.toggleView(HomeSection.RECENT) },
        onRetry = model.recent::refresh,
        onBack = onBack,
        cardSkeleton = { RecentCardSkeleton(isCards, it) },
        groupTitle = { it.episode?.uploadDate.orEmpty() },
    ) { translation, modifier ->
        RecentCard(translation, isCards, onEpisode, modifier)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun <T> SectionPage(
    @StringRes title: Int,
    state: LoadState<List<T>>,
    isCards: Boolean,
    onToggleView: () -> Unit,
    onRetry: () -> Unit,
    onBack: () -> Unit,
    cardSkeleton: @Composable (Modifier) -> Unit,
    @StringRes emptyText: Int = R.string.nothing_found,
    groupTitle: (T) -> String = { "" },
    card: @Composable (T, Modifier) -> Unit,
) {
    val minCardWidth = when {
        !isCards -> listCardMinWidth
        isTabletSize() -> tabletPosterCardWidth
        else -> posterCardWidth
    }
    val columns = GridCells.Adaptive(minCardWidth)
    val pagePadding = PaddingValues(16.dp)
    val spacing = Arrangement.spacedBy(cardSpacing)

    Column(Modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text(stringResource(title)) },
            navigationIcon = {
                IconButton(onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.back)) }
            },
            actions = { ViewToggle(isCards, onToggleView) },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = Palette.bar),
        )
        Loaded(state, onRetry, Modifier.fillMaxSize(), loading = {
            val pulse = rememberPulse()
            LazyVerticalGrid(
                columns,
                Modifier.graphicsLayer { alpha = pulse.value }.fillMaxSize(),
                contentPadding = pagePadding,
                horizontalArrangement = spacing,
                verticalArrangement = spacing,
                userScrollEnabled = false,
            ) {
                items(SKELETON_CARDS) { cardSkeleton(Modifier) }
            }
        }) { items ->
            if (items.isEmpty()) {
                MessageBox(stringResource(emptyText), Modifier.fillMaxSize())
                return@Loaded
            }
            val groups = remember(items) { items.groupBy(groupTitle) }
            LazyVerticalGrid(
                columns,
                Modifier.fillMaxSize(),
                contentPadding = pagePadding,
                horizontalArrangement = spacing,
                verticalArrangement = spacing,
            ) {
                groups.forEach { (groupTitle, cards) ->
                    if (groupTitle.isNotEmpty()) {
                        item(span = { GridItemSpan(maxLineSpan) }) { GroupHeader(groupTitle) }
                    }
                    items(cards) { card(it, Modifier) }
                }
                item(span = { GridItemSpan(maxLineSpan) }) { Spacer(Modifier.navigationBarsPadding()) }
            }
        }
    }
}

@Composable
private fun GroupHeader(title: String) {
    Column(Modifier.padding(top = 8.dp), Arrangement.spacedBy(8.dp)) {
        Text(title, color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.titleMedium)
        HorizontalDivider()
    }
}
