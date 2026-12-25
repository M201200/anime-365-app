package io.github.m201200.anime365.tv.updates

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Surface
import androidx.tv.material3.SurfaceDefaults
import androidx.tv.material3.Text
import io.github.m201200.anime365.core.updates.AppUpdate
import io.github.m201200.anime365.shared.Palette
import io.github.m201200.anime365.shared.R
import io.github.m201200.anime365.shared.updates.UpdateStage
import io.github.m201200.anime365.shared.updates.Updates
import io.github.m201200.anime365.shared.updates.isBusy
import io.github.m201200.anime365.shared.updates.notesText
import io.github.m201200.anime365.shared.updates.updateStatusText
import io.github.m201200.anime365.tv.components.MainButton
import io.github.m201200.anime365.tv.components.PlainButton
import io.github.m201200.anime365.tv.components.ghostButtonColors
import io.github.m201200.anime365.tv.components.scrollWithArrows
import io.github.m201200.anime365.tv.components.scrollbar
import io.github.m201200.anime365.tv.dimming.LocalIdleWatch
import io.github.m201200.anime365.tv.dimming.reportPresses

@Composable
fun UpdateDialog(updates: Updates) {
    val update = updates.available ?: return
    if (!updates.isOpen) return
    val focus = remember { FocusRequester() }
    val activity = LocalContext.current
    val stage = updates.stage
    if (stage is UpdateStage.Confirming) LaunchedEffect(stage) { updates.confirm(activity, stage.intent) }
    Dialog(updates::close, DialogProperties(usePlatformDefaultWidth = false)) {
        UpdateContent(
            update = update,
            stage = stage,
            downloadedBytes = updates.downloadedBytes,
            focus = focus,
            onInstall = updates::install,
            onClose = updates::close,
            modifier = Modifier.reportPresses(LocalIdleWatch.current),
        )
        LaunchedEffect(stage.isBusy) { focus.requestFocus() }
    }
}

@Composable
internal fun UpdateContent(
    update: AppUpdate,
    stage: UpdateStage,
    downloadedBytes: Long,
    focus: FocusRequester,
    onInstall: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scroll = rememberScrollState()
    Surface(
        modifier.width(480.dp).heightIn(max = 440.dp),
        shape = MaterialTheme.shapes.large,
        colors = SurfaceDefaults.colors(containerColor = Palette.raised, contentColor = Palette.text),
    ) {
        Column(
            Modifier.scrollWithArrows(scroll, rememberCoroutineScope()).padding(24.dp),
            Arrangement.spacedBy(20.dp),
        ) {
            Text(
                stringResource(R.string.update_version, update.version),
                Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.titleLarge,
            )
            if (update.notesText.isNotEmpty()) {
                Column(
                    Modifier.weight(1f, fill = false).scrollbar(scroll).verticalScroll(scroll).padding(end = 20.dp),
                    Arrangement.spacedBy(8.dp),
                ) {
                    Text(stringResource(R.string.update_notes), style = MaterialTheme.typography.titleSmall)
                    Text(update.notesText, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            UpdateStatus(update, stage, downloadedBytes)
            if (stage.isBusy) {
                PlainButton(onClose, Modifier.fillMaxWidth().focusRequester(focus)) {
                    Text(stringResource(R.string.cancel), Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
                }
            } else {
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    MainButton(onInstall, Modifier.weight(1f).focusRequester(focus)) {
                        Text(
                            stringResource(
                                if (stage is UpdateStage.Failed) R.string.retry else R.string.update_action,
                            ),
                            Modifier.fillMaxWidth(),
                            textAlign = TextAlign.Center,
                        )
                    }
                    PlainButton(onClose, Modifier.weight(1f), colors = ghostButtonColors()) {
                        Text(
                            stringResource(R.string.update_later),
                            Modifier.fillMaxWidth(),
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun UpdateStatus(update: AppUpdate, stage: UpdateStage, downloadedBytes: Long) {
    Column(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) {
        if (stage == UpdateStage.Downloading) {
            Box(Modifier.fillMaxWidth().height(4.dp).background(Palette.dimOutline, MaterialTheme.shapes.small)) {
                Box(
                    Modifier
                        .fillMaxWidth((downloadedBytes.toFloat() / update.bytes).coerceIn(0f, 1f))
                        .fillMaxHeight()
                        .background(Palette.accent, MaterialTheme.shapes.small),
                )
            }
        }
        Text(
            updateStatusText(update, stage, downloadedBytes, isBlocked = false),
            Modifier.fillMaxWidth(),
            color = with(MaterialTheme.colorScheme) {
                if (stage is UpdateStage.Failed) error else onSurfaceVariant
            },
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}
