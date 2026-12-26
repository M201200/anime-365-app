package io.github.m201200.anime365.tv.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Icon
import androidx.tv.material3.LocalContentColor
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import io.github.m201200.anime365.core.api.ListStatus
import io.github.m201200.anime365.shared.R as SharedR
import io.github.m201200.anime365.shared.home.HomeSection
import io.github.m201200.anime365.tv.R

private const val ICON_TO_TEXT_SIZE = 1.25f

val HomeSection.icon: Int
    get() = when (this) {
        HomeSection.WATCH_NEXT -> R.drawable.section_watch_next
        HomeSection.ONGOING -> R.drawable.section_ongoing
        HomeSection.RECENT -> R.drawable.section_recent
    }

val ListStatus.icon: Int
    get() = when (this) {
        ListStatus.WATCHING -> R.drawable.status_watching
        ListStatus.PLANNED -> R.drawable.status_planned
        ListStatus.COMPLETED -> R.drawable.status_completed
        ListStatus.ON_HOLD -> SharedR.drawable.player_pause
        ListStatus.DROPPED -> R.drawable.status_dropped
        ListStatus.REWATCHING -> R.drawable.status_rewatching
    }

@Composable
fun SectionTitle(
    icon: Painter?,
    title: String,
    modifier: Modifier = Modifier,
    color: Color = LocalContentColor.current,
    style: TextStyle = MaterialTheme.typography.titleLarge,
    iconColor: Color = MaterialTheme.colorScheme.primary,
) {
    Row(modifier, Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
        if (icon != null) {
            val iconSize = with(LocalDensity.current) { style.fontSize.toDp() * ICON_TO_TEXT_SIZE }
            Icon(icon, contentDescription = null, Modifier.size(iconSize), iconColor)
        }
        Text(title, color = color, style = style)
    }
}
