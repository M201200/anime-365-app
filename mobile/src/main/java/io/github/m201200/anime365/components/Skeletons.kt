package io.github.m201200.anime365.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.m201200.anime365.shared.TextSkeleton

@Composable
fun Skeleton(modifier: Modifier = Modifier, shape: Shape = MaterialTheme.shapes.small) {
    Spacer(modifier.background(MaterialTheme.colorScheme.surfaceContainerHighest, shape))
}

@Composable
fun PosterCardSkeleton(modifier: Modifier = Modifier, hasExtra: Boolean = false, hasGenres: Boolean = false) {
    val titleStyle = MaterialTheme.typography.titleSmall.copy(lineHeight = 18.sp)
    val textStyle = MaterialTheme.typography.bodySmall
    Column(modifier) {
        Box(contentAlignment = Alignment.BottomStart) {
            Skeleton(Modifier.fillMaxWidth().aspectRatio(POSTER_RATIO))
            Column(Modifier.padding(6.dp)) {
                TextSkeleton(titleStyle, Modifier.fillMaxWidth(0.9f))
                TextSkeleton(titleStyle, Modifier.fillMaxWidth(0.6f))
            }
        }
        TextSkeleton(textStyle, Modifier.padding(top = 6.dp, bottom = 4.dp).fillMaxWidth(0.6f))
        if (hasExtra) TextSkeleton(textStyle, Modifier.padding(bottom = 4.dp).fillMaxWidth(0.8f))
        if (hasGenres) {
            Row(Modifier.padding(bottom = 4.dp), Arrangement.spacedBy(6.dp)) {
                repeat(3) { Skeleton(Modifier.size(genreIconSize())) }
            }
        }
    }
}

@Composable
fun RowCardSkeleton(
    posterWidth: Dp,
    modifier: Modifier = Modifier,
    lineSpacing: Dp = 0.dp,
    lines: @Composable ColumnScope.() -> Unit,
) {
    Row(modifier, Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
        Skeleton(Modifier.width(posterWidth).aspectRatio(POSTER_RATIO))
        Column(Modifier.weight(1f), Arrangement.spacedBy(lineSpacing), content = lines)
    }
}

@Composable
fun EpisodeCardSkeleton(modifier: Modifier = Modifier) {
    RowCardSkeleton(episodePosterWidth, modifier) {
        TextSkeleton(MaterialTheme.typography.bodyMedium, Modifier.fillMaxWidth(0.8f))
        TextSkeleton(MaterialTheme.typography.bodySmall, Modifier.fillMaxWidth(0.6f))
        TextSkeleton(MaterialTheme.typography.labelLarge, Modifier.fillMaxWidth(0.5f))
    }
}

@Composable
fun SeriesCardSkeleton(modifier: Modifier = Modifier) {
    RowCardSkeleton(seriesPosterWidth, modifier, lineSpacing = 2.dp) {
        TextSkeleton(MaterialTheme.typography.bodyMedium, Modifier.fillMaxWidth(0.8f))
        TextSkeleton(MaterialTheme.typography.bodySmall, Modifier.fillMaxWidth(0.6f))
        TextSkeleton(MaterialTheme.typography.labelLarge, Modifier.fillMaxWidth(0.7f))
        TextSkeleton(MaterialTheme.typography.bodySmall, Modifier.fillMaxWidth(0.9f))
    }
}
