package io.github.m201200.anime365.episode

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.m201200.anime365.shared.R
import io.github.m201200.anime365.shared.playbackTime
import kotlin.math.abs
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.delay

private const val FADE_MS = 300
private val signShownTime = 700.milliseconds

internal data class Jump(val offsetMs: Long, val isForward: Boolean, val count: Int)

internal suspend fun Animatable<Float, AnimationVector1D>.showThenFade() {
    snapTo(1f)
    delay(signShownTime)
    animateTo(0f, tween(FADE_MS))
}

@Composable
internal fun JumpSign(jump: Jump, modifier: Modifier = Modifier) = JumpSeconds(
    jump,
    modifier
        .background(Color.Black.copy(alpha = 0.5f), CircleShape)
        .padding(
            start = if (jump.isForward) 16.dp else 8.dp,
            top = 8.dp,
            end = if (jump.isForward) 8.dp else 16.dp,
            bottom = 8.dp,
        ),
)

@Composable
internal fun JumpSeconds(jump: Jump, modifier: Modifier = Modifier, isSmall: Boolean = false) {
    val chevronWidth = if (isSmall) 10.dp else 24.dp
    val textStyle = if (isSmall) MaterialTheme.typography.labelLarge else MaterialTheme.typography.titleMedium
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        if (!jump.isForward) Chevron(Icons.AutoMirrored.Filled.KeyboardArrowLeft, chevronWidth)
        Text("${abs(jump.offsetMs) / 1000}", color = Color.White, style = textStyle)
        if (jump.isForward) Chevron(Icons.AutoMirrored.Filled.KeyboardArrowRight, chevronWidth)
    }
}

@Composable
private fun Chevron(icon: ImageVector, width: Dp) =
    Icon(
        icon,
        contentDescription = null,
        Modifier.width(width).wrapContentWidth(unbounded = true).size(24.dp),
        tint = Color.White,
    )

@Composable
internal fun JumpLine(positionMs: Long, bufferedMs: Long, durationMs: Long, modifier: Modifier = Modifier) {
    val playedColor = MaterialTheme.colorScheme.primary
    Row(
        modifier
            .fillMaxWidth()
            .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.7f))))
            .padding(start = 16.dp, top = 24.dp, end = 16.dp, bottom = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(playbackTime(positionMs), color = Color.White, style = MaterialTheme.typography.labelLarge)
        Canvas(Modifier.weight(1f).height(4.dp)) {
            val msWidth = size.width / durationMs.coerceAtLeast(1)
            val start = Offset(0f, center.y)
            fun line(color: Color, untilMs: Long) {
                val end = Offset((untilMs * msWidth).coerceAtMost(size.width), center.y)
                drawLine(color, start, end, size.height, StrokeCap.Round)
            }
            line(Color.White.copy(alpha = 0.3f), durationMs)
            if (bufferedMs > positionMs) line(Color.White.copy(alpha = 0.35f), bufferedMs)
            line(playedColor, positionMs)
        }
        Text(playbackTime(durationMs), color = Color.White, style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
internal fun PlayingSign(isPlaying: Boolean, modifier: Modifier = Modifier) {
    Box(
        modifier.size(64.dp).background(Color.Black.copy(alpha = 0.5f), CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painterResource(if (isPlaying) R.drawable.player_play else R.drawable.player_pause),
            contentDescription = null,
            Modifier.size(40.dp),
            tint = Color.White,
        )
    }
}
