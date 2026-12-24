package io.github.m201200.anime365.series

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.github.m201200.anime365.components.POSTER_RATIO
import io.github.m201200.anime365.components.Skeleton

@Composable
internal fun SeriesSkeleton(hasActions: Boolean) {
    val panel = MaterialTheme.shapes.large
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.padding(16.dp), Arrangement.spacedBy(16.dp)) {
            Skeleton(Modifier.width(132.dp).aspectRatio(POSTER_RATIO))
            Skeleton(Modifier.weight(1f).height(120.dp))
        }
        Row(Modifier.padding(start = 16.dp, end = 16.dp, bottom = 8.dp), Arrangement.spacedBy(8.dp)) {
            repeat(3) { Skeleton(Modifier.padding(vertical = 8.dp).weight(1f).height(32.dp)) }
        }
        if (hasActions) ActionsSkeleton()
        Skeleton(Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp).fillMaxWidth().height(116.dp))
        Column(Modifier.padding(start = 8.dp, end = 8.dp, top = 16.dp), Arrangement.spacedBy(16.dp)) {
            repeat(2) { Skeleton(Modifier.fillMaxWidth().height(56.dp), panel) }
            Skeleton(Modifier.fillMaxSize(), panel)
        }
    }
}

@Composable
internal fun ActionsSkeleton() {
    Column(Modifier.padding(horizontal = 16.dp), Arrangement.spacedBy(8.dp)) {
        Skeleton(Modifier.padding(vertical = 4.dp).fillMaxWidth().height(40.dp), CircleShape)
        Skeleton(Modifier.fillMaxWidth().height(64.dp), MaterialTheme.shapes.medium)
    }
}
