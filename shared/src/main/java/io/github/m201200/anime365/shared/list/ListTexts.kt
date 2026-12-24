package io.github.m201200.anime365.shared.list

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import io.github.m201200.anime365.core.api.ListEntry
import io.github.m201200.anime365.shared.R

@Composable
fun listEntryDetails(entry: ListEntry, episodeTotal: Int): String {
    val episodes = episodesText(entry.episodes, episodeTotal)
    return if (entry.score > 0) "$episodes · ★ ${entry.score}" else episodes
}

@Composable
fun episodesText(episodes: Int, total: Int): String = if (total > 0) {
    stringResource(R.string.list_episodes_of_total, episodes, total)
} else {
    stringResource(R.string.list_episodes, episodes)
}
