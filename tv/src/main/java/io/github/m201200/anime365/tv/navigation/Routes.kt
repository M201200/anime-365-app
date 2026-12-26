package io.github.m201200.anime365.tv.navigation

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

@Serializable
data class SeriesRoute(val id: Int) : NavKey

@Serializable
data class GenreRoute(val id: Int, val title: String = "") : NavKey

@Serializable
data class SeasonRoute(val title: String) : NavKey

@Serializable
data class EpisodeRoute(val id: Int, val resumedAt: Long = 0) : NavKey
