package io.github.m201200.anime365.core

import io.github.m201200.anime365.core.api.AnimeApi
import io.github.m201200.anime365.core.api.ApiResponse
import io.github.m201200.anime365.core.api.Episode
import io.github.m201200.anime365.core.api.MAX_PAGE_SIZE
import io.github.m201200.anime365.core.api.SITE_URL
import io.github.m201200.anime365.core.api.Series
import io.github.m201200.anime365.core.api.Translation
import io.github.m201200.anime365.core.api.VideoQuality
import io.github.m201200.anime365.core.api.apiCall
import io.github.m201200.anime365.core.auth.Account
import java.io.File
import java.net.URI
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private const val KIDS_GENRE_ID = 15
private const val SERIES_IDS_PER_REQUEST = 400
private const val MAX_SERIES_TRANSLATIONS = 30_000
private val SUBTITLES_LIFETIME_MS = TimeUnit.DAYS.toMillis(1)

data class Video(val qualities: List<VideoQuality>, val assUrl: String?, val vttUrl: String?)

class Catalog(private val api: AnimeApi, private val account: Account) {
    suspend fun search(query: String, offset: Int = 0): List<Series> =
        apiCall { api.seriesList(query = query.trim().ifEmpty { null }, offset = offset) }

    suspend fun filtered(filters: CatalogFilters, offset: Int = 0): List<Series> {
        val token = if (filters.statuses.isEmpty()) null else account.token()
        val chips = filters.chips(newestYear = catalogYears().last)
        return apiCall { api.seriesList(chips = chips, offset = offset, token = token) }
    }

    suspend fun newOngoing(currentYear: Int): List<Series> {
        val chips = listOf(
            "isAiring=1",
            "isActive=1",
            "type=tv,ona",
            "genre!=$KIDS_GENRE_ID",
            "yearseason=${currentYear - 1}-$currentYear",
        )
        return apiCall { api.seriesList(chips = chips.joinToString(";"), limit = MAX_PAGE_SIZE) }
    }

    suspend fun recentTranslations(): List<Translation> =
        apiCall { api.translations(feed = "recent", limit = MAX_PAGE_SIZE) }

    suspend fun series(id: Int): Series = apiCall { api.series(id) }

    suspend fun episodeTotals(seriesIds: List<Int>): Map<Int, Int> =
        seriesIds.chunked(SERIES_IDS_PER_REQUEST).flatMap { ids ->
            apiCall { api.seriesList(ids = ids, limit = ids.size, fields = "id,numberOfEpisodes") }
        }.associate { it.id to it.numberOfEpisodes }

    suspend fun episode(id: Int): Episode = apiCall { api.episode(id) }

    suspend fun seriesTranslations(seriesId: Int): List<Translation> {
        val translations = mutableListOf<Translation>()
        for (offset in 0 until MAX_SERIES_TRANSLATIONS step MAX_PAGE_SIZE) {
            val page = apiCall { api.seriesTranslations(seriesId, offset) }
            translations += page
            if (page.size < MAX_PAGE_SIZE) break
        }
        return translations
    }

    suspend fun video(translationId: Int): Video {
        val token = account.token()
        val embed = apiCall { api.embed(translationId, token) }
        return apiCall {
            ApiResponse(
                Video(
                    qualities = embed.stream.filter { it.urls.isNotEmpty() }.sortedByDescending { it.height },
                    assUrl = embed.subtitlesUrl?.let(::siteUrl),
                    vttUrl = embed.subtitlesVttUrl?.let(::siteUrl),
                ),
            )
        }
    }

    suspend fun subtitles(url: String, folder: File, name: String): File = withContext(Dispatchers.IO) {
        val oldestAllowed = System.currentTimeMillis() - SUBTITLES_LIFETIME_MS
        folder.listFiles().orEmpty().filter { it.lastModified() < oldestAllowed }.forEach { it.delete() }
        val target = File(folder, name)
        if (target.exists()) return@withContext target
        apiCall {
            api.file(url).use { body ->
                folder.mkdirs()
                val unfinished = File.createTempFile(name, ".part", folder)
                try {
                    unfinished.outputStream().use { body.byteStream().copyTo(it) }
                    unfinished.renameTo(target)
                } finally {
                    unfinished.delete()
                }
            }
            ApiResponse(target)
        }
    }

    suspend fun adjustedSubtitles(source: File, offsetMs: Long, sizePercent: Int): File = withContext(Dispatchers.IO) {
        if (offsetMs == 0L && sizePercent == 100) return@withContext source
        val name = "${source.nameWithoutExtension}_${offsetMs}_$sizePercent.${source.extension}"
        val target = File(source.parentFile, name)
        apiCall {
            var text = source.readText(Charsets.ISO_8859_1)
            if (sizePercent != 100) text = resizeSubtitles(text, sizePercent)
            if (offsetMs != 0L) text = shiftSubtitles(text, offsetMs)
            target.writeText(text, Charsets.ISO_8859_1)
            ApiResponse(target)
        }
    }

    private fun siteUrl(link: String): String? =
        if (link.isBlank()) null else URI(SITE_URL).resolve(link).toString()
}
