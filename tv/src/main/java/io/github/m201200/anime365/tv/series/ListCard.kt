package io.github.m201200.anime365.tv.series

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Edit
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Icon
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import io.github.m201200.anime365.core.api.ListEntry
import io.github.m201200.anime365.shared.Palette
import io.github.m201200.anime365.shared.R
import io.github.m201200.anime365.shared.statusText
import io.github.m201200.anime365.shared.withColoredStars
import io.github.m201200.anime365.tv.components.PlainButton
import io.github.m201200.anime365.tv.components.icon
import io.github.m201200.anime365.tv.components.rememberPulse

@Composable
internal fun ListCard(
    entry: ListEntry?,
    isLoading: Boolean,
    episodeTotal: Int,
    addError: Int?,
    onAdd: () -> Unit,
    onEdit: (ListEntry) -> Unit,
) {
    Column(
        Modifier.fillMaxWidth().background(Palette.card, MaterialTheme.shapes.medium).padding(12.dp),
        Arrangement.spacedBy(10.dp),
    ) {
        entry?.status?.let { status ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(painterResource(status.icon), contentDescription = null, Modifier.size(20.dp))
                Text(stringResource(statusText(status)), style = MaterialTheme.typography.titleMedium, maxLines = 1)
            }
        }
        if (entry != null && episodeTotal > 0) {
            Box(Modifier.fillMaxWidth().height(4.dp).background(Palette.dimOutline, MaterialTheme.shapes.small)) {
                Spacer(
                    Modifier
                        .fillMaxWidth((entry.episodes.toFloat() / episodeTotal).coerceIn(0f, 1f))
                        .height(4.dp)
                        .background(Palette.secondaryText, MaterialTheme.shapes.small),
                )
            }
        }
        if (isLoading) {
            val pulse = rememberPulse()
            Spacer(
                Modifier
                    .graphicsLayer { alpha = pulse.value }
                    .fillMaxWidth()
                    .height(referenceButtonHeight)
                    .background(MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.shapes.small),
            )
        } else {
            val text = if (entry == null) {
                stringResource(R.string.list_add)
            } else {
                val total = episodeTotal.takeIf { it > 0 } ?: "?"
                val score = if (entry.score > 0) " · ★ ${entry.score}" else ""
                "${entry.episodes} / $total$score"
            }
            PlainButton(
                onClick = { if (entry == null) onAdd() else onEdit(entry) },
                modifier = Modifier.fillMaxWidth().height(referenceButtonHeight),
                contentPadding = PaddingValues(horizontal = 12.dp),
            ) {
                Icon(
                    if (entry == null) Icons.Default.Add else Icons.Default.Edit,
                    contentDescription = if (entry == null) null else stringResource(R.string.list_edit),
                    Modifier.size(18.dp),
                )
                Text(
                    withColoredStars(text),
                    Modifier.padding(start = 8.dp),
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1,
                )
            }
        }
        if (addError != null) {
            Text(
                stringResource(addError),
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }
}
