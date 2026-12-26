package io.github.m201200.anime365.series

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.add
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Edit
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
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.viewmodel.compose.viewModel
import io.github.m201200.anime365.components.BorderButton
import io.github.m201200.anime365.components.Loaded
import io.github.m201200.anime365.components.MainButton
import io.github.m201200.anime365.components.PlainButton
import io.github.m201200.anime365.components.Poster
import io.github.m201200.anime365.components.hasSideRail
import io.github.m201200.anime365.components.hasTwoPanes
import io.github.m201200.anime365.components.isTabletSize
import io.github.m201200.anime365.core.api.Episode
import io.github.m201200.anime365.core.api.Genre
import io.github.m201200.anime365.core.api.ListEntry
import io.github.m201200.anime365.core.api.Series
import io.github.m201200.anime365.core.seasonFilters
import io.github.m201200.anime365.list.ListEditor
import io.github.m201200.anime365.shared.AppServices
import io.github.m201200.anime365.shared.Palette
import io.github.m201200.anime365.shared.R
import io.github.m201200.anime365.shared.displayTitle
import io.github.m201200.anime365.shared.list.ListEntryViewModel
import io.github.m201200.anime365.shared.list.listEntryDetails
import io.github.m201200.anime365.shared.loading.LoadState
import io.github.m201200.anime365.shared.rating
import io.github.m201200.anime365.shared.rememberPulse
import io.github.m201200.anime365.shared.series.SeriesViewModel
import io.github.m201200.anime365.shared.series.isWatched
import io.github.m201200.anime365.shared.series.nextEpisode
import io.github.m201200.anime365.shared.statusText
import io.github.m201200.anime365.shared.withColoredStars

internal const val COLLAPSED_DESCRIPTION_LINES = 5
internal const val INFO_SHARE = 0.7f
private val posterWidth = 132.dp
private val tabletPosterWidth = 184.dp

@Composable
internal fun headerPosterWidth(): Dp = if (isTabletSize()) tabletPosterWidth else posterWidth

@Composable
internal fun isTitleOnlyInBar(): Boolean = hasSideRail() && !isTabletSize()

@Composable
internal fun episodeColumns(): Int = when {
    hasTwoPanes() -> 3
    hasSideRail() -> 2
    else -> 1
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SeriesScreen(
    services: AppServices,
    id: Int,
    onEpisode: (Int) -> Unit,
    onGenre: (Genre) -> Unit,
    onSeason: (String) -> Unit,
    onDownloadAll: () -> Unit,
    onBack: () -> Unit,
) {
    val model = viewModel { SeriesViewModel(services, id) }
    val list = viewModel { ListEntryViewModel(services, id) }

    LifecycleResumeEffect(Unit) {
        list.onShown()
        onPauseOrDispose {}
    }

    Column(Modifier.fillMaxSize()) {
        TopAppBar(
            title = {
                Text(
                    model.series.value?.displayTitle.orEmpty(),
                    maxLines = if (isTitleOnlyInBar()) 2 else 1,
                    overflow = TextOverflow.Ellipsis,
                )
            },
            navigationIcon = {
                IconButton(onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.back)) }
            },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = Palette.bar),
        )
        Loaded(
            model.series.state,
            {
                model.series.refresh()
                if (list.entry.state is LoadState.Failed) list.entry.refresh()
            },
            Modifier.fillMaxSize(),
            loading = { SeriesSkeleton(hasActions = services.session.isSignedIn) },
        ) { series ->
            SeriesContent(
                series,
                list.entry.value,
                onEpisode,
                onGenre,
                onSeason,
                onDownloadAll.takeIf { services.session.isSignedIn },
            ) {
                if (services.session.isSignedIn) {
                    Loaded(
                        list.entry.state,
                        list.entry::refresh,
                        Modifier.fillMaxWidth(),
                        loading = {
                            val pulse = rememberPulse()
                            ActionsSkeleton(Modifier.graphicsLayer { alpha = pulse.value })
                        },
                    ) { entry ->
                        SeriesActions(
                            series,
                            entry,
                            list.isAdding,
                            list.addError,
                            onEpisode,
                            onAdd = list::add,
                            onEdit = { list.edit(it, series.numberOfEpisodes) },
                        )
                    }
                }
            }
        }
    }
    list.editor?.let { ListEditor(it, list::closeEditor) }
}

