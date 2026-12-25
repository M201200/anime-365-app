package io.github.m201200.anime365.core.downloads

private const val MAX_FOLDER_LENGTH = 80
private const val MAX_SERIES_LENGTH = 50
private const val MAX_EPISODE_LENGTH = 25
private const val MAX_AUTHORS_LENGTH = 25
private val forbidden = Regex("""[\\/:*?"<>|\p{Cntrl}\s]+""")

internal fun directoryName(download: Download): String =
    cleanName(download.seriesTitle, MAX_FOLDER_LENGTH).ifEmpty { download.seriesId.toString() }

internal fun fileName(download: Download): String {
    val name = listOf(
        cleanName(download.seriesTitle, MAX_SERIES_LENGTH),
        cleanName(download.episodeTitle, MAX_EPISODE_LENGTH),
    )
    val details = listOf(
        cleanName(download.authors.substringBefore(" ("), MAX_AUTHORS_LENGTH),
        "${download.height}p",
        "t${download.translationId}",
    )
    return "${name.joinNotEmpty(" - ")} (${details.joinNotEmpty(", ")})"
}

private fun List<String>.joinNotEmpty(separator: String) = filter { it.isNotEmpty() }.joinToString(separator)

private fun cleanName(name: String, maxLength: Int) =
    name.replace(forbidden, " ").trim(' ', '.').take(maxLength).trim(' ', '.')
