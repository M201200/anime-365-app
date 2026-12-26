package io.github.m201200.anime365.shared

import io.github.m201200.anime365.core.api.Episode
import io.github.m201200.anime365.core.api.Series
import io.github.m201200.anime365.core.api.Translation
import io.github.m201200.anime365.shared.downloads.SeasonPage
import io.github.m201200.anime365.shared.downloads.Team
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Test

class SeasonPageTest {
    private val episodes = (1..3).map { Episode(it, isActive = 1) } + Episode(4, isActive = 0)
    private val page = SeasonPage(
        Series(1, episodes = episodes),
        listOf(
            translation(10, 1, "AniLibria (Aemi & Dejz)"),
            translation(11, 2, "AniLibria (Aemi & Reni)"),
            translation(12, 1, "AniDub"),
            translation(13, 3, "Anidub"),
            translation(14, 3, "SHIZA", priority = 5),
            translation(15, 4, "AniDub"),
            translation(16, 1, "Crunchyroll", type = "subRu"),
        ),
    )

    private fun translation(
        id: Int,
        episodeId: Int,
        authors: String,
        type: String = "voiceRu",
        priority: Int = 0,
    ) = Translation(
        id,
        episodeId = episodeId,
        type = type,
        authorsSummary = authors,
        priority = priority,
        isActive = 1,
    )

    @Test
    fun teamsAreCountedWithoutTheirCast() {
        assertEquals(listOf("subRu", "voiceRu"), page.types)
        assertEquals(
            listOf(Team("AniLibria", 2), Team("AniDub", 2), Team("SHIZA", 1)).toSet(),
            page.teams("voiceRu").toSet(),
        )
        assertEquals("SHIZA", page.teams("voiceRu").last().name)
    }

    @Test
    fun missingEpisodesComeFromTheFullestTeam() {
        val choices = page.choices("voiceRu", "AniLibria")
        assertEquals(listOf(10, 11, 13), choices.map { it.translation?.id })
        assertEquals(listOf(false, false, true), choices.map { it.isOtherTeam })
    }

    @Test(timeout = 5_000)
    fun longAnimeIsPreparedQuickly() {
        val episodes = (1..3_000).map { Episode(it, isActive = 1) }
        val translations = episodes.flatMap { episode ->
            (0 until 10).map { translation(episode.id * 10 + it, episode.id, "Команда $it (Имя)") }
        }
        val choices = SeasonPage(Series(1, episodes = episodes), translations).choices("voiceRu", "Команда 7")
        assertEquals(episodes.map { it.id * 10 + 7 }, choices.map { it.translation?.id })
    }

    @Test
    fun episodesWithoutTheTypeStayEmpty() {
        val choices = page.choices("subRu", "Crunchyroll")
        assertEquals(3, choices.size)
        assertNull(choices.last().translation)
        assertFalse(choices.last().isOtherTeam)
    }
}
