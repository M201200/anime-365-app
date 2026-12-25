package io.github.m201200.anime365.profile

import android.content.ContentResolver
import android.content.Intent
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.ListItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.core.net.toUri
import io.github.m201200.anime365.components.PlainButton
import io.github.m201200.anime365.episode.DEFAULT_SCREENSHOT_FOLDER
import io.github.m201200.anime365.episode.folderName
import io.github.m201200.anime365.shared.R
import io.github.m201200.anime365.shared.Settings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private const val FOLDER_ACCESS = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION

internal class ScreenshotFolderOptions(val name: String, val onChoose: () -> Unit, val onReset: (() -> Unit)?)

@Composable
internal fun screenshotFolderOptions(settings: Settings): ScreenshotFolderOptions? {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return null
    val resolver = LocalContext.current.contentResolver
    var folder by remember { mutableStateOf(settings.screenshotFolder?.toUri()) }
    val name by produceState("", folder) {
        val chosen = folder
        value = if (chosen == null) {
            DEFAULT_SCREENSHOT_FOLDER
        } else {
            withContext(Dispatchers.IO) { folderName(resolver, chosen) }
        }
    }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { chosen ->
        if (chosen == null) return@rememberLauncherForActivityResult
        resolver.takePersistableUriPermission(chosen, FOLDER_ACCESS)
        settings.screenshotFolder = chosen.toString()
        folder = chosen
        releaseOtherFolders(resolver, settings)
    }
    val onReset = {
        settings.screenshotFolder = null
        folder = null
        releaseOtherFolders(resolver, settings)
    }
    return ScreenshotFolderOptions(name, { picker.launch(folder) }, onReset.takeIf { folder != null })
}

private fun releaseOtherFolders(resolver: ContentResolver, settings: Settings) {
    resolver.persistedUriPermissions
        .filter { it.uri.toString() != settings.screenshotFolder }
        .forEach { resolver.releasePersistableUriPermission(it.uri, FOLDER_ACCESS) }
}

@Composable
internal fun ScreenshotFolderRow(options: ScreenshotFolderOptions) {
    val onReset = options.onReset
    ListItem(
        onClick = options.onChoose,
        supportingContent = { Text(options.name) },
        trailingContent = if (onReset == null) {
            null
        } else {
            { PlainButton(onReset) { Text(stringResource(R.string.profile_screenshots_reset)) } }
        },
        verticalAlignment = Alignment.CenterVertically,
    ) { Text(stringResource(R.string.profile_screenshots)) }
}
