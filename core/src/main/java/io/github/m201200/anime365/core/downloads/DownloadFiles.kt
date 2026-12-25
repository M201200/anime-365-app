package io.github.m201200.anime365.core.downloads

import android.content.ContentResolver
import android.content.Context
import android.net.Uri
import android.os.Environment
import android.os.ParcelFileDescriptor
import androidx.documentfile.provider.DocumentFile
import java.io.File
import java.io.IOException

private const val ANY_FILE = "application/octet-stream"

class DownloadFiles(private val context: Context) {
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

    internal fun create(download: Download, name: String): String? {
        val root = root(download.folder) ?: return null
        val directory = directoryName(download)
        val parent = root.findFile(directory)?.takeIf { it.isDirectory } ?: root.createDirectory(directory)
        val path = parent?.uri?.takeIf { it.scheme == ContentResolver.SCHEME_FILE }?.path
        if (path != null) return Uri.fromFile(File(path, name)).toString()
        parent?.findFile(name)?.delete()
        return parent?.createFile(ANY_FILE, name)?.uri?.toString()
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

    private fun file(uri: String): DocumentFile? {
        val parsed = Uri.parse(uri)
        val path = parsed.path
        return if (parsed.scheme == ContentResolver.SCHEME_FILE && path != null) {
            DocumentFile.fromFile(File(path))
        } else {
            DocumentFile.fromTreeUri(context, parsed)
        }
    }

    private fun root(folder: String?): DocumentFile? {
        if (folder != null) return DocumentFile.fromTreeUri(context, Uri.parse(folder))
        return DocumentFile.fromFile(context.getExternalFilesDir(Environment.DIRECTORY_MOVIES) ?: context.filesDir)
    }
}
