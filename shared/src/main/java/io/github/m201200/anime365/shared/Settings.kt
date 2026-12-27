package io.github.m201200.anime365.shared

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.edit
import io.github.m201200.anime365.core.api.SITE_URL
import io.github.m201200.anime365.core.api.siteAddresses
import io.github.m201200.anime365.core.auth.Account
import io.github.m201200.anime365.core.auth.UNKNOWN_USER_ID
import io.github.m201200.anime365.core.updates.AppUpdate

private const val SITE_ADDRESS = "site_address"
private const val COLLAPSED_HOME_SECTIONS = "collapsed_home_sections"
private const val SHOWN_AS_CARDS = "shown_as_cards_"
private const val CATALOG_VIEW = "catalog"
private const val USER = "user_"
private const val LAST_TRANSLATION_TYPE = "last_translation_type"
private const val TRANSLATION_TYPE = "translation_type_"
private const val TRANSLATION_TEAM = "translation_team_"
private const val SEEK_SECONDS = "seek_seconds"
private const val DEFAULT_SEEK_SECONDS = 10
private const val VIDEO_HEIGHT = "video_height"
private const val DEFAULT_VIDEO_HEIGHT = 1080
private const val FILLS_SCREEN = "fills_screen"
private const val SHOWS_SUBTITLES = "shows_subtitles"
private const val SUBTITLE_SIZE = "subtitle_size"
private const val DEFAULT_SUBTITLE_SIZE = 100
private const val SUBTITLE_OFFSET = "subtitle_offset_"
private const val SCREENSHOT_FOLDER = "screenshot_folder"
private const val DOWNLOAD_FOLDER = "download_folder"
private const val DOWNLOADS_ONLY_ON_WIFI = "downloads_only_on_wifi"
private const val DIMMING_MINUTES = "dimming_minutes"
private const val DEFAULT_DIMMING_MINUTES = 5
private const val DIMMING_PERCENT = "dimming_percent"
private const val DEFAULT_DIMMING_PERCENT = 70
private const val SHOWS_CLOSED_MENU = "shows_closed_menu"
private const val IS_MENU_INTRODUCED = "is_menu_introduced"
private const val UPDATE_CHECKED_AT = "update_checked_at"
private const val FOUND_UPDATE = "found_update"

val seekSteps = listOf(2, 5, 10, 15, 30)

class Settings(context: Context, private val account: Account) {
    private val storage = context.getSharedPreferences("settings", Context.MODE_PRIVATE)

    var siteAddress by mutableStateOf(storage.getString(SITE_ADDRESS, null)?.takeIf { it in siteAddresses } ?: SITE_URL)
        private set

    var collapsedHomeSections: Set<String>
        get() = storage.getStringSet(COLLAPSED_HOME_SECTIONS, null).orEmpty().toSet()
        set(value) = storage.edit { putStringSet(COLLAPSED_HOME_SECTIONS, value) }

    var isCatalogShownAsCards by mutableStateOf(isShownAsCards(CATALOG_VIEW, default = true))
        private set

    var lastTranslationType: String?
        get() = userChoice(LAST_TRANSLATION_TYPE)
        set(value) = saveUserChoice(LAST_TRANSLATION_TYPE, value)

    var seekSeconds: Int
        get() = userChoice(SEEK_SECONDS)?.toIntOrNull()?.takeIf { it in seekSteps } ?: DEFAULT_SEEK_SECONDS
        set(value) = saveUserChoice(SEEK_SECONDS, value.toString())

    var videoHeight: Int
        get() = storage.getInt(VIDEO_HEIGHT, DEFAULT_VIDEO_HEIGHT)
        set(value) = storage.edit { putInt(VIDEO_HEIGHT, value) }

    var fillsScreen: Boolean
        get() = storage.getBoolean(FILLS_SCREEN, false)
        set(value) = storage.edit { putBoolean(FILLS_SCREEN, value) }

    var showsSubtitles: Boolean
        get() = storage.getBoolean(SHOWS_SUBTITLES, true)
        set(value) = storage.edit { putBoolean(SHOWS_SUBTITLES, value) }

    var subtitleSize: Int
        get() = storage.getInt(SUBTITLE_SIZE, DEFAULT_SUBTITLE_SIZE)
        set(value) = storage.edit { putInt(SUBTITLE_SIZE, value) }

