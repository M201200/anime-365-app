package io.github.m201200.anime365.tv.series

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.gestures.BringIntoViewSpec
import androidx.compose.foundation.gestures.LocalBringIntoViewSpec
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.tv.material3.Icon
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import coil3.compose.AsyncImage
import io.github.m201200.anime365.core.api.ListEntry
import io.github.m201200.anime365.core.api.Series
import io.github.m201200.anime365.core.seasonFilters
import io.github.m201200.anime365.shared.AppServices
import io.github.m201200.anime365.shared.R
import io.github.m201200.anime365.shared.displayTitle
import io.github.m201200.anime365.shared.genreIcon
import io.github.m201200.anime365.shared.list.ListEntryViewModel
import io.github.m201200.anime365.shared.loading.LoadState
import io.github.m201200.anime365.shared.originalTitle
import io.github.m201200.anime365.shared.rating
import io.github.m201200.anime365.shared.series.SeriesViewModel
import io.github.m201200.anime365.shared.series.isWatched
import io.github.m201200.anime365.shared.series.nextEpisode
import io.github.m201200.anime365.shared.withColoredStars
import io.github.m201200.anime365.tv.components.FocusableBox
import io.github.m201200.anime365.tv.components.Loaded
import io.github.m201200.anime365.tv.components.MainButton
import io.github.m201200.anime365.tv.components.POSTER_RATIO
import io.github.m201200.anime365.tv.components.PlainButton
import io.github.m201200.anime365.tv.components.ghostButtonColors
import io.github.m201200.anime365.tv.components.rememberPulse
import io.github.m201200.anime365.tv.list.ListEditorPanel

private const val DESCRIPTION_LINES = 3
private const val EPISODE_SKELETON_ROWS = 2
internal val screenSide = 48.dp
private val posterWidth = 184.dp
private val referencesWidth = 240.dp
private val scrollMargin = 40.dp
private val actionHeight = 40.dp
private val tagHeight = 28.dp

private enum class SeriesArea { TAGS, DESCRIPTION, ACTIONS, REFERENCES, LIST, EPISODES }

