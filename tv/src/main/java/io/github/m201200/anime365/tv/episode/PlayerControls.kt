package io.github.m201200.anime365.tv.episode

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Icon
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import io.github.m201200.anime365.core.api.Episode
import io.github.m201200.anime365.core.api.Series
import io.github.m201200.anime365.core.api.Translation
import io.github.m201200.anime365.shared.Palette
import io.github.m201200.anime365.shared.R
import io.github.m201200.anime365.shared.authors
import io.github.m201200.anime365.shared.clockText
import io.github.m201200.anime365.shared.displayTitle
import io.github.m201200.anime365.shared.episode.EpisodePage
import io.github.m201200.anime365.shared.episode.EpisodePlayer
import io.github.m201200.anime365.shared.episode.OPENING_SKIP_MS
import io.github.m201200.anime365.shared.originalTitle
import io.github.m201200.anime365.shared.playbackTime
import io.github.m201200.anime365.shared.speedText
import io.github.m201200.anime365.shared.translationTypeText
import io.github.m201200.anime365.tv.components.PlainButton
import io.github.m201200.anime365.tv.components.ghostButtonColors
import io.github.m201200.anime365.tv.components.plainButtonColors

private val buttonHeight = 40.dp
private val buttonPadding = 12.dp
private val iconSize = 24.dp
private val playButtonSize = 48.dp
private val episodeNameLift = 20.dp
private val titleShadeTail = 64.dp
private val offsetPadding = 12.dp
private val offsetHeight = 28.dp
private val shade = Color.Black.copy(alpha = 0.85f)
private val bufferedColor = Color.White.copy(alpha = 0.4f)

internal enum class PlayerControl(val panel: PlayerPanel? = null) {
    TIME_BAR,
    PLAY,
    TRANSLATIONS(PlayerPanel.TRANSLATIONS),
    OPENING,
    SPEED(PlayerPanel.SPEED),
    SUBTITLES(PlayerPanel.SUBTITLES),
    QUALITY(PlayerPanel.QUALITY),
}

internal fun Modifier.playerPadding() = padding(horizontal = 48.dp, vertical = 24.dp)

internal fun Modifier.bottomShade() = background(
    Brush.verticalGradient(0f to Color.Transparent, 0.5f to shade, 1f to Color.Black),
).padding(top = 40.dp)

