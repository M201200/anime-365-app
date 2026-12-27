package io.github.m201200.anime365.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.github.m201200.anime365.components.PlainButton
import io.github.m201200.anime365.shared.R
import io.github.m201200.anime365.shared.seekSteps

@Composable
internal fun SeekStepDialog(selected: Int, onSelect: (Int) -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.widthIn(max = 400.dp),
        title = {
            Text(stringResource(R.string.settings_seek_step), Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
        },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()).selectableGroup()) {
                seekSteps.forEach { seconds ->
                    val isSelected = seconds == selected
                    ListItem(
                        selected = isSelected,
                        onClick = {
                            onSelect(seconds)
                            onDismiss()
                        },
                        leadingContent = { RadioButton(isSelected, onClick = null) },
                        colors = ListItemDefaults.colors(
                            containerColor = Color.Transparent,
                            selectedContainerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                        ),
                    ) { Text(stringResource(R.string.seconds, seconds)) }
                }
            }
        },
        confirmButton = {
            PlainButton(onDismiss, Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.cancel), color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        },
    )
}
