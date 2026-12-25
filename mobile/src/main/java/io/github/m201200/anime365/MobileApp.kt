package io.github.m201200.anime365

import android.app.Application
import io.github.m201200.anime365.downloads.startDownloads
import io.github.m201200.anime365.shared.AppServices

class MobileApp : Application() {
    val services by lazy {
        AppServices(this, "anime-365-mobile.apk").apply {
            downloads.onQueued = { startDownloads(this@MobileApp, downloads) }
        }
    }
}
