package io.github.m201200.anime365.tv.navigation

import androidx.navigation3.runtime.NavKey
import io.github.m201200.anime365.core.api.ListStatus
import io.github.m201200.anime365.shared.R
import io.github.m201200.anime365.shared.home.HomeSection
import io.github.m201200.anime365.shared.statusText

enum class Page(
    val parent: Page? = null,
    val section: HomeSection? = null,
    val status: ListStatus? = null,
    val needsAccount: Boolean = false,
) : NavKey {
    HOME,
    WATCH_NEXT(HOME, section = HomeSection.WATCH_NEXT, needsAccount = true),
    ONGOING(HOME, section = HomeSection.ONGOING),
    RECENT(HOME, section = HomeSection.RECENT),
    CATALOG,
    LIST,
    WATCHING(LIST, status = ListStatus.WATCHING, needsAccount = true),
    PLANNED(LIST, status = ListStatus.PLANNED, needsAccount = true),
    COMPLETED(LIST, status = ListStatus.COMPLETED, needsAccount = true),
    ON_HOLD(LIST, status = ListStatus.ON_HOLD, needsAccount = true),
    DROPPED(LIST, status = ListStatus.DROPPED, needsAccount = true),
    LOGIN,
    PROFILE(needsAccount = true),
    SETTINGS,
    ;

    val top: Page
        get() = parent ?: this

    val title: Int
        get() = when (this) {
            HOME -> R.string.tab_home
            WATCH_NEXT -> R.string.home_watch_next
            ONGOING -> R.string.home_ongoing
            RECENT -> R.string.home_recent
            CATALOG -> R.string.tab_catalog
            LIST -> R.string.tab_list
            WATCHING -> statusText(ListStatus.WATCHING)
            PLANNED -> statusText(ListStatus.PLANNED)
            COMPLETED -> statusText(ListStatus.COMPLETED)
            ON_HOLD -> statusText(ListStatus.ON_HOLD)
            DROPPED -> statusText(ListStatus.DROPPED)
            LOGIN -> R.string.login_action
            PROFILE -> R.string.profile
            SETTINGS -> R.string.settings
        }
}
