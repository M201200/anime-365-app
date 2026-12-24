package io.github.m201200.anime365.tv.components

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Border
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.Icon
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import coil3.compose.AsyncImage
import io.github.m201200.anime365.core.api.Genre
import io.github.m201200.anime365.shared.genreIcon
import io.github.m201200.anime365.shared.withColoredStars

internal const val POSTER_RATIO = 2f / 3f
private const val FOCUSED_CARD_SCALE = 1.05f
private const val TITLE_LINES = 2
private const val SKELETON_COUNT = 7
internal val contentStart = 8.dp
internal val contentEnd = 48.dp
internal val cardSpacing = 16.dp
internal val cardWidth = 124.dp
private val titleGap = 10.dp
private val detailsGap = 2.dp
private val genreIconSize = 16.dp

@Composable
fun PosterCard(
    posterUrl: String,
    title: String,
    originalTitle: String,
    details: List<String>,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    genres: List<Genre> = emptyList(),
) {
    val shape = MaterialTheme.shapes.small
    val background = MaterialTheme.colorScheme.surfaceVariant
    val focusBorder = Border(BorderStroke(focusBorderWidth, MaterialTheme.colorScheme.primary), shape = shape)
    Column(modifier) {
        Surface(
            onClick = onClick,
            modifier = Modifier.fillMaxWidth().aspectRatio(POSTER_RATIO),
            shape = ClickableSurfaceDefaults.shape(shape),
            colors = ClickableSurfaceDefaults.colors(
                containerColor = background,
                focusedContainerColor = background,
                pressedContainerColor = background,
            ),
            scale = ClickableSurfaceDefaults.scale(focusedScale = FOCUSED_CARD_SCALE),
            border = ClickableSurfaceDefaults.border(focusedBorder = focusBorder),
        ) { AsyncImage(posterUrl, contentDescription = null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop) }
        Text(
            title,
            Modifier.padding(top = titleGap),
            style = MaterialTheme.typography.bodyMedium,
            minLines = TITLE_LINES,
            maxLines = TITLE_LINES,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            originalTitle,
            Modifier.padding(top = detailsGap),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        details.forEach {
            Text(
                withColoredStars(it),
                Modifier.padding(top = detailsGap),
                style = MaterialTheme.typography.bodySmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (genres.isNotEmpty()) GenreIcons(genres, Modifier.padding(top = detailsGap))
    }
}

@Composable
private fun GenreIcons(genres: List<Genre>, modifier: Modifier) {
    FlowRow(modifier, horizontalArrangement = Arrangement.spacedBy(4.dp), maxLines = 1) {
        genres.forEach { genre ->
            Icon(
                painterResource(genreIcon(genre.id)),
                genre.title,
                Modifier.size(genreIconSize),
                MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
internal fun rememberPulse(): State<Float> = rememberInfiniteTransition(label = "skeleton").animateFloat(
    initialValue = 1f,
    targetValue = 0.5f,
    animationSpec = infiniteRepeatable(tween(durationMillis = 800), RepeatMode.Reverse),
    label = "skeleton alpha",
)

@Composable
fun SkeletonRow(detailLines: Int) {
    val pulse = rememberPulse()
    LazyRow(
        Modifier.graphicsLayer { alpha = pulse.value },
        contentPadding = PaddingValues(start = contentStart, end = contentEnd),
        horizontalArrangement = Arrangement.spacedBy(cardSpacing),
        userScrollEnabled = false,
    ) {
        items(SKELETON_COUNT) { PosterCardSkeleton(detailLines, isFocusable = it == 0) }
    }
}

@Composable
private fun PosterCardSkeleton(detailLines: Int, isFocusable: Boolean) {
    val typography = MaterialTheme.typography
    val textHeight = with(LocalDensity.current) {
        val title = typography.bodyMedium.lineHeight.toDp() * TITLE_LINES
        val originalTitleAndDetails = (typography.bodySmall.lineHeight.toDp() + detailsGap) * (1 + detailLines)
        titleGap + title + originalTitleAndDetails
    }
    val modifier = Modifier
        .width(cardWidth)
        .height(cardWidth / POSTER_RATIO + textHeight)
        .background(MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.shapes.small)
    if (isFocusable) FocusableBox(modifier) else Spacer(modifier)
}
