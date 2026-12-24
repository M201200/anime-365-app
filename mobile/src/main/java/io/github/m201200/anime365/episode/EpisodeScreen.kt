package io.github.m201200.anime365.episode

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.add
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import io.github.m201200.anime365.components.Loaded
import io.github.m201200.anime365.components.MessageBox
import io.github.m201200.anime365.core.api.Episode
import io.github.m201200.anime365.core.api.Translation
import io.github.m201200.anime365.shared.AppServices
import io.github.m201200.anime365.shared.R
import io.github.m201200.anime365.shared.displayTitle
import io.github.m201200.anime365.shared.episode.EpisodePage
import io.github.m201200.anime365.shared.episode.EpisodeViewModel
import io.github.m201200.anime365.shared.translationTypeText

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EpisodeScreen(
    services: AppServices,
    episodeId: Int,
    onSeries: (Int) -> Unit,
    onOtherEpisode: (Int) -> Unit,
    onBack: () -> Unit,
) {
    val model = viewModel { EpisodeViewModel(services, episodeId) }
    val page = model.page.value

    Column(Modifier.fillMaxSize()) {
        TopAppBar(
            title = {
                Column {
                    Text(
                        page?.series?.displayTitle.orEmpty(),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Text(page?.episode?.episodeFull.orEmpty(), style = MaterialTheme.typography.bodyMedium)
                }
            },
            navigationIcon = {
                IconButton(onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.back)) }
            },
            actions = {
                if (page != null) {
                    TextButton({ onSeries(page.series.id) }) { Text(stringResource(R.string.episode_open_series)) }
                }
            },
        )
        Loaded(model.page.state, model.page::refresh, Modifier.fillMaxSize()) { EpisodeContent(it, onOtherEpisode) }
    }
}

@Composable
internal fun EpisodeContent(page: EpisodePage, onOtherEpisode: (Int) -> Unit) {
    var selectedType by rememberSaveable { mutableStateOf(page.translations.keys.firstOrNull()) }
    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            NeighbourButton(R.string.episode_previous, page.previous, onOtherEpisode, Modifier.weight(1f))
            NeighbourButton(R.string.episode_next, page.next, onOtherEpisode, Modifier.weight(1f))
        }
        if (page.translations.isEmpty()) {
            MessageBox(stringResource(R.string.episode_no_translations), Modifier.fillMaxWidth())
        } else {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(page.translations.keys.toList()) { type ->
                    FilterChip(
                        selected = type == selectedType,
                        onClick = { selectedType = type },
                        label = { Text(stringResource(translationTypeText(type))) },
                    )
                }
            }
            LazyColumn(
                Modifier.fillMaxSize(),
                contentPadding = WindowInsets.navigationBars.add(WindowInsets(bottom = 16.dp)).asPaddingValues(),
            ) {
                items(page.translations[selectedType].orEmpty(), key = { it.id }) { TranslationRow(it) }
            }
        }
    }
}

@Composable
private fun NeighbourButton(title: Int, episode: Episode?, onOpen: (Int) -> Unit, modifier: Modifier) {
    OutlinedButton({ if (episode != null) onOpen(episode.id) }, modifier, enabled = episode != null) {
        Text(stringResource(title))
    }
}

@Composable
private fun TranslationRow(translation: Translation) {
    val quality: @Composable () -> Unit = { Text("${translation.height}p") }
    ListItem(trailingContent = quality.takeIf { translation.height > 0 }) {
        Text(translation.authorsSummary.ifBlank { stringResource(R.string.translation_unknown_author) })
    }
    HorizontalDivider(Modifier.padding(horizontal = 16.dp))
}
