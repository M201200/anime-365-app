package io.github.m201200.anime365.episode

import android.content.Context
import android.content.pm.ActivityInfo
import android.content.res.Configuration
import android.provider.Settings
import android.view.OrientationEventListener
import androidx.activity.compose.LocalActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalConfiguration
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.delay

private const val LARGE_SCREEN_DP = 600
private val steadyHoldTime = 1.seconds

@Composable
internal fun isPhoneSideways(): Boolean {
    val configuration = LocalConfiguration.current
    return configuration.orientation == Configuration.ORIENTATION_LANDSCAPE &&
        configuration.smallestScreenWidthDp < LARGE_SCREEN_DP &&
        LocalActivity.current?.isInMultiWindowMode == false
}

@Composable
internal fun HiddenSystemBars() {
    val activity = LocalActivity.current ?: return
    DisposableEffect(activity) {
        val bars = WindowCompat.getInsetsController(activity.window, activity.window.decorView)
        val previousBehavior = bars.systemBarsBehavior
        bars.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        bars.hide(WindowInsetsCompat.Type.systemBars())
        onDispose {
            bars.show(WindowInsetsCompat.Type.systemBars())
            bars.systemBarsBehavior = previousBehavior
        }
    }
}

@Composable
internal fun ScreenOrientation(orientation: Int, isInPictureInPicture: Boolean, onHeldThatWay: () -> Unit) {
    val activity = LocalActivity.current ?: return
    val currentOnHeld by rememberUpdatedState(onHeldThatWay)
    var isHeldThatWay by remember(orientation, isInPictureInPicture) { mutableStateOf(false) }

    DisposableEffect(activity) {
        onDispose { activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED }
    }
    DisposableEffect(activity, orientation, isInPictureInPicture) {
        activity.requestedOrientation = orientation
        val sensor = object : OrientationEventListener(activity) {
            override fun onOrientationChanged(degrees: Int) {
                isHeldThatWay = when (orientation) {
                    ActivityInfo.SCREEN_ORIENTATION_PORTRAIT -> degrees in 0..20 || degrees >= 340
                    else -> degrees in 70..110 || degrees in 250..290
                }
            }
        }
        if (orientation != ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED && !isInPictureInPicture) sensor.enable()
        onDispose { sensor.disable() }
    }
    LaunchedEffect(orientation, isHeldThatWay) {
        if (!isHeldThatWay) return@LaunchedEffect
        delay(steadyHoldTime)
        if (isAutoRotateOn(activity)) currentOnHeld()
    }
}

private fun isAutoRotateOn(context: Context): Boolean =
    Settings.System.getInt(context.contentResolver, Settings.System.ACCELEROMETER_ROTATION, 0) == 1
