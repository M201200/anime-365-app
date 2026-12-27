package io.github.m201200.anime365.updates

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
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
import io.github.m201200.anime365.shared.downloads.fileSize
import io.github.m201200.anime365.shared.linkOpener
import io.github.m201200.anime365.shared.updates.notesText

@Composable
fun UpdateDialog(services: AppServices) {
    val updates = services.updates
    val update = updates.available ?: return
    if (!updates.isOpen) return
    val activeDownload by services.downloads.active.collectAsStateWithLifecycle()
    val fileMove by services.downloads.fileMove.collectAsStateWithLifecycle()
    val openLink = linkOpener()
    UpdateDialogContent(
        update = update,
        isBlocked = activeDownload != null || fileMove != null,
        onDownload = {
            openLink(update.url)
            updates.close()
        },
        onClose = updates::close,
    )
}

@Composable
internal fun UpdateDialogContent(
    update: AppUpdate,
    isBlocked: Boolean,
    onDownload: () -> Unit,
    onClose: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onClose,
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
                Text(
                    if (isBlocked) {
                        stringResource(R.string.update_blocked)
                    } else {
                        stringResource(R.string.update_browser_hint, fileSize(LocalResources.current, update.bytes))
                    },
                    Modifier.fillMaxWidth(),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    style = LocalTextStyle.current.copy(lineBreak = LineBreak.Heading),
                )
            }
        },
        confirmButton = {
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                MainButton(onDownload, Modifier.fillMaxWidth(), enabled = !isBlocked) {
                    Text(stringResource(R.string.download))
                }
                PlainButton(onClose, Modifier.fillMaxWidth()) {
                    Text(
                        stringResource(R.string.update_later),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        },
    )
}
