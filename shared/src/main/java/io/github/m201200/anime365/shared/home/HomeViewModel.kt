package io.github.m201200.anime365.shared.home

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.m201200.anime365.core.api.Translation
import io.github.m201200.anime365.core.api.WatchNextItem
import io.github.m201200.anime365.shared.AppServices
import io.github.m201200.anime365.shared.loading.Loader
import java.time.LocalDate

enum class HomeSection(val key: String, val isCardsByDefault: Boolean = false) {
    WATCH_NEXT("watch_next"),
    ONGOING("ongoing", isCardsByDefault = true),
    RECENT("recent"),
}

class HomeViewModel(services: AppServices) : ViewModel() {
    private val core = services.core
    private val session = services.session
    private val settings = services.settings
    private var wasShown = false

    val watchNext =
        if (session.isSignedIn) {
            Loader(viewModelScope, session::verify) { newestFirst(core.userList.watchNext()) }
        } else {
            null
        }
    val ongoing = Loader(viewModelScope, session::verify) { core.catalog.newOngoing(LocalDate.now().year) }
    val recent = Loader(viewModelScope, session::verify) { newEpisodes(core.catalog.recentTranslations()) }

    var collapsed by mutableStateOf(
        settings.collapsedHomeSections.let { keys -> HomeSection.entries.filter { it.key in keys }.toSet() },
    )
        private set

    fun toggle(section: HomeSection) {
        collapsed = if (section in collapsed) collapsed - section else collapsed + section
        settings.collapsedHomeSections = collapsed.map { it.key }.toSet()
    }

    var shownAsCards by mutableStateOf(
        HomeSection.entries.filter { settings.isShownAsCards(it.key, it.isCardsByDefault) }.toSet(),
    )
        private set

    fun toggleView(section: HomeSection) {
        shownAsCards = if (section in shownAsCards) shownAsCards - section else shownAsCards + section
        settings.setShownAsCards(section.key, section in shownAsCards)
    }

    fun onShown() {
        if (wasShown) watchNext?.refresh()
        wasShown = true
    }

    fun refresh() {
        watchNext?.refresh()
        ongoing.refresh()
        recent.refresh()
    }
}

internal fun newestFirst(items: List<WatchNextItem>): List<WatchNextItem> =
    items.sortedByDescending { it.displayDate.date }

internal fun newEpisodes(feed: List<Translation>): List<Translation> {
    val feedStart = feed.minOfOrNull { it.activeDateTime }.orEmpty()
    return feed
        .distinctBy { it.episodeId }
        .filter { it.episode?.firstUploadedDateTime.orEmpty() >= feedStart }
        .sortedByDescending { it.episode?.firstUploadedDateTime }
}
