package io.github.m201200.anime365.tv.previews

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.tooling.preview.Preview
import androidx.tv.material3.DrawerValue
import androidx.tv.material3.ModalNavigationDrawer
import androidx.tv.material3.rememberDrawerState
import io.github.m201200.anime365.core.CatalogFilters
import io.github.m201200.anime365.core.api.ApiErrorKind
import io.github.m201200.anime365.core.api.ApiException
import io.github.m201200.anime365.core.api.Description
import io.github.m201200.anime365.core.api.DisplayDate
import io.github.m201200.anime365.core.api.Episode
import io.github.m201200.anime365.core.api.Genre
import io.github.m201200.anime365.core.api.ListSeries
import io.github.m201200.anime365.core.api.SITE_URL
import io.github.m201200.anime365.core.api.Series
import io.github.m201200.anime365.core.api.User
import io.github.m201200.anime365.core.api.WatchNextItem
import io.github.m201200.anime365.core.api.genres
import io.github.m201200.anime365.core.updates.AppUpdate
import io.github.m201200.anime365.shared.R
import io.github.m201200.anime365.shared.loading.LoadState
import io.github.m201200.anime365.shared.login.BrowserLoginState
import io.github.m201200.anime365.shared.updates.UpdateStage
import io.github.m201200.anime365.tv.TvTheme
import io.github.m201200.anime365.tv.catalog.CatalogContent
import io.github.m201200.anime365.tv.components.SkeletonGrid
import io.github.m201200.anime365.tv.home.HomeContent
import io.github.m201200.anime365.tv.login.LoginContent
import io.github.m201200.anime365.tv.login.QrLoginContent
import io.github.m201200.anime365.tv.navigation.Menu
import io.github.m201200.anime365.tv.navigation.Page
import io.github.m201200.anime365.tv.profile.ProfileContent
import io.github.m201200.anime365.tv.series.ListCard
import io.github.m201200.anime365.tv.series.SeriesContent
import io.github.m201200.anime365.tv.series.SeriesSkeleton
import io.github.m201200.anime365.tv.series.WatchButton
import io.github.m201200.anime365.tv.settings.SettingsContent
import io.github.m201200.anime365.tv.updates.UpdateContent

private const val TV_SCREEN = "spec:width=960dp,height=540dp,dpi=320"

private val watchNext = List(8) {
    WatchNextItem(
        episode = Episode(id = it, episodeFull = "${it + 1} серия"),
        series = ListSeries(it, "Провожающая в последний путь Фрирен / Sousou no Frieren"),
        displayDate = DisplayDate(text = "вышла 09.12.26"),
    )
}

private val ongoing = List(8) {
    Series(
        id = it,
        genres = genres.take(it + 1),
        titles = mapOf("romaji" to "One Piece", "ru" to "Ван-Пис"),
        season = "Осень 1999",
        myAnimeListScore = 8.7,
    )
}

private val series = ongoing.last().copy(
    type = "tv",
    typeTitle = "ТВ сериал",
    numberOfEpisodes = 12,
    descriptions = listOf(Description(value = "Монки Д. Луффи отправляется на поиски сокровища. ".repeat(12))),
    episodes = List(12) {
        Episode(
            id = it,
            episodeFull = "${it + 1} серия",
            episodeInt = it + 1.0,
            episodeType = "tv",
            isActive = 1,
        )
    },
)

@Preview(device = TV_SCREEN)
@Composable
private fun LoginPreview() = TvTheme {
    LoginContent(isBusy = false, error = null, onLogin = { _, _ -> }, onQr = {}, onGuest = {})
}

@Preview(device = TV_SCREEN)
@Composable
private fun QrLoginStartingPreview() = QrLoginSample(BrowserLoginState.Starting)

@Preview(device = TV_SCREEN)
@Composable
private fun QrLoginPreview() = QrLoginSample(
    BrowserLoginState.Waiting("https://smotret-anime.com/qrLogin/confirm?" + "example-".repeat(8), "012345"),
)

@Preview(device = TV_SCREEN)
@Composable
private fun QrLoginFailedPreview() = QrLoginSample(BrowserLoginState.Failed(R.string.login_code_expired))

@Composable
private fun QrLoginSample(state: BrowserLoginState) = TvTheme {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        QrLoginContent(state, SITE_URL, remember { FocusRequester() }, {}, {}, {})
    }
}

@Preview(device = TV_SCREEN)
@Composable
private fun HomePreview() = TvTheme {
    HomeContent(LoadState.Ready(watchNext), LoadState.Ready(ongoing), LoadState.Loading, {}, {}, {}, {})
}

