package io.github.m201200.anime365.tv.episode

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.keepScreenOn
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Surface
import androidx.tv.material3.SurfaceDefaults
import androidx.tv.material3.Text
import io.github.m201200.anime365.core.api.Episode
import io.github.m201200.anime365.shared.AppServices
import io.github.m201200.anime365.shared.Palette
import io.github.m201200.anime365.shared.R
import io.github.m201200.anime365.shared.episode.EpisodePage
import io.github.m201200.anime365.shared.episode.EpisodeViewModel
import io.github.m201200.anime365.shared.episode.PlayerState
import io.github.m201200.anime365.shared.episode.VideoWithSubtitles
import io.github.m201200.anime365.shared.errorText
import io.github.m201200.anime365.shared.loading.LoadState
import io.github.m201200.anime365.shared.playbackTime
import io.github.m201200.anime365.tv.components.MessageWithButton
import io.github.m201200.anime365.tv.components.PlainButton
import io.github.m201200.anime365.tv.components.Spinner
import io.github.m201200.anime365.tv.dimming.KeepScreenBright
import io.github.m201200.anime365.tv.navigation.EpisodeRoute
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.delay

private val controlsTimeout = 5.seconds
private val timeBarTimeout = 1.seconds
private val lateBackTime = 1.seconds
private val liftedSubtitlesBottom = 116.dp

private val okKeys = setOf(Key.DirectionCenter, Key.Enter, Key.NumPadEnter)

private enum class FocusPlace { VIDEO, CONTROLS, PANEL, MESSAGE }

@Composable
fun EpisodeScreen(
    services: AppServices,
    route: EpisodeRoute,
    onSeriesKnown: (Int) -> Unit,
    onWatched: (EpisodePage, Long, Long) -> Unit,
    onEpisode: (Int) -> Unit,
    onLogin: () -> Unit,
) {
    if (!services.session.isSignedIn) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            MessageWithButton(
                stringResource(R.string.player_guest),
                stringResource(R.string.login_action),
                onLogin,
                isCentered = true,
            )
        }
        return
    }
    val model = viewModel { EpisodeViewModel(services, route.id, startsPlaying = true) }
    LaunchedEffect(route) { model.open(route.id, resumes = route.resumedAt > 0) }
    LaunchedEffect(model.series?.id) { model.series?.let { onSeriesKnown(it.id) } }
    PlayerScreen(model, route.id, services.settings.seekSeconds, onWatched, onEpisode)
}

