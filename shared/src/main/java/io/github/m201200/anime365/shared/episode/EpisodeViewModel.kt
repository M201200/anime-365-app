package io.github.m201200.anime365.shared.episode

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.m201200.anime365.core.api.Episode
import io.github.m201200.anime365.core.api.Series
import io.github.m201200.anime365.core.api.Translation
import io.github.m201200.anime365.shared.AppServices
import io.github.m201200.anime365.shared.loading.Loader

private val typeOrder = listOf("subRu", "voiceRu", "subEn", "voiceEn", "subJa", "raw", "subUk", "voiceUk", "voiceOther")

class EpisodeViewModel(services: AppServices, firstEpisodeId: Int, private val startsPlaying: Boolean = false) :
    ViewModel() {
    private val catalog = services.core.catalog
    private val settings = services.settings
    private var episodeId = firstEpisodeId
    private var playsWhenLoaded = startsPlaying

    val player = EpisodePlayer(services, viewModelScope)
    var translation by mutableStateOf<Translation?>(null)
        private set
    var series by mutableStateOf<Series?>(null)
        private set
    val page = Loader(viewModelScope, services.session::verify) {
        val episode = catalog.episode(episodeId)
        val loadedSeries = series?.takeIf { it.id == episode.seriesId } ?: catalog.series(episode.seriesId)
        series = loadedSeries
        val loaded = EpisodePage(loadedSeries, episode)
        val type = preferredType(
            loaded.translations.keys,
            settings.translationType(loaded.series.id),
            settings.lastTranslationType,
        )
        if (type != null) show(loaded, type)
        if (playsWhenLoaded) play()
        loaded
    }

    fun open(newEpisodeId: Int) {
        if (newEpisodeId == episodeId) return
        playsWhenLoaded = startsPlaying || player.wantsToPlay
        player.stop()
        episodeId = newEpisodeId
        translation = null
        if (series?.episodes?.any { it.id == newEpisodeId } != true) series = null
        page.reload()
    }

    fun play() {
        val selected = translation ?: return
        playsWhenLoaded = false
        player.play(episodeId, selected.id)
    }

    fun pause() {
        playsWhenLoaded = false
        player.pause()
    }

    fun select(selected: Translation) {
        val seriesId = page.value?.series?.id ?: return
        settings.lastTranslationType = selected.type
        settings.setTranslationType(seriesId, selected.type)
        settings.setTranslationTeam(seriesId, selected.type, selected.authorsSummary)
        change(selected)
    }

    private fun show(loaded: EpisodePage, type: String) {
        val team = settings.translationTeam(loaded.series.id, type)
        change(preferredTranslation(loaded.translations[type].orEmpty(), team))
    }

    private fun change(selected: Translation?) {
        if (selected?.id == translation?.id) return
        translation = selected
        if (selected == null) return
        if (player.isOpen) player.changeTranslation(selected) else player.prepare(selected)
    }

    override fun onCleared() = player.stop()
}

fun preferredType(available: Set<String>, seriesType: String?, lastType: String?): String? =
    listOf(seriesType, lastType).firstOrNull { it in available } ?: available.firstOrNull()

fun preferredTranslation(translations: List<Translation>, team: String?): Translation? =
    translations.find { it.authorsSummary == team }
        ?: translations.find { !team.isNullOrBlank() && teamName(it.authorsSummary) == teamName(team) }
        ?: translations.firstOrNull()

private fun teamName(authors: String) = authors.substringBefore(" (").substringBefore(" [")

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
