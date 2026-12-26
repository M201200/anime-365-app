package io.github.m201200.anime365.shared

import androidx.annotation.StringRes
import io.github.m201200.anime365.core.SeriesType
import io.github.m201200.anime365.core.api.ApiErrorKind
import io.github.m201200.anime365.core.api.ApiException
import io.github.m201200.anime365.core.api.Episode
import io.github.m201200.anime365.core.api.Link
import io.github.m201200.anime365.core.api.ListSeries
import io.github.m201200.anime365.core.api.ListStatus
import io.github.m201200.anime365.core.api.SITE_URL
import io.github.m201200.anime365.core.api.Series
import io.github.m201200.anime365.core.api.Translation
import io.github.m201200.anime365.core.api.User
import java.time.LocalDate
import java.time.Period
import java.time.format.DateTimeParseException
import java.util.Locale
import kotlin.math.abs

val Series.displayTitle: String
    get() = titles["ru"] ?: titleLines.firstOrNull() ?: title

val ListSeries.displayTitle: String
    get() = title.substringBefore(" / ")

val Series.originalTitle: String
    get() = titles["romaji"].orEmpty()

val ListSeries.originalTitle: String
    get() = title.substringAfter(" / ", "")

val Series.otherTitles: List<String>
    get() = listOfNotNull(titles["en"], titles["ja"])
        .filter { it.isNotBlank() }
        .distinct() - setOf(displayTitle, originalTitle)

val Series.webLinks: List<Link>
    get() {
        val unique = links.map { Link(it.title.trim(), it.url.trim()) }
            .filter { it.title.isNotEmpty() && it.url.startsWith("http") }
            .distinctBy { it.url }
        return unique.filterNot { link ->
            unique.any { it.title.equals(link.title, ignoreCase = true) && link.url.startsWith("${it.url}/") }
        }
    }

val Series.pageUrl: String?
    get() = url.substringAfter("/catalog/", "").takeIf { it.isNotEmpty() }?.let { "${SITE_URL}catalog/$it" }

val Series.rating: String?
    get() = myAnimeListScore.takeIf { it > 0 }?.let { String.format(Locale.ROOT, "%.1f", it) }

val Episode.uploadDate: String
    get() = readableDate(firstUploadedDateTime)

val Episode.uploadTime: String
    get() = firstUploadedDateTime.substringAfter(" ", "").take(5)

val User.premiumEndDate: String
    get() = readableDate(premiumUntil.orEmpty())

fun playbackTime(timeMs: Long): String {
    val seconds = timeMs / 1000
    return if (seconds < 3600) {
        String.format(Locale.ROOT, "%d:%02d", seconds / 60, seconds % 60)
    } else {
        String.format(Locale.ROOT, "%d:%02d:%02d", seconds / 3600, seconds / 60 % 60, seconds % 60)
    }
}

fun speedText(speed: Float): String = "${speed.toString().removeSuffix(".0").replace('.', ',')}×"

private fun readableDate(dateTime: String) = dateTime.substringBefore(" ").split("-").reversed().joinToString(".")

fun User.premiumLeft(today: LocalDate): Period? = try {
    Period.between(today, LocalDate.parse(premiumUntil.orEmpty().substringBefore(" ")))
} catch (_: DateTimeParseException) {
    null
}

@StringRes
fun errorText(error: ApiException): Int = when (error.kind) {
    ApiErrorKind.NETWORK -> R.string.error_network
    ApiErrorKind.SERVER -> R.string.error_server
    ApiErrorKind.ACCESS_DENIED -> R.string.error_access
    ApiErrorKind.NOT_FOUND -> R.string.error_not_found
    ApiErrorKind.REJECTED, ApiErrorKind.UNEXPECTED -> R.string.error_unexpected
}

fun offsetSeconds(offsetMs: Long): String {
    val sign = if (offsetMs > 0) {
        "+"
    } else if (offsetMs < 0) {
        "−"
    } else {
        ""
    }
    val tenths = abs(offsetMs) / 100
    return "$sign${tenths / 10},${tenths % 10}"
}

@StringRes
fun statusText(status: ListStatus): Int = when (status) {
    ListStatus.PLANNED -> R.string.list_status_planned
    ListStatus.WATCHING -> R.string.list_status_watching
    ListStatus.COMPLETED -> R.string.list_status_completed
    ListStatus.ON_HOLD -> R.string.list_status_on_hold
    ListStatus.DROPPED -> R.string.list_status_dropped
    ListStatus.REWATCHING -> R.string.list_status_rewatching
}

@StringRes
fun typeText(type: SeriesType): Int = when (type) {
    SeriesType.TV -> R.string.type_tv
    SeriesType.MOVIE -> R.string.type_movie
    SeriesType.OVA -> R.string.type_ova
    SeriesType.ONA -> R.string.type_ona
    SeriesType.SPECIAL -> R.string.type_special
    SeriesType.TV_SPECIAL -> R.string.type_tv_special
    SeriesType.MUSIC -> R.string.type_music
    SeriesType.PROMO -> R.string.type_promo
    SeriesType.COMMERCIAL -> R.string.type_commercial
}

@StringRes
fun translationTypeText(type: String): Int = when (type) {
    "voiceRu" -> R.string.translation_voice_ru
    "subRu" -> R.string.translation_sub_ru
    "voiceUk" -> R.string.translation_voice_uk
    "subUk" -> R.string.translation_sub_uk
    "voiceEn" -> R.string.translation_voice_en
    "subEn" -> R.string.translation_sub_en
    "subJa" -> R.string.translation_sub_ja
    "raw" -> R.string.translation_raw
    else -> R.string.translation_voice_other
}

val Translation.authors: String
    get() {
        val isMarked = authorsSummary.contains("(BD)", ignoreCase = true)
        return if (qualityType == "bd" && authorsSummary.isNotBlank() &&
            !isMarked
        ) {
            "$authorsSummary (BD)"
        } else {
            authorsSummary
        }
    }
