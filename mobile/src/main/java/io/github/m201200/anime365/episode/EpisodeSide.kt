package io.github.m201200.anime365.episode

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import io.github.m201200.anime365.components.Loaded
import io.github.m201200.anime365.components.POSTER_RATIO
import io.github.m201200.anime365.components.Poster
import io.github.m201200.anime365.components.Skeleton
import io.github.m201200.anime365.core.api.Episode
import io.github.m201200.anime365.core.api.ListEntry
import io.github.m201200.anime365.core.api.Series
import io.github.m201200.anime365.list.ListEditor
import io.github.m201200.anime365.series.AddToListButton
import io.github.m201200.anime365.series.ListEntryCard
import io.github.m201200.anime365.shared.AppServices
import io.github.m201200.anime365.shared.R
import io.github.m201200.anime365.shared.TextSkeleton
import io.github.m201200.anime365.shared.displayTitle
import io.github.m201200.anime365.shared.list.ListEntryViewModel
import io.github.m201200.anime365.shared.rating
import io.github.m201200.anime365.shared.rememberPulse
import io.github.m201200.anime365.shared.series.isWatched
import io.github.m201200.anime365.shared.withColoredStars

private const val MAX_VISIBLE_EPISODES = 24
private const val SKELETON_EPISODES = 12
private val sidePosterWidth = 88.dp
private val episodeRowHeight = 56.dp
private val titledEpisodeRowHeight = 72.dp
private val listPadding = 4.dp

@Composable
internal fun EpisodeSide(
    services: AppServices,
    series: Series,
    episodeId: Int,
    onSeries: () -> Unit,
    onEpisode: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (!services.session.isSignedIn) {
        EpisodeSideContent(series, episodeId, entry = null, onSeries, onEpisode, modifier)
        return
    }
    val list = viewModel(key = "list entry ${series.id}") { ListEntryViewModel(services, series.id) }
    EpisodeSideContent(series, episodeId, list.entry.value, onSeries, onEpisode, modifier) {
        Loaded(
            list.entry.state,
            list.entry::refresh,
            Modifier.fillMaxWidth(),
            loading = {
                val pulse = rememberPulse()
                ListEntrySkeleton(Modifier.graphicsLayer { alpha = pulse.value })
            },
        ) { entry ->
            if (entry == null) {
                AddToListButton(list.isAdding, list.addError, list::add)
            } else {
                ListEntryCard(entry, series.numberOfEpisodes) { list.edit(entry, series.numberOfEpisodes) }
            }
        }
    }
    list.editor?.let { ListEditor(it, list::closeEditor) }
}

@Composable
internal fun EpisodeSideContent(
    series: Series,
    episodeId: Int,
    entry: ListEntry?,
    onSeries: () -> Unit,
    onEpisode: (Int) -> Unit,
    modifier: Modifier = Modifier,
    listEntry: @Composable () -> Unit = {},
) {
    SideColumn(modifier) {
        SeriesCard(series, onSeries)
        listEntry()
        Episodes(series, episodeId, entry, onEpisode)
    }
}

@Composable
internal fun EpisodeSideSkeleton(hasListEntry: Boolean, modifier: Modifier = Modifier) {
    val pulse = rememberPulse()
    SideColumn(modifier.graphicsLayer { alpha = pulse.value }) {
        SeriesCardSkeleton()
        if (hasListEntry) ListEntrySkeleton()
        EpisodesSkeleton()
    }
}

@Composable
private fun SeriesCardSkeleton() {
    Surface(
        Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Row(Modifier.padding(12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Skeleton(Modifier.width(sidePosterWidth).aspectRatio(POSTER_RATIO))
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                TextSkeleton(MaterialTheme.typography.titleMedium, Modifier.fillMaxWidth(0.9f))
                TextSkeleton(MaterialTheme.typography.bodyMedium, Modifier.width(56.dp))
                TextSkeleton(MaterialTheme.typography.bodySmall, Modifier.width(120.dp))
            }
        }
    }
}