@Composable
internal fun SeriesContent(
    series: Series,
    entry: ListEntry?,
    onEpisode: (Int) -> Unit,
    onGenre: (Genre) -> Unit,
    onSeason: (String) -> Unit,
    onDownloadAll: (() -> Unit)?,
    actions: @Composable () -> Unit,
) {
    val description = series.descriptions.firstOrNull { it.value.isNotBlank() }
    val padding = WindowInsets.navigationBars
        .only(WindowInsetsSides.Bottom)
        .add(WindowInsets(bottom = 16.dp))
        .asPaddingValues()
    val isWide = hasSideRail()
    val hasSidePanel = hasTwoPanes()
    val episodeColumns = episodeColumns()
    LazyColumn(Modifier.fillMaxSize(), contentPadding = padding) {
        item {
            Row {
                Column(Modifier.weight(INFO_SHARE)) {
                    if (isWide) {
                        WideHeader(series, onGenre, onSeason, actions)
                    } else {
                        NarrowHeader(series, onGenre, onSeason, actions)
                    }
                    if (description != null) DescriptionText(description.value.trim(), description.source)
                    if (!hasSidePanel) SeriesReferences(series, isCollapsible = true)
                }
                if (hasSidePanel) {
                    SeriesReferences(series, isCollapsible = false, Modifier.weight(1 - INFO_SHARE))
                }
            }
        }
        episodes(series, entry, episodeColumns, onEpisode, onDownloadAll)
    }
}

private fun LazyListScope.episodes(
    series: Series,
    entry: ListEntry?,
    columns: Int,
    onEpisode: (Int) -> Unit,
    onDownloadAll: (() -> Unit)?,
) {
    val episodes = series.episodes.filter { it.isActive == 1 }
    item {
        EpisodesPanel(Modifier.padding(top = 16.dp), isStart = true, isEnd = episodes.isEmpty()) {
            Row(Modifier.padding(end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    stringResource(if (episodes.isEmpty()) R.string.series_no_episodes else R.string.series_episodes),
                    Modifier.weight(1f).padding(16.dp),
                    style = MaterialTheme.typography.titleMedium,
                )
                if (onDownloadAll != null && episodes.isNotEmpty()) {
                    PlainButton(onDownloadAll) {
                        Icon(
                            painterResource(R.drawable.download),
                            contentDescription = null,
                            Modifier.padding(end = 8.dp).size(18.dp),
                        )
                        Text(stringResource(R.string.download_all))
                    }
                }
            }
        }
    }
    val rows = episodes.chunked(columns)
    items(rows, key = { it.first().id }) { row ->
        val isEnd = row == rows.last()
        EpisodesPanel(isEnd = isEnd) {
            if (columns == 1) {
                val episode = row.single()
                HorizontalDivider(Modifier.padding(horizontal = 16.dp))
                EpisodeRow(episode, isWatched(episode, series, entry)) { onEpisode(episode.id) }
            } else {
                Row(
                    Modifier
                        .padding(start = 16.dp, end = 16.dp, bottom = if (isEnd) 16.dp else 8.dp)
                        .height(IntrinsicSize.Min),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    row.forEach { episode ->
                        Surface(
                            Modifier.weight(1f).fillMaxHeight(),
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.surfaceContainerHighest,
                        ) {
                            EpisodeRow(episode, isWatched(episode, series, entry)) { onEpisode(episode.id) }
                        }
                    }
                    repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
                }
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
private fun NarrowHeader(
    series: Series,
    onGenre: (Genre) -> Unit,
    onSeason: (String) -> Unit,
    actions: @Composable () -> Unit,
) {
    Row(Modifier.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        Poster(series.posterUrl, Modifier.width(headerPosterWidth()))
        SeriesTitle(series)
    }
    SeriesTags(series, onGenre, onSeason, Modifier.padding(start = 16.dp, end = 16.dp, bottom = 8.dp))
    Box(Modifier.padding(horizontal = 16.dp)) { actions() }
}

@Composable
private fun WideHeader(
    series: Series,
    onGenre: (Genre) -> Unit,
    onSeason: (String) -> Unit,
    actions: @Composable () -> Unit,
) {
    Row(
        Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(24.dp),
    ) {
        Poster(series.posterUrl, Modifier.width(headerPosterWidth()))
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            SeriesTitle(series)
            SeriesTags(series, onGenre, onSeason)
            actions()
        }
    }
}

@Composable
private fun SeriesTitle(series: Series) {
    val details = listOfNotNull(
        series.typeTitle,
        series.season.takeIf { seasonFilters(it) == null },
        series.numberOfEpisodes.takeIf { it > 0 }?.let { stringResource(R.string.series_episode_count, it) },
    )
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        if (!isTitleOnlyInBar()) Text(series.displayTitle, style = MaterialTheme.typography.titleLarge)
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

@Composable
internal fun SeriesActions(
    series: Series,
    entry: ListEntry?,
    isAdding: Boolean,
    addError: Int?,
    onEpisode: (Int) -> Unit,
    onAdd: () -> Unit,
    onEdit: (ListEntry) -> Unit,
) {
    if (hasSideRail()) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            if (entry != null) ListEntryStatus(entry, series.numberOfEpisodes) { onEdit(entry) }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                WatchButton(series, entry, onEpisode)
                if (entry == null) {
                    BorderButton(onAdd, enabled = !isAdding) {
                        Icon(
                            Icons.Default.Add,
                            contentDescription = null,
                            Modifier.padding(end = 8.dp).size(18.dp),
                        )
                        Text(stringResource(R.string.list_add))
                    }
                }
            }
            if (addError != null) Text(stringResource(addError), color = MaterialTheme.colorScheme.error)
        }
    } else {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            WatchButton(series, entry, onEpisode, Modifier.fillMaxWidth())
            if (entry == null) {
                AddToListButton(isAdding, addError, onAdd)
            } else {
                ListEntryCard(entry, series.numberOfEpisodes) { onEdit(entry) }
            }
        }
    }
}

