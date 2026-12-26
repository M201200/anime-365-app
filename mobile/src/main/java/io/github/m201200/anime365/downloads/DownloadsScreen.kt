package io.github.m201200.anime365.downloads

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridItemSpan
import androidx.compose.foundation.lazy.staggeredgrid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.m201200.anime365.components.LoadingBox
import io.github.m201200.anime365.components.MainButton
import io.github.m201200.anime365.components.MessageBox
import io.github.m201200.anime365.components.PlainButton
import io.github.m201200.anime365.core.downloads.Download
import io.github.m201200.anime365.core.downloads.DownloadStatus
import io.github.m201200.anime365.shared.AppServices
import io.github.m201200.anime365.shared.Palette
import io.github.m201200.anime365.shared.R
import io.github.m201200.anime365.shared.downloads.ActiveDownload
import io.github.m201200.anime365.shared.downloads.SavedEpisode
import io.github.m201200.anime365.shared.downloads.downloadErrorText
import io.github.m201200.anime365.shared.downloads.downloadStatusText
import io.github.m201200.anime365.shared.downloads.fileSize
import io.github.m201200.anime365.shared.downloads.progressText
import io.github.m201200.anime365.shared.downloads.waitingText

private val columns = StaggeredGridCells.Adaptive(340.dp)
private val titleStart = 48.dp

internal class DownloadActions(
    val onOpen: (Int) -> Unit,
    val onPause: (Int) -> Unit,
    val onPauseAll: () -> Unit,
    val onResume: (Int) -> Unit,
    val onResumeAll: () -> Unit,
    val onRemove: (List<Int>) -> Unit,
)

internal class Removal(val episodes: List<SavedEpisode>, val isWholeAnime: Boolean)

@Composable
fun DownloadsScreen(services: AppServices, onEpisode: (Int) -> Unit, onBack: () -> Unit) {
    val downloads = services.downloads
    val episodes by downloads.episodes.collectAsStateWithLifecycle()
    val active by downloads.active.collectAsStateWithLifecycle()
    val isWifiOnly by downloads.isWifiOnly.collectAsStateWithLifecycle()
    val canUseNetwork by downloads.canUseNetwork.collectAsStateWithLifecycle(true)

    val actions = remember(downloads, onEpisode) {
        DownloadActions(
            onOpen = onEpisode,
            onPause = downloads::pause,
            onPauseAll = downloads::pauseAll,
            onResume = downloads::resume,
            onResumeAll = downloads::resumeAll,
            onRemove = downloads::remove,
        )
    }

    LifecycleResumeEffect(Unit) {
        downloads.refresh()
        onPauseOrDispose {}
    }

    DownloadsContent(
        episodes = episodes,
        active = active,
        waiting = waitingText(isWifiOnly).takeUnless { canUseNetwork },
        actions = actions,
        onBack = onBack,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun DownloadsContent(
    episodes: List<SavedEpisode>?,
    active: ActiveDownload?,
    waiting: Int?,
    actions: DownloadActions,
    onBack: () -> Unit,
) {
    var removal by remember { mutableStateOf<Removal?>(null) }
    val statuses = episodes.orEmpty().map { it.download.status }
    Column(Modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text(stringResource(R.string.downloads)) },
            navigationIcon = {
                IconButton(onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.back)) }
            },
            actions = {
                if (DownloadStatus.QUEUED in statuses) {
                    PlainButton(actions.onPauseAll) { Text(stringResource(R.string.download_pause)) }
                } else if (statuses.any { it != DownloadStatus.DONE }) {
                    PlainButton(actions.onResumeAll) { Text(stringResource(R.string.download_resume)) }
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = Palette.bar),
        )
        when {
            episodes == null -> LoadingBox(Modifier.fillMaxSize())
            episodes.isEmpty() -> MessageBox(stringResource(R.string.downloads_empty), Modifier.fillMaxSize())
            else -> DownloadCards(episodes, active, waiting, actions, onAskRemoval = { removal = it })
        }
    }
    removal?.let {
        RemovalDialog(
            removal = it,
            onConfirm = {
                removal = null
                actions.onRemove(it.episodes.map { episode -> episode.download.id })
            },
            onDismiss = { removal = null },
        )
    }
}

