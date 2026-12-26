package io.github.m201200.anime365.shared.episode

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.m201200.anime365.core.api.ApiErrorKind
import io.github.m201200.anime365.core.api.ApiException
import io.github.m201200.anime365.core.api.Episode
import io.github.m201200.anime365.core.api.Series
import io.github.m201200.anime365.core.api.Translation
import io.github.m201200.anime365.shared.AppServices
import io.github.m201200.anime365.shared.downloads.DownloadPanel
import io.github.m201200.anime365.shared.loading.Loader
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

private val typeOrder = listOf("subRu", "voiceRu", "subEn", "voiceEn", "subJa", "raw", "subUk", "voiceUk", "voiceOther")

class EpisodeViewModel(services: AppServices, firstEpisodeId: Int, private val startsPlaying: Boolean = false) :
    ViewModel() {
    private val catalog = services.core.catalog
    private val session = services.session
    private val settings = services.settings
    private val downloads = services.downloads
    private var episodeId = firstEpisodeId
    private var playsWhenLoaded = startsPlaying
    private var resumesWhenLoaded = false
    private var panelLoading: Job? = null

    val player = EpisodePlayer(services, viewModelScope)
    var translation by mutableStateOf<Translation?>(null)
        private set
    var series by mutableStateOf<Series?>(null)
        private set
    var downloadPanel by mutableStateOf<DownloadPanel?>(null)
        private set
    val page = Loader(viewModelScope, session::verify) {
        val loaded = loadPage()
        val saved = downloads.savedTranslations(episodeId)
        val downloaded = loaded.translations.values.flatten().find { it.id in saved }
        val type = preferredType(
            loaded.translations.keys,
            settings.translationType(loaded.series.id),
            settings.lastTranslationType,
        )
        if (downloaded != null) {
            change(downloaded)
        } else if (type != null) {
            show(loaded, type)
        }
        if (playsWhenLoaded) play()
        loaded
    }

    fun open(newEpisodeId: Int, resumes: Boolean = false) {
        resumesWhenLoaded = resumes
        if (newEpisodeId == episodeId) {
            if (resumes) resume()
            return
        }
        playsWhenLoaded = startsPlaying || playsWhenLoaded || player.wantsToPlay
        player.stop()
        closeDownloadPanel()
        episodeId = newEpisodeId
        translation = null
        if (series?.episodes?.any { it.id == newEpisodeId } != true) series = null
        page.reload()
    }

    fun play() {
        val selected = translation ?: return
        playsWhenLoaded = false
        player.play(episodeId, selected.id, resumesWhenLoaded)
        resumesWhenLoaded = false
    }

    private fun resume() {
        when {
            player.isOpen -> player.resumePlaying()
            page.value != null -> play()
            else -> playsWhenLoaded = true
        }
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

    fun openDownloadPanel(chosen: Translation) {
        closeDownloadPanel()
        downloadPanel = DownloadPanel(chosen)
        panelLoading = viewModelScope.launch {
            try {
                val qualities = player.siteVideo(chosen.id).qualities
                downloadPanel = DownloadPanel(chosen, qualities.map { it.height })
                qualities.forEach { quality ->
                    launch {
                        val size = downloads.size(quality)
                        downloadPanel = downloadPanel?.let { it.copy(sizes = it.sizes + (quality.height to size)) }
                    }
                }
            } catch (error: ApiException) {
                downloadPanel = DownloadPanel(chosen, error = failureText(error))
                if (error.kind == ApiErrorKind.ACCESS_DENIED) session.verify()
            }
        }
    }

    fun closeDownloadPanel() {
        panelLoading?.cancel()
        downloadPanel = null
    }

    suspend fun download(chosen: Translation, height: Int) {
        val shown = page.value ?: return
        try {
            downloads.add(shown.series, listOf(shown.episode to chosen), height, isHeightExact = true)
        } catch (error: ApiException) {
            downloadPanel = downloadPanel?.copy(error = failureText(error))
        }
    }

    private suspend fun loadPage(): EpisodePage = try {
        val episode = catalog.episode(episodeId)
        val loadedSeries = series?.takeIf { it.id == episode.seriesId } ?: catalog.series(episode.seriesId)
        series = loadedSeries
        EpisodePage(loadedSeries, episode)
    } catch (error: ApiException) {
        downloads.page(episodeId) ?: throw error
    }

    private fun show(loaded: EpisodePage, type: String) {
        val team = settings.translationTeam(loaded.series.id, type)
        change(preferredTranslation(loaded.translations[type].orEmpty(), team))
    }

    private fun change(selected: Translation?) {
        if (selected?.id == translation?.id) return
        translation = selected
        if (selected == null) return
        if (player.isOpen) {
            player.changeTranslation(selected)
        } else {
            player.prepare(selected)
            if (session.isSignedIn && !playsWhenLoaded) loadHeights(selected)
        }
    }

    private fun loadHeights(selected: Translation) {
        viewModelScope.launch {
            val isDownloaded = downloads.video(selected.id) != null
            if (!isDownloaded && !player.isOpen && translation?.id == selected.id) player.loadHeights()
        }
    }

    override fun onCleared() = player.stop()
}

fun preferredType(available: Set<String>, seriesType: String?, lastType: String?): String? =
    listOf(seriesType, lastType).firstOrNull { it in available } ?: available.firstOrNull()

fun preferredTranslation(translations: List<Translation>, team: String?): Translation? =
    translations.find { it.authorsSummary == team }
        ?: translations.find { !team.isNullOrBlank() && teamName(it.authorsSummary) == teamName(team) }
        ?: translations.firstOrNull()

internal fun teamName(authors: String) = authors.substringBefore(" (").substringBefore(" [")

internal fun typePosition(type: String): Int = typeOrder.indexOf(type).let { if (it < 0) typeOrder.size else it }

class EpisodePage(val series: Series, val episode: Episode, val isOffline: Boolean = false) {
    private val episodes = series.episodes.filter { it.isActive == 1 }
    private val index = episodes.indexOfFirst { it.id == episode.id }

    val previous: Episode? = if (index < 0) null else episodes.getOrNull(index - 1)
    val next: Episode? = if (index < 0) null else episodes.getOrNull(index + 1)
    val translations: Map<String, List<Translation>> = episode.translations
        .filter { it.isActive == 1 }
        .sortedWith(compareBy<Translation> { typePosition(it.type) }.thenByDescending { it.priority })
        .groupBy { it.type }
}
