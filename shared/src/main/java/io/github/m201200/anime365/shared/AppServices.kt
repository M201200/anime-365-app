package io.github.m201200.anime365.shared

import android.content.Context
import io.github.m201200.anime365.core.AnimeCore

class AppServices(context: Context) {
    val core = AnimeCore(context)
    val session = Session(core)
    val settings = Settings(context)
}
