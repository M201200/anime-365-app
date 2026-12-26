package io.github.m201200.anime365.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import io.github.m201200.anime365.core.api.Genre
import io.github.m201200.anime365.core.api.Series
import io.github.m201200.anime365.shared.Palette
import io.github.m201200.anime365.shared.displayTitle
import io.github.m201200.anime365.shared.originalTitle
import io.github.m201200.anime365.shared.rating
import io.github.m201200.anime365.shared.withColoredStars

internal const val POSTER_RATIO = 0.707f
internal val episodePosterWidth = 56.dp
internal val seriesPosterWidth = 72.dp
private val titleShade = Brush.verticalGradient(
    0f to Color.Transparent,
    0.33f to Color.Black.copy(alpha = 0.7f),
    1f to Color.Black.copy(alpha = 0.9f),
)

internal val LocalPosterAttempt = compositionLocalOf { 0 }

@Composable
fun Poster(url: String, modifier: Modifier = Modifier, fullUrl: String = url) {
    var hasFailed by remember(url, fullUrl) { mutableStateOf(false) }
    Surface(
        modifier.aspectRatio(POSTER_RATIO),
        shape = MaterialTheme.shapes.small,
        color = MaterialTheme.colorScheme.surfaceVariant,
    ) {
        key(if (hasFailed) LocalPosterAttempt.current else 0) {
            AsyncImage(
                if (hasFailed) fullUrl else url,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                onError = { hasFailed = true },
            )
        }
    }
}

@Composable
fun PosterCard(
    posterUrl: String,
    title: String,
    details: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    extra: String = "",
    genres: List<Genre> = emptyList(),
    fullPosterUrl: String = posterUrl,
) {
    Column(modifier.clip(MaterialTheme.shapes.small).clickable(onClick = onClick)) {
        Box(
            Modifier
                .clip(MaterialTheme.shapes.small)
                .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen),
        ) {
            Poster(posterUrl, Modifier.fillMaxWidth(), fullPosterUrl)
            Text(
                title,
                Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .background(titleShade)
                    .padding(start = 6.dp, top = 24.dp, end = 6.dp, bottom = 6.dp),
                color = Palette.text,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                lineHeight = 18.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.titleSmall,
            )
        }
        Text(
            withColoredStars(details),
            Modifier.padding(top = 6.dp, bottom = 4.dp),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (extra.isNotEmpty()) {
            Text(
                extra,
                Modifier.padding(bottom = 4.dp),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (genres.isNotEmpty()) GenreIcons(genres, Modifier.padding(bottom = 4.dp))
    }
}

@Composable
fun EpisodeCard(
    posterUrl: String,
    title: String,
    originalTitle: String,
    details: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    fullPosterUrl: String = posterUrl,
) {
    Row(
        modifier.clip(MaterialTheme.shapes.small).clickable(onClick = onClick),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Poster(posterUrl, Modifier.width(episodePosterWidth), fullPosterUrl)
        Column {
            Text(
                title,
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (originalTitle.isNotEmpty()) {
                Text(
                    originalTitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(
                details,
                style = MaterialTheme.typography.labelLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
fun SeriesCard(series: Series, onClick: () -> Unit, modifier: Modifier = Modifier, genreLines: Int = 2) {
    val details = listOfNotNull(series.rating?.let { "★ $it" }, series.typeTitle, series.season)
    Row(
        modifier.clip(MaterialTheme.shapes.small).clickable(onClick = onClick),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Poster(series.posterUrlSmall, Modifier.width(seriesPosterWidth), series.posterUrl)
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                series.displayTitle,
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (series.originalTitle.isNotEmpty()) {
                Text(
                    series.originalTitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(
                withColoredStars(details.filter { it.isNotEmpty() }.joinToString(" · ")),
                style = MaterialTheme.typography.labelLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                series.genres.joinToString { it.title },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = genreLines,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
