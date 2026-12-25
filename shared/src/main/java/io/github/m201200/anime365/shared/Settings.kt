package io.github.m201200.anime365.shared

import android.content.Context
import androidx.core.content.edit

private const val COLLAPSED_HOME_SECTIONS = "collapsed_home_sections"
private const val SHOWN_AS_CARDS = "shown_as_cards_"
private const val LAST_TRANSLATION_TYPE = "last_translation_type"
private const val TRANSLATION_TYPE = "translation_type_"
private const val TRANSLATION_TEAM = "translation_team_"
private const val VIDEO_HEIGHT = "video_height"
private const val DEFAULT_VIDEO_HEIGHT = 1080
private const val SHOWS_SUBTITLES = "shows_subtitles"
private const val SUBTITLE_SIZE = "subtitle_size"
private const val DEFAULT_SUBTITLE_SIZE = 100
private const val SUBTITLE_OFFSET = "subtitle_offset_"
private const val SCREENSHOT_FOLDER = "screenshot_folder"

class Settings(context: Context) {
    private val storage = context.getSharedPreferences("settings", Context.MODE_PRIVATE)

    var collapsedHomeSections: Set<String>
        get() = storage.getStringSet(COLLAPSED_HOME_SECTIONS, null).orEmpty().toSet()
        set(value) = storage.edit { putStringSet(COLLAPSED_HOME_SECTIONS, value) }

    var lastTranslationType: String?
        get() = storage.getString(LAST_TRANSLATION_TYPE, null)
        set(value) = storage.edit { putString(LAST_TRANSLATION_TYPE, value) }

    var videoHeight: Int
        get() = storage.getInt(VIDEO_HEIGHT, DEFAULT_VIDEO_HEIGHT)
        set(value) = storage.edit { putInt(VIDEO_HEIGHT, value) }

    var showsSubtitles: Boolean
        get() = storage.getBoolean(SHOWS_SUBTITLES, true)
        set(value) = storage.edit { putBoolean(SHOWS_SUBTITLES, value) }

    var subtitleSize: Int
        get() = storage.getInt(SUBTITLE_SIZE, DEFAULT_SUBTITLE_SIZE)
        set(value) = storage.edit { putInt(SUBTITLE_SIZE, value) }

    var screenshotFolder: String?
        get() = storage.getString(SCREENSHOT_FOLDER, null)
        set(value) = storage.edit { putString(SCREENSHOT_FOLDER, value) }

    fun subtitleOffset(translationId: Int): Long = storage.getLong("$SUBTITLE_OFFSET$translationId", 0)

    fun setSubtitleOffset(translationId: Int, offsetMs: Long) = storage.edit {
        val key = "$SUBTITLE_OFFSET$translationId"
        if (offsetMs == 0L) remove(key) else putLong(key, offsetMs)
    }

    fun isShownAsCards(view: String, default: Boolean): Boolean = storage.getBoolean(SHOWN_AS_CARDS + view, default)

    fun setShownAsCards(view: String, value: Boolean) = storage.edit { putBoolean(SHOWN_AS_CARDS + view, value) }

    fun translationType(seriesId: Int): String? = storage.getString("$TRANSLATION_TYPE$seriesId", null)

    fun setTranslationType(seriesId: Int, type: String) =
        storage.edit { putString("$TRANSLATION_TYPE$seriesId", type) }

    fun translationTeam(seriesId: Int, type: String): String? =
        storage.getString("$TRANSLATION_TEAM${seriesId}_$type", null)

    fun setTranslationTeam(seriesId: Int, type: String, team: String) =
        storage.edit { putString("$TRANSLATION_TEAM${seriesId}_$type", team) }
}
