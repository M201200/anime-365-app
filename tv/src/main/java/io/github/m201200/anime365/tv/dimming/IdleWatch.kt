package io.github.m201200.anime365.tv.dimming

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.onPreviewKeyEvent

class IdleWatch {
    var presses by mutableIntStateOf(0)
        private set

    var isPaused by mutableStateOf(false)

    fun onPress() {
        presses++
    }
}

val LocalIdleWatch = staticCompositionLocalOf { IdleWatch() }

fun Modifier.reportPresses(idleWatch: IdleWatch) = onPreviewKeyEvent {
    idleWatch.onPress()
    false
}

@Composable
fun KeepScreenBright(isNeeded: Boolean) {
    val idleWatch = LocalIdleWatch.current
    DisposableEffect(isNeeded) {
        if (isNeeded) idleWatch.isPaused = true
        onDispose { if (isNeeded) idleWatch.isPaused = false }
    }
}
