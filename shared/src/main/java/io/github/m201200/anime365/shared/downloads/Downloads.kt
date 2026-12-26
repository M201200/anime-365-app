package io.github.m201200.anime365.shared.downloads

import android.content.Context
import android.database.SQLException
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import io.github.m201200.anime365.core.AnimeCore
import io.github.m201200.anime365.core.Video
import io.github.m201200.anime365.core.api.ApiErrorKind
import io.github.m201200.anime365.core.api.ApiException
import io.github.m201200.anime365.core.api.Episode
import io.github.m201200.anime365.core.api.Series
import io.github.m201200.anime365.core.api.Translation
import io.github.m201200.anime365.core.api.VideoQuality
import io.github.m201200.anime365.core.downloads.Download
import io.github.m201200.anime365.core.downloads.DownloadException
import io.github.m201200.anime365.core.downloads.DownloadStatus
import io.github.m201200.anime365.shared.Settings
import io.github.m201200.anime365.shared.authors
import io.github.m201200.anime365.shared.displayTitle
import io.github.m201200.anime365.shared.episode.EpisodePage
import java.util.concurrent.ConcurrentHashMap
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

private const val MIN_PROGRESS_BYTES = 1024 * 1024L
private val retryDelays = listOf(5.seconds, 20.seconds, 60.seconds)

data class SavedEpisode(val download: Download, val bytes: Long)

data class DownloadResult(val finished: Int, val failed: Int)

data class ActiveDownload(val id: Int, val bytes: Long, val totalBytes: Long)

