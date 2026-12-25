package io.github.m201200.anime365.tv

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import io.github.m201200.anime365.tv.dimming.DimmingOverlay
import io.github.m201200.anime365.tv.dimming.IdleWatch
import io.github.m201200.anime365.tv.dimming.LocalIdleWatch
import io.github.m201200.anime365.tv.login.LoginScreen
import io.github.m201200.anime365.tv.navigation.MainScreen

class MainActivity : ComponentActivity() {
    private val services by lazy { (application as TvApp).services }
    private val idleWatch = IdleWatch()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            TvTheme {
                var isGuest by rememberSaveable { mutableStateOf(false) }
                if (services.session.isSignedIn || isGuest) {
                    CompositionLocalProvider(LocalIdleWatch provides idleWatch) {
                        MainScreen(services, onLogin = { isGuest = false })
                        DimmingOverlay(services.settings)
                    }
                } else {
                    LoginScreen(services.session, onGuest = { isGuest = true })
                }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        services.updates.checkDaily()
    }

    override fun onUserInteraction() {
        super.onUserInteraction()
        idleWatch.onPress()
    }
}
