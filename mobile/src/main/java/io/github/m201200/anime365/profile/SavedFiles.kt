package io.github.m201200.anime365.profile

import android.content.ActivityNotFoundException
import android.content.ContentResolver
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.DocumentsContract
import android.provider.DocumentsContract.Document
import android.provider.MediaStore
import android.widget.Toast
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import io.github.m201200.anime365.episode.DEFAULT_SCREENSHOT_FOLDER
import io.github.m201200.anime365.episode.DEVICE_FILES
import io.github.m201200.anime365.shared.R
import io.github.m201200.anime365.shared.downloads.fileSize
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private const val MEGABYTE = 1024 * 1024L
private val screenshotName = Regex(""".* · \d+(\.\d\d)+( \(\d+\))?\.png""")

internal data class SavedFiles(val count: Int, val bytes: Long)

@Composable
internal fun savedFilesText(files: SavedFiles?): String = when {
    files == null -> ""

    files.count == 0 -> stringResource(R.string.files_none)

    else -> stringResource(
        R.string.files_saved,
        files.count,
        fileSize(LocalResources.current, maxOf(files.bytes, MEGABYTE)),
    )
}

internal suspend fun savedScreenshots(resolver: ContentResolver, folder: Uri?): SavedFiles =
    withContext(Dispatchers.IO) {
        val sizes = if (folder == null) ownImages(resolver) else imagesIn(resolver, folder)
        SavedFiles(sizes.size, sizes.sum())
    }

internal fun openScreenshots(context: Context, folder: Uri?, hasImages: Boolean) {
    val directory = if (folder == null) {
        val path = if (hasImages || createDefaultFolder()) DEFAULT_SCREENSHOT_FOLDER else Environment.DIRECTORY_PICTURES
        DocumentsContract.buildDocumentUri(DEVICE_FILES, "primary:$path")
    } else {
        DocumentsContract.buildDocumentUri(folder.authority, DocumentsContract.getTreeDocumentId(folder))
    }
    try {
        context.startActivity(Intent(Intent.ACTION_VIEW).setDataAndType(directory, Document.MIME_TYPE_DIR))
    } catch (_: ActivityNotFoundException) {
        Toast.makeText(context, R.string.folder_not_opened, Toast.LENGTH_LONG).show()
    }
}

private fun createDefaultFolder(): Boolean {
    val folder = File(Environment.getExternalStorageDirectory(), DEFAULT_SCREENSHOT_FOLDER)
    return folder.isDirectory || folder.mkdirs()
}

private fun ownImages(resolver: ContentResolver): List<Long> {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return emptyList()
    return imageSizes(
        resolver,
        MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
        MediaStore.Images.Media.DISPLAY_NAME,
        MediaStore.Images.Media.SIZE,
        "${MediaStore.Images.Media.RELATIVE_PATH} = '$DEFAULT_SCREENSHOT_FOLDER/'",
    )
}

private fun imagesIn(resolver: ContentResolver, folder: Uri): List<Long> {
    val children =
        DocumentsContract.buildChildDocumentsUriUsingTree(folder, DocumentsContract.getTreeDocumentId(folder))
    return imageSizes(resolver, children, Document.COLUMN_DISPLAY_NAME, Document.COLUMN_SIZE)
}

private fun imageSizes(
    resolver: ContentResolver,
    source: Uri,
    nameColumn: String,
    sizeColumn: String,
    condition: String? = null,
): List<Long> = try {
    resolver.query(source, arrayOf(nameColumn, sizeColumn), condition, null, null)?.use { rows ->
        buildList {
            while (rows.moveToNext()) {
                val name = rows.getString(0)
                if (name != null && screenshotName.matches(name)) add(rows.getLong(1))
            }
        }
    }.orEmpty()
} catch (_: RuntimeException) {
    emptyList()
}
