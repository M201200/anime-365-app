package io.github.m201200.anime365.updates

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.m201200.anime365.components.MainButton
import io.github.m201200.anime365.components.PlainButton
import io.github.m201200.anime365.core.updates.AppUpdate
import io.github.m201200.anime365.shared.AppServices
import io.github.m201200.anime365.shared.R
import io.github.m201200.anime365.shared.updates.UpdateStage
import io.github.m201200.anime365.shared.updates.isBusy
import io.github.m201200.anime365.shared.updates.notesText
import io.github.m201200.anime365.shared.updates.updateStatusText

@Composable
fun UpdateDialog(services: AppServices) {
    val updates = services.updates
    val update = updates.available ?: return
    if (!updates.isOpen) return
    val activeDownload by services.downloads.active.collectAsStateWithLifecycle()
    val fileMove by services.downloads.fileMove.collectAsStateWithLifecycle()
    val activity = LocalContext.current
    val stage = updates.stage
    if (stage is UpdateStage.Confirming) LaunchedEffect(stage) { updates.confirm(activity, stage.intent) }
    UpdateDialogContent(
        update = update,
        stage = stage,
        downloadedBytes = updates.downloadedBytes,
        isBlocked = activeDownload != null || fileMove != null,
        onInstall = updates::install,
        onClose = updates::close,
    )
}

@Composable
internal fun UpdateDialogContent(
    update: AppUpdate,
    stage: UpdateStage,
    downloadedBytes: Long,
    isBlocked: Boolean,
    onInstall: () -> Unit,
    onClose: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = { if (!stage.isBusy) onClose() },
        modifier = Modifier.widthIn(max = 400.dp),
        title = {
            Text(
                stringResource(R.string.update_version, update.version),
                Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center,
            )
        },
        text = {
            Column(Modifier.fillMaxWidth(), Arrangement.spacedBy(16.dp)) {
                if (update.notesText.isNotEmpty()) {
                    Column(
                        Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()),
                        Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            stringResource(R.string.update_notes),
                            color = MaterialTheme.colorScheme.onSurface,
                            style = MaterialTheme.typography.titleSmall,
                        )
                        Text(update.notesText)
                    }
                }
                UpdateStatus(update, stage, downloadedBytes, isBlocked)
            }
        },
        confirmButton = {
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                if (!stage.isBusy) {
                    MainButton(onInstall, Modifier.fillMaxWidth(), enabled = !isBlocked) {
                        Text(
                            stringResource(
                                if (stage is UpdateStage.Failed) R.string.retry else R.string.update_action,
                            ),
                        )
                    }
                }
                PlainButton(onClose, Modifier.fillMaxWidth()) {
                    Text(
                        stringResource(if (stage.isBusy) R.string.cancel else R.string.update_later),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        },
    )
}

@Composable
private fun UpdateStatus(update: AppUpdate, stage: UpdateStage, downloadedBytes: Long, isBlocked: Boolean) {
    Column(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) {
        when (stage) {
            UpdateStage.Downloading ->
                LinearProgressIndicator({ downloadedBytes.toFloat() / update.bytes }, Modifier.fillMaxWidth())

            UpdateStage.Installing, is UpdateStage.Confirming -> LinearProgressIndicator(Modifier.fillMaxWidth())

            else -> Unit
        }
        Text(
            updateStatusText(update, stage, downloadedBytes, isBlocked),
            Modifier.fillMaxWidth(),
            color = with(MaterialTheme.colorScheme) {
                if (stage is UpdateStage.Failed) error else onSurfaceVariant
            },
            textAlign = TextAlign.Center,
            style = LocalTextStyle.current.copy(lineBreak = LineBreak.Heading),
        )
    }
}
