package io.github.m201200.anime365.shared

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp

private const val LINE_GAP_SHARE = 0.2f
private val lineColor = Palette.secondaryText.copy(alpha = 0.25f)

@Composable
fun rememberPulse(): State<Float> = rememberInfiniteTransition(label = "skeleton").animateFloat(
    initialValue = 1f,
    targetValue = 0.5f,
    animationSpec = infiniteRepeatable(tween(durationMillis = 800), RepeatMode.Reverse),
    label = "skeleton alpha",
)

@Composable
fun TextSkeleton(style: TextStyle, modifier: Modifier = Modifier) {
    val lineHeight = with(LocalDensity.current) { style.lineHeight.toDp() }
    Spacer(
        modifier
            .height(lineHeight)
            .padding(vertical = lineHeight * LINE_GAP_SHARE)
            .background(lineColor, RoundedCornerShape(2.dp)),
    )
}