@Composable
private fun DownloadCards(
    episodes: List<SavedEpisode>,
    active: ActiveDownload?,
    waiting: Int?,
    actions: DownloadActions,
    onAskRemoval: (Removal) -> Unit,
) {
    val groups = remember(episodes) { episodes.groupBy { it.download.seriesId }.toList() }
    var collapsed by rememberSaveable { mutableStateOf(emptyList<Int>()) }
    LazyVerticalStaggeredGrid(
        columns,
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        verticalItemSpacing = 8.dp,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item(span = StaggeredGridItemSpan.FullLine) {
            Text(
                stringResource(
                    R.string.downloads_used,
                    fileSize(LocalResources.current, episodes.sumOf { it.bytes }),
                ),
                Modifier.padding(vertical = 8.dp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodyMedium,
            )
        }
        items(groups, key = { (seriesId) -> seriesId }) { (seriesId, group) ->
            val isCollapsed = seriesId in collapsed
            AnimeCard(
                episodes = group,
                active = active,
                waiting = waiting,
                isCollapsed = isCollapsed,
                actions = actions,
                onToggle = { collapsed = if (isCollapsed) collapsed - seriesId else collapsed + seriesId },
                onAskRemoval = onAskRemoval,
            )
        }
        item(span = StaggeredGridItemSpan.FullLine) { Spacer(Modifier.navigationBarsPadding()) }
    }
}

@Composable
private fun AnimeCard(
    episodes: List<SavedEpisode>,
    active: ActiveDownload?,
    waiting: Int?,
    isCollapsed: Boolean,
    actions: DownloadActions,
    onToggle: () -> Unit,
    onAskRemoval: (Removal) -> Unit,
) {
    Surface(
        Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Column {
            AnimeHeader(
                episodes = episodes,
                isCollapsed = isCollapsed,
                onToggle = onToggle,
                onRemove = { onAskRemoval(Removal(episodes, isWholeAnime = true)) },
            )
            if (isCollapsed) return@Column
            episodes.forEach { episode ->
                val id = episode.download.id
                key(id) {
                    DownloadRow(
                        episode = episode,
                        active = active?.takeIf { it.id == id },
                        waiting = waiting,
                        actions = actions,
                        onRemove = {
                            if (episode.download.status == DownloadStatus.DONE) {
                                onAskRemoval(Removal(listOf(episode), isWholeAnime = false))
                            } else {
                                actions.onRemove(listOf(id))
                            }
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun AnimeHeader(
    episodes: List<SavedEpisode>,
    isCollapsed: Boolean,
    onToggle: () -> Unit,
    onRemove: () -> Unit,
) {
    val action = stringResource(if (isCollapsed) R.string.expand else R.string.collapse)
    val unfinished = episodes.count { it.download.status != DownloadStatus.DONE }
    val summary = listOfNotNull(
        stringResource(R.string.series_episode_count, episodes.distinctBy { it.download.episodeId }.size),
        fileSize(LocalResources.current, episodes.sumOf { it.bytes }),
        if (unfinished > 0) stringResource(R.string.download_left, unfinished) else null,
    )
    Row(
        Modifier
            .background(MaterialTheme.colorScheme.surfaceContainerHighest)
            .clickable(onClickLabel = action, onClick = onToggle)
            .heightIn(min = 72.dp)
            .padding(end = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.width(titleStart), Alignment.Center) {
            Icon(if (isCollapsed) Icons.Default.KeyboardArrowDown else Icons.Default.KeyboardArrowUp, action)
        }
        Column(Modifier.weight(1f).padding(vertical = 12.dp), Arrangement.spacedBy(4.dp)) {
            Text(
                episodes.first().download.seriesTitle,
                fontWeight = FontWeight.Bold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.titleMedium,
            )
            Text(
                summary.joinToString(" · "),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodySmall,
            )
        }
        IconButton(onRemove) { Icon(Icons.Default.Delete, stringResource(R.string.download_remove)) }
    }
}

@Composable
private fun DownloadRow(
    episode: SavedEpisode,
    active: ActiveDownload?,
    waiting: Int?,
    actions: DownloadActions,
    onRemove: () -> Unit,
) {
    val download = episode.download
    val isDone = download.status == DownloadStatus.DONE
    val bytes = active?.bytes ?: episode.bytes
    val total = active?.totalBytes ?: download.totalBytes
    Row(
        Modifier
            .clickable(enabled = isDone) { actions.onOpen(download.episodeId) }
            .heightIn(min = 56.dp)
            .padding(start = titleStart, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f).padding(vertical = 8.dp), Arrangement.spacedBy(2.dp)) {
            Text(
                listOf(download.episodeTitle, download.authors).filter { it.isNotBlank() }.joinToString(" · "),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.bodyMedium,
            )
            Text(
                "${heightText(download)} · ${statusText(download, bytes, total, active != null, waiting)}",
                color = if (download.status == DownloadStatus.FAILED) {
                    MaterialTheme.colorScheme.error
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                style = MaterialTheme.typography.bodySmall,
            )
            if (!isDone && total > 0) {
                LinearProgressIndicator(
                    progress = { bytes.toFloat() / total },
                    Modifier.fillMaxWidth().padding(top = 4.dp),
                )
            }
        }
        StatusButton(download, actions.onPause, actions.onResume)
        IconButton(onRemove) {
            Icon(
                if (isDone) Icons.Default.Delete else Icons.Default.Close,
                stringResource(if (isDone) R.string.download_remove else R.string.cancel),
                Modifier.size(20.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
internal fun StatusButton(download: Download, onPause: (Int) -> Unit, onResume: (Int) -> Unit) {
    val id = download.id
    when (download.status) {
        DownloadStatus.QUEUED -> IconButton({ onPause(id) }) {
            Icon(painterResource(R.drawable.player_pause), stringResource(R.string.download_pause))
        }

        DownloadStatus.PAUSED -> IconButton({ onResume(id) }) {
            Icon(Icons.Default.PlayArrow, stringResource(R.string.download_resume))
        }

        DownloadStatus.FAILED -> IconButton({ onResume(id) }) {
            Icon(Icons.Default.Refresh, stringResource(R.string.retry))
        }

        DownloadStatus.DONE -> Unit
    }
}

@Composable
private fun heightText(download: Download): String =
    if (download.isHeightExact) {
        "${download.height}p"
    } else {
        stringResource(
            R.string.download_height_limit,
            download.height,
        )
    }

@Composable
internal fun statusText(download: Download, bytes: Long, total: Long, isActive: Boolean, waiting: Int?): String {
    val resources = LocalResources.current
    val status = stringResource(downloadStatusText(download.status))
    return when (download.status) {
        DownloadStatus.DONE -> fileSize(resources, bytes)

        DownloadStatus.FAILED -> stringResource(downloadErrorText(download.error))

        DownloadStatus.PAUSED ->
            if (total > 0) "$status · ${progressText(resources, bytes, total)}" else status

        DownloadStatus.QUEUED -> when {
            isActive -> progressText(resources, bytes, total)
            waiting != null -> stringResource(waiting)
            else -> status
        }
    }
}

@Composable
internal fun RemovalDialog(removal: Removal, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.widthIn(max = 400.dp),
        title = {
            Text(
                stringResource(
                    if (removal.isWholeAnime) R.string.download_remove_all else R.string.download_remove_episode,
                ),
                Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center,
            )
        },
        text = {
            Column(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp), Alignment.CenterHorizontally) {
                Text(
                    removal.episodes.first().download.seriesTitle,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                )
                if (removal.isWholeAnime) {
                    AnimeRemovalText(removal.episodes)
                } else {
                    EpisodeRemovalText(removal.episodes.first())
                }
            }
        },
        confirmButton = {
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                MainButton(onConfirm, Modifier.fillMaxWidth()) { Text(stringResource(R.string.download_remove)) }
                PlainButton(onDismiss, Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.cancel), color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        },
    )
}

@Composable
private fun EpisodeRemovalText(episode: SavedEpisode) {
    val download = episode.download
    Text(
        listOf(download.episodeTitle, download.authors, "${download.height}p")
            .filter { it.isNotBlank() }
            .joinToString(" · "),
        textAlign = TextAlign.Center,
    )
    Text(
        stringResource(
            R.string.download_remove_episode_result,
            fileSize(LocalResources.current, episode.bytes),
        ),
        textAlign = TextAlign.Center,
    )
}

@Composable
private fun AnimeRemovalText(episodes: List<SavedEpisode>) {
    val (done, unfinished) = episodes.partition { it.download.status == DownloadStatus.DONE }
    val finished = done.distinctBy { it.download.episodeId }.size
    if (finished > 0) {
        val size = fileSize(LocalResources.current, episodes.sumOf { it.bytes })
        Text(
            stringResource(R.string.download_remove_all_result, finished, size),
            textAlign = TextAlign.Center,
        )
    }
    if (unfinished.isNotEmpty()) {
        Text(stringResource(R.string.download_remove_unfinished, unfinished.size), textAlign = TextAlign.Center)
    }
}
