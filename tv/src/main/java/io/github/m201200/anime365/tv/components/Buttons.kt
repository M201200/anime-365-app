package io.github.m201200.anime365.tv.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.interaction.Interaction
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.tv.material3.Border
import androidx.tv.material3.Button
import androidx.tv.material3.ButtonColors
import androidx.tv.material3.ButtonDefaults
import androidx.tv.material3.MaterialTheme
import io.github.m201200.anime365.shared.Palette
import kotlinx.coroutines.flow.MutableSharedFlow

private const val FOCUSED_BUTTON_SCALE = 1.04f

private class ReplayedInteractions : MutableInteractionSource {
    override val interactions = MutableSharedFlow<Interaction>(replay = 1, extraBufferCapacity = 16)

    override suspend fun emit(interaction: Interaction) = interactions.emit(interaction)

    override fun tryEmit(interaction: Interaction) = interactions.tryEmit(interaction)
}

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
        focusedContainerColor = MaterialTheme.colorScheme.primaryContainer,
        focusedContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        pressedContainerColor = MaterialTheme.colorScheme.primaryContainer,
        pressedContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
    ),
    focusBorderColor = MaterialTheme.colorScheme.onSurface,
    content = content,
)

@Composable
fun plainButtonColors(
    containerColor: Color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.8f),
    contentColor: Color = MaterialTheme.colorScheme.onSurface,
): ButtonColors = ButtonDefaults.colors(
    containerColor = containerColor,
    contentColor = contentColor,
    focusedContainerColor = Palette.focused,
    focusedContentColor = contentColor,
    pressedContainerColor = Palette.focused,
    pressedContentColor = contentColor,
)

@Composable
fun ghostButtonColors(contentColor: Color = MaterialTheme.colorScheme.onSurface): ButtonColors = ButtonDefaults.colors(
    containerColor = Color.Transparent,
    contentColor = contentColor,
    focusedContainerColor = Palette.focused,
    focusedContentColor = contentColor,
    pressedContainerColor = Palette.focused,
    pressedContentColor = contentColor,
    disabledContainerColor = Color.Transparent,
)

@Composable
fun PlainButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    colors: ButtonColors = plainButtonColors(),
    border: BorderStroke? = null,
    focusBorderColor: Color = MaterialTheme.colorScheme.primary,
    focusedScale: Float = FOCUSED_BUTTON_SCALE,
    contentPadding: PaddingValues = ButtonDefaults.ContentPadding,
    content: @Composable RowScope.() -> Unit,
) {
    val shape = MaterialTheme.shapes.small
    val disabledFocus = Border(BorderStroke(focusBorderWidth, MaterialTheme.colorScheme.primary), shape = shape)
    Button(
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        scale = ButtonDefaults.scale(focusedScale = focusedScale),
        shape = ButtonDefaults.shape(shape),
        colors = colors,
        border = ButtonDefaults.border(
            border = if (border == null) Border.None else Border(border, shape = shape),
            focusedBorder = Border(BorderStroke(focusBorderWidth, focusBorderColor), shape = shape),
            focusedDisabledBorder = disabledFocus,
        ),
        contentPadding = contentPadding,
        interactionSource = remember { ReplayedInteractions() },
        content = content,
    )
}
