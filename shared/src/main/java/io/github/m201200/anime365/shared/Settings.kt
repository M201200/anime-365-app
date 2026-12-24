package io.github.m201200.anime365.shared

import android.content.Context
import androidx.core.content.edit

private const val COLLAPSED_HOME_SECTIONS = "collapsed_home_sections"
private const val SHOWN_AS_CARDS = "shown_as_cards_"

class Settings(context: Context) {
    private val storage = context.getSharedPreferences("settings", Context.MODE_PRIVATE)

    var collapsedHomeSections: Set<String>
        get() = storage.getStringSet(COLLAPSED_HOME_SECTIONS, null).orEmpty().toSet()
        set(value) = storage.edit { putStringSet(COLLAPSED_HOME_SECTIONS, value) }

    fun isShownAsCards(view: String, default: Boolean): Boolean = storage.getBoolean(SHOWN_AS_CARDS + view, default)

    fun setShownAsCards(view: String, value: Boolean) = storage.edit { putBoolean(SHOWN_AS_CARDS + view, value) }
}
