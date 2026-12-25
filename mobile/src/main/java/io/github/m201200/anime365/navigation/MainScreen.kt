package io.github.m201200.anime365.navigation

import androidx.annotation.StringRes
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalRippleConfiguration
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.rememberViewModelStoreOwner
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.rememberDecoratedNavEntries
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import androidx.navigation3.ui.defaultPopTransitionSpec
import io.github.m201200.anime365.catalog.CatalogScreen
import io.github.m201200.anime365.components.SystemButtonsBackground
import io.github.m201200.anime365.components.hasSideRail
import io.github.m201200.anime365.components.isTabletSize
import io.github.m201200.anime365.components.sideInsetsPadding
import io.github.m201200.anime365.core.CatalogFilters
import io.github.m201200.anime365.core.seasonFilters
import io.github.m201200.anime365.downloads.DownloadAllScreen
import io.github.m201200.anime365.downloads.DownloadsScreen
import io.github.m201200.anime365.episode.EpisodeScreen
import io.github.m201200.anime365.home.HomeScreen
import io.github.m201200.anime365.home.OngoingScreen
import io.github.m201200.anime365.home.RecentScreen
import io.github.m201200.anime365.home.WatchNextScreen
import io.github.m201200.anime365.list.GuestListScreen
import io.github.m201200.anime365.list.ListScreen
import io.github.m201200.anime365.profile.ProfileScreen
import io.github.m201200.anime365.series.SeriesScreen
import io.github.m201200.anime365.shared.AppServices
import io.github.m201200.anime365.shared.Palette
import io.github.m201200.anime365.shared.R
import io.github.m201200.anime365.updates.UpdateDialog

private val fadeBack = defaultPopTransitionSpec<NavKey>()
private const val EPISODE_ENTRY = "episode"
private val tabHighlight = DpSize(56.dp, 32.dp)

private val Tab.icon: ImageVector
    get() = when (this) {
        Tab.HOME -> Icons.Default.Home
        Tab.CATALOG -> Icons.Default.Search
        Tab.LIST -> Icons.AutoMirrored.Filled.List
    }

@get:StringRes
private val Tab.title: Int
    get() = when (this) {
        Tab.HOME -> R.string.tab_home
        Tab.CATALOG -> R.string.tab_catalog
        Tab.LIST -> R.string.tab_list
    }

@Composable
fun MainScreen(
    services: AppServices,
    onLogin: () -> Unit,
    opensDownloads: Boolean,
    onDownloadsOpened: () -> Unit,
) {
    val navigator = rememberNavigator()
    LaunchedEffect(opensDownloads) {
        if (!opensDownloads) return@LaunchedEffect
        if (services.session.isSignedIn) navigator.open(DownloadsRoute)
        onDownloadsOpened()
    }
    val homeOwner = rememberViewModelStoreOwner()
    val tabEntries by rememberUpdatedState(
        Tab.entries.associateWith { tab ->
            rememberDecoratedNavEntries(
                listOf<NavKey>(tab),
                listOf(rememberSaveableStateHolderNavEntryDecorator(), rememberViewModelStoreNavEntryDecorator()),
            ) { key ->
                NavEntry(key) { TabScreen(tab, services, homeOwner, navigator, onLogin) }
            }
        },
    )
    NavDisplay(
        backStack = navigator.screens,
        onBack = navigator::back,
        entryDecorators = listOf(
            rememberSaveableStateHolderNavEntryDecorator(),
            rememberViewModelStoreNavEntryDecorator(),
        ),
        predictivePopTransitionSpec = { fadeBack() },
    ) { route ->
        if (route is EpisodeRoute) {
            NavEntry(route, EPISODE_ENTRY) {
                Box {
                    RouteScreen(it, services, homeOwner, navigator)
                    SystemButtonsBackground()
                }
            }
        } else {
            NavEntry(route) {
                if (it == TabsRoute) {
                    TabsScreen(services, navigator, tabEntries, onLogin)
                } else {
                    Box(Modifier.sideInsetsPadding()) {
                        RouteScreen(it, services, homeOwner, navigator)
                        SystemButtonsBackground()
                    }
                }
            }
        }
    }
    UpdateDialog(services)
}

