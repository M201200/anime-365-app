package io.github.m201200.anime365.tv.series

import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Surface
import androidx.tv.material3.SurfaceDefaults
import androidx.tv.material3.Text
import io.github.m201200.anime365.shared.Palette
import io.github.m201200.anime365.shared.R
import io.github.m201200.anime365.tv.components.scrollWithArrows
import io.github.m201200.anime365.tv.components.scrollbar
import io.github.m201200.anime365.tv.dimming.LocalIdleWatch
import io.github.m201200.anime365.tv.dimming.reportPresses

@Composable
fun TextDialog(title: String, text: AnnotatedString, source: String, onDismiss: () -> Unit) {
    val scroll = rememberScrollState()
    val scope = rememberCoroutineScope()
    val focus = remember { FocusRequester() }
    Dialog(onDismiss, DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            Modifier.width(640.dp).heightIn(max = 440.dp).reportPresses(LocalIdleWatch.current),
            shape = MaterialTheme.shapes.large,
            colors = SurfaceDefaults.colors(containerColor = Palette.raised, contentColor = Palette.text),
        ) {
            Column(
                Modifier
                    .scrollWithArrows(scroll, scope)
                    .focusRequester(focus)
                    .focusable()
                    .padding(24.dp),
                Arrangement.spacedBy(12.dp),
            ) {
                Text(title, style = MaterialTheme.typography.titleLarge)
                Column(
                    Modifier.scrollbar(scroll).verticalScroll(scroll).padding(end = 20.dp),
                    Arrangement.spacedBy(12.dp),
                ) {
                    Text(text)
                    if (source.isNotBlank()) {
                        Text(
                            stringResource(R.string.series_description_source, source),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
        LaunchedEffect(Unit) { focus.requestFocus() }
    }
}
