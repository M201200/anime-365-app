package io.github.m201200.anime365.tv.home

import androidx.annotation.StringRes
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import io.github.m201200.anime365.shared.loading.LoadState
import io.github.m201200.anime365.tv.components.Loaded
import io.github.m201200.anime365.tv.components.Message
import io.github.m201200.anime365.tv.components.PosterCardSkeleton

private const val SKELETON_COUNT = 8
private val rowPadding = PaddingValues(start = 8.dp, end = 48.dp)
private val cardSpacing = Arrangement.spacedBy(16.dp)

@Composable
fun <T> HomeRow(
    @StringRes title: Int,
    state: LoadState<List<T>>,
    @StringRes emptyText: Int,
    detailLines: Int,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
    card: @Composable (T, Modifier) -> Unit,
) {
    var lastCard by rememberSaveable { mutableIntStateOf(-1) }
    val lastCardFocus = remember { FocusRequester() }
    Column(modifier, Arrangement.spacedBy(12.dp)) {
        Text(stringResource(title), Modifier.padding(start = 8.dp), style = MaterialTheme.typography.titleLarge)
        Loaded(state, onRetry, loading = { SkeletonRow(detailLines) }) { items ->
            if (items.isEmpty()) {
                Message(stringResource(emptyText), Modifier.padding(start = 8.dp))
            } else {
                LazyRow(
                    Modifier.focusRestorer(if (lastCard < 0) FocusRequester.Default else lastCardFocus),
                    contentPadding = rowPadding,
                    horizontalArrangement = cardSpacing,
                ) {
                    itemsIndexed(items) { index, item ->
                        val cardModifier = Modifier.onFocusChanged { if (it.hasFocus) lastCard = index }
                        card(item, if (index == lastCard) cardModifier.focusRequester(lastCardFocus) else cardModifier)
                    }
                }
            }
        }
    }
}

@Composable
private fun SkeletonRow(detailLines: Int) {
    val pulse = rememberInfiniteTransition(label = "skeleton").animateFloat(
        initialValue = 1f,
        targetValue = 0.5f,
        animationSpec = infiniteRepeatable(tween(durationMillis = 800), RepeatMode.Reverse),
        label = "skeleton alpha",
    )
    LazyRow(
        Modifier.graphicsLayer { alpha = pulse.value },
        contentPadding = rowPadding,
        horizontalArrangement = cardSpacing,
        userScrollEnabled = false,
    ) {
        items(SKELETON_COUNT) { PosterCardSkeleton(detailLines, isFocusable = it == 0) }
    }
}
