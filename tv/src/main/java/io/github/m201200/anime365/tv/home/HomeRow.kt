package io.github.m201200.anime365.tv.home

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Icon
import androidx.tv.material3.LocalContentColor
import androidx.tv.material3.MaterialTheme
import io.github.m201200.anime365.shared.loading.LoadState
import io.github.m201200.anime365.tv.components.Loaded
import io.github.m201200.anime365.tv.components.Message
import io.github.m201200.anime365.tv.components.PlainButton
import io.github.m201200.anime365.tv.components.SectionTitle
import io.github.m201200.anime365.tv.components.SkeletonRow
import io.github.m201200.anime365.tv.components.cardSpacing
import io.github.m201200.anime365.tv.components.cardWidth
import io.github.m201200.anime365.tv.components.contentEnd
import io.github.m201200.anime365.tv.components.contentStart
import io.github.m201200.anime365.tv.components.ghostButtonColors

private val headerHeight = 48.dp
private val buttonHeight = 40.dp

class RowFocus {
    val button = FocusRequester()
    val cards = FocusRequester()
}

@Composable
fun <T> HomeRow(
    @DrawableRes icon: Int,
    @StringRes title: Int,
    state: LoadState<List<T>>,
    @StringRes emptyText: Int,
    focus: RowFocus,
    focusAbove: RowFocus?,
    focusBelow: RowFocus?,
    onFocus: (isButton: Boolean) -> Unit,
    onRetry: () -> Unit,
    onOpenList: () -> Unit,
    card: @Composable (T, Modifier) -> Unit,
) {
    val hasCards = state is LoadState.Ready && state.value.isNotEmpty()
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Box(Modifier.height(headerHeight), contentAlignment = Alignment.CenterStart) {
            if (hasCards) {
                var isFocused by remember { mutableStateOf(false) }
                val scheme = MaterialTheme.colorScheme
                PlainButton(
                    onOpenList,
                    Modifier
                        .padding(start = contentStart / 2)
                        .height(buttonHeight)
                        .focusRequester(focus.button)
                        .onFocusChanged {
                            isFocused = it.isFocused
                            if (it.isFocused) onFocus(true)
                        }
                        .focusProperties {
                            up = focusAbove?.cards ?: FocusRequester.Default
                            down = focus.cards
                        },
                    colors = ghostButtonColors(),
                    focusedScale = 1f,
                    contentPadding = PaddingValues(start = contentStart / 2, end = 4.dp),
                ) {
                    SectionTitle(
                        painterResource(icon),
                        stringResource(title),
                        iconColor = if (isFocused) scheme.primaryContainer else scheme.primary,
                    )
                    Icon(
                        Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = null,
                        Modifier.padding(start = 4.dp).size(24.dp),
                        tint = if (isFocused) LocalContentColor.current else scheme.onSurfaceVariant,
                    )
                }
            } else {
                SectionTitle(painterResource(icon), stringResource(title), Modifier.padding(start = contentStart))
            }
        }
        Loaded(
            state,
            onRetry,
            loading = { SkeletonRow() },
            modifier = Modifier.focusRequester(focus.cards).onFocusChanged { if (it.hasFocus) onFocus(false) },
        ) { items ->
            if (items.isEmpty()) {
                Message(stringResource(emptyText), Modifier.padding(start = contentStart))
            } else {
                CardRow(items, focus.button, focusBelow?.cards ?: FocusRequester.Default, card)
            }
        }
    }
}

@Composable
private fun <T> CardRow(
    items: List<T>,
    focusUp: FocusRequester,
    focusDown: FocusRequester,
    card: @Composable (T, Modifier) -> Unit,
) {
    var lastCard by rememberSaveable { mutableIntStateOf(0) }
    val lastCardFocus = remember { FocusRequester() }
    LazyRow(
        Modifier.focusRestorer(lastCardFocus),
        contentPadding = PaddingValues(start = contentStart, end = contentEnd),
        horizontalArrangement = Arrangement.spacedBy(cardSpacing),
    ) {
        itemsIndexed(items) { index, item ->
            val cardModifier = Modifier
                .width(cardWidth)
                .onFocusChanged { if (it.hasFocus) lastCard = index }
                .focusProperties {
                    up = focusUp
                    down = focusDown
                }
            val isLastCard = index == lastCard.coerceAtMost(items.lastIndex)
            card(item, if (isLastCard) cardModifier.focusRequester(lastCardFocus) else cardModifier)
        }
    }
}
