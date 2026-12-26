package io.github.m201200.anime365.tv.launcher

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import io.github.m201200.anime365.core.api.ApiErrorKind
import io.github.m201200.anime365.core.api.ApiException
import io.github.m201200.anime365.tv.TvApp
import java.util.concurrent.TimeUnit

private const val WORK_NAME = "watch_next"
private const val HOURS_BETWEEN_LOADS = 6L

class WatchNextWorker(context: Context, parameters: WorkerParameters) : CoroutineWorker(context, parameters) {
    override suspend fun doWork(): Result {
        val services = (applicationContext as TvApp).services
        if (!services.session.isSignedIn) return Result.success()
        try {
            services.core.watchNext.load()
        } catch (error: ApiException) {
            if (error.kind == ApiErrorKind.ACCESS_DENIED) services.session.verify()
        }
        return Result.success()
    }
}

internal fun scheduleWatchNext(context: Context) {
    val work = PeriodicWorkRequestBuilder<WatchNextWorker>(HOURS_BETWEEN_LOADS, TimeUnit.HOURS)
        .setInitialDelay(HOURS_BETWEEN_LOADS, TimeUnit.HOURS)
        .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
        .build()
    WorkManager.getInstance(context).enqueueUniquePeriodicWork(WORK_NAME, ExistingPeriodicWorkPolicy.KEEP, work)
}

internal fun cancelWatchNext(context: Context) {
    WorkManager.getInstance(context).cancelUniqueWork(WORK_NAME)
}
