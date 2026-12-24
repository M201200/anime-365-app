package io.github.m201200.anime365.list

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedIconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.material3.rememberSliderState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.m201200.anime365.components.MainButton
import io.github.m201200.anime365.components.PlainButton
import io.github.m201200.anime365.core.api.ListStatus
import io.github.m201200.anime365.shared.R
import io.github.m201200.anime365.shared.displayTitle
import io.github.m201200.anime365.shared.list.ListEditorState
import io.github.m201200.anime365.shared.list.episodesText
import io.github.m201200.anime365.shared.statusText
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ListEditor(state: ListEditorState, onDismiss: () -> Unit) {
    val sheet = rememberBottomSheetState(SheetValue.Hidden, setOf(SheetValue.Hidden, SheetValue.Expanded))
    ModalBottomSheet(onDismiss, sheetState = sheet) { ListEditorForm(state) }
}

@Composable
private fun ListEditorForm(state: ListEditorState) {
    Column(
        Modifier.verticalScroll(rememberScrollState()).padding(start = 24.dp, end = 24.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(state.entry.series.displayTitle, style = MaterialTheme.typography.titleMedium)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            (ListStatus.entries - ListStatus.REWATCHING).forEach { status ->
                FilterChip(
                    selected = state.status == status,
                    onClick = { state.status = status },
                    label = { Text(stringResource(statusText(status))) },
                )
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(episodesText(state.episodes, state.episodeTotal), Modifier.weight(1f))
            OutlinedIconButton({ state.episodes-- }, enabled = state.episodes > 0) {
                Icon(Icons.Default.KeyboardArrowDown, stringResource(R.string.list_less))
            }
            OutlinedIconButton({ state.episodes++ }, enabled = state.canAddEpisode) {
                Icon(Icons.Default.KeyboardArrowUp, stringResource(R.string.list_more))
            }
        }
        Column {
            val score = if (state.score == 0) stringResource(R.string.list_no_score) else state.score.toString()
            Text(stringResource(R.string.list_score, score))
            val slider = rememberSliderState(state.score.toFloat(), steps = 9, trackRange = 0f..10f)
            Slider(
                slider,
                {
                    slider.value = it
                    state.score = it.roundToInt()
                },
                colors = SliderDefaults.colors(
                    inactiveTrackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                ),
            )
        }
        OutlinedTextField(
            state.comment,
            { state.comment = it },
            Modifier.fillMaxWidth(),
            label = { Text(stringResource(R.string.list_comment)) },
            maxLines = 4,
        )
        state.error?.let { Text(stringResource(it), color = MaterialTheme.colorScheme.error) }
        MainButton(state::save, Modifier.fillMaxWidth(), enabled = state.hasChanges && !state.isBusy) {
            Text(stringResource(R.string.save))
        }
        PlainButton(state::remove, Modifier.fillMaxWidth(), enabled = !state.isBusy) {
            Text(stringResource(R.string.list_remove), color = MaterialTheme.colorScheme.error)
        }
    }
}
