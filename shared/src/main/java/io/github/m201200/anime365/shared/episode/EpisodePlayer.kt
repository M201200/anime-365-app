package io.github.m201200.anime365.shared.episode

import android.net.Uri
import android.os.SystemClock
import android.util.Rational
import androidx.annotation.OptIn
import androidx.annotation.StringRes
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.common.util.Util
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.extractor.DefaultExtractorsFactory
import io.github.m201200.anime365.core.Video
import io.github.m201200.anime365.core.api.ApiErrorKind
import io.github.m201200.anime365.core.api.ApiException
import io.github.m201200.anime365.core.api.Translation
import io.github.m201200.anime365.core.api.USER_AGENT
import io.github.m201200.anime365.core.api.VideoQuality
import io.github.m201200.anime365.core.liftSubtitles
import io.github.m201200.anime365.shared.AppServices
import io.github.m201200.anime365.shared.R
import io.github.m201200.anime365.shared.errorText
import io.github.peerless2012.ass.AssTrack
import io.github.peerless2012.ass.media.AssHandler
import io.github.peerless2012.ass.media.AssHandlerConfig
import io.github.peerless2012.ass.media.kt.withAssMkvSupport
import io.github.peerless2012.ass.media.kt.withAssSupport
import io.github.peerless2012.ass.media.parser.AssSubtitleParserFactory
import io.github.peerless2012.ass.media.type.AssRenderType
import java.io.File
import java.io.IOException
import kotlin.math.roundToInt
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

private val positionUpdateInterval = 500.milliseconds
private val resizeSettleTime = 100.milliseconds
private val shownFrameTime = 200.milliseconds
private val redrawTimeout = 3.seconds
private const val REDRAW_SEEK_MS = 1
private const val BACK_BUFFER_MS = 10_000
private const val UPDATES_PER_SAVE = 20
private const val RESUME_OFFER_UPDATES = 20
private const val MIN_RESUME_MS = 10_000L
private const val MAX_SUBTITLE_PIXELS = 1920 * 1080
private const val SUBTITLE_TRACK_ID = "subtitles"
private const val MAX_PREPARED_AGE_MS = 10 * 60_000L
private val subtitleMarks = listOf("[Script Info]", "Dialogue:", "WEBVTT")
const val OPENING_SKIP_MS = 85_000L
val playbackSpeeds = listOf(0.5f, 0.75f, 1f, 1.25f, 1.5f, 1.75f, 2f)

sealed interface PlayerState {
    data object Idle : PlayerState

    data object Loading : PlayerState

    data class Failed(@param:StringRes val message: Int) : PlayerState

    data class Ready(val player: ExoPlayer) : PlayerState
}

private class Subtitles(val file: File, val mimeType: String)

private class PreparedVideo(val translationId: Int, val video: Deferred<Video>) {
    private val requestedAt = SystemClock.elapsedRealtime()
    val isFresh: Boolean
        get() = SystemClock.elapsedRealtime() - requestedAt < MAX_PREPARED_AGE_MS
}

@OptIn(UnstableApi::class)
class EpisodePlayer(private val services: AppServices, private val scope: CoroutineScope) {
    private val core = services.core
    private var episodeId = 0
    private var translationId = 0
    private var video: Video? = null
    private var prepared: PreparedVideo? = null
    private var loadedSubtitles: Subtitles? = null
    private var subtitles: Subtitles? = null
    private var address = 0
    private var startPositionMs: Long? = null
    private var loadedFromMs = 0L
    private var startsFromSaved = false
    private var playsWhenReady = false
    private var playsSaved = false
    private var hasRestarted = false
    private var listedId = 0
    private var loading: Job? = null
    private var listing: Job? = null
    private var updating: Job? = null
    private var redrawing: Job? = null
    private var redrawnFrame: CompletableDeferred<Unit>? = null
    private var assHandler: AssHandler? = null
    private var lifting: Job? = null
    private var liftedTrack: AssTrack? = null
    private var liftedTrackShare = 0f
    private var subtitleLift = 0f
    private var isCapturing = false

