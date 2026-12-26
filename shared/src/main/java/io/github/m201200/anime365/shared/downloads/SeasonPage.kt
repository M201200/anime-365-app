package io.github.m201200.anime365.shared.downloads

import io.github.m201200.anime365.core.api.Episode
import io.github.m201200.anime365.core.api.Series
import io.github.m201200.anime365.core.api.Translation
import io.github.m201200.anime365.shared.episode.teamName
import io.github.m201200.anime365.shared.episode.typePosition

val downloadHeights = listOf(1080, 720, 480, 360)

data class Team(val name: String, val episodeCount: Int)

data class EpisodeChoice(val episode: Episode, val translation: Translation?, val isOtherTeam: Boolean)

class SeasonPage(val series: Series, translations: List<Translation>) {
    val episodes: List<Episode> = series.episodes.filter { it.isActive == 1 }

    private val episodeIds = episodes.map { it.id }.toSet()
    private val byType: Map<String, List<Translation>> = translations
        .filter { it.isActive == 1 && it.episodeId in episodeIds }
        .sortedByDescending { it.priority }
        .groupBy { it.type }

    val types: List<String> = byType.keys.sortedBy(::typePosition)

    fun teams(type: String): List<Team> = byType[type].orEmpty()
        .groupBy { teamName(it.authorsSummary).lowercase() }
        .map { (_, translations) ->
            Team(teamName(translations.first().authorsSummary), translations.distinctBy { it.episodeId }.size)
        }
        .sortedByDescending { it.episodeCount }

    fun choices(type: String, team: String): List<EpisodeChoice> {
        val order = teams(type).withIndex().associate { (index, team) -> team.name.lowercase() to index }
        val byEpisode = byType[type].orEmpty().groupBy { it.episodeId }
        return episodes.map { episode ->
            val available = byEpisode[episode.id].orEmpty()
            val own = available.find { teamName(it.authorsSummary).equals(team, ignoreCase = true) }
            val other = available.minByOrNull { order.getValue(teamName(it.authorsSummary).lowercase()) }
            EpisodeChoice(episode, own ?: other, isOtherTeam = own == null && other != null)
        }
    }
}
