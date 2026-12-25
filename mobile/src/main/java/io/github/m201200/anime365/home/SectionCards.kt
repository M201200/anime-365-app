package io.github.m201200.anime365.home

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import io.github.m201200.anime365.components.EpisodeCard
import io.github.m201200.anime365.components.EpisodeCardSkeleton
import io.github.m201200.anime365.components.PosterCard
import io.github.m201200.anime365.components.PosterCardSkeleton
import io.github.m201200.anime365.components.SeriesCard
import io.github.m201200.anime365.components.SeriesCardSkeleton
import io.github.m201200.anime365.core.api.Series
import io.github.m201200.anime365.core.api.Translation
import io.github.m201200.anime365.core.api.WatchNextItem
import io.github.m201200.anime365.shared.R
import io.github.m201200.anime365.shared.displayTitle
import io.github.m201200.anime365.shared.originalTitle
import io.github.m201200.anime365.shared.rating
import io.github.m201200.anime365.shared.uploadDate
import io.github.m201200.anime365.shared.uploadTime
import java.time.LocalDate

private const val DAY_AND_MONTH_LENGTH = 5

@Composable
internal fun WatchNextCard(item: WatchNextItem, isCard: Boolean, onEpisode: (Int) -> Unit, modifier: Modifier) {
    if (isCard) {
        PosterCard(
            posterUrl = item.series.posterUrl,
            title = item.series.displayTitle,
            details = item.episode.episodeFull,
            onClick = { onEpisode(item.episode.id) },
            modifier = modifier,
            extra = item.displayDate.text,
        )
    } else {
        EpisodeCard(
            posterUrl = item.series.posterUrl,
            title = item.series.displayTitle,
            originalTitle = item.series.originalTitle,
            details = stringResource(
                R.string.home_watch_next_episode,
                item.episode.episodeFull,
                item.displayDate.text,
            ),
            onClick = { onEpisode(item.episode.id) },
            modifier = modifier,
        )
    }
}

@Composable
internal fun WatchNextCardSkeleton(isCard: Boolean, modifier: Modifier) {
    if (isCard) PosterCardSkeleton(modifier, hasExtra = true) else EpisodeCardSkeleton(modifier)
}

@Composable
internal fun OngoingCard(
    series: Series,
    isCard: Boolean,
    onSeries: (Int) -> Unit,
    modifier: Modifier,
    genreLines: Int = 2,
) {
    if (!isCard) {
        SeriesCard(series, onClick = { onSeries(series.id) }, modifier = modifier, genreLines = genreLines)
        return
    }
    PosterCard(
        posterUrl = series.posterUrlSmall,
        title = series.displayTitle,
        details = listOfNotNull(series.rating?.let { "★ $it" }, shortSeason(series)).joinToString(" · "),
        onClick = { onSeries(series.id) },
        modifier = modifier,
        genres = series.genres,
        fullPosterUrl = series.posterUrl,
    )
}

@Composable
internal fun OngoingCardSkeleton(isCard: Boolean, modifier: Modifier) {
    if (isCard) PosterCardSkeleton(modifier, hasGenres = true) else SeriesCardSkeleton(modifier)
}

@Composable
internal fun RecentCard(
    translation: Translation,
    isCard: Boolean,
    onEpisode: (Int) -> Unit,
    modifier: Modifier,
    hasDate: Boolean = false,
) {
    val series = translation.series
    val episode = translation.episode
    val time = episode?.uploadTime.orEmpty()
    val day = episode?.uploadDate.orEmpty().take(DAY_AND_MONTH_LENGTH)
    val dayAndTime = stringResource(R.string.home_recent_episode, day, time)
    if (isCard) {
        PosterCard(
            posterUrl = series?.posterUrlSmall.orEmpty(),
            title = series?.displayTitle.orEmpty(),
            details = episode?.episodeFull.orEmpty(),
            onClick = { onEpisode(translation.episodeId) },
            modifier = modifier,
            extra = if (hasDate) dayAndTime else time,
            fullPosterUrl = series?.posterUrl.orEmpty(),
        )
    } else {
        EpisodeCard(
            posterUrl = series?.posterUrlSmall.orEmpty(),
            title = series?.displayTitle.orEmpty(),
            originalTitle = series?.originalTitle.orEmpty(),
            details = if (hasDate) {
                "${episode?.episodeFull.orEmpty()} · $dayAndTime"
            } else {
                stringResource(R.string.home_recent_episode, episode?.episodeFull.orEmpty(), time)
            },
            onClick = { onEpisode(translation.episodeId) },
            modifier = modifier,
            fullPosterUrl = series?.posterUrl.orEmpty(),
        )
    }
}

@Composable
internal fun RecentCardSkeleton(isCard: Boolean, modifier: Modifier) {
    if (isCard) PosterCardSkeleton(modifier, hasExtra = true) else EpisodeCardSkeleton(modifier)
}

private fun shortSeason(series: Series): String? {
    val year = series.season.substringAfter(" ")
    val isThisYear = year == LocalDate.now().year.toString()
    return (if (isThisYear) series.season.substringBefore(" ") else year).ifEmpty { null }
}
