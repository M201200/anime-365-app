package io.github.m201200.anime365.tv.dimming

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogWindowProvider
import io.github.m201200.anime365.shared.R
import io.github.m201200.anime365.tv.components.ChoiceRow
import io.github.m201200.anime365.tv.components.SidePanel
import io.github.m201200.anime365.tv.components.StepRow

private const val PERCENT_STEP = 10
private val percents = 30..100
private val delays = listOf(0, 2, 5, 10, 15)

@Composable
fun DimmingPanel(
    minutes: Int,
    percent: Int,
    onMinutes: (Int) -> Unit,
    onPercent: (Int) -> Unit,
    onClose: () -> Unit,
) = SidePanel(stringResource(R.string.dimming), onClose) {
    val window = (LocalView.current.parent as DialogWindowProvider).window
    val panelDimAmount = remember { window.attributes.dimAmount }
    var isPercentFocused by remember { mutableStateOf(false) }
    val focus = remember { FocusRequester() }
    val dimAmount = if (isPercentFocused) percent / 100f else panelDimAmount
    SideEffect { window.setDimAmount(dimAmount) }
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        delays.forEach { delay ->
            ChoiceRow(
                text = delayText(delay),
                isSelected = delay == minutes,
                onClick = { onMinutes(delay) },
                modifier = if (delay == minutes) Modifier.focusRequester(focus) else Modifier,
            )
        }
        Box(Modifier.onFocusChanged { isPercentFocused = it.hasFocus }) {
            StepRow(
                text = stringResource(R.string.dimming_percent, percent),
                enabled = minutes != 0,
                onStep = { onPercent((percent + it * PERCENT_STEP).coerceIn(percents)) },
            )
        }
    }
    LaunchedEffect(Unit) {
        withFrameNanos {}
        focus.requestFocus()
    }
}

@Composable
fun dimmingText(minutes: Int, percent: Int): String =
    if (minutes == 0) delayText(0) else stringResource(R.string.dimming_summary, minutes, percent)

@Composable
private fun delayText(minutes: Int): String =
    if (minutes == 0) stringResource(R.string.dimming_off) else stringResource(R.string.dimming_delay, minutes)
