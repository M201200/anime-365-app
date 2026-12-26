package io.github.m201200.anime365.episode

import android.content.pm.ActivityInfo
import android.graphics.Rect
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toAndroidRect
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.roundToIntRect
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import io.github.m201200.anime365.components.BorderButton
import io.github.m201200.anime365.components.Loaded
import io.github.m201200.anime365.components.MessageBox
import io.github.m201200.anime365.components.hasTwoPanes
import io.github.m201200.anime365.components.sideInsetsPadding
import io.github.m201200.anime365.core.api.Episode
import io.github.m201200.anime365.core.api.Translation
import io.github.m201200.anime365.core.downloads.DownloadStatus
import io.github.m201200.anime365.downloads.EpisodeDownloads
import io.github.m201200.anime365.downloads.TranslationDownload
import io.github.m201200.anime365.shared.AppServices
import io.github.m201200.anime365.shared.Palette
import io.github.m201200.anime365.shared.R
import io.github.m201200.anime365.shared.authors
import io.github.m201200.anime365.shared.displayTitle
import io.github.m201200.anime365.shared.downloads.commonStatus
import io.github.m201200.anime365.shared.episode.EpisodePage
import io.github.m201200.anime365.shared.episode.EpisodeViewModel
import io.github.m201200.anime365.shared.episode.PlayerState
import io.github.m201200.anime365.shared.loading.LoadState
import io.github.m201200.anime365.shared.originalTitle
import io.github.m201200.anime365.shared.translationTypeText
import kotlinx.coroutines.launch

private const val PLAYER_PANE_SHARE = 0.7f