@Preview(device = TV_SCREEN)
@Composable
private fun HomeLoadingPreview() = TvTheme {
    HomeContent(LoadState.Ready(emptyList()), LoadState.Loading, LoadState.Loading, {}, {}, {}, {})
}

@Preview(device = TV_SCREEN)
@Composable
private fun HomeOfflinePreview() = TvTheme {
    val failure = LoadState.Failed(ApiException(ApiErrorKind.NETWORK))
    HomeContent(failure, failure, failure, {}, {}, {}, {})
}

@Preview(device = TV_SCREEN)
@Composable
private fun SeriesPreview() = TvTheme {
    SeriesContent(
        series = series,
        entry = null,
        hasActions = true,
        onEpisode = {},
        onGenre = {},
        onSeason = {},
        listCard = {
            ListCard(entry = null, isLoading = false, episodeTotal = 12, addError = null, onAdd = {}, onEdit = {})
        },
    ) { WatchButton(series, entry = null, onEpisode = {}) }
}

@Preview(device = TV_SCREEN)
@Composable
private fun CatalogPreview() = TvTheme {
    CatalogContent(
        query = "",
        filters = CatalogFilters(
            genres = setOf(Genre(4, "Комедия")),
            excludedGenres = setOf(Genre(8, "Драма")),
            firstYear = 2020,
            minRating = 7.0,
        ),
        series = ongoing,
        isLoading = true,
        isComplete = false,
        isPaused = false,
        error = null,
        loadedCount = ongoing.size,
        onType = {},
        onOpenFilters = {},
        onLoadMore = {},
        onSearchFurther = {},
        onRetry = {},
        onSeries = {},
    )
}

@Preview(device = TV_SCREEN)
@Composable
private fun ProfilePreview() = ProfileSample(
    LoadState.Ready(User(id = 1, name = "Луффи", isPremium = true, premiumUntil = "2027-03-01 00:00:00")),
)

@Preview(device = TV_SCREEN)
@Composable
private fun SeriesLoadingPreview() = TvTheme { SeriesSkeleton(hasActions = true) }

@Preview(device = TV_SCREEN)
@Composable
private fun ProfileLoadingPreview() = ProfileSample(LoadState.Loading)

@Composable
private fun ProfileSample(user: LoadState<User>) = TvTheme {
    ProfileContent(user, onRetry = {}, onLink = {}, onLogout = {})
}

@Preview(device = TV_SCREEN)
@Composable
private fun SettingsPreview() = TvTheme {
    SettingsContent(
        site = "smotret-anime.com",
        onSite = {},
        seekSeconds = 10,
        onSeekStep = {},
        showsClosedMenu = false,
        onClosedMenu = {},
        dimming = "Через 5 мин. без нажатий, на 70%",
        onDimming = {},
        version = "1.0",
        versionDetails = "Проверить обновления",
        onVersion = {},
        onLink = {},
    )
}

@Preview(device = TV_SCREEN)
@Composable
private fun GridLoadingPreview() = TvTheme { SkeletonGrid(hasGroups = true) }

@Preview(device = TV_SCREEN)
@Composable
private fun ClosedMenuPreview() = MenuPreview(DrawerValue.Closed)

@Preview(device = TV_SCREEN)
@Composable
private fun OpenMenuPreview() = MenuPreview(DrawerValue.Open)

@Composable
private fun MenuPreview(state: DrawerValue) = TvTheme {
    ModalNavigationDrawer(
        drawerState = rememberDrawerState(state),
        drawerContent = {
            Menu(
                selected = Page.ONGOING,
                expanded = Page.HOME,
                isSignedIn = true,
                isHiddenWhenClosed = false,
                isRequested = { false },
                onFocus = {},
                onEnter = {},
                onClose = {},
                onClick = {},
                onUpdate = {},
            )
        },
    ) {}
}

@Preview(device = TV_SCREEN)
@Composable
private fun UpdatePreview() = UpdateSample(UpdateStage.Offer)

@Preview(device = TV_SCREEN)
@Composable
private fun UpdateDownloadPreview() = UpdateSample(UpdateStage.Downloading)

@Composable
private fun UpdateSample(stage: UpdateStage) = TvTheme {
    UpdateContent(
        AppUpdate("1.1", "- Обновления внутри приложения\n- Исправлены мелкие ошибки", "", 20_000_000),
        stage,
        downloadedBytes = 8_000_000,
        focus = remember { FocusRequester() },
        onInstall = {},
        onClose = {},
    )
}
