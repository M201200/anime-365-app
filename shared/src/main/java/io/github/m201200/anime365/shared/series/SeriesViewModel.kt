package io.github.m201200.anime365.shared.series

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.m201200.anime365.core.api.Episode
import io.github.m201200.anime365.core.api.ListEntry
import io.github.m201200.anime365.core.api.Series
import io.github.m201200.anime365.shared.AppServices
import io.github.m201200.anime365.shared.loading.Loader

class SeriesViewModel(services: AppServices, id: Int) : ViewModel() {
    val series = Loader(viewModelScope, services.session::verify) { services.core.catalog.series(id) }
}

fun nextEpisode(series: Series, entry: ListEntry?): Episode? = series.episodes
    .filter { it.isActive == 1 && it.episodeType == series.type && it.episodeInt > 0 }
    .filterNot { isWatched(it, series, entry) }
    .minByOrNull { it.episodeInt }

fun isWatched(episode: Episode, series: Series, entry: ListEntry?): Boolean =
    entry != null &&
        episode.episodeType == series.type &&
        episode.episodeInt > 0 &&
        episode.episodeInt <= entry.episodes