@Composable
fun EpisodeScreen(
    services: AppServices,
    episodeId: Int,
    onSeries: (Int) -> Unit,
    onOtherEpisode: (Int) -> Unit,
    onDownloads: () -> Unit,
    onBack: () -> Unit,
) {
    val model = viewModel { EpisodeViewModel(services, episodeId) }
    val page = model.page.value
    var isFullscreenChosen by rememberSaveable { mutableStateOf(false) }
    var isLockChosen by rememberSaveable { mutableStateOf(false) }
    var orientation by rememberSaveable { mutableIntStateOf(ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED) }
    val isSideways = isPhoneSideways()
    val canBeFullscreen =
        services.session.isSignedIn && (model.page.state == LoadState.Loading || model.translation != null)
    val isInPictureInPicture = isInPictureInPicture()
    var playerBounds by remember { mutableStateOf(Rect()) }
    val isFullscreen = isInPictureInPicture || (canBeFullscreen && (isFullscreenChosen || isSideways))
    val isLocked = isLockChosen && isFullscreen && model.player.state is PlayerState.Ready
    val enterFullscreen = {
        isFullscreenChosen = true
        orientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
    }
    val exitFullscreen = {
        isFullscreenChosen = false
        orientation =
            if (isSideways) ActivityInfo.SCREEN_ORIENTATION_PORTRAIT else ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
    }
    val isTwoPane = hasTwoPanes() && !isFullscreen
    val scope = rememberCoroutineScope()
    val fullPageScroll = rememberScrollState()
    val smallWindowScroll = rememberScrollState()
    val pageScroll = if (isInPictureInPicture) smallWindowScroll else fullPageScroll
    val contentState = rememberSaveableStateHolder()
    val slide = remember { Animatable(0f) }
    val shownVideo = Triple(isFullscreen, episodeId, model.translation)
    var lastShownVideo by remember { mutableStateOf(shownVideo) }

    val downloads = services.downloads.episodes.collectAsStateWithLifecycle()
    val active = services.downloads.active.collectAsStateWithLifecycle()
    val savedHeights by remember(model) {
        derivedStateOf {
            downloads.value.orEmpty().map { it.download }
                .filter { it.translationId == model.translation?.id && it.status == DownloadStatus.DONE }
                .map { it.height }
        }
    }
    val downloadButton: @Composable (Translation) -> Unit = { translation ->
        if (services.session.isSignedIn) {
            val own by remember(translation.id) {
                derivedStateOf {
                    downloads.value.orEmpty().map { it.download }.filter { it.translationId == translation.id }
                }
            }
            val progress by remember(translation.id) {
                derivedStateOf { active.value?.takeIf { current -> own.any { it.id == current.id } } }
            }
            TranslationDownload(commonStatus(own), progress) { model.openDownloadPanel(translation) }
        }
    }

    LaunchedEffect(episodeId) { model.open(episodeId) }
    LaunchedEffect(shownVideo, isInPictureInPicture) {
        if (isInPictureInPicture || shownVideo == lastShownVideo) return@LaunchedEffect
        lastShownVideo = shownVideo
        pageScroll.animateScrollTo(0)
    }
    LaunchedEffect(canBeFullscreen) {
        if (!canBeFullscreen && isFullscreenChosen) {
            isFullscreenChosen = false
            orientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        }
    }
    LaunchedEffect(isFullscreen) { if (!isFullscreen) isLockChosen = false }
    LifecycleStartEffect(model) { onStopOrDispose { model.pause() } }
    BackHandler(isFullscreen) {
        if (pageScroll.value > 0) scope.launch { pageScroll.animateScrollTo(0) } else exitFullscreen()
    }
    ScreenOrientation(orientation, isInPictureInPicture) {
        if (isSideways) isFullscreenChosen = false
        orientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
    }
    if (isFullscreen && !isInPictureInPicture) HiddenSystemBars()
    val enterPictureInPicture = rememberPictureInPicture(model.player, playerBounds)

    Column(
        if (isFullscreen) {
            Modifier
                .fillMaxSize()
                .verticalScroll(pageScroll, overscrollEffect = null, enabled = page != null && !isLocked)
        } else {
            Modifier.fillMaxSize().sideInsetsPadding()
        },
    ) {
        if (!isFullscreen) {
            EpisodeBar(page) {
                if (page == null || page.isOffline) {
                    onBack()
                } else {
                    onSeries(page.series.id)
                }
            }
        }
        Row(if (isTwoPane) Modifier.verticalScroll(pageScroll) else Modifier) {
            Column(Modifier.weight(PLAYER_PANE_SHARE)) {
                SlideDownBox(
                    slide = slide,
                    isFullscreen = isFullscreen,
                    isInPictureInPicture = isInPictureInPicture,
                    canSlide = {
                        !isLocked && pageScroll.value == 0 && (isFullscreen || enterPictureInPicture != null)
                    },
                    onSlideDown = { slidBy ->
                        if (isFullscreen) {
                            exitFullscreen()
                            false
                        } else {
                            enterPictureInPicture?.invoke(slidBy) ?: false
                        }
                    },
                    modifier = Modifier.onGloballyPositioned {
                        if (!isInPictureInPicture) playerBounds = it.boundsInWindow().roundToIntRect().toAndroidRect()
                    },
                ) {
                    PlayerArea(
                        player = model.player,
                        settings = services.settings,
                        savedHeights = savedHeights,
                        title = VideoTitle(
                            series = page?.series?.displayTitle.orEmpty(),
                            original = page?.series?.originalTitle.orEmpty(),
                            episode = page?.episode?.episodeFull.orEmpty(),
                            translation = model.translation?.let {
                                "${stringResource(translationTypeText(it.type))} · ${authorsText(it)}"
                            }.orEmpty(),
                        ),
                        isGuest = !services.session.isSignedIn,
                        isFullscreen = isFullscreen,
                        isInPictureInPicture = isInPictureInPicture,
                        isLocked = isLocked,
                        onPlay = model::play.takeIf { model.translation != null },
                        onLock = {
                            isLockChosen = it
                            if (it) scope.launch { pageScroll.animateScrollTo(0) }
                        },
                        onFullscreen = if (isFullscreen) exitFullscreen else enterFullscreen,
                        onPrevious = page?.previous?.let { { onOtherEpisode(it.id) } },
                        onNext = page?.next?.let { { onOtherEpisode(it.id) } },
                        onShowTracks = {
                            scope.launch { pageScroll.animateScrollTo(pageScroll.viewportSize) }
                            Unit
                        }.takeIf { isFullscreen && page != null },
                        modifier = Modifier.fillMaxWidth().height(playerHeight(isFullscreen, isTwoPane)),
                    )
                }
                if (!isInPictureInPicture) {
                    EpisodeDownloads(services, model, onDownloads)
                    contentState.SaveableStateProvider(episodeId) {
                        if (isTwoPane) {
                            Loaded(model.page.state, model.page::refresh, Modifier.fillMaxWidth()) {
                                EpisodeContent(
                                    page = it,
                                    selected = model.translation,
                                    onTranslation = model::select,
                                    onOtherEpisode = onOtherEpisode,
                                    downloadButton = downloadButton,
                                    modifier = Modifier.shrinkOnSlide(slide),
                                )
                            }
                        } else if (!isFullscreen) {
                            Loaded(model.page.state, model.page::refresh, Modifier.fillMaxSize()) {
                                EpisodeContent(
                                    page = it,
                                    selected = model.translation,
                                    onTranslation = model::select,
                                    onOtherEpisode = onOtherEpisode,
                                    downloadButton = downloadButton,
                                    modifier = Modifier.shrinkOnSlide(slide),
                                    menusScroll = rememberScrollState(),
                                )
                            }
                        } else if (page != null) {
                            Box(Modifier.sideInsetsPadding()) {
                                EpisodeContent(page, model.translation, model::select, onOtherEpisode, downloadButton)
                            }
                        }
                    }
                }
            }
            if (isTwoPane) {
                val series = model.series
                val sideModifier = Modifier.weight(1 - PLAYER_PANE_SHARE)
                if (series != null) {
                    EpisodeSide(services, series, episodeId, { onSeries(series.id) }, onOtherEpisode, sideModifier)
                } else if (model.page.state == LoadState.Loading) {
                    EpisodeSideSkeleton(hasListEntry = services.session.isSignedIn, sideModifier)
                } else {
                    Spacer(sideModifier)
                }
            }
        }
    }
}