@Composable
private fun TabsScreen(
    services: AppServices,
    navigator: Navigator,
    entries: Map<Tab, List<NavEntry<NavKey>>>,
    onLogin: () -> Unit,
) {
    val isSignedIn = services.session.isSignedIn
    val hasRail = hasSideRail()
    val railInsets = WindowInsets.systemBars.union(WindowInsets.displayCutout)
    Scaffold(
        contentWindowInsets = WindowInsets(0),
        bottomBar = { if (!hasRail) TabsBar(navigator.tab, navigator::select) },
    ) { padding ->
        val home = entries.getValue(Tab.HOME)
        Row(Modifier.padding(padding).consumeWindowInsets(padding)) {
            if (hasRail) {
                TabsRail(
                    selected = navigator.tab,
                    isSignedIn = isSignedIn,
                    onSelect = navigator::select,
                    onAccount = if (isSignedIn) ({ navigator.open(ProfileRoute) }) else onLogin,
                    onUpdate = services.updates.takeIf { it.available != null }?.let { it::open },
                    onDownloads = if (isSignedIn) ({ navigator.open(DownloadsRoute) }) else null,
                    insets = railInsets.only(WindowInsetsSides.Vertical + WindowInsetsSides.Start),
                )
            }
            NavDisplay(
                entries = if (navigator.tab == Tab.HOME) home else home + entries.getValue(navigator.tab),
                modifier = Modifier
                    .weight(1f)
                    .consumeWindowInsets(if (hasRail) railInsets.only(WindowInsetsSides.Start) else WindowInsets(0))
                    .sideInsetsPadding(),
                predictivePopTransitionSpec = { fadeBack() },
                onBack = { navigator.select(Tab.HOME) },
            )
        }
    }
}

@Composable
internal fun TabsRail(
    selected: Tab,
    isSignedIn: Boolean,
    onSelect: (Tab) -> Unit,
    onAccount: () -> Unit,
    onUpdate: (() -> Unit)?,
    onDownloads: (() -> Unit)?,
    insets: WindowInsets = WindowInsets(0),
) {
    val colors = NavigationRailItemDefaults.colors(indicatorColor = Color.Transparent)
    CompositionLocalProvider(LocalRippleConfiguration provides null) {
        NavigationRail(containerColor = Palette.bar, windowInsets = insets) {
            if (isTabletSize()) {
                Image(
                    painterResource(R.drawable.logo),
                    stringResource(R.string.app_name),
                    Modifier.padding(top = 16.dp, bottom = 24.dp).width(56.dp),
                )
            }
            Tab.entries.forEach { tab ->
                NavigationRailItem(
                    selected = selected == tab,
                    onClick = { onSelect(tab) },
                    icon = { TabIcon(tab, selected == tab) },
                    label = { Text(stringResource(tab.title)) },
                    colors = colors,
                )
            }
            Spacer(Modifier.weight(1f))
            if (onUpdate != null && isTabletSize()) {
                NavigationRailItem(
                    selected = false,
                    onClick = onUpdate,
                    icon = { Icon(painterResource(R.drawable.update), contentDescription = null) },
                    label = { Text(stringResource(R.string.update_action)) },
                    colors = NavigationRailItemDefaults.colors(
                        indicatorColor = Color.Transparent,
                        unselectedIconColor = Palette.accent,
                    ),
                )
            }
            if (onDownloads != null) {
                NavigationRailItem(
                    selected = false,
                    onClick = onDownloads,
                    icon = { Icon(painterResource(R.drawable.download), contentDescription = null) },
                    label = { Text(stringResource(R.string.downloads)) },
                    colors = colors,
                )
            }
            NavigationRailItem(
                selected = false,
                onClick = onAccount,
                icon = { Icon(Icons.Default.Person, contentDescription = null) },
                label = { Text(stringResource(if (isSignedIn) R.string.profile else R.string.login_action)) },
                colors = colors,
            )
        }
    }
}

