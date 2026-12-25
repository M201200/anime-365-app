package io.github.m201200.anime365.tv.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.text.input.TextFieldDecorator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.unit.dp
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import io.github.m201200.anime365.tv.dimming.KeepScreenBright

private val arrows = mapOf(
    Key.DirectionUp to FocusDirection.Up,
    Key.DirectionDown to FocusDirection.Down,
    Key.DirectionLeft to FocusDirection.Left,
    Key.DirectionRight to FocusDirection.Right,
)

@Composable
fun InputField(
    label: String,
    isTyping: Boolean,
    onTypingChange: (Boolean) -> Unit,
    frameModifier: Modifier,
    field: @Composable (Modifier, TextFieldDecorator) -> Unit,
) = InputFrame(
    isTyping = isTyping,
    onTypingChange = onTypingChange,
    frameModifier = frameModifier,
    field = field,
) { innerField ->
    Column(Modifier.padding(horizontal = 16.dp, vertical = 10.dp), Arrangement.spacedBy(2.dp)) {
        Text(
            label,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.labelMedium,
        )
        Column(Modifier.fillMaxWidth()) { innerField() }
    }
}

@Composable
fun InputFrame(
    isTyping: Boolean,
    onTypingChange: (Boolean) -> Unit,
    frameModifier: Modifier,
    field: @Composable (Modifier, TextFieldDecorator) -> Unit,
    content: @Composable (innerField: @Composable () -> Unit) -> Unit,
) {
    val focusManager = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    var isFocused by remember { mutableStateOf(false) }
    val fieldPlace = remember { BringIntoViewRequester() }
    val keyboardHeight = WindowInsets.ime.getBottom(LocalDensity.current)
    val colors = MaterialTheme.colorScheme
    val shape = MaterialTheme.shapes.small
    LaunchedEffect(isTyping, keyboardHeight) {
        if (!isTyping) return@LaunchedEffect
        withFrameNanos {}
        fieldPlace.bringIntoView()
    }
    KeepScreenBright(isFocused && keyboardHeight > 0)
    val modifier = Modifier
        .bringIntoViewRequester(fieldPlace)
        .onFocusChanged {
            if (isFocused && !it.isFocused) onTypingChange(false)
            isFocused = it.isFocused
        }
        .onPreviewKeyEvent { event ->
            val isPressed = event.type == KeyEventType.KeyDown
            val direction = arrows[event.key]
            when {
                direction != null -> if (isPressed) focusManager.moveFocus(direction)
                event.key != Key.DirectionCenter -> return@onPreviewKeyEvent false
                !isPressed -> if (isTyping) keyboard?.show() else onTypingChange(true)
            }
            true
        }
    field(modifier) { innerField ->
        Box(
            frameModifier
                .background(colors.surfaceVariant, shape)
                .border(focusBorderWidth, if (isFocused) colors.primary else colors.surfaceVariant, shape),
            contentAlignment = Alignment.CenterStart,
        ) { content(innerField) }
    }
}
