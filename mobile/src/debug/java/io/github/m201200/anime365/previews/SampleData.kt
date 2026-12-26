package io.github.m201200.anime365.previews

import io.github.m201200.anime365.core.CatalogFilters
import io.github.m201200.anime365.core.Season
import io.github.m201200.anime365.core.SeriesType
import io.github.m201200.anime365.core.api.Description
import io.github.m201200.anime365.core.api.DisplayDate
import io.github.m201200.anime365.core.api.Episode
import io.github.m201200.anime365.core.api.Genre
import io.github.m201200.anime365.core.api.Link
import io.github.m201200.anime365.core.api.ListEntry
import io.github.m201200.anime365.core.api.ListSeries
import io.github.m201200.anime365.core.api.ListStatus
import io.github.m201200.anime365.core.api.Series
import io.github.m201200.anime365.core.api.Translation
import io.github.m201200.anime365.core.api.WatchNextItem
import io.github.m201200.anime365.core.downloads.Download
import io.github.m201200.anime365.core.downloads.DownloadError
import io.github.m201200.anime365.core.downloads.DownloadStatus
import io.github.m201200.anime365.shared.downloads.SavedEpisode

internal val sampleTranslations = listOf(
    Translation(1, type = "subRu", authorsSummary = "Первая команда", isActive = 1),
    Translation(2, type = "subRu", authorsSummary = "Вторая команда", qualityType = "bd", isActive = 1),
    Translation(3, type = "voiceRu", authorsSummary = "Студия озвучки", isActive = 1),
)

internal val sampleEpisodes = (1..6).map {
    Episode(
        id = it,
        episodeFull = "$it серия",
        episodeInt = it.toDouble(),
        episodeTitle = if (it == 1) "Начало пути" else "",
        episodeType = "tv",
        isActive = 1,
        firstUploadedDateTime = if (it <= 3) "2026-12-24 11:18:16" else "2026-12-23 16:26:11",
        translations = sampleTranslations,
    )
}

internal val sampleSeries = (1..6).map {
    Series(
        id = it,
        titles = mapOf("ru" to "Название аниме $it", "romaji" to "Anime no Namae $it", "en" to "Anime Name $it"),
        myAnimeListScore = 8.4 - it * 0.3,
        numberOfEpisodes = 12,
        season = "Осень 2026",
        year = 2026,
        type = "tv",
        typeTitle = "ТВ сериал",
        isAiring = 1,
        url = "https://example.com/catalog/anime-$it",
        links = listOf("World Art", "Шикимори", "MyAnimeList", "AniList").map { Link(it, "https://example.com") },
        descriptions = listOf(Description("example.com", "Описание сюжета в несколько предложений. ".repeat(12))),
        genres = listOf(Genre(2, "Приключения"), Genre(10, "Фэнтези")),
        episodes = sampleEpisodes,
    )
}

internal val sampleFilters = CatalogFilters(
    genres = setOf(Genre(8, "Драма")),
    excludedGenres = setOf(Genre(35, "Гарем")),
    types = setOf(SeriesType.TV),
    excludedTypes = setOf(SeriesType.MUSIC),
    seasons = setOf(Season.AUTUMN),
    firstYear = 2020,
    minRating = 7.0,
    maxRating = 8.5,
    isAvailable = true,
)

internal val sampleEntries = (1..6).map {
    ListEntry(
        id = it,
        seriesId = it,
        status = ListStatus.WATCHING,
        episodes = it,
        score = if (it % 2 == 0) 8 else 0,
        comment = "Заметка",
        series = ListSeries(it, "Название аниме $it / Anime no Namae $it"),
    )
}

internal val sampleWatchNext = sampleEpisodes.map {
    WatchNextItem(
        episode = it,
        series = ListSeries(it.id, "Название аниме ${it.id} / Anime no Namae ${it.id}"),
        displayDate = DisplayDate(text = "вышла 09.12.26"),
    )
}

internal val sampleRecent = sampleEpisodes.map {
    Translation(it.id, episodeId = it.id, episode = it, series = sampleSeries[it.id - 1])
}

internal val sampleDownloads = listOf(
    DownloadStatus.DONE,
    DownloadStatus.DONE,
    DownloadStatus.QUEUED,
    DownloadStatus.QUEUED,
    DownloadStatus.PAUSED,
    DownloadStatus.FAILED,
).mapIndexed { index, status ->
    val series = sampleSeries[index / 4]
    val download = Download(
        id = index + 1,
        translationId = index + 1,
        translationType = "voiceRu",
        authors = "AniLibria",
        height = 1080,
        isHeightExact = status != DownloadStatus.QUEUED,
        episodeId = index + 1,
        episodeTitle = "${index + 1} серия",
        episodeNumber = index + 1.0,
        episodeType = "tv",
        seriesId = series.id,
        seriesTitle = series.titles.getValue("ru"),
        folder = null,
        queuedAt = 0,
        status = status,
        error = DownloadError.VIDEO.takeIf { status == DownloadStatus.FAILED },
        totalBytes = if (status == DownloadStatus.PAUSED) 354_000_000 else 0,
    )
    SavedEpisode(download, if (status == DownloadStatus.QUEUED) 0 else 180_000_000)
}