    var state by mutableStateOf<PlayerState>(PlayerState.Idle)
        private set
    var isPlaying by mutableStateOf(false)
        private set
    var hasEnded by mutableStateOf(false)
        private set
    var isBuffering by mutableStateOf(false)
        private set
    var positionMs by mutableLongStateOf(0)
        private set
    var bufferedMs by mutableLongStateOf(0)
        private set
    var durationMs by mutableLongStateOf(0)
        private set
    var speed by mutableFloatStateOf(1f)
        private set
    var resumeMs by mutableLongStateOf(0)
        private set
    var aspectRatio by mutableStateOf(Rational(16, 9))
        private set
    var heights by mutableStateOf(emptyList<Int>())
        private set
    var height by mutableIntStateOf(0)
        private set
    var heightsError by mutableStateOf<Int?>(null)
        private set
    private var prefersSaved by mutableStateOf(true)
    private var chosenSavedHeight by mutableIntStateOf(0)
    var hasSubtitles by mutableStateOf(false)
        private set
    var haveSubtitlesFailed by mutableStateOf(false)
        private set
    var showsSubtitles by mutableStateOf(services.settings.showsSubtitles)
        private set
    var subtitleOffsetMs by mutableLongStateOf(0)
        private set
    var subtitleSize by mutableIntStateOf(services.settings.subtitleSize)
        private set

    val isOpen: Boolean
        get() = state != PlayerState.Idle
    val canSkipOpening: Boolean
        get() = durationMs - positionMs > OPENING_SKIP_MS
    val wantsToPlay: Boolean
        get() = isOpen && playsWhenReady
    private val current: ExoPlayer?
        get() = (state as? PlayerState.Ready)?.player

    fun prepare(translation: Translation) {
        loading?.cancel()
        forgetHeights()
        translationId = translation.id
        positionMs = 0
        bufferedMs = 0
        durationMs = (translation.duration * 1000).toLong()
        heights = emptyList()
        showSubtitleInfo(translation)
        height = 0
    }

    fun loadHeights() {
        if (state == PlayerState.Loading || listedId == translationId || prepared != null) return
        heightsError = null
        val request = PreparedVideo(translationId, scope.async { loadVideo(translationId) })
        prepared = request
        listing = scope.launch {
            try {
                val loaded = request.video.await()
                showHeights(loaded.qualities)
                if (isOpen) return@launch
                hasSubtitles = loaded.assUrl != null || loaded.vttUrl != null
                height = preferredQuality(loaded.qualities, services.settings.videoHeight)?.height ?: height
            } catch (error: ApiException) {
                prepared = null
                heightsError = failureText(error)
            }
        }
    }

    suspend fun siteVideo(id: Int): Video {
        val known = prepared?.takeIf { it.translationId == id && it.isFresh }
        return known?.video?.await() ?: loadVideo(id)
    }

    fun shownHeight(savedHeights: List<Int>): Int {
        if (current != null || !prefersSaved || savedHeights.isEmpty()) return height
        return savedHeights.find { it == chosenSavedHeight } ?: savedHeights.max()
    }

    private fun showHeights(qualities: List<VideoQuality>) {
        heights = qualities.map { it.height }
        listedId = translationId
    }

    private fun forgetHeights() {
        listing?.cancel()
        prepared?.video?.cancel()
        prepared = null
        listedId = 0
        heightsError = null
        prefersSaved = true
        chosenSavedHeight = 0
    }

    fun play(episodeId: Int, translationId: Int, startsFromSaved: Boolean) {
        close()
        this.episodeId = episodeId
        this.translationId = translationId
        this.startsFromSaved = startsFromSaved
        startPositionMs = null
        resumeMs = 0
        playsWhenReady = true
        load()
    }

    fun changeTranslation(translation: Translation) {
        close()
        forgetHeights()
        translationId = translation.id
        showSubtitleInfo(translation)
        load()
    }

    fun changeHeight(newHeight: Int, savedHeights: List<Int> = emptyList()) {
        val isSaved = newHeight in savedHeights
        if (current != null && newHeight == height && isSaved == playsSaved) return
        prefersSaved = savedHeights.isEmpty() || isSaved
        if (isSaved) chosenSavedHeight = newHeight else services.settings.videoHeight = newHeight
        if (current == null) {
            address = 0
            if (!isSaved) height = newHeight
            if (state == PlayerState.Loading && savedHeights.isNotEmpty()) load()
            return
        }
        close()
        if (isSaved != playsSaved || video?.qualities.orEmpty().none { it.height == newHeight }) {
            load()
        } else {
            address = 0
            start()
        }
    }

