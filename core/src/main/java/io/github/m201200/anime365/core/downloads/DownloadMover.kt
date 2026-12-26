package io.github.m201200.anime365.core.downloads

import android.database.SQLException
import android.database.sqlite.SQLiteFullException
import android.os.ParcelFileDescriptor
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext

private const val BUFFER_BYTES = 1024 * 1024

data class MoveSpace(val neededBytes: Long, val availableBytes: Long?) {
    val missingBytes: Long get() = if (availableBytes == null) 0 else maxOf(0, neededBytes - availableBytes)
}

class DownloadMover(private val dao: DownloadDao, private val files: DownloadFiles) {
    suspend fun space(sizes: Map<Download, Long>, folder: String?): MoveSpace = withContext(Dispatchers.IO) {
        sizes.keys.map { it.copy(folder = folder) }.distinctBy(::directoryName).forEach(files::deleteUnfinishedCopies)
        val (near, far) = sizes.entries.partition { files.isSameStorage(it.key.folder, folder) }
        val largestCopy = near.filter { folder == null || it.key.folder == null }.maxOfOrNull { it.value } ?: 0
        val subtitlesBytes = far.sumOf { it.key.subtitlesUri?.let(files::size) ?: 0 }
        val copiedBytes = far.sumOf { it.value } + subtitlesBytes + largestCopy
        MoveSpace(
            neededBytes = if (copiedBytes > 0) copiedBytes + SPARE_BYTES else 0,
            availableBytes = files.availableBytes(folder),
        )
    }

    suspend fun move(download: Download, folder: String?, onProgress: (Long) -> Unit) = withContext(Dispatchers.IO) {
        val video = download.videoUri ?: throw DownloadException(DownloadError.NOT_FOUND)
        val subtitles = download.subtitlesUri?.takeIf(files::exists)
        val target = download.copy(folder = folder)
        val subtitlesExtension = if (download.hasStyledSubtitles) "ass" else "vtt"
        val usualName = fileName(download)
        val isTaken = listOf("mp4", subtitlesExtension).any { files.isTaken(target, "$usualName.$it") }
        val name = if (isTaken) "$usualName (${download.id})" else usualName
        val copies = mutableListOf<String>()
        var isMoved = false

        suspend fun save(newVideo: String, newSubtitles: String?) {
            isMoved = dao.move(download.id, folder, newVideo, newSubtitles ?: download.subtitlesUri) > 0
            if (isMoved) {
                listOfNotNull(video, subtitles).forEach(files::delete)
                files.deleteEmptyDirectory(download)
            }
        }

        try {
            val newSubtitles = subtitles?.let { copy(it, target, "$name.$subtitlesExtension", copies) {} }
            val isMovedDirectly = withContext(NonCancellable) {
                val newVideo = files.move(video, download, target) ?: return@withContext false
                try {
                    save(newVideo, newSubtitles)
                } catch (error: SQLException) {
                    files.move(newVideo, target, download)
                    throw error
                }
                if (!isMoved) files.delete(newVideo)
                true
            }
            if (!isMovedDirectly) {
                val newVideo = copy(video, target, "$name.mp4", copies, onProgress)
                withContext(NonCancellable) { save(newVideo, newSubtitles) }
            }
        } catch (_: SQLiteFullException) {
            throw DownloadException(DownloadError.NO_SPACE)
        } catch (_: SQLException) {
            throw DownloadException(DownloadError.UNEXPECTED)
        } finally {
            if (!isMoved) {
                copies.forEach(files::delete)
                files.deleteEmptyDirectory(target)
            }
        }
    }

    private suspend fun copy(
        source: String,
        target: Download,
        name: String,
        copies: MutableList<String>,
        onProgress: (Long) -> Unit,
    ): String {
        val input = files.open(source, "r") ?: throw DownloadException(DownloadError.NOT_FOUND)
        val copy = input.use {
            val uri = files.create(target, "$name$COPY_SUFFIX") ?: throw DownloadException(DownloadError.FOLDER)
            copies += uri
            val output = files.open(uri, "rw") ?: throw DownloadException(DownloadError.FOLDER)
            output.use { copyBytes(input, output, target.folder, onProgress) }
            uri
        }
        val renamed = files.rename(copy, name) ?: throw DownloadException(DownloadError.FOLDER)
        copies -= copy
        copies += renamed
        return renamed
    }

    private suspend fun copyBytes(
        source: ParcelFileDescriptor,
        target: ParcelFileDescriptor,
        folder: String?,
        onProgress: (Long) -> Unit,
    ) {
        val neededBytes = source.statSize + SPARE_BYTES
        if (neededBytes > freeBytes(target) && !files.clearCachesFor(folder, neededBytes)) {
            throw DownloadException(DownloadError.NO_SPACE)
        }
        try {
            val input = FileInputStream(source.fileDescriptor)
            val output = FileOutputStream(target.fileDescriptor)
            output.channel.truncate(0)
            val buffer = ByteArray(BUFFER_BYTES)
            var copied = 0L
            while (true) {
                currentCoroutineContext().ensureActive()
                val count = input.read(buffer)
                if (count < 0) break
                output.write(buffer, 0, count)
                copied += count
                onProgress(copied)
            }
            target.fileDescriptor.sync()
            if (copied != source.statSize) throw DownloadException(DownloadError.FOLDER)
        } catch (_: IOException) {
            throw writingFailure(target)
        }
    }
}
