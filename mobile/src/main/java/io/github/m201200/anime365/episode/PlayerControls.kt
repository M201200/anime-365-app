package io.github.m201200.anime365.episode

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.SliderState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.m201200.anime365.components.PlainButton
import io.github.m201200.anime365.shared.R
import io.github.m201200.anime365.shared.playbackTime
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.delay

internal const val SEEK_STEP_MS = 10_000L
private val controlsVisibleTime = 3.5.seconds

class PlayerActions(
    val onTogglePlaying: () -> Unit,
    val onSeekBy: (Long) -> Unit,
    val onSeekTo: (Long) -> Unit,
    val onOpenHeights: () -> Unit,
    val onHeight: (Int) -> Unit,
    val onFullscreen: () -> Unit,
    val onScreenshot: (() -> Unit)?,
    val onPrevious: (() -> Unit)?,
    val onNext: (() -> Unit)?,
    val onShowTracks: (() -> Unit)?,
    val onHide: () -> Unit,
)

@Composable
internal fun PlayerControls(
    title: String,
    isStarted: Boolean,
    isPlaying: Boolean,
    isBuffering: Boolean,
    positionMs: Long,
    durationMs: Long,
    heights: List<Int>,
    @StringRes heightsError: Int?,
    height: Int,
    savedHeights: List<Int>,
    isFullscreen: Boolean,
    subtitles: SubtitleOptions?,
    actions: PlayerActions,
) {
    var seekCount by remember { mutableIntStateOf(0) }
    var draggedTo by remember { mutableStateOf<Float?>(null) }
    var isChoosingHeight by remember { mutableStateOf(false) }
    var isAdjustingSubtitles by remember { mutableStateOf(false) }
    val onSeekBy = { offsetMs: Long ->
        seekCount++
        actions.onSeekBy(offsetMs)
    }

    LaunchedEffect(isPlaying, seekCount, draggedTo, isChoosingHeight, isAdjustingSubtitles) {
        if (isPlaying && !isChoosingHeight && !isAdjustingSubtitles) {
            delay(controlsVisibleTime)
            actions.onHide()
        }
    }

    CompositionLocalProvider(LocalContentColor provides Color.White) {
        Box(
            Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.5f))
                .then(if (isFullscreen) Modifier.safeDrawingPadding() else Modifier)
                .padding(horizontal = 8.dp),
        ) {
            Row(Modifier.align(Alignment.TopCenter).fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    if (isFullscreen) title else "",
                    Modifier.weight(1f).padding(horizontal = 8.dp),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.titleMedium,
                )
                if (actions.onScreenshot != null) {
                    IconButton(actions.onScreenshot) {
                        Icon(painterResource(R.drawable.player_screenshot), stringResource(R.string.player_screenshot))
                    }
                }
                if (subtitles != null) {
                    SubtitleMenu(subtitles, isAdjustingSubtitles, { isAdjustingSubtitles = it })
                }
                QualityMenu(
                    heights = heights,
                    error = heightsError,
                    selected = height,
                    saved = savedHeights,
                    isOpen = isChoosingHeight,
                    onOpenChange = {
                        isChoosingHeight = it
                        if (it) actions.onOpenHeights()
                    },
                    onSelect = actions.onHeight,
                )
            }
            Row(
                Modifier.align(Alignment.Center),
                horizontalArrangement = Arrangement.spacedBy(if (isFullscreen) 24.dp else 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (isStarted) {
                    ControlButton(R.drawable.player_previous, R.string.episode_previous, actions.onPrevious)
                    ControlButton(R.drawable.player_back_10, R.string.player_back_10, { onSeekBy(-SEEK_STEP_MS) })
                }
                Box(Modifier.size(64.dp), contentAlignment = Alignment.Center) {
                    when {
                        isBuffering -> CircularProgressIndicator(color = Color.White)
                        isStarted -> PlayButton(isPlaying, actions.onTogglePlaying)
                        else -> StartButton(actions.onTogglePlaying)
                    }
                }
                if (isStarted) {
                    ControlButton(R.drawable.player_forward_10, R.string.player_forward_10, { onSeekBy(SEEK_STEP_MS) })
                    ControlButton(R.drawable.player_next, R.string.episode_next, actions.onNext)
                }
            }
            Row(
                Modifier.align(Alignment.BottomCenter).fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val shownPosition = draggedTo?.toLong() ?: positionMs
                Text(playbackTime(shownPosition), style = MaterialTheme.typography.labelLarge)
                SeekBar(
                    position = draggedTo ?: positionMs.toFloat(),
                    durationMs = durationMs,
                    isEnabled = isStarted && durationMs > 0,
                    onDrag = { draggedTo = it },
                    onDragEnd = {
                        actions.onSeekTo(it.toLong())
                        draggedTo = null
                    },
                    modifier = Modifier.weight(1f),
                )
                Text(playbackTime(durationMs), style = MaterialTheme.typography.labelLarge)
                if (actions.onShowTracks != null) {
                    IconButton(actions.onShowTracks) {
                        Icon(
                            Icons.Default.KeyboardArrowDown,
                            stringResource(R.string.player_show_tracks),
                            Modifier.size(32.dp),
                        )
                    }
                }
                ControlButton(
                    if (isFullscreen) R.drawable.player_fullscreen_exit else R.drawable.player_fullscreen,
                    if (isFullscreen) R.string.player_exit_fullscreen else R.string.player_fullscreen,
                    actions.onFullscreen,
                )
            }
        }
    }
}

