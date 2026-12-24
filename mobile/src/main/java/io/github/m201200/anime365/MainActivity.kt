package io.github.m201200.anime365

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.material3.Surface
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
                    if (services.session.isSignedIn) MainScreen(services) else LoginScreen(services.session)
                }
            }
        }
    }
}
