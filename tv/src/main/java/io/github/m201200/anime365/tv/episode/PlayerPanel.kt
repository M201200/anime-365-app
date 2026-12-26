package io.github.m201200.anime365.tv.episode

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Icon
import androidx.tv.material3.Switch
import io.github.m201200.anime365.core.api.Translation
import io.github.m201200.anime365.shared.Palette
import io.github.m201200.anime365.shared.R
import io.github.m201200.anime365.shared.authors
import io.github.m201200.anime365.shared.episode.EpisodePlayer
import io.github.m201200.anime365.shared.episode.EpisodeViewModel
import io.github.m201200.anime365.shared.episode.NORMAL_SUBTITLE_SIZE
import io.github.m201200.anime365.shared.episode.SUBTITLE_OFFSET_STEP_MS
import io.github.m201200.anime365.shared.episode.SUBTITLE_SIZE_STEP
import io.github.m201200.anime365.shared.episode.playbackSpeeds
import io.github.m201200.anime365.shared.episode.subtitleSizes
import io.github.m201200.anime365.shared.offsetSeconds
import io.github.m201200.anime365.shared.speedText
import io.github.m201200.anime365.shared.translationTypeText
import io.github.m201200.anime365.tv.components.ChoiceRow
import io.github.m201200.anime365.tv.components.PanelRow
import io.github.m201200.anime365.tv.components.PanelTitle
import io.github.m201200.anime365.tv.components.StepRow
import io.github.m201200.anime365.tv.components.panelWidth

internal enum class PlayerPanel(val title: Int) {
    TRANSLATIONS(R.string.player_translations),
    SPEED(R.string.player_speed),
    SUBTITLES(R.string.player_subtitles),
    QUALITY(R.string.player_quality),
}

@Composable
internal fun PanelContent(
    panel: PlayerPanel?,
    model: EpisodeViewModel,
    onClose: () -> Unit,
    onChosen: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (panel == null) return
    val firstFocus = remember { FocusRequester() }
    Column(
        modifier
            .width(panelWidth)
            .fillMaxHeight()
            .background(Palette.card)
            .verticalScroll(rememberScrollState())
            .focusGroup()
            .padding(horizontal = 16.dp, vertical = 24.dp),
        Arrangement.spacedBy(4.dp),
    ) {
        PanelTitle(stringResource(panel.title))
        when (panel) {
            PlayerPanel.TRANSLATIONS -> TranslationRows(
                translations = model.page.value?.translations.orEmpty(),
                selected = model.translation,
                firstFocus = firstFocus,
                onTranslation = {
                    model.select(it)
                    onChosen()
                },
            )

            PlayerPanel.SPEED -> playbackSpeeds.forEach { speed ->
                val isSelected = speed == model.player.speed
                ChoiceRow(
                    text = speedText(speed),
                    isSelected = isSelected,
                    onClick = {
                        model.player.changeSpeed(speed)
                        onChosen()
                    },
                    modifier = if (isSelected) Modifier.focusRequester(firstFocus) else Modifier,
                )
            }

            PlayerPanel.SUBTITLES -> SubtitleRows(model.player, firstFocus, onClose)

            PlayerPanel.QUALITY -> {
                val heights = model.player.heights
                val focused = model.player.height.takeIf { it in heights } ?: heights.firstOrNull()
                heights.forEach { height ->
                    ChoiceRow(
                        text = "${height}p",
                        isSelected = height == model.player.height,
                        onClick = {
                            model.player.changeHeight(height)
                            onChosen()
                        },
                        modifier = if (height == focused) Modifier.focusRequester(firstFocus) else Modifier,
                    )
                }
            }
        }
    }
    LaunchedEffect(Unit) {
        withFrameNanos {}
        firstFocus.requestFocus()
    }
}

@Composable
private fun TranslationRows(
    translations: Map<String, List<Translation>>,
    selected: Translation?,
    firstFocus: FocusRequester,
    onTranslation: (Translation) -> Unit,
) {
    var expandedType by remember { mutableStateOf(selected?.type) }
    val firstId = remember { selected?.id }
    translations.entries.forEachIndexed { index, (type, typeTranslations) ->
        val isExpanded = type == expandedType
        val header = remember(type) { BringIntoViewRequester() }
        val isFirst = firstId == null && index == 0
        LaunchedEffect(isExpanded) {
            if (!isExpanded || type == selected?.type) return@LaunchedEffect
            withFrameNanos {}
            header.bringIntoView()
        }
        PanelRow(
            text = "${stringResource(translationTypeText(type))} · ${typeTranslations.size}",
            details = selected?.takeIf { it.type == type && !isExpanded }?.let { authorsText(it) },
            onClick = { expandedType = if (isExpanded) null else type },
            modifier = Modifier
                .bringIntoViewRequester(header)
                .then(if (isFirst) Modifier.focusRequester(firstFocus) else Modifier),
            trailing = {
                Icon(
                    if (isExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                    stringResource(if (isExpanded) R.string.collapse else R.string.expand),
                )
            },
        )
        if (isExpanded) {
            typeTranslations.forEach { translation ->
                ChoiceRow(
                    text = authorsText(translation),
                    isSelected = translation.id == selected?.id,
                    onClick = { onTranslation(translation) },
                    modifier = Modifier
                        .padding(start = 12.dp)
                        .then(if (translation.id == firstId) Modifier.focusRequester(firstFocus) else Modifier),
                )
            }
        }
    }
}

@Composable
private fun authorsText(translation: Translation): String =
    translation.authors.ifBlank { stringResource(R.string.translation_unknown_author) }

@Composable
private fun SubtitleRows(player: EpisodePlayer, firstFocus: FocusRequester, onClose: () -> Unit) {
    var offsetMs by remember { mutableLongStateOf(player.subtitleOffsetMs) }
    var size by remember { mutableIntStateOf(player.subtitleSize) }
    val isShown = player.showsSubtitles
    BackHandler {
        player.adjustSubtitles(offsetMs, size)
        onClose()
    }
    PanelRow(
        text = stringResource(R.string.player_subtitles),
        onClick = { player.showSubtitles(!isShown) },
        modifier = Modifier.focusRequester(firstFocus),
        trailing = { Switch(isShown, onCheckedChange = null) },
    )
    StepRow(
        text = stringResource(R.string.player_subtitles_offset, offsetSeconds(offsetMs)),
        details = stringResource(R.string.player_subtitles_offset_hint),
        enabled = isShown,
        onStep = { offsetMs += it * SUBTITLE_OFFSET_STEP_MS },
    )
    StepRow(
        text = stringResource(R.string.player_subtitles_size, size),
        enabled = isShown,
        onStep = { size = (size + it * SUBTITLE_SIZE_STEP).coerceIn(subtitleSizes) },
    )
    PanelRow(
        text = stringResource(R.string.filter_reset),
        onClick = {
            offsetMs = 0
            size = NORMAL_SUBTITLE_SIZE
        },
        enabled = isShown && (offsetMs != 0L || size != NORMAL_SUBTITLE_SIZE),
    )
    if (player.haveSubtitlesFailed) {
        PanelRow(
            text = stringResource(R.string.retry),
            details = stringResource(R.string.player_subtitles_failed),
            onClick = {
                player.retrySubtitles()
                onClose()
            },
        )
    }
}
