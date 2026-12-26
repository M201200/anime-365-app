package io.github.m201200.anime365.tv.launcher

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LauncherRowsTest {
    @Test
    fun `offers to continue after two minutes or at the end`() {
        assertFalse(isWorthContinuing(positionMs = 119_000, durationMs = 1_400_000))
        assertTrue(isWorthContinuing(positionMs = 120_000, durationMs = 1_400_000))
        assertTrue(isWorthContinuing(positionMs = 95_000, durationMs = 100_000))
        assertFalse(isWorthContinuing(positionMs = 0, durationMs = 0))
    }
}
