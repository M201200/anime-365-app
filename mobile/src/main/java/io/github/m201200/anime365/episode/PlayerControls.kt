package io.github.m201200.anime365.episode

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Lock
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.m201200.anime365.components.MainButton
import io.github.m201200.anime365.components.PlainButton
import io.github.m201200.anime365.shared.R
import io.github.m201200.anime365.shared.clockText
import io.github.m201200.anime365.shared.episode.OPENING_SKIP_MS
import io.github.m201200.anime365.shared.episode.playbackSpeeds
import io.github.m201200.anime365.shared.playbackTime
import io.github.m201200.anime365.shared.speedText
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.delay

private val controlsVisibleTime = 3.5.seconds
private val trackCorner = 8.dp
private val thumbGap = 8.dp

data class VideoTitle(val series: String, val original: String, val episode: String, val translation: String)

class PlayerActions(
    val onTogglePlaying: () -> Unit,
    val onSeekBy: (Long) -> Unit,
    val onSeekTo: (Long) -> Unit,
    val onOpenHeights: () -> Unit,
    val onHeight: (Int) -> Unit,
    val onSpeed: (Float) -> Unit,
    val onFill: () -> Unit,
    val onLock: () -> Unit,
    val onFullscreen: () -> Unit,
    val onScreenshot: (() -> Unit)?,
    val onPrevious: (() -> Unit)?,
    val onNext: (() -> Unit)?,
    val onShowTracks: (() -> Unit)?,
    val onHide: () -> Unit,
)

@Composable
internal fun PlayerControls(
    title: VideoTitle,
    isStarted: Boolean,
    isPlaying: Boolean,
    isBuffering: Boolean,
    positionMs: Long,
    bufferedMs: Long,
    durationMs: Long,
    canSkipOpening: Boolean,
    seekSeconds: Int,
    jump: Jump?,
    jumpAlpha: () -> Float,
    speed: Float,
    fillsScreen: Boolean,
    heights: List<Int>,
    @StringRes heightsError: Int?,
    height: Int,
    savedHeights: List<Int>,
    isFullscreen: Boolean,
    subtitles: SubtitleOptions?,
    batteryPercent: () -> Int,
    actions: PlayerActions,
) {
    var seekCount by remember { mutableIntStateOf(0) }
    var draggedTo by remember { mutableStateOf<Float?>(null) }
    var isChoosingHeight by remember { mutableStateOf(false) }
    var isChoosingSpeed by remember { mutableStateOf(false) }
    var isAdjustingSubtitles by remember { mutableStateOf(false) }
    val onSeekBy = { offsetMs: Long ->
        seekCount++
        actions.onSeekBy(offsetMs)
    }

    val isMenuOpen = isChoosingHeight || isChoosingSpeed || isAdjustingSubtitles
    LaunchedEffect(isPlaying, seekCount, draggedTo, isMenuOpen, fillsScreen) {
        if (isPlaying && !isMenuOpen && draggedTo == null) {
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
            Row(Modifier.align(Alignment.TopCenter).fillMaxWidth()) {
                Box(Modifier.weight(1f)) { if (isFullscreen) TitleLines(title) }
                Column(horizontalAlignment = Alignment.End) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (actions.onScreenshot != null) {
                            IconButton(actions.onScreenshot) {
                                Icon(
                                    painterResource(R.drawable.player_screenshot),
                                    stringResource(R.string.player_screenshot),
                                )
                            }
                        }
                        if (subtitles != null) {
                            SubtitleMenu(subtitles, isAdjustingSubtitles, { isAdjustingSubtitles = it })
                        }
                        SpeedMenu(speed, isChoosingSpeed, { isChoosingSpeed = it }, actions.onSpeed)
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
                        if (isFullscreen && isStarted) {
                            FillButton(fillsScreen, actions.onFill)
                            IconButton(actions.onLock) {
                                Icon(Icons.Default.Lock, stringResource(R.string.player_lock))
                            }
                        }
                    }
                    if (isFullscreen) ClockAndBattery(batteryPercent, Modifier.padding(end = 12.dp))
                }
            }
            Row(
                Modifier.align(Alignment.Center),
                horizontalArrangement = Arrangement.spacedBy(if (isFullscreen) 24.dp else 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (isStarted) {
                    ControlButton(
                        R.drawable.player_previous,
                        stringResource(R.string.episode_previous),
                        actions.onPrevious,
                    )
                    SeekButton(
                        seekBackIcon(seekSeconds),
                        stringResource(R.string.player_back, seekSeconds),
                        jump?.takeIf { !it.isForward },
                        jumpAlpha,
                        { onSeekBy(seekSeconds * -1_000L) },
                    )
                }
                Box(Modifier.size(64.dp), contentAlignment = Alignment.Center) {
                    when {
                        isBuffering -> CircularProgressIndicator(color = Color.White)
                        isStarted -> PlayButton(isPlaying, actions.onTogglePlaying)
                        else -> StartButton(actions.onTogglePlaying)
                    }
                }
                if (isStarted) {
                    SeekButton(
                        seekForwardIcon(seekSeconds),
                        stringResource(R.string.player_forward, seekSeconds),
                        jump?.takeIf { it.isForward },
                        jumpAlpha,
                        { onSeekBy(seekSeconds * 1_000L) },
                    )
                    ControlButton(R.drawable.player_next, stringResource(R.string.episode_next), actions.onNext)
                }
            }
            if (isStarted && canSkipOpening) {
                SkipOpeningButton(
                    { onSeekBy(OPENING_SKIP_MS) },
                    Modifier.align(Alignment.BottomEnd).padding(bottom = 48.dp),
                )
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
                    bufferedMs = bufferedMs,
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
                    stringResource(if (isFullscreen) R.string.player_exit_fullscreen else R.string.player_fullscreen),
                    actions.onFullscreen,
                )
            }
        }
    }
}

