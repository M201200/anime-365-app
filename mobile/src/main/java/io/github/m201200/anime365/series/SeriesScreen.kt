package io.github.m201200.anime365.series

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.add
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.viewmodel.compose.viewModel
import io.github.m201200.anime365.components.BorderButton
import io.github.m201200.anime365.components.Loaded
import io.github.m201200.anime365.components.MainButton
import io.github.m201200.anime365.components.PlainButton
import io.github.m201200.anime365.components.Poster
import io.github.m201200.anime365.components.withColoredStars
import io.github.m201200.anime365.core.api.Episode
import io.github.m201200.anime365.core.api.ListEntry
import io.github.m201200.anime365.core.api.Series
import io.github.m201200.anime365.core.seasonFilters
import io.github.m201200.anime365.list.ListEditor
import io.github.m201200.anime365.list.listEntryDetails
import io.github.m201200.anime365.shared.AppServices
import io.github.m201200.anime365.shared.R
import io.github.m201200.anime365.shared.displayTitle
import io.github.m201200.anime365.shared.rating
import io.github.m201200.anime365.shared.series.SeriesViewModel
import io.github.m201200.anime365.shared.series.isWatched
import io.github.m201200.anime365.shared.series.nextEpisode
import io.github.m201200.anime365.shared.statusText

private const val COLLAPSED_DESCRIPTION_LINES = 5

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SeriesScreen(
    services: AppServices,
    id: Int,
    onEpisode: (Int) -> Unit,
    onGenre: (Int) -> Unit,
    onSeason: (String) -> Unit,
    onBack: () -> Unit,
) {
    val model = viewModel { SeriesViewModel(services, id) }

    LifecycleResumeEffect(Unit) {
        model.onShown()
        onPauseOrDispose {}
    }

    Column(Modifier.fillMaxSize()) {
        TopAppBar(
            title = {
                Text(model.series.value?.displayTitle.orEmpty(), maxLines = 1, overflow = TextOverflow.Ellipsis)
            },
            navigationIcon = {
                IconButton(onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.back)) }
            },
        )
        Loaded(
            model.series.state,
            model.series::refresh,
            Modifier.fillMaxSize(),
            loading = { SeriesSkeleton(hasActions = services.session.isSignedIn) },
        ) { series ->
            SeriesContent(series, model.listEntry.value, onEpisode, onGenre, onSeason) {
                if (services.session.isSignedIn) {
                    Loaded(
                        model.listEntry.state,
                        model.listEntry::refresh,
                        Modifier.fillMaxWidth(),
                        loading = { ActionsSkeleton() },
                    ) { entry ->
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            WatchButton(series, entry, onEpisode)
                            if (entry == null) {
                                AddToListButton(model.isAdding, model.addError, model::addToList)
                            } else {
                                ListEntryCard(entry, series.numberOfEpisodes) { model.edit(entry) }
                            }
                        }
                    }
                }
            }
        }
    }
    model.editor?.let { ListEditor(it, model::closeEditor) }
}

@Composable
internal fun SeriesContent(
    series: Series,
    entry: ListEntry?,
    onEpisode: (Int) -> Unit,
    onGenre: (Int) -> Unit,
    onSeason: (String) -> Unit,
    actions: @Composable () -> Unit,
) {
    val episodes = series.episodes.filter { it.isActive == 1 }
    val description = series.descriptions.firstOrNull { it.value.isNotBlank() }
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = WindowInsets.navigationBars
            .only(WindowInsetsSides.Bottom)
            .add(WindowInsets(bottom = 16.dp))
            .asPaddingValues(),
    ) {
        item { SeriesHeader(series) }
        item { SeriesTags(series, onGenre, onSeason) }
        item { actions() }
        if (description != null) item { DescriptionText(description.value.trim(), description.source) }
        item { SeriesReferences(series) }
        item {
            EpisodesPanel(Modifier.padding(top = 16.dp), isStart = true, isEnd = episodes.isEmpty()) {
                Text(
                    stringResource(if (episodes.isEmpty()) R.string.series_no_episodes else R.string.series_episodes),
                    Modifier.padding(16.dp),
                    style = MaterialTheme.typography.titleMedium,
                )
            }
        }
        items(episodes, key = { it.id }) { episode ->
            EpisodesPanel(isEnd = episode == episodes.last()) {
                HorizontalDivider(Modifier.padding(horizontal = 16.dp))
                EpisodeRow(episode, isWatched(episode, series, entry)) { onEpisode(episode.id) }
            }
        }
    }
}

