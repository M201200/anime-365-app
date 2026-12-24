package io.github.m201200.anime365.catalog

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.m201200.anime365.core.api.genres
import io.github.m201200.anime365.shared.R
import io.github.m201200.anime365.shared.genreIcon
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun GenreSheet(initial: Set<Int>, onApply: (Set<Int>) -> Unit, onDismiss: () -> Unit) {
    val scope = rememberCoroutineScope()
    val sheet = rememberBottomSheetState(SheetValue.Hidden, setOf(SheetValue.Hidden, SheetValue.Expanded))
    val apply: (Set<Int>) -> Unit = { ids ->
        onApply(ids)
        scope.launch { sheet.hide() }.invokeOnCompletion { onDismiss() }
    }
    ModalBottomSheet(onDismiss, sheetState = sheet) { GenrePicker(initial, apply) }
}

@Composable
internal fun GenrePicker(initial: Set<Int>, onApply: (Set<Int>) -> Unit) {
    var selected by remember { mutableStateOf(initial) }
    Column(Modifier.padding(horizontal = 16.dp)) {
        FlowRow(
            Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            genres.forEach { genre ->
                val isSelected = genre.id in selected
                FilterChip(
                    selected = isSelected,
                    onClick = { selected = if (isSelected) selected - genre.id else selected + genre.id },
                    label = { Text(genre.title) },
                    leadingIcon = {
                        Icon(
                            painterResource(genreIcon(genre.id)),
                            contentDescription = null,
                            Modifier.size(FilterChipDefaults.IconSize),
                        )
                    },
                )
            }
        }
        Row(
            Modifier.fillMaxWidth().padding(vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            TextButton({ onApply(emptySet()) }, Modifier.weight(1f)) {
                Text(stringResource(R.string.search_genres_reset))
            }
            Button({ onApply(selected) }, Modifier.weight(1f)) {
                Text(stringResource(R.string.search_genres_apply))
            }
        }
    }
}
