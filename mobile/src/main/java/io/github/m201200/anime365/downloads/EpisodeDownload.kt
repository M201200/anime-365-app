package io.github.m201200.anime365.downloads

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.m201200.anime365.components.LoadingBox
import io.github.m201200.anime365.components.PlainButton
import io.github.m201200.anime365.components.hasTwoPanes
import io.github.m201200.anime365.core.downloads.DownloadStatus
import io.github.m201200.anime365.episode.authorsText
import io.github.m201200.anime365.shared.AppServices
import io.github.m201200.anime365.shared.R
import io.github.m201200.anime365.shared.downloads.ActiveDownload
import io.github.m201200.anime365.shared.downloads.DownloadPanel
import io.github.m201200.anime365.shared.downloads.SavedEpisode
import io.github.m201200.anime365.shared.downloads.downloadStatusText
import io.github.m201200.anime365.shared.downloads.fileSize
import io.github.m201200.anime365.shared.downloads.progressText
import io.github.m201200.anime365.shared.downloads.waitingText
import io.github.m201200.anime365.shared.episode.EpisodeViewModel
import kotlinx.coroutines.launch

internal class PanelActions(
    val onDownload: (Int) -> Unit,
    val onPause: (Int) -> Unit,
    val onResume: (Int) -> Unit,
    val onRemove: (SavedEpisode) -> Unit,
    val onAllDownloads: () -> Unit,
)

