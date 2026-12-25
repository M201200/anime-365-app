package io.github.m201200.anime365.tv.components

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Border
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import coil3.compose.AsyncImage
import io.github.m201200.anime365.core.api.Series
import io.github.m201200.anime365.shared.Palette
import io.github.m201200.anime365.shared.displayTitle
import io.github.m201200.anime365.shared.originalTitle
import io.github.m201200.anime365.shared.rating
import io.github.m201200.anime365.shared.withColoredStars

internal const val POSTER_RATIO = 0.707f
private const val FOCUSED_CARD_SCALE = 1.05f
private const val SKELETON_COUNT = 6
internal val contentStart = 8.dp
internal val contentEnd = 48.dp
internal val cardSpacing = 16.dp
internal val cardWidth = 152.dp
private val textShade = Brush.verticalGradient(
    0f to Color.Transparent,
    0.33f to Color.Black.copy(alpha = 0.7f),
    1f to Color.Black.copy(alpha = 0.9f),
)

@Composable
fun PosterCard(
    posterUrl: String,
    title: String,
    facts: AnnotatedString,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    originalTitle: String = "",
    dateText: String = "",
) {
    val shape = MaterialTheme.shapes.small
    val background = MaterialTheme.colorScheme.surfaceVariant
    val interactions = remember { MutableInteractionSource() }
    val isFocused by interactions.collectIsFocusedAsState()
    val focusBorder = Border(BorderStroke(focusBorderWidth, MaterialTheme.colorScheme.primary), shape = shape)
    Surface(
        onClick = onClick,
        modifier = modifier.fillMaxWidth().aspectRatio(POSTER_RATIO),
        interactionSource = interactions,
        shape = ClickableSurfaceDefaults.shape(shape),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = background,
            focusedContainerColor = background,
            pressedContainerColor = background,
        ),
        scale = ClickableSurfaceDefaults.scale(focusedScale = FOCUSED_CARD_SCALE),
        border = ClickableSurfaceDefaults.border(focusedBorder = focusBorder),
    ) {
        AsyncImage(posterUrl, contentDescription = null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        Column(
            Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .background(textShade)
                .padding(start = 8.dp, top = 32.dp, end = 8.dp, bottom = 8.dp),
            Arrangement.spacedBy(2.dp),
        ) {
            Text(
                title,
                if (isFocused) Modifier.basicMarquee() else Modifier,
                color = Palette.text,
                fontWeight = FontWeight.SemiBold,
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            listOf(AnnotatedString(originalTitle), facts, AnnotatedString(dateText))
                .filter { it.isNotEmpty() }
                .forEach { line ->
                    Text(
                        line,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
        }
    }
}

internal fun cardFact(fact: String, note: String = ""): AnnotatedString = buildAnnotatedString {
    withStyle(SpanStyle(Palette.text, fontWeight = FontWeight.Medium)) { append(withColoredStars(fact)) }
    if (fact.isNotEmpty() && note.isNotEmpty()) append(" · ")
    append(withColoredStars(note))
}

@Composable
fun SeriesPosterCard(series: Series, onSeries: (Int) -> Unit, modifier: Modifier = Modifier) {
    PosterCard(
        posterUrl = series.posterUrl,
        title = series.displayTitle,
        facts = cardFact(series.rating?.let { "★ $it" }.orEmpty(), series.genres.joinToString { it.title }),
        onClick = { onSeries(series.id) },
        modifier = modifier,
        originalTitle = series.originalTitle,
    )
}

@Composable
internal fun rememberPulse(): State<Float> = rememberInfiniteTransition(label = "skeleton").animateFloat(
    initialValue = 1f,
    targetValue = 0.5f,
    animationSpec = infiniteRepeatable(tween(durationMillis = 800), RepeatMode.Reverse),
    label = "skeleton alpha",
)

@Composable
fun SkeletonRow() {
    val pulse = rememberPulse()
    LazyRow(
        Modifier.graphicsLayer { alpha = pulse.value },
        contentPadding = PaddingValues(start = contentStart, end = contentEnd),
        horizontalArrangement = Arrangement.spacedBy(cardSpacing),
        userScrollEnabled = false,
    ) {
        items(SKELETON_COUNT) { PosterCardSkeleton(isFocusable = it == 0) }
    }
}

@Composable
internal fun PosterCardSkeleton(isFocusable: Boolean, modifier: Modifier = Modifier) {
    val blockModifier = modifier
        .width(cardWidth)
        .aspectRatio(POSTER_RATIO)
        .background(MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.shapes.small)
    if (isFocusable) FocusableBox(blockModifier) else Spacer(blockModifier)
}
