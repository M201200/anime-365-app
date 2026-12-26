package io.github.m201200.anime365.episode

import android.content.ContentResolver
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.provider.DocumentsContract
import android.provider.MediaStore
import android.view.View
import androidx.annotation.RequiresApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.m201200.anime365.shared.R
import io.github.m201200.anime365.shared.episode.EpisodePlayer
import io.github.m201200.anime365.shared.episode.videoFrame
import io.github.m201200.anime365.shared.playbackTime
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

internal const val DEFAULT_SCREENSHOT_FOLDER = "Pictures/Anime 365"
private const val SCREENSHOT_TYPE = "image/png"
internal const val DEVICE_FILES = "com.android.externalstorage.documents"
private val forbiddenInFileNames = Regex("""[\\/:*?"<>|]""")

internal class Screenshot(val uri: Uri?, val folder: String)

@RequiresApi(Build.VERSION_CODES.Q)
internal suspend fun takeScreenshot(screen: View, player: EpisodePlayer, title: String, folder: Uri?): Screenshot {
    val time = playbackTime(player.positionMs).replace(':', '.')
    val frame = videoFrame(screen, player) ?: return Screenshot(null, DEFAULT_SCREENSHOT_FOLDER)
    val name = "$title · $time.png".replace(forbiddenInFileNames, " ")
    val resolver = screen.context.contentResolver
    return withContext(Dispatchers.IO) {
        folder?.let { saveInFolder(resolver, it, frame, name) }
            ?: Screenshot(saveInPictures(resolver, frame, name), DEFAULT_SCREENSHOT_FOLDER)
    }
}

internal fun folderName(resolver: ContentResolver, folder: Uri): String {
    val id = DocumentsContract.getTreeDocumentId(folder)
    val path = id.substringAfter(':')
    if (folder.authority == DEVICE_FILES && path.isNotEmpty()) return path
    val nameColumn = arrayOf(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
    val name = try {
        resolver.query(DocumentsContract.buildDocumentUriUsingTree(folder, id), nameColumn, null, null, null)
            ?.use { if (it.moveToFirst()) it.getString(0) else null }
    } catch (_: RuntimeException) {
        null
    }
    return name ?: id
}

private fun saveInFolder(resolver: ContentResolver, folder: Uri, frame: Bitmap, name: String): Screenshot? {
    val directory = DocumentsContract.buildDocumentUriUsingTree(folder, DocumentsContract.getTreeDocumentId(folder))
    return try {
        val uri = DocumentsContract.createDocument(resolver, directory, SCREENSHOT_TYPE, name) ?: return null
        if (write(resolver, uri, frame)) {
            Screenshot(uri, folderName(resolver, folder))
        } else {
            DocumentsContract.deleteDocument(resolver, uri)
            null
        }
    } catch (_: IOException) {
        null
    } catch (_: RuntimeException) {
        null
    }
}

@RequiresApi(Build.VERSION_CODES.Q)
private fun saveInPictures(resolver: ContentResolver, frame: Bitmap, name: String): Uri? {
    val details = ContentValues().apply {
        put(MediaStore.Images.Media.DISPLAY_NAME, name)
        put(MediaStore.Images.Media.MIME_TYPE, SCREENSHOT_TYPE)
        put(MediaStore.Images.Media.RELATIVE_PATH, DEFAULT_SCREENSHOT_FOLDER)
        put(MediaStore.Images.Media.IS_PENDING, 1)
    }
    return try {
        val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, details) ?: return null
        if (write(resolver, uri, frame)) {
            resolver.update(uri, ContentValues().apply { put(MediaStore.Images.Media.IS_PENDING, 0) }, null, null)
            uri
        } else {
            resolver.delete(uri, null, null)
            null
        }
    } catch (_: RuntimeException) {
        null
    }
}

private fun write(resolver: ContentResolver, uri: Uri, frame: Bitmap): Boolean = try {
    resolver.openOutputStream(uri)?.use { frame.compress(Bitmap.CompressFormat.PNG, 100, it) } ?: false
} catch (_: IOException) {
    false
}

internal fun shareScreenshot(context: Context, uri: Uri) {
    val intent = Intent(Intent.ACTION_SEND)
        .setType(SCREENSHOT_TYPE)
        .putExtra(Intent.EXTRA_STREAM, uri)
        .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    context.startActivity(Intent.createChooser(intent, null).addFlags(Intent.FLAG_ACTIVITY_NO_USER_ACTION))
}

@Composable
internal fun ScreenshotMessage(folder: String, onShare: (() -> Unit)?, modifier: Modifier = Modifier) {
    val message = if (onShare == null) {
        stringResource(R.string.player_screenshot_failed)
    } else {
        stringResource(R.string.player_screenshot_saved, folder)
    }
    Surface(
        modifier,
        shape = MaterialTheme.shapes.small,
        color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.7f),
        contentColor = MaterialTheme.colorScheme.onSurface,
    ) {
        Row(Modifier.height(32.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(
                message,
                Modifier.weight(1f, fill = false).padding(horizontal = 12.dp),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.labelMedium,
            )
            if (onShare != null) {
                Box(
                    Modifier
                        .clickable(role = Role.Button, onClick = onShare)
                        .fillMaxHeight()
                        .padding(horizontal = 12.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        stringResource(R.string.player_screenshot_share),
                        color = MaterialTheme.colorScheme.primary,
                        style = MaterialTheme.typography.labelMedium,
                    )
                }
            }
        }
    }
}
