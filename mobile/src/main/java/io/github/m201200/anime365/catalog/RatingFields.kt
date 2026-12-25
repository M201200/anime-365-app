package io.github.m201200.anime365.catalog

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import io.github.m201200.anime365.core.CatalogFilters
import io.github.m201200.anime365.shared.R
import io.github.m201200.anime365.shared.catalog.ratingNumber

private val typedRating = Regex("(10([.,]0?)?|[1-9]([.,][0-9]?)?)?")

@Composable
internal fun RatingFields(filters: CatalogFilters, onChange: (CatalogFilters) -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        RatingField(filters.minRating, R.string.filter_rating_min, ImeAction.Next, Modifier.weight(1f)) {
            onChange(filters.copy(minRating = it))
        }
        RatingField(filters.maxRating, R.string.filter_rating_max, ImeAction.Done, Modifier.weight(1f)) {
            onChange(filters.copy(maxRating = it))
        }
    }
}

@Composable
private fun RatingField(
    rating: Double?,
    label: Int,
    imeAction: ImeAction,
    modifier: Modifier,
    onChange: (Double?) -> Unit,
) {
    val focus = LocalFocusManager.current
    var typed by remember { mutableStateOf("") }
    OutlinedTextField(
        if (parseRating(typed) == rating) typed else rating?.let(::ratingNumber).orEmpty(),
        { text ->
            if (typedRating.matches(text)) {
                typed = text
                onChange(parseRating(text))
            }
        },
        modifier,
        label = { Text(stringResource(label)) },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = imeAction),
        keyboardActions = KeyboardActions(onDone = { focus.clearFocus() }),
        singleLine = true,
    )
}

private fun parseRating(text: String): Double? = text.replace(',', '.').toDoubleOrNull()
