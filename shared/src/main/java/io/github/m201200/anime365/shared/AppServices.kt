package io.github.m201200.anime365.shared

import android.content.Context
import io.github.m201200.anime365.core.AnimeCore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class AppServices(val context: Context) {
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    val core = AnimeCore(context)
    val session = Session(core)
    val settings = Settings(context)

    init {
        scope.launch { core.progress.sendPending() }
    }
}