@Composable
private fun playerHeight(isFullscreen: Boolean, isTwoPane: Boolean): Dp {
    val window = LocalWindowInfo.current.containerDpSize
    val width = if (isTwoPane) window.width * PLAYER_PANE_SHARE else window.width
    return if (isFullscreen) window.height else minOf(width * 9 / 16, window.height * 0.6f)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EpisodeBar(page: EpisodePage?, onBack: () -> Unit) {
    TopAppBar(
        title = {
            Column {
                Text(
                    page?.series?.displayTitle.orEmpty(),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(page?.episode?.episodeFull.orEmpty(), style = MaterialTheme.typography.bodyMedium)
            }
        },
        navigationIcon = {
            IconButton(onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.back)) }
        },
        colors = TopAppBarDefaults.topAppBarColors(containerColor = Palette.bar),
    )
}

@Composable
internal fun EpisodeContent(
    page: EpisodePage,
    selected: Translation?,
    onTranslation: (Translation) -> Unit,
    onOtherEpisode: (Int) -> Unit,
    downloadButton: @Composable (Translation) -> Unit,
    modifier: Modifier = Modifier,
    menusScroll: ScrollState? = null,
) {
    Column(modifier) {
        NeighbourButtons(page, onOtherEpisode)
        if (page.translations.isEmpty()) {
            MessageBox(stringResource(R.string.episode_no_translations), Modifier.fillMaxWidth())
        } else {
            val menusModifier =
                if (menusScroll == null) Modifier else Modifier.fillMaxSize().verticalScroll(menusScroll)
            TranslationMenus(page, selected, onTranslation, downloadButton, menusModifier)
        }
    }
}

