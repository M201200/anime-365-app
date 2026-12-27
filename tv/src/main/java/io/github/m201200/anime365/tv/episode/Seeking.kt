package io.github.m201200.anime365.tv.episode

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

internal const val HOLD_START_MS = 400L
internal const val HOLD_INTERVAL_MS = 250L
internal const val JUMP_DELAY_MS = 500L
internal const val HOLD_JUMP_DELAY_MS = 250L
internal const val OFFSET_SHOWN_MS = 1_000L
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
    private val pressStepMs: Long,
    private val positionMs: () -> Long,
    private val durationMs: () -> Long,
    private val isLoaded: (Long) -> Boolean,
    private val onSeek: (Long) -> Unit,
) {
    private var direction = 0
    private var isHeld = false
    private var startMs = 0L
    private var hasJumped = false
    private var job: Job? = null

    var targetMs by mutableStateOf<Long?>(null)
        private set
    var offsetMs by mutableStateOf<Long?>(null)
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
        if (!isHeld) {
            move(pressStepMs)
            if (targetMs?.let(isLoaded) == true) jump()
        }
        direction = 0
        job = scope.launch {
            if (targetMs != null) {
                delay(if (isHeld) HOLD_JUMP_DELAY_MS else JUMP_DELAY_MS)
                jump()
            }
            delay(OFFSET_SHOWN_MS)
            offsetMs = null
        }
    }

    fun undo() {
        if (hasJumped) onSeek(startMs)
        cancel()
    }

    fun cancel() {
        job?.cancel()
        direction = 0
        targetMs = null
        offsetMs = null
    }

    private fun move(stepMs: Long) {
        val fromMs = targetMs ?: positionMs()
        val movedMs = offsetMs
        if (movedMs == null) {
            startMs = fromMs
            hasJumped = false
        }
        val toMs = (fromMs + direction * stepMs).coerceIn(0, durationMs())
        targetMs = toMs
        offsetMs = (movedMs ?: 0) + toMs - fromMs
    }

    private fun jump() {
        targetMs?.let(onSeek)
        targetMs = null
        hasJumped = true
    }
}
