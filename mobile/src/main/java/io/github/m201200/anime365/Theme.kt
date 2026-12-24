package io.github.m201200.anime365

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import io.github.m201200.anime365.shared.Palette

private val colors = darkColorScheme(
    primary = Palette.accent,
    onPrimary = Palette.onAccent,
    primaryContainer = Palette.brand,
    onPrimaryContainer = Color.White,
    inversePrimary = Palette.brand,
    secondary = Palette.accent,
    onSecondary = Palette.onAccent,
    secondaryContainer = Palette.brand,
    onSecondaryContainer = Color.White,
    tertiary = Palette.link,
    onTertiary = Palette.onLink,
    tertiaryContainer = Palette.linkContainer,
    onTertiaryContainer = Color.White,
    background = Palette.background,
    onBackground = Palette.text,
    surface = Palette.background,
    onSurface = Palette.text,
    surfaceVariant = Palette.highest,
    onSurfaceVariant = Palette.secondaryText,
    surfaceTint = Palette.accent,
    inverseSurface = Palette.text,
    inverseOnSurface = Palette.card,
    outline = Palette.outline,
    outlineVariant = Palette.dimOutline,
    surfaceDim = Palette.background,
    surfaceBright = Color(0xFF343B35),
    surfaceContainerLowest = Color(0xFF070907),
    surfaceContainerLow = Palette.card,
    surfaceContainer = Palette.card,
    surfaceContainerHigh = Palette.raised,
    surfaceContainerHighest = Palette.highest,
)

private val shapes = Shapes(
    extraSmall = RoundedCornerShape(2.dp),
    small = RoundedCornerShape(4.dp),
    medium = RoundedCornerShape(4.dp),
    large = RoundedCornerShape(6.dp),
    extraLarge = RoundedCornerShape(8.dp),
)

@Composable
fun MobileTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = colors, shapes = shapes, content = content)
}
