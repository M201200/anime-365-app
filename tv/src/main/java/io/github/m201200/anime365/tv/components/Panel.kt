package io.github.m201200.anime365.tv.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.tv.material3.Border
import androidx.tv.material3.DenseListItem
import androidx.tv.material3.Icon
import androidx.tv.material3.ListItemDefaults
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.RadioButton
import androidx.tv.material3.Text
import io.github.m201200.anime365.shared.Palette
import io.github.m201200.anime365.tv.dimming.LocalIdleWatch
import io.github.m201200.anime365.tv.dimming.reportPresses

internal val panelWidth = 360.dp

@Composable
fun SidePanel(title: String, onBack: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    Dialog(onBack, DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        Box(Modifier.fillMaxSize().reportPresses(LocalIdleWatch.current), contentAlignment = Alignment.CenterEnd) {
            Column(
                Modifier
                    .width(panelWidth)
                    .fillMaxHeight()
                    .background(Palette.card)
                    .imePadding()
                    .padding(start = 16.dp, end = 16.dp, top = 24.dp),
            ) {
                PanelTitle(title)
                content()
            }
        }
    }
}

@Composable
fun PanelTitle(title: String) = Text(
    title,
    Modifier.padding(start = 12.dp, bottom = 12.dp),
    style = MaterialTheme.typography.titleLarge,
    maxLines = 2,
    overflow = TextOverflow.Ellipsis,
)

@Composable
fun PanelRow(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    details: String? = null,
    enabled: Boolean = true,
    leading: (@Composable () -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
) {
    val scheme = MaterialTheme.colorScheme
    val shape = MaterialTheme.shapes.small
    DenseListItem(
        selected = false,
        onClick = onClick,
        headlineContent = { Text(text, maxLines = 2, overflow = TextOverflow.Ellipsis) },
        modifier = modifier.fillMaxWidth(),
        enabled = enabled,
        supportingContent = details?.let { { Text(it, maxLines = 1, overflow = TextOverflow.Ellipsis) } },
        leadingContent = leading?.let { { it() } },
        trailingContent = trailing,
        shape = ListItemDefaults.shape(shape),
        colors = ListItemDefaults.colors(
            focusedContainerColor = Palette.focused,
            focusedContentColor = scheme.onSurface,
            pressedContainerColor = Palette.focused,
            pressedContentColor = scheme.onSurface,
        ),
        scale = ListItemDefaults.scale(focusedScale = 1f),
        border = ListItemDefaults.border(
            focusedBorder = Border(BorderStroke(focusBorderWidth, scheme.primary), -focusBorderWidth / 2, shape),
        ),
    )
}

@Composable
fun ChoiceRow(
    text: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    PanelRow(
        text = text,
        onClick = onClick,
        modifier = modifier,
        leading = { RadioButton(isSelected, onClick = null) },
    )
}

@Composable
fun StepRow(text: String, onStep: (Int) -> Unit, details: String? = null, enabled: Boolean = true) {
    PanelRow(
        text = text,
        details = details,
        onClick = {},
        enabled = enabled,
        modifier = Modifier.onPreviewKeyEvent {
            val direction = when (it.key) {
                Key.DirectionLeft -> -1
                Key.DirectionRight -> 1
                else -> return@onPreviewKeyEvent false
            }
            if (enabled && it.type == KeyEventType.KeyDown) onStep(direction)
            true
        },
        leading = { Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = null) },
        trailing = { Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null) },
    )
}
