package io.github.m201200.anime365.home

import androidx.annotation.StringRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.m201200.anime365.components.Loaded
import io.github.m201200.anime365.components.MessageBox
import io.github.m201200.anime365.components.PlainButton
import io.github.m201200.anime365.components.ViewToggle
import io.github.m201200.anime365.shared.R
import io.github.m201200.anime365.shared.loading.LoadState
import io.github.m201200.anime365.shared.rememberPulse

@Composable
internal fun <T> ShelfSection(
    @StringRes title: Int,
    state: LoadState<List<T>>,
    @StringRes emptyText: Int,
    isCollapsed: Boolean,
    onToggle: () -> Unit,
    onRetry: () -> Unit,
    isCards: Boolean,
    onToggleView: () -> Unit,
    cardSkeleton: @Composable (Modifier) -> Unit,
    onShowAll: () -> Unit,
    card: @Composable (T, Modifier) -> Unit,
) {
    Surface(
        Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Column {
            SectionHeader(title, isCollapsed, onToggle) {
                PlainButton(onShowAll) { Text(stringResource(R.string.home_all)) }
                ViewToggle(isCards, onToggleView)
            }
            if (isCollapsed) return@Column
            Loaded(
                state,
                onRetry,
                Modifier.fillMaxWidth().heightIn(min = 160.dp),
                loading = {
                    val pulse = rememberPulse()
                    CardShelf(
                        items = List(SHELF_SIZE) {},
                        isCards = isCards,
                        onShowAll = null,
                        modifier = Modifier.graphicsLayer { alpha = pulse.value },
                    ) { _, modifier ->
                        cardSkeleton(modifier)
                    }
                },
            ) { items ->
                if (items.isEmpty()) {
                    MessageBox(stringResource(emptyText), Modifier.fillMaxWidth())
                    return@Loaded
                }
                key(isCards) {
                    CardShelf(
                        items = items.take(SHELF_SIZE),
                        isCards = isCards,
                        onShowAll = onShowAll.takeIf { items.size > SHELF_SIZE },
                        card = card,
                    )
                }
            }
        }
    }
}

@Composable
private fun SectionHeader(
    @StringRes title: Int,
    isCollapsed: Boolean,
    onToggle: () -> Unit,
    actions: @Composable () -> Unit,
) {
    val action = stringResource(if (isCollapsed) R.string.expand else R.string.collapse)
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(onClickLabel = action, onClick = onToggle)
            .heightIn(min = 56.dp)
            .padding(horizontal = sectionPadding),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(stringResource(title), Modifier.weight(1f), style = MaterialTheme.typography.titleLarge)
        if (!isCollapsed) actions()
        Icon(if (isCollapsed) Icons.Default.KeyboardArrowDown else Icons.Default.KeyboardArrowUp, action)
    }
}