    fun changeSpeed(newSpeed: Float) {
        speed = newSpeed
        current?.setPlaybackSpeed(newSpeed)
    }

    fun showSubtitles(isShown: Boolean) {
        services.settings.showsSubtitles = isShown
        showsSubtitles = isShown
        current?.let(::applySubtitleVisibility)
    }

    fun adjustSubtitles(offsetMs: Long, size: Int) {
        val isShifted = offsetMs != subtitleOffsetMs
        val isResized = size != subtitleSize
        if (isShifted) services.settings.setSubtitleOffset(translationId, offsetMs)
        if (isResized) services.settings.subtitleSize = size
        subtitleOffsetMs = offsetMs
        subtitleSize = size
        val loaded = loadedSubtitles ?: return
        val changesFile = isShifted || (isResized && loaded.mimeType == MimeTypes.TEXT_SSA)
        if (current == null || !changesFile) return
        close()
        startWithSubtitles { loaded }
    }

    fun liftSubtitles(share: Float) {
        if (share == subtitleLift) return
        subtitleLift = share
        applySubtitleLift()
    }

    suspend fun <T> withSubtitlesInPlace(capture: suspend () -> T): T {
        val player = current
        if (player == null || assHandler?.track == null || subtitleLift == 0f) return capture()
        redrawing?.cancel()
        isCapturing = true
        showSubtitleTrack()
        try {
            redraw(player)
            delay(shownFrameTime)
            return capture()
        } finally {
            isCapturing = false
            showSubtitleTrack()
            if (current === player) redrawPausedFrame(player)
        }
    }

    fun retrySubtitles() {
        val loaded = video ?: return
        close()
        startWithSubtitles { loadSubtitles(if (playsSaved) siteVideo(translationId) else loaded) }
    }

    fun retry() {
        playsWhenReady = true
        prefersSaved = true
        load()
    }

    fun stop() {
        close()
        listing?.cancel()
        state = PlayerState.Idle
    }

    fun pause() {
        playsWhenReady = false
        current?.pause()
    }

    fun togglePlaying() {
        Util.handlePlayPauseButtonAction(current ?: return)
    }

    fun seekBy(offsetMs: Long): Long {
        val player = current ?: return 0
        if (durationMs <= 0) return 0
        val fromMs = player.currentPosition
        seekTo(fromMs + offsetMs)
        return positionMs - fromMs
    }

    fun isLoaded(targetMs: Long): Boolean {
        val player = current ?: return false
        return targetMs >= loadedFrom(player.currentPosition) && targetMs < player.bufferedPosition
    }

    private fun loadedFrom(playedMs: Long) = maxOf(loadedFromMs, playedMs - BACK_BUFFER_MS)

    fun resumePlaying() {
        startsFromSaved = true
        playsWhenReady = true
        if (resumeMs > 0) resume()
        current?.play()
    }

    fun resume() {
        positionMs = resumeMs
        current?.seekTo(resumeMs)
        resumeMs = 0
    }

    fun dismissResume() {
        resumeMs = 0
    }

    fun seekTo(newPositionMs: Long) {
        if (durationMs <= 0) return
        resumeMs = 0
        positionMs = newPositionMs.coerceIn(0, durationMs)
        current?.seekTo(positionMs)
    }

    private fun load(isFileBroken: Boolean = false) {
        loading?.cancel()
        state = PlayerState.Loading
        address = 0
        hasRestarted = false
        heightsError = null
        loading = scope.launch {
            try {
                val saved = if (prefersSaved) services.downloads.video(translationId) else null
                playsSaved = saved != null
                val loaded = saved ?: takePrepared() ?: loadVideo(translationId)
                video = loaded
                useSubtitles { loadSubtitles(loaded) }
                if (startPositionMs == null) {
                    val saved = core.progress.resumePosition(episodeId).takeIf { it >= MIN_RESUME_MS } ?: 0
                    if (startsFromSaved) startPositionMs = saved else resumeMs = saved
                }
                start()
            } catch (error: ApiException) {
                if (isFileBroken && error.kind == ApiErrorKind.NETWORK) {
                    state = PlayerState.Failed(R.string.player_file_broken)
                } else {
                    fail(error)
                }
            }
        }
    }

    private suspend fun takePrepared(): Video? {
        val known = prepared?.takeIf { it.isFresh }
        prepared = null
        return known?.video?.await()
    }

