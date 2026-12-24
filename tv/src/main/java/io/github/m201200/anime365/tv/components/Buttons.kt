package io.github.m201200.anime365.tv.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.tv.material3.Border
import androidx.tv.material3.Button
import androidx.tv.material3.ButtonColors
import androidx.tv.material3.ButtonDefaults
import androidx.tv.material3.MaterialTheme

private const val FOCUSED_BUTTON_SCALE = 1.04f

@Composable
fun MainButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable RowScope.() -> Unit,
) = PlainButton(
    onClick = onClick,
    modifier = modifier,
    enabled = enabled,
    colors = ButtonDefaults.colors(
        containerColor = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
    ),
    content = content,
)

@Composable
fun ghostButtonColors(contentColor: Color = MaterialTheme.colorScheme.onSurface): ButtonColors = ButtonDefaults.colors(
    containerColor = Color.Transparent,
    contentColor = contentColor,
    disabledContainerColor = Color.Transparent,
)

@Composable
fun PlainButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    colors: ButtonColors = ButtonDefaults.colors(),
    border: BorderStroke? = null,
    contentPadding: PaddingValues = ButtonDefaults.ContentPadding,
    content: @Composable RowScope.() -> Unit,
) {
    val shape = MaterialTheme.shapes.small
    val disabledFocus = Border(BorderStroke(focusBorderWidth, MaterialTheme.colorScheme.primary), shape = shape)
    Button(
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        scale = ButtonDefaults.scale(focusedScale = FOCUSED_BUTTON_SCALE),
        shape = ButtonDefaults.shape(shape),
        colors = colors,
        border = ButtonDefaults.border(
            border = if (border == null) Border.None else Border(border, shape = shape),
            focusedBorder = Border.None,
            focusedDisabledBorder = disabledFocus,
        ),
        contentPadding = contentPadding,
        content = content,
    )
}
