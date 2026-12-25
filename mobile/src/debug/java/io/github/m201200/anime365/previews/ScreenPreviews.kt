package io.github.m201200.anime365.previews

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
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
import io.github.m201200.anime365.episode.EpisodeSideContent
import io.github.m201200.anime365.episode.EpisodeSideSkeleton
import io.github.m201200.anime365.episode.PlayerActions
import io.github.m201200.anime365.episode.PlayerControls
import io.github.m201200.anime365.episode.ResumeOffer
import io.github.m201200.anime365.episode.ScreenshotMessage
import io.github.m201200.anime365.episode.SubtitleMenuContent
import io.github.m201200.anime365.episode.SubtitleOptions
import io.github.m201200.anime365.episode.SubtitlesFailure
import io.github.m201200.anime365.home.HomeContent
import io.github.m201200.anime365.home.RecentCard
import io.github.m201200.anime365.home.SectionPage
import io.github.m201200.anime365.list.GuestListScreen
import io.github.m201200.anime365.list.ListContent
import io.github.m201200.anime365.login.BrowserLoginDialog
import io.github.m201200.anime365.login.LoginContent
import io.github.m201200.anime365.navigation.Tab
import io.github.m201200.anime365.navigation.TabsBar
import io.github.m201200.anime365.navigation.TabsRail
import io.github.m201200.anime365.profile.ProfileContent
import io.github.m201200.anime365.profile.ScreenshotFolderOptions
import io.github.m201200.anime365.series.ListEntryCard
import io.github.m201200.anime365.series.SeriesActions
import io.github.m201200.anime365.series.SeriesContent
import io.github.m201200.anime365.series.SeriesSkeleton
import io.github.m201200.anime365.shared.R
import io.github.m201200.anime365.shared.episode.EpisodePage
import io.github.m201200.anime365.shared.home.HomeSection
import io.github.m201200.anime365.shared.loading.LoadState
import io.github.m201200.anime365.shared.login.BrowserLoginState
import io.github.m201200.anime365.shared.uploadDate

private const val PHONE_SIDEWAYS = "spec:width=832dp,height=384dp,dpi=320"
private const val TABLET_UPRIGHT = "spec:width=800dp,height=1280dp,dpi=240"
private const val TABLET_SIDEWAYS = "spec:width=1280dp,height=800dp,dpi=240"

@Composable
private fun PreviewTheme(content: @Composable () -> Unit) {
    MobileTheme { Surface(content = content) }
}

@Preview(locale = "ru")
@Composable
private fun LoginPreview() = PreviewTheme {
    LoginContent(isBusy = false, error = null, onLogin = { _, _ -> }, onBrowser = {}, onGuest = {})
}

@Preview(locale = "ru")
@Composable
private fun BrowserLoginPreview() = PreviewTheme {
    BrowserLoginDialog(BrowserLoginState.Waiting("", "012345"), {}, {}, {})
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
        onAllWatchNext = {},
        onAllOngoing = {},
        onAllRecent = {},
    )
}

@Preview(locale = "ru")
@Composable
private fun TabsBarPreview() = PreviewTheme { TabsBar(Tab.CATALOG, onSelect = {}) }

@Preview(name = "Phone sideways", locale = "ru", device = PHONE_SIDEWAYS)
@Preview(name = "Tablet upright", locale = "ru", device = TABLET_UPRIGHT)
@Preview(name = "Tablet sideways", locale = "ru", device = TABLET_SIDEWAYS)
private annotation class WidePreviews

@WidePreviews
@Composable
private fun HomeWidePreview() = PreviewTheme {
    Row {
        TabsRail(Tab.HOME, isSignedIn = true, onSelect = {}, onAccount = {})
        HomePreview()
    }
}

@WidePreviews
@Composable
private fun CatalogWidePreview() = PreviewTheme {
    Row {
        TabsRail(Tab.CATALOG, isSignedIn = true, onSelect = {}, onAccount = {})
        CatalogSample(isCards = true)
    }
}

@WidePreviews
@Composable
private fun ListWidePreview() = PreviewTheme {
    Row {
        TabsRail(Tab.LIST, isSignedIn = false, onSelect = {}, onAccount = {})
        ListPreview()
    }
}

@WidePreviews
@Composable
private fun SeriesWidePreview() = SeriesPreview()

@WidePreviews
@Composable
private fun SeriesUnlistedWidePreview() = SeriesUnlistedPreview()

@WidePreviews
@Composable
private fun SeriesLoadingWidePreview() = SeriesLoadingPreview()

@WidePreviews
@Composable
private fun ProfileWidePreview() = ProfilePreview()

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
        onAllWatchNext = {},
        onAllOngoing = {},
        onAllRecent = {},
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
        onAllWatchNext = {},
        onAllOngoing = {},
        onAllRecent = {},
    )
}