    private suspend fun loadVideo(id: Int): Video {
        val loaded = core.catalog.video(id)
        if (loaded.qualities.isEmpty()) throw ApiException(ApiErrorKind.NOT_FOUND)
        return loaded
    }

    private suspend fun loadSubtitles(video: Video): Subtitles? {
        val assUrl = video.assUrl ?: return loadPlainSubtitles(video)
        return try {
            Subtitles(download(assUrl, "ass"), MimeTypes.TEXT_SSA)
        } catch (error: ApiException) {
            loadPlainSubtitles(video) ?: throw error
        }
    }

    private fun showSubtitleInfo(translation: Translation) {
        hasSubtitles = translation.type.startsWith("sub")
        subtitleOffsetMs = services.settings.subtitleOffset(translation.id)
    }

    private fun startWithSubtitles(load: suspend () -> Subtitles?) {
        loading = scope.launch {
            useSubtitles(load)
            start()
        }
    }

    private suspend fun useSubtitles(load: suspend () -> Subtitles?) {
        try {
            val loaded = load()
            do {
                val offsetMs = subtitleOffsetMs
                val size = subtitleSize
                subtitles =
                    loaded?.let { Subtitles(core.catalog.adjustedSubtitles(it.file, offsetMs, size), it.mimeType) }
            } while (offsetMs != subtitleOffsetMs || size != subtitleSize)
            loadedSubtitles = loaded
            haveSubtitlesFailed = false
        } catch (_: ApiException) {
            loadedSubtitles = null
            subtitles = null
            haveSubtitlesFailed = true
        }
        hasSubtitles = subtitles != null || haveSubtitlesFailed
    }

