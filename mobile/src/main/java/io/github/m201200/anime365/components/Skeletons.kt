package io.github.m201200.anime365.components

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp

@Composable
fun Skeleton(
    modifier: Modifier = Modifier,
    shape: Shape = MaterialTheme.shapes.small,
    content: @Composable () -> Unit = {},
) {
    val pulse = rememberInfiniteTransition(label = "skeleton").animateFloat(
        initialValue = 1f,
        targetValue = 0.5f,
        animationSpec = infiniteRepeatable(tween(durationMillis = 800), RepeatMode.Reverse),
        label = "skeleton alpha",
    )
    Box(
        modifier
            .graphicsLayer { alpha = pulse.value }
            .background(MaterialTheme.colorScheme.surfaceContainerHighest, shape),
    ) { content() }
}

@Composable
fun PosterCardSkeleton(modifier: Modifier = Modifier, detailLines: Int = 1) {
    val typography = MaterialTheme.typography
    val textHeight = with(LocalDensity.current) {
        val title = typography.bodyMedium.lineHeight.toDp() * 2
        val details = (typography.bodySmall.lineHeight.toDp() + 4.dp) * detailLines
        6.dp + title + details
    }
    Skeleton(modifier) {
        Column {
            Spacer(Modifier.fillMaxWidth().aspectRatio(POSTER_RATIO))
            Spacer(Modifier.height(textHeight))
        }
    }
}

@Composable
fun EpisodeCardSkeleton(modifier: Modifier = Modifier) {
    Skeleton(modifier.fillMaxWidth().height(episodePosterWidth / POSTER_RATIO))
}

@Composable
fun SeriesCardSkeleton(modifier: Modifier = Modifier) {
    Skeleton(modifier.fillMaxWidth().height(seriesPosterWidth / POSTER_RATIO))
}
