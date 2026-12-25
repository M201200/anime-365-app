package io.github.m201200.anime365.tv.series

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Border
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import io.github.m201200.anime365.shared.R
import io.github.m201200.anime365.tv.components.focusBorderWidth

internal val expandableTextInset = 8.dp

@Composable
internal fun ExpandableText(
    title: String,
    text: AnnotatedString,
    maxLines: Int,
    style: TextStyle,
    color: Color,
    modifier: Modifier = Modifier,
    source: String = "",
) {
    var isOpen by remember { mutableStateOf(false) }
    var isLong by remember { mutableStateOf(false) }
    val colors = MaterialTheme.colorScheme
    val shape = MaterialTheme.shapes.small
    Surface(
        onClick = { isOpen = true },
        modifier = modifier.fillMaxWidth().focusProperties { canFocus = isLong },
        shape = ClickableSurfaceDefaults.shape(shape),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = colors.background,
            contentColor = color,
            focusedContainerColor = colors.surfaceVariant,
            focusedContentColor = colors.onSurface,
            pressedContainerColor = colors.surfaceVariant,
            pressedContentColor = colors.onSurface,
        ),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1f),
        border = ClickableSurfaceDefaults.border(
            focusedBorder = Border(BorderStroke(focusBorderWidth, colors.primary), shape = shape),
        ),
    ) {
        Column(Modifier.padding(expandableTextInset), Arrangement.spacedBy(4.dp)) {
            Text(
                text,
                style = style,
                maxLines = maxLines,
                overflow = TextOverflow.Ellipsis,
                onTextLayout = { isLong = it.hasVisualOverflow },
            )
            if (isLong) {
                Text(
                    stringResource(R.string.series_more),
                    color = colors.primary,
                    style = MaterialTheme.typography.labelMedium,
                )
            }
        }
    }
    if (isOpen) TextDialog(title, text, source) { isOpen = false }
}
