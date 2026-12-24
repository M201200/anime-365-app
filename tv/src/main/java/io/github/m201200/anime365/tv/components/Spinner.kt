package io.github.m201200.anime365.tv.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp

private const val TURN_MS = 900
private const val ARC_DEGREES = 270f
private val strokeWidth = 4.dp

@Composable
fun Spinner(modifier: Modifier = Modifier) {
    val angle = rememberInfiniteTransition(label = "spinner").animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(TURN_MS, easing = LinearEasing)),
        label = "spinner angle",
    )
    Canvas(modifier.size(48.dp).padding(strokeWidth / 2)) {
        drawArc(
            color = Color.White,
            startAngle = angle.value,
            sweepAngle = ARC_DEGREES,
            useCenter = false,
            style = Stroke(strokeWidth.toPx(), cap = StrokeCap.Round),
        )
    }
}
