package io.github.m201200.anime365.tv.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import androidx.tv.material3.MaterialTheme
import io.github.m201200.anime365.shared.TextSkeleton
import io.github.m201200.anime365.shared.rememberPulse

private const val ROW_CARDS = 6
private const val GRID_CARDS = GRID_COLUMNS * 3

@Composable
fun SkeletonRow() {
    val pulse = rememberPulse()
    LazyRow(
        Modifier.graphicsLayer { alpha = pulse.value },
        contentPadding = PaddingValues(start = contentStart, end = contentEnd),
        horizontalArrangement = Arrangement.spacedBy(cardSpacing),
        userScrollEnabled = false,
    ) {
        items(ROW_CARDS) { PosterCardSkeleton(isFocusable = it == 0, Modifier.width(cardWidth)) }
    }
}

@Composable
fun SkeletonGrid(hasGroups: Boolean = false) {
    val pulse = rememberPulse()
    LazyVerticalGrid(
        GridCells.Fixed(GRID_COLUMNS),
        Modifier.graphicsLayer { alpha = pulse.value }.fillMaxSize(),
        contentPadding = gridPadding,
        verticalArrangement = Arrangement.spacedBy(gridRowSpacing),
        horizontalArrangement = Arrangement.spacedBy(cardSpacing),
        userScrollEnabled = false,
    ) {
        if (hasGroups) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Box { TextSkeleton(MaterialTheme.typography.titleMedium, Modifier.width(144.dp)) }
            }
        }
        items(GRID_CARDS) { PosterCardSkeleton(isFocusable = it == 0) }
    }
}

@Composable
internal fun PosterCardSkeleton(isFocusable: Boolean, modifier: Modifier = Modifier) {
    val blockModifier = modifier
        .fillMaxWidth()
        .aspectRatio(POSTER_RATIO)
        .background(MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.shapes.small)
    val lines: @Composable BoxScope.() -> Unit = {
        Column(Modifier.align(Alignment.BottomStart).padding(8.dp), Arrangement.spacedBy(2.dp)) {
            TextSkeleton(MaterialTheme.typography.bodyMedium, Modifier.fillMaxWidth(0.9f))
            TextSkeleton(MaterialTheme.typography.bodySmall, Modifier.fillMaxWidth(0.6f))
            TextSkeleton(MaterialTheme.typography.bodySmall, Modifier.fillMaxWidth(0.75f))
        }
    }
    if (isFocusable) FocusableBox(blockModifier, lines) else Box(blockModifier, content = lines)
}
