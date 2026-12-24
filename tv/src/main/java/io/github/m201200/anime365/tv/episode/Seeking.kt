package io.github.m201200.anime365.tv.episode

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

internal const val PRESS_STEP_MS = 15_000L
internal const val HOLD_START_MS = 400L
internal const val HOLD_INTERVAL_MS = 250L
internal const val JUMP_DELAY_MS = 500L
private const val HOUR_MS = 60 * 60_000L

internal fun holdStepMs(heldMs: Long, durationMs: Long): Long = when {
    heldMs < 1_500 -> 2_000
    heldMs < 3_000 -> 5_000
    heldMs < 4_500 -> 10_000
    heldMs < 6_000 || durationMs <= HOUR_MS -> 30_000
    else -> 60_000
}

internal class Seeking(
    private val scope: CoroutineScope,
    private val positionMs: () -> Long,
    private val durationMs: () -> Long,
    private val onSeek: (Long) -> Unit,
) {
    private var direction = 0
    private var isHeld = false
    private var job: Job? = null

    var targetMs by mutableStateOf<Long?>(null)
        private set

    fun press(newDirection: Int) {
        if (durationMs() <= 0) return
        job?.cancel()
        direction = newDirection
        isHeld = false
        job = scope.launch {
            delay(HOLD_START_MS)
            isHeld = true
            var heldMs = 0L
            while (true) {
                move(holdStepMs(heldMs, durationMs()))
                delay(HOLD_INTERVAL_MS)
                heldMs += HOLD_INTERVAL_MS
            }
        }
    }

    fun release() {
        if (direction == 0) return
        job?.cancel()
        if (!isHeld) move(PRESS_STEP_MS)
        direction = 0
        job = scope.launch {
            delay(JUMP_DELAY_MS)
            targetMs?.let(onSeek)
            targetMs = null
        }
    }

    fun cancel() {
        job?.cancel()
        direction = 0
        targetMs = null
    }

    private fun move(stepMs: Long) {
        targetMs = ((targetMs ?: positionMs()) + direction * stepMs).coerceIn(0, durationMs())
    }
}
