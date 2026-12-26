package io.github.m201200.anime365.core.downloads

import io.github.m201200.anime365.core.api.USER_AGENT
import java.io.IOException
import java.nio.channels.Channels
import java.nio.channels.FileChannel
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.Call
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response

private const val CHUNK_BYTES = 256 * 1024L

internal class StorageException(cause: IOException) : Exception(cause)

internal class FileTransfer {
    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .build()

    suspend fun size(url: String): Long =
        client.newCall(request(url).header("Range", "bytes=0-0").build()).read { response ->
            response.header("Content-Range")?.substringAfter('/')?.toLongOrNull() ?: 0
        }

    suspend fun download(
        url: String,
        file: FileChannel,
        knownTotal: Long,
        onStart: suspend (Long) -> Unit,
        onProgress: (Long, Long) -> Unit,
    ) = withContext(Dispatchers.IO) {
        val start = file.size()
        if (start > 0 && start == knownTotal) return@withContext
        if (start == 0L || !resume(url, file, knownTotal, onStart, onProgress)) {
            restart(url, file, onStart, onProgress)
        }
    }

    private suspend fun resume(
        url: String,
        file: FileChannel,
        total: Long,
        onStart: suspend (Long) -> Unit,
        onProgress: (Long, Long) -> Unit,
    ): Boolean {
        val start = file.size()
        val request = request(url).header("Range", "bytes=$start-").build()
        return client.newCall(request).read { response ->
            if (response.header("Content-Range") != "bytes $start-${total - 1}/$total") return@read false
            onStart(total)
            save(response, file, total, onProgress)
            true
        }
    }

    private suspend fun restart(
        url: String,
        file: FileChannel,
        onStart: suspend (Long) -> Unit,
        onProgress: (Long, Long) -> Unit,
    ) = client.newCall(request(url).build()).read { response ->
        if (!response.isSuccessful || response.body.contentType()?.type == "text") throw IOException("No video")
        val total = maxOf(response.body.contentLength(), 0)
        writing { file.truncate(0) }
        onStart(total)
        save(response, file, total, onProgress)
    }

    private fun save(response: Response, file: FileChannel, total: Long, onProgress: (Long, Long) -> Unit) {
        val source = response.body.source()
        val output = Channels.newOutputStream(file)
        var saved = file.size()
        writing { file.position(saved) }
        while (source.request(1)) {
            source.request(CHUNK_BYTES)
            val count = source.buffer.size
            writing { source.buffer.writeTo(output, count) }
            saved += count
            onProgress(saved, total)
        }
        if (total > 0 && saved != total) throw IOException("The video ended early")
    }

    private fun request(url: String): Request.Builder {
        val address = url.toHttpUrlOrNull() ?: throw IOException("Wrong address")
        return Request.Builder().url(address).header("User-Agent", USER_AGENT).header("Accept-Encoding", "identity")
    }

    private fun writing(write: () -> Unit) = try {
        write()
    } catch (error: IOException) {
        throw StorageException(error)
    }

    private suspend fun <T> Call.read(block: suspend (Response) -> T): T = coroutineScope {
        val canceller = launch(start = CoroutineStart.UNDISPATCHED) {
            try {
                awaitCancellation()
            } finally {
                this@read.cancel()
            }
        }
        try {
            execute().use { block(it) }
        } catch (error: IOException) {
            ensureActive()
            throw error
        } finally {
            canceller.cancel()
        }
    }
}
