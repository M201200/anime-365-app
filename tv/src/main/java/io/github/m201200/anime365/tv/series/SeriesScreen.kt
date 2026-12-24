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
import androidx.compose.material.icons.filled.Add
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.tv.material3.Border
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.Icon
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import coil3.compose.AsyncImage
import io.github.m201200.anime365.core.api.ListEntry
import io.github.m201200.anime365.core.api.Series
import io.github.m201200.anime365.shared.AppServices
import io.github.m201200.anime365.shared.R
import io.github.m201200.anime365.shared.displayTitle
import io.github.m201200.anime365.shared.genreIcon
import io.github.m201200.anime365.shared.list.ListEntryViewModel
import io.github.m201200.anime365.shared.list.listEntryDetails
import io.github.m201200.anime365.shared.originalTitle
import io.github.m201200.anime365.shared.rating
import io.github.m201200.anime365.shared.series.SeriesViewModel
import io.github.m201200.anime365.shared.series.isWatched
import io.github.m201200.anime365.shared.series.nextEpisode
import io.github.m201200.anime365.shared.statusText
import io.github.m201200.anime365.shared.withColoredStars
import io.github.m201200.anime365.tv.components.FocusableBox
import io.github.m201200.anime365.tv.components.Loaded
import io.github.m201200.anime365.tv.components.MainButton
import io.github.m201200.anime365.tv.components.POSTER_RATIO
import io.github.m201200.anime365.tv.components.PlainButton
import io.github.m201200.anime365.tv.components.focusBorderWidth
import io.github.m201200.anime365.tv.components.ghostButtonColors
import io.github.m201200.anime365.tv.components.rememberPulse

private const val DESCRIPTION_LINES = 4
private const val GENRE_LINES = 2
private const val EPISODE_SKELETON_ROWS = 2
internal val screenSide = 48.dp
private val posterWidth = 184.dp
private val referencesWidth = 240.dp
private val scrollMargin = 40.dp
private val actionHeight = 40.dp
private val descriptionInset = 8.dp

private enum class SeriesArea { DESCRIPTION, ACTIONS, REFERENCES, EPISODES }