@Composable
internal fun PlayerTitle(series: Series?, episode: Episode?, modifier: Modifier = Modifier) {
    Column(modifier.playerPadding(), Arrangement.spacedBy(4.dp)) {
        Text(
            series?.displayTitle.orEmpty(),
            style = MaterialTheme.typography.titleLarge,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        val originalTitle = series?.originalTitle.orEmpty()
        if (originalTitle.isNotEmpty()) {
            Text(
                originalTitle,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Text(
            listOfNotNull(episode?.episodeFull, episode?.episodeTitle?.takeIf { it.isNotBlank() }).joinToString(" · "),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
internal fun PlayerControls(
    player: EpisodePlayer,
    series: Series?,
    page: EpisodePage?,
    translation: Translation?,
    targetMs: Long?,
    offsetMs: Long?,
    lastControl: PlayerControl,
    onLastControl: (PlayerControl) -> Unit,
    onTimeBarFocus: (Boolean) -> Unit,
    onTogglePlaying: () -> Unit,
    onEpisode: (Episode) -> Unit,
    onPanel: (PlayerPanel) -> Unit,
) {
    var isTimeBarFocused by remember { mutableStateOf(false) }
    var isResumeFocused by remember { mutableStateOf(false) }
    val focuses = remember { PlayerControl.entries.associateWith { FocusRequester() } }
    val resumeFocus = remember { FocusRequester() }
    val canResume = player.resumeMs > 0
    val wasResumeFocused = remember(canResume) { isResumeFocused }
    val controls = PlayerControl.entries.filter {
        when (it) {
            PlayerControl.TIME_BAR, PlayerControl.PLAY, PlayerControl.SPEED -> true
            PlayerControl.TRANSLATIONS -> translation != null
            PlayerControl.OPENING -> player.canSkipOpening
            PlayerControl.SUBTITLES -> player.hasSubtitles
            PlayerControl.QUALITY -> player.heights.isNotEmpty()
        }
    }
    fun rememberedAs(control: PlayerControl) = Modifier.onFocusChanged { if (it.isFocused) onLastControl(control) }

    LaunchedEffect(page?.episode?.id) {
        withFrameNanos {}
        focuses.getValue(if (lastControl in controls) lastControl else PlayerControl.PLAY).requestFocus()
    }
    LaunchedEffect(player.canSkipOpening) {
        if (!player.canSkipOpening && lastControl == PlayerControl.OPENING) {
            focuses.getValue(PlayerControl.PLAY).requestFocus()
        }
    }
    LaunchedEffect(canResume) {
        withFrameNanos {}
        if (canResume && lastControl == PlayerControl.PLAY) {
            resumeFocus.requestFocus()
        } else if (!canResume && wasResumeFocused) {
            focuses.getValue(PlayerControl.PLAY).requestFocus()
        }
    }

    Box(Modifier.fillMaxSize()) {
        Row(
            Modifier
                .fillMaxWidth()
                .background(Brush.verticalGradient(listOf(shade, Color.Transparent)))
                .padding(bottom = titleShadeTail),
        ) {
            PlayerTitle(series, page?.episode, Modifier.weight(1f))
            Text(clockText(), Modifier.playerPadding(), style = MaterialTheme.typography.titleLarge)
        }
        Column(
            Modifier.align(Alignment.BottomCenter).fillMaxWidth().bottomShade().playerPadding(),
            Arrangement.spacedBy(12.dp),
        ) {
            if (player.haveSubtitlesFailed && player.showsSubtitles) {
                Text(stringResource(R.string.player_subtitles_failed), color = MaterialTheme.colorScheme.error)
            }
            if (canResume) {
                PlainButton(
                    player::resume,
                    rememberedAs(PlayerControl.PLAY)
                        .height(buttonHeight)
                        .focusRequester(resumeFocus)
                        .focusProperties { down = focuses.getValue(PlayerControl.TIME_BAR) }
                        .onFocusChanged { isResumeFocused = it.isFocused },
                ) { Text(stringResource(R.string.player_resume, playbackTime(player.resumeMs))) }
            }
            TimeBar(
                player.positionMs,
                player.bufferedMs,
                player.durationMs,
                targetMs,
                offsetMs,
                isTimeBarFocused,
                rememberedAs(PlayerControl.TIME_BAR)
                    .focusRequester(focuses.getValue(PlayerControl.TIME_BAR))
                    .onFocusChanged {
                        isTimeBarFocused = it.isFocused
                        onTimeBarFocus(it.isFocused)
                    }
                    .focusProperties { down = focuses.getValue(PlayerControl.PLAY) }
                    .focusable(),
            )
            Row(
                Modifier.focusProperties { up = focuses.getValue(PlayerControl.TIME_BAR) },
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val panelButton = @Composable { control: PlayerControl, panel: PlayerPanel ->
                    ControlButton(
                        { onPanel(panel) },
                        rememberedAs(control).focusRequester(focuses.getValue(control)),
                    ) { PanelButtonContent(panel, translation, player) }
                }
                val (leftControls, rightControls) = controls.partition { it == PlayerControl.TRANSLATIONS }
                Row(Modifier.weight(1f).offset(x = -buttonPadding)) {
                    leftControls.forEach { control -> control.panel?.let { panelButton(control, it) } }
                }
                NeighbourButton(
                    page?.previous,
                    R.drawable.player_previous,
                    R.string.episode_previous,
                    onEpisode,
                    rememberedAs(PlayerControl.PLAY),
                )
                PlayButton(
                    player.isPlaying,
                    onTogglePlaying,
                    rememberedAs(PlayerControl.PLAY).focusRequester(focuses.getValue(PlayerControl.PLAY)),
                )
                NeighbourButton(
                    page?.next,
                    R.drawable.player_next,
                    R.string.episode_next,
                    onEpisode,
                    rememberedAs(PlayerControl.PLAY),
                )
                Row(Modifier.weight(1f).offset(x = buttonPadding), Arrangement.spacedBy(8.dp, Alignment.End)) {
                    if (PlayerControl.OPENING in controls) {
                        val label = stringResource(R.string.player_skip_opening)
                        ControlButton(
                            { player.seekBy(OPENING_SKIP_MS) },
                            rememberedAs(PlayerControl.OPENING)
                                .focusRequester(focuses.getValue(PlayerControl.OPENING)),
                        ) {
                            ButtonText(
                                "+${OPENING_SKIP_MS / 1000}",
                                Modifier.semantics { contentDescription = label },
                            )
                        }
                    }
                    rightControls.forEach { control -> control.panel?.let { panelButton(control, it) } }
                }
            }
        }
    }
}

@Composable
private fun PlayButton(isPlaying: Boolean, onClick: () -> Unit, modifier: Modifier) {
    PlainButton(
        onClick = onClick,
        modifier = modifier.size(playButtonSize),
        colors = plainButtonColors(containerColor = Color.White.copy(alpha = 0.15f)),
        contentPadding = PaddingValues(),
    ) {
        Icon(
            painterResource(if (isPlaying) R.drawable.player_pause else R.drawable.player_play),
            stringResource(if (isPlaying) R.string.player_pause else R.string.player_play),
            Modifier.fillMaxSize().padding(10.dp),
        )
    }
}

@Composable
private fun NeighbourButton(
    episode: Episode?,
    @DrawableRes icon: Int,
    @StringRes description: Int,
    onEpisode: (Episode) -> Unit,
    modifier: Modifier,
) {
    var isFocused by remember { mutableStateOf(false) }
    Box(Modifier.size(buttonHeight)) {
        if (episode == null) return@Box
        PlainButton(
            onClick = { onEpisode(episode) },
            modifier = modifier.fillMaxSize().onFocusChanged { isFocused = it.isFocused },
            colors = ghostButtonColors(),
            contentPadding = PaddingValues(),
        ) { Icon(painterResource(icon), stringResource(description), Modifier.size(iconSize)) }
        if (isFocused) {
            Text(
                episode.episodeFull,
                Modifier
                    .align(Alignment.TopCenter)
                    .offset(y = -episodeNameLift)
                    .wrapContentWidth(unbounded = true),
                style = MaterialTheme.typography.labelMedium,
                softWrap = false,
            )
        }
    }
}

@Composable
private fun PanelButtonContent(panel: PlayerPanel, translation: Translation?, player: EpisodePlayer) {
    when (panel) {
        PlayerPanel.TRANSLATIONS -> if (translation != null) {
            val type = stringResource(translationTypeText(translation.type))
            ButtonText(
                listOf(type, translation.authors).filter { it.isNotBlank() }.joinToString(" · "),
            )
        }

        PlayerPanel.SPEED -> ButtonText(speedText(player.speed))

        PlayerPanel.SUBTITLES -> Icon(
            painterResource(R.drawable.player_subtitles),
            stringResource(R.string.player_subtitles),
            Modifier.size(iconSize),
        )

        PlayerPanel.QUALITY -> ButtonText("${player.height}p")
    }
}

@Composable
private fun ControlButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable RowScope.() -> Unit,
) {
    PlainButton(
        onClick = onClick,
        modifier = modifier.height(buttonHeight),
        colors = ghostButtonColors(),
        contentPadding = PaddingValues(horizontal = buttonPadding),
        content = content,
    )
}

@Composable
private fun ButtonText(text: String, modifier: Modifier = Modifier) {
    Text(text, modifier, maxLines = 1, overflow = TextOverflow.Ellipsis)
}

private fun offsetText(offsetMs: Long): String {
    val seconds = offsetMs / 1000
    return when {
        seconds > 0 -> "+$seconds"
        seconds < 0 -> "−${-seconds}"
        else -> "0"
    }
}

@Composable
internal fun TimeBar(
    positionMs: Long,
    bufferedMs: Long,
    durationMs: Long,
    targetMs: Long?,
    offsetMs: Long?,
    isFocused: Boolean,
    modifier: Modifier = Modifier,
) {
    val measurer = rememberTextMeasurer()
    val offsetStyle = MaterialTheme.typography.titleSmall.copy(color = Color.White)
    val shownMs = targetMs ?: positionMs
    val share = if (durationMs > 0) (shownMs.toFloat() / durationMs).coerceIn(0f, 1f) else 0f
    val bufferedShare = if (durationMs > 0) (bufferedMs.toFloat() / durationMs).coerceIn(0f, 1f) else 0f
    Row(modifier.fillMaxWidth(), Arrangement.spacedBy(16.dp), Alignment.CenterVertically) {
        Text(playbackTime(shownMs), style = MaterialTheme.typography.titleMedium)
        Canvas(Modifier.weight(1f).height(20.dp)) {
            val thickness = (if (isFocused) 6.dp else 4.dp).toPx()
            val end = Offset(size.width * share, center.y)
            drawLine(Palette.outline, Offset(0f, center.y), Offset(size.width, center.y), thickness, StrokeCap.Round)
            if (bufferedShare > share) {
                val bufferedEnd = Offset(size.width * bufferedShare, center.y)
                drawLine(bufferedColor, end, bufferedEnd, thickness, StrokeCap.Round)
            }
            drawLine(Palette.accent, Offset(0f, center.y), end, thickness, StrokeCap.Round)
            if (offsetMs != null) {
                val text = measurer.measure(offsetText(offsetMs), offsetStyle)
                val pill = Size(text.size.width + offsetPadding.toPx() * 2, offsetHeight.toPx())
                val left = (end.x - pill.width / 2).coerceIn(0f, maxOf(0f, size.width - pill.width))
                drawRoundRect(
                    Palette.brand,
                    Offset(left, center.y - pill.height / 2),
                    pill,
                    CornerRadius(pill.height / 2),
                )
                drawText(text, topLeft = Offset(left + offsetPadding.toPx(), center.y - text.size.height / 2))
            } else if (isFocused) {
                drawCircle(Color.White, 8.dp.toPx(), end)
            }
        }
        Text(playbackTime(durationMs), style = MaterialTheme.typography.titleMedium)
    }
}
