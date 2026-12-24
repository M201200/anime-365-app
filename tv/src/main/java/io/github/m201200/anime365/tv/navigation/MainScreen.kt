package io.github.m201200.anime365.tv.navigation

import androidx.activity.compose.BackHandler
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.rememberDecoratedNavEntries
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.tv.material3.DrawerValue
import androidx.tv.material3.ModalNavigationDrawer
import androidx.tv.material3.rememberDrawerState
import io.github.m201200.anime365.shared.AppServices
import io.github.m201200.anime365.shared.R
import io.github.m201200.anime365.tv.components.Message
import io.github.m201200.anime365.tv.components.MessageWithButton
import io.github.m201200.anime365.tv.home.HomeScreen
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private const val TAB_SWITCH_DELAY_MS = 300L

@Composable
fun MainScreen(services: AppServices, onLogin: () -> Unit) {
    val isSignedIn = services.session.isSignedIn
    var tab by rememberSaveable { mutableStateOf(Tab.HOME) }
    var focusedTab by remember { mutableStateOf(tab) }
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val isMenuOpen = drawerState.currentValue == DrawerValue.Open
    val tabFocus = remember { Tab.entries.associateWith { FocusRequester() } }
    val screenFocus = remember { FocusRequester() }
    val scope = rememberCoroutineScope()
    val tabEntries = Tab.entries.associateWith { entryTab ->
        rememberDecoratedNavEntries(
            listOf<NavKey>(entryTab),
            listOf(rememberSaveableStateHolderNavEntryDecorator(), rememberViewModelStoreNavEntryDecorator()),
        ) { key ->
            NavEntry(key) { TabScreen(entryTab, services, onLogin) }
        }
    }

    fun enter(chosen: Tab) {
        tab = chosen
        scope.launch {
            repeat(2) { withFrameNanos {} }
            screenFocus.requestFocus()
        }
    }

    LaunchedEffect(Unit) { screenFocus.requestFocus() }
    LaunchedEffect(focusedTab) {
        delay(TAB_SWITCH_DELAY_MS)
        tab = focusedTab
    }
    BackHandler(enabled = !isMenuOpen || tab != Tab.HOME) {
        if (isMenuOpen) tab = Tab.HOME
        tabFocus.getValue(tab).requestFocus()
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            Menu(
                selected = tab,
                isSignedIn = isSignedIn,
                focusRequesters = tabFocus,
                onFocus = { focusedTab = it },
                onEnter = { enter(focusedTab) },
                onClick = { if (it == Tab.ACCOUNT && !isSignedIn) onLogin() else enter(it) },
            )
        },
    ) {
        Box(Modifier.fillMaxSize().padding(start = closedMenuWidth).focusRequester(screenFocus).focusGroup()) {
            tabEntries.getValue(tab).last().Content()
        }
    }
}

@Composable
private fun TabScreen(tab: Tab, services: AppServices, onLogin: () -> Unit) {
    if (tab == Tab.HOME) {
        HomeScreen(services, onSeries = {}, onEpisode = {})
        return
    }
    Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
        if (tab == Tab.CATALOG || services.session.isSignedIn) {
            Message(stringResource(R.string.screen_in_progress))
        } else {
            MessageWithButton(
                stringResource(if (tab == Tab.LIST) R.string.list_guest else R.string.player_guest),
                stringResource(R.string.login_action),
                onLogin,
            )
        }
    }
}
