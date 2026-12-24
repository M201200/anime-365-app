package io.github.m201200.anime365.shared.episode

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.m201200.anime365.core.api.Episode
import io.github.m201200.anime365.core.api.Series
import io.github.m201200.anime365.core.api.Translation
import io.github.m201200.anime365.shared.AppServices
import io.github.m201200.anime365.shared.loading.Loader

private val typeOrder = listOf("subRu", "voiceRu", "subEn", "voiceEn", "subUk", "voiceUk", "subJa", "voiceOther", "raw")

class EpisodeViewModel(services: AppServices, episodeId: Int) : ViewModel() {
    private val catalog = services.core.catalog

    val page = Loader(viewModelScope, services.session::verify) {
        val episode = catalog.episode(episodeId)
        EpisodePage(catalog.series(episode.seriesId), episode)
    }
}

class EpisodePage(val series: Series, val episode: Episode) {
    private val episodes = series.episodes.filter { it.isActive == 1 }
    private val index = episodes.indexOfFirst { it.id == episode.id }

    val previous: Episode? = if (index < 0) null else episodes.getOrNull(index - 1)
    val next: Episode? = if (index < 0) null else episodes.getOrNull(index + 1)
    val translations: Map<String, List<Translation>> = episode.translations
        .filter { it.isActive == 1 }
        .sortedWith(compareBy<Translation> { typePosition(it.type) }.thenByDescending { it.priority })
        .groupBy { it.type }

    private fun typePosition(type: String) = typeOrder.indexOf(type).let { if (it < 0) typeOrder.size else it }
}
