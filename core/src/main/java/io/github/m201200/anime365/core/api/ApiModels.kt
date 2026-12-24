package io.github.m201200.anime365.core.api

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class ApiResponse<T>(val data: T? = null, val error: ApiError? = null)

@Serializable
data class ApiError(val code: Int = 0, val message: String = "")

@Serializable
class AccessToken(@SerialName("access_token") val value: String)

@Serializable
data class User(
    val id: Int = 0,
    val name: String = "",
    @SerialName("isLogined") val isSignedIn: Boolean = false,
    val isPremium: Boolean = false,
    val premiumUntil: String? = null,
)

@Serializable
data class Genre(val id: Int, val title: String)

@Serializable
data class Description(val source: String = "", val value: String = "")

@Serializable
data class Link(val title: String = "", val url: String = "")

@Serializable
data class Series(
    val id: Int,
    val title: String = "",
    val titles: Map<String, String> = emptyMap(),
    val titleLines: List<String> = emptyList(),
    val allTitles: List<String> = emptyList(),
    val myAnimeListScore: Double = -1.0,
    val worldArtScore: Double = -1.0,
    val numberOfEpisodes: Int = 0,
    val season: String = "",
    val year: Int = 0,
    val type: String = "",
    val typeTitle: String = "",
    val isAiring: Int = 0,
    val isActive: Int = 0,
    val posterUrl: String = "",
    val posterUrlSmall: String = "",
    val url: String = "",
    val descriptions: List<Description> = emptyList(),
    val genres: List<Genre> = emptyList(),
    val links: List<Link> = emptyList(),
    val episodes: List<Episode> = emptyList(),
)

@Serializable
data class Episode(
    val id: Int,
    val seriesId: Int = 0,
    val episodeFull: String = "",
    val episodeInt: Double = 0.0,
    val episodeTitle: String = "",
    val episodeType: String = "",
    val isActive: Int = 0,
    val firstUploadedDateTime: String = "",
    val translations: List<Translation> = emptyList(),
)

@Serializable
data class Translation(
    val id: Int,
    val seriesId: Int = 0,
    val episodeId: Int = 0,
    val type: String = "",
    val typeKind: String = "",
    val typeLang: String = "",
    val authorsSummary: String = "",
    val title: String = "",
    val url: String = "",
    val qualityType: String = "",
    val priority: Int = 0,
    val isActive: Int = 0,
    val addedDateTime: String = "",
    val activeDateTime: String = "",
    val duration: Double = 0.0,
    val width: Int = 0,
    val height: Int = 0,
    val episode: Episode? = null,
    val series: Series? = null,
)

@Serializable
data class VideoQuality(val height: Int, val urls: List<String> = emptyList())

@Serializable
data class Embed(
    val stream: List<VideoQuality> = emptyList(),
    val subtitlesUrl: String? = null,
    val subtitlesVttUrl: String? = null,
)

@Serializable
enum class ListStatus(val value: String) {
    @SerialName("planned")
    PLANNED("planned"),

    @SerialName("watching")
    WATCHING("watching"),

    @SerialName("completed")
    COMPLETED("completed"),

    @SerialName("on_hold")
    ON_HOLD("on_hold"),

    @SerialName("dropped")
    DROPPED("dropped"),

    @SerialName("rewatching")
    REWATCHING("rewatching"),
}

@Serializable
data class ListSeries(val id: Int, val title: String = "", val posterUrl: String = "")

@Serializable
data class ListEntry(
    val id: Int,
    val seriesId: Int,
    val status: ListStatus? = null,
    val episodes: Int = 0,
    val score: Int = 0,
    val comment: String? = null,
    val updatedDateTime: String = "",
    val series: ListSeries,
)

@Serializable
data class NewListEntry(val seriesId: Int, val status: ListStatus)

@Serializable
data class DisplayDate(val kind: String = "", val date: String = "", val text: String = "")

@Serializable
data class WatchNextItem(
    val episode: Episode,
    val series: ListSeries,
    val status: ListStatus? = null,
    val displayDate: DisplayDate = DisplayDate(),
)

@Serializable
data class WatchedMark(val translationId: Int, val episodeId: Int, val userRate: ListEntry)

@Serializable
data class RemovedEntry(val seriesId: Int, val deleted: Boolean)
