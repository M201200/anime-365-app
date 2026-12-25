package io.github.m201200.anime365.tv.components

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.unit.dp
import io.github.m201200.anime365.shared.Palette
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

private const val SCROLL_STEP = 0.5f
private val scrollbarWidth = 4.dp

fun Modifier.scrollWithArrows(scroll: ScrollState, scope: CoroutineScope) = onKeyEvent {
    val direction = when (it.key) {
        Key.DirectionDown -> 1
        Key.DirectionUp -> -1
        else -> return@onKeyEvent false
    }
    if (it.type == KeyEventType.KeyDown) {
        scope.launch { scroll.animateScrollBy(direction * SCROLL_STEP * scroll.viewportSize) }
    }
    true
}

fun Modifier.scrollbar(scroll: ScrollState) = drawBehind {
    if (scroll.maxValue == 0) return@drawBehind
    val barWidth = scrollbarWidth.toPx()
    val left = size.width - barWidth
    val corners = CornerRadius(barWidth / 2)
    val thumbHeight = size.height * size.height / (size.height + scroll.maxValue)
    val thumbTop = (size.height - thumbHeight) * scroll.value / scroll.maxValue
    drawRoundRect(Palette.dimOutline, Offset(left, 0f), Size(barWidth, size.height), corners)
    drawRoundRect(Palette.secondaryText, Offset(left, thumbTop), Size(barWidth, thumbHeight), corners)
}
