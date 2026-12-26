package io.github.m201200.anime365.shared.episode

import android.content.Context
import android.util.Rational
import android.view.ViewGroup
import android.view.accessibility.CaptioningManager
import androidx.annotation.OptIn
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.Player
import androidx.media3.common.text.CueGroup
import androidx.media3.common.util.UnstableApi
import androidx.media3.ui.SubtitleView
import androidx.media3.ui.compose.PlayerSurface
import androidx.media3.ui.compose.modifiers.resizeWithContentScale
import androidx.media3.ui.compose.state.rememberPresentationState
import kotlin.math.roundToInt

private const val MAX_LIFT_SHARE = 0.5f
private const val EDGE_SHARE = 0.04f

@OptIn(UnstableApi::class)
@Composable
fun VideoWithSubtitles(player: EpisodePlayer, video: Player, subtitleLift: Dp, fillsScreen: Boolean = false) {
    val context = LocalContext.current
    val lift = with(LocalDensity.current) { subtitleLift.roundToPx() }
    var area by remember { mutableStateOf(IntSize.Zero) }
    val liftShare = liftShare(lift, area, player.aspectRatio, fillsScreen)
    val subtitles = remember(context) {
        SubtitleView(context).apply {
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT,
            )
            setUserDefaultStyle()
        }
    }
    LaunchedEffect(player, liftShare) { player.liftSubtitles(liftShare) }
    DisposableEffect(video) {
        val listener = object : Player.Listener {
            override fun onCues(cueGroup: CueGroup) = subtitles.setCues(cueGroup.cues)
        }
        subtitles.setCues(video.currentCues.cues)
        video.addListener(listener)
        onDispose { video.removeListener(listener) }
    }
    val videoSize = Size(player.aspectRatio.numerator.toFloat(), player.aspectRatio.denominator.toFloat())
    val contentScale = if (fillsScreen) ContentScale.Crop else ContentScale.Fit
    PlayerSurface(video, Modifier.fillMaxSize().resizeWithContentScale(contentScale, videoSize))
    if (rememberPresentationState(video).coverSurface) Box(Modifier.fillMaxSize().background(Color.Black))
    AndroidView({ subtitles }, Modifier.fillMaxSize().onSizeChanged { area = it }.offset { IntOffset(0, -lift) }) {
        it.setFractionalTextSize(subtitleTextFraction(context, player.subtitleSize))
    }
}

internal fun liftShare(lift: Int, area: IntSize, ratio: Rational, fillsScreen: Boolean): Float {
    if (area.height == 0 || (lift == 0 && !fillsScreen)) return 0f
    val fitted = area.width / ratio.toFloat()
    val height = if (fillsScreen) maxOf(fitted, area.height.toFloat()) else minOf(fitted, area.height.toFloat())
    val bottomBar = (area.height - height) / 2
    val distance = maxOf(lift.toFloat(), area.height * EDGE_SHARE)
    val share = ((distance - bottomBar) / height).coerceIn(0f, MAX_LIFT_SHARE)
    return (share * 100).roundToInt() / 100f
}

@OptIn(UnstableApi::class)
internal fun subtitleTextFraction(context: Context, subtitleSize: Int): Float {
    val captions = context.getSystemService(CaptioningManager::class.java)
    val systemScale = if (captions.isEnabled) captions.fontScale else 1f
    return SubtitleView.DEFAULT_TEXT_SIZE_FRACTION * systemScale * subtitleSize / 100
}
