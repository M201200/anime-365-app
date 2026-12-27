package io.github.m201200.anime365.tv.navigation

import android.os.SystemClock
import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.rememberDecoratedNavEntries
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.tv.material3.DrawerState
import androidx.tv.material3.DrawerValue
import androidx.tv.material3.ModalNavigationDrawer
import io.github.m201200.anime365.core.CatalogFilters
import io.github.m201200.anime365.core.genreFilters
import io.github.m201200.anime365.core.seasonFilters
import io.github.m201200.anime365.shared.AppServices
import io.github.m201200.anime365.shared.R
import io.github.m201200.anime365.shared.updates.isBusy
import io.github.m201200.anime365.tv.catalog.CatalogScreen
import io.github.m201200.anime365.tv.components.ConfirmDialog
import io.github.m201200.anime365.tv.components.LocalContentStart
import io.github.m201200.anime365.tv.components.MessageWithButton
import io.github.m201200.anime365.tv.components.contentStart
import io.github.m201200.anime365.tv.episode.EpisodeScreen
import io.github.m201200.anime365.tv.home.HomeScreen
import io.github.m201200.anime365.tv.launcher.LauncherRows
import io.github.m201200.anime365.tv.list.ListScreen
import io.github.m201200.anime365.tv.profile.ProfileScreen
import io.github.m201200.anime365.tv.series.SeriesScreen
import io.github.m201200.anime365.tv.series.screenSide
import io.github.m201200.anime365.tv.settings.SettingsScreen
import io.github.m201200.anime365.tv.updates.UpdateDialog
import kotlinx.coroutines.launch

private const val EPISODE_ENTRY = "episode"

