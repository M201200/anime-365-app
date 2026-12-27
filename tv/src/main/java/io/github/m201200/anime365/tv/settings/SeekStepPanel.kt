package io.github.m201200.anime365.tv.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.m201200.anime365.shared.R
import io.github.m201200.anime365.shared.seekSteps
import io.github.m201200.anime365.tv.components.ChoiceRow
import io.github.m201200.anime365.tv.components.SidePanel

@Composable
internal fun SeekStepPanel(selected: Int, onSelect: (Int) -> Unit, onClose: () -> Unit) =
    SidePanel(stringResource(R.string.settings_seek_step), onClose) {
        val focus = remember { FocusRequester() }
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            seekSteps.forEach { seconds ->
                ChoiceRow(
                    text = stringResource(R.string.seconds, seconds),
                    isSelected = seconds == selected,
                    onClick = {
                        onSelect(seconds)
                        onClose()
                    },
                    modifier = if (seconds == selected) Modifier.focusRequester(focus) else Modifier,
                )
            }
        }
        LaunchedEffect(Unit) {
            withFrameNanos {}
            focus.requestFocus()
        }
    }
