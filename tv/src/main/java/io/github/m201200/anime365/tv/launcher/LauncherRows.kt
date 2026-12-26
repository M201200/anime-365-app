package io.github.m201200.anime365.tv.launcher

import android.annotation.SuppressLint
import android.content.Intent
import android.database.Cursor
import android.net.Uri
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.toBitmap
import androidx.core.net.toUri
import androidx.tvprovider.media.tv.PreviewChannel
import androidx.tvprovider.media.tv.PreviewChannelHelper
import androidx.tvprovider.media.tv.PreviewProgram
import androidx.tvprovider.media.tv.TvContractCompat
import androidx.tvprovider.media.tv.WatchNextProgram
import io.github.m201200.anime365.core.api.Episode
import io.github.m201200.anime365.core.api.WatchNextItem
import io.github.m201200.anime365.core.progress.isFinished
import io.github.m201200.anime365.shared.AppServices
import io.github.m201200.anime365.shared.R
import io.github.m201200.anime365.shared.displayTitle
import io.github.m201200.anime365.shared.episode.EpisodePage
import io.github.m201200.anime365.shared.originalTitle
import io.github.m201200.anime365.tv.MainActivity
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

internal const val EXTRA_EPISODE_ID = "episode_id"
private const val MAX_EPISODES = 20
private const val MIN_WATCHED_MS = 2 * 60_000L
private const val LOGO_SIZE = 160

@SuppressLint("RestrictedApi")
class LauncherRows(private val services: AppServices) {
    private val context = services.context
    private val launcher = PreviewChannelHelper(context)
    private val changing = Mutex()

    fun keepUpdated() {
        services.scope.launch { services.core.watchNext.updates.collect(::update) }
    }

    fun saveWatched(page: EpisodePage, positionMs: Long, durationMs: Long) {
        if (!isWorthContinuing(positionMs, durationMs)) return
        services.scope.launch {
            change { if (services.session.isSignedIn) keep(page, positionMs, durationMs) }
        }
    }

    private suspend fun update(items: List<WatchNextItem>?) = change {
        if (items == null) {
            cancelWatchNext(context)
            episodes().forEach { launcher.deletePreviewProgram(it.id) }
            watched().forEach { delete(it) }
        } else {
            publish(items.distinctBy { it.episode.id }.take(MAX_EPISODES))
        }
    }

    private suspend fun change(action: () -> Unit) = changing.withLock {
        withContext(Dispatchers.IO) {
            try {
                action()
            } catch (_: SecurityException) {
            } catch (_: IllegalArgumentException) {
            } catch (_: IOException) {
            }
        }
    }

    private fun publish(items: List<WatchNextItem>) {
        val channel = launcher.allChannels.firstOrNull()
        val channelId = channel?.id ?: createChannel()
        if (channel?.isBrowsable == false) cancelWatchNext(context) else scheduleWatchNext(context)
        val published = episodes().associateBy { it.internalProviderId }
        val listed = items.map { it.episode.id.toString() }.toSet()
        published.filterKeys { it !in listed }.values.forEach { launcher.deletePreviewProgram(it.id) }
        items.forEachIndexed { index, item ->
            val program = PreviewProgram.Builder()
                .setChannelId(channelId)
                .setWeight(items.size - index)
                .setType(TvContractCompat.PreviewPrograms.TYPE_CLIP)
                .setTitle(item.series.displayTitle)
                .setAuthor(item.series.originalTitle)
                .setDescription(item.episode.episodeFull)
                .setPosterArtUri(item.series.posterUrl.toUri())
                .setPosterArtAspectRatio(TvContractCompat.PreviewPrograms.ASPECT_RATIO_MOVIE_POSTER)
                .setIntent(openingIntent(item.episode))
                .setInternalProviderId(item.episode.id.toString())
                .build()
            val old = published[item.episode.id.toString()]
            if (old == null) launcher.publishPreviewProgram(program) else launcher.updatePreviewProgram(old.id, program)
        }
    }

    private fun createChannel(): Long {
        val logo = checkNotNull(ContextCompat.getDrawable(context, R.mipmap.ic_launcher))
        val channel = PreviewChannel.Builder()
            .setDisplayName(context.getString(R.string.home_watch_next))
            .setAppLinkIntent(Intent(context, MainActivity::class.java))
            .setLogo(logo.toBitmap(LOGO_SIZE, LOGO_SIZE))
            .build()
        return launcher.publishDefaultChannel(channel)
    }

    private fun keep(page: EpisodePage, positionMs: Long, durationMs: Long) {
        val seriesId = page.series.id.toString()
        val old = watched().find { it.internalProviderId == seriesId }
        val isNext = isFinished(positionMs, durationMs)
        val episode = if (isNext) page.next else page.episode
        if (episode == null) {
            old?.let(::delete)
            return
        }
        val program = WatchNextProgram.Builder()
            .setLastEngagementTimeUtcMillis(System.currentTimeMillis())
            .setType(TvContractCompat.WatchNextPrograms.TYPE_TV_EPISODE)
            .setTitle(page.series.displayTitle)
            .setDescription(episode.episodeFull)
            .setPosterArtUri(page.series.posterUrl.toUri())
            .setPosterArtAspectRatio(TvContractCompat.WatchNextPrograms.ASPECT_RATIO_MOVIE_POSTER)
            .setIntent(openingIntent(episode))
            .setInternalProviderId(seriesId)
        if (isNext) {
            program.setWatchNextType(TvContractCompat.WatchNextPrograms.WATCH_NEXT_TYPE_NEXT)
        } else {
            program
                .setWatchNextType(TvContractCompat.WatchNextPrograms.WATCH_NEXT_TYPE_CONTINUE)
                .setLastPlaybackPositionMillis(positionMs.toInt())
                .setDurationMillis(durationMs.toInt())
        }
        old?.let(::delete)
        launcher.publishWatchNextProgram(program.build())
    }

    private fun delete(program: WatchNextProgram) {
        context.contentResolver.delete(TvContractCompat.buildWatchNextProgramUri(program.id), null, null)
    }

    private fun episodes() = query(TvContractCompat.PreviewPrograms.CONTENT_URI, PreviewProgram::fromCursor)

    private fun watched() = query(TvContractCompat.WatchNextPrograms.CONTENT_URI, WatchNextProgram::fromCursor)

    private fun <T> query(uri: Uri, read: (Cursor) -> T): List<T> =
        context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
            buildList { while (cursor.moveToNext()) add(read(cursor)) }
        }.orEmpty()

    private fun openingIntent(episode: Episode) =
        Intent(context, MainActivity::class.java).putExtra(EXTRA_EPISODE_ID, episode.id)
}

internal fun isWorthContinuing(positionMs: Long, durationMs: Long) =
    durationMs > 0 && (positionMs >= MIN_WATCHED_MS || isFinished(positionMs, durationMs))
