package io.github.m201200.anime365.shared

import android.content.Context
import androidx.core.content.edit

private const val COLLAPSED_HOME_SECTIONS = "collapsed_home_sections"
private const val HOME_SECTIONS_SHOWN_AS_CARDS = "home_sections_shown_as_cards"

class Settings(context: Context) {
    private val storage = context.getSharedPreferences("settings", Context.MODE_PRIVATE)

    var collapsedHomeSections: Set<String>
        get() = storage.getStringSet(COLLAPSED_HOME_SECTIONS, null).orEmpty().toSet()
        set(value) = storage.edit { putStringSet(COLLAPSED_HOME_SECTIONS, value) }

    var homeSectionsShownAsCards: Set<String>
        get() = storage.getStringSet(HOME_SECTIONS_SHOWN_AS_CARDS, null).orEmpty().toSet()
        set(value) = storage.edit { putStringSet(HOME_SECTIONS_SHOWN_AS_CARDS, value) }
}
