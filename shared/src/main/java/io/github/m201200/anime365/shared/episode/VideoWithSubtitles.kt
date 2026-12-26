package io.github.m201200.anime365.shared.episode

import android.content.Context
import android.view.ViewGroup
import android.view.accessibility.CaptioningManager
import androidx.annotation.OptIn
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.Player
import androidx.media3.common.text.CueGroup
import androidx.media3.common.util.UnstableApi
import androidx.media3.ui.SubtitleView
import androidx.media3.ui.compose.ContentFrame

@OptIn(UnstableApi::class)
@Composable
fun VideoWithSubtitles(player: Player, subtitleSize: Int, fillsScreen: Boolean = false) {
    val context = LocalContext.current
    val subtitles = remember(context) {
        SubtitleView(context).apply {
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT,
            )
            setUserDefaultStyle()
        }
    }
    DisposableEffect(player) {
        val listener = object : Player.Listener {
            override fun onCues(cueGroup: CueGroup) = subtitles.setCues(cueGroup.cues)
        }
        subtitles.setCues(player.currentCues.cues)
        player.addListener(listener)
        onDispose { player.removeListener(listener) }
    }
    ContentFrame(
        player,
        Modifier.fillMaxSize(),
        contentScale = if (fillsScreen) ContentScale.Crop else ContentScale.Fit,
    )
    AndroidView({ subtitles }, Modifier.fillMaxSize()) {
        it.setFractionalTextSize(subtitleTextFraction(context, subtitleSize))
    }
}

@OptIn(UnstableApi::class)
internal fun subtitleTextFraction(context: Context, subtitleSize: Int): Float {
    val captions = context.getSystemService(CaptioningManager::class.java)
    val systemScale = if (captions.isEnabled) captions.fontScale else 1f
    return SubtitleView.DEFAULT_TEXT_SIZE_FRACTION * systemScale * subtitleSize / 100
}
