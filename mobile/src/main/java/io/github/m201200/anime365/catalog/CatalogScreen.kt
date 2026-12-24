package io.github.m201200.anime365.catalog

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import io.github.m201200.anime365.components.BorderButton
import io.github.m201200.anime365.components.PagerStatus
import io.github.m201200.anime365.components.PosterCard
import io.github.m201200.anime365.components.PosterCardSkeleton
import io.github.m201200.anime365.components.SeriesCard
import io.github.m201200.anime365.components.SeriesCardSkeleton
import io.github.m201200.anime365.core.CatalogFilters
import io.github.m201200.anime365.core.api.PAGE_SIZE
import io.github.m201200.anime365.core.api.Series
import io.github.m201200.anime365.shared.AppServices
import io.github.m201200.anime365.shared.R
import io.github.m201200.anime365.shared.catalog.CatalogViewModel
import io.github.m201200.anime365.shared.displayTitle
import io.github.m201200.anime365.shared.rating

@Composable
fun CatalogScreen(
    services: AppServices,
    onSeries: (Int) -> Unit,
    initialFilters: CatalogFilters = CatalogFilters(),
    onBack: (() -> Unit)? = null,
) {
    val model = viewModel { CatalogViewModel(services, initialFilters) }
    var isFilterSheetOpen by remember { mutableStateOf(false) }

    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        CatalogHeader(
            query = model.query,
            filters = model.filters,
            isCards = model.isShownAsCards,
            onType = model::type,
            onOpenFilters = { isFilterSheetOpen = true },
            onFilter = model::filter,
            onToggleView = model::toggleView,
            onBack = onBack,
        )
        SeriesGrid(model.series, model.isShownAsCards, model.pages.isLoading, onSeries) {
            LaunchedEffect(model.pages.items.size, model.pages.isLoading) { model.loadMore() }
            if (model.isPaused) {
                BorderButton(model::searchFurther, Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.search_further))
                }
            } else {
                PagerStatus(model.pages, model.series.isEmpty(), stringResource(R.string.nothing_found))
            }
        }
    }
    if (isFilterSheetOpen) {
        FilterSheet(model.filters, services.session.isSignedIn, model::filter) { isFilterSheetOpen = false }
    }
}

@Composable
internal fun CatalogHeader(
    query: String,
    filters: CatalogFilters,
    isCards: Boolean,
    onType: (String) -> Unit,
    onOpenFilters: () -> Unit,
    onFilter: (CatalogFilters) -> Unit,
    onToggleView: () -> Unit,
    onBack: (() -> Unit)? = null,
) {
    val focus = LocalFocusManager.current
    OutlinedTextField(
        query,
        onType,
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
        placeholder = { Text(stringResource(R.string.search_hint)) },
        leadingIcon = {
            if (onBack == null) {
                Icon(Icons.Default.Search, contentDescription = null)
            } else {
                IconButton(onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.back)) }
            }
        },
        trailingIcon = {
            if (query.isNotEmpty()) {
                IconButton({ onType("") }) { Icon(Icons.Default.Clear, stringResource(R.string.search_clear)) }
            }
        },
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions { focus.clearFocus() },
        singleLine = true,
    )
    FilterRow(
        filters = filters,
        isCards = isCards,
        onOpen = {
            focus.clearFocus()
            onOpenFilters()
        },
        onFilter = onFilter,
        onToggleView = onToggleView,
    )
}

@Composable
internal fun SeriesGrid(
    series: List<Series>,
    isCards: Boolean,
    isLoading: Boolean,
    onSeries: (Int) -> Unit,
    footer: @Composable () -> Unit,
) {
    LazyVerticalGrid(
        GridCells.Adaptive(if (isCards) 104.dp else 300.dp),
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        items(series, key = { it.id }) { item ->
            if (isCards) {
                val year = item.year.takeIf { it > 0 }
                PosterCard(
                    posterUrl = item.posterUrlSmall,
                    title = item.displayTitle,
                    details = listOfNotNull(item.rating?.let { "★ $it" }, year).joinToString(" · "),
                    onClick = { onSeries(item.id) },
                    fullPosterUrl = item.posterUrl,
                )
            } else {
                SeriesCard(item, onClick = { onSeries(item.id) })
            }
        }
        if (isLoading) items(PAGE_SIZE) { if (isCards) PosterCardSkeleton() else SeriesCardSkeleton() }
        item(span = { GridItemSpan(maxLineSpan) }) { Box(Modifier.navigationBarsPadding()) { footer() } }
    }
}
