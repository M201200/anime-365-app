package io.github.m201200.anime365.shared

import android.content.Context
import io.github.m201200.anime365.core.AnimeCore
import io.github.m201200.anime365.shared.downloads.Downloads
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class AppServices(val context: Context) {
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    val core = AnimeCore(context)
    val settings = Settings(context, core.account)
    val session = Session(core, settings, scope)
    val downloads by lazy { Downloads(context, core, settings, scope) }

    init {
        scope.launch { session.restore() }
    }
}
