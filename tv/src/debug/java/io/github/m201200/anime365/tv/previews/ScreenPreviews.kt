package io.github.m201200.anime365.tv.previews

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import androidx.tv.material3.DrawerValue
import androidx.tv.material3.ModalNavigationDrawer
import androidx.tv.material3.rememberDrawerState
import io.github.m201200.anime365.core.api.Description
import io.github.m201200.anime365.core.api.DisplayDate
import io.github.m201200.anime365.core.api.Episode
import io.github.m201200.anime365.core.api.ListSeries
import io.github.m201200.anime365.core.api.Series
import io.github.m201200.anime365.core.api.WatchNextItem
import io.github.m201200.anime365.core.api.genres
import io.github.m201200.anime365.shared.R
import io.github.m201200.anime365.shared.loading.LoadState
import io.github.m201200.anime365.tv.TvTheme
import io.github.m201200.anime365.tv.home.HomeContent
import io.github.m201200.anime365.tv.login.LoginContent
import io.github.m201200.anime365.tv.navigation.Menu
import io.github.m201200.anime365.tv.navigation.Page
import io.github.m201200.anime365.tv.series.SeriesActions
import io.github.m201200.anime365.tv.series.SeriesContent
import io.github.m201200.anime365.tv.series.SeriesSkeleton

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
    LoginContent(isBusy = false, error = R.string.login_failed, onLogin = { _, _ -> }, onGuest = {})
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
private fun SeriesPreview() = TvTheme {
    SeriesContent(series, entry = null, hasActions = true, onEpisode = {}) {
        SeriesActions(series, entry = null, isAdding = false, addError = null, onEpisode = {}, onAdd = {})
    }
}

@Preview(device = TV_SCREEN)
@Composable
private fun SeriesLoadingPreview() = TvTheme { SeriesSkeleton() }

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
                isRequested = { false },
                onFocus = {},
                onEnter = {},
                onClose = {},
                onClick = {},
            )
        },
    ) {}
}
