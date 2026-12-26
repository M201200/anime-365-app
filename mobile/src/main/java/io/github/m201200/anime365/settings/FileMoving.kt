package io.github.m201200.anime365.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.github.m201200.anime365.components.MainButton
import io.github.m201200.anime365.components.PlainButton
import io.github.m201200.anime365.core.downloads.DownloadError
import io.github.m201200.anime365.shared.R
import io.github.m201200.anime365.shared.downloads.FileMove
import io.github.m201200.anime365.shared.downloads.downloadErrorText
import io.github.m201200.anime365.shared.downloads.fileSize
import io.github.m201200.anime365.shared.downloads.progressText

private const val MEGABYTE = 1024 * 1024

internal class MoveOptions(
    val files: Int,
    val bytes: Long,
    val progress: FileMove?,
    val error: DownloadError?,
    val onAsk: () -> Unit,
    val onStop: () -> Unit,
)

@Composable
internal fun MoveRow(options: MoveOptions) {
    val progress = options.progress
    when {
        progress != null -> ListItem(
            supportingContent = {
                Column(Modifier.padding(top = 4.dp), Arrangement.spacedBy(8.dp)) {
                    Text(progressText(LocalResources.current, progress.bytes, progress.totalBytes))
                    LinearProgressIndicator(
                        { if (progress.totalBytes > 0) progress.bytes.toFloat() / progress.totalBytes else 0f },
                        Modifier.fillMaxWidth(),
                    )
                }
            },
            trailingContent = { PlainButton(options.onStop) { Text(stringResource(R.string.cancel)) } },
            verticalAlignment = Alignment.CenterVertically,
        ) { Text(stringResource(R.string.move_progress)) }

        options.files > 0 -> ListItem(
            onClick = options.onAsk,
            supportingContent = {
                Column {
                    Text(filesLeft(options.files, options.bytes))
                    if (options.error != null) {
                        Text(
                            stringResource(downloadErrorText(options.error)),
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                }
            },
            verticalAlignment = Alignment.CenterVertically,
        ) { Text(stringResource(R.string.move_files)) }
    }
}

@Composable
internal fun MoveDialog(files: Int, bytes: Long, missingBytes: Long, onMove: () -> Unit, onKeep: () -> Unit) {
    AlertDialog(
        onDismissRequest = onKeep,
        modifier = Modifier.widthIn(max = 400.dp),
        title = {
            Text(stringResource(R.string.move_question), Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
        },
        text = {
            Column(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp), Alignment.CenterHorizontally) {
                Text(filesLeft(files, bytes), textAlign = TextAlign.Center)
                if (missingBytes > 0) {
                    val missing = fileSize(LocalResources.current, missingBytes + MEGABYTE - 1)
                    Text(
                        stringResource(R.string.move_no_space, missing),
                        color = MaterialTheme.colorScheme.error,
                        textAlign = TextAlign.Center,
                    )
                }
                Text(stringResource(R.string.move_later), textAlign = TextAlign.Center)
            }
        },
        confirmButton = {
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                MainButton(onMove, Modifier.fillMaxWidth(), enabled = missingBytes == 0L) {
                    Text(stringResource(R.string.move_action))
                }
                PlainButton(onKeep, Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.move_keep), color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        },
    )
}

@Composable
private fun filesLeft(files: Int, bytes: Long): String =
    stringResource(R.string.move_files_left, files, fileSize(LocalResources.current, bytes))
