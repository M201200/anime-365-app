package io.github.m201200.anime365.tv.episode

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

private const val MINUTE_MS = 60_000L

@OptIn(ExperimentalCoroutinesApi::class)
class SeekingTest {
    private val jumps = mutableListOf<Long>()

    private fun TestScope.seeking(
        positionMs: Long = 5 * MINUTE_MS,
        durationMs: Long = 24 * MINUTE_MS,
        pressStepMs: Long = 10_000,
        loaded: LongRange = LongRange.EMPTY,
    ) = Seeking(
        scope = backgroundScope,
        pressStepMs = pressStepMs,
        positionMs = { jumps.lastOrNull() ?: positionMs },
        durationMs = { durationMs },
        isLoaded = { it in loaded },
        onSeek = { jumps += it },
    )

    @Test
    fun holdStepsGrow() {
        val steps = listOf(0L, 1_499, 1_500, 3_000, 4_500, 6_000).map { holdStepMs(it, 24 * MINUTE_MS) }
        assertEquals(listOf(2_000L, 2_000, 5_000, 10_000, 30_000, 30_000), steps)
        assertEquals(60_000L, holdStepMs(6_000, 90 * MINUTE_MS))
    }

    @Test
    fun quickPressesAddUpToOneJump() = runTest {
        val seeking = seeking()
        repeat(3) {
            seeking.press(1)
            advanceTimeBy(100)
            assertEquals(it, ((seeking.targetMs ?: (5 * MINUTE_MS)) - 5 * MINUTE_MS).toInt() / 10_000)
            seeking.release()
            advanceTimeBy(100)
        }
        assertEquals(emptyList<Long>(), jumps)
        advanceTimeBy(JUMP_DELAY_MS)
        assertEquals(listOf(5 * MINUTE_MS + 30_000), jumps)
        assertNull(seeking.targetMs)
    }

    @Test
    fun quickPressesUseTheChosenStep() = runTest {
        val seeking = seeking(pressStepMs = 2_000)
        repeat(3) {
            seeking.press(-1)
            seeking.release()
        }
        advanceTimeBy(JUMP_DELAY_MS + 1)
        assertEquals(listOf(5 * MINUTE_MS - 6_000), jumps)
    }

    @Test
    fun loadedPlacesAreShownAtOnce() = runTest {
        val start = 5 * MINUTE_MS
        val seeking = seeking(loaded = start - 10_000..start + 20_000)
        repeat(3) {
            seeking.press(1)
            seeking.release()
        }
        assertEquals(listOf(start + 10_000, start + 20_000), jumps)
        assertEquals(start + 30_000, seeking.targetMs)
        assertEquals(30_000L, seeking.offsetMs)
        advanceTimeBy(JUMP_DELAY_MS + 1)
        assertEquals(start + 30_000, jumps.last())
        assertEquals(30_000L, seeking.offsetMs)
        advanceTimeBy(OFFSET_SHOWN_MS)
        assertNull(seeking.offsetMs)
    }

    @Test
    fun undoReturnsToTheStart() = runTest {
        val start = 5 * MINUTE_MS
        val seeking = seeking(loaded = start..start + 20_000)
        repeat(2) {
            seeking.press(1)
            seeking.release()
        }
        seeking.undo()
        assertEquals(start, jumps.last())
        assertNull(seeking.offsetMs)
    }

    @Test
    fun undoBeforeTheJumpSendsNothing() = runTest {
        val seeking = seeking()
        seeking.press(1)
        seeking.release()
        seeking.undo()
        advanceTimeBy(JUMP_DELAY_MS * 2)
        assertEquals(emptyList<Long>(), jumps)
    }

    @Test
    fun holdMovesBySecondsAndSkipsTheQuickStep() = runTest {
        val seeking = seeking()
        seeking.press(-1)
        advanceTimeBy(HOLD_START_MS + HOLD_INTERVAL_MS * 3 + 1)
        seeking.release()
        assertEquals(5 * MINUTE_MS - 8_000, seeking.targetMs)
        advanceTimeBy(HOLD_JUMP_DELAY_MS + 1)
        assertEquals(listOf(5 * MINUTE_MS - 8_000), jumps)
    }

    @Test
    fun newHoldStartsFromTheSmallestStep() = runTest {
        val seeking = seeking()
        seeking.press(1)
        advanceTimeBy(HOLD_START_MS + 3_000)
        seeking.release()
        val reached = seeking.targetMs ?: 0
        seeking.press(-1)
        advanceTimeBy(HOLD_START_MS + 1)
        assertEquals(reached - 2_000, seeking.targetMs)
    }

    @Test
    fun cancelKeepsThePosition() = runTest {
        val seeking = seeking()
        seeking.press(1)
        seeking.release()
        seeking.cancel()
        advanceTimeBy(JUMP_DELAY_MS * 2)
        assertNull(seeking.targetMs)
        assertEquals(emptyList<Long>(), jumps)
    }

    @Test
    fun targetStaysInsideTheVideo() = runTest {
        val seeking = seeking(positionMs = 3_000)
        seeking.press(-1)
        seeking.release()
        assertEquals(0L, seeking.targetMs)
        assertEquals(-3_000L, seeking.offsetMs)
    }

    @Test
    fun unknownDurationIsIgnored() = runTest {
        val seeking = seeking(durationMs = 0)
        seeking.press(1)
        seeking.release()
        assertNull(seeking.targetMs)
    }
}
