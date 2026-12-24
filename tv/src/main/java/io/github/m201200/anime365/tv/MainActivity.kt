package io.github.m201200.anime365.tv

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import io.github.m201200.anime365.tv.login.LoginScreen
import io.github.m201200.anime365.tv.navigation.MainScreen

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val services = (application as TvApp).services
        setContent {
            TvTheme {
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