@Composable
private fun EpisodesSkeleton() {
    Surface(
        Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Column {
            TextSkeleton(MaterialTheme.typography.titleMedium, Modifier.padding(16.dp).width(64.dp))
            HorizontalDivider()
            Column(Modifier.padding(horizontal = 20.dp, vertical = listPadding)) {
                repeat(SKELETON_EPISODES) {
                    Box(Modifier.height(episodeRowHeight), Alignment.CenterStart) {
                        TextSkeleton(MaterialTheme.typography.bodyLarge, Modifier.width(72.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun SideColumn(modifier: Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier
            .windowInsetsPadding(WindowInsets.navigationBars.only(WindowInsetsSides.Bottom))
            .padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        content = content,
    )
}

@Composable
private fun ListEntrySkeleton(modifier: Modifier = Modifier) =
    Skeleton(modifier.fillMaxWidth().height(64.dp), MaterialTheme.shapes.medium)

@Composable
private fun SeriesCard(series: Series, onClick: () -> Unit) {
    val details = listOfNotNull(
        series.typeTitle.takeIf { it.isNotEmpty() },
        series.numberOfEpisodes.takeIf { it > 0 }?.let { stringResource(R.string.series_episode_count, it) },
    )
    Surface(
        onClick,
        Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Row(Modifier.padding(12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Poster(series.posterUrl, Modifier.width(sidePosterWidth))
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    series.displayTitle,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    series.rating?.let { Text(withColoredStars("★ $it"), style = MaterialTheme.typography.bodyMedium) }
                    if (series.isAiring == 1) {
                        Text(stringResource(R.string.series_ongoing), style = MaterialTheme.typography.bodyMedium)
                    }
                }
                Text(
                    details.joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun Episodes(
    series: Series,
    episodeId: Int,
    entry: ListEntry?,
    onEpisode: (Int) -> Unit,
) {
    val episodes = series.episodes.filter { it.isActive == 1 }
    val listHeight = episodes.take(MAX_VISIBLE_EPISODES)
        .fold(listPadding * 2) { height, episode ->
            height + if (episode.episodeTitle.isBlank()) episodeRowHeight else titledEpisodeRowHeight
        }
    val position = episodes.indexOfFirst { it.id == episodeId }
    val scroll = rememberLazyListState(initialFirstVisibleItemIndex = (position - 1).coerceAtLeast(0))

    LaunchedEffect(position) {
        val visible = scroll.layoutInfo.visibleItemsInfo
        if (position >= 0 && visible.isNotEmpty() && visible.none { it.index == position }) {
            scroll.animateScrollToItem((position - 1).coerceAtLeast(0))
        }
    }
    Surface(
        Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Column {
            Text(
                stringResource(R.string.series_episodes),
                Modifier.padding(16.dp),
                style = MaterialTheme.typography.titleMedium,
            )
            HorizontalDivider()
            LazyColumn(Modifier.heightIn(max = listHeight).padding(listPadding), scroll) {
                items(episodes, key = { it.id }) { episode ->
                    SideEpisodeRow(episode, episode.id == episodeId, isWatched(episode, series, entry)) {
                        if (episode.id != episodeId) onEpisode(episode.id)
                    }
                }
            }
        }
    }
}

@Composable
private fun SideEpisodeRow(episode: Episode, isCurrent: Boolean, isWatched: Boolean, onClick: () -> Unit) {
    val title: @Composable () -> Unit = {
        Text(episode.episodeTitle, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
    val watchedMark: @Composable () -> Unit = {
        Icon(Icons.Default.Check, stringResource(R.string.series_watched))
    }
    ListItem(
        selected = isCurrent,
        onClick = onClick,
        supportingContent = title.takeIf { episode.episodeTitle.isNotBlank() },
        trailingContent = watchedMark.takeIf { isWatched },
        verticalAlignment = Alignment.CenterVertically,
        colors = ListItemDefaults.colors(
            containerColor = Color.Transparent,
            selectedContainerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
        ),
    ) { Text(episode.episodeFull) }
}