    var screenshotFolder: String?
        get() = storage.getString(SCREENSHOT_FOLDER, null)
        set(value) = storage.edit { putString(SCREENSHOT_FOLDER, value) }

    var downloadFolder: String?
        get() = storage.getString(DOWNLOAD_FOLDER, null)
        set(value) = storage.edit { putString(DOWNLOAD_FOLDER, value) }

    var downloadsOnlyOnWifi: Boolean
        get() = storage.getBoolean(DOWNLOADS_ONLY_ON_WIFI, true)
        set(value) = storage.edit { putBoolean(DOWNLOADS_ONLY_ON_WIFI, value) }

    var dimmingMinutes: Int
        get() = storage.getInt(DIMMING_MINUTES, DEFAULT_DIMMING_MINUTES)
        set(value) = storage.edit { putInt(DIMMING_MINUTES, value) }

    var dimmingPercent: Int
        get() = storage.getInt(DIMMING_PERCENT, DEFAULT_DIMMING_PERCENT)
        set(value) = storage.edit { putInt(DIMMING_PERCENT, value) }

    var showsClosedMenu by mutableStateOf(storage.getBoolean(SHOWS_CLOSED_MENU, false))
        private set

    var isMenuIntroduced: Boolean
        get() = storage.getBoolean(IS_MENU_INTRODUCED, false)
        set(value) = storage.edit { putBoolean(IS_MENU_INTRODUCED, value) }

    var updateCheckedAt: Long
        get() = storage.getLong(UPDATE_CHECKED_AT, 0)
        set(value) = storage.edit { putLong(UPDATE_CHECKED_AT, value) }

    var foundUpdate: AppUpdate?
        get() = storage.getString(FOUND_UPDATE, null)?.let(AppUpdate::fromJson)
        set(value) = storage.edit { putString(FOUND_UPDATE, value?.toJson()) }

    fun chooseSite(address: String) {
        siteAddress = address
        storage.edit { putString(SITE_ADDRESS, address) }
    }

    fun toggleClosedMenu() {
        showsClosedMenu = !showsClosedMenu
        storage.edit { putBoolean(SHOWS_CLOSED_MENU, showsClosedMenu) }
    }

    fun subtitleOffset(translationId: Int): Long = storage.getLong("$SUBTITLE_OFFSET$translationId", 0)

    fun setSubtitleOffset(translationId: Int, offsetMs: Long) = storage.edit {
        val key = "$SUBTITLE_OFFSET$translationId"
        if (offsetMs == 0L) remove(key) else putLong(key, offsetMs)
    }

    fun isShownAsCards(view: String, default: Boolean): Boolean = storage.getBoolean(SHOWN_AS_CARDS + view, default)

    fun setShownAsCards(view: String, value: Boolean) = storage.edit { putBoolean(SHOWN_AS_CARDS + view, value) }

    fun toggleCatalogView() {
        isCatalogShownAsCards = !isCatalogShownAsCards
        setShownAsCards(CATALOG_VIEW, isCatalogShownAsCards)
    }

    fun translationType(seriesId: Int): String? = userChoice("$TRANSLATION_TYPE$seriesId")

    fun setTranslationType(seriesId: Int, type: String) =
        saveUserChoice("$TRANSLATION_TYPE$seriesId", type)

    fun translationTeam(seriesId: Int, type: String): String? =
        userChoice("$TRANSLATION_TEAM${seriesId}_$type")

    fun setTranslationTeam(seriesId: Int, type: String, team: String) =
        saveUserChoice("$TRANSLATION_TEAM${seriesId}_$type", team)

    fun claimUnowned() {
        if (account.userId == null || account.userId == UNKNOWN_USER_ID) return
        val unowned = storage.all.filterKeys {
            it == LAST_TRANSLATION_TYPE || it == SEEK_SECONDS ||
                it.startsWith(TRANSLATION_TYPE) || it.startsWith(TRANSLATION_TEAM)
        }
        unowned.forEach { (key, value) ->
            saveUserChoice(key, value as String)
            storage.edit { remove(key) }
        }
    }

    private fun userChoice(key: String): String? = userKey(key)?.let { storage.getString(it, null) }

    private fun saveUserChoice(key: String, value: String?) {
        val userKey = userKey(key) ?: return
        storage.edit { putString(userKey, value) }
    }

    private fun userKey(key: String): String? = when (val userId = account.userId) {
        null -> null
        UNKNOWN_USER_ID -> key
        else -> "$USER${userId}_$key"
    }
}
