package io.github.m201200.anime365.episode

import android.app.PendingIntent
import android.app.PictureInPictureParams
import android.app.RemoteAction
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.graphics.Rect
import android.graphics.drawable.Icon
import android.os.Build
import android.util.Rational
import androidx.activity.ComponentActivity
import androidx.activity.compose.LocalActivity
import androidx.annotation.DrawableRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.core.app.PictureInPictureModeChangedInfo
import androidx.core.content.ContextCompat
import androidx.core.util.Consumer
import androidx.lifecycle.Lifecycle
import io.github.m201200.anime365.shared.R
import io.github.m201200.anime365.shared.episode.EpisodePlayer
import io.github.m201200.anime365.shared.episode.PlayerState
import io.github.m201200.anime365.shared.episode.videoBounds
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.delay

private const val CONTROL_ACTION = "io.github.m201200.anime365.PLAYER_CONTROL"
private const val SEEK_EXTRA = "seek_ms"
private val narrowestWindow = Rational(100, 239)
private val widestWindow = Rational(239, 100)
private val paramsSettleTime = 100.milliseconds

@Composable
internal fun isInPictureInPicture(): Boolean {
    val activity = LocalActivity.current as? ComponentActivity ?: return false
    var isInside by remember(activity) { mutableStateOf(activity.isInPictureInPictureMode) }
    DisposableEffect(activity) {
        val listener = Consumer<PictureInPictureModeChangedInfo> { isInside = it.isInPictureInPictureMode }
        activity.addOnPictureInPictureModeChangedListener(listener)
        onDispose { activity.removeOnPictureInPictureModeChangedListener(listener) }
    }
    return isInside
}

@Composable
internal fun rememberPictureInPicture(
    player: EpisodePlayer,
    seekSeconds: Int,
    playerBounds: Rect,
): ((Int) -> Boolean)? {
    val activity = LocalActivity.current as? ComponentActivity ?: return null
    if (!activity.packageManager.hasSystemFeature(PackageManager.FEATURE_PICTURE_IN_PICTURE)) return null
    val isPlaying = player.isPlaying
    val hasVideo = player.state is PlayerState.Ready && !player.hasEnded
    val ratio = player.aspectRatio.coerceIn(narrowestWindow, widestWindow)
    val currentParams by rememberUpdatedState {
        windowParams(activity, isPlaying, hasVideo, ratio, seekSeconds, playerBounds)
    }
    val currentHasVideo by rememberUpdatedState(hasVideo)

    LaunchedEffect(activity, isPlaying, hasVideo, ratio, seekSeconds, playerBounds) {
        delay(paramsSettleTime)
        activity.setPictureInPictureParams(currentParams())
    }
    DisposableEffect(activity, player) {
        val controlReceiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) {
                val seekMs = intent.getLongExtra(SEEK_EXTRA, 0)
                if (seekMs == 0L) player.togglePlaying() else player.seekBy(seekMs)
            }
        }
        ContextCompat.registerReceiver(
            activity,
            controlReceiver,
            IntentFilter(CONTROL_ACTION),
            ContextCompat.RECEIVER_NOT_EXPORTED,
        )
        onDispose { activity.unregisterReceiver(controlReceiver) }
    }
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        DisposableEffect(activity) {
            onDispose {
                if (activity.lifecycle.currentState.isAtLeast(Lifecycle.State.CREATED)) {
                    activity.setPictureInPictureParams(
                        PictureInPictureParams.Builder().setAutoEnterEnabled(false).build(),
                    )
                }
            }
        }
    } else {
        DisposableEffect(activity, player) {
            val onLeave = Runnable { if (currentHasVideo) activity.enterPictureInPictureMode(currentParams()) }
            activity.addOnUserLeaveHintListener(onLeave)
            onDispose { activity.removeOnUserLeaveHintListener(onLeave) }
        }
    }
    if (!hasVideo) return null
    return { slidBy ->
        val slidBounds = Rect(playerBounds).apply { offset(0, slidBy) }
        activity.enterPictureInPictureMode(
            windowParams(activity, isPlaying, hasVideo = true, ratio, seekSeconds, slidBounds),
        )
    }
}

private fun windowParams(
    context: Context,
    isPlaying: Boolean,
    hasVideo: Boolean,
    ratio: Rational,
    seekSeconds: Int,
    playerBounds: Rect,
): PictureInPictureParams = PictureInPictureParams.Builder()
    .setAspectRatio(ratio)
    .setSourceRectHint(videoBounds(playerBounds, ratio))
    .setActions(controls(context, isPlaying, seekSeconds))
    .apply { if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) setAutoEnterEnabled(hasVideo) }
    .build()

private fun controls(context: Context, isPlaying: Boolean, seekSeconds: Int): List<RemoteAction> = listOf(
    control(
        context,
        seekBackIcon(seekSeconds),
        context.getString(R.string.player_back, seekSeconds),
        seekSeconds * -1_000L,
    ),
    if (isPlaying) {
        control(context, R.drawable.player_pause, context.getString(R.string.player_pause), 0)
    } else {
        control(context, R.drawable.player_play, context.getString(R.string.player_play), 0)
    },
    control(
        context,
        seekForwardIcon(seekSeconds),
        context.getString(R.string.player_forward, seekSeconds),
        seekSeconds * 1_000L,
    ),
)

private fun control(context: Context, @DrawableRes icon: Int, label: String, seekMs: Long): RemoteAction {
    val intent = Intent(CONTROL_ACTION).setPackage(context.packageName).putExtra(SEEK_EXTRA, seekMs)
    val flags = PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
    return RemoteAction(
        Icon.createWithResource(context, icon),
        label,
        label,
        PendingIntent.getBroadcast(context, seekMs.toInt(), intent, flags),
    )
}