@Composable
internal fun TabsBar(selected: Tab, onSelect: (Tab) -> Unit) {
    CompositionLocalProvider(LocalRippleConfiguration provides null) {
        NavigationBar(containerColor = Palette.bar) {
            Tab.entries.forEach { tab ->
                NavigationBarItem(
                    selected = selected == tab,
                    onClick = { onSelect(tab) },
                    icon = { TabIcon(tab, selected == tab) },
                    label = { Text(stringResource(tab.title)) },
                    colors = NavigationBarItemDefaults.colors(indicatorColor = Color.Transparent),
                )
            }
        }
    }
}

@Composable
private fun TabIcon(tab: Tab, isSelected: Boolean) {
    val progress by animateFloatAsState(if (isSelected) 1f else 0f)
    val color = MaterialTheme.colorScheme.secondaryContainer
    val corner = MaterialTheme.shapes.small.topStart
    Icon(
        tab.icon,
        contentDescription = null,
        Modifier.drawBehind {
            val highlight = Size(tabHighlight.width.toPx() * progress, tabHighlight.height.toPx())
            drawRoundRect(
                color = color,
                topLeft = Offset(center.x - highlight.width / 2, center.y - highlight.height / 2),
                size = highlight,
                cornerRadius = CornerRadius(corner.toPx(highlight, this)),
            )
        },
    )
}

@Composable
private fun TabScreen(
    tab: Tab,
    services: AppServices,
    homeOwner: ViewModelStoreOwner,
    navigator: Navigator,
    onLogin: () -> Unit,
) {
    val openSeries = { id: Int -> navigator.open(SeriesRoute(id)) }
    when (tab) {
        Tab.HOME -> HomeScreen(
            services = services,
            homeOwner = homeOwner,
            onSeries = openSeries,
            onEpisode = { navigator.open(EpisodeRoute(it)) },
            onAllWatchNext = { navigator.open(WatchNextRoute) },
            onAllOngoing = { navigator.open(OngoingRoute) },
            onAllRecent = { navigator.open(RecentRoute) },
            onProfile = { navigator.open(ProfileRoute) },
            onDownloads = { navigator.open(DownloadsRoute) },
            onLogin = onLogin,
        )

        Tab.CATALOG -> CatalogScreen(services, openSeries)

        Tab.LIST ->
            if (services.session.isSignedIn) ListScreen(services, openSeries) else GuestListScreen(onLogin)
    }
}

@Composable
private fun RouteScreen(route: NavKey, services: AppServices, homeOwner: ViewModelStoreOwner, navigator: Navigator) {
    val openSeries = { id: Int -> navigator.open(SeriesRoute(id)) }
    when (route) {
        ProfileRoute -> ProfileScreen(services, navigator::back)

        DownloadsRoute -> DownloadsScreen(services, { navigator.open(EpisodeRoute(it)) }, navigator::back)

        is DownloadAllRoute -> DownloadAllScreen(
            services = services,
            seriesId = route.seriesId,
            onAdded = { navigator.openInstead(DownloadsRoute) },
            onBack = navigator::back,
        )

        WatchNextRoute ->
            WatchNextScreen(services, homeOwner, { navigator.open(EpisodeRoute(it)) }, navigator::back)

        OngoingRoute -> OngoingScreen(services, homeOwner, openSeries, navigator::back)

        RecentRoute ->
            RecentScreen(services, homeOwner, { navigator.open(EpisodeRoute(it)) }, navigator::back)

        is GenreRoute ->
            CatalogScreen(services, openSeries, CatalogFilters(genres = setOf(route.id)), navigator::back)

        is SeasonRoute ->
            CatalogScreen(services, openSeries, seasonFilters(route.title) ?: CatalogFilters(), navigator::back)

        is SeriesRoute -> SeriesScreen(
            services = services,
            id = route.id,
            onEpisode = { navigator.open(EpisodeRoute(it)) },
            onGenre = { navigator.open(GenreRoute(it)) },
            onSeason = { navigator.open(SeasonRoute(it)) },
            onDownloadAll = { navigator.open(DownloadAllRoute(route.id)) },
            onBack = navigator::back,
        )

        is EpisodeRoute -> EpisodeScreen(
            services = services,
            episodeId = route.id,
            onSeries = { navigator.openInstead(SeriesRoute(it)) },
            onOtherEpisode = { navigator.open(EpisodeRoute(it)) },
            onDownloads = { navigator.open(DownloadsRoute) },
            onBack = navigator::back,
        )
    }
}
