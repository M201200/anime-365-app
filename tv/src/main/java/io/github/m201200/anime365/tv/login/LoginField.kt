package io.github.m201200.anime365.tv.login

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.input.TextFieldDecorator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.unit.dp
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import io.github.m201200.anime365.tv.components.focusBorderWidth

internal val loginWidth = 380.dp

@Composable
internal fun LoginField(
    label: String,
    isTyping: Boolean,
    onTypingChange: (Boolean) -> Unit,
    field: @Composable (Modifier, TextFieldDecorator) -> Unit,
) {
    val focusManager = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    var isFocused by remember { mutableStateOf(false) }
    val colors = MaterialTheme.colorScheme
    val shape = MaterialTheme.shapes.small
    val modifier = Modifier
        .onFocusChanged {
            if (isFocused && !it.isFocused) onTypingChange(false)
            isFocused = it.isFocused
        }
        .onPreviewKeyEvent { event ->
            val isPressed = event.type == KeyEventType.KeyDown
            when (event.key) {
                Key.DirectionCenter -> if (!isPressed) if (isTyping) keyboard?.show() else onTypingChange(true)
                Key.DirectionUp -> if (isPressed) focusManager.moveFocus(FocusDirection.Up)
                Key.DirectionDown -> if (isPressed) focusManager.moveFocus(FocusDirection.Down)
                else -> return@onPreviewKeyEvent false
            }
            true
        }
    field(modifier) { innerField ->
        Column(
            Modifier
                .width(loginWidth)
                .background(colors.surfaceVariant, shape)
                .border(focusBorderWidth, if (isFocused) colors.primary else colors.surfaceVariant, shape)
                .padding(horizontal = 16.dp, vertical = 10.dp),
            Arrangement.spacedBy(2.dp),
        ) {
            Text(label, color = colors.onSurfaceVariant, style = MaterialTheme.typography.labelMedium)
            Column(Modifier.fillMaxWidth()) { innerField() }
        }
    }
}