@Composable
private fun TitleLines(title: VideoTitle) {
    Column(Modifier.padding(start = 8.dp, top = 8.dp, end = 8.dp)) {
        TitleLine(title.series, MaterialTheme.typography.titleMedium)
        TitleLine(title.original, MaterialTheme.typography.bodySmall, Color.White.copy(alpha = 0.7f))
        TitleLine(
            listOf(title.episode, title.translation).filter { it.isNotEmpty() }.joinToString(" · "),
            MaterialTheme.typography.bodyMedium,
        )
    }
}

@Composable
private fun TitleLine(text: String, style: TextStyle, color: Color = Color.White) {
    if (text.isNotEmpty()) Text(text, color = color, maxLines = 1, overflow = TextOverflow.Ellipsis, style = style)
}

@Composable
private fun ClockAndBattery(batteryPercent: () -> Int, modifier: Modifier) {
    val time = clockText()
    val battery = remember(time) { batteryPercent() }
    Row(
        modifier,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (battery in 0..100) {
            val batteryLabel = stringResource(R.string.player_battery, battery)
            Row(
                Modifier.clearAndSetSemantics { contentDescription = batteryLabel },
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                BatteryIcon(battery / 100f)
                Text("$battery%", style = MaterialTheme.typography.labelLarge)
            }
        }
        Text(time, style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
private fun BatteryIcon(charge: Float) {
    Canvas(Modifier.size(width = 22.dp, height = 11.dp)) {
        val line = 1.dp.toPx()
        val tip = 2.dp.toPx()
        val body = Size(size.width - tip - line, size.height - line)
        val inset = line * 2
        drawRoundRect(
            Color.White,
            Offset(line / 2, line / 2),
            body,
            CornerRadius(2.dp.toPx()),
            Stroke(line),
        )
        drawRect(
            Color.White,
            Offset(inset, inset),
            Size((body.width + line - inset * 2) * charge, size.height - inset * 2),
        )
        drawRect(Color.White, Offset(size.width - tip, size.height / 3), Size(tip, size.height / 3))
    }
}

@Composable
private fun FillButton(fillsScreen: Boolean, onClick: () -> Unit) {
    IconButton(onClick) {
        Icon(
            painterResource(R.drawable.player_fill),
            stringResource(if (fillsScreen) R.string.player_fit else R.string.player_fill),
            tint = if (fillsScreen) MaterialTheme.colorScheme.primary else Color.White,
        )
    }
}

@Composable
internal fun UnlockButton(onUnlock: () -> Unit, onHide: () -> Unit, modifier: Modifier = Modifier) {
    LaunchedEffect(Unit) {
        delay(controlsVisibleTime)
        onHide()
    }
    MainButton(onUnlock, modifier) {
        Icon(Icons.Default.Lock, contentDescription = null, Modifier.padding(end = 8.dp).size(20.dp))
        Text(stringResource(R.string.player_unlock))
    }
}

@Composable
private fun SpeedMenu(speed: Float, isOpen: Boolean, onOpenChange: (Boolean) -> Unit, onSelect: (Float) -> Unit) {
    val label = stringResource(R.string.player_speed)
    Box {
        PlainButton({ onOpenChange(true) }) {
            Text(
                speedText(speed),
                Modifier.semantics { contentDescription = "$label ${speedText(speed)}" },
                color = Color.White,
            )
        }
        DropdownMenu(
            isOpen,
            { onOpenChange(false) },
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        ) {
            playbackSpeeds.forEach {
                DropdownMenuItem(
                    text = { Text(speedText(it)) },
                    onClick = {
                        onOpenChange(false)
                        onSelect(it)
                    },
                    leadingIcon = { RadioButton(it == speed, onClick = null) },
                )
            }
        }
    }
}

@Composable
private fun SeekBar(
    position: Float,
    bufferedMs: Long,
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
    val colors = SliderDefaults.colors(inactiveTrackColor = Color.White.copy(alpha = 0.3f))
    Slider(
        state = state,
        onValueChange = {
            state.value = it
            onDrag(it)
        },
        modifier = modifier.semantics { contentDescription = label },
        enabled = isEnabled,
        colors = colors,
        onValueChangeFinished = { onDragEnd(state.value) },
        track = {
            SliderDefaults.Track(
                it,
                Modifier.clip(RoundedCornerShape(trackCorner)).drawBehind {
                    val msWidth = size.width / durationMs.coerceAtLeast(1)
                    val start = position * msWidth + thumbGap.toPx()
                    val end = (bufferedMs * msWidth).coerceAtMost(size.width)
                    if (isEnabled && end > start) {
                        drawRect(Color.White.copy(alpha = 0.35f), Offset(start, 0f), Size(end - start, size.height))
                    }
                },
                enabled = isEnabled,
                colors = colors,
            )
        },
    )
}

@Composable
private fun SkipOpeningButton(onClick: () -> Unit, modifier: Modifier) {
    val label = stringResource(R.string.player_skip_opening)
    PlainButton(onClick, modifier) {
        Text(
            "+${OPENING_SKIP_MS / 1000}",
            Modifier.semantics { contentDescription = label },
            color = Color.White,
        )
    }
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
private fun ControlButton(@DrawableRes icon: Int, label: String, onClick: (() -> Unit)?) {
    IconButton(onClick ?: {}, enabled = onClick != null) {
        Icon(painterResource(icon), label, Modifier.size(32.dp))
    }
}

@Composable
private fun SeekButton(
    @DrawableRes icon: Int,
    label: String,
    jump: Jump?,
    jumpAlpha: () -> Float,
    onClick: () -> Unit,
) {
    Box(Modifier.size(48.dp), contentAlignment = Alignment.Center) {
        IconButton(onClick, Modifier.semantics { contentDescription = label }) {
            if (jump == null) Icon(painterResource(icon), contentDescription = null, Modifier.size(32.dp))
        }
        if (jump != null) {
            JumpSeconds(
                jump,
                Modifier.wrapContentSize(unbounded = true).graphicsLayer { alpha = jumpAlpha() },
                isSmall = true,
            )
        }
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
