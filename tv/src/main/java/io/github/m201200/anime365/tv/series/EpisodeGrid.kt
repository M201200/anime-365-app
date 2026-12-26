package io.github.m201200.anime365.tv.series

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Border
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.Icon
import androidx.tv.material3.LocalContentColor
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import io.github.m201200.anime365.core.api.Episode
import io.github.m201200.anime365.shared.Palette
import io.github.m201200.anime365.shared.R
import io.github.m201200.anime365.tv.components.Message
import io.github.m201200.anime365.tv.components.focusBorderWidth

private const val EPISODE_TITLE_ALPHA = 0.75f
internal const val EPISODE_COLUMNS = 3
internal val episodeHeight = 64.dp
internal val episodeSpacing = 8.dp
internal val panelPadding = 16.dp

internal fun LazyListScope.episodeGrid(
    episodes: List<Episode>,
    isWatched: (Episode) -> Boolean,
    onEpisode: (Int) -> Unit,
    emptyModifier: Modifier,
    cardModifier: (Episode) -> Modifier,
) {
    item {
        EpisodePanel(isStart = true, isEnd = episodes.isEmpty()) {
            Text(
                stringResource(R.string.series_episodes),
                Modifier.padding(horizontal = panelPadding, vertical = 12.dp),
                style = MaterialTheme.typography.titleMedium,
            )
            if (episodes.isEmpty()) Message(stringResource(R.string.series_no_episodes), emptyModifier)
        }
    }
    val rows = episodes.chunked(EPISODE_COLUMNS)
    items(rows, key = { it.first().id }) { row ->
        val isEnd = row == rows.last()
        EpisodePanel(isEnd = isEnd) {
            Row(
                Modifier.padding(
                    start = panelPadding,
                    end = panelPadding,
                    bottom = if (isEnd) panelPadding else episodeSpacing,
                ),
                Arrangement.spacedBy(episodeSpacing),
            ) {
                row.forEach { episode ->
                    EpisodeCard(
                        episode = episode,
                        isWatched = isWatched(episode),
                        onClick = { onEpisode(episode.id) },
                        modifier = cardModifier(episode).weight(1f),
                    )
                }
                repeat(EPISODE_COLUMNS - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
internal fun EpisodePanel(isStart: Boolean = false, isEnd: Boolean = false, content: @Composable () -> Unit) {
    val rounded = MaterialTheme.shapes.medium
    val straight = CornerSize(0.dp)
    val shape = rounded.copy(
        topStart = if (isStart) rounded.topStart else straight,
        topEnd = if (isStart) rounded.topEnd else straight,
        bottomEnd = if (isEnd) rounded.bottomEnd else straight,
        bottomStart = if (isEnd) rounded.bottomStart else straight,
    )
    Column(Modifier.padding(horizontal = screenSide).fillMaxWidth().background(Palette.card, shape)) { content() }
}

@Composable
private fun EpisodeCard(episode: Episode, isWatched: Boolean, onClick: () -> Unit, modifier: Modifier) {
    val scheme = MaterialTheme.colorScheme
    val shape = MaterialTheme.shapes.small
    Surface(
        onClick = onClick,
        modifier = modifier.height(episodeHeight),
        shape = ClickableSurfaceDefaults.shape(shape),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = scheme.surfaceVariant,
            contentColor = scheme.onSurface,
            focusedContainerColor = Palette.focused,
            focusedContentColor = scheme.onSurface,
            pressedContainerColor = Palette.focused,
            pressedContentColor = scheme.onSurface,
        ),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1.03f),
        border = ClickableSurfaceDefaults.border(
            focusedBorder = Border(BorderStroke(focusBorderWidth, scheme.primary), shape = shape),
        ),
    ) {
        Row(
            Modifier.fillMaxSize().padding(horizontal = 12.dp),
            Arrangement.spacedBy(8.dp),
            Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    episode.episodeFull,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (episode.episodeTitle.isNotBlank()) {
                    Text(
                        episode.episodeTitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = LocalContentColor.current.copy(alpha = EPISODE_TITLE_ALPHA),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            if (isWatched) Icon(Icons.Default.Check, stringResource(R.string.series_watched), Modifier.size(18.dp))
        }
    }
}