@Composable
private fun EpisodesPanel(
    modifier: Modifier = Modifier,
    isStart: Boolean = false,
    isEnd: Boolean = false,
    content: @Composable () -> Unit,
) {
    val rounded = MaterialTheme.shapes.large
    val straight = CornerSize(0.dp)
    Surface(
        modifier.fillMaxWidth().padding(horizontal = 8.dp),
        shape = rounded.copy(
            topStart = if (isStart) rounded.topStart else straight,
            topEnd = if (isStart) rounded.topEnd else straight,
            bottomEnd = if (isEnd) rounded.bottomEnd else straight,
            bottomStart = if (isEnd) rounded.bottomStart else straight,
        ),
        color = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Column { content() }
    }
}

@Composable
private fun SeriesHeader(series: Series) {
    val details = listOfNotNull(
        series.typeTitle,
        series.season.takeIf { seasonFilters(it) == null },
        series.numberOfEpisodes.takeIf { it > 0 }?.let { stringResource(R.string.series_episode_count, it) },
    )
    Row(Modifier.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        Poster(series.posterUrl, Modifier.width(132.dp))
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(series.displayTitle, style = MaterialTheme.typography.titleLarge)
            series.titles["romaji"]?.let {
                Text(
                    it,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                series.rating?.let { Text(withColoredStars("★ $it")) }
                if (series.isAiring == 1) Text(stringResource(R.string.series_ongoing))
            }
            Text(
                details.filter { it.isNotEmpty() }.joinToString(" · "),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
internal fun WatchButton(series: Series, entry: ListEntry?, onEpisode: (Int) -> Unit) {
    val episode = nextEpisode(series, entry) ?: return
    val isStarted = entry != null && entry.episodes > 0
    MainButton({ onEpisode(episode.id) }, Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
        Icon(Icons.Default.PlayArrow, contentDescription = null)
        Text(stringResource(if (isStarted) R.string.series_continue else R.string.series_start))
    }
}

@Composable
private fun AddToListButton(isAdding: Boolean, error: Int?, onAdd: () -> Unit) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
        BorderButton(onAdd, Modifier.fillMaxWidth(), enabled = !isAdding) { Text(stringResource(R.string.list_add)) }
        if (error != null) Text(stringResource(error), color = MaterialTheme.colorScheme.error)
    }
}

@Composable
internal fun ListEntryCard(entry: ListEntry, episodeTotal: Int, onEdit: () -> Unit) {
    OutlinedCard(onEdit, Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
        Row(
            Modifier.padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                entry.status?.let {
                    Text(stringResource(statusText(it)), style = MaterialTheme.typography.titleSmall)
                }
                Text(
                    withColoredStars(listEntryDetails(entry, episodeTotal)),
                    style = MaterialTheme.typography.bodySmall,
                )
                entry.comment?.let {
                    Text(
                        it,
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            PlainButton(onEdit) { Text(stringResource(R.string.list_edit)) }
        }
    }
}

@Composable
private fun DescriptionText(text: String, source: String) {
    var isExpanded by rememberSaveable { mutableStateOf(false) }
    var isLong by remember { mutableStateOf(false) }
    Column(Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp)) {
        Text(
            text,
            maxLines = if (isExpanded) Int.MAX_VALUE else COLLAPSED_DESCRIPTION_LINES,
            overflow = TextOverflow.Ellipsis,
            style = MaterialTheme.typography.bodyMedium,
            onTextLayout = { isLong = it.hasVisualOverflow || it.lineCount > COLLAPSED_DESCRIPTION_LINES },
        )
        if (isLong) {
            PlainButton({ isExpanded = !isExpanded }, contentPadding = PaddingValues(0.dp)) {
                Text(stringResource(if (isExpanded) R.string.series_less else R.string.series_more))
            }
        }
        if (source.isNotBlank()) {
            Text(
                stringResource(R.string.series_description_source, source),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun EpisodeRow(episode: Episode, isWatched: Boolean, onClick: () -> Unit) {
    val title: @Composable () -> Unit = { Text(episode.episodeTitle) }
    val watchedMark: @Composable () -> Unit = {
        Icon(Icons.Default.Check, stringResource(R.string.series_watched))
    }
    ListItem(
        onClick = onClick,
        supportingContent = title.takeIf { episode.episodeTitle.isNotBlank() },
        trailingContent = watchedMark.takeIf { isWatched },
        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
    ) { Text(episode.episodeFull) }
}
