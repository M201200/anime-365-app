package io.github.m201200.anime365.home

import androidx.annotation.StringRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.viewmodel.compose.viewModel
import io.github.m201200.anime365.components.Loaded
import io.github.m201200.anime365.components.MessageBox
import io.github.m201200.anime365.components.PosterCard
import io.github.m201200.anime365.core.api.Series
import io.github.m201200.anime365.core.api.Translation
import io.github.m201200.anime365.core.api.WatchNextItem
import io.github.m201200.anime365.shared.AppServices
import io.github.m201200.anime365.shared.R
import io.github.m201200.anime365.shared.displayTitle
import io.github.m201200.anime365.shared.home.HomeViewModel
import io.github.m201200.anime365.shared.loading.LoadState
import io.github.m201200.anime365.shared.rating

private val cardWidth = 116.dp
private val rowHeight = 236.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(services: AppServices, onSeries: (Int) -> Unit, onEpisode: (Int) -> Unit, onLogin: () -> Unit) {
    val model = viewModel { HomeViewModel(services) }
    var isAccountOpen by rememberSaveable { mutableStateOf(false) }

    LifecycleResumeEffect(Unit) {
        model.onShown()
        onPauseOrDispose {}
    }

    PullToRefreshBox(
        isRefreshing = model.recent.isRefreshing && model.recent.value != null,
        onRefresh = model::refresh,
    ) {
        HomeContent(
            isGuest = !services.session.isSignedIn,
            watchNext = model.watchNext?.state,
            recent = model.recent.state,
            ongoing = model.ongoing.state,
            onRetry = model::refresh,
            onAccount = { isAccountOpen = true },
            onLogin = onLogin,
            onSeries = onSeries,
            onEpisode = onEpisode,
        )
    }
    if (isAccountOpen) {
        AccountDialog(
            user = model.user.state,
            onRetry = model.user::refresh,
            onLogout = model::logout,
            onDismiss = { isAccountOpen = false },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun HomeContent(
    isGuest: Boolean,
    watchNext: LoadState<List<WatchNextItem>>?,
    recent: LoadState<List<Translation>>,
    ongoing: LoadState<List<Series>>,
    onRetry: () -> Unit,
    onAccount: () -> Unit,
    onLogin: () -> Unit,
    onSeries: (Int) -> Unit,
    onEpisode: (Int) -> Unit,
) {
    Column(Modifier.fillMaxSize()) {
        TopAppBar(
            title = {
                Image(painterResource(R.drawable.logo), stringResource(R.string.app_name), Modifier.height(28.dp))
            },
            actions = {
                if (isGuest) {
                    TextButton(onLogin) { Text(stringResource(R.string.login_action)) }
                } else {
                    IconButton(onAccount) { Icon(Icons.Default.AccountCircle, stringResource(R.string.account)) }
                }
            },
        )
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
            if (watchNext != null) {
                HomeRow(
                    title = R.string.home_watch_next,
                    state = watchNext,
                    emptyText = R.string.home_watch_next_empty,
                    onRetry = onRetry,
                    key = { it.episode.id },
                ) { item ->
                    PosterCard(
                        posterUrl = item.series.posterUrl,
                        title = item.series.displayTitle,
                        details = item.episode.episodeFull,
                        onClick = { onEpisode(item.episode.id) },
                        modifier = Modifier.width(cardWidth),
                    )
                }
            }
            HomeRow(
                title = R.string.home_recent,
                state = recent,
                emptyText = R.string.nothing_found,
                onRetry = onRetry,
                key = { it.id },
            ) { translation ->
                PosterCard(
                    posterUrl = translation.series?.posterUrlSmall.orEmpty(),
                    title = translation.series?.displayTitle.orEmpty(),
                    details = translation.episode?.episodeFull.orEmpty(),
                    onClick = { onEpisode(translation.episodeId) },
                    modifier = Modifier.width(cardWidth),
                )
            }
            HomeRow(
                title = R.string.home_ongoing,
                state = ongoing,
                emptyText = R.string.nothing_found,
                onRetry = onRetry,
                key = { it.id },
            ) { series ->
                PosterCard(
                    posterUrl = series.posterUrlSmall,
                    title = series.displayTitle,
                    details = listOfNotNull(series.rating?.let { "★ $it" }, series.season).joinToString(" · "),
                    onClick = { onSeries(series.id) },
                    modifier = Modifier.width(cardWidth),
                )
            }
        }
    }
}

@Composable
private fun <T> HomeRow(
    @StringRes title: Int,
    state: LoadState<List<T>>,
    @StringRes emptyText: Int,
    onRetry: () -> Unit,
    key: (T) -> Any,
    card: @Composable (T) -> Unit,
) {
    Text(
        stringResource(title),
        Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 8.dp),
        style = MaterialTheme.typography.titleMedium,
    )
    Loaded(state, onRetry, Modifier.fillMaxWidth().height(rowHeight)) { items ->
        if (items.isEmpty()) {
            MessageBox(stringResource(emptyText), Modifier.fillMaxWidth())
        } else {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(items, key) { card(it) }
            }
        }
    }
}
