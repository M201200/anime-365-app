package io.github.m201200.anime365.downloads

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import io.github.m201200.anime365.MainActivity
import io.github.m201200.anime365.MobileApp
import io.github.m201200.anime365.core.downloads.DownloadStatus
import io.github.m201200.anime365.shared.R
import io.github.m201200.anime365.shared.downloads.ActiveDownload
import io.github.m201200.anime365.shared.downloads.Downloads
import io.github.m201200.anime365.shared.downloads.SavedEpisode
import io.github.m201200.anime365.shared.downloads.progressText
import io.github.m201200.anime365.shared.downloads.waitingText
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.launch

internal const val EXTRA_OPEN_DOWNLOADS = "open_downloads"
internal const val PROGRESS_NOTIFICATION = 1
private const val RESULT_NOTIFICATION = 2
private const val CHANNEL = "downloads"
private const val FULL_PROGRESS = 1000

class PauseDownloadsReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        (context.applicationContext as MobileApp).services.downloads.pauseAll()
    }
}

internal suspend fun runDownloads(context: Context, downloads: Downloads) = coroutineScope {
    val manager = context.getSystemService(NotificationManager::class.java)
    val updates = launch {
        combine(downloads.episodes, downloads.active, downloads.canUseNetwork) { episodes, active, canUseNetwork ->
            val waiting = waitingText(downloads.isWifiOnly.value).takeUnless { canUseNetwork }
            progressNotification(context, episodes.orEmpty(), active, waiting)
        }.conflate().collect {
            manager.notify(PROGRESS_NOTIFICATION, it)
            delay(1.seconds)
        }
    }
    val result = downloads.run()
    updates.cancelAndJoin()
    val texts = listOfNotNull(
        result.finished.takeIf { it > 0 }?.let { context.getString(R.string.download_finished, it) },
        result.failed.takeIf { it > 0 }?.let { context.getString(R.string.download_unfinished, it) },
    )
    if (texts.isEmpty()) return@coroutineScope
    val notification = notification(context)
        .setContentTitle(texts.first())
        .setContentText(texts.drop(1).firstOrNull())
        .setAutoCancel(true)
        .build()
    manager.notify(RESULT_NOTIFICATION, notification)
}

internal fun progressNotification(
    context: Context,
    episodes: List<SavedEpisode> = emptyList(),
    active: ActiveDownload? = null,
    waiting: Int? = null,
): Notification {
    val current = episodes.find { it.download.id == active?.id }?.download
    val queued = episodes.count { it.download.status == DownloadStatus.QUEUED }
    val total = active?.totalBytes ?: 0
    val progress = if (total > 0) ((active?.bytes ?: 0) * FULL_PROGRESS / total).toInt() else 0
    val text = when {
        waiting != null -> context.getString(waiting)
        else -> progressText(context.resources, active?.bytes ?: 0, total)
    }
    val pause = PendingIntent.getBroadcast(
        context,
        0,
        Intent(context, PauseDownloadsReceiver::class.java),
        PendingIntent.FLAG_IMMUTABLE,
    )
    return notification(context)
        .setContentTitle(
            current?.let { "${it.seriesTitle} · ${it.episodeTitle}" } ?: context.getString(R.string.downloads),
        )
        .setContentText(text)
        .setSubText(if (queued > 1) context.getString(R.string.download_left, queued) else null)
        .setProgress(if (waiting == null) FULL_PROGRESS else 0, progress, waiting == null && total == 0L)
        .setOngoing(true)
        .addAction(0, context.getString(R.string.download_pause), pause)
        .build()
}

internal fun notification(context: Context): NotificationCompat.Builder {
    val channel =
        NotificationChannel(CHANNEL, context.getString(R.string.download_channel), NotificationManager.IMPORTANCE_LOW)
    context.getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    val open = Intent(context, MainActivity::class.java)
        .putExtra(EXTRA_OPEN_DOWNLOADS, true)
        .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
    return NotificationCompat.Builder(context, CHANNEL)
        .setSmallIcon(R.drawable.download)
        .setOnlyAlertOnce(true)
        .setContentIntent(PendingIntent.getActivity(context, 0, open, PendingIntent.FLAG_IMMUTABLE))
}
