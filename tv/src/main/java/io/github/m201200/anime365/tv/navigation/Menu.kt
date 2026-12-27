package io.github.m201200.anime365.tv.navigation

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Border
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.Icon
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.NavigationDrawerScope
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import io.github.m201200.anime365.shared.Palette
import io.github.m201200.anime365.shared.R as SharedR
import io.github.m201200.anime365.tv.components.focusBorderWidth
import io.github.m201200.anime365.tv.components.icon
import io.github.m201200.anime365.tv.components.screenEdge

private val menuPadding = 12.dp
private val closedItemWidth = 56.dp
private val openItemWidth = 224.dp
internal val closedMenuWidth = closedItemWidth + menuPadding * 2

private val scrolledPages = listOf(Page.HOME, Page.CATALOG, Page.LIST)

private val Page.icon: ImageVector
    get() = when (this) {
        Page.HOME -> Icons.Default.Home
        Page.CATALOG -> Icons.Default.Search
        Page.LIST -> Icons.AutoMirrored.Filled.List
        Page.SETTINGS -> Icons.Default.Settings
        else -> Icons.Default.Person
    }

@Composable
internal fun NavigationDrawerScope.Menu(
    selected: Page,
    expanded: Page,
    isSignedIn: Boolean,
    isHiddenWhenClosed: Boolean,
    isRequested: () -> Boolean,
    onFocus: (Page) -> Unit,
    onEnter: () -> Unit,
    onClose: () -> Unit,
    onClick: (Page) -> Unit,
    onUpdate: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    var isUpdateFocused by remember { mutableStateOf(false) }
    val focusRequesters = remember { Page.entries.associateWith { FocusRequester() } }
    val itemModifier = { page: Page ->
        Modifier
            .focusRequester(focusRequesters.getValue(page))
            .onFocusChanged { if (it.isFocused) onFocus(page) }
            .onPreviewKeyEvent { event ->
                val oppositeEnd = when {
                    page == Page.HOME && event.key == Key.DirectionUp -> Page.SETTINGS
                    page == Page.SETTINGS && event.key == Key.DirectionDown -> Page.HOME
                    else -> return@onPreviewKeyEvent false
                }
                if (event.type == KeyEventType.KeyDown && event.nativeKeyEvent.repeatCount == 0) {
                    focusRequesters.getValue(oppositeEnd).requestFocus()
                }
                true
            }
    }
    val width by animateDpAsState(if (hasFocus) openItemWidth else closedItemWidth)
    val hiddenWidth by animateDpAsState(if (isHiddenWhenClosed && !hasFocus) closedMenuWidth else 0.dp)
    Column(
        modifier
            .offset { IntOffset(-hiddenWidth.roundToPx(), 0) }
            .fillMaxHeight()
            .background(Palette.bar)
            .padding(horizontal = menuPadding, vertical = screenEdge)
            .onPreviewKeyEvent { event ->
                val action = when (event.key) {
                    Key.DirectionRight -> onUpdate.takeIf { isUpdateFocused } ?: onEnter
                    Key.DirectionLeft -> onClose
                    else -> return@onPreviewKeyEvent false
                }
                if (event.type == KeyEventType.KeyDown && event.nativeKeyEvent.repeatCount == 0) action()
                true
            }
            .focusProperties {
                this.onEnter = {
                    if (requestedFocusDirection == FocusDirection.Left || isRequested()) {
                        focusRequesters.getValue(selected).requestFocus()
                    } else {
                        cancelFocusChange()
                    }
                }
            }
            .focusGroup(),
        Arrangement.spacedBy(8.dp),
    ) {
        Image(
            painterResource(SharedR.drawable.logo),
            contentDescription = null,
            Modifier.padding(bottom = 8.dp).width(closedItemWidth),
        )
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), Arrangement.spacedBy(8.dp)) {
            scrolledPages.forEach { page ->
                if (page != scrolledPages.first()) Separator(width)
                TopItem(page, width, page == selected.top, onClick, itemModifier(page))
                if (page == expanded) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Page.entries.filter {
                            it.parent == page && (isSignedIn || !it.needsAccount)
                        }.forEach { subPage ->
                            SubItem(
                                icon = checkNotNull(subPage.section?.icon ?: subPage.status?.icon),
                                title = stringResource(subPage.title),
                                width = width,
                                isSelected = subPage == selected,
                                onClick = { onClick(subPage) },
                                modifier = itemModifier(subPage),
                            )
                        }
                    }
                }
            }
        }
        Separator(width)
        if (onUpdate != null) {
            MenuItem(
                icon = painterResource(SharedR.drawable.update),
                iconSize = 20.dp,
                title = stringResource(SharedR.string.update_action),
                textStyle = MaterialTheme.typography.titleSmall,
                isSelected = false,
                containerColor = Color.Transparent,
                contentColor = Palette.accent,
                onClick = onUpdate,
                modifier = Modifier
                    .onFocusChanged { isUpdateFocused = it.isFocused }
                    .width(width)
                    .height(40.dp),
            )
        }
        listOf(if (isSignedIn) Page.PROFILE else Page.LOGIN, Page.SETTINGS).forEach { page ->
            TopItem(page, width, page == selected, onClick, itemModifier(page))
        }
    }
}

