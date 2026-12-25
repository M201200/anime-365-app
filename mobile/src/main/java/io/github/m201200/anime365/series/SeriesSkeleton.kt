package io.github.m201200.anime365.series

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import io.github.m201200.anime365.components.POSTER_RATIO
import io.github.m201200.anime365.components.Skeleton
import io.github.m201200.anime365.components.hasSideRail
import io.github.m201200.anime365.components.hasTwoPanes
import io.github.m201200.anime365.shared.TextSkeleton
import io.github.m201200.anime365.shared.rememberPulse

private const val EPISODE_ROWS = 8
private val tagWidths = listOf(116.dp, 96.dp, 124.dp, 104.dp, 88.dp)
private val linkWidths = listOf(72.dp, 96.dp, 64.dp)

@Composable
internal fun SeriesSkeleton(hasActions: Boolean) {
    val hasSidePanel = hasTwoPanes()
    val pulse = rememberPulse()
    Column(
        Modifier
            .graphicsLayer { alpha = pulse.value }
            .fillMaxSize()
            .verticalScroll(rememberScrollState(), enabled = false),
    ) {
        Row {
            Column(Modifier.weight(INFO_SHARE)) {
                if (hasSideRail()) WideHeaderSkeleton(hasActions) else NarrowHeaderSkeleton(hasActions)
                DescriptionSkeleton()
                if (!hasSidePanel) {
                    Column(Modifier.padding(start = 8.dp, end = 8.dp, top = 16.dp), Arrangement.spacedBy(16.dp)) {
                        repeat(2) { ReferenceBlockSkeleton() }
                    }
                }
            }
            if (hasSidePanel) SidePanelSkeleton(Modifier.weight(1 - INFO_SHARE))
        }
        EpisodesSkeleton()
    }
}

@Composable
private fun NarrowHeaderSkeleton(hasActions: Boolean) {
    Row(Modifier.padding(16.dp), Arrangement.spacedBy(16.dp)) {
        Skeleton(Modifier.width(headerPosterWidth()).aspectRatio(POSTER_RATIO))
        TitleSkeleton()
    }
    TagsSkeleton(Modifier.padding(start = 16.dp, end = 16.dp, bottom = 8.dp))
    if (hasActions) ActionsSkeleton(Modifier.padding(horizontal = 16.dp))
}

@Composable
private fun WideHeaderSkeleton(hasActions: Boolean) {
    Row(Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp), Arrangement.spacedBy(24.dp)) {
        Skeleton(Modifier.width(headerPosterWidth()).aspectRatio(POSTER_RATIO))
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            TitleSkeleton()
            TagsSkeleton()
            if (hasActions) ActionsSkeleton()
        }
    }
}

@Composable
private fun TitleSkeleton() {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        if (!isTitleOnlyInBar()) TextSkeleton(MaterialTheme.typography.titleLarge, Modifier.fillMaxWidth(0.8f))
        TextSkeleton(MaterialTheme.typography.bodyMedium, Modifier.fillMaxWidth(0.6f))
        TextSkeleton(MaterialTheme.typography.bodyLarge, Modifier.width(56.dp))
        TextSkeleton(MaterialTheme.typography.bodySmall, Modifier.width(120.dp))
    }
}

@Composable
private fun TagsSkeleton(modifier: Modifier = Modifier) {
    FlowRow(modifier, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        tagWidths.forEach { Skeleton(Modifier.padding(vertical = 8.dp).size(it, 32.dp)) }
    }
}

@Composable
internal fun ActionsSkeleton(modifier: Modifier = Modifier) {
    if (hasSideRail()) {
        Column(modifier, Arrangement.spacedBy(4.dp)) {
            Row(Modifier.height(48.dp), Arrangement.spacedBy(16.dp), Alignment.CenterVertically) {
                TextSkeleton(MaterialTheme.typography.bodyMedium, Modifier.width(180.dp))
                TextSkeleton(MaterialTheme.typography.labelLarge, Modifier.width(96.dp))
            }
            Skeleton(Modifier.padding(vertical = 4.dp).size(220.dp, 40.dp))
        }
    } else {
        Column(modifier, Arrangement.spacedBy(8.dp)) {
            Skeleton(Modifier.padding(vertical = 4.dp).fillMaxWidth().height(40.dp))
            Skeleton(Modifier.fillMaxWidth().height(64.dp), MaterialTheme.shapes.medium)
        }
    }
}

@Composable
private fun DescriptionSkeleton() {
    Column(Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp)) {
        val style = MaterialTheme.typography.bodyMedium
        repeat(COLLAPSED_DESCRIPTION_LINES - 1) { TextSkeleton(style, Modifier.fillMaxWidth()) }
        TextSkeleton(style, Modifier.fillMaxWidth(0.7f))
        TextSkeleton(MaterialTheme.typography.labelLarge, Modifier.padding(vertical = 14.dp).width(140.dp))
    }
}

@Composable
private fun SidePanelSkeleton(modifier: Modifier) {
    Column(modifier.padding(start = 8.dp, end = 8.dp, top = 16.dp), Arrangement.spacedBy(16.dp)) {
        ReferenceBlockSkeleton {
            val style = MaterialTheme.typography.bodyMedium
            listOf(0.8f, 0.6f, 0.9f, 0.7f).forEach { TextSkeleton(style, Modifier.fillMaxWidth(it)) }
        }
        ReferenceBlockSkeleton {
            Skeleton(Modifier.padding(vertical = 4.dp).fillMaxWidth().height(40.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                linkWidths.forEach { Skeleton(Modifier.padding(vertical = 8.dp).size(it, 32.dp)) }
            }
        }
    }
}

@Composable
private fun ReferenceBlockSkeleton(content: (@Composable () -> Unit)? = null) {
    Surface(
        Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Column(Modifier.padding(horizontal = 16.dp)) {
            Box(Modifier.height(56.dp), Alignment.CenterStart) {
                TextSkeleton(MaterialTheme.typography.titleMedium, Modifier.width(140.dp))
            }
            if (content != null) Column(Modifier.padding(bottom = 16.dp)) { content() }
        }
    }
}

@Composable
private fun EpisodesSkeleton() {
    val columns = episodeColumns()
    Surface(
        Modifier.padding(start = 8.dp, end = 8.dp, top = 16.dp).fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Column(Modifier.padding(horizontal = 16.dp)) {
            TextSkeleton(MaterialTheme.typography.titleMedium, Modifier.padding(vertical = 16.dp).width(64.dp))
            repeat(EPISODE_ROWS) {
                if (columns == 1) {
                    HorizontalDivider()
                    Box(Modifier.height(56.dp), Alignment.CenterStart) {
                        TextSkeleton(MaterialTheme.typography.bodyLarge, Modifier.width(72.dp))
                    }
                } else {
                    Row(Modifier.padding(bottom = 8.dp), Arrangement.spacedBy(8.dp)) {
                        repeat(columns) { Skeleton(Modifier.weight(1f).height(56.dp), MaterialTheme.shapes.medium) }
                    }
                }
            }
        }
    }
}
