package io.github.m201200.anime365.episode

import androidx.annotation.DrawableRes
import io.github.m201200.anime365.shared.R

@DrawableRes
internal fun seekBackIcon(seconds: Int): Int = when (seconds) {
    2 -> R.drawable.player_back_2
    5 -> R.drawable.player_back_5
    15 -> R.drawable.player_back_15
    30 -> R.drawable.player_back_30
    else -> R.drawable.player_back_10
}

@DrawableRes
internal fun seekForwardIcon(seconds: Int): Int = when (seconds) {
    2 -> R.drawable.player_forward_2
    5 -> R.drawable.player_forward_5
    15 -> R.drawable.player_forward_15
    30 -> R.drawable.player_forward_30
    else -> R.drawable.player_forward_10
}
