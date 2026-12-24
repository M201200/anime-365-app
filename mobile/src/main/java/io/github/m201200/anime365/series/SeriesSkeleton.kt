package io.github.m201200.anime365.series

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.m201200.anime365.components.POSTER_RATIO
import io.github.m201200.anime365.components.Skeleton
import io.github.m201200.anime365.components.hasSideRail
import io.github.m201200.anime365.components.hasTwoPanes

@Composable
internal fun SeriesSkeleton(hasActions: Boolean) {
    val hasSidePanel = hasTwoPanes()
    Column(Modifier.fillMaxSize()) {
        Row {
            Column(Modifier.weight(INFO_SHARE)) {
                if (hasSideRail()) WideHeaderSkeleton(hasActions) else NarrowHeaderSkeleton(hasActions)
                Skeleton(Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp).fillMaxWidth().height(116.dp))
                if (!hasSidePanel) ReferencesSkeleton(blockHeight = 56.dp)
            }
            if (hasSidePanel) ReferencesSkeleton(blockHeight = 180.dp, Modifier.weight(1 - INFO_SHARE))
        }
        Skeleton(
            Modifier.padding(start = 8.dp, end = 8.dp, top = 16.dp).fillMaxSize(),
            MaterialTheme.shapes.large,
        )
    }
}

@Composable
private fun NarrowHeaderSkeleton(hasActions: Boolean) {
    Row(Modifier.padding(16.dp), Arrangement.spacedBy(16.dp)) {
        Skeleton(Modifier.width(headerPosterWidth()).aspectRatio(POSTER_RATIO))
        Skeleton(Modifier.weight(1f).height(120.dp))
    }
    TagsSkeleton(Modifier.padding(start = 16.dp, end = 16.dp, bottom = 8.dp))
    if (hasActions) Box(Modifier.padding(horizontal = 16.dp)) { ActionsSkeleton() }
}

@Composable
private fun WideHeaderSkeleton(hasActions: Boolean) {
    Row(Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp), Arrangement.spacedBy(24.dp)) {
        Skeleton(Modifier.width(headerPosterWidth()).aspectRatio(POSTER_RATIO))
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Skeleton(Modifier.fillMaxWidth().height(if (isTitleOnlyInBar()) 72.dp else 100.dp))
            TagsSkeleton()
            if (hasActions) ActionsSkeleton()
        }
    }
}

@Composable
private fun TagsSkeleton(modifier: Modifier = Modifier) {
    Row(modifier, Arrangement.spacedBy(8.dp)) {
        repeat(3) { Skeleton(Modifier.padding(vertical = 8.dp).weight(1f).height(32.dp)) }
    }
}

@Composable
private fun ReferencesSkeleton(blockHeight: Dp, modifier: Modifier = Modifier) {
    Column(modifier.padding(start = 8.dp, end = 8.dp, top = 16.dp), Arrangement.spacedBy(16.dp)) {
        repeat(2) { Skeleton(Modifier.fillMaxWidth().height(blockHeight), MaterialTheme.shapes.large) }
    }
}

@Composable
internal fun ActionsSkeleton() {
    if (hasSideRail()) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Skeleton(Modifier.padding(vertical = 4.dp).width(400.dp).height(40.dp))
            Skeleton(Modifier.padding(vertical = 4.dp).width(220.dp).height(40.dp))
        }
    } else {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Skeleton(Modifier.padding(vertical = 4.dp).fillMaxWidth().height(40.dp))
            Skeleton(Modifier.fillMaxWidth().height(64.dp), MaterialTheme.shapes.medium)
        }
    }
}
