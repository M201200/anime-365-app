package io.github.m201200.anime365.shared.downloads

import android.content.res.Resources
import androidx.annotation.StringRes
import io.github.m201200.anime365.core.downloads.DownloadError
import io.github.m201200.anime365.core.downloads.DownloadStatus
import io.github.m201200.anime365.shared.R
import java.util.Locale

private const val MEGABYTE = 1024 * 1024L
private const val GIGABYTE = 1024 * MEGABYTE

fun fileSize(resources: Resources, bytes: Long): String = if (bytes < GIGABYTE) {
    resources.getString(R.string.size_megabytes, bytes / MEGABYTE)
} else {
    resources.getString(R.string.size_gigabytes, String.format(Locale.ROOT, "%.1f", bytes.toDouble() / GIGABYTE))
}

fun progressText(resources: Resources, bytes: Long, totalBytes: Long): String = if (totalBytes > 0) {
    resources.getString(R.string.download_progress, fileSize(resources, bytes), fileSize(resources, totalBytes))
} else {
    resources.getString(R.string.download_preparing)
}

@StringRes
fun waitingText(isWifiOnly: Boolean): Int =
    if (isWifiOnly) R.string.download_waits_for_wifi else R.string.download_waits_for_network

@StringRes
fun downloadStatusText(status: DownloadStatus): Int = when (status) {
    DownloadStatus.QUEUED -> R.string.download_queued
    DownloadStatus.PAUSED -> R.string.download_paused
    DownloadStatus.FAILED -> R.string.download_failed
    DownloadStatus.DONE -> R.string.download_done
}

@StringRes
fun downloadErrorText(error: DownloadError?): Int = when (error) {
    DownloadError.NETWORK -> R.string.error_network
    DownloadError.SERVER -> R.string.error_server
    DownloadError.VIDEO -> R.string.download_error_video
    DownloadError.ACCESS_DENIED -> R.string.download_error_subscription
    DownloadError.NOT_FOUND -> R.string.download_error_missing
    DownloadError.NO_SPACE -> R.string.download_error_space
    DownloadError.FOLDER -> R.string.download_error_folder
    DownloadError.UNEXPECTED, null -> R.string.error_unexpected
}
