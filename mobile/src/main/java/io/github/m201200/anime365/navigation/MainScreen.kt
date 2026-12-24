package io.github.m201200.anime365.navigation

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.rememberDecoratedNavEntries
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import io.github.m201200.anime365.episode.EpisodeScreen
import io.github.m201200.anime365.home.HomeScreen
import io.github.m201200.anime365.list.GuestListScreen
import io.github.m201200.anime365.list.ListScreen
import io.github.m201200.anime365.profile.ProfileScreen
import io.github.m201200.anime365.search.SearchScreen
import io.github.m201200.anime365.series.SeriesScreen
import io.github.m201200.anime365.shared.AppServices
import io.github.m201200.anime365.shared.R

private val Tab.icon: ImageVector
    get() = when (this) {
        Tab.HOME -> Icons.Default.Home
        Tab.SEARCH -> Icons.Default.Search
        Tab.LIST -> Icons.AutoMirrored.Filled.List
    }

@get:StringRes
private val Tab.title: Int
    get() = when (this) {
        Tab.HOME -> R.string.tab_home
        Tab.SEARCH -> R.string.tab_search
        Tab.LIST -> R.string.tab_list
    }

@Composable
fun MainScreen(services: AppServices, onLogin: () -> Unit) {
    val navigator = rememberNavigator()
    val entries = navigator.stacks.mapValues { (tab, stack) ->
        rememberDecoratedNavEntries(
            stack,
            listOf(rememberSaveableStateHolderNavEntryDecorator(), rememberViewModelStoreNavEntryDecorator()),
        ) { route -> NavEntry(route, contentKey = "$tab $route") { RouteScreen(it, services, navigator, onLogin) } }
    }
    Scaffold(
        contentWindowInsets = WindowInsets(0),
        bottomBar = {
            NavigationBar {
                Tab.entries.forEach { tab ->
                    NavigationBarItem(
                        selected = navigator.tab == tab,
                        onClick = { navigator.select(tab) },
                        icon = { Icon(tab.icon, contentDescription = null) },
                        label = { Text(stringResource(tab.title)) },
                    )
                }
            }
        },
    ) { padding ->
        val home = entries.getValue(Tab.HOME)
        NavDisplay(
            entries = if (navigator.tab == Tab.HOME) home else home + entries.getValue(navigator.tab),
            modifier = Modifier.padding(padding).consumeWindowInsets(padding),
            onBack = navigator::back,
        )
    }
}

@Composable
private fun RouteScreen(route: NavKey, services: AppServices, navigator: Navigator, onLogin: () -> Unit) {
    val openSeries = { id: Int -> navigator.open(SeriesRoute(id)) }
    val openEpisode = { id: Int -> navigator.open(EpisodeRoute(id)) }
    when (route) {
        HomeRoute -> HomeScreen(
            services = services,
            onSeries = openSeries,
            onEpisode = openEpisode,
            onProfile = { navigator.open(ProfileRoute) },
            onLogin = onLogin,
        )

        ProfileRoute -> ProfileScreen(services, navigator::back)

        SearchRoute -> SearchScreen(services, openSeries)

        ListRoute ->
            if (services.session.isSignedIn) ListScreen(services, openSeries) else GuestListScreen(onLogin)

        is SeriesRoute -> SeriesScreen(services, route.id, openEpisode, navigator::back)

        is EpisodeRoute -> EpisodeScreen(
            services = services,
            episodeId = route.id,
            onSeries = openSeries,
            onOtherEpisode = { navigator.openInstead(EpisodeRoute(it)) },
            onBack = navigator::back,
        )
    }
}