@Composable
private fun PlayerScreen(
    model: EpisodeViewModel,
    episodeId: Int,
    seekSeconds: Int,
    onWatched: (EpisodePage, Long, Long) -> Unit,
    onEpisode: (Int) -> Unit,
) {
    val player = model.player
    val state = player.state
    val page = model.page.value
    val scope = rememberCoroutineScope()
    val seeking = remember(model, seekSeconds) {
        Seeking(
            scope = scope,
            pressStepMs = seekSeconds * 1_000L,
            positionMs = { player.positionMs },
            durationMs = { if (player.state is PlayerState.Ready) player.durationMs else 0 },
            isLoaded = player::isLoaded,
            onSeek = player::seekTo,
        )
    }
    val videoFocus = remember { FocusRequester() }
    var areControlsShown by remember { mutableStateOf(true) }
    var isTimeBarShown by remember { mutableStateOf(false) }
    var isTimeBarFocused by remember { mutableStateOf(false) }
    var ignoresBack by remember { mutableStateOf(false) }
    var panel by remember(episodeId) { mutableStateOf<PlayerPanel?>(null) }
    var lastControl by remember { mutableStateOf(PlayerControl.PLAY) }
    var keyPresses by remember { mutableIntStateOf(0) }
    var handledKey by remember { mutableStateOf<Key?>(null) }
    val hasNoTranslations = page != null && page.translations.isEmpty()
    val place = when {
        panel != null -> FocusPlace.PANEL
        model.page.state is LoadState.Failed || hasNoTranslations || state is PlayerState.Failed -> FocusPlace.MESSAGE
        areControlsShown -> FocusPlace.CONTROLS
        else -> FocusPlace.VIDEO
    }
    val isOnTimeBar = place == FocusPlace.CONTROLS && isTimeBarFocused
    val isStopped = state is PlayerState.Ready && !player.isPlaying
    val isSeeking = seeking.offsetMs != null
    val canCloseControls = place == FocusPlace.CONTROLS && state is PlayerState.Ready

    fun hideAll() {
        panel = null
        areControlsShown = false
    }

    fun saveWatched() {
        val shown = model.page.value ?: return
        if (model.translation != null) onWatched(shown, player.positionMs, player.durationMs)
    }

    fun openEpisode(episode: Episode?) {
        if (episode == null) return
        saveWatched()
        panel = null
        lastControl = PlayerControl.PLAY
        areControlsShown = true
        seeking.cancel()
        onEpisode(episode.id)
    }

    fun togglePlaying() {
        if (player.isOpen) player.togglePlaying() else model.play()
    }

    fun chooseOnVideo(key: Key): Boolean {
        when (key) {
            Key.DirectionUp, Key.DirectionDown -> areControlsShown = true

            in okKeys -> if (player.resumeMs > 0) {
                player.resume()
            } else {
                togglePlaying()
                lastControl = PlayerControl.PLAY
                areControlsShown = true
            }

            else -> return false
        }
        return true
    }

    fun press(key: Key): Boolean {
        when (key) {
            Key.MediaPlayPause -> togglePlaying()
            Key.MediaPlay -> if (!player.isPlaying) togglePlaying()
            Key.MediaPause -> model.pause()
            Key.MediaNext -> openEpisode(page?.next)
            Key.MediaPrevious -> openEpisode(page?.previous)
            in okKeys if isOnTimeBar -> togglePlaying()
            else -> return place == FocusPlace.VIDEO && chooseOnVideo(key)
        }
        return true
    }

    LifecycleStartEffect(model) {
        onStopOrDispose {
            seeking.cancel()
            model.pause()
            saveWatched()
        }
    }
    KeepScreenBright(player.isPlaying)
    LaunchedEffect(isStopped) { if (isStopped) areControlsShown = true }
    LaunchedEffect(place) {
        if (place == FocusPlace.MESSAGE) seeking.cancel()
        if (place == FocusPlace.VIDEO) {
            withFrameNanos {}
            videoFocus.requestFocus()
        }
    }
    LaunchedEffect(keyPresses, canCloseControls, player.isPlaying, player.isBuffering, isSeeking) {
        if (!canCloseControls || !player.isPlaying || player.isBuffering || isSeeking) return@LaunchedEffect
        delay(controlsTimeout)
        hideAll()
        ignoresBack = true
    }
    LaunchedEffect(isSeeking) {
        if (isSeeking) ignoresBack = true else delay(timeBarTimeout)
        isTimeBarShown = isSeeking
    }
    LaunchedEffect(ignoresBack, isSeeking, isTimeBarShown) {
        if (!ignoresBack || isSeeking || isTimeBarShown) return@LaunchedEffect
        delay(lateBackTime)
        ignoresBack = false
    }
    val isResumeOffered = place == FocusPlace.VIDEO && player.resumeMs > 0
    val isBackLate = place == FocusPlace.VIDEO && ignoresBack
    BackHandler(isSeeking || place == FocusPlace.PANEL || canCloseControls || isResumeOffered || isBackLate) {
        when {
            isSeeking -> seeking.undo()
            place == FocusPlace.PANEL -> panel = null
            canCloseControls -> hideAll()
            !ignoresBack -> player.dismissResume()
        }
        ignoresBack = false
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(Color.Black)
            .then(if (player.isPlaying) Modifier.keepScreenOn() else Modifier)
            .onPreviewKeyEvent { event ->
                val isDown = event.type == KeyEventType.KeyDown
                val isFirstDown = isDown && event.nativeKeyEvent.repeatCount == 0
                val direction = seekDirection(event.key, place == FocusPlace.VIDEO || isOnTimeBar)
                if (isDown) keyPresses++
                if (!isDown && seekDirection(event.key, true) != 0) seeking.release()
                when {
                    direction != 0 -> {
                        if (isFirstDown) seeking.press(direction)
                        true
                    }

                    isFirstDown -> press(event.key).also { handledKey = if (it) event.key else null }

                    else -> event.key == handledKey
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                .fillMaxSize()
                .focusRequester(videoFocus)
                .focusProperties { canFocus = place == FocusPlace.VIDEO }
                .focusable(),
        )
        if (state is PlayerState.Ready) {
            val isBottomCovered = place == FocusPlace.CONTROLS || (place == FocusPlace.VIDEO && isTimeBarShown)
            VideoWithSubtitles(player, state.player, if (isBottomCovered) liftedSubtitlesBottom else 0.dp)
        }
        val isLoading = model.page.state == LoadState.Loading || state == PlayerState.Loading
        if (isLoading || (state is PlayerState.Ready && player.isBuffering && !isSeeking)) Spinner()

        when (place) {
            FocusPlace.VIDEO -> {
                if (isLoading) PlayerTitle(model.series, page?.episode, Modifier.align(Alignment.TopStart))
                if (isTimeBarShown) {
                    TimeBar(
                        player.positionMs,
                        player.bufferedMs,
                        player.durationMs,
                        seeking.targetMs,
                        seeking.offsetMs,
                        isFocused = true,
                        Modifier.align(Alignment.BottomCenter).bottomShade().playerPadding(),
                    )
                } else if (player.resumeMs > 0 && state is PlayerState.Ready) {
                    ResumeOffer(player.resumeMs, Modifier.align(Alignment.BottomCenter).playerPadding())
                }
            }

            FocusPlace.CONTROLS -> PlayerControls(
                player = player,
                series = model.series,
                page = page,
                translation = model.translation,
                targetMs = seeking.targetMs,
                offsetMs = seeking.offsetMs,
                lastControl = lastControl,
                onLastControl = { lastControl = it },
                onTimeBarFocus = { isTimeBarFocused = it },
                onTogglePlaying = ::togglePlaying,
                onEpisode = ::openEpisode,
                onPanel = { panel = it },
            )

            FocusPlace.PANEL -> PanelContent(
                panel = panel,
                model = model,
                onClose = { panel = null },
                onChosen = ::hideAll,
                modifier = Modifier.align(Alignment.CenterEnd),
            )

            FocusPlace.MESSAGE -> {
                PlayerTitle(model.series, page?.episode, Modifier.align(Alignment.TopStart))
                val pageState = model.page.state
                val (message, onRetry) = when {
                    pageState is LoadState.Failed -> errorText(pageState.error) to model.page::refresh
                    state is PlayerState.Failed -> state.message to player::retry
                    else -> R.string.episode_no_translations to model.page::reload
                }
                PlayerMessage(
                    text = stringResource(message),
                    onRetry = onRetry,
                    onTranslations = if (state is PlayerState.Failed) {
                        { panel = PlayerPanel.TRANSLATIONS }
                    } else {
                        null
                    },
                )
            }
        }
    }
}

private fun seekDirection(key: Key, canSeekWithArrows: Boolean): Int = when (key) {
    Key.MediaRewind -> -1
    Key.MediaFastForward -> 1
    Key.DirectionLeft if canSeekWithArrows -> -1
    Key.DirectionRight if canSeekWithArrows -> 1
    else -> 0
}

@Composable
private fun ResumeOffer(resumeMs: Long, modifier: Modifier) {
    Surface(
        modifier,
        shape = MaterialTheme.shapes.small,
        colors = SurfaceDefaults.colors(containerColor = Palette.raised, contentColor = Palette.text),
    ) {
        Text(
            stringResource(R.string.player_resume_with_ok, playbackTime(resumeMs)),
            Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            style = MaterialTheme.typography.titleSmall,
        )
    }
}

@Composable
private fun PlayerMessage(text: String, onRetry: () -> Unit, onTranslations: (() -> Unit)?) {
    val retryFocus = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        withFrameNanos {}
        retryFocus.requestFocus()
    }
    Column(
        Modifier.fillMaxWidth(),
        Arrangement.spacedBy(20.dp),
        Alignment.CenterHorizontally,
    ) {
        Text(text, style = MaterialTheme.typography.titleMedium)
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            PlainButton(onRetry, Modifier.focusRequester(retryFocus)) { Text(stringResource(R.string.retry)) }
            if (onTranslations != null) {
                PlainButton(onTranslations) { Text(stringResource(R.string.player_choose_translation)) }
            }
        }
    }
}
