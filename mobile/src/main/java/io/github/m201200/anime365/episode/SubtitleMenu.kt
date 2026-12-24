package io.github.m201200.anime365.episode

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import io.github.m201200.anime365.components.PlainButton
import io.github.m201200.anime365.shared.R
import io.github.m201200.anime365.shared.episode.NORMAL_SUBTITLE_SIZE
import io.github.m201200.anime365.shared.episode.SUBTITLE_OFFSET_STEP_MS
import io.github.m201200.anime365.shared.episode.SUBTITLE_SIZE_STEP
import io.github.m201200.anime365.shared.episode.subtitleSizes
import io.github.m201200.anime365.shared.offsetSeconds

class SubtitleOptions(
    val isShown: Boolean,
    val offsetMs: Long,
    val size: Int,
    val onShow: (Boolean) -> Unit,
    val onAdjust: (Long, Int) -> Unit,
)

@Composable
internal fun SubtitleMenu(options: SubtitleOptions, isOpen: Boolean, onOpenChange: (Boolean) -> Unit) {
    var offsetMs by remember(options.offsetMs) { mutableLongStateOf(options.offsetMs) }
    var size by remember(options.size) { mutableIntStateOf(options.size) }
    val onClose = {
        onOpenChange(false)
        options.onAdjust(offsetMs, size)
    }
    Box {
        IconButton({ onOpenChange(true) }) {
            Icon(painterResource(R.drawable.player_subtitles), stringResource(R.string.player_subtitles))
        }
        DropdownMenu(isOpen, onClose, containerColor = MaterialTheme.colorScheme.surfaceContainerHigh) {
            SubtitleMenuContent(options.isShown, options.onShow, offsetMs, { offsetMs = it }, size, { size = it })
        }
    }
}

@Composable
internal fun SubtitleMenuContent(
    isShown: Boolean,
    onShow: (Boolean) -> Unit,
    offsetMs: Long,
    onOffset: (Long) -> Unit,
    size: Int,
    onSize: (Int) -> Unit,
) {
    Column(Modifier.width(280.dp).padding(start = 16.dp, end = 8.dp)) {
        Row(
            Modifier
                .fillMaxWidth()
                .toggleable(isShown, role = Role.Switch, onValueChange = onShow)
                .heightIn(min = 48.dp)
                .padding(end = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(stringResource(R.string.player_subtitles), Modifier.weight(1f))
            Switch(isShown, onCheckedChange = null)
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.player_subtitles_offset, offsetSeconds(offsetMs)))
                Text(
                    stringResource(R.string.player_subtitles_offset_hint),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            IconButton({ onOffset(offsetMs - SUBTITLE_OFFSET_STEP_MS) }, enabled = isShown) {
                Icon(
                    painterResource(R.drawable.player_minus),
                    stringResource(R.string.player_subtitles_earlier),
                    Modifier.size(24.dp),
                )
            }
            IconButton({ onOffset(offsetMs + SUBTITLE_OFFSET_STEP_MS) }, enabled = isShown) {
                Icon(Icons.Default.Add, stringResource(R.string.player_subtitles_later))
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.player_subtitles_size, size), Modifier.weight(1f))
            IconButton({ onSize(size - SUBTITLE_SIZE_STEP) }, enabled = isShown && size > subtitleSizes.first) {
                Icon(
                    painterResource(R.drawable.player_minus),
                    stringResource(R.string.player_subtitles_smaller),
                    Modifier.size(24.dp),
                )
            }
            IconButton({ onSize(size + SUBTITLE_SIZE_STEP) }, enabled = isShown && size < subtitleSizes.last) {
                Icon(Icons.Default.Add, stringResource(R.string.player_subtitles_larger))
            }
        }
        PlainButton(
            onClick = {
                onOffset(0)
                onSize(NORMAL_SUBTITLE_SIZE)
            },
            modifier = Modifier.align(Alignment.End),
            enabled = isShown && (offsetMs != 0L || size != NORMAL_SUBTITLE_SIZE),
        ) {
            Text(stringResource(R.string.filter_reset))
        }
    }
}
