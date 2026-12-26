package io.github.m201200.anime365.core.downloads

import android.content.ContentResolver
import android.content.Context
import android.net.Uri
import android.os.Environment
import android.os.ParcelFileDescriptor
import android.os.storage.StorageManager
import android.provider.DocumentsContract
import android.system.ErrnoException
import android.system.Os
import androidx.documentfile.provider.DocumentFile
import java.io.File
import java.io.FileNotFoundException
import java.io.IOException

internal const val SPARE_BYTES = 20 * 1024 * 1024L
internal const val COPY_SUFFIX = ".moving"
private const val ANY_FILE = "application/octet-stream"
private const val DEVICE_STORAGE = "com.android.externalstorage.documents"
private const val MAIN_VOLUME = "primary"
private const val DOCUMENTS_FOLDER = "home"

class DownloadFiles(private val context: Context) {
    private val storage = context.getSystemService(StorageManager::class.java)

    fun size(uri: String): Long = file(uri)?.length() ?: 0

    fun delete(uri: String) {
        file(uri)?.delete()
    }

    fun deleteEmptyDirectory(download: Download) {
        val directory = root(download.folder)?.findFile(directoryName(download)) ?: return
        if (directory.isDirectory && directory.listFiles().isEmpty()) directory.delete()
    }

    fun copy(uri: String, target: File) {
        val source = open(uri, "r") ?: throw IOException("Cannot open the file")
        target.parentFile?.mkdirs()
        ParcelFileDescriptor.AutoCloseInputStream(source).use { input ->
            target.outputStream().use { input.copyTo(it) }
        }
    }

    internal fun exists(uri: String): Boolean = file(uri)?.exists() == true

    internal fun isTaken(download: Download, name: String): Boolean =
        root(download.folder)?.findFile(directoryName(download))?.findFile(name) != null

    internal fun create(download: Download, name: String): String? {
        val parent = directory(download) ?: return null
        parent.findFile(name)?.delete()
        val path = parent.uri.takeIf { it.scheme == ContentResolver.SCHEME_FILE }?.path
        if (path != null) return Uri.fromFile(File(path, name)).toString()
        return parent.createFile(ANY_FILE, name)?.uri?.toString()
    }

    internal fun open(uri: String, mode: String): ParcelFileDescriptor? = try {
        context.contentResolver.openFileDescriptor(Uri.parse(uri), mode)
    } catch (_: IOException) {
        null
    } catch (_: RuntimeException) {
        null
    }

    internal fun rename(uri: String, name: String): String? {
        val file = file(uri) ?: return null
        return if (file.renameTo(name)) file.uri.toString() else null
    }

    internal fun move(uri: String, from: Download, to: Download): String? {
        val folder = to.folder
        if (from.folder == null || folder == null || !isSameStorage(from.folder, folder)) return null
        val source = root(from.folder)?.findFile(directoryName(from)) ?: return null
        val target = directory(to) ?: return null
        return try {
            DocumentsContract.moveDocument(context.contentResolver, Uri.parse(uri), source.uri, target.uri)?.let {
                val id = DocumentsContract.getDocumentId(it)
                DocumentsContract.buildDocumentUriUsingTree(Uri.parse(folder), id).toString()
            }
        } catch (_: FileNotFoundException) {
            null
        } catch (_: RuntimeException) {
            null
        }
    }

    internal fun deleteUnfinishedCopies(download: Download) {
        val directory = root(download.folder)?.findFile(directoryName(download)) ?: return
        directory.listFiles().filter { it.name?.endsWith(COPY_SUFFIX) == true }.forEach { it.delete() }
        deleteEmptyDirectory(download)
    }

    internal fun isSameStorage(first: String?, second: String?): Boolean {
        val volume = volume(first)
        return volume != null && volume == volume(second)
    }

    internal fun availableBytes(folder: String?): Long? {
        if (volume(folder) != MAIN_VOLUME) {
            val directory = root(folder)?.uri ?: return null
            return open(directory.toString(), "r")?.use(::freeBytes)?.takeIf { it != Long.MAX_VALUE }
        }
        val appFolder = appFolder()
        val allocatable = try {
            storage.getAllocatableBytes(storage.getUuidForPath(appFolder))
        } catch (_: IOException) {
            0
        }
        return maxOf(appFolder.usableSpace, allocatable)
    }

    internal fun clearCachesFor(folder: String?, bytes: Long): Boolean {
        if (volume(folder) != MAIN_VOLUME) return false
        return try {
            storage.allocateBytes(storage.getUuidForPath(appFolder()), bytes)
            true
        } catch (_: IOException) {
            false
        }
    }

    private fun file(uri: String): DocumentFile? {
        val parsed = Uri.parse(uri)
        val path = parsed.path
        return if (parsed.scheme == ContentResolver.SCHEME_FILE && path != null) {
            DocumentFile.fromFile(File(path))
        } else {
            DocumentFile.fromTreeUri(context, parsed)
        }
    }

    private fun directory(download: Download): DocumentFile? {
        val root = root(download.folder) ?: return null
        val name = directoryName(download)
        return root.findFile(name)?.takeIf { it.isDirectory } ?: root.createDirectory(name)
    }

    private fun root(folder: String?): DocumentFile? {
        if (folder != null) return DocumentFile.fromTreeUri(context, Uri.parse(folder))
        return DocumentFile.fromFile(appFolder())
    }

    private fun appFolder(): File = context.getExternalFilesDir(Environment.DIRECTORY_MOVIES) ?: context.filesDir

    private fun volume(folder: String?): String? {
        if (folder == null) return MAIN_VOLUME
        val uri = Uri.parse(folder)
        if (uri.authority != DEVICE_STORAGE) return null
        val volume = DocumentsContract.getTreeDocumentId(uri).substringBefore(':')
        return if (volume == DOCUMENTS_FOLDER) MAIN_VOLUME else volume
    }
}

internal fun writingFailure(descriptor: ParcelFileDescriptor) = DownloadException(
    if (freeBytes(descriptor) < SPARE_BYTES) DownloadError.NO_SPACE else DownloadError.FOLDER,
)

internal fun freeBytes(descriptor: ParcelFileDescriptor): Long = try {
    Os.fstatvfs(descriptor.fileDescriptor).run { f_bavail * f_frsize }
} catch (_: ErrnoException) {
    Long.MAX_VALUE
}
