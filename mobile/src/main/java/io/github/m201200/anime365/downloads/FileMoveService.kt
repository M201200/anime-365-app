package io.github.m201200.anime365.downloads

import android.app.Notification
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import io.github.m201200.anime365.MobileApp
import io.github.m201200.anime365.settings.releaseUnusedFolders
import io.github.m201200.anime365.shared.AppServices
import io.github.m201200.anime365.shared.R
import io.github.m201200.anime365.shared.downloads.FileMove
import io.github.m201200.anime365.shared.downloads.downloadErrorText
import io.github.m201200.anime365.shared.downloads.progressText
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.launch

private const val MOVE_NOTIFICATION = 3
private const val MOVE_RESULT_NOTIFICATION = 4
private const val WAKE_LOCK = "anime365:move"
private const val FULL_PROGRESS = 1000
private val longestMove = 6.hours

internal fun startMovingFiles(context: Context) {
    try {
        ContextCompat.startForegroundService(context, Intent(context, FileMoveService::class.java))
    } catch (_: IllegalStateException) {
        return
    }
}

internal fun stopMovingFiles(context: Context) {
    context.stopService(Intent(context, FileMoveService::class.java))
}

class StopMovingReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) = stopMovingFiles(context)
}

class FileMoveService : Service() {
    private var work: Job? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val services = (application as MobileApp).services
        val type =
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC else 0
        ServiceCompat.startForeground(this, MOVE_NOTIFICATION, moveNotification(this, FileMove(0, 0)), type)
        val previous = work
        work = services.scope.launch {
            previous?.join()
            keepAwake { moveFiles(this@FileMoveService, services) }
            stopSelf(startId)
        }
        return START_NOT_STICKY
    }

    override fun onTimeout(startId: Int, fgsType: Int) = stopSelf()

    override fun onDestroy() {
        work?.cancel()
    }

    private suspend fun keepAwake(block: suspend () -> Unit) {
        val lock = getSystemService(PowerManager::class.java)
            .newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, WAKE_LOCK)
            .apply { setReferenceCounted(false) }
        lock.acquire(longestMove.inWholeMilliseconds)
        try {
            block()
        } finally {
            lock.release()
        }
    }
}

private suspend fun moveFiles(context: Context, services: AppServices) = coroutineScope {
    val manager = context.getSystemService(NotificationManager::class.java)
    manager.cancel(MOVE_RESULT_NOTIFICATION)
    val updates = launch {
        services.downloads.fileMove.filterNotNull().conflate().collect {
            manager.notify(MOVE_NOTIFICATION, moveNotification(context, it))
            delay(1.seconds)
        }
    }
    val result = services.downloads.moveFiles()
    updates.cancelAndJoin()
    releaseUnusedFolders(context.contentResolver, services)
    val error = result.error
    if (error == null && result.moved == 0) return@coroutineScope
    val moved = context.getString(R.string.move_finished, result.moved)
    val notification = notification(context)
        .setContentTitle(if (error == null) moved else context.getString(R.string.move_failed))
        .setContentText(error?.let { context.getString(downloadErrorText(it)) })
        .setAutoCancel(true)
        .build()
    manager.notify(MOVE_RESULT_NOTIFICATION, notification)
}

private fun moveNotification(context: Context, move: FileMove): Notification {
    val stop = PendingIntent.getBroadcast(
        context,
        0,
        Intent(context, StopMovingReceiver::class.java),
        PendingIntent.FLAG_IMMUTABLE,
    )
    val progress = if (move.totalBytes > 0) (move.bytes * FULL_PROGRESS / move.totalBytes).toInt() else 0
    return notification(context)
        .setContentTitle(context.getString(R.string.move_progress))
        .setContentText(progressText(context.resources, move.bytes, move.totalBytes))
        .setProgress(FULL_PROGRESS, progress, move.totalBytes == 0L)
        .setOngoing(true)
        .addAction(0, context.getString(R.string.cancel), stop)
        .build()
}
