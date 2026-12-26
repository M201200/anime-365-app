package io.github.m201200.anime365.tv.catalog

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.tv.material3.Icon
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import io.github.m201200.anime365.core.CatalogFilters
import io.github.m201200.anime365.core.api.ApiException
import io.github.m201200.anime365.core.api.Series
import io.github.m201200.anime365.shared.AppServices
import io.github.m201200.anime365.shared.R
import io.github.m201200.anime365.shared.catalog.CatalogViewModel
import io.github.m201200.anime365.shared.catalog.activeFilters
import io.github.m201200.anime365.shared.errorText
import io.github.m201200.anime365.shared.loading.LoadState
import io.github.m201200.anime365.shared.rememberPulse
import io.github.m201200.anime365.tv.components.CardGrid
import io.github.m201200.anime365.tv.components.GRID_COLUMNS
import io.github.m201200.anime365.tv.components.InputFrame
import io.github.m201200.anime365.tv.components.Loaded
import io.github.m201200.anime365.tv.components.Message
import io.github.m201200.anime365.tv.components.MessageWithButton
import io.github.m201200.anime365.tv.components.PlainButton
import io.github.m201200.anime365.tv.components.PosterCardSkeleton
import io.github.m201200.anime365.tv.components.SectionTitle
import io.github.m201200.anime365.tv.components.SeriesPosterCard
import io.github.m201200.anime365.tv.components.SkeletonGrid
import io.github.m201200.anime365.tv.components.contentEnd
import io.github.m201200.anime365.tv.components.contentStart
import io.github.m201200.anime365.tv.components.ghostButtonColors
import io.github.m201200.anime365.tv.components.screenEdge

private const val CARDS_LEFT_TO_LOAD_MORE = GRID_COLUMNS * 2
private val controlHeight = 40.dp
private val searchWidth = 280.dp

@Composable
fun CatalogScreen(
    services: AppServices,
    onSeries: (Int) -> Unit,
    initialFilters: CatalogFilters = CatalogFilters(),
) {
    val model = viewModel { CatalogViewModel(services, initialFilters, createSavedStateHandle()) }
    val pages = model.pages
    var isFilterPanelOpen by remember { mutableStateOf(false) }

    CatalogContent(
        query = model.query,
        filters = model.filters,
        series = model.series,
        isLoading = pages.isLoading,
        isComplete = pages.isComplete,
        isPaused = model.isPaused,
        error = pages.error,
        loadedCount = pages.items.size,
        onType = model::type,
        onOpenFilters = { isFilterPanelOpen = true },
        onLoadMore = model::loadMore,
        onSearchFurther = model::searchFurther,
        onRetry = { pages.retry() },
        onSeries = onSeries,
    )
    if (isFilterPanelOpen) {
        FilterPanel(model.filters, services.session.isSignedIn, model::filter) { isFilterPanelOpen = false }
    }
}

@Composable
internal fun CatalogContent(
    query: String,
    filters: CatalogFilters,
    series: List<Series>,
    isLoading: Boolean,
    isComplete: Boolean,
    isPaused: Boolean,
    error: ApiException?,
    loadedCount: Int,
    onType: (String) -> Unit,
    onOpenFilters: () -> Unit,
    onLoadMore: () -> Unit,
    onSearchFurther: () -> Unit,
    onRetry: () -> Unit,
    onSeries: (Int) -> Unit,
) {
    val resultsFocus = remember { FocusRequester() }
    val state = when {
        series.isNotEmpty() -> LoadState.Ready(series)
        error != null -> LoadState.Failed(error)
        isComplete || isPaused -> LoadState.Ready(series)
        else -> LoadState.Loading
    }
    if (series.isEmpty()) LaunchedEffect(loadedCount, isLoading) { onLoadMore() }

    Column(Modifier.fillMaxSize().focusRestorer(resultsFocus).focusGroup().padding(top = screenEdge)) {
        CatalogHeader(query, filters, onType, onOpenFilters)
        Loaded(
            state,
            onRetry,
            loading = { SkeletonGrid() },
            modifier = Modifier.weight(1f).focusRequester(resultsFocus),
        ) { found ->
            val messageModifier = Modifier.padding(start = contentStart, top = 8.dp)
            when {
                found.isNotEmpty() ->
                    ResultGrid(
                        series = found,
                        isLoading = isLoading,
                        isPaused = isPaused,
                        error = error,
                        loadedCount = loadedCount,
                        onLoadMore = onLoadMore,
                        onSearchFurther = onSearchFurther,
                        onRetry = onRetry,
                        onSeries = onSeries,
                    )

                isPaused -> MessageWithButton(
                    stringResource(R.string.nothing_found),
                    stringResource(R.string.search_further),
                    onSearchFurther,
                    messageModifier,
                )

                else -> Message(stringResource(R.string.nothing_found), messageModifier)
            }
        }
    }
}

