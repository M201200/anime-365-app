package io.github.m201200.anime365.shared.downloads

import io.github.m201200.anime365.core.api.Translation
import io.github.m201200.anime365.core.downloads.Download
import io.github.m201200.anime365.core.downloads.DownloadStatus

private val shownFirst =
    listOf(DownloadStatus.QUEUED, DownloadStatus.DONE, DownloadStatus.FAILED, DownloadStatus.PAUSED)

data class DownloadPanel(
    val translation: Translation,
    val heights: List<Int> = emptyList(),
    val sizes: Map<Int, Long> = emptyMap(),
    val error: Int? = null,
) {
    fun qualities(episodes: List<SavedEpisode>): Map<Int, SavedEpisode?> {
        val saved = episodes.filter { it.download.translationId == translation.id }
            .associateBy { realHeight(it.download) }
        return (heights + saved.keys).distinct().sortedDescending().associateWith { saved[it] }
    }

    private fun realHeight(download: Download): Int = if (download.isHeightExact) {
        download.height
    } else {
        heights.firstOrNull { it <= download.height } ?: heights.lastOrNull() ?: download.height
    }
}

fun commonStatus(downloads: List<Download>): DownloadStatus? {
    val statuses = downloads.map { it.status }
    return shownFirst.firstOrNull { it in statuses }
}