@Composable
private fun Separator(width: Dp) = Box(Modifier.width(width).height(1.dp).background(Palette.raised))

@Composable
private fun NavigationDrawerScope.TopItem(
    page: Page,
    width: Dp,
    isSelected: Boolean,
    onClick: (Page) -> Unit,
    modifier: Modifier,
) = MenuItem(
    icon = rememberVectorPainter(page.icon),
    iconSize = 20.dp,
    title = stringResource(page.title),
    textStyle = MaterialTheme.typography.titleSmall,
    isSelected = isSelected,
    containerColor = if (isSelected) Palette.brand else Color.Transparent,
    contentColor = if (isSelected || hasFocus) MaterialTheme.colorScheme.onSurface else Palette.secondaryText,
    onClick = { onClick(page) },
    modifier = modifier.width(width).height(40.dp),
)

@Composable
private fun NavigationDrawerScope.SubItem(
    @DrawableRes icon: Int,
    title: String,
    width: Dp,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier,
) = MenuItem(
    icon = painterResource(icon),
    iconSize = 16.dp,
    title = title,
    textStyle = MaterialTheme.typography.bodyMedium,
    isSelected = isSelected,
    containerColor = Color.Transparent,
    contentColor = with(MaterialTheme.colorScheme) { if (isSelected) primary else onSurfaceVariant },
    onClick = onClick,
    modifier = modifier.width(width).height(32.dp),
)

@Composable
private fun NavigationDrawerScope.MenuItem(
    icon: Painter,
    iconSize: Dp,
    title: String,
    textStyle: TextStyle,
    isSelected: Boolean,
    containerColor: Color,
    contentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val shape = MaterialTheme.shapes.small
    val isFilled = containerColor != Color.Transparent
    val focusedColor = if (isFilled) containerColor else Palette.focused
    val focusBorder = BorderStroke(focusBorderWidth, if (isFilled) colors.onSurface else colors.primary)
    Surface(
        onClick = onClick,
        modifier = modifier.semantics { selected = isSelected },
        shape = ClickableSurfaceDefaults.shape(shape),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = containerColor,
            contentColor = contentColor,
            focusedContainerColor = focusedColor,
            focusedContentColor = colors.onSurface,
            pressedContainerColor = focusedColor,
            pressedContentColor = colors.onSurface,
        ),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1f),
        border = ClickableSurfaceDefaults.border(
            focusedBorder = Border(focusBorder, inset = -focusBorderWidth / 2, shape = shape),
        ),
    ) {
        Row(Modifier.align(Alignment.CenterStart), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.width(closedItemWidth), contentAlignment = Alignment.Center) {
                Icon(icon, contentDescription = null, Modifier.size(iconSize))
            }
            if (hasFocus) Text(title, softWrap = false, maxLines = 1, style = textStyle)
        }
    }
}
