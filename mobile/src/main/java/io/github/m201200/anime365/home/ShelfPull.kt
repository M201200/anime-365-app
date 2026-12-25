package io.github.m201200.anime365.home

import androidx.compose.animation.core.animate
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

private val openDistance = 72.dp
private val longestPull = 120.dp
private val turnDistance = 12.dp
private val flickDistancePerSecond = 1000.dp

@Composable
internal fun rememberShelfPull(state: LazyListState, onOpen: () -> Unit): ShelfPull {
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val haptics = LocalHapticFeedback.current
    val isDragged by state.interactionSource.collectIsDraggedAsState()
    val currentOnOpen by rememberUpdatedState(onOpen)
    return remember(state, density, haptics) {
        ShelfPull(
            density = density,
            scope = scope,
            isDragged = { isDragged },
            isEndCardShown = { state.layoutInfo.run { visibleItemsInfo.lastOrNull()?.index == totalItemsCount - 1 } },
            onReady = { haptics.performHapticFeedback(HapticFeedbackType.LongPress) },
            onOpen = { currentOnOpen() },
        )
    }
}

internal class ShelfPull(
    density: Density,
    private val scope: CoroutineScope,
    private val isDragged: () -> Boolean,
    private val isEndCardShown: () -> Boolean,
    private val onReady: () -> Unit,
    private val onOpen: () -> Unit,
) : NestedScrollConnection {
    private val openPixels = with(density) { openDistance.toPx() }
    private val longestPixels = with(density) { longestPull.toPx() }
    private val turnPixels = with(density) { turnDistance.toPx() }
    private val flickSpeed = with(density) { flickDistancePerSecond.toPx() }
    private var canPull: Boolean? = null
    private var isGoingBack = false
    private var farthest = 0f
    private var returning: Job? = null

    var distance by mutableFloatStateOf(0f)
        private set
    var isReady by mutableStateOf(false)
        private set

    override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
        if (source != NestedScrollSource.UserInput) return Offset.Zero
        if (canPull == null) canPull = isEndCardShown()
        if (available.x <= 0 || distance == 0f) return Offset.Zero
        val back = minOf(available.x, distance)
        pull(-back)
        return Offset(back, 0f)
    }

    override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
        val isPulled = source == NestedScrollSource.UserInput && canPull == true && isDragged()
        if (!isPulled || available.x >= 0) return Offset.Zero
        pull(-available.x)
        return Offset(available.x, 0f)
    }

    override suspend fun onPreFling(available: Velocity): Velocity {
        val isOpening = isReady && -available.x < flickSpeed
        canPull = null
        isReady = false
        isGoingBack = false
        farthest = 0f
        if (distance == 0f) return Velocity.Zero
        returning = scope.launch { animate(distance, 0f) { value, _ -> distance = value } }
        if (isOpening) onOpen()
        return available
    }

    private fun pull(change: Float) {
        returning?.cancel()
        distance = (distance + change).coerceIn(0f, longestPixels)
        farthest = if (isGoingBack) minOf(farthest, distance) else maxOf(farthest, distance)
        if (abs(distance - farthest) > turnPixels) {
            isGoingBack = !isGoingBack
            farthest = distance
        }
        val wasReady = isReady
        isReady = !isGoingBack && distance >= openPixels
        if (isReady && !wasReady) onReady()
    }
}