@Composable
fun SeriesScreen(services: AppServices, id: Int, onEpisode: (Int) -> Unit) {
    val model = viewModel { SeriesViewModel(services, id) }
    val list = viewModel { ListEntryViewModel(services, id) }
    val isSignedIn = services.session.isSignedIn

    LifecycleResumeEffect(Unit) {
        list.onShown()
        onPauseOrDispose {}
    }
    Loaded(model.series.state, model.series::refresh, { SeriesSkeleton() }, Modifier.fillMaxSize()) { series ->
        SeriesContent(series, list.entry.value, hasActions = isSignedIn, onEpisode) {
            Loaded(list.entry.state, list.entry::refresh, { ActionsSkeleton() }) { entry ->
                SeriesActions(series, entry, list.isAdding, list.addError, onEpisode, list::add)
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun SeriesContent(
    series: Series,
    entry: ListEntry?,
    hasActions: Boolean,
    onEpisode: (Int) -> Unit,
    actions: @Composable () -> Unit,
) {
    var lastArea by rememberSaveable { mutableStateOf(if (hasActions) SeriesArea.ACTIONS else SeriesArea.EPISODES) }
    var lastEpisode by rememberSaveable { mutableStateOf<Int?>(null) }
    val startArea = remember { lastArea }
    val focuses = remember { SeriesArea.entries.associateWith { FocusRequester() } }
    val episodes = remember(series) { series.episodes.filter { it.isActive == 1 } }
    val scroll = rememberLazyListState()
    val margin = with(LocalDensity.current) { scrollMargin.toPx() }
    val scrollSpec = remember(scroll, margin) { SeriesScrollSpec(scroll, margin) }
    val description = series.descriptions.map { it.value.trim() to it.source }.firstOrNull { it.first.isNotEmpty() }

    fun area(area: SeriesArea) = Modifier
        .focusRequester(focuses.getValue(area))
        .onFocusChanged { if (it.hasFocus) lastArea = area }

    LaunchedEffect(Unit) {
        withFrameNanos {}
        focuses.getValue(startArea).requestFocus()
    }
    CompositionLocalProvider(LocalBringIntoViewSpec provides scrollSpec) {
        LazyColumn(
            Modifier.fillMaxSize().focusRestorer(focuses.getValue(lastArea)),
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
                        Genres(series)
                        if (description != null) {
                            Description(description.first, description.second, area(SeriesArea.DESCRIPTION))
                        }
                        if (hasActions) Box(area(SeriesArea.ACTIONS).focusGroup()) { actions() }
                    }
                    SeriesReferences(series, area(SeriesArea.REFERENCES).width(referencesWidth).focusGroup())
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
        series.season,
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
private fun Genres(series: Series) {
    if (series.genres.isEmpty()) return
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
        maxLines = GENRE_LINES,
    ) {
        series.genres.forEach { genre ->
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    painterResource(genreIcon(genre.id)),
                    contentDescription = null,
                    Modifier.size(18.dp),
                    MaterialTheme.colorScheme.primary,
                )
                Text(genre.title, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

@Composable
private fun Description(text: String, source: String, modifier: Modifier) {
    var isOpen by remember { mutableStateOf(false) }
    var isLong by remember { mutableStateOf(false) }
    val colors = MaterialTheme.colorScheme
    val shape = MaterialTheme.shapes.small
    Surface(
        onClick = { isOpen = true },
        modifier = modifier.offset(x = -descriptionInset).fillMaxWidth().focusProperties { canFocus = isLong },
        shape = ClickableSurfaceDefaults.shape(shape),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = colors.background,
            contentColor = colors.onSurfaceVariant,
            focusedContainerColor = colors.surfaceVariant,
            focusedContentColor = colors.onSurface,
            pressedContainerColor = colors.surfaceVariant,
            pressedContentColor = colors.onSurface,
        ),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1f),
        border = ClickableSurfaceDefaults.border(
            focusedBorder = Border(BorderStroke(focusBorderWidth, colors.primary), shape = shape),
        ),
    ) {
        Text(
            text,
            Modifier.padding(descriptionInset),
            style = MaterialTheme.typography.bodyMedium,
            maxLines = DESCRIPTION_LINES,
            overflow = TextOverflow.Ellipsis,
            onTextLayout = { isLong = it.hasVisualOverflow },
        )
    }
    if (isOpen) DescriptionDialog(text, source) { isOpen = false }
}

@Composable
internal fun SeriesActions(
    series: Series,
    entry: ListEntry?,
    isAdding: Boolean,
    addError: Int?,
    onEpisode: (Int) -> Unit,
    onAdd: () -> Unit,
) {
    val next = nextEpisode(series, entry)
    val leftFocus = remember { FocusRequester() }
    var wasAddChosen by remember { mutableStateOf(false) }
    LaunchedEffect(entry == null) { if (entry != null && wasAddChosen) leftFocus.requestFocus() }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            itemVerticalAlignment = Alignment.CenterVertically,
        ) {
            if (next != null) {
                val isStarted = entry != null && entry.episodes > 0
                val action = stringResource(if (isStarted) R.string.series_continue else R.string.series_start)
                MainButton({ onEpisode(next.id) }, Modifier.height(actionHeight).focusRequester(leftFocus)) {
                    Icon(painterResource(R.drawable.player_play), contentDescription = null, Modifier.size(20.dp))
                    Text("$action · ${next.episodeFull}", Modifier.padding(start = 6.dp))
                }
            }
            if (entry == null) {
                PlainButton(
                    onClick = {
                        wasAddChosen = true
                        onAdd()
                    },
                    modifier = Modifier.height(actionHeight),
                    enabled = !isAdding,
                    colors = ghostButtonColors(),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.border),
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, Modifier.size(18.dp))
                    Text(stringResource(R.string.list_add), Modifier.padding(start = 8.dp))
                }
            } else {
                val status = entry.status?.let { stringResource(statusText(it)) }
                val details = listEntryDetails(entry, series.numberOfEpisodes)
                val text = withColoredStars(listOfNotNull(status, details).joinToString(" · "))
                if (next == null) {
                    FocusableBox(Modifier.focusRequester(leftFocus)) {
                        Text(text, Modifier.padding(horizontal = 12.dp, vertical = 8.dp))
                    }
                } else {
                    Text(text)
                }
            }
        }
        if (addError != null) Text(stringResource(addError), color = MaterialTheme.colorScheme.error)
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
