package io.github.m201200.anime365.shared.downloads

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.m201200.anime365.core.api.ApiException
import io.github.m201200.anime365.shared.AppServices
import io.github.m201200.anime365.shared.R
import io.github.m201200.anime365.shared.episode.preferredType
import io.github.m201200.anime365.shared.episode.teamName
import io.github.m201200.anime365.shared.errorText
import io.github.m201200.anime365.shared.loading.Loader
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class DownloadAllViewModel(private val services: AppServices, seriesId: Int) : ViewModel() {
    private val core = services.core
    private val settings = services.settings

    var type by mutableStateOf<String?>(null)
        private set
    var team by mutableStateOf("")
        private set
    var height by mutableIntStateOf(
        downloadHeights.firstOrNull { it <= settings.videoHeight } ?: downloadHeights.last(),
    )
        private set
    var choices by mutableStateOf(emptyList<EpisodeChoice>())
        private set
    var excluded by mutableStateOf(emptySet<Int>())
        private set
    var isAdding by mutableStateOf(false)
        private set
    var error by mutableStateOf<Int?>(null)
        private set
    val page: Loader<SeasonPage> = Loader(viewModelScope, services.session::verify) {
        val series = core.catalog.series(seriesId)
        val translations = core.catalog.seriesTranslations(seriesId)
        withContext(Dispatchers.Default) {
            val loaded = SeasonPage(series, translations)
            preferredType(loaded.types.toSet(), settings.translationType(seriesId), settings.lastTranslationType)
                ?.let { showType(loaded, it) }
            loaded
        }
    }

    fun selectType(newType: String) {
        page.value?.let { showType(it, newType) }
    }

    fun selectTeam(newTeam: String) {
        team = newTeam
        choices = page.value?.choices(type ?: return, newTeam).orEmpty()
    }

    fun selectHeight(newHeight: Int) {
        height = newHeight
    }

    fun toggle(episodeId: Int) {
        excluded = if (episodeId in excluded) excluded - episodeId else excluded + episodeId
    }

    fun selectAll(isSelected: Boolean) {
        excluded = if (isSelected) emptySet() else choices.map { it.episode.id }.toSet()
    }

    fun download(chosen: List<EpisodeChoice>, onAdded: () -> Unit) {
        val series = page.value?.series ?: return
        if (isAdding) return
        isAdding = true
        error = null
        viewModelScope.launch {
            try {
                val user = core.account.user()
                if (user == null) {
                    services.session.verify()
                } else if (user.isPremium) {
                    val translations = chosen.mapNotNull { choice -> choice.translation?.let { choice.episode to it } }
                    services.downloads.add(series, translations, height, isHeightExact = false)
                    onAdded()
                } else {
                    error = R.string.player_subscription
                }
            } catch (failure: ApiException) {
                error = errorText(failure)
            }
            isAdding = false
        }
    }

    private fun showType(loaded: SeasonPage, newType: String) {
        val teams = loaded.teams(newType).map { it.name }
        val usual = settings.translationTeam(loaded.series.id, newType)?.let(::teamName)
        val newTeam = teams.find { it.equals(usual, ignoreCase = true) } ?: teams.first()
        type = newType
        team = newTeam
        choices = loaded.choices(newType, newTeam)
    }
}
