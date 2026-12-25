package io.github.m201200.anime365.downloads

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenu
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import io.github.m201200.anime365.components.Loaded
import io.github.m201200.anime365.components.MainButton
import io.github.m201200.anime365.components.MessageBox
import io.github.m201200.anime365.components.PlainButton
import io.github.m201200.anime365.components.hasSideRail
import io.github.m201200.anime365.core.downloads.DownloadStatus
import io.github.m201200.anime365.shared.AppServices
import io.github.m201200.anime365.shared.Palette
import io.github.m201200.anime365.shared.R
import io.github.m201200.anime365.shared.authors
import io.github.m201200.anime365.shared.displayTitle
import io.github.m201200.anime365.shared.downloads.DownloadAllViewModel
import io.github.m201200.anime365.shared.downloads.EpisodeChoice
import io.github.m201200.anime365.shared.downloads.SeasonPage
import io.github.m201200.anime365.shared.downloads.downloadHeights
import io.github.m201200.anime365.shared.downloads.downloadStatusText
import io.github.m201200.anime365.shared.downloads.waitingText
import io.github.m201200.anime365.shared.translationTypeText

private val columns = GridCells.Adaptive(340.dp)

internal class DownloadChoice(
    val type: String,
    val team: String,
    val height: Int,
    val episodes: List<EpisodeChoice>,
    val excluded: Set<Int>,
)

internal class DownloadChoiceActions(
    val onType: (String) -> Unit,
    val onTeam: (String) -> Unit,
    val onHeight: (Int) -> Unit,
    val onToggle: (Int) -> Unit,
    val onSelectAll: (Boolean) -> Unit,
    val onDownload: (List<EpisodeChoice>) -> Unit,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DownloadAllScreen(services: AppServices, seriesId: Int, onAdded: () -> Unit, onBack: () -> Unit) {
    val model = viewModel { DownloadAllViewModel(services, seriesId) }
    val saved by services.downloads.episodes.collectAsStateWithLifecycle()
    val isWifiOnly by services.downloads.isWifiOnly.collectAsStateWithLifecycle()
    val canUseNetwork by services.downloads.canUseNetwork.collectAsStateWithLifecycle(true)
    val askForNotifications = rememberNotificationRequest()

    Column(Modifier.fillMaxSize()) {
        TopAppBar(
            title = {
                Column {
                    Text(stringResource(R.string.download_all), style = MaterialTheme.typography.titleMedium)
                    Text(
                        model.page.value?.series?.displayTitle.orEmpty(),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            },
            navigationIcon = {
                IconButton(onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.back)) }
            },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = Palette.bar),
        )
        Loaded(model.page.state, model.page::refresh, Modifier.fillMaxSize()) { page ->
            val type = model.type
            if (type == null) {
                MessageBox(stringResource(R.string.episode_no_translations), Modifier.fillMaxSize())
                return@Loaded
            }
            DownloadAllContent(
                page = page,
                choice = DownloadChoice(type, model.team, model.height, model.choices, model.excluded),
                saved = saved.orEmpty().map { it.download }
                    .filter { it.status != DownloadStatus.FAILED }
                    .associate { it.episodeId to it.status },
                waiting = waitingText(isWifiOnly).takeUnless { canUseNetwork },
                isAdding = model.isAdding,
                error = model.error,
                actions = DownloadChoiceActions(
                    onType = model::selectType,
                    onTeam = model::selectTeam,
                    onHeight = model::selectHeight,
                    onToggle = model::toggle,
                    onSelectAll = model::selectAll,
                    onDownload = {
                        askForNotifications()
                        model.download(it, onAdded)
                    },
                ),
            )
        }
    }
}

