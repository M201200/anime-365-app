package io.github.m201200.anime365.tv.components

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.tv.material3.MaterialTheme
import io.github.m201200.anime365.shared.loading.LoadState

internal const val GRID_COLUMNS = 5
internal val gridRowSpacing = 20.dp
internal val gridPadding: PaddingValues
    @Composable get() = PaddingValues(start = contentStart, top = 8.dp, end = contentEnd, bottom = screenEdge)

@Composable
fun <T> PosterGrid(
    icon: Painter,
    title: String,
    state: LoadState<List<T>>,
    @StringRes emptyText: Int,
    onRetry: () -> Unit,
    groupTitle: (T) -> String = { "" },
    groupIcon: (T) -> Int? = { null },
    hasGroups: Boolean = false,
    card: @Composable (T, Modifier) -> Unit,
) {
    Column(Modifier.fillMaxSize().padding(top = screenEdge)) {
        SectionTitle(icon, title, Modifier.padding(start = contentStart, bottom = 8.dp))
        Loaded(state, onRetry, loading = { SkeletonGrid(hasGroups) }) { items ->
            if (items.isEmpty()) {
                Message(stringResource(emptyText), Modifier.padding(start = contentStart))
            } else {
                CardGrid(items, groupTitle, groupIcon, card = card)
            }
        }
    }
}

@Composable
fun <T> CardGrid(
    items: List<T>,
    groupTitle: (T) -> String = { "" },
    groupIcon: (T) -> Int? = { null },
    onFocus: (Int) -> Unit = {},
    footer: LazyGridScope.() -> Unit = {},
    card: @Composable (T, Modifier) -> Unit,
) {
    var lastCard by rememberSaveable { mutableIntStateOf(0) }
    val lastCardFocus = remember { FocusRequester() }
    val groups = remember(items) { items.withIndex().groupBy { groupTitle(it.value) } }
    LazyVerticalGrid(
        GridCells.Fixed(GRID_COLUMNS),
        Modifier.fillMaxSize().focusRestorer(lastCardFocus),
        contentPadding = gridPadding,
        verticalArrangement = Arrangement.spacedBy(gridRowSpacing),
        horizontalArrangement = Arrangement.spacedBy(cardSpacing),
    ) {
        groups.forEach { (groupName, cards) ->
            if (groupName.isNotEmpty()) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    SectionTitle(
                        groupIcon(cards.first().value)?.let { painterResource(it) },
                        groupName,
                        color = MaterialTheme.colorScheme.primary,
                        style = MaterialTheme.typography.titleMedium,
                    )
                }
            }
            items(cards) { indexed ->
                val index = indexed.index
                val focusModifier = Modifier.onFocusChanged {
                    if (it.hasFocus) {
                        lastCard = index
                        onFocus(index)
                    }
                }
                card(
                    indexed.value,
                    if (index == lastCard.coerceAtMost(items.lastIndex)) {
                        focusModifier.focusRequester(lastCardFocus)
                    } else {
                        focusModifier
                    },
                )
            }
        }
        footer()
    }
}