@Composable
fun SeriesScreen(
    services: AppServices,
    id: Int,
    onEpisode: (Int) -> Unit,
    onGenre: (Int) -> Unit,
    onSeason: (String) -> Unit,
) {
    val model = viewModel { SeriesViewModel(services, id) }
    val list = viewModel { ListEntryViewModel(services, id) }
    val isSignedIn = services.session.isSignedIn

    LifecycleResumeEffect(Unit) {
        list.onShown()
        onPauseOrDispose {}
    }
    val errorMargin = if (model.series.state is LoadState.Failed) {
        Modifier.padding(horizontal = screenSide, vertical = 24.dp)
    } else {
        Modifier
    }
    Loaded(
        model.series.state,
        model.series::refresh,
        { SeriesSkeleton() },
        Modifier.fillMaxSize().then(errorMargin),
    ) { series ->
        val entryState = list.entry.state
        val hasNoNextEpisode = entryState is LoadState.Ready && nextEpisode(series, entryState.value) == null
        SeriesContent(
            series = series,
            entry = list.entry.value,
            hasActions = isSignedIn && !hasNoNextEpisode,
            onEpisode = onEpisode,
            onGenre = onGenre,
            onSeason = onSeason,
            listCard = {
                if (isSignedIn && entryState !is LoadState.Failed) {
                    ListCard(
                        entry = list.entry.value,
                        isLoading = entryState is LoadState.Loading,
                        episodeTotal = series.numberOfEpisodes,
                        addError = list.addError,
                        onAdd = list::add,
                        onEdit = { list.edit(it, series.numberOfEpisodes) },
                    )
                }
            },
        ) {
            Loaded(entryState, list.entry::refresh, { ActionsSkeleton() }) { entry ->
                WatchButton(series, entry, onEpisode)
            }
        }
    }
    list.editor?.let { ListEditorPanel(it, list::closeEditor) }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun SeriesContent(
    series: Series,
    entry: ListEntry?,
    hasActions: Boolean,
    onEpisode: (Int) -> Unit,
    onGenre: (Int) -> Unit,
    onSeason: (String) -> Unit,
    listCard: @Composable () -> Unit,
    actions: @Composable () -> Unit,
) {
    var lastArea by rememberSaveable {
        mutableStateOf(
            when {
                hasActions -> SeriesArea.ACTIONS
                series.genres.isNotEmpty() -> SeriesArea.TAGS
                else -> SeriesArea.REFERENCES
            },
        )
    }
    var lastEpisode by rememberSaveable { mutableStateOf<Int?>(null) }
    val isLastAreaGone = lastArea == SeriesArea.ACTIONS && !hasActions
    val focusedArea = if (isLastAreaGone) SeriesArea.LIST else lastArea
    val focuses = remember { SeriesArea.entries.associateWith { FocusRequester() } }
    val episodes = remember(series) { series.episodes.filter { it.isActive == 1 } }
    val scroll = rememberLazyListState()
    val margin = with(LocalDensity.current) { scrollMargin.toPx() }
    val scrollSpec = remember(scroll, margin) { SeriesScrollSpec(scroll, margin) }
    val description = series.descriptions.map { it.value.trim() to it.source }.firstOrNull { it.first.isNotEmpty() }

    fun area(area: SeriesArea) = Modifier
        .focusRequester(focuses.getValue(area))
        .onFocusChanged { if (it.hasFocus) lastArea = area }

    fun Modifier.exitTo(target: SeriesArea, direction: FocusDirection) = focusProperties {
        onExit = { if (requestedFocusDirection == direction) focuses.getValue(target).requestFocus() }
    }

    LaunchedEffect(isLastAreaGone) {
        withFrameNanos {}
        focuses.getValue(focusedArea).requestFocus()
    }
    CompositionLocalProvider(LocalBringIntoViewSpec provides scrollSpec) {
        LazyColumn(
            Modifier.fillMaxSize().focusRestorer(focuses.getValue(focusedArea)),
            scroll,
            contentPadding = PaddingValues(vertical = 24.dp),
        ) {
            item {
                Row(
                    Modifier.padding(start = screenSide, end = screenSide, bottom = 24.dp),
                    Arrangement.spacedBy(24.dp),
                ) {
                    AsyncImage(
                        series.posterUrl,
                        contentDescription = null,
                        Modifier
                            .width(posterWidth)
                            .aspectRatio(POSTER_RATIO)
                            .clip(MaterialTheme.shapes.medium)
                            .background(MaterialTheme.colorScheme.surfaceVariant),
                        contentScale = ContentScale.Crop,
                    )
                    Column(Modifier.weight(1f), Arrangement.spacedBy(10.dp)) {
                        SeriesTitle(series)
                        SeriesTags(series, onGenre, onSeason, focuses.getValue(SeriesArea.TAGS)) {
                            lastArea = SeriesArea.TAGS
                        }
                        if (description != null) {
                            ExpandableText(
                                title = stringResource(R.string.series_description),
                                text = AnnotatedString(description.first),
                                maxLines = DESCRIPTION_LINES,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = area(SeriesArea.DESCRIPTION).offset(x = -expandableTextInset),
                                source = description.second,
                            )
                        }
                        if (hasActions) {
                            Box(
                                area(SeriesArea.ACTIONS)
                                    .exitTo(SeriesArea.LIST, FocusDirection.Right)
                                    .focusGroup(),
                            ) { actions() }
                        }
                    }
                    Column(
                        (if (hasActions) Modifier.exitTo(SeriesArea.ACTIONS, FocusDirection.Left) else Modifier)
                            .width(referencesWidth)
                            .focusGroup(),
                        Arrangement.spacedBy(12.dp),
                    ) {
                        SeriesReferences(series, area(SeriesArea.REFERENCES).focusGroup())
                        Box(area(SeriesArea.LIST).focusGroup()) { listCard() }
                    }
                }
            }
            episodeGrid(
                episodes = episodes,
                isWatched = { isWatched(it, series, entry) },
                onEpisode = onEpisode,
                emptyModifier = area(SeriesArea.EPISODES),
                cardModifier = { episode ->
                    val modifier = Modifier.onFocusChanged {
                        if (it.isFocused) {
                            lastArea = SeriesArea.EPISODES
                            lastEpisode = episode.id
                        }
                    }
                    if (episode.id == (lastEpisode ?: episodes.first().id)) {
                        modifier.focusRequester(focuses.getValue(SeriesArea.EPISODES))
                    } else {
                        modifier
                    }
                },
            )
        }
    }
}

private class SeriesScrollSpec(private val scroll: LazyListState, private val margin: Float) : BringIntoViewSpec {
    override fun calculateScrollDistance(offset: Float, size: Float, containerSize: Float): Float {
        val fromTop = scroll.firstVisibleItemScrollOffset
        val end = offset + size + margin
        return when {
            scroll.firstVisibleItemIndex == 0 && end + fromTop <= containerSize -> -fromTop.toFloat()
            offset < margin -> offset - margin
            end > containerSize -> end - containerSize
            else -> 0f
        }
    }
}

@Composable
private fun SeriesTitle(series: Series) {
    val details = listOfNotNull(
        series.rating?.let { "★ $it" },
        series.typeTitle,
        series.season.takeIf { seasonFilters(it) == null },
        series.numberOfEpisodes.takeIf { it > 0 }?.let { stringResource(R.string.series_episode_count, it) },
        if (series.isAiring == 1) stringResource(R.string.series_ongoing) else null,
    )
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            series.displayTitle,
            style = MaterialTheme.typography.headlineSmall,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        if (series.originalTitle.isNotEmpty()) {
            Text(
                series.originalTitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Text(
            withColoredStars(details.filter { it.isNotEmpty() }.joinToString(" · ")),
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}

@Composable
private fun SeriesTags(
    series: Series,
    onGenre: (Int) -> Unit,
    onSeason: (String) -> Unit,
    lastTagFocus: FocusRequester,
    onFocus: () -> Unit,
) {
    val hasSeason = seasonFilters(series.season) != null
    if (series.genres.isEmpty() && !hasSeason) return
    var lastTag by rememberSaveable { mutableIntStateOf(0) }

    fun tag(index: Int) = Modifier
        .onFocusChanged {
            if (it.isFocused) {
                lastTag = index
                onFocus()
            }
        }
        .then(if (index == lastTag) Modifier.focusRequester(lastTagFocus) else Modifier)

    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        val genresStart = if (hasSeason) 1 else 0
        if (hasSeason) {
            Tag(rememberVectorPainter(Icons.Default.DateRange), series.season, { onSeason(series.season) }, tag(0))
        }
        series.genres.forEachIndexed { index, genre ->
            Tag(
                icon = painterResource(genreIcon(genre.id)),
                title = genre.title,
                onClick = { onGenre(genre.id) },
                modifier = tag(genresStart + index),
            )
        }
    }
}

@Composable
private fun Tag(icon: Painter, title: String, onClick: () -> Unit, modifier: Modifier) {
    PlainButton(
        onClick = onClick,
        modifier = modifier.height(tagHeight),
        colors = ghostButtonColors(),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.borderVariant),
        contentPadding = PaddingValues(horizontal = 8.dp),
    ) {
        Icon(icon, contentDescription = null, Modifier.size(16.dp))
        Text(title, Modifier.padding(start = 6.dp), style = MaterialTheme.typography.labelMedium, maxLines = 1)
    }
}

@Composable
internal fun WatchButton(series: Series, entry: ListEntry?, onEpisode: (Int) -> Unit) {
    val next = nextEpisode(series, entry) ?: return
    val isStarted = entry != null && entry.episodes > 0
    val action = stringResource(if (isStarted) R.string.series_continue else R.string.series_start)
    MainButton({ onEpisode(next.id) }, Modifier.height(actionHeight)) {
        Icon(painterResource(R.drawable.player_play), contentDescription = null, Modifier.size(20.dp))
        Text("$action · ${next.episodeFull}", Modifier.padding(start = 6.dp))
    }
}

@Composable
private fun ActionsSkeleton() {
    val pulse = rememberPulse()
    FocusableBox(
        Modifier
            .graphicsLayer { alpha = pulse.value }
            .size(280.dp, actionHeight)
            .background(MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.shapes.small),
    )
}

@Composable
internal fun SeriesSkeleton() {
    val pulse = rememberPulse()
    val block = Modifier.background(MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.shapes.small)
    val posterHeight = posterWidth / POSTER_RATIO
    Column(
        Modifier
            .graphicsLayer { alpha = pulse.value }
            .fillMaxSize()
            .padding(horizontal = screenSide, vertical = 24.dp),
        Arrangement.spacedBy(episodeSpacing),
    ) {
        Row(Modifier.padding(bottom = 60.dp), Arrangement.spacedBy(24.dp)) {
            Spacer(Modifier.size(posterWidth, posterHeight).then(block))
            FocusableBox(Modifier.weight(1f).height(posterHeight).then(block))
            Spacer(Modifier.size(referencesWidth, posterHeight).then(block))
        }
        repeat(EPISODE_SKELETON_ROWS) {
            Row(horizontalArrangement = Arrangement.spacedBy(episodeSpacing)) {
                repeat(EPISODE_COLUMNS) { Spacer(Modifier.weight(1f).height(episodeHeight).then(block)) }
            }
        }
    }
}
