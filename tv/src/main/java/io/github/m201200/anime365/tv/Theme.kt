package io.github.m201200.anime365.tv

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.unit.dp
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Shapes
import androidx.tv.material3.Surface
import androidx.tv.material3.SurfaceDefaults
import androidx.tv.material3.darkColorScheme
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
    border = Palette.outline,
    borderVariant = Palette.dimOutline,
)

private val shapes = Shapes(
    extraSmall = RoundedCornerShape(2.dp),
    small = RoundedCornerShape(4.dp),
    medium = RoundedCornerShape(4.dp),
    large = RoundedCornerShape(6.dp),
    extraLarge = RoundedCornerShape(8.dp),
)

@Composable
fun TvTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = colors, shapes = shapes) {
        Surface(
            Modifier.fillMaxSize(),
            shape = RectangleShape,
            colors = SurfaceDefaults.colors(containerColor = Palette.background, contentColor = Palette.text),
        ) { content() }
    }
}
