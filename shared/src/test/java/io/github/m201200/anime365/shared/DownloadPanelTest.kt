package io.github.m201200.anime365.shared

import io.github.m201200.anime365.core.api.Translation
import io.github.m201200.anime365.core.downloads.Download
import io.github.m201200.anime365.core.downloads.DownloadStatus
import io.github.m201200.anime365.shared.downloads.DownloadPanel
import io.github.m201200.anime365.shared.downloads.SavedEpisode
import io.github.m201200.anime365.shared.downloads.commonStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class DownloadPanelTest {
    private val panel = DownloadPanel(Translation(10), heights = listOf(720, 360))

    private fun saved(
        id: Int,
        height: Int,
        translationId: Int = 10,
        isHeightExact: Boolean = true,
        status: DownloadStatus = DownloadStatus.DONE,
    ) = SavedEpisode(
        Download(
            id = id,
            translationId = translationId,
            translationType = "voiceRu",
            authors = "",
            height = height,
            isHeightExact = isHeightExact,
            episodeId = 1,
            episodeTitle = "",
            episodeNumber = 1.0,
            episodeType = "tv",
            seriesId = 1,
            seriesTitle = "",
            folder = null,
            queuedAt = 0,
            status = status,
        ),
        bytes = 1,
    )

    private fun ids(vararg saved: SavedEpisode) = panel.qualities(saved.toList()).mapValues { it.value?.download?.id }

    @Test
    fun eachQualityShowsItsOwnDownload() {
        assertEquals(mapOf(720 to null, 360 to null), ids())
        assertEquals(mapOf(720 to null, 360 to 1), ids(saved(1, 360), saved(2, 720, translationId = 11)))
        assertEquals(mapOf(720 to 2, 360 to 1), ids(saved(1, 360), saved(2, 720)))
    }

    @Test
    fun savedQualityStaysWhenTheSiteNoLongerHasIt() {
        assertEquals(listOf(720, 480, 360), panel.qualities(listOf(saved(1, 480))).keys.toList())
    }

    @Test
    fun upperLimitIsShownAtTheQualityItWillGive() {
        assertEquals(mapOf(720 to 1, 360 to null), ids(saved(1, 1080, isHeightExact = false)))
        assertEquals(mapOf(720 to null, 360 to 1), ids(saved(1, 240, isHeightExact = false)))
    }

    @Test
    fun runningDownloadIsShownBeforeSavedOnes() {
        val done = saved(1, 360).download
        val queued = saved(2, 720, status = DownloadStatus.QUEUED).download
        val failed = saved(3, 480, status = DownloadStatus.FAILED).download
        assertNull(commonStatus(emptyList()))
        assertEquals(DownloadStatus.DONE, commonStatus(listOf(failed, done)))
        assertEquals(DownloadStatus.QUEUED, commonStatus(listOf(done, queued, failed)))
    }
}
