package io.github.m201200.anime365.tv.dimming

import android.view.WindowManager
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import io.github.m201200.anime365.shared.Settings
import kotlin.time.Duration.Companion.minutes
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.delay

private const val FADE_MS = 1500

@Composable
fun DimmingOverlay(settings: Settings) {
    val idleWatch = LocalIdleWatch.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    var isDimmed by remember { mutableStateOf(false) }
    LaunchedEffect(idleWatch.presses, idleWatch.isPaused) {
        if (idleWatch.isPaused) return@LaunchedEffect
        lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            val minutes = settings.dimmingMinutes
            if (minutes == 0) return@repeatOnLifecycle
            delay(minutes.minutes)
            try {
                isDimmed = true
                awaitCancellation()
            } finally {
                isDimmed = false
            }
        }
    }
    if (isDimmed) Dimming(settings.dimmingPercent, idleWatch::onPress)
}

@Composable
private fun Dimming(percent: Int, onPress: () -> Unit) {
    Dialog(onPress, DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        val window = (LocalView.current.parent as DialogWindowProvider).window
        val focus = remember { FocusRequester() }
        val darkness = remember { Animatable(0f) }
        SideEffect { window.clearFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND) }
        Box(
            Modifier
                .fillMaxSize()
                .onPreviewKeyEvent {
                    if (it.type == KeyEventType.KeyUp) onPress()
                    true
                }
                .focusRequester(focus)
                .focusable()
                .drawBehind { drawRect(Color.Black, alpha = darkness.value) },
        )
        LaunchedEffect(Unit) {
            focus.requestFocus()
            darkness.animateTo(percent / 100f, tween(FADE_MS))
        }
    }
}
