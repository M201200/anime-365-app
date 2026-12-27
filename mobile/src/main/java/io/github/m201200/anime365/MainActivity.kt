package io.github.m201200.anime365

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.material3.Surface
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import io.github.m201200.anime365.downloads.EXTRA_OPEN_DOWNLOADS
import io.github.m201200.anime365.login.LoginScreen
import io.github.m201200.anime365.navigation.MainScreen
import io.github.m201200.anime365.shared.LocalSiteAddress

class MainActivity : ComponentActivity() {
    private val services by lazy { (application as MobileApp).services }
    private var opensDownloads by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(SystemBarStyle.dark(Color.TRANSPARENT), SystemBarStyle.dark(Color.TRANSPARENT))
        if (savedInstanceState == null) opensDownloads = intent.getBooleanExtra(EXTRA_OPEN_DOWNLOADS, false)
        setContent {
            MobileTheme {
                Surface {
                    var isGuest by rememberSaveable { mutableStateOf(false) }
                    CompositionLocalProvider(LocalSiteAddress provides services.settings.siteAddress) {
                        if (services.session.isSignedIn || isGuest) {
                            MainScreen(
                                services = services,
                                onLogin = { isGuest = false },
                                opensDownloads = opensDownloads,
                                onDownloadsOpened = { opensDownloads = false },
                            )
                        } else {
                            LoginScreen(services.session, services.settings, onGuest = { isGuest = true })
                        }
                    }
                }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        services.downloads.resumeRunning()
        services.updates.checkDaily()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (intent.getBooleanExtra(EXTRA_OPEN_DOWNLOADS, false)) opensDownloads = true
    }
}