@Composable
private fun TranslationMenus(
    page: EpisodePage,
    selected: Translation?,
    onTranslation: (Translation) -> Unit,
    downloadButton: @Composable (Translation) -> Unit,
    modifier: Modifier,
) {
    var expandedType by rememberSaveable(page.episode.id) { mutableStateOf(selected?.type) }
    var openedType by remember(page.episode.id) { mutableStateOf<String?>(null) }

    Column(
        modifier
            .windowInsetsPadding(WindowInsets.navigationBars.only(WindowInsetsSides.Bottom))
            .padding(top = 8.dp, bottom = 16.dp),
    ) {
        page.translations.forEach { (type, translations) ->
            val isExpanded = type == expandedType
            val header = remember(type) { BringIntoViewRequester() }
            LaunchedEffect(openedType == type) {
                if (openedType != type) return@LaunchedEffect
                withFrameNanos {}
                header.bringIntoView()
            }
            Surface(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceContainer,
            ) {
                Column {
                    TranslationMenuHeader(
                        title = stringResource(translationTypeText(type)),
                        count = translations.size,
                        selected = selected?.takeIf { it.type == type && !isExpanded },
                        isExpanded = isExpanded,
                        modifier = Modifier.bringIntoViewRequester(header),
                        onClick = {
                            expandedType = if (isExpanded) null else type
                            openedType = expandedType
                        },
                    )
                    if (isExpanded) {
                        HorizontalDivider()
                        Column(Modifier.padding(4.dp)) {
                            translations.forEach { translation ->
                                TranslationRow(translation, translation.id == selected?.id, downloadButton) {
                                    onTranslation(translation)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TranslationMenuHeader(
    title: String,
    count: Int,
    selected: Translation?,
    isExpanded: Boolean,
    onClick: () -> Unit,
    modifier: Modifier,
) {
    val action = stringResource(if (isExpanded) R.string.collapse else R.string.expand)
    Row(
        modifier
            .clickable(onClickLabel = action, onClick = onClick)
            .heightIn(min = 48.dp)
            .padding(horizontal = 16.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text("$title · $count", style = MaterialTheme.typography.titleSmall)
            if (selected != null) {
                Text(
                    authorsText(selected),
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }
        Icon(if (isExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown, action)
    }
}

@Composable
internal fun authorsText(translation: Translation): String =
    translation.authors.ifBlank { stringResource(R.string.translation_unknown_author) }

@Composable
private fun NeighbourButtons(page: EpisodePage, onOpen: (Int) -> Unit) {
    if (page.previous == null && page.next == null) return
    Row(
        Modifier.fillMaxWidth().padding(start = 16.dp, top = 8.dp, end = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(Modifier.weight(1f)) {
            page.previous?.let { episode ->
                BorderButton({ onOpen(episode.id) }, Modifier.fillMaxWidth()) {
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, stringResource(R.string.episode_previous))
                    EpisodeName(episode)
                }
            }
        }
        Box(Modifier.weight(1f)) {
            page.next?.let { episode ->
                BorderButton({ onOpen(episode.id) }, Modifier.fillMaxWidth()) {
                    EpisodeName(episode)
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, stringResource(R.string.episode_next))
                }
            }
        }
    }
}

@Composable
private fun RowScope.EpisodeName(episode: Episode) {
    Text(
        episode.episodeFull,
        Modifier.weight(1f, fill = false).padding(horizontal = 4.dp),
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
}

@Composable
private fun TranslationRow(
    translation: Translation,
    isSelected: Boolean,
    downloadButton: @Composable (Translation) -> Unit,
    onClick: () -> Unit,
) {
    ListItem(
        selected = isSelected,
        onClick = onClick,
        leadingContent = { RadioButton(isSelected, onClick = null) },
        trailingContent = { downloadButton(translation) },
        colors = ListItemDefaults.colors(
            containerColor = Color.Transparent,
            selectedContainerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
        ),
    ) {
        Text(authorsText(translation))
    }
}
