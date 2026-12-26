package io.github.m201200.anime365.tv.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Border
import androidx.tv.material3.Icon
import androidx.tv.material3.ListItem
import androidx.tv.material3.ListItemDefaults
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import io.github.m201200.anime365.shared.Palette
import io.github.m201200.anime365.shared.R

internal val detailsWidth = 440.dp
internal val detailsInset = 16.dp

@Composable
internal fun DetailsRow(
    title: String,
    onClick: () -> Unit,
    details: (@Composable () -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
) {
    val scheme = MaterialTheme.colorScheme
    val shape = MaterialTheme.shapes.small
    ListItem(
        selected = false,
        onClick = onClick,
        headlineContent = { Text(title) },
        supportingContent = details,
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
            focusedBorder = Border(BorderStroke(focusBorderWidth, scheme.primary), shape = shape),
        ),
    )
}

@Composable
internal fun ExternalLinkIcon() {
    Icon(painterResource(R.drawable.external_link), contentDescription = null, Modifier.size(18.dp))
}