@Composable
fun MainScreen(
    services: AppServices,
    launcherRows: LauncherRows,
    chosenEpisode: Int?,
    onEpisodeOpened: () -> Unit,
    onLogin: () -> Unit,
) {
    val settings = services.settings
    val isSignedIn = services.session.isSignedIn
    var page by rememberSaveable { mutableStateOf(Page.HOME) }
    var focusedPage by remember { mutableStateOf(page) }
    val drawerState = remember { DrawerState(DrawerValue.Closed) }
    val isMenuOpen = drawerState.currentValue == DrawerValue.Open
    var isMenuRequested by remember { mutableStateOf(false) }
    var isOpenedFromHome by rememberSaveable { mutableStateOf(false) }
    val menuFocus = remember { FocusRequester() }
    val screenFocus = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current
    val scope = rememberCoroutineScope()
    var isEntering by remember { mutableStateOf(false) }
    var isExiting by rememberSaveable { mutableStateOf(false) }
    val activity = LocalActivity.current
    val opened = rememberNavBackStack()
    val openedFocus = remember { FocusRequester() }

    fun open(chosen: Page) {
        page = chosen
        focusedPage = chosen
    }

    fun enter(chosen: Page) {
        open(chosen)
        isEntering = true
        scope.launch {
            repeat(2) { withFrameNanos {} }
            screenFocus.requestFocus()
            isEntering = false
        }
    }

    fun openFromHome(chosen: Page) {
        isOpenedFromHome = true
        enter(chosen)
    }

    fun openMenu() {
        isMenuRequested = true
        menuFocus.requestFocus()
        isMenuRequested = false
    }

    fun choose(chosen: Page) {
        isOpenedFromHome = false
        if (chosen == Page.LOGIN) onLogin() else enter(chosen)
    }

    fun openRoute(route: NavKey) {
        if (route is EpisodeRoute) opened.removeAll { it is EpisodeRoute }
        val index = opened.indexOf(route)
        if (index < 0) opened.add(route)
        while (index >= 0 && opened.lastIndex > index) opened.removeAt(opened.lastIndex)
    }

    fun putSeriesBehindEpisode(id: Int) {
        val route = SeriesRoute(id)
        if (opened.lastOrNull() !is EpisodeRoute || opened.getOrNull(opened.lastIndex - 1) == route) return
        opened.remove(route)
        opened.add(opened.lastIndex, route)
    }

    val openSeries = { id: Int -> openRoute(SeriesRoute(id)) }
    val openEpisode = { id: Int -> openRoute(EpisodeRoute(id)) }

    val pageEntries = Page.entries.filter { it.parent == null }.associateWith { topPage ->
        rememberDecoratedNavEntries(
            listOf<NavKey>(topPage),
            listOf(rememberSaveableStateHolderNavEntryDecorator(), rememberViewModelStoreNavEntryDecorator()),
        ) { key ->
            NavEntry(key) {
                PageScreen(page, services, ::openFromHome, openSeries, openEpisode, onLogin)
            }
        }
    }
    val openedEntries = rememberDecoratedNavEntries(
        opened,
        listOf(rememberSaveableStateHolderNavEntryDecorator(), rememberViewModelStoreNavEntryDecorator()),
    ) { route ->
        if (route is EpisodeRoute) {
            NavEntry(route, EPISODE_ENTRY) {
                EpisodeScreen(
                    services = services,
                    route = route,
                    onSeriesKnown = ::putSeriesBehindEpisode,
                    onWatched = launcherRows::saveWatched,
                    onEpisode = openEpisode,
                    onLogin = onLogin,
                )
            }
        } else {
            NavEntry(route) {
                when (it) {
                    is SeriesRoute -> SeriesScreen(
                        services = services,
                        id = it.id,
                        onEpisode = openEpisode,
                        onGenre = { genre -> openRoute(GenreRoute(genre.id, genre.title)) },
                        onSeason = { title -> openRoute(SeasonRoute(title)) },
                    )

                    is GenreRoute -> OpenedCatalog(services, genreFilters(it.id, it.title), openSeries)

                    is SeasonRoute ->
                        OpenedCatalog(services, seasonFilters(it.title) ?: CatalogFilters(), openSeries)
                }
            }
        }
    }
    val openedEntry = openedEntries.lastOrNull()

    LaunchedEffect(chosenEpisode) {
        if (chosenEpisode == null) return@LaunchedEffect
        isExiting = false
        if (!services.updates.stage.isBusy) services.updates.close()
        openRoute(EpisodeRoute(chosenEpisode, resumedAt = SystemClock.elapsedRealtime()))
        onEpisodeOpened()
    }
    LaunchedEffect(openedEntry?.contentKey) {
        withFrameNanos {}
        when {
            openedEntry != null -> openedFocus.requestFocus()

            settings.isMenuIntroduced -> screenFocus.requestFocus()

            else -> {
                settings.isMenuIntroduced = true
                if (settings.showsClosedMenu) screenFocus.requestFocus() else openMenu()
            }
        }
    }
    LaunchedEffect(isSignedIn) {
        if (!isSignedIn && page.needsAccount) open(page.top)
    }
    BackHandler {
        when {
            opened.isNotEmpty() -> opened.removeAt(opened.lastIndex)
            isMenuOpen -> isExiting = true
            page.section != null && isOpenedFromHome -> enter(Page.HOME)
            else -> openMenu()
        }
    }
    if (isExiting) {
        ConfirmDialog(
            question = R.string.exit_question,
            action = R.string.exit,
            onConfirm = { activity?.finish() },
            onDismiss = { isExiting = false },
        )
    }

    UpdateDialog(services.updates)

    if (openedEntry != null) {
        Box(Modifier.fillMaxSize().focusRequester(openedFocus).focusGroup()) { openedEntry.Content() }
        return
    }
    ModalNavigationDrawer(
        modifier = Modifier.onPreviewKeyEvent { isEntering },
        drawerState = drawerState,
        drawerContent = {
            Menu(
                selected = page,
                expanded = focusedPage.top,
                isSignedIn = isSignedIn,
                isHiddenWhenClosed = !settings.showsClosedMenu,
                isRequested = { isMenuRequested },
                modifier = Modifier.focusRequester(menuFocus),
                onFocus = { focusedPage = it },
                onEnter = { choose(focusedPage) },
                onClose = { enter(page) },
                onClick = ::choose,
                onUpdate = services.updates.takeIf { it.available != null }?.let { it::open },
            )
        },
    ) {
        CompositionLocalProvider(
            LocalContentStart provides if (settings.showsClosedMenu) contentStart else 24.dp,
        ) {
            Box(
                Modifier
                    .fillMaxSize()
                    .padding(start = if (settings.showsClosedMenu) closedMenuWidth else 0.dp)
                    .onKeyEvent {
                        val isLeft = it.type == KeyEventType.KeyDown && it.key == Key.DirectionLeft
                        if (isLeft && !focusManager.moveFocus(FocusDirection.Left)) openMenu()
                        isLeft
                    }
                    .focusRequester(screenFocus)
                    .focusGroup(),
            ) {
                pageEntries.getValue(page.top).last().Content()
            }
        }
    }
}

@Composable
private fun OpenedCatalog(services: AppServices, filters: CatalogFilters, onSeries: (Int) -> Unit) {
    CompositionLocalProvider(LocalContentStart provides screenSide) { CatalogScreen(services, onSeries, filters) }
}

@Composable
private fun PageScreen(
    page: Page,
    services: AppServices,
    onPage: (Page) -> Unit,
    onSeries: (Int) -> Unit,
    onEpisode: (Int) -> Unit,
    onLogin: () -> Unit,
) {
    val isSignedIn = services.session.isSignedIn
    when {
        page.top == Page.HOME -> HomeScreen(
            services = services,
            section = page.section,
            onSection = { section -> onPage(Page.entries.first { it.section == section }) },
            onSeries = onSeries,
            onEpisode = onEpisode,
        )

        page == Page.CATALOG -> CatalogScreen(services, onSeries)

        page.top == Page.LIST && isSignedIn -> ListScreen(services, page.status, onSeries)

        page == Page.PROFILE -> ProfileScreen(services)

        page == Page.SETTINGS -> SettingsScreen(services)

        else -> Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
            MessageWithButton(
                stringResource(R.string.list_guest),
                stringResource(R.string.login_action),
                onLogin,
                isCentered = true,
            )
        }
    }
}
