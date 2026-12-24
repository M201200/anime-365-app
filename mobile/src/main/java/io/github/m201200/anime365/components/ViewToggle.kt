package io.github.m201200.anime365.components

import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.m201200.anime365.shared.R

@Composable
fun ViewToggle(isCards: Boolean, onToggle: () -> Unit) {
    IconButton(onToggle) {
        Icon(
            painterResource(if (isCards) R.drawable.view_list else R.drawable.view_cards),
            stringResource(if (isCards) R.string.view_list else R.string.view_cards),
            Modifier.size(20.dp),
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
