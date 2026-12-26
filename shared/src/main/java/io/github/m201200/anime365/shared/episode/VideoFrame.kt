package io.github.m201200.anime365.shared.episode

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Rect
import android.os.Handler
import android.os.Looper
import android.util.Rational
import android.util.TypedValue
import android.view.PixelCopy
import android.view.SurfaceView
import android.view.View
import androidx.annotation.OptIn
import androidx.core.graphics.createBitmap
import androidx.core.view.allViews
import androidx.media3.common.util.UnstableApi
import androidx.media3.ui.SubtitleView
import kotlin.coroutines.resume
import kotlinx.coroutines.suspendCancellableCoroutine

suspend fun videoFrame(screen: View, player: EpisodePlayer): Bitmap? {
    val video = screen.allViews.filterIsInstance<SurfaceView>().firstOrNull() ?: return null
    if (!video.holder.surface.isValid || video.width == 0 || video.height == 0) return null
    val surface = createBitmap(video.width, video.height)
    val result = player.withSubtitlesInPlace {
        if (!video.holder.surface.isValid) return@withSubtitlesInPlace PixelCopy.ERROR_SOURCE_INVALID
        suspendCancellableCoroutine { continuation ->
            PixelCopy.request(video, surface, { continuation.resume(it) }, Handler(Looper.getMainLooper()))
        }
    }
    if (result != PixelCopy.SUCCESS) return null
    val bounds = videoBounds(Rect(0, 0, surface.width, surface.height), player.aspectRatio)
    val frame = createBitmap(bounds.width(), bounds.height())
    val canvas = Canvas(frame)
    canvas.drawBitmap(surface, -bounds.left.toFloat(), -bounds.top.toFloat(), null)
    drawSubtitles(screen, player, canvas)
    return frame
}

@OptIn(UnstableApi::class)
private fun drawSubtitles(screen: View, player: EpisodePlayer, canvas: Canvas) {
    val cues = (player.state as? PlayerState.Ready)?.player?.currentCues?.cues.orEmpty()
    val shown = screen.allViews.filterIsInstance<SubtitleView>().firstOrNull()
    if (cues.isEmpty() || shown == null) return
    val textSize = shown.height * subtitleTextFraction(screen.context, player.subtitleSize)
    SubtitleView(screen.context).apply {
        setUserDefaultStyle()
        setFixedTextSize(TypedValue.COMPLEX_UNIT_PX, textSize)
        setCues(cues)
        measure(
            View.MeasureSpec.makeMeasureSpec(canvas.width, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(canvas.height, View.MeasureSpec.EXACTLY),
        )
        layout(0, 0, canvas.width, canvas.height)
        draw(canvas)
    }
}

fun videoBounds(area: Rect, ratio: Rational): Rect {
    val width = minOf(area.width(), area.height() * ratio.numerator / ratio.denominator)
    val height = minOf(area.height(), area.width() * ratio.denominator / ratio.numerator)
    val left = area.centerX() - width / 2
    val top = area.centerY() - height / 2
    return Rect(left, top, left + width, top + height)
}
