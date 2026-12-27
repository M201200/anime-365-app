package io.github.m201200.anime365.previews

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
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
import io.github.m201200.anime365.core.api.SITE_URL
import io.github.m201200.anime365.core.api.Translation
import io.github.m201200.anime365.core.api.User
import io.github.m201200.anime365.core.downloads.DownloadStatus
import io.github.m201200.anime365.core.updates.AppUpdate
import io.github.m201200.anime365.downloads.DownloadActions
import io.github.m201200.anime365.downloads.DownloadAllContent
import io.github.m201200.anime365.downloads.DownloadChoice
import io.github.m201200.anime365.downloads.DownloadChoiceActions
import io.github.m201200.anime365.downloads.DownloadPanelContent
import io.github.m201200.anime365.downloads.DownloadsContent
import io.github.m201200.anime365.downloads.PanelActions
import io.github.m201200.anime365.downloads.Removal
import io.github.m201200.anime365.downloads.RemovalDialog
import io.github.m201200.anime365.downloads.TranslationDownload
import io.github.m201200.anime365.episode.EpisodeContent
import io.github.m201200.anime365.episode.EpisodeSideContent
import io.github.m201200.anime365.episode.EpisodeSideSkeleton
import io.github.m201200.anime365.episode.Jump
import io.github.m201200.anime365.episode.JumpLine
import io.github.m201200.anime365.episode.JumpSign
import io.github.m201200.anime365.episode.PlayerActions
import io.github.m201200.anime365.episode.PlayerControls
import io.github.m201200.anime365.episode.PlayingSign
import io.github.m201200.anime365.episode.ResumeOffer
import io.github.m201200.anime365.episode.ScreenshotMessage
import io.github.m201200.anime365.episode.SubtitleMenuContent
import io.github.m201200.anime365.episode.SubtitleOptions
import io.github.m201200.anime365.episode.SubtitlesFailure
import io.github.m201200.anime365.episode.VideoTitle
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
import io.github.m201200.anime365.profile.SavedFiles
import io.github.m201200.anime365.series.ListEntryCard
import io.github.m201200.anime365.series.SeriesActions
import io.github.m201200.anime365.series.SeriesContent
import io.github.m201200.anime365.series.SeriesSkeleton
import io.github.m201200.anime365.settings.FolderOptions
import io.github.m201200.anime365.settings.MoveDialog
import io.github.m201200.anime365.settings.MoveOptions
import io.github.m201200.anime365.settings.SettingsContent
import io.github.m201200.anime365.settings.SiteDialog
import io.github.m201200.anime365.shared.R
import io.github.m201200.anime365.shared.downloads.ActiveDownload
import io.github.m201200.anime365.shared.downloads.DownloadPanel
import io.github.m201200.anime365.shared.downloads.FileMove
import io.github.m201200.anime365.shared.downloads.SavedEpisode
import io.github.m201200.anime365.shared.downloads.SeasonPage
import io.github.m201200.anime365.shared.episode.EpisodePage
import io.github.m201200.anime365.shared.home.HomeSection
import io.github.m201200.anime365.shared.loading.LoadState
import io.github.m201200.anime365.shared.login.BrowserLoginState
import io.github.m201200.anime365.shared.updates.UpdateStage
import io.github.m201200.anime365.shared.uploadDate
import io.github.m201200.anime365.updates.UpdateDialogContent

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
    BrowserLoginDialog(BrowserLoginState.Waiting("", "012345"), SITE_URL, {}, {}, {}, {})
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
        onSettings = {},
        onUpdate = {},
        onDownloads = {},
        hasDownloads = true,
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
        TabsRail(Tab.HOME, isSignedIn = true, onSelect = {}, onAccount = {}, onSettings = {}, onUpdate = {})
        HomePreview()
    }
}

@WidePreviews
@Composable
private fun CatalogWidePreview() = PreviewTheme {
    Row {
        TabsRail(Tab.CATALOG, isSignedIn = true, onSelect = {}, onAccount = {}, onSettings = {}, onUpdate = {})
        CatalogSample(isCards = true)
    }
}