@Composable
internal fun rememberNotificationRequest(): () -> Unit {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return {}
    val context = LocalContext.current
    val permission = Manifest.permission.POST_NOTIFICATIONS
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {}
    return {
        if (ContextCompat.checkSelfPermission(context, permission) != PackageManager.PERMISSION_GRANTED) {
            launcher.launch(permission)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun EpisodeDownloads(services: AppServices, model: EpisodeViewModel, onAllDownloads: () -> Unit) {
    val askForNotifications = rememberNotificationRequest()
    val panel = model.downloadPanel ?: return
    val downloads = services.downloads
    val episodes by downloads.episodes.collectAsStateWithLifecycle()
    val active by downloads.active.collectAsStateWithLifecycle()
    val isWifiOnly by downloads.isWifiOnly.collectAsStateWithLifecycle()
    val canUseNetwork by downloads.canUseNetwork.collectAsStateWithLifecycle(true)
    var removal by remember { mutableStateOf<Removal?>(null) }
    val content = @Composable {
        DownloadPanelContent(
            episodeTitle = model.page.value?.episode?.episodeFull.orEmpty(),
            panel = panel,
            episodes = episodes.orEmpty(),
            active = active,
            waiting = waitingText(isWifiOnly).takeUnless { canUseNetwork },
            actions = PanelActions(
                onDownload = {
                    askForNotifications()
                    services.scope.launch { model.download(panel.translation, it) }
                },
                onPause = downloads::pause,
                onResume = downloads::resume,
                onRemove = {
                    if (it.download.status == DownloadStatus.DONE) {
                        removal = Removal(listOf(it), isWholeAnime = false)
                    } else {
                        downloads.remove(listOf(it.download.id))
                    }
                },
                onAllDownloads = {
                    model.closeDownloadPanel()
                    onAllDownloads()
                },
            ),
        )
    }
    if (hasTwoPanes()) {
        Dialog(model::closeDownloadPanel) {
            Surface(
                Modifier.widthIn(max = 400.dp),
                shape = MaterialTheme.shapes.extraLarge,
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
            ) {
                Box(Modifier.padding(top = 24.dp)) { content() }
            }
        }
    } else {
        val sheet = rememberBottomSheetState(SheetValue.Hidden, setOf(SheetValue.Hidden, SheetValue.Expanded))
        ModalBottomSheet(model::closeDownloadPanel, sheetState = sheet) { content() }
    }
    removal?.let {
        RemovalDialog(
            removal = it,
            onConfirm = {
                removal = null
                downloads.remove(it.episodes.map { episode -> episode.download.id })
            },
            onDismiss = { removal = null },
        )
    }
}

@Composable
internal fun DownloadPanelContent(
    episodeTitle: String,
    panel: DownloadPanel,
    episodes: List<SavedEpisode>,
    active: ActiveDownload?,
    waiting: Int?,
    actions: PanelActions,
) {
    Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(bottom = 16.dp)) {
        Text(
            listOf(episodeTitle, authorsText(panel.translation)).filter { it.isNotBlank() }.joinToString(" · "),
            Modifier.padding(start = 24.dp, end = 24.dp, bottom = 8.dp),
            style = MaterialTheme.typography.titleMedium,
        )
        if (waiting == R.string.download_waits_for_wifi) {
            WifiNotice(Modifier.padding(horizontal = 24.dp, vertical = 8.dp))
        }
        panel.qualities(episodes).forEach { (height, saved) ->
            key(height) {
                QualityRow(
                    height = height,
                    size = panel.sizes[height] ?: 0,
                    saved = saved,
                    active = active?.takeIf { it.id == saved?.download?.id },
                    waiting = waiting,
                    actions = actions,
                )
            }
        }
        val error = panel.error
        if (error != null) {
            Text(stringResource(error), Modifier.padding(horizontal = 24.dp, vertical = 12.dp))
        } else if (panel.heights.isEmpty()) {
            LoadingBox(Modifier.fillMaxWidth())
        }
        PlainButton(actions.onAllDownloads, Modifier.padding(horizontal = 12.dp)) {
            Text(stringResource(R.string.downloads_all))
        }
    }
}

@Composable
internal fun WifiNotice(modifier: Modifier = Modifier) {
    Row(modifier, Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
        Icon(Icons.Default.Warning, null, tint = MaterialTheme.colorScheme.error)
        Text(stringResource(R.string.download_no_wifi), style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun QualityRow(
    height: Int,
    size: Long,
    saved: SavedEpisode?,
    active: ActiveDownload?,
    waiting: Int?,
    actions: PanelActions,
) {
    val download = saved?.download
    val isDone = download?.status == DownloadStatus.DONE
    val bytes = active?.bytes ?: saved?.bytes ?: 0
    val total = active?.totalBytes ?: download?.totalBytes ?: 0
    val shownSize = when {
        isDone -> bytes
        total > 0 -> total
        else -> size
    }
    val title = listOfNotNull(
        "${height}p",
        if (shownSize > 0) fileSize(LocalResources.current, shownSize) else null,
    )
    Row(
        Modifier
            .clickable(
                enabled = download == null,
                onClickLabel = stringResource(R.string.download),
                role = Role.Button,
            ) { actions.onDownload(height) }
            .heightIn(min = 64.dp)
            .padding(start = 24.dp, end = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f).padding(vertical = 8.dp), Arrangement.spacedBy(4.dp)) {
            Text(title.joinToString(" · "))
            if (download != null) {
                Text(
                    if (isDone) {
                        stringResource(R.string.download_done)
                    } else {
                        statusText(download, bytes, total, active != null, waiting)
                    },
                    color = when (download.status) {
                        DownloadStatus.DONE -> MaterialTheme.colorScheme.primary
                        DownloadStatus.FAILED -> MaterialTheme.colorScheme.error
                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            if (!isDone && total > 0) {
                LinearProgressIndicator(progress = { bytes.toFloat() / total }, Modifier.fillMaxWidth())
            }
        }
        if (download == null) {
            Icon(painterResource(R.drawable.download), null, Modifier.padding(12.dp))
        } else {
            StatusButton(download, actions.onPause, actions.onResume)
            IconButton({ actions.onRemove(saved) }) {
                Icon(
                    if (isDone) Icons.Default.Delete else Icons.Default.Close,
                    stringResource(if (isDone) R.string.download_remove else R.string.cancel),
                )
            }
        }
    }
}

@Composable
internal fun TranslationDownload(status: DownloadStatus?, progress: ActiveDownload?, onClick: () -> Unit) {
    IconButton(onClick) { DownloadIcon(status, progress) }
}

@Composable
private fun DownloadIcon(status: DownloadStatus?, progress: ActiveDownload?) {
    val text = when {
        status == null -> stringResource(R.string.download)
        progress != null -> progressText(LocalResources.current, progress.bytes, progress.totalBytes)
        else -> stringResource(downloadStatusText(status))
    }
    when (status) {
        null -> Icon(painterResource(R.drawable.download), text)

        DownloadStatus.DONE -> Icon(Icons.Default.Check, text, tint = MaterialTheme.colorScheme.primary)

        DownloadStatus.PAUSED -> Icon(painterResource(R.drawable.player_pause), text)

        DownloadStatus.FAILED -> Icon(Icons.Default.Warning, text, tint = MaterialTheme.colorScheme.error)

        DownloadStatus.QUEUED -> {
            val modifier = Modifier.size(24.dp).semantics { contentDescription = text }
            if (progress != null && progress.totalBytes == 0L) {
                CircularProgressIndicator(modifier, strokeWidth = 3.dp)
            } else {
                CircularProgressIndicator(
                    progress = { if (progress == null) 0f else progress.bytes.toFloat() / progress.totalBytes },
                    modifier = modifier,
                    strokeWidth = 3.dp,
                )
            }
        }
    }
}
