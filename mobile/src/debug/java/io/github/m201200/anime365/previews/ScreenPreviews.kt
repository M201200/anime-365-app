package io.github.m201200.anime365.previews

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import io.github.m201200.anime365.MobileTheme
import io.github.m201200.anime365.catalog.CatalogHeader
import io.github.m201200.anime365.catalog.FilterPicker
import io.github.m201200.anime365.catalog.GenreList
import io.github.m201200.anime365.catalog.SeriesGrid
import io.github.m201200.anime365.catalog.TypeList
import io.github.m201200.anime365.core.api.ApiErrorKind
import io.github.m201200.anime365.core.api.ApiException
import io.github.m201200.anime365.core.api.ListEntry
import io.github.m201200.anime365.core.api.ListStatus
import io.github.m201200.anime365.core.api.User
import io.github.m201200.anime365.episode.EpisodeContent
import io.github.m201200.anime365.home.HomeContent
import io.github.m201200.anime365.list.GuestListScreen
import io.github.m201200.anime365.list.ListContent
import io.github.m201200.anime365.login.LoginContent
import io.github.m201200.anime365.profile.ProfileContent
import io.github.m201200.anime365.series.ListEntryCard
import io.github.m201200.anime365.series.SeriesContent
import io.github.m201200.anime365.series.SeriesSkeleton
import io.github.m201200.anime365.series.WatchButton
import io.github.m201200.anime365.shared.R
import io.github.m201200.anime365.shared.episode.EpisodePage
import io.github.m201200.anime365.shared.home.HomeSection
import io.github.m201200.anime365.shared.loading.LoadState

@Composable
private fun PreviewTheme(content: @Composable () -> Unit) {
    MobileTheme { Surface(content = content) }
}

@Preview(locale = "ru")
@Composable
private fun LoginPreview() = PreviewTheme {
    LoginContent(isBusy = false, error = R.string.login_failed, onLogin = { _, _ -> }, onGuest = {})
}

@Preview(locale = "ru")
@Composable
private fun HomePreview() = PreviewTheme {
    HomeContent(
        isGuest = false,
        watchNext = LoadState.Ready(sampleWatchNext),
        ongoing = LoadState.Ready(sampleSeries),
        recent = LoadState.Ready(sampleRecent),
        collapsed = emptySet(),
        onToggle = {},
        shownAsCards = setOf(HomeSection.RECENT),
        onToggleView = {},
        onRetry = {},
        onAccount = {},
        onSeries = {},
        onEpisode = {},
    )
}

@Preview(locale = "ru")
@Composable
private fun HomeProblemsPreview() = PreviewTheme {
    HomeContent(
        isGuest = false,
        watchNext = LoadState.Ready(emptyList()),
        ongoing = LoadState.Failed(ApiException(ApiErrorKind.NETWORK)),
        recent = LoadState.Loading,
        collapsed = emptySet(),
        onToggle = {},
        shownAsCards = setOf(HomeSection.RECENT),
        onToggleView = {},
        onRetry = {},
        onAccount = {},
        onSeries = {},
        onEpisode = {},
    )
}

@Preview(locale = "ru", heightDp = 2600)
@Composable
private fun HomeLoadingPreview() = PreviewTheme {
    HomeContent(
        isGuest = false,
        watchNext = LoadState.Loading,
        ongoing = LoadState.Loading,
        recent = LoadState.Loading,
        collapsed = emptySet(),
        onToggle = {},
        shownAsCards = setOf(HomeSection.ONGOING),
        onToggleView = {},
        onRetry = {},
        onAccount = {},
        onSeries = {},
        onEpisode = {},
    )
}

@Preview(locale = "ru")
@Composable
private fun CatalogCardsPreview() = PreviewTheme { CatalogSample(isCards = true) }

@Preview(locale = "ru")
@Composable
private fun CatalogListPreview() = PreviewTheme { CatalogSample(isCards = false) }

@Composable
private fun CatalogSample(isCards: Boolean) {
    Column {
        CatalogHeader(
            query = "название",
            filters = sampleFilters,
            isCards = isCards,
            onType = {},
            onOpenFilters = {},
            onFilter = {},
            onToggleView = {},
        )
        SeriesGrid(sampleSeries.take(4), isCards, isLoading = true, onSeries = {}, footer = {})
    }
}

@Preview(locale = "ru", heightDp = 1000)
@Composable
private fun FiltersPreview() = PreviewTheme { FilterPicker(sampleFilters, isSignedIn = true, onApply = {}) }

@Preview(locale = "ru")
@Composable
private fun GenresPreview() = PreviewTheme { GenreList(sampleFilters, onChange = {}, onBack = {}) }

@Preview(locale = "ru")
@Composable
private fun TypesPreview() = PreviewTheme { TypeList(sampleFilters, onChange = {}, onBack = {}) }

@Preview(locale = "ru")
@Composable
private fun SeriesPreview() = PreviewTheme {
    SeriesContent(sampleSeries[0], sampleEntries[1], onEpisode = {}, onGenre = {}, onSeason = {}) {
        Column {
            WatchButton(sampleSeries[0], sampleEntries[1], onEpisode = {})
            ListEntryCard(sampleEntries[1], episodeTotal = 12) {}
        }
    }
}

@Preview(locale = "ru")
@Composable
private fun SeriesLoadingPreview() = PreviewTheme { SeriesSkeleton(hasActions = true) }

@Preview(locale = "ru")
@Composable
private fun EpisodePreview() = PreviewTheme {
    EpisodeContent(EpisodePage(sampleSeries[0], sampleEpisodes[0]), onOtherEpisode = {})
}

@Preview(locale = "ru")
@Composable
private fun ListPreview() = PreviewTheme {
    ListSample(
        LoadState.Ready(
            sampleEntries.mapIndexed { index, entry ->
                if (index < 3) entry else entry.copy(status = ListStatus.PLANNED, episodes = 0)
            },
        ),
    )
}

@Preview(locale = "ru")
@Composable
private fun ListLoadingPreview() = PreviewTheme { ListSample(LoadState.Loading) }

@Composable
private fun ListSample(entries: LoadState<List<ListEntry>>) {
    ListContent(
        selected = null,
        entries = entries,
        episodeTotals = mapOf(1 to 12, 2 to 24, 4 to 13, 5 to 1),
        onSelect = {},
        onRetry = {},
        onSeries = {},
        onEdit = {},
    )
}

@Preview(locale = "ru")
@Composable
private fun ProfilePreview() = PreviewTheme {
    ProfileSample(LoadState.Ready(User(12345, "Имя", isPremium = true, premiumUntil = "2030-03-02 12:15:00")))
}

@Preview(locale = "ru")
@Composable
private fun ProfileLoadingPreview() = PreviewTheme { ProfileSample(LoadState.Loading) }

@Composable
private fun ProfileSample(user: LoadState<User>) {
    ProfileContent(user, version = "1.0", onRetry = {}, onLink = {}, onLogout = {})
}

@Preview(locale = "ru")
@Composable
private fun GuestListPreview() = PreviewTheme { GuestListScreen(onLogin = {}) }
