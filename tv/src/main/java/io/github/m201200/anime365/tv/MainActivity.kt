package io.github.m201200.anime365.tv

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import io.github.m201200.anime365.shared.LocalSiteAddress
import io.github.m201200.anime365.tv.dimming.DimmingOverlay
import io.github.m201200.anime365.tv.dimming.IdleWatch
import io.github.m201200.anime365.tv.dimming.LocalIdleWatch
import io.github.m201200.anime365.tv.launcher.EXTRA_EPISODE_ID
import io.github.m201200.anime365.tv.login.LoginScreen
import io.github.m201200.anime365.tv.navigation.MainScreen

class MainActivity : ComponentActivity() {
    private val services by lazy { (application as TvApp).services }
    private val launcherRows by lazy { (application as TvApp).launcherRows }
    private val idleWatch = IdleWatch()
    private var chosenEpisode by mutableStateOf<Int?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (savedInstanceState == null) chosenEpisode = episodeId(intent)
        setContent {
            TvTheme {
                var isGuest by rememberSaveable { mutableStateOf(false) }
                if (services.session.isSignedIn || isGuest) {
                    CompositionLocalProvider(
                        LocalIdleWatch provides idleWatch,
                        LocalSiteAddress provides services.settings.siteAddress,
                    ) {
                        MainScreen(
                            services = services,
                            launcherRows = launcherRows,
                            chosenEpisode = chosenEpisode,
                            onEpisodeOpened = { chosenEpisode = null },
                            onLogin = { isGuest = false },
                        )
                        DimmingOverlay(services.settings)
                    }
                } else {
                    LoginScreen(services.session, services.settings, onGuest = { isGuest = true })
                }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        services.updates.checkDaily()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        episodeId(intent)?.let { chosenEpisode = it }
    }

    override fun onUserInteraction() {
        super.onUserInteraction()
        idleWatch.onPress()
    }

    private fun episodeId(intent: Intent): Int? = intent.getIntExtra(EXTRA_EPISODE_ID, 0).takeIf { it > 0 }
}
