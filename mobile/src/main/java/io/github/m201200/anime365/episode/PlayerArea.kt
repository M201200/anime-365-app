package io.github.m201200.anime365.episode

import android.os.BatteryManager
import android.os.Build
import androidx.activity.compose.BackHandler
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.keepScreenOn
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import io.github.m201200.anime365.components.MessageBox
import io.github.m201200.anime365.components.PlainButton
import io.github.m201200.anime365.shared.R
import io.github.m201200.anime365.shared.Settings
import io.github.m201200.anime365.shared.episode.EpisodePlayer
import io.github.m201200.anime365.shared.episode.PlayerState
import io.github.m201200.anime365.shared.episode.VideoWithSubtitles
import io.github.m201200.anime365.shared.playbackTime
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val screenshotMessageTime = 4.seconds
private val liftedSubtitlesBottom = 56.dp

@Composable
internal fun PlayerArea(
    player: EpisodePlayer,
    settings: Settings,
    savedHeights: List<Int>,
    title: VideoTitle,
    isGuest: Boolean,
    isFullscreen: Boolean,
    isInPictureInPicture: Boolean,
    isLocked: Boolean,
    onPlay: (() -> Unit)?,
    onLock: (Boolean) -> Unit,
    onFullscreen: () -> Unit,
    onPrevious: (() -> Unit)?,
    onNext: (() -> Unit)?,
    onShowTracks: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    var fillsScreen by remember { mutableStateOf(settings.fillsScreen) }
    var isShown by remember { mutableStateOf(true) }
    Box(modifier.clipToBounds().background(Color.Black), contentAlignment = Alignment.Center) {
        val state = player.state
        when {
            state is PlayerState.Failed -> MessageBox(stringResource(state.message), onRetry = player::retry)

            !player.isOpen && isGuest -> MessageBox(stringResource(R.string.player_guest))

            !player.isOpen && onPlay == null -> if (isFullscreen) CircularProgressIndicator(color = Color.White)

            else -> {
                if (state is PlayerState.Ready) {
                    VideoWithSubtitles(
                        player,
                        state.player,
                        if (isShown && !isLocked && !isInPictureInPicture) liftedSubtitlesBottom else 0.dp,
                        fillsScreen = fillsScreen && isFullscreen && !isInPictureInPicture,
                    )
                }
                ControlsLayer(
                    player = player,
                    settings = settings,
                    savedHeights = savedHeights,
                    title = title,
                    isStarted = state is PlayerState.Ready,
                    isFullscreen = isFullscreen,
                    isInPictureInPicture = isInPictureInPicture,
                    isLocked = isLocked,
                    fillsScreen = fillsScreen,
                    isShown = isShown,
                    onShow = { isShown = it },
                    onToggle = { isShown = !isShown },
                    onPlay = { onPlay?.invoke() },
                    onFill = {
                        fillsScreen = !fillsScreen
                        settings.fillsScreen = fillsScreen
                    },
                    onLock = onLock,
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
    settings: Settings,
    savedHeights: List<Int>,
    title: VideoTitle,
    isStarted: Boolean,
    isFullscreen: Boolean,
    isInPictureInPicture: Boolean,
    isLocked: Boolean,
    fillsScreen: Boolean,
    isShown: Boolean,
    onShow: (Boolean) -> Unit,
    onToggle: () -> Unit,
    onPlay: () -> Unit,
    onFill: () -> Unit,
    onLock: (Boolean) -> Unit,
    onFullscreen: () -> Unit,
    onPrevious: (() -> Unit)?,
    onNext: (() -> Unit)?,
    onShowTracks: (() -> Unit)?,
) {
    val toggleLabel = stringResource(R.string.player_controls)
    var screenshot by remember { mutableStateOf<Screenshot?>(null) }
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    LaunchedEffect(screenshot) {
        delay(screenshotMessageTime)
        screenshot = null
    }
    LaunchedEffect(player.isPlaying) {
        if (!player.isPlaying) onShow(true)
    }
    BackHandler(isLocked) { onShow(true) }
    val gestures = Modifier
        .semantics {
            onClick(toggleLabel) {
                onToggle()
                true
            }
        }
        .pointerInput(player, isLocked) {
            val onDoubleTap = { place: Offset ->
                player.seekBy(if (place.x < size.width / 2) -SEEK_STEP_MS else SEEK_STEP_MS)
            }
            detectTapGestures(
                onDoubleTap = onDoubleTap.takeIf { !isLocked },
                onTap = { onToggle() },
            )
        }
    val areControlsShown = !isInPictureInPicture && (isShown || !isStarted)
    val areSubtitlesMissing = player.haveSubtitlesFailed && player.showsSubtitles
    Box(
        Modifier
            .fillMaxSize()
            .then(if (player.isPlaying) Modifier.keepScreenOn() else Modifier)
            .then(if (isStarted) gestures else Modifier),
        contentAlignment = Alignment.Center,
    ) {
        if (areControlsShown && !isLocked) {
            PlayerControls(
                title = title,
                isStarted = isStarted,
                isPlaying = player.isPlaying,
                isBuffering = if (isStarted) player.isBuffering else player.isOpen,
                positionMs = player.positionMs,
                bufferedMs = player.bufferedMs,
                durationMs = player.durationMs,
                canSkipOpening = player.canSkipOpening && (isFullscreen || !areSubtitlesMissing),
                speed = player.speed,
                fillsScreen = fillsScreen,
                heights = player.heights,
                heightsError = player.heightsError,
                height = player.shownHeight(savedHeights),
                savedHeights = savedHeights,
                isFullscreen = isFullscreen,
                subtitles = subtitleOptions(player),
                batteryPercent = {
                    view.context.getSystemService(BatteryManager::class.java)
                        .getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
                },
                actions = PlayerActions(
                    onTogglePlaying = if (isStarted) player::togglePlaying else onPlay,
                    onSeekBy = player::seekBy,
                    onSeekTo = player::seekTo,
                    onOpenHeights = player::loadHeights,
                    onHeight = { player.changeHeight(it, savedHeights) },
                    onSpeed = player::changeSpeed,
                    onFill = onFill,
                    onLock = { onLock(true) },
                    onFullscreen = onFullscreen,
                    onScreenshot = if (isStarted && Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        {
                            val folder = settings.screenshotFolder?.toUri()
                            val names = listOf(title.series, title.episode)
                            val name = names.filter { it.isNotEmpty() }.joinToString(" · ")
                            scope.launch { screenshot = takeScreenshot(view, player, name, folder) }
                        }
                    } else {
                        null
                    },
                    onPrevious = onPrevious,
                    onNext = onNext,
                    onShowTracks = onShowTracks,
                    onHide = { onShow(false) },
                ),
            )
        } else if (player.isBuffering) {
            CircularProgressIndicator(color = Color.White)
        }
        if (areControlsShown && isLocked) {
            UnlockButton(
                onUnlock = { onLock(false) },
                onHide = { onShow(false) },
                modifier = Modifier.align(Alignment.TopEnd).safeDrawingPadding().padding(horizontal = 8.dp),
            )
        }
        if (!isStarted || isInPictureInPicture || isLocked) return@Box
        val atBottom = Modifier
            .align(Alignment.BottomCenter)
            .then(if (isFullscreen) Modifier.safeDrawingPadding() else Modifier)
        val taken = screenshot
        if (taken != null) {
            val onShare = taken.uri?.let { uri ->
                {
                    player.pause()
                    shareScreenshot(view.context, uri)
                }
            }
            ScreenshotMessage(taken.folder, onShare, atBottom.padding(start = 16.dp, end = 16.dp, bottom = 40.dp))
        } else if (player.resumeMs > 0) {
            ResumeOffer(player.resumeMs, player::resume, player::dismissResume, atBottom.padding(bottom = 40.dp))
        } else if (isShown && areSubtitlesMissing) {
            SubtitlesFailure(player::retrySubtitles, atBottom.padding(bottom = 48.dp))
        }
    }
}
