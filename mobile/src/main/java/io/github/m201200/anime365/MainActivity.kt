package io.github.m201200.anime365

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import io.github.m201200.anime365.login.LoginScreen
import io.github.m201200.anime365.navigation.MainScreen

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(SystemBarStyle.dark(Color.TRANSPARENT), SystemBarStyle.dark(Color.TRANSPARENT))
        val services = (application as MobileApp).services
        setContent {
            MobileTheme {
                Surface {
                    var isGuest by rememberSaveable { mutableStateOf(false) }
                    if (services.session.isSignedIn || isGuest) {
                        MainScreen(services, onLogin = { isGuest = false })
                    } else {
                        LoginScreen(services.session, onGuest = { isGuest = true })
                    }
                }
            }
        }
    }
}