@Composable
private fun SeekBar(
    position: Float,
    durationMs: Long,
    isEnabled: Boolean,
    onDrag: (Float) -> Unit,
    onDragEnd: (Float) -> Unit,
    modifier: Modifier,
) {
    val label = stringResource(R.string.player_position)
    val state = remember(durationMs) {
        SliderState(position, trackRange = 0f..durationMs.coerceAtLeast(1).toFloat())
    }
    state.value = position
    Slider(
        state = state,
        onValueChange = {
            state.value = it
            onDrag(it)
        },
        modifier = modifier.semantics { contentDescription = label },
        enabled = isEnabled,
        colors = SliderDefaults.colors(inactiveTrackColor = Color.White.copy(alpha = 0.3f)),
        onValueChangeFinished = { onDragEnd(state.value) },
    )
}

@Composable
private fun StartButton(onClick: () -> Unit) {
    FilledTonalIconButton(onClick, Modifier.size(64.dp)) {
        Icon(painterResource(R.drawable.player_play), stringResource(R.string.player_play), Modifier.size(40.dp))
    }
}

@Composable
private fun PlayButton(isPlaying: Boolean, onClick: () -> Unit) {
    IconButton(onClick, Modifier.size(64.dp)) {
        Icon(
            painterResource(if (isPlaying) R.drawable.player_pause else R.drawable.player_play),
            stringResource(if (isPlaying) R.string.player_pause else R.string.player_play),
            Modifier.size(48.dp),
        )
    }
}

@Composable
private fun ControlButton(@DrawableRes icon: Int, @StringRes label: Int, onClick: (() -> Unit)?) {
    IconButton(onClick ?: {}, enabled = onClick != null) {
        Icon(painterResource(icon), stringResource(label), Modifier.size(32.dp))
    }
}

@Composable
private fun QualityMenu(
    heights: List<Int>,
    @StringRes error: Int?,
    selected: Int,
    saved: List<Int>,
    isOpen: Boolean,
    onOpenChange: (Boolean) -> Unit,
    onSelect: (Int) -> Unit,
) {
    Box {
        PlainButton({ onOpenChange(true) }) {
            Text(
                if (selected > 0) "${selected}p" else stringResource(R.string.player_quality),
                color = Color.White,
            )
        }
        DropdownMenu(
            isOpen,
            { onOpenChange(false) },
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        ) {
            if (error != null) {
                Text(stringResource(error), Modifier.padding(horizontal = 16.dp, vertical = 8.dp))
            } else if (heights.isEmpty()) {
                CircularProgressIndicator(Modifier.padding(horizontal = 32.dp, vertical = 8.dp).size(24.dp))
            }
            (heights + saved).distinct().sortedDescending().forEach { height ->
                DropdownMenuItem(
                    text = { Text("${height}p") },
                    onClick = {
                        onOpenChange(false)
                        onSelect(height)
                    },
                    leadingIcon = { RadioButton(height == selected, onClick = null) },
                    trailingIcon = if (height in saved) {
                        {
                            Text(
                                stringResource(R.string.download_done),
                                color = MaterialTheme.colorScheme.primary,
                                style = MaterialTheme.typography.labelMedium,
                            )
                        }
                    } else {
                        null
                    },
                )
            }
        }
    }
}
