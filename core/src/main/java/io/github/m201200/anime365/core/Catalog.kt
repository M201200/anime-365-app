package io.github.m201200.anime365.core

import io.github.m201200.anime365.core.api.AnimeApi
import io.github.m201200.anime365.core.api.Episode
import io.github.m201200.anime365.core.api.MAX_PAGE_SIZE
import io.github.m201200.anime365.core.api.SITE_URL
import io.github.m201200.anime365.core.api.Series
import io.github.m201200.anime365.core.api.Translation
import io.github.m201200.anime365.core.api.VideoQuality
import io.github.m201200.anime365.core.api.apiCall
import io.github.m201200.anime365.core.auth.Account
import java.net.URI

private const val KIDS_GENRE_ID = 15
private const val SERIES_IDS_PER_REQUEST = 400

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

    suspend fun video(translationId: Int): Video {
        val token = account.token()
        val embed = apiCall { api.embed(translationId, token) }
        return Video(
            qualities = embed.stream.filter { it.urls.isNotEmpty() }.sortedByDescending { it.height },
            assUrl = embed.subtitlesUrl?.let(::siteUrl),
            vttUrl = embed.subtitlesVttUrl?.let(::siteUrl),
        )
    }

    private fun siteUrl(link: String): String? =
        if (link.isBlank()) null else URI(SITE_URL).resolve(link).toString()
}
