package io.github.m201200.anime365.episode

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitVerticalTouchSlopOrCancellation
import androidx.compose.foundation.gestures.verticalDrag
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

private val slideDistance = 72.dp
private val turnDistance = 12.dp
private val systemBarSwipeEdge = 32.dp
private val fadeDistance = 200.dp
private const val SMALLEST_SCALE = 0.9f

internal fun Modifier.shrinkOnSlide(slide: Animatable<Float, AnimationVector1D>): Modifier =
    graphicsLayer {
        val progress = (slide.value / fadeDistance.toPx()).coerceIn(0f, 1f)
        val scale = 1 - (1 - SMALLEST_SCALE) * progress
        scaleX = scale
        scaleY = scale
        alpha = 1 - progress
    }

@Composable
internal fun SlideDownBox(
    slide: Animatable<Float, AnimationVector1D>,
    isFullscreen: Boolean,
    isInPictureInPicture: Boolean,
    canSlide: () -> Boolean,
    onSlideDown: (Int) -> Boolean,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val scope = rememberCoroutineScope()
    val currentCanSlide by rememberUpdatedState(canSlide)
    val currentOnSlideDown by rememberUpdatedState(onSlideDown)
    LaunchedEffect(isInPictureInPicture) { slide.snapTo(0f) }

    Box(
        modifier.zIndex(1f).pointerInput(isFullscreen) {
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false)
                val isSystemBarSwipe = isFullscreen && down.position.y < systemBarSwipeEdge.toPx()
                if (isSystemBarSwipe || !currentCanSlide()) return@awaitEachGesture
                var distance = 0f
                val start = awaitVerticalTouchSlopOrCancellation(down.id) { change, overSlop ->
                    if (overSlop > 0) {
                        change.consume()
                        distance = overSlop
                    }
                } ?: return@awaitEachGesture
                var isGoingBack = false
                var farthest = distance
                val isReleased = verticalDrag(start.id) { change ->
                    distance = (distance + change.positionChange().y).coerceAtLeast(0f)
                    farthest = if (isGoingBack) minOf(farthest, distance) else maxOf(farthest, distance)
                    if (abs(distance - farthest) > turnDistance.toPx()) {
                        isGoingBack = !isGoingBack
                        farthest = distance
                    }
                    change.consume()
                    scope.launch { slide.snapTo(distance) }
                }
                val isSlidDown = isReleased && !isGoingBack && distance >= slideDistance.toPx()
                if (!isSlidDown || !currentOnSlideDown(distance.roundToInt())) scope.launch { slide.animateTo(0f) }
            }
        },
    ) {
        Box(Modifier.offset { IntOffset(0, if (isInPictureInPicture) 0 else slide.value.roundToInt()) }) { content() }
    }
}
