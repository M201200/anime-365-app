package io.github.m201200.anime365.tv

import android.app.Application
import io.github.m201200.anime365.shared.AppServices
import io.github.m201200.anime365.tv.launcher.LauncherRows

class TvApp : Application() {
    val services by lazy { AppServices(this, "anime-365-tv.apk") }
    val launcherRows by lazy { LauncherRows(services) }

    override fun onCreate() {
        super.onCreate()
        launcherRows.keepUpdated()
    }
}