@WidePreviews
@Composable
private fun ListWidePreview() = PreviewTheme {
    Row {
        TabsRail(Tab.LIST, isSignedIn = false, onSelect = {}, onAccount = {}, onSettings = {}, onUpdate = {})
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
private fun ProfileWidePreview() = SettingsPreview()

@Preview(locale = "ru")
@Composable
private fun HomeProblemsPreview() = PreviewTheme {
    HomeContent(
        isGuest = false,
        watchNext = LoadState.Ready(emptyList()),
        ongoing = LoadState.Failed(ApiException(ApiErrorKind.SERVER)),
        recent = LoadState.Loading,
        collapsed = emptySet(),
        onToggle = {},
        shownAsCards = setOf(HomeSection.RECENT),
        onToggleView = {},
        onRetry = {},
        onAccount = {},
        onSettings = {},
        onUpdate = {},
        onDownloads = {},
        hasDownloads = true,
        onSeries = {},
        onEpisode = {},
        onAllWatchNext = {},
        onAllOngoing = {},
        onAllRecent = {},
    )
}

@Preview(locale = "ru", heightDp = 800)
@Composable
private fun HomeOfflinePreview() = HomeOfflineSample(hasDownloads = true)

@Preview(locale = "ru", heightDp = 800)
@Composable
private fun HomeOfflineEmptyPreview() = HomeOfflineSample(hasDownloads = false)

@Composable
private fun HomeOfflineSample(hasDownloads: Boolean) = PreviewTheme {
    HomeContent(
        isGuest = false,
        watchNext = LoadState.Failed(ApiException(ApiErrorKind.NETWORK)),
        ongoing = LoadState.Loading,
        recent = LoadState.Loading,
        collapsed = emptySet(),
        onToggle = {},
        shownAsCards = emptySet(),
        onToggleView = {},
        onRetry = {},
        onAccount = {},
        onSettings = {},
        onUpdate = null,
        onDownloads = {},
        hasDownloads = hasDownloads,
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
        onSettings = {},
        onUpdate = {},
        onDownloads = {},
        hasDownloads = true,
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
    SeriesContent(sampleSeries[0], entry, onEpisode = {}, onGenre = {}, onSeason = {}, onDownloadAll = {}) {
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
        downloadButton = { translation ->
            TranslationDownload(
                status = sampleDownloads.getOrNull(sampleTranslations.indexOf(translation) * 2 - 2)?.download?.status,
                progress = null,
                onClick = {},
            )
        },
    )
}

@Preview(locale = "ru", widthDp = 384)
@Composable
private fun DownloadPanelPreview() = PreviewTheme { DownloadPanelSample(waiting = null) }

@Preview(locale = "ru", widthDp = 384)
@Composable
private fun DownloadPanelWithoutWifiPreview() = PreviewTheme {
    DownloadPanelSample(waiting = R.string.download_waits_for_wifi)
}

@Composable
private fun DownloadPanelSample(waiting: Int?) {
    val saved = sampleDownloads[0].copy(download = sampleDownloads[0].download.copy(height = 480))
    val loading = sampleDownloads[4].download.copy(
        translationId = saved.download.translationId,
        height = 720,
        status = DownloadStatus.QUEUED,
    )
    DownloadPanelContent(
        episodeTitle = "1 серия",
        panel = DownloadPanel(
            translation = sampleTranslations[0].copy(id = saved.download.translationId, qualityType = "bd"),
            heights = listOf(1080, 720, 480, 360),
            sizes = mapOf(1080 to 754_000_000, 360 to 120_000_000),
        ),
        episodes = listOf(saved, SavedEpisode(loading, 0)),
        active = ActiveDownload(loading.id, bytes = 120_000_000, totalBytes = 354_000_000).takeIf { waiting == null },
        waiting = waiting,
        actions = PanelActions({}, {}, {}, {}, {}),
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
private fun PlayerJumpPreview() = PreviewTheme {
    PlayerSample(isFullscreen = false, jump = Jump(offsetMs = 120_000, isForward = true, count = 4))
}

@Preview(locale = "ru", widthDp = 411, heightDp = 231)
@Composable
private fun PlayerHiddenJumpPreview() = PreviewTheme {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        PlayingSign(isPlaying = false)
        JumpSign(
            Jump(offsetMs = -20_000, isForward = false, count = 2),
            Modifier.align(Alignment.CenterStart).padding(horizontal = 24.dp),
        )
        JumpSign(
            Jump(offsetMs = 120_000, isForward = true, count = 4),
            Modifier.align(Alignment.CenterEnd).padding(horizontal = 24.dp),
        )
        JumpLine(754_000, 934_000, 1_420_000, Modifier.align(Alignment.BottomCenter))
    }
}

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
    PlayerSample(isFullscreen = false, canSkipOpening = false)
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
private fun PlayerSample(
    isFullscreen: Boolean,
    isStarted: Boolean = true,
    positionMs: Long = 754_000,
    canSkipOpening: Boolean = true,
    jump: Jump? = null,
) {
    PlayerControls(
        title = VideoTitle("Фрирен", "Sousou no Frieren", "5 серия", "Русские субтитры · AniSlovo"),
        isStarted = isStarted,
        isPlaying = isStarted,
        isBuffering = false,
        positionMs = if (isStarted) positionMs else 0,
        bufferedMs = if (isStarted) positionMs + 180_000 else 0,
        durationMs = 1_420_000,
        canSkipOpening = canSkipOpening,
        seekSeconds = 10,
        jump = jump,
        jumpAlpha = { 1f },
        speed = 1.25f,
        fillsScreen = false,
        heights = listOf(1080, 720, 480),
        heightsError = null,
        height = 1080,
        savedHeights = listOf(480),
        isFullscreen = isFullscreen,
        subtitles = SubtitleOptions(isShown = true, offsetMs = 0, size = 100, onShow = {}, onAdjust = { _, _ -> }),
        batteryPercent = { 63 },
        actions = PlayerActions(
            onTogglePlaying = {},
            onSeekBy = {},
            onSeekTo = {},
            onOpenHeights = {},
            onHeight = {},
            onSpeed = {},
            onFill = {},
            onLock = {},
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
private fun ProfileSample(
    user: LoadState<User>,
) = ProfileContent(
    user = user,
    downloads = SavedFiles(12, 4_600_000_000),
    images = SavedFiles(8, 19_000_000),
    onRetry = {},
    onDownloads = {},
    onImages = {},
    onLink = {},
    onLogout = {},
)

@Preview(locale = "ru")
@Composable
private fun MoveDialogPreview() = PreviewTheme { MoveDialog(12, 4_600_000_000, 0, {}, {}) }

@Preview(locale = "ru")
@Composable
private fun MoveDialogNoSpacePreview() = PreviewTheme { MoveDialog(12, 4_600_000_000, 194_000_000, {}, {}) }

@Preview(locale = "ru")
@Composable
private fun SiteDialogPreview() = PreviewTheme { SiteDialog(SITE_URL, {}, {}) }

@Preview(locale = "ru")
@Composable
private fun SettingsPreview() = PreviewTheme {
    SettingsContent(
        site = "smotret-anime.com",
        onSite = {},
        seekSeconds = 10,
        onSeekStep = {},
        downloadFolder = FolderOptions(stringResource(R.string.settings_downloads_default), {}, null),
        move = MoveOptions(12, 4_600_000_000, FileMove(1_300_000_000, 4_600_000_000), null, {}, {}),
        isWifiOnly = true,
        onWifiOnly = {},
        screenshotFolder = FolderOptions("Pictures/Anime 365", onChoose = {}, onReset = {}),
        version = "1.0",
        versionDetails = stringResource(R.string.update_check),
        onVersion = {},
        onLink = {},
    )
}

@Preview(locale = "ru")
@Composable
private fun GuestListPreview() = PreviewTheme { GuestListScreen(onLogin = {}) }

@Preview(locale = "ru")
@Composable
private fun DownloadsPreview() = PreviewTheme {
    DownloadsContent(
        episodes = sampleDownloads,
        active = ActiveDownload(3, bytes = 120_000_000, totalBytes = 354_000_000),
        waiting = null,
        actions = DownloadActions({}, {}, {}, {}, {}, {}),
        onBack = {},
    )
}

@WidePreviews
@Composable
private fun DownloadsWidePreview() = DownloadsPreview()

@Preview(locale = "ru")
@Composable
private fun EpisodeRemovalPreview() = PreviewTheme {
    RemovalDialog(Removal(sampleDownloads.take(1), isWholeAnime = false), onConfirm = {}, onDismiss = {})
}

@Preview(locale = "ru")
@Composable
private fun AnimeRemovalPreview() = PreviewTheme {
    RemovalDialog(Removal(sampleDownloads.take(4), isWholeAnime = true), onConfirm = {}, onDismiss = {})
}

@Preview(locale = "ru")
@Composable
private fun DownloadAllPreview() = PreviewTheme {
    val translations = sampleEpisodes.dropLast(1).map {
        Translation(
            it.id,
            episodeId = it.id,
            type = "voiceRu",
            authorsSummary = if (it.id == 3) "SHIZA Project" else "AniLibria",
            isActive = 1,
        )
    }
    val page = SeasonPage(sampleSeries[0], translations)
    DownloadAllContent(
        page = page,
        choice = DownloadChoice("voiceRu", "AniLibria", 1080, page.choices("voiceRu", "AniLibria"), setOf(5)),
        saved = mapOf(1 to DownloadStatus.DONE),
        waiting = R.string.download_waits_for_wifi,
        isAdding = false,
        error = null,
        actions = DownloadChoiceActions({}, {}, {}, {}, {}, {}),
    )
}

@WidePreviews
@Composable
private fun DownloadAllWidePreview() = DownloadAllPreview()

@Preview(locale = "ru")
@Composable
private fun UpdatePreview() = PreviewTheme {
    UpdateDialogContent(
        AppUpdate("1.1", "- Обновления внутри приложения\n- Исправлены мелкие ошибки", "", 20_000_000),
        UpdateStage.Offer,
        downloadedBytes = 0,
        isBlocked = false,
        onInstall = {},
        onClose = {},
    )
}
