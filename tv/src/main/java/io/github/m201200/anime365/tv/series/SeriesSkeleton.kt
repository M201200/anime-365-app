package io.github.m201200.anime365.tv.series

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import androidx.tv.material3.MaterialTheme
import io.github.m201200.anime365.shared.Palette
import io.github.m201200.anime365.shared.TextSkeleton
import io.github.m201200.anime365.shared.rememberPulse
import io.github.m201200.anime365.tv.components.FocusableBox
import io.github.m201200.anime365.tv.components.POSTER_RATIO
import io.github.m201200.anime365.tv.components.screenEdge

private const val EPISODE_ROWS = 2
private val tagWidths = listOf(104.dp, 80.dp, 112.dp, 88.dp)

private fun Modifier.block() = background(Palette.highest, RoundedCornerShape(4.dp))

@Composable
internal fun ActionsSkeleton(modifier: Modifier = Modifier) {
    FocusableBox(modifier.size(240.dp, actionHeight).block())
}

@Composable
internal fun SeriesSkeleton(hasActions: Boolean) {
    val pulse = rememberPulse()
    Column(Modifier.graphicsLayer { alpha = pulse.value }.fillMaxSize().padding(vertical = screenEdge)) {
        Row(
            Modifier.padding(start = screenSide, end = screenSide, bottom = 24.dp),
            Arrangement.spacedBy(24.dp),
        ) {
            Spacer(Modifier.size(posterWidth, posterWidth / POSTER_RATIO).block())
            Column(Modifier.weight(1f), Arrangement.spacedBy(10.dp)) {
                TitleSkeleton()
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    tagWidths.forEachIndexed { index, width ->
                        val tagModifier = Modifier.size(width, tagHeight).block()
                        if (index == 0 && !hasActions) FocusableBox(tagModifier) else Spacer(tagModifier)
                    }
                }
                DescriptionSkeleton()
                if (hasActions) ActionsSkeleton()
            }
            Column(Modifier.width(referencesWidth), Arrangement.spacedBy(12.dp)) {
                ReferencesSkeleton()
                if (hasActions) {
                    Box(Modifier.background(Palette.card, MaterialTheme.shapes.medium).padding(12.dp)) {
                        Spacer(Modifier.fillMaxWidth().height(referenceButtonHeight).block())
                    }
                }
            }
        }
        EpisodesSkeleton()
    }
}

@Composable
private fun TitleSkeleton() {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        TextSkeleton(MaterialTheme.typography.headlineSmall, Modifier.fillMaxWidth(0.7f))
        TextSkeleton(MaterialTheme.typography.bodyMedium, Modifier.fillMaxWidth(0.5f))
        TextSkeleton(MaterialTheme.typography.bodyMedium, Modifier.fillMaxWidth(0.6f))
    }
}

@Composable
private fun DescriptionSkeleton() {
    Column(Modifier.padding(vertical = expandableTextInset)) {
        val style = MaterialTheme.typography.bodyMedium
        repeat(DESCRIPTION_LINES - 1) { TextSkeleton(style, Modifier.fillMaxWidth()) }
        TextSkeleton(style, Modifier.fillMaxWidth(0.8f))
        TextSkeleton(MaterialTheme.typography.labelMedium, Modifier.padding(top = 4.dp).width(120.dp))
    }
}

@Composable
private fun ReferencesSkeleton() {
    Column(Modifier.padding(horizontal = referenceInset)) {
        TextSkeleton(MaterialTheme.typography.labelMedium, Modifier.width(80.dp))
        Column(Modifier.padding(top = expandableTextInset, bottom = 20.dp)) {
            val style = MaterialTheme.typography.bodySmall
            listOf(0.8f, 0.6f, 0.9f, 0.7f).forEach { TextSkeleton(style, Modifier.fillMaxWidth(it)) }
        }
        repeat(2) {
            Box(Modifier.height(referenceButtonHeight), Alignment.CenterStart) {
                TextSkeleton(MaterialTheme.typography.labelLarge, Modifier.width(144.dp))
            }
        }
    }
}

@Composable
private fun EpisodesSkeleton() {
    EpisodePanel(isStart = true, isEnd = true) {
        Column(Modifier.padding(horizontal = panelPadding)) {
            TextSkeleton(MaterialTheme.typography.titleMedium, Modifier.padding(vertical = 12.dp).width(64.dp))
            repeat(EPISODE_ROWS) {
                Row(Modifier.padding(bottom = episodeSpacing), Arrangement.spacedBy(episodeSpacing)) {
                    repeat(EPISODE_COLUMNS) { Spacer(Modifier.weight(1f).height(episodeHeight).block()) }
                }
            }
        }
    }
}
