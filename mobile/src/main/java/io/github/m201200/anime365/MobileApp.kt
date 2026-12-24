package io.github.m201200.anime365

import android.app.Application
import io.github.m201200.anime365.shared.AppServices

class MobileApp : Application() {
    val services by lazy { AppServices(this) }
}
