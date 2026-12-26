package io.github.m201200.anime365.settings

import android.content.ActivityNotFoundException
import android.content.ContentResolver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.offset
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import io.github.m201200.anime365.components.PlainButton
import io.github.m201200.anime365.episode.DEFAULT_SCREENSHOT_FOLDER
import io.github.m201200.anime365.episode.folderName
import io.github.m201200.anime365.shared.AppServices
import io.github.m201200.anime365.shared.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val FOLDER_ACCESS = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION

internal class FolderOptions(val name: String, val onChoose: () -> Unit, val onReset: (() -> Unit)?)

@Composable
internal fun screenshotFolderOptions(services: AppServices): FolderOptions? {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return null
    val settings = services.settings
    return folderOptions(services, settings.screenshotFolder, DEFAULT_SCREENSHOT_FOLDER) {
        settings.screenshotFolder = it
    }
}

@Composable
internal fun downloadFolderOptions(services: AppServices, onChanged: () -> Unit): FolderOptions {
    val saved = services.settings.downloadFolder
    return folderOptions(services, saved, stringResource(R.string.settings_downloads_default)) {
        services.downloads.setFolder(it)
        onChanged()
    }
}

@Composable
private fun folderOptions(
    services: AppServices,
    saved: String?,
    defaultName: String,
    onSave: (String?) -> Unit,
): FolderOptions {
    val context = LocalContext.current
    val resolver = context.contentResolver
    var folder by remember { mutableStateOf(saved?.toUri()) }
    val name by produceState("", folder) {
        val chosen = folder
        value = if (chosen == null) defaultName else withContext(Dispatchers.IO) { folderName(resolver, chosen) }
    }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { chosen ->
        if (chosen == null) return@rememberLauncherForActivityResult
        try {
            resolver.takePersistableUriPermission(chosen, FOLDER_ACCESS)
        } catch (_: SecurityException) {
            showFailure(context)
            return@rememberLauncherForActivityResult
        }
        onSave(chosen.toString())
        folder = chosen
        releaseUnusedFolders(resolver, services)
    }
    val onReset = {
        onSave(null)
        folder = null
        releaseUnusedFolders(resolver, services)
    }
    val onChoose = {
        try {
            picker.launch(folder)
        } catch (_: ActivityNotFoundException) {
            showFailure(context)
        }
    }
    return FolderOptions(name, onChoose, onReset.takeIf { folder != null })
}

private fun showFailure(context: Context) =
    Toast.makeText(context, R.string.settings_folder_failed, Toast.LENGTH_LONG).show()

internal fun releaseUnusedFolders(resolver: ContentResolver, services: AppServices) {
    services.scope.launch {
        val downloadFolders = services.downloads.usedFolders() ?: return@launch
        val used = downloadFolders +
            setOfNotNull(services.settings.screenshotFolder, services.settings.downloadFolder)
        resolver.persistedUriPermissions
            .filter { it.uri.toString() !in used }
            .forEach { resolver.releasePersistableUriPermission(it.uri, FOLDER_ACCESS) }
    }
}

@Composable
internal fun FolderRow(options: FolderOptions, isEnabled: Boolean = true) {
    val onReset = options.onReset
    ListItem(
        onClick = options.onChoose,
        enabled = isEnabled,
        supportingContent = {
            Column {
                Text(options.name)
                if (onReset != null) {
                    PlainButton(onReset, Modifier.offset(x = (-12).dp), enabled = isEnabled) {
                        Text(stringResource(R.string.settings_folder_reset))
                    }
                }
            }
        },
        trailingContent = { Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null) },
        verticalAlignment = Alignment.CenterVertically,
    ) { Text(stringResource(R.string.settings_folder)) }
}