@OptIn(ExperimentalCoroutinesApi::class)
class Downloads(
    context: Context,
    private val core: AnimeCore,
    private val settings: Settings,
    private val scope: CoroutineScope,
) {
    private val connectivity = context.getSystemService(ConnectivityManager::class.java)
    private val dao = core.downloads
    private val files = core.downloadFiles
    private val refreshes = MutableStateFlow(0)
    private val finishedSizes = ConcurrentHashMap<String, Long>()
    private val running = Mutex()
    private val progress = MutableStateFlow<ActiveDownload?>(null)
    private val wifiOnly = MutableStateFlow(settings.downloadsOnlyOnWifi)

    var onQueued: () -> Unit = {}
    var isRunning = false
        private set
    val active: StateFlow<ActiveDownload?> = progress.asStateFlow()
    val isWifiOnly: StateFlow<Boolean> = wifiOnly.asStateFlow()
    val canUseNetwork: Flow<Boolean> = combine(networks(), wifiOnly) { network, isWifiOnly ->
        network != null &&
            network.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
            (!isWifiOnly || network.isWifiOrCable)
    }.distinctUntilChanged()
    val episodes: StateFlow<List<SavedEpisode>?> = combine(dao.all(), refreshes) { downloads, _ -> downloads }
        .onStart { finishedSizes.clear() }
        .mapLatest(::withSizes)
        .flowOn(Dispatchers.IO)
        .catch { if (it is SQLException) emit(emptyList()) else throw it }
        .stateIn(scope, SharingStarted.WhileSubscribed(5_000), null)

    fun refresh() {
        finishedSizes.clear()
        refreshes.update { it + 1 }
    }

    fun setWifiOnly(isWifiOnly: Boolean) {
        settings.downloadsOnlyOnWifi = isWifiOnly
        wifiOnly.value = isWifiOnly
        resumeRunning()
    }

    fun resumeRunning() {
        change {
            if (!core.account.hasToken()) dao.pauseAll()
            if (dao.next().first() != null) onQueued()
        }
    }

    suspend fun add(
        series: Series,
        chosen: List<Pair<Episode, Translation>>,
        height: Int,
        isHeightExact: Boolean,
    ) {
        val now = System.currentTimeMillis()
        val folder = settings.downloadFolder
        val added =
            chosen.mapIndexed { index, (episode, translation) ->
                Download(
                    translationId = translation.id,
                    translationType = translation.type,
                    authors = translation.authors,
                    height = height,
                    isHeightExact = isHeightExact,
                    episodeId = episode.id,
                    episodeTitle = episode.episodeFull,
                    episodeNumber = episode.episodeInt,
                    episodeType = episode.episodeType,
                    seriesId = series.id,
                    seriesTitle = series.displayTitle,
                    folder = folder,
                    queuedAt = now + index,
                )
            }
        try {
            val unfinished = dao.unfinished().associateBy { Triple(it.translationId, it.height, it.folder) }
            val (known, new) = added.partition { Triple(it.translationId, it.height, it.folder) in unfinished }
            dao.add(new)
            known.forEach {
                dao.resume(unfinished.getValue(Triple(it.translationId, it.height, it.folder)).id, it.queuedAt)
            }
        } catch (_: SQLException) {
            throw ApiException(ApiErrorKind.UNEXPECTED)
        }
        onQueued()
    }

    suspend fun size(quality: VideoQuality): Long = core.episodeDownloader.size(quality)

    fun pause(id: Int) {
        change { dao.pause(id) }
    }

    fun pauseAll() {
        change { dao.pauseAll() }
    }

    fun resume(id: Int) {
        change {
            dao.resume(id, System.currentTimeMillis())
            onQueued()
        }
    }

    fun resumeAll() {
        change {
            dao.resumeAll()
            onQueued()
        }
    }

    fun remove(ids: List<Int>) {
        change {
            val removed = ids.mapNotNull { dao.find(it) }
            dao.remove(ids)
            withContext(Dispatchers.IO) {
                removed.flatMap { listOfNotNull(it.videoUri, it.subtitlesUri) }.forEach(files::delete)
                removed.distinctBy { it.folder to it.seriesTitle }.forEach(files::deleteEmptyDirectory)
            }
        }
    }

    private fun change(action: suspend () -> Unit) {
        scope.launch {
            try {
                action()
            } catch (_: SQLException) {
                return@launch
            }
        }
    }

    suspend fun usedFolders(): Set<String>? = orNull { dao.all().first() }?.mapNotNull { it.folder }?.toSet()

    suspend fun video(translationId: Int): Video? {
        val saved = orNull { dao.finishedQualities(translationId) }.orEmpty().filter { isOnDevice(it) }
        if (saved.isEmpty()) return null
        val subtitled = saved.find { it.subtitlesUri != null }
        return Video(
            qualities = saved.map { VideoQuality(it.height, listOfNotNull(it.videoUri)) },
            assUrl = subtitled?.takeIf { it.hasStyledSubtitles }?.subtitlesUri,
            vttUrl = subtitled?.takeUnless { it.hasStyledSubtitles }?.subtitlesUri,
        )
    }

    suspend fun savedTranslations(episodeId: Int): List<Int> =
        orNull { dao.finishedOf(episodeId) }.orEmpty().filter { isOnDevice(it) }.map { it.translationId }

    suspend fun page(episodeId: Int): EpisodePage? {
        val seriesId = orNull { dao.seriesOf(episodeId) } ?: return null
        val saved = orNull { dao.finished(seriesId) }.orEmpty().filter { isOnDevice(it) }
        val episodes = saved.distinctBy { it.episodeId }.map { download ->
            Episode(
                id = download.episodeId,
                seriesId = seriesId,
                episodeFull = download.episodeTitle,
                episodeInt = download.episodeNumber,
                episodeType = download.episodeType,
                isActive = 1,
                translations = saved.filter { it.episodeId == download.episodeId }
                    .distinctBy { it.translationId }
                    .map(::translation),
            )
        }
        val episode = episodes.find { it.id == episodeId } ?: return null
        val series = Series(id = seriesId, title = saved.first().seriesTitle, episodes = episodes)
        return EpisodePage(series, episode, isOffline = true)
    }

    private suspend fun <T> orNull(read: suspend () -> T): T? = try {
        read()
    } catch (_: SQLException) {
        null
    }

    suspend fun run(): DownloadResult = running.withLock {
        try {
            downloadQueue()
        } catch (_: SQLException) {
            DownloadResult(finished = 0, failed = 1)
        }
    }

    private suspend fun downloadQueue(): DownloadResult {
        val finishedBefore = idsWith(DownloadStatus.DONE)
        val failedBefore = idsWith(DownloadStatus.FAILED)
        do {
            isRunning = true
            try {
                combine(canUseNetwork, dao.next()) { canUseNetwork, next -> next to canUseNetwork }
                    .distinctUntilChanged()
                    .mapLatest { (next, canUseNetwork) ->
                        if (next != null && canUseNetwork) download(next)
                        next == null
                    }
                    .first { isQueueEmpty -> isQueueEmpty }
            } finally {
                isRunning = false
            }
        } while (dao.next().first() != null)
        return DownloadResult(
            finished = (idsWith(DownloadStatus.DONE) - finishedBefore).size,
            failed = (idsWith(DownloadStatus.FAILED) - failedBefore).size,
        )
    }

    private suspend fun idsWith(status: DownloadStatus): Set<Int> =
        dao.all().first().filter { it.status == status }.map { it.id }.toSet()

    private suspend fun download(id: Int) {
        var furthest = 0L
        var failures = 0
        progress.value = ActiveDownload(id, 0, 0)
        try {
            while (true) {
                try {
                    core.episodeDownloader.download(id) { bytes, total ->
                        progress.value = ActiveDownload(id, bytes, total)
                    }
                    return
                } catch (failure: DownloadException) {
                    if (!core.account.hasToken()) {
                        dao.pauseAll()
                        return
                    }
                    val reached = progress.value?.bytes ?: 0
                    if (reached >= furthest + MIN_PROGRESS_BYTES) {
                        furthest = reached
                        failures = 0
                    }
                    val error = failure.error
                    if (!error.canRetry || failures == retryDelays.size) {
                        if (error.stopsQueue) dao.failAll(error) else dao.fail(id, error)
                        return
                    }
                    delay(retryDelays[failures])
                    failures++
                }
            }
        } finally {
            progress.value = null
        }
    }

    private fun withSizes(downloads: List<Download>): List<SavedEpisode> = downloads
        .map { SavedEpisode(it, savedBytes(it)) }
        .filter { it.download.status != DownloadStatus.DONE || it.bytes > 0 }

    private fun savedBytes(download: Download): Long {
        val uri = download.videoUri ?: return 0
        if (download.status != DownloadStatus.DONE) return files.size(uri)
        return finishedSizes[uri] ?: files.size(uri).also { if (it > 0) finishedSizes[uri] = it }
    }

    private suspend fun isOnDevice(download: Download): Boolean = withContext(Dispatchers.IO) {
        (download.videoUri?.let(files::size) ?: 0) > 0
    }

    private fun networks(): Flow<NetworkCapabilities?> = callbackFlow {
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onCapabilitiesChanged(network: Network, networkCapabilities: NetworkCapabilities) {
                trySend(networkCapabilities)
            }

            override fun onLost(network: Network) {
                trySend(null)
            }
        }
        trySend(connectivity.getNetworkCapabilities(connectivity.activeNetwork))
        connectivity.registerDefaultNetworkCallback(callback)
        awaitClose { connectivity.unregisterNetworkCallback(callback) }
    }.conflate()
}

private val NetworkCapabilities.isWifiOrCable: Boolean
    get() = hasTransport(NetworkCapabilities.TRANSPORT_WIFI) || hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)

private fun translation(download: Download) = Translation(
    id = download.translationId,
    seriesId = download.seriesId,
    episodeId = download.episodeId,
    type = download.translationType,
    authorsSummary = download.authors,
    isActive = 1,
)
