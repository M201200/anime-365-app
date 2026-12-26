package io.github.m201200.anime365.core.downloads

import android.content.Context
import android.database.SQLException
import android.database.sqlite.SQLiteFullException
import android.os.ParcelFileDescriptor
import android.system.ErrnoException
import android.system.Os
import io.github.m201200.anime365.core.Catalog
import io.github.m201200.anime365.core.Video
import io.github.m201200.anime365.core.api.ApiErrorKind
import io.github.m201200.anime365.core.api.ApiException
import io.github.m201200.anime365.core.api.VideoQuality
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext

private const val SPARE_BYTES = 20 * 1024 * 1024L

class DownloadException(val error: DownloadError) : Exception(error.name)

class EpisodeDownloader(
    context: Context,
    private val catalog: Catalog,
    private val dao: DownloadDao,
    private val files: DownloadFiles,
) {
    private val transfer = FileTransfer()
    private val subtitlesCache = File(context.cacheDir, "subtitles")

    suspend fun size(quality: VideoQuality): Long = withContext(Dispatchers.IO) {
        try {
            transfer.size(quality.urls.first())
        } catch (_: IOException) {
            0
        }
    }

    suspend fun download(id: Int, onProgress: (Long, Long) -> Unit) = withContext(Dispatchers.IO) {
        try {
            val saved = dao.find(id) ?: return@withContext
            val video = catalog.video(saved.translationId)
            val quality = video.qualities.firstOrNull { it.height <= saved.height }
                ?: video.qualities.lastOrNull()
                ?: throw DownloadException(DownloadError.NOT_FOUND)
            val finished = dao.finishedQualities(saved.translationId).find { it.height == quality.height }
            if (finished?.videoUri?.let(files::exists) == true) {
                dao.remove(listOf(id))
                listOfNotNull(saved.videoUri, saved.subtitlesUri).forEach(files::delete)
                return@withContext
            }
            dao.setHeight(id, quality.height)
            val download = saved.copy(height = quality.height)
            if (download.subtitlesUri?.let(files::exists) != true) saveSubtitles(download, video)
            saveVideo(download, quality, onProgress)
        } catch (error: ApiException) {
            throw DownloadException(downloadError(error))
        } catch (_: SQLiteFullException) {
            throw DownloadException(DownloadError.NO_SPACE)
        } catch (_: SQLException) {
            throw DownloadException(DownloadError.UNEXPECTED)
        }
    }

    private suspend fun saveSubtitles(download: Download, video: Video) {
        val source = try {
            loadSubtitles(download.translationId, video)
        } catch (error: ApiException) {
            if (error.kind == ApiErrorKind.NOT_FOUND) null else throw error
        } ?: return
        val uri = create(download, "${fileName(download)}.${source.extension}")
        openForWriting(uri).use { descriptor ->
            try {
                val output = FileOutputStream(descriptor.fileDescriptor)
                output.channel.truncate(0)
                source.inputStream().use { it.copyTo(output) }
            } catch (_: IOException) {
                throw writingFailure(descriptor)
            }
        }
        if (dao.setSubtitles(download.id, uri, source.extension == "ass") == 0) files.delete(uri)
    }

    private suspend fun loadSubtitles(translationId: Int, video: Video): File? {
        val plain = video.vttUrl
        val styled = video.assUrl
        if (styled != null) {
            try {
                return catalog.subtitles(styled, subtitlesCache, "$translationId.ass")
            } catch (error: ApiException) {
                if (plain == null) throw error
            }
        }
        return plain?.let { catalog.subtitles(it, subtitlesCache, "$translationId.vtt") }
    }

    private suspend fun saveVideo(download: Download, quality: VideoQuality, onProgress: (Long, Long) -> Unit) {
        val name = fileName(download)
        val uri = download.videoUri?.takeIf(files::exists) ?: create(download, "$name.mp4.part")
        openForWriting(uri).use { descriptor ->
            if (dao.setVideo(download.id, uri) > 0) {
                transferVideo(download, quality.urls, descriptor, onProgress)
            }
        }
        withContext(NonCancellable) {
            val finished = files.rename(uri, "$name.mp4") ?: throw DownloadException(DownloadError.FOLDER)
            if (dao.finish(download.id, finished) == 0) files.delete(finished)
        }
    }

    private suspend fun transferVideo(
        download: Download,
        urls: List<String>,
        descriptor: ParcelFileDescriptor,
        onProgress: (Long, Long) -> Unit,
    ) {
        val file = FileOutputStream(descriptor.fileDescriptor).channel
        var total = download.totalBytes
        val onStart: suspend (Long) -> Unit = { newTotal ->
            if (newTotal - file.size() + SPARE_BYTES > freeBytes(descriptor)) {
                throw DownloadException(DownloadError.NO_SPACE)
            }
            total = newTotal
            dao.setTotal(download.id, newTotal)
        }
        for (url in urls) {
            try {
                transfer.download(url, file, total, onStart, onProgress)
                return
            } catch (_: StorageException) {
                throw writingFailure(descriptor)
            } catch (_: IOException) {
                currentCoroutineContext().ensureActive()
            }
        }
        throw DownloadException(DownloadError.VIDEO)
    }

    private fun create(download: Download, name: String): String =
        files.create(download, name) ?: throw DownloadException(DownloadError.FOLDER)

    private fun openForWriting(uri: String): ParcelFileDescriptor =
        files.open(uri, "rw") ?: throw DownloadException(DownloadError.FOLDER)

    private fun writingFailure(descriptor: ParcelFileDescriptor) = DownloadException(
        if (freeBytes(descriptor) < SPARE_BYTES) DownloadError.NO_SPACE else DownloadError.FOLDER,
    )

    private fun freeBytes(descriptor: ParcelFileDescriptor): Long = try {
        Os.fstatvfs(descriptor.fileDescriptor).run { f_bavail * f_frsize }
    } catch (_: ErrnoException) {
        Long.MAX_VALUE
    }
}

private fun downloadError(error: ApiException) = when (error.kind) {
    ApiErrorKind.NETWORK -> DownloadError.NETWORK
    ApiErrorKind.SERVER -> DownloadError.SERVER
    ApiErrorKind.ACCESS_DENIED -> DownloadError.ACCESS_DENIED
    ApiErrorKind.NOT_FOUND -> DownloadError.NOT_FOUND
    ApiErrorKind.REJECTED, ApiErrorKind.UNEXPECTED -> DownloadError.UNEXPECTED
}
