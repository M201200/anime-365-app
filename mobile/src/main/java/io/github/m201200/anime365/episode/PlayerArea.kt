package io.github.m201200.anime365.episode

import android.view.ViewGroup
import android.view.accessibility.CaptioningManager
import androidx.annotation.OptIn
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.keepScreenOn
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.Player
import androidx.media3.common.text.CueGroup
import androidx.media3.common.util.UnstableApi
import androidx.media3.ui.SubtitleView
import androidx.media3.ui.compose.ContentFrame
import io.github.m201200.anime365.components.MessageBox
import io.github.m201200.anime365.components.PlainButton
import io.github.m201200.anime365.shared.R
import io.github.m201200.anime365.shared.episode.EpisodePlayer
import io.github.m201200.anime365.shared.episode.PlayerState
import io.github.m201200.anime365.shared.playbackTime

@Composable
internal fun PlayerArea(
    player: EpisodePlayer,
    title: String,
    isGuest: Boolean,
    isFullscreen: Boolean,
    onPlay: (() -> Unit)?,
    onFullscreen: () -> Unit,
    onPrevious: (() -> Unit)?,
    onNext: (() -> Unit)?,
    onShowTracks: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    Box(modifier.background(Color.Black), contentAlignment = Alignment.Center) {
        val state = player.state
        when {
            state is PlayerState.Failed -> MessageBox(stringResource(state.message), onRetry = player::retry)

            !player.isOpen && isGuest -> MessageBox(stringResource(R.string.player_guest))

            !player.isOpen && onPlay == null -> if (isFullscreen) CircularProgressIndicator(color = Color.White)

            else -> {
                if (state is PlayerState.Ready) VideoWithSubtitles(state.player, player.subtitleSize)
                ControlsLayer(
                    player = player,
                    title = title,
                    isStarted = state is PlayerState.Ready,
                    isFullscreen = isFullscreen,
                    onPlay = { onPlay?.invoke() },
                    onFullscreen = onFullscreen,
                    onPrevious = onPrevious,
                    onNext = onNext,
                    onShowTracks = onShowTracks,
                )
            }
        }
    }
}

private fun subtitleOptions(player: EpisodePlayer): SubtitleOptions? {
    if (!player.hasSubtitles) return null
    return SubtitleOptions(
        isShown = player.showsSubtitles,
        offsetMs = player.subtitleOffsetMs,
        size = player.subtitleSize,
        onShow = player::showSubtitles,
        onAdjust = player::adjustSubtitles,
    )
}

@Composable
internal fun ResumeOffer(resumeMs: Long, onResume: () -> Unit, onDismiss: () -> Unit, modifier: Modifier = Modifier) {
    Surface(
        modifier,
        shape = MaterialTheme.shapes.small,
        color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.7f),
        contentColor = MaterialTheme.colorScheme.onSurface,
    ) {
        Row(Modifier.height(32.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .clickable(role = Role.Button, onClick = onResume)
                    .fillMaxHeight()
                    .padding(start = 12.dp, end = 8.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    stringResource(R.string.player_resume, playbackTime(resumeMs)),
                    style = MaterialTheme.typography.labelMedium,
                )
            }
            Box(
                Modifier.clickable(role = Role.Button, onClick = onDismiss).size(32.dp),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Default.Close, stringResource(R.string.player_dismiss_resume), Modifier.size(16.dp))
            }
        }
    }
}

@Composable
internal fun SubtitlesFailure(onRetry: () -> Unit, modifier: Modifier = Modifier) {
    Surface(modifier, shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.surfaceContainerHigh) {
        Row(Modifier.padding(start = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.player_subtitles_failed), style = MaterialTheme.typography.bodyMedium)
            PlainButton(onRetry) { Text(stringResource(R.string.retry)) }
        }
    }
}

@Composable
private fun ControlsLayer(
    player: EpisodePlayer,
    title: String,
    isStarted: Boolean,
    isFullscreen: Boolean,
    onPlay: () -> Unit,
    onFullscreen: () -> Unit,
    onPrevious: (() -> Unit)?,
    onNext: (() -> Unit)?,
    onShowTracks: (() -> Unit)?,
) {
    var isShown by remember { mutableStateOf(true) }
    val toggleLabel = stringResource(R.string.player_controls)
    LaunchedEffect(player.isPlaying) {
        if (!player.isPlaying) isShown = true
    }
    val gestures = Modifier
        .semantics {
            onClick(toggleLabel) {
                isShown = !isShown
                true
            }
        }
        .pointerInput(player) {
            detectTapGestures(
                onDoubleTap = { player.seekBy(if (it.x < size.width / 2) -SEEK_STEP_MS else SEEK_STEP_MS) },
                onTap = { isShown = !isShown },
            )
        }
    Box(
        Modifier
            .fillMaxSize()
            .then(if (player.isPlaying) Modifier.keepScreenOn() else Modifier)
            .then(if (isStarted) gestures else Modifier),
        contentAlignment = Alignment.Center,
    ) {
        if (isShown || !isStarted) {
            PlayerControls(
                title = title,
                isStarted = isStarted,
                isPlaying = player.isPlaying,
                isBuffering = if (isStarted) player.isBuffering else player.isOpen,
                positionMs = player.positionMs,
                durationMs = player.durationMs,
                heights = player.heights,
                heightsError = player.heightsError,
                height = player.height,
                isFullscreen = isFullscreen,
                subtitles = subtitleOptions(player),
                actions = PlayerActions(
                    onTogglePlaying = if (isStarted) player::togglePlaying else onPlay,
                    onSeekBy = player::seekBy,
                    onSeekTo = player::seekTo,
                    onOpenHeights = player::loadHeights,
                    onHeight = player::changeHeight,
                    onFullscreen = onFullscreen,
                    onPrevious = onPrevious,
                    onNext = onNext,
                    onShowTracks = onShowTracks,
                    onHide = { isShown = false },
                ),
            )
        } else if (player.isBuffering) {
            CircularProgressIndicator(color = Color.White)
        }
        if (!isStarted) return@Box
        val atBottom = Modifier
            .align(Alignment.BottomCenter)
            .then(if (isFullscreen) Modifier.safeDrawingPadding() else Modifier)
        if (player.resumeMs > 0) {
            ResumeOffer(player.resumeMs, player::resume, player::dismissResume, atBottom.padding(bottom = 40.dp))
        } else if (isShown && player.haveSubtitlesFailed && player.showsSubtitles) {
            SubtitlesFailure(player::retrySubtitles, atBottom.padding(bottom = 48.dp))
        }
    }
}

@OptIn(UnstableApi::class)
@Composable
private fun VideoWithSubtitles(player: Player, subtitleSize: Int) {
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
    ContentFrame(player, Modifier.fillMaxSize())
    AndroidView({ subtitles }, Modifier.fillMaxSize()) {
        val captions = context.getSystemService(CaptioningManager::class.java)
        val systemScale = if (captions.isEnabled) captions.fontScale else 1f
        it.setFractionalTextSize(SubtitleView.DEFAULT_TEXT_SIZE_FRACTION * systemScale * subtitleSize / 100)
    }
}
