package io.github.m201200.anime365.shared.updates

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import io.github.m201200.anime365.core.updates.AppUpdate
import io.github.m201200.anime365.shared.R
import io.github.m201200.anime365.shared.downloads.fileSize
import io.github.m201200.anime365.shared.downloads.progressText

private val listMarker = Regex("^[-*] ", RegexOption.MULTILINE)

val AppUpdate.notesText: String
    get() = notes.trim().replace(listMarker, "• ")

val UpdateStage.isBusy: Boolean
    get() = this != UpdateStage.Offer && this !is UpdateStage.Failed

@Composable
fun versionDetails(updates: Updates): String =
    updates.available?.let { stringResource(R.string.update_version, it.version) }
        ?: stringResource(updates.checkText)

@Composable
fun updateStatusText(update: AppUpdate, stage: UpdateStage, downloadedBytes: Long, isBlocked: Boolean): String =
    when (stage) {
        UpdateStage.Offer ->
            if (isBlocked) {
                stringResource(R.string.update_blocked)
            } else {
                stringResource(R.string.update_hint, fileSize(LocalResources.current, update.bytes))
            }

        UpdateStage.Downloading -> progressText(LocalResources.current, downloadedBytes, update.bytes)

        UpdateStage.Installing, is UpdateStage.Confirming -> stringResource(R.string.update_installing)

        is UpdateStage.Failed -> stringResource(stage.error)
    }
