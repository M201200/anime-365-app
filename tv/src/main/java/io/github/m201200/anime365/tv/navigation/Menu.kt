package io.github.m201200.anime365.tv.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.navigation3.runtime.NavKey
import androidx.tv.material3.Icon
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.NavigationDrawerItem
import androidx.tv.material3.NavigationDrawerItemDefaults
import androidx.tv.material3.NavigationDrawerScope
import androidx.tv.material3.Text
import io.github.m201200.anime365.shared.Palette
import io.github.m201200.anime365.shared.R

private val menuPadding = 12.dp
internal val closedMenuWidth = NavigationDrawerItemDefaults.CollapsedDrawerItemWidth + menuPadding * 2

enum class Tab : NavKey {
    HOME,
    CATALOG,
    LIST,
    ACCOUNT,
}

private val Tab.icon: ImageVector
    get() = when (this) {
        Tab.HOME -> Icons.Default.Home
        Tab.CATALOG -> Icons.Default.Search
        Tab.LIST -> Icons.AutoMirrored.Filled.List
        Tab.ACCOUNT -> Icons.Default.Person
    }

private fun Tab.title(isSignedIn: Boolean): Int = when (this) {
    Tab.HOME -> R.string.tab_home
    Tab.CATALOG -> R.string.tab_catalog
    Tab.LIST -> R.string.tab_list
    Tab.ACCOUNT -> if (isSignedIn) R.string.profile else R.string.login_action
}

@Composable
internal fun NavigationDrawerScope.Menu(
    selected: Tab,
    isSignedIn: Boolean,
    focusRequesters: Map<Tab, FocusRequester>,
    onFocus: (Tab) -> Unit,
    onEnter: () -> Unit,
    onClick: (Tab) -> Unit,
) {
    Column(
        Modifier
            .fillMaxHeight()
            .background(Palette.card)
            .padding(horizontal = menuPadding, vertical = 24.dp)
            .onPreviewKeyEvent { event ->
                if (event.key != Key.DirectionRight) return@onPreviewKeyEvent false
                if (event.type == KeyEventType.KeyDown) onEnter()
                true
            }
            .focusProperties { this.onEnter = { focusRequesters.getValue(selected).requestFocus() } }
            .focusGroup(),
        Arrangement.spacedBy(8.dp),
    ) {
        Tab.entries.forEach { tab ->
            if (tab == Tab.ACCOUNT) Spacer(Modifier.weight(1f))
            NavigationDrawerItem(
                selected = tab == selected,
                onClick = { onClick(tab) },
                leadingContent = { Icon(tab.icon, contentDescription = null) },
                modifier = Modifier
                    .focusRequester(focusRequesters.getValue(tab))
                    .onFocusChanged { if (it.isFocused) onFocus(tab) },
                shape = NavigationDrawerItemDefaults.shape(MaterialTheme.shapes.small),
                colors = NavigationDrawerItemDefaults.colors(
                    inactiveContentColor = Palette.secondaryText,
                    selectedContainerColor = Palette.brand,
                ),
            ) { Text(stringResource(tab.title(isSignedIn))) }
        }
    }
}