    private fun applySubtitleVisibility(player: ExoPlayer) {
        player.trackSelectionParameters = player.trackSelectionParameters.buildUpon()
            .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, !showsSubtitles)
            .build()
    }

    private suspend fun loadPlainSubtitles(video: Video): Subtitles? =
        video.vttUrl?.let { Subtitles(download(it, "vtt"), MimeTypes.TEXT_VTT) }

    private suspend fun download(url: String, extension: String): File {
        val folder = File(services.context.cacheDir, "subtitles")
        val name = "$translationId.$extension"
        if (url.startsWith("http")) return core.catalog.subtitles(url, folder, name)
        return withContext(Dispatchers.IO) {
            try {
                val file = File(folder, "saved_$name").also { core.downloadFiles.copy(url, it) }
                val text = file.readText(Charsets.ISO_8859_1)
                file.takeIf { subtitleMarks.any { it in text } }
            } catch (_: IOException) {
                null
            } ?: throw ApiException(ApiErrorKind.NOT_FOUND)
        }
    }

    private suspend fun fail(error: ApiException) {
        state = PlayerState.Failed(failureText(error))
        if (error.kind == ApiErrorKind.ACCESS_DENIED) services.session.verify()
    }

    private fun chosenQuality(): VideoQuality? {
        val qualities = video?.qualities.orEmpty()
        if (!playsSaved) return preferredQuality(qualities, services.settings.videoHeight)
        return qualities.find { it.height == chosenSavedHeight } ?: qualities.firstOrNull()
    }

    private fun start() {
        val quality = chosenQuality() ?: return
        val player = createPlayer()
        state = PlayerState.Ready(player)
        if (!playsSaved) {
            showHeights(video?.qualities.orEmpty())
        } else if (listedId != translationId) {
            heights = emptyList()
        }
        height = quality.height
        isPlaying = playsWhenReady
        hasEnded = false
        isBuffering = true
        positionMs = startPositionMs ?: 0
        loadedFromMs = positionMs
        bufferedMs = 0
        player.addListener(PlaybackListener(player))
        applySubtitleVisibility(player)
        player.setMediaItem(mediaItem(quality.urls[address]), positionMs)
        player.playWhenReady = playsWhenReady
        player.setPlaybackSpeed(speed)
        player.prepare()
        updating = scope.launch { updatePosition(player) }
    }

    private fun createPlayer(): ExoPlayer {
        val context = services.context
        val http = DefaultHttpDataSource.Factory().setUserAgent(USER_AGENT)
        val sources = DefaultDataSource.Factory(context, http)
        val movie = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MOVIE)
            .build()
        val loadControl = DefaultLoadControl.Builder().setBackBuffer(BACK_BUFFER_MS, true).build()
        val builder = ExoPlayer.Builder(context)
            .setLoadControl(loadControl)
            .setAudioAttributes(movie, true)
            .setHandleAudioBecomingNoisy(true)
        if (subtitles?.mimeType != MimeTypes.TEXT_SSA) {
            return builder.setMediaSourceFactory(DefaultMediaSourceFactory(sources)).build()
        }
        val config = AssHandlerConfig(maxRenderPixels = MAX_SUBTITLE_PIXELS)
        val handler = AssHandler(AssRenderType.EFFECTS_ATLAS, config)
        val parsers = AssSubtitleParserFactory(handler)
        val extractors = DefaultExtractorsFactory().withAssMkvSupport(parsers, handler)
        val player = builder
            .setMediaSourceFactory(DefaultMediaSourceFactory(sources, extractors).setSubtitleParserFactory(parsers))
            .setRenderersFactory(DefaultRenderersFactory(context).withAssSupport(handler))
            .build()
        handler.init(player)
        assHandler = handler
        return player
    }

    private fun applySubtitleLift() {
        val player = current ?: return
        val handler = assHandler ?: return
        val file = subtitles?.file ?: return
        if (handler.track == null) return
        lifting?.cancel()
        lifting = scope.launch {
            val share = subtitleLift
            if (share > 0 && share != liftedTrackShare) {
                if (liftedTrack != null) delay(resizeSettleTime)
                liftedTrack = loadLiftedTrack(handler, file, share) ?: return@launch
                liftedTrackShare = share
            }
            showSubtitleTrack()
            redrawPausedFrame(player)
        }
    }

    private suspend fun loadLiftedTrack(handler: AssHandler, file: File, share: Float): AssTrack? =
        withContext(Dispatchers.IO) {
            try {
                val text = liftSubtitles(file.readText(Charsets.ISO_8859_1), share)
                handler.ass.createTrack().apply { readBuffer(text.toByteArray(Charsets.ISO_8859_1)) }
            } catch (_: IOException) {
                null
            }
        }

    private fun showSubtitleTrack() {
        val handler = assHandler ?: return
        val track = handler.track ?: return
        val isLifted = subtitleLift > 0 && !isCapturing
        handler.render?.setTrack(liftedTrack.takeIf { isLifted } ?: track)
    }

    private fun redrawPausedFrame(player: ExoPlayer) {
        redrawing?.cancel()
        if (subtitles?.mimeType != MimeTypes.TEXT_SSA) return
        redrawing = scope.launch {
            delay(resizeSettleTime)
            redraw(player)
        }
    }

    private suspend fun redraw(player: ExoPlayer) {
        if (player.playWhenReady || player.playbackState != Player.STATE_READY) return
        val frame = CompletableDeferred<Unit>()
        redrawnFrame = frame
        try {
            player.seekTo(player.currentPosition + REDRAW_SEEK_MS)
            withTimeoutOrNull(redrawTimeout) { frame.await() }
        } finally {
            if (redrawnFrame === frame) redrawnFrame = null
        }
    }

    private fun mediaItem(url: String): MediaItem {
        val tracks = listOfNotNull(subtitles).map {
            MediaItem.SubtitleConfiguration.Builder(Uri.fromFile(it.file))
                .setId(SUBTITLE_TRACK_ID)
                .setMimeType(it.mimeType)
                .setSelectionFlags(C.SELECTION_FLAG_DEFAULT)
                .build()
        }
        return MediaItem.Builder().setUri(url).setSubtitleConfigurations(tracks).build()
    }

    private suspend fun updatePosition(player: ExoPlayer) {
        var updates = 0
        var offerUpdates = 0
        while (true) {
            positionMs = player.currentPosition
            bufferedMs = player.bufferedPosition
            if (player.duration > 0) durationMs = player.duration
            updates++
            if (updates % UPDATES_PER_SAVE == 0 && player.isPlaying) savePosition(player)
            if (resumeMs > 0 && player.isPlaying && ++offerUpdates >= RESUME_OFFER_UPDATES) dismissResume()
            delay(positionUpdateInterval)
        }
    }

    private fun savePosition(player: ExoPlayer) {
        if (resumeMs > 0) return
        val episode = episodeId
        val translation = translationId
        val position = player.currentPosition
        val duration = player.duration
        services.scope.launch { core.progress.save(episode, translation, position, duration) }
    }

    private fun close() {
        loading?.cancel()
        updating?.cancel()
        redrawing?.cancel()
        val player = current ?: return
        savePosition(player)
        startPositionMs = player.currentPosition.takeIf { player.playbackState != Player.STATE_ENDED }
        release(player)
    }

    private fun release(player: ExoPlayer) {
        state = PlayerState.Loading
        isPlaying = false
        lifting?.cancel()
        assHandler = null
        liftedTrack = null
        liftedTrackShare = 0f
        player.release()
    }

    private fun recover(error: PlaybackException) {
        close()
        val quality = chosenQuality()
        val isSourceProblem = error.errorCode in 2000..3999
        when {
            isSourceProblem && address < quality?.urls.orEmpty().lastIndex -> {
                address++
                start()
            }

            !isSourceProblem && !hasRestarted -> {
                hasRestarted = true
                start()
            }

            !isSourceProblem && subtitles?.mimeType == MimeTypes.TEXT_SSA -> replaceStyledSubtitles()

            playsSaved && quality != null && error.errorCode in 2000..4999 -> replaceSavedFile(quality)

            else -> state = PlayerState.Failed(playbackErrorText(error))
        }
    }

    private fun replaceSavedFile(unplayable: VideoQuality) {
        loading = scope.launch {
            val isBroken = unplayable in services.downloads.video(translationId)?.qualities.orEmpty()
            prefersSaved = !isBroken
            load(isBroken)
        }
    }

    private fun replaceStyledSubtitles() {
        val loaded = video ?: return
        startWithSubtitles { loadPlainSubtitles(loaded) }
    }

    private inner class PlaybackListener(private val player: ExoPlayer) : Player.Listener {
        override fun onEvents(source: Player, events: Player.Events) {
            if (current !== player) return
            playsWhenReady = player.playWhenReady
            hasEnded = player.playbackState == Player.STATE_ENDED
            val isPrepared = hasEnded || player.playbackState == Player.STATE_READY
            val quality = chosenQuality()
            if (playsSaved && isPrepared && quality != null && !player.currentTracks.containsType(C.TRACK_TYPE_VIDEO)) {
                updating?.cancel()
                redrawing?.cancel()
                release(player)
                replaceSavedFile(quality)
                return
            }
            isPlaying = player.playWhenReady && !hasEnded
            isBuffering = player.playbackState == Player.STATE_BUFFERING && redrawnFrame == null
            if (subtitleLift > 0 && liftedTrack != null) {
                showSubtitleTrack()
            } else if (subtitleLift > 0 && lifting?.isActive != true) {
                applySubtitleLift()
            }
            val format = player.videoFormat ?: return
            val width = (format.width * format.pixelWidthHeightRatio).roundToInt()
            if (width > 0 && format.height > 0) aspectRatio = Rational(width, format.height)
        }

        override fun onPositionDiscontinuity(
            oldPosition: Player.PositionInfo,
            newPosition: Player.PositionInfo,
            reason: Int,
        ) {
            if (current !== player) return
            val newMs = newPosition.positionMs
            val fromMs = loadedFrom(oldPosition.positionMs)
            val isForward = newMs > oldPosition.positionMs
            val staysLoaded = if (isForward) newMs < player.bufferedPosition else newMs >= fromMs
            loadedFromMs = if (staysLoaded) fromMs else newMs
        }

        override fun onRenderedFirstFrame() {
            if (current === player) redrawnFrame?.complete(Unit)
        }

        override fun onSurfaceSizeChanged(width: Int, height: Int) {
            if (width > 0 && current === player) redrawPausedFrame(player)
        }

        override fun onIsPlayingChanged(isPlaying: Boolean) {
            if (!isPlaying && current === player) savePosition(player)
        }

        override fun onPlayerError(error: PlaybackException) {
            if (current === player) recover(error)
        }
    }
}

fun preferredQuality(qualities: List<VideoQuality>, height: Int): VideoQuality? =
    qualities.firstOrNull { it.height <= height } ?: qualities.lastOrNull()

@StringRes
internal fun failureText(error: ApiException): Int =
    if (error.kind == ApiErrorKind.ACCESS_DENIED) R.string.player_subscription else errorText(error)

@StringRes
private fun playbackErrorText(error: PlaybackException): Int = when (error.errorCode) {
    PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED,
    PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_TIMEOUT,
    -> R.string.error_network

    else -> R.string.player_failed
}
