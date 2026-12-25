package io.github.m201200.anime365.home

import androidx.annotation.StringRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.IconToggleButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.m201200.anime365.components.Loaded
import io.github.m201200.anime365.components.MessageBox
import io.github.m201200.anime365.components.Skeleton
import io.github.m201200.anime365.components.ViewToggle
import io.github.m201200.anime365.components.isTabletSize
import io.github.m201200.anime365.shared.R
import io.github.m201200.anime365.shared.TextSkeleton
import io.github.m201200.anime365.shared.loading.LoadState
import io.github.m201200.anime365.shared.rememberPulse
import kotlinx.coroutines.launch

private const val VISIBLE_PAGE_NUMBERS = 5
private val sectionPadding = 12.dp
private val cardSpacing = 12.dp
private val pageBarSpacing = 6.dp
private val posterCardWidth = 96.dp
private val tabletPosterCardWidth = 140.dp
private val episodeCardWidth = 300.dp

@Composable
internal fun <T> PagedSection(
    @StringRes title: Int,
    state: LoadState<List<T>>,
    @StringRes emptyText: Int,
    isCollapsed: Boolean,
    onToggle: () -> Unit,
    onRetry: () -> Unit,
    rows: Int,
    isCards: Boolean,
    onToggleView: () -> Unit,
    cardSkeleton: @Composable (Modifier) -> Unit,
    hasTopPageBar: Boolean = false,
    groupTitle: ((T) -> String)? = null,
    card: @Composable (T, Modifier) -> Unit,
) {
    var selectedPage by rememberSaveable { mutableIntStateOf(0) }

    Surface(
        Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Column {
            SectionHeader(title, isCollapsed, onToggle) {
                ViewToggle(isCards) {
                    selectedPage = 0
                    onToggleView()
                }
            }
            if (isCollapsed) return@Column
            val statusModifier = Modifier.fillMaxWidth().heightIn(min = 160.dp)
            Loaded(
                state,
                onRetry,
                statusModifier,
                loading = { SectionSkeleton(rows, isCards, hasTopPageBar, groupTitle != null, cardSkeleton) },
            ) { items ->
                if (items.isEmpty()) {
                    MessageBox(stringResource(emptyText), Modifier.fillMaxWidth())
                    return@Loaded
                }
                BoxWithConstraints(Modifier.fillMaxWidth().padding(bottom = sectionPadding)) {
                    val columns = columnCount(maxWidth, isCards)
                    val pages = gridPages(items, columns, rows, groupTitle ?: { "" })
                    key(isCards) {
                        val pagerState = rememberPagerState(selectedPage.coerceAtMost(pages.lastIndex)) { pages.size }
                        val scope = rememberCoroutineScope()
                        val onPage: (Int) -> Unit = { page -> scope.launch { pagerState.animateScrollToPage(page) } }
                        LaunchedEffect(pagerState.currentPage) { selectedPage = pagerState.currentPage }
                        Column(verticalArrangement = Arrangement.spacedBy(pageBarSpacing)) {
                            if (hasTopPageBar && pages.size > 1) PageBar(pagerState.targetPage, pages.size, onPage)
                            HorizontalPager(pagerState, verticalAlignment = Alignment.Top) { page ->
                                Column(
                                    Modifier.padding(horizontal = sectionPadding),
                                    Arrangement.spacedBy(cardSpacing),
                                ) {
                                    pages[page].forEach { (title, cardRows) ->
                                        if (title.isNotEmpty()) {
                                            GroupHeader {
                                                Text(
                                                    title,
                                                    color = MaterialTheme.colorScheme.primary,
                                                    style = MaterialTheme.typography.titleMedium,
                                                )
                                            }
                                        }
                                        cardRows.forEach { CardRow(it, columns, card) }
                                    }
                                }
                            }
                            if (pages.size > 1) PageBar(pagerState.targetPage, pages.size, onPage)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionSkeleton(
    rows: Int,
    isCards: Boolean,
    hasTopPageBar: Boolean,
    hasGroups: Boolean,
    cardSkeleton: @Composable (Modifier) -> Unit,
) {
    val pulse = rememberPulse()
    BoxWithConstraints(Modifier.fillMaxWidth().padding(bottom = sectionPadding)) {
        val columns = columnCount(maxWidth, isCards)
        Column(Modifier.graphicsLayer { alpha = pulse.value }, Arrangement.spacedBy(pageBarSpacing)) {
            if (hasTopPageBar) PageBarSkeleton()
            Column(Modifier.padding(horizontal = sectionPadding), Arrangement.spacedBy(cardSpacing)) {
                if (hasGroups) {
                    GroupHeader { TextSkeleton(MaterialTheme.typography.titleMedium, Modifier.width(140.dp)) }
                }
                repeat(rows) {
                    Row(horizontalArrangement = Arrangement.spacedBy(cardSpacing)) {
                        repeat(columns) { cardSkeleton(Modifier.weight(1f)) }
                    }
                }
            }
            PageBarSkeleton()
        }
    }
}

@Composable
private fun PageBarSkeleton() {
    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), Arrangement.Center) {
        repeat(VISIBLE_PAGE_NUMBERS + 2) { Skeleton(Modifier.padding(4.dp).size(40.dp)) }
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

@Composable
private fun GroupHeader(title: @Composable () -> Unit) {
    Column(Modifier.padding(top = 8.dp), Arrangement.spacedBy(8.dp)) {
        title()
        HorizontalDivider()
    }
}

@Composable
private fun <T> CardRow(items: List<T>, columns: Int, card: @Composable (T, Modifier) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(cardSpacing)) {
        items.forEach { card(it, Modifier.weight(1f)) }
        repeat(columns - items.size) { Spacer(Modifier.weight(1f)) }
    }
}

@Composable
private fun PageBar(page: Int, pageCount: Int, onPage: (Int) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), Arrangement.Center, Alignment.CenterVertically) {
        IconButton({ onPage(page - 1) }, enabled = page > 0, shape = MaterialTheme.shapes.small) {
            Icon(Icons.AutoMirrored.Default.KeyboardArrowLeft, stringResource(R.string.page_previous))
        }
        visiblePages(page, pageCount).forEach { number ->
            IconToggleButton(
                checked = number == page,
                onCheckedChange = { onPage(number) },
                colors = IconButtonDefaults.iconToggleButtonColors(
                    checkedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                    checkedContentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                ),
                shape = MaterialTheme.shapes.small,
            ) {
                Text("${number + 1}", style = MaterialTheme.typography.labelLarge)
            }
        }
        IconButton({ onPage(page + 1) }, enabled = page < pageCount - 1, shape = MaterialTheme.shapes.small) {
            Icon(Icons.AutoMirrored.Default.KeyboardArrowRight, stringResource(R.string.page_next))
        }
    }
}

@Composable
private fun columnCount(sectionWidth: Dp, isCards: Boolean): Int {
    val gridWidth = sectionWidth - sectionPadding * 2
    val minCardWidth = when {
        !isCards -> episodeCardWidth
        isTabletSize() -> tabletPosterCardWidth
        else -> posterCardWidth
    }
    return ((gridWidth + cardSpacing) / (minCardWidth + cardSpacing)).toInt().coerceAtLeast(1)
}

internal fun <T> gridPages(
    items: List<T>,
    columns: Int,
    rows: Int,
    groupTitle: (T) -> String,
): List<Map<String, List<List<T>>>> =
    items
        .groupBy(groupTitle)
        .flatMap { (title, group) -> group.chunked(columns).map { title to it } }
        .chunked(rows) { page -> page.groupBy({ it.first }, { it.second }) }

internal fun visiblePages(page: Int, pageCount: Int): IntRange {
    val first = (page - VISIBLE_PAGE_NUMBERS / 2).coerceIn(0, (pageCount - VISIBLE_PAGE_NUMBERS).coerceAtLeast(0))
    return first until minOf(first + VISIBLE_PAGE_NUMBERS, pageCount)
}
