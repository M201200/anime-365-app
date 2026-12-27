package io.github.m201200.anime365.settings

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import io.github.m201200.anime365.components.ExternalLinkIcon
import io.github.m201200.anime365.core.api.siteName
import io.github.m201200.anime365.core.downloads.MoveSpace
import io.github.m201200.anime365.downloads.startMovingFiles
import io.github.m201200.anime365.downloads.stopMovingFiles
import io.github.m201200.anime365.shared.AppServices
import io.github.m201200.anime365.shared.Palette
import io.github.m201200.anime365.shared.R
import io.github.m201200.anime365.shared.linkOpener
import io.github.m201200.anime365.shared.profile.SOURCE_CODE
import io.github.m201200.anime365.shared.updates.versionDetails

private val contentMaxWidth = 600.dp

@Composable
fun SettingsScreen(services: AppServices, onBack: () -> Unit) {
    val context = LocalContext.current
    val downloads = services.downloads
    val settings = services.settings
    val isSignedIn = services.session.isSignedIn
    var seekSeconds by remember(isSignedIn) { mutableIntStateOf(settings.seekSeconds) }
    var isChoosingSite by rememberSaveable { mutableStateOf(false) }
    var isChoosingSeekStep by rememberSaveable { mutableStateOf(false) }
    val isWifiOnly by downloads.isWifiOnly.collectAsStateWithLifecycle()
    val oldFiles by downloads.episodesElsewhere.collectAsStateWithLifecycle(emptyList())
    val fileMove by downloads.fileMove.collectAsStateWithLifecycle()
    val moveError by downloads.moveError.collectAsStateWithLifecycle()
    var isAskingToMove by rememberSaveable { mutableStateOf(false) }
    val oldBytes = oldFiles.sumOf { it.bytes }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val moveSpace by produceState<MoveSpace?>(null, isAskingToMove, oldFiles) {
        value = null
        if (isAskingToMove && oldFiles.isNotEmpty()) {
            lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) { value = downloads.spaceToMove(oldFiles) }
        }
    }
    val space = moveSpace

    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
        TopAppBar(
            title = { Text(stringResource(R.string.settings)) },
            modifier = Modifier
                .fillMaxWidth()
                .background(Palette.bar)
                .wrapContentWidth()
                .widthIn(max = contentMaxWidth),
            navigationIcon = {
                IconButton(onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.back)) }
            },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = Palette.bar),
        )
        SettingsContent(
            site = siteName(settings.siteAddress),
            onSite = { isChoosingSite = true },
            seekSeconds = seekSeconds.takeIf { isSignedIn },
            onSeekStep = { isChoosingSeekStep = true },
            downloadFolder = downloadFolderOptions(services) { isAskingToMove = downloads.hasFilesElsewhere() },
            move = MoveOptions(
                files = oldFiles.size,
                bytes = oldBytes,
                progress = fileMove,
                error = moveError,
                onAsk = { isAskingToMove = true },
                onStop = { stopMovingFiles(context) },
            ),
            isWifiOnly = isWifiOnly,
            onWifiOnly = downloads::setWifiOnly,
            screenshotFolder = screenshotFolderOptions(services),
            version = services.updates.version,
            versionDetails = versionDetails(services.updates),
            onVersion = services.updates::openOrCheck,
            onLink = linkOpener(),
        )
    }
    if (isChoosingSite) {
        SiteDialog(settings.siteAddress, settings::chooseSite, onDismiss = { isChoosingSite = false })
    }
    if (isChoosingSeekStep) {
        SeekStepDialog(
            selected = seekSeconds,
            onSelect = {
                seekSeconds = it
                settings.seekSeconds = it
            },
            onDismiss = { isChoosingSeekStep = false },
        )
    }
    if (isAskingToMove && oldFiles.isNotEmpty() && space != null) {
        MoveDialog(
            files = oldFiles.size,
            bytes = oldBytes,
            missingBytes = space.missingBytes,
            onMove = {
                isAskingToMove = false
                startMovingFiles(context)
            },
            onKeep = { isAskingToMove = false },
        )
    }
}

@Composable
internal fun SettingsContent(
    site: String,
    onSite: () -> Unit,
    seekSeconds: Int?,
    onSeekStep: () -> Unit,
    downloadFolder: FolderOptions,
    move: MoveOptions,
    isWifiOnly: Boolean,
    onWifiOnly: (Boolean) -> Unit,
    screenshotFolder: FolderOptions?,
    version: String,
    versionDetails: String,
    onVersion: () -> Unit,
    onLink: (String) -> Unit,
) {
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding()
            .wrapContentWidth()
            .widthIn(max = contentMaxWidth),
    ) {
        ListItem(onClick = onSite, supportingContent = { Text(site) }) { Text(stringResource(R.string.settings_site)) }
        if (seekSeconds != null) {
            ListItem(onClick = onSeekStep, supportingContent = {
                Text(stringResource(R.string.seconds, seekSeconds))
            }) {
                Text(stringResource(R.string.settings_seek_step))
            }
        }
        GroupTitle(R.string.downloads)
        FolderRow(downloadFolder, isEnabled = move.progress == null)
        MoveRow(move)
        ListItem(
            checked = isWifiOnly,
            onCheckedChange = onWifiOnly,
            trailingContent = { Switch(isWifiOnly, onCheckedChange = null) },
            verticalAlignment = Alignment.CenterVertically,
            colors = ListItemDefaults.colors(
                selectedContainerColor = Color.Transparent,
                selectedContentColor = MaterialTheme.colorScheme.onSurface,
            ),
        ) { Text(stringResource(R.string.settings_downloads_wifi)) }
        if (screenshotFolder != null) {
            GroupTitle(R.string.settings_screenshots)
            FolderRow(screenshotFolder)
        }
        GroupTitle(R.string.settings_about)
        ListItem(onClick = onVersion, supportingContent = { Text(versionDetails) }) {
            Text(stringResource(R.string.settings_version, version))
        }
        ListItem(
            onClick = { onLink("https://$SOURCE_CODE") },
            supportingContent = { Text(SOURCE_CODE) },
            trailingContent = { ExternalLinkIcon() },
            verticalAlignment = Alignment.CenterVertically,
        ) { Text(stringResource(R.string.settings_source_code)) }
        Text(
            stringResource(R.string.unofficial),
            Modifier.padding(16.dp),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodySmall,
        )
    }
}

@Composable
private fun GroupTitle(@StringRes text: Int) {
    Text(
        stringResource(text),
        Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 4.dp).semantics { heading() },
        color = MaterialTheme.colorScheme.primary,
        style = MaterialTheme.typography.titleSmall,
    )
}