@Preview(locale = "ru")
@Composable
private fun RecentPagePreview() = PreviewTheme {
    SectionPage(
        title = R.string.home_recent,
        state = LoadState.Ready(sampleRecent),
        isCards = true,
        onToggleView = {},
        onRetry = {},
        onBack = {},
        cardSkeleton = {},
        groupTitle = { it.episode?.uploadDate.orEmpty() },
    ) { translation, modifier ->
        RecentCard(translation, isCard = true, onEpisode = {}, modifier = modifier)
    }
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
private fun SeriesPreview() = PreviewTheme { SeriesSample(sampleEntries[1]) }

@Preview(locale = "ru")
@Composable
private fun SeriesUnlistedPreview() = PreviewTheme { SeriesSample(entry = null) }

@Composable
private fun SeriesSample(entry: ListEntry?) {
    SeriesContent(sampleSeries[0], entry, onEpisode = {}, onGenre = {}, onSeason = {}) {
        SeriesActions(
            sampleSeries[0],
            entry,
            isAdding = false,
            addError = null,
            onEpisode = {},
            onAdd = {},
            onEdit = {},
        )
    }
}

@Preview(locale = "ru")
@Composable
private fun SeriesLoadingPreview() = PreviewTheme { SeriesSkeleton(hasActions = true) }

@Preview(locale = "ru", widthDp = 384, heightDp = 700)
@Composable
private fun EpisodeSidePreview() = PreviewTheme {
    EpisodeSideContent(sampleSeries[0], episodeId = 3, sampleEntries[1], onSeries = {}, onEpisode = {}) {
        ListEntryCard(sampleEntries[1], episodeTotal = 12) {}
    }
}

@Preview(locale = "ru", widthDp = 384, heightDp = 700)
@Composable
private fun EpisodeSideLoadingPreview() = PreviewTheme { EpisodeSideSkeleton(hasListEntry = true) }

@Preview(locale = "ru")
@Composable
private fun EpisodePreview() = PreviewTheme {
    EpisodeContent(
        page = EpisodePage(sampleSeries[0], sampleEpisodes[1]),
        selected = sampleTranslations[1],
        onTranslation = {},
        onOtherEpisode = {},
    )
}

@Preview(locale = "ru", widthDp = 411, heightDp = 231)
@Composable
private fun PlayerPreview() = PreviewTheme { PlayerSample(isFullscreen = false) }

@Preview(locale = "ru", widthDp = 411, heightDp = 231)
@Composable
private fun PlayerBeforeStartPreview() = PreviewTheme { PlayerSample(isFullscreen = false, isStarted = false) }

@Preview(locale = "ru", widthDp = 800, heightDp = 360)
@Composable
private fun PlayerFullscreenPreview() = PreviewTheme { PlayerSample(isFullscreen = true) }

@Preview(locale = "ru", widthDp = 411, heightDp = 231)
@Composable
private fun PlayerResumePreview() = PreviewTheme {
    PlayerSample(isFullscreen = false, positionMs = 3_000)
    Box(contentAlignment = Alignment.BottomCenter) {
        ResumeOffer(resumeMs = 754_000, onResume = {}, onDismiss = {}, modifier = Modifier.padding(bottom = 40.dp))
    }
}

@Preview(locale = "ru", widthDp = 411, heightDp = 231)
@Composable
private fun PlayerSubtitlesFailurePreview() = PreviewTheme {
    PlayerSample(isFullscreen = false)
    Box(contentAlignment = Alignment.BottomCenter) {
        SubtitlesFailure(onRetry = {}, modifier = Modifier.padding(bottom = 48.dp))
    }
}

@Preview(locale = "ru", widthDp = 411, heightDp = 231)
@Composable
private fun PlayerScreenshotPreview() = PreviewTheme {
    PlayerSample(isFullscreen = false)
    Box(contentAlignment = Alignment.BottomCenter) {
        ScreenshotMessage("Pictures/Anime 365", onShare = {}, modifier = Modifier.padding(bottom = 40.dp))
    }
}

@Preview(locale = "ru")
@Composable
private fun SubtitleMenuPreview() = PreviewTheme {
    SubtitleMenuContent(isShown = true, onShow = {}, offsetMs = -300, onOffset = {}, size = 120, onSize = {})
}

@Composable
private fun PlayerSample(isFullscreen: Boolean, isStarted: Boolean = true, positionMs: Long = 754_000) {
    PlayerControls(
        title = "Фрирен · 5 серия",
        isStarted = isStarted,
        isPlaying = isStarted,
        isBuffering = false,
        positionMs = if (isStarted) positionMs else 0,
        durationMs = 1_420_000,
        heights = listOf(1080, 720, 480),
        heightsError = null,
        height = 1080,
        isFullscreen = isFullscreen,
        subtitles = SubtitleOptions(isShown = true, offsetMs = 0, size = 100, onShow = {}, onAdjust = { _, _ -> }),
        actions = PlayerActions(
            onTogglePlaying = {},
            onSeekBy = {},
            onSeekTo = {},
            onOpenHeights = {},
            onHeight = {},
            onFullscreen = {},
            onScreenshot = if (isStarted) ({}) else null,
            onPrevious = null,
            onNext = {},
            onShowTracks = if (isFullscreen) ({}) else null,
            onHide = {},
        ),
    )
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
    ProfileContent(
        user = user,
        version = "1.0",
        screenshotFolder = ScreenshotFolderOptions("Pictures/Кадры", onChoose = {}, onReset = {}),
        onRetry = {},
        onLink = {},
        onLogout = {},
    )
}

@Preview(locale = "ru")
@Composable
private fun GuestListPreview() = PreviewTheme { GuestListScreen(onLogin = {}) }
