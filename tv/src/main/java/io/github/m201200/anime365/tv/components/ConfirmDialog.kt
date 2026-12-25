package io.github.m201200.anime365.tv.components

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Surface
import androidx.tv.material3.SurfaceDefaults
import androidx.tv.material3.Text
import io.github.m201200.anime365.shared.Palette
import io.github.m201200.anime365.shared.R

@Composable
fun ConfirmDialog(
    @StringRes question: Int,
    @StringRes action: Int,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val confirmFocus = remember { FocusRequester() }
    Dialog(onDismiss) {
        Surface(
            shape = MaterialTheme.shapes.large,
            colors = SurfaceDefaults.colors(containerColor = Palette.raised, contentColor = Palette.text),
        ) {
            Column(Modifier.padding(24.dp), Arrangement.spacedBy(24.dp)) {
                Text(stringResource(question), style = MaterialTheme.typography.titleLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    MainButton(onConfirm, Modifier.focusRequester(confirmFocus)) { Text(stringResource(action)) }
                    PlainButton(onDismiss) { Text(stringResource(R.string.cancel)) }
                }
            }
        }
        LaunchedEffect(Unit) { confirmFocus.requestFocus() }
    }
}
