package io.github.m201200.anime365.tv.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Border
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import coil3.compose.AsyncImage
import io.github.m201200.anime365.shared.withColoredStars

private const val POSTER_RATIO = 2f / 3f
private const val FOCUSED_CARD_SCALE = 1.05f
private const val TITLE_LINES = 2
private val cardWidth = 132.dp
private val titleGap = 10.dp
private val detailsGap = 2.dp

@Composable
fun PosterCard(
    posterUrl: String,
    title: String,
    details: List<String>,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    fullPosterUrl: String = posterUrl,
) {
    val shape = MaterialTheme.shapes.small
    val background = MaterialTheme.colorScheme.surfaceVariant
    val focusBorder = Border(BorderStroke(focusBorderWidth, MaterialTheme.colorScheme.primary), shape = shape)
    Column(modifier.width(cardWidth)) {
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
        ) { Poster(posterUrl, fullPosterUrl) }
        Text(
            title,
            Modifier.padding(top = titleGap),
            style = MaterialTheme.typography.bodyMedium,
            minLines = TITLE_LINES,
            maxLines = TITLE_LINES,
            overflow = TextOverflow.Ellipsis,
        )
        details.forEach {
            Text(
                withColoredStars(it),
                Modifier.padding(top = detailsGap),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun Poster(url: String, fullUrl: String) {
    var hasFailed by remember(url, fullUrl) { mutableStateOf(false) }
    AsyncImage(
        if (hasFailed) fullUrl else url,
        contentDescription = null,
        modifier = Modifier.fillMaxSize(),
        contentScale = ContentScale.Crop,
        onError = { hasFailed = true },
    )
}

@Composable
fun PosterCardSkeleton(detailLines: Int, isFocusable: Boolean) {
    val typography = MaterialTheme.typography
    val textHeight = with(LocalDensity.current) {
        val title = typography.bodyMedium.lineHeight.toDp() * TITLE_LINES
        val details = (typography.bodySmall.lineHeight.toDp() + detailsGap) * detailLines
        titleGap + title + details
    }
    val modifier = Modifier
        .width(cardWidth)
        .height(cardWidth / POSTER_RATIO + textHeight)
        .background(MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.shapes.small)
    if (isFocusable) FocusableBox(modifier) else Spacer(modifier)
}
