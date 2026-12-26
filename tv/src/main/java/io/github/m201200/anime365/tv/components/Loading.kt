package io.github.m201200.anime365.tv.components

import androidx.compose.foundation.border
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import io.github.m201200.anime365.shared.R
import io.github.m201200.anime365.shared.errorText
import io.github.m201200.anime365.shared.loading.LoadState

internal val focusBorderWidth = 3.dp

@Composable
fun FocusableBox(modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit = {}) {
    var isFocused by remember { mutableStateOf(false) }
    val borderColor = if (isFocused) MaterialTheme.colorScheme.primary else Color.Transparent
    Box(
        modifier
            .onFocusChanged { isFocused = it.isFocused }
            .border(focusBorderWidth, borderColor, MaterialTheme.shapes.small)
            .focusable(),
        content = content,
    )
}

@Composable
fun Message(text: String, modifier: Modifier = Modifier) {
    FocusableBox(modifier) {
        Text(text, Modifier.padding(16.dp), color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
fun MessageWithButton(text: String, buttonText: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Column(modifier, Arrangement.spacedBy(12.dp)) {
        Text(text, color = MaterialTheme.colorScheme.onSurfaceVariant)
        PlainButton(onClick) { Text(buttonText) }
    }
}

private class FocusMemory {
    var hasFocus = false
}

@Composable
fun <T> Loaded(
    state: LoadState<T>,
    onRetry: () -> Unit,
    loading: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable (T) -> Unit,
) {
    val memory = remember { FocusMemory() }
    val focus = remember { FocusRequester() }
    val hadFocus = remember(state) { memory.hasFocus }
    LaunchedEffect(state) {
        if (hadFocus) {
            withFrameNanos {}
            if (!memory.hasFocus) focus.requestFocus()
        }
    }
    Box(modifier.onFocusChanged { memory.hasFocus = it.hasFocus }.focusRequester(focus).focusGroup()) {
        when (state) {
            LoadState.Loading -> loading()

            is LoadState.Failed -> MessageWithButton(
                stringResource(errorText(state.error)),
                stringResource(R.string.retry),
                onRetry,
                Modifier.padding(8.dp),
            )

            is LoadState.Ready -> content(state.value)
        }
    }
}