@Composable
private fun CatalogHeader(
    query: String,
    filters: CatalogFilters,
    onType: (String) -> Unit,
    onOpenFilters: () -> Unit,
) {
    val active = activeFilters(filters)
    Row(
        Modifier.padding(start = contentStart, end = contentEnd, bottom = 8.dp),
        Arrangement.spacedBy(16.dp),
        Alignment.CenterVertically,
    ) {
        SectionTitle(rememberVectorPainter(Icons.Default.Search), stringResource(R.string.tab_catalog))
        SearchField(query, onType)
        PlainButton(
            onOpenFilters,
            Modifier.height(controlHeight),
            colors = ghostButtonColors(),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.border),
        ) {
            Text(
                if (active.isEmpty()) {
                    stringResource(R.string.filters)
                } else {
                    stringResource(R.string.filters_count, active.size)
                },
            )
        }
        Text(
            active.joinToString(" · ") { it.title },
            Modifier.weight(1f),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun SearchField(query: String, onType: (String) -> Unit) {
    val focusManager = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    val text = rememberTextFieldState(query)
    var isTyping by remember { mutableStateOf(false) }
    val colors = MaterialTheme.colorScheme
    val textStyle = MaterialTheme.typography.bodyMedium
    LaunchedEffect(text, onType) { snapshotFlow { text.text.toString() }.collect(onType) }

    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        InputFrame(
            isTyping = isTyping,
            onTypingChange = { isTyping = it },
            frameModifier = Modifier.width(searchWidth).height(controlHeight),
            field = { modifier, decorator ->
                BasicTextField(
                    text,
                    modifier,
                    textStyle = textStyle.copy(color = colors.onSurface),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search, showKeyboardOnFocus = isTyping),
                    onKeyboardAction = { keyboard?.hide() },
                    lineLimits = TextFieldLineLimits.SingleLine,
                    cursorBrush = SolidColor(colors.primary),
                    decorator = decorator,
                )
            },
        ) { innerField ->
            Box(Modifier.padding(horizontal = 12.dp)) {
                if (text.text.isEmpty()) {
                    Text(stringResource(R.string.search_hint), color = colors.onSurfaceVariant, style = textStyle)
                }
                innerField()
            }
        }
        if (text.text.isNotEmpty()) {
            PlainButton(
                onClick = {
                    focusManager.moveFocus(FocusDirection.Left)
                    text.clearText()
                },
                modifier = Modifier.size(controlHeight),
                colors = ghostButtonColors(),
                contentPadding = PaddingValues(10.dp),
            ) { Icon(Icons.Default.Clear, stringResource(R.string.search_clear), Modifier.size(20.dp)) }
        }
    }
}

@Composable
private fun ResultGrid(
    series: List<Series>,
    isLoading: Boolean,
    isPaused: Boolean,
    error: ApiException?,
    loadedCount: Int,
    onLoadMore: () -> Unit,
    onSearchFurther: () -> Unit,
    onRetry: () -> Unit,
    onSeries: (Int) -> Unit,
) {
    val focusManager = LocalFocusManager.current
    val pulse = if (isLoading) rememberPulse() else null
    var focusedCard by remember { mutableIntStateOf(0) }
    val isNearEnd = focusedCard >= series.size - CARDS_LEFT_TO_LOAD_MORE

    fun leaveFooter(action: () -> Unit) {
        focusManager.moveFocus(FocusDirection.Up)
        action()
    }

    LaunchedEffect(isNearEnd, loadedCount, isLoading) { if (isNearEnd) onLoadMore() }
    CardGrid(
        items = series,
        onFocus = { focusedCard = it },
        footer = {
            if (pulse != null) {
                items(GRID_COLUMNS) {
                    PosterCardSkeleton(
                        isFocusable = false,
                        Modifier.graphicsLayer { alpha = pulse.value },
                    )
                }
            } else if (error != null) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    MessageWithButton(
                        stringResource(errorText(error)),
                        stringResource(R.string.retry),
                        { leaveFooter(onRetry) },
                    )
                }
            } else if (isPaused) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Row {
                        PlainButton({ leaveFooter(onSearchFurther) }) {
                            Text(stringResource(R.string.search_further))
                        }
                    }
                }
            }
        },
    ) { item, modifier -> SeriesPosterCard(item, onSeries, modifier) }
}
