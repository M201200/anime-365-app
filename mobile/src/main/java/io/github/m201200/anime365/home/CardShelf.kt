package io.github.m201200.anime365.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.ScrollableDefaults
import androidx.compose.foundation.gestures.snapping.SnapLayoutInfoProvider
import androidx.compose.foundation.gestures.snapping.SnapPosition
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.m201200.anime365.components.isTabletSize
import io.github.m201200.anime365.shared.R
import kotlin.math.abs
import kotlin.math.roundToInt

internal const val SHELF_SIZE = 24
private const val CARD_ROWS = 2
private const val LIST_ROWS = 3
private const val NEXT_CARD_SHARE = 0.3f
private const val NEXT_LIST_CARD_SHARE = 0.1f
internal val sectionPadding = 12.dp
internal val cardSpacing = 12.dp
internal val listCardMinWidth = 300.dp
private val shelfCardMinWidth = 88.dp
private val tabletShelfCardMinWidth = 140.dp
private val endCardWidth = 72.dp

@Composable
internal fun <T> CardShelf(
    items: List<T>,
    isCards: Boolean,
    onShowAll: (() -> Unit)?,
    modifier: Modifier = Modifier,
    card: @Composable (T, Modifier) -> Unit,
) {
    val rows = if (isCards) CARD_ROWS else LIST_ROWS
    val state = rememberLazyListState()
    val pull = rememberShelfPull(state, onOpen = { onShowAll?.invoke() })
    val minWidth = when {
        !isCards -> listCardMinWidth
        isTabletSize() -> tabletShelfCardMinWidth
        else -> shelfCardMinWidth
    }
    BoxWithConstraints(modifier.fillMaxWidth().padding(bottom = sectionPadding)) {
        val cardWidth = shelfCardWidth(maxWidth, minWidth, if (isCards) NEXT_CARD_SHARE else NEXT_LIST_CARD_SHARE)
        var tallestCard by remember(cardWidth) { mutableIntStateOf(0) }
        val cardHeight = with(LocalDensity.current) { tallestCard.toDp() }
        val shelfHeight = cardHeight * rows + cardSpacing * (rows - 1)
        LazyRow(
            Modifier
                .then(if (onShowAll != null) Modifier.nestedScroll(pull) else Modifier)
                .heightIn(min = shelfHeight),
            state,
            contentPadding = PaddingValues(horizontal = sectionPadding),
            horizontalArrangement = Arrangement.spacedBy(cardSpacing),
            flingBehavior = if (isCards) ScrollableDefaults.flingBehavior() else rememberColumnSnapping(state),
        ) {
            items(items.chunked(rows)) { column ->
                Column(
                    Modifier.width(cardWidth).graphicsLayer { translationX = -pull.distance },
                    Arrangement.spacedBy(cardSpacing),
                ) {
                    column.forEach {
                        card(
                            it,
                            Modifier
                                .onSizeChanged { size -> tallestCard = maxOf(tallestCard, size.height) }
                                .heightIn(min = cardHeight),
                        )
                    }
                }
            }
            if (onShowAll != null) {
                item {
                    EndCard(
                        isReady = pull.isReady,
                        onClick = onShowAll,
                        modifier = Modifier.layout { measurable, _ ->
                            val width = endCardWidth.roundToPx()
                            val stretch = pull.distance.roundToInt()
                            val height = shelfHeight.roundToPx()
                            val stretched = measurable.measure(Constraints.fixed(width + stretch, height))
                            layout(width, height) { stretched.place(-stretch, 0) }
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun EndCard(isReady: Boolean, onClick: () -> Unit, modifier: Modifier) {
    val color = if (isReady) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
    Column(
        modifier
            .clip(MaterialTheme.shapes.small)
            .background(MaterialTheme.colorScheme.surfaceContainerHighest)
            .clickable(onClick = onClick),
        Arrangement.spacedBy(8.dp, Alignment.CenterVertically),
        Alignment.CenterHorizontally,
    ) {
        Icon(Icons.AutoMirrored.Default.ArrowForward, contentDescription = null, tint = color)
        Text(
            stringResource(if (isReady) R.string.home_open else R.string.home_all),
            color = color,
            maxLines = 1,
            style = MaterialTheme.typography.labelLarge,
        )
    }
}

@Composable
private fun rememberColumnSnapping(state: LazyListState) = rememberSnapFlingBehavior(
    remember(state) {
        val columns = SnapLayoutInfoProvider(state, SnapPosition.Start)
        object : SnapLayoutInfoProvider by columns {
            override fun calculateSnapOffset(velocity: Float): Float {
                val toColumn = columns.calculateSnapOffset(velocity)
                val toEnd = distanceToEnd(state) ?: return toColumn
                return if (velocity >= 0 && toEnd < abs(toColumn)) toEnd else toColumn
            }
        }
    },
)

private fun distanceToEnd(state: LazyListState): Float? {
    val layout = state.layoutInfo
    val last = layout.visibleItemsInfo.lastOrNull()?.takeIf { it.index == layout.totalItemsCount - 1 } ?: return null
    return (last.offset + last.size + layout.afterContentPadding - layout.viewportEndOffset).toFloat()
}

internal fun shelfCardWidth(shelfWidth: Dp, minWidth: Dp, nextCardShare: Float): Dp {
    val width = shelfWidth - sectionPadding
    val wholeCards = ((width - minWidth * nextCardShare) / (minWidth + cardSpacing)).toInt().coerceAtLeast(1)
    return (width - cardSpacing * wholeCards) / (wholeCards + nextCardShare)
}
