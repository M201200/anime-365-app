package io.github.m201200.anime365.tv.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.unit.dp
import io.github.m201200.anime365.core.api.siteAddresses
import io.github.m201200.anime365.core.api.siteName
import io.github.m201200.anime365.tv.components.ChoiceRow
import io.github.m201200.anime365.tv.components.SidePanel

@Composable
internal fun SitePanel(title: String, selected: String, onSelect: (String) -> Unit, onClose: () -> Unit) =
    SidePanel(title, onClose) {
        val focus = remember { FocusRequester() }
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            siteAddresses.forEach { address ->
                ChoiceRow(
                    text = siteName(address),
                    isSelected = address == selected,
                    onClick = {
                        onSelect(address)
                        onClose()
                    },
                    modifier = if (address == selected) Modifier.focusRequester(focus) else Modifier,
                )
            }
        }
        LaunchedEffect(Unit) {
            withFrameNanos {}
            focus.requestFocus()
        }
    }
