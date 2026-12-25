package io.github.m201200.anime365.tv.list

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Icon
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import io.github.m201200.anime365.core.api.ListStatus
import io.github.m201200.anime365.shared.R
import io.github.m201200.anime365.shared.displayTitle
import io.github.m201200.anime365.shared.list.ListEditorState
import io.github.m201200.anime365.shared.list.episodesText
import io.github.m201200.anime365.shared.statusText
import io.github.m201200.anime365.tv.components.ChoiceRow
import io.github.m201200.anime365.tv.components.InputField
import io.github.m201200.anime365.tv.components.MainButton
import io.github.m201200.anime365.tv.components.PanelRow
import io.github.m201200.anime365.tv.components.PlainButton
import io.github.m201200.anime365.tv.components.SidePanel
import io.github.m201200.anime365.tv.components.StepRow
import io.github.m201200.anime365.tv.components.ghostButtonColors
import io.github.m201200.anime365.tv.components.icon

private const val MAX_SCORE = 10
private const val COMMENT_LINES = 4
private val statuses = ListStatus.entries - ListStatus.REWATCHING

@Composable
fun ListEditorPanel(state: ListEditorState, onClose: () -> Unit) {
    var isChoosingStatus by remember { mutableStateOf(false) }
    val focus = remember(isChoosingStatus) { FocusRequester() }
    SidePanel(
        title = if (isChoosingStatus) stringResource(R.string.list_status) else state.entry.series.displayTitle,
        onBack = { if (isChoosingStatus) isChoosingStatus = false else onClose() },
    ) {
        if (isChoosingStatus) {
            StatusRows(state.status, focus) {
                state.status = it
                isChoosingStatus = false
            }
        } else {
            EntryRows(state, focus, onStatus = { isChoosingStatus = true })
        }
        LaunchedEffect(focus) {
            withFrameNanos {}
            focus.requestFocus()
        }
    }
}

@Composable
private fun StatusRows(chosen: ListStatus?, focus: FocusRequester, onChoose: (ListStatus) -> Unit) {
    val focused = chosen?.takeIf { it in statuses } ?: statuses.first()
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        statuses.forEach { status ->
            ChoiceRow(
                text = stringResource(statusText(status)),
                isSelected = status == chosen,
                onClick = { onChoose(status) },
                modifier = if (status == focused) Modifier.focusRequester(focus) else Modifier,
            )
        }
    }
}

@Composable
private fun ColumnScope.EntryRows(state: ListEditorState, focus: FocusRequester, onStatus: () -> Unit) {
    Column(
        Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(bottom = 24.dp),
        Arrangement.spacedBy(4.dp),
    ) {
        PanelRow(
            text = stringResource(
                R.string.list_status_chosen,
                state.status?.let { stringResource(statusText(it)) }.orEmpty(),
            ),
            onClick = onStatus,
            modifier = Modifier.focusRequester(focus),
            leading = state.status?.let { { Icon(painterResource(it.icon), contentDescription = null) } },
            trailing = { Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null) },
        )
        StepRow(
            text = episodesText(state.episodes, state.episodeTotal),
            onStep = { step ->
                if (if (step > 0) state.canAddEpisode else state.episodes > 0) state.episodes += step
            },
        )
        val score = if (state.score == 0) stringResource(R.string.list_no_score) else "${state.score}"
        StepRow(
            text = stringResource(R.string.list_score, score),
            onStep = { state.score = (state.score + it).coerceIn(0..MAX_SCORE) },
        )
        CommentField(state, Modifier.padding(vertical = 8.dp))
        state.error?.let { Text(stringResource(it), color = MaterialTheme.colorScheme.error) }
        MainButton(state::save, Modifier.fillMaxWidth(), enabled = state.hasChanges && !state.isBusy) {
            Text(stringResource(R.string.save), Modifier.weight(1f), textAlign = TextAlign.Center)
        }
        PlainButton(
            state::remove,
            Modifier.fillMaxWidth(),
            enabled = !state.isBusy,
            colors = ghostButtonColors(MaterialTheme.colorScheme.error),
        ) { Text(stringResource(R.string.list_remove), Modifier.weight(1f), textAlign = TextAlign.Center) }
    }
}

@Composable
private fun CommentField(state: ListEditorState, modifier: Modifier) {
    val text = rememberTextFieldState(state.comment)
    var isTyping by remember { mutableStateOf(false) }
    LaunchedEffect(text, state) { snapshotFlow { text.text.toString() }.collect { state.comment = it } }
    InputField(
        label = stringResource(R.string.list_comment),
        isTyping = isTyping,
        onTypingChange = { isTyping = it },
        frameModifier = modifier.fillMaxWidth(),
    ) { fieldModifier, decorator ->
        BasicTextField(
            text,
            fieldModifier,
            textStyle = MaterialTheme.typography.bodyMedium.copy(color = MaterialTheme.colorScheme.onSurface),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done, showKeyboardOnFocus = isTyping),
            onKeyboardAction = { hideKeyboard -> hideKeyboard() },
            lineLimits = TextFieldLineLimits.MultiLine(maxHeightInLines = COMMENT_LINES),
            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
            decorator = decorator,
        )
    }
}
