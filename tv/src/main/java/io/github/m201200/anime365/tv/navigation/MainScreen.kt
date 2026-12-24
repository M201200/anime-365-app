package io.github.m201200.anime365.tv.navigation

import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.rememberDecoratedNavEntries
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.tv.material3.DrawerValue
import androidx.tv.material3.ModalNavigationDrawer
import androidx.tv.material3.rememberDrawerState
import io.github.m201200.anime365.shared.AppServices
import io.github.m201200.anime365.shared.R
import io.github.m201200.anime365.tv.components.Message
import io.github.m201200.anime365.tv.components.MessageWithButton
import io.github.m201200.anime365.tv.episode.EpisodeScreen
import io.github.m201200.anime365.tv.home.HomeScreen
import io.github.m201200.anime365.tv.list.ListScreen
import io.github.m201200.anime365.tv.series.SeriesScreen
import kotlinx.coroutines.launch

private const val EPISODE_ENTRY = "episode"

@Composable
fun MainScreen(services: AppServices, onLogin: () -> Unit) {
    val isSignedIn = services.session.isSignedIn
    var page by rememberSaveable { mutableStateOf(Page.HOME) }
    var focusedPage by remember { mutableStateOf(page) }
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val isMenuOpen = drawerState.currentValue == DrawerValue.Open
    var isMenuRequested by remember { mutableStateOf(false) }
    var isOpenedFromHome by rememberSaveable { mutableStateOf(false) }
    val menuFocus = remember { FocusRequester() }
    val screenFocus = remember { FocusRequester() }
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
        if (chosen == Page.ACCOUNT && !isSignedIn) onLogin() else enter(chosen)
    }

    fun openSeries(id: Int) {
        if (opened.lastOrNull() != SeriesRoute(id)) opened.add(SeriesRoute(id))
    }

    fun openEpisode(id: Int) {
        opened.removeAll { it is EpisodeRoute }
        opened.add(EpisodeRoute(id))
    }

    val pageEntries = Page.entries.filter { it.parent == null }.associateWith { topPage ->
        rememberDecoratedNavEntries(
            listOf<NavKey>(topPage),
            listOf(rememberSaveableStateHolderNavEntryDecorator(), rememberViewModelStoreNavEntryDecorator()),
        ) { key ->
            NavEntry(key) {
                PageScreen(page, services, ::openFromHome, ::openSeries, ::openEpisode, onLogin)
            }
        }
    }
    val openedEntries = rememberDecoratedNavEntries(
        opened,
        listOf(rememberSaveableStateHolderNavEntryDecorator(), rememberViewModelStoreNavEntryDecorator()),
    ) { route ->
        if (route is EpisodeRoute) {
            NavEntry(route, EPISODE_ENTRY) {
                EpisodeScreen(services, route.id, ::openEpisode, onLogin)
            }
        } else {
            NavEntry(route) { SeriesScreen(services, (route as SeriesRoute).id, ::openEpisode) }
        }
    }
    val openedEntry = openedEntries.lastOrNull()

    LaunchedEffect(openedEntry?.contentKey) {
        withFrameNanos {}
        (if (openedEntry == null) screenFocus else openedFocus).requestFocus()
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
    if (isExiting) ExitDialog(onExit = { activity?.finish() }, onDismiss = { isExiting = false })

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
                isRequested = { isMenuRequested },
                modifier = Modifier.focusRequester(menuFocus),
                onFocus = { focusedPage = it },
                onEnter = { choose(focusedPage) },
                onClose = { enter(page) },
                onClick = ::choose,
            )
        },
    ) {
        Box(Modifier.fillMaxSize().padding(start = closedMenuWidth).focusRequester(screenFocus).focusGroup()) {
            pageEntries.getValue(page.top).last().Content()
        }
    }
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

        page.top == Page.LIST && isSignedIn -> ListScreen(services, page.status, onSeries)

        else -> Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
            if (page == Page.CATALOG || isSignedIn) {
                Message(stringResource(R.string.screen_in_progress))
            } else {
                MessageWithButton(
                    stringResource(if (page == Page.LIST) R.string.list_guest else R.string.player_guest),
                    stringResource(R.string.login_action),
                    onLogin,
                )
            }
        }
    }
}
