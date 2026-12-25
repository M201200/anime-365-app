package io.github.m201200.anime365.core.updates

import io.github.m201200.anime365.core.api.ApiErrorKind
import io.github.m201200.anime365.core.api.ApiException
import io.github.m201200.anime365.core.api.USER_AGENT
import io.github.m201200.anime365.core.api.apiJson
import io.github.m201200.anime365.core.downloads.FileTransfer
import io.github.m201200.anime365.core.downloads.StorageException
import java.io.File
import java.io.IOException
import java.io.RandomAccessFile
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import okhttp3.OkHttpClient
import okhttp3.Request

private const val LATEST_RELEASE_URL = "https://api.github.com/repos/M201200/anime-365-app/releases/latest"

@Serializable
private data class Release(
    @SerialName("tag_name") val tag: String,
    val body: String = "",
    val assets: List<ReleaseFile> = emptyList(),
)

@Serializable
private data class ReleaseFile(val name: String, val size: Long, @SerialName("browser_download_url") val url: String)

@Serializable
data class AppUpdate(val version: String, val notes: String, val url: String, val bytes: Long) {
    fun toJson(): String = apiJson.encodeToString(this)

    companion object {
        fun fromJson(json: String): AppUpdate? = try {
            apiJson.decodeFromString(json)
        } catch (_: SerializationException) {
            null
        }
    }
}

class NoSpaceException : Exception()

class Releases(private val latestUrl: String = LATEST_RELEASE_URL) {
    private val client = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .build()
    private val transfer = FileTransfer()

    suspend fun latest(fileName: String): AppUpdate? = withContext(Dispatchers.IO) {
        val request = Request.Builder().url(latestUrl).header("User-Agent", USER_AGENT).build()
        val release = try {
            client.newCall(request).execute().use { response ->
                if (response.code == 404) return@withContext null
                if (!response.isSuccessful) throw ApiException(ApiErrorKind.SERVER)
                apiJson.decodeFromString<Release>(response.body.string())
            }
        } catch (_: IOException) {
            throw ApiException(ApiErrorKind.NETWORK)
        } catch (_: SerializationException) {
            throw ApiException(ApiErrorKind.UNEXPECTED)
        }
        release.assets.find { it.name == fileName }?.let {
            AppUpdate(release.tag.removePrefix("v"), release.body, it.url, it.size)
        }
    }

    suspend fun download(update: AppUpdate, file: File, onProgress: (Long) -> Unit) = withContext(Dispatchers.IO) {
        try {
            RandomAccessFile(file, "rw").use {
                transfer.download(update.url, it.channel, update.bytes, onStart = {}) { bytes, _ -> onProgress(bytes) }
            }
        } catch (_: StorageException) {
            throw NoSpaceException()
        } catch (_: IOException) {
            throw ApiException(ApiErrorKind.NETWORK)
        }
    }
}

fun isNewerVersion(version: String, than: String): Boolean {
    val new = versionNumbers(version)
    val old = versionNumbers(than)
    for (index in 0 until maxOf(new.size, old.size)) {
        val difference = new.getOrElse(index) { 0 } - old.getOrElse(index) { 0 }
        if (difference != 0) return difference > 0
    }
    return false
}

private fun versionNumbers(version: String): List<Int> = version.split('.').map { it.toIntOrNull() ?: 0 }