@Composable
internal fun DownloadAllContent(
    page: SeasonPage,
    choice: DownloadChoice,
    saved: Map<Int, DownloadStatus>,
    waiting: Int?,
    isAdding: Boolean,
    error: Int?,
    actions: DownloadChoiceActions,
) {
    val available = choice.episodes.filter { it.translation != null && it.episode.id !in saved }
    val chosen = available.filter { it.episode.id !in choice.excluded }
    Column(Modifier.fillMaxSize()) {
        LazyVerticalGrid(columns, Modifier.weight(1f), contentPadding = PaddingValues(bottom = 8.dp)) {
            item(span = { GridItemSpan(maxLineSpan) }) { Pickers(page, choice, actions) }
            item(span = { GridItemSpan(maxLineSpan) }) {
                SelectAllRow(chosen.size == available.size, actions.onSelectAll)
            }
            items(choice.episodes, key = { it.episode.id }) { episode ->
                EpisodeRow(
                    choice = episode,
                    saved = saved[episode.episode.id],
                    isChosen = episode in chosen,
                    onToggle = { actions.onToggle(episode.episode.id) },
                )
            }
        }
        Surface(color = Palette.bar) {
            Column(Modifier.fillMaxWidth().navigationBarsPadding().padding(16.dp), Arrangement.spacedBy(8.dp)) {
                if (waiting == R.string.download_waits_for_wifi) WifiNotice()
                if (error != null) Text(stringResource(error), color = MaterialTheme.colorScheme.error)
                MainButton(
                    { actions.onDownload(chosen) },
                    Modifier.fillMaxWidth(),
                    enabled = chosen.isNotEmpty() && !isAdding,
                ) {
                    Text(
                        if (chosen.isEmpty()) {
                            stringResource(R.string.download_choose)
                        } else {
                            stringResource(R.string.download_chosen, chosen.size)
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun Pickers(page: SeasonPage, choice: DownloadChoice, actions: DownloadChoiceActions) {
    val types = page.types.associateWith { stringResource(translationTypeText(it)) }
    val unknown = stringResource(R.string.translation_unknown_author)
    val teams = page.teams(choice.type).associate { team ->
        val name = team.name.ifBlank { unknown }
        team.name to stringResource(R.string.download_team_episodes, name, team.episodeCount, page.episodes.size)
    }
    val heights = downloadHeights.associateWith { "${it}p" }
    val content: @Composable (Modifier) -> Unit = { modifier ->
        Picker(stringResource(R.string.download_type), types.getValue(choice.type), types, actions.onType, modifier)
        Picker(stringResource(R.string.download_team), choice.team.ifBlank { unknown }, teams, actions.onTeam, modifier)
        Picker(stringResource(R.string.download_height), "${choice.height}p", heights, actions.onHeight, modifier)
    }
    if (hasSideRail()) {
        Row(Modifier.padding(16.dp), Arrangement.spacedBy(12.dp)) { content(Modifier.weight(1f)) }
    } else {
        Column(Modifier.padding(16.dp), Arrangement.spacedBy(8.dp)) { content(Modifier.fillMaxWidth()) }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun <T> Picker(
    label: String,
    selected: String,
    options: Map<T, String>,
    onSelect: (T) -> Unit,
    modifier: Modifier,
) {
    var isOpen by remember { mutableStateOf(false) }
    ExposedDropdownMenuBox(isOpen, { isOpen = it }, modifier) {
        OutlinedTextField(
            selected,
            onValueChange = {},
            Modifier.fillMaxWidth().menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable),
            readOnly = true,
            singleLine = true,
            label = { Text(label) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(isOpen) },
        )
        ExposedDropdownMenu(isOpen, { isOpen = false }) {
            options.forEach { (option, title) ->
                DropdownMenuItem(
                    text = { Text(title) },
                    onClick = {
                        isOpen = false
                        onSelect(option)
                    },
                )
            }
        }
    }
}

@Composable
private fun SelectAllRow(isAllChosen: Boolean, onSelectAll: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(start = 16.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            stringResource(R.string.series_episodes),
            Modifier.weight(1f),
            style = MaterialTheme.typography.titleMedium,
        )
        PlainButton({ onSelectAll(!isAllChosen) }) {
            Text(stringResource(if (isAllChosen) R.string.download_select_none else R.string.download_select_all))
        }
    }
}

@Composable
private fun EpisodeRow(
    choice: EpisodeChoice,
    saved: DownloadStatus?,
    isChosen: Boolean,
    onToggle: () -> Unit,
) {
    val translation = choice.translation
    val isAvailable = translation != null && saved == null
    val details = when {
        saved != null -> stringResource(downloadStatusText(saved))
        translation == null -> stringResource(R.string.download_no_translation)
        else -> if (choice.isOtherTeam) translation.authors else ""
    }
    val supportingText: @Composable () -> Unit = {
        Text(
            details,
            color = if (isAvailable) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    ListItem(
        checked = isChosen,
        onCheckedChange = { onToggle() },
        enabled = isAvailable,
        leadingContent = { Checkbox(isChosen || saved != null, onCheckedChange = null, enabled = isAvailable) },
        supportingContent = supportingText.takeIf { details.isNotEmpty() },
        verticalAlignment = Alignment.CenterVertically,
        colors = ListItemDefaults.colors(
            selectedContainerColor = Color.Transparent,
            selectedContentColor = MaterialTheme.colorScheme.onSurface,
        ),
    ) { Text(choice.episode.episodeFull) }
}
