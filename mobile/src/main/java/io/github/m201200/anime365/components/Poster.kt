package io.github.m201200.anime365.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage

@Composable
fun Poster(url: String, modifier: Modifier = Modifier) {
    Surface(
        modifier.aspectRatio(2f / 3f),
        shape = MaterialTheme.shapes.small,
        color = MaterialTheme.colorScheme.surfaceVariant,
    ) {
        AsyncImage(url, contentDescription = null, contentScale = ContentScale.Crop)
    }
}

@Composable
fun PosterCard(
    posterUrl: String,
    title: String,
    details: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier.clip(MaterialTheme.shapes.small).clickable(onClick = onClick)) {
        Poster(posterUrl, Modifier.fillMaxWidth())
        Text(
            title,
            Modifier.padding(top = 6.dp),
            style = MaterialTheme.typography.bodyMedium,
            maxLines = 2,
            minLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            details,
            Modifier.padding(bottom = 4.dp),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