@Composable
private fun ListEntryStatus(entry: ListEntry, episodeTotal: Int, onEdit: () -> Unit) {
    val status = entry.status?.let { stringResource(statusText(it)) }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(
            withColoredStars(listOfNotNull(status, listEntryDetails(entry, episodeTotal)).joinToString(" · ")),
            Modifier.weight(1f, fill = false),
            style = MaterialTheme.typography.bodyMedium,
        )
        PlainButton(onEdit) {
            Icon(Icons.Default.Edit, contentDescription = null, Modifier.padding(end = 8.dp).size(18.dp))
            Text(stringResource(R.string.list_edit))
        }
    }
    entry.comment?.takeIf { it.isNotBlank() }?.let {
        Text(
            it,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun WatchButton(
    series: Series,
    entry: ListEntry?,
    onEpisode: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val episode = nextEpisode(series, entry) ?: return
    val isStarted = entry != null && entry.episodes > 0
    MainButton({ onEpisode(episode.id) }, modifier) {
        Icon(Icons.Default.PlayArrow, contentDescription = null)
        Text(stringResource(if (isStarted) R.string.series_continue else R.string.series_start))
    }
}

@Composable
internal fun AddToListButton(isAdding: Boolean, error: Int?, onAdd: () -> Unit) {
    Column(Modifier.fillMaxWidth()) {
        BorderButton(onAdd, Modifier.fillMaxWidth(), enabled = !isAdding) { Text(stringResource(R.string.list_add)) }
        if (error != null) Text(stringResource(error), color = MaterialTheme.colorScheme.error)
    }
}

@Composable
internal fun ListEntryCard(entry: ListEntry, episodeTotal: Int, onEdit: () -> Unit) {
    OutlinedCard(onEdit, Modifier.fillMaxWidth()) {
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
                entry.comment?.takeIf { it.isNotBlank() }?.let {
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
        verticalAlignment = Alignment.CenterVertically,
        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
    ) { Text(episode.episodeFull) }
}
