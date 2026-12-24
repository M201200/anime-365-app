package io.github.m201200.anime365

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val brand = Color(0xFF2E7D32)
private val accent = Color(0xFF66BB6A)
private val onAccent = Color(0xFF06210A)
private val link = Color(0xFF4FC3F7)
private val background = Color(0xFF0C0F0D)
private val card = Color(0xFF161A17)
private val raised = Color(0xFF212622)
private val highest = Color(0xFF2C322D)
private val text = Color(0xFFE4E8E4)
private val secondaryText = Color(0xFFA5AEA6)

internal val starColor = Color(0xFFC6D93B)

private val colors = darkColorScheme(
    primary = accent,
    onPrimary = onAccent,
    primaryContainer = brand,
    onPrimaryContainer = Color.White,
    inversePrimary = brand,
    secondary = accent,
    onSecondary = onAccent,
    secondaryContainer = brand,
    onSecondaryContainer = Color.White,
    tertiary = link,
    onTertiary = Color(0xFF00293A),
    tertiaryContainer = Color(0xFF0B4A63),
    onTertiaryContainer = Color.White,
    background = background,
    onBackground = text,
    surface = background,
    onSurface = text,
    surfaceVariant = highest,
    onSurfaceVariant = secondaryText,
    surfaceTint = accent,
    inverseSurface = text,
    inverseOnSurface = card,
    outline = Color(0xFF7D877F),
    outlineVariant = Color(0xFF3A423C),
    surfaceDim = background,
    surfaceBright = Color(0xFF343B35),
    surfaceContainerLowest = Color(0xFF070907),
    surfaceContainerLow = card,
    surfaceContainer = card,
    surfaceContainerHigh = raised,
    surfaceContainerHighest = highest,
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
