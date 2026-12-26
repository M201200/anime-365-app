package io.github.m201200.anime365.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.m201200.anime365.core.api.Genre
import io.github.m201200.anime365.shared.R
import io.github.m201200.anime365.shared.genreIcon

@Composable
internal fun genreIconSize(): Dp = if (isTabletSize()) 20.dp else 16.dp

@Composable
fun GenreIcons(genres: List<Genre>, modifier: Modifier = Modifier) {
    val (named, known) = genres.partition { genreIcon(it.id) == R.drawable.genre_other }
    Row(modifier, Arrangement.spacedBy(6.dp), Alignment.CenterVertically) {
        FlowRow(
            Modifier.weight(1f, fill = false),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            maxLines = 1,
        ) {
            known.forEach { genre ->
                Icon(
                    painterResource(genreIcon(genre.id)),
                    genre.title,
                    Modifier.size(genreIconSize()),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        if (named.isNotEmpty()) {
            Text(
                named.joinToString { it.title },
                Modifier.widthIn(max = 64.dp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }
}
