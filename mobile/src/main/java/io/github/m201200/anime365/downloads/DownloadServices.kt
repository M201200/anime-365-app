package io.github.m201200.anime365.downloads

import android.app.Service
import android.app.job.JobInfo
import android.app.job.JobParameters
import android.app.job.JobScheduler
import android.app.job.JobService
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import androidx.annotation.RequiresApi
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import io.github.m201200.anime365.MobileApp
import io.github.m201200.anime365.shared.downloads.Downloads
import kotlin.time.Duration.Companion.hours
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

private const val JOB_ID = 1
private const val WAKE_LOCK = "anime365:downloads"
private val longestWork = 6.hours

internal fun startDownloads(context: Context, downloads: Downloads) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
        scheduleJob(context, downloads)
    } else if (!downloads.isRunning) {
        try {
            ContextCompat.startForegroundService(context, Intent(context, DownloadService::class.java))
        } catch (_: IllegalStateException) {
            return
        }
    }
}

@RequiresApi(Build.VERSION_CODES.UPSIDE_DOWN_CAKE)
private fun scheduleJob(context: Context, downloads: Downloads) {
    val network = NetworkRequest.Builder()
        .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        .removeCapability(NetworkCapabilities.NET_CAPABILITY_NOT_VPN)
    if (downloads.isWifiOnly.value) {
        network.addTransportType(NetworkCapabilities.TRANSPORT_WIFI)
        network.addTransportType(NetworkCapabilities.TRANSPORT_ETHERNET)
    }
    val request = network.build()
    val scheduler = context.getSystemService(JobScheduler::class.java)
    if (downloads.isRunning && scheduler.getPendingJob(JOB_ID)?.requiredNetwork == request) return
    val job = JobInfo.Builder(JOB_ID, ComponentName(context, DownloadJobService::class.java))
        .setUserInitiated(true)
        .setRequiredNetwork(request)
        .build()
    scheduler.schedule(job)
}

@RequiresApi(Build.VERSION_CODES.UPSIDE_DOWN_CAKE)
class DownloadJobService : JobService() {
    private var work: Job? = null

    override fun onStartJob(params: JobParameters): Boolean {
        val services = (application as MobileApp).services
        setNotification(
            params,
            PROGRESS_NOTIFICATION,
            progressNotification(this),
            JOB_END_NOTIFICATION_POLICY_REMOVE,
        )
        work = services.scope.launch {
            runDownloads(this@DownloadJobService, services.downloads)
            jobFinished(params, false)
        }
        return true
    }

    override fun onStopJob(params: JobParameters): Boolean {
        work?.cancel()
        val isStoppedByUser = params.stopReason == JobParameters.STOP_REASON_USER
        if (isStoppedByUser) (application as MobileApp).services.downloads.pauseAll()
        return !isStoppedByUser
    }
}

class DownloadService : Service() {
    private var work: Job? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val services = (application as MobileApp).services
        val type =
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC else 0
        ServiceCompat.startForeground(this, PROGRESS_NOTIFICATION, progressNotification(this), type)
        val previous = work
        work = services.scope.launch {
            previous?.join()
            keepAwake(services.downloads) { runDownloads(this@DownloadService, services.downloads) }
            stopSelf(startId)
        }
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        work?.cancel()
    }

    private suspend fun keepAwake(downloads: Downloads, block: suspend () -> Unit) = coroutineScope {
        val lock = getSystemService(PowerManager::class.java)
            .newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, WAKE_LOCK)
            .apply { setReferenceCounted(false) }
        val locking = launch {
            downloads.active.map { it != null }.distinctUntilChanged().collect { isDownloading ->
                if (isDownloading) lock.acquire(longestWork.inWholeMilliseconds) else lock.release()
            }
        }
        try {
            block()
        } finally {
            locking.cancel()
            lock.release()
        }
    }
}
