package io.github.m201200.anime365.tv.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Switch
import androidx.tv.material3.Text
import io.github.m201200.anime365.core.api.siteName
import io.github.m201200.anime365.shared.AppServices
import io.github.m201200.anime365.shared.R
import io.github.m201200.anime365.shared.linkOpener
import io.github.m201200.anime365.shared.profile.SOURCE_CODE
import io.github.m201200.anime365.shared.updates.versionDetails
import io.github.m201200.anime365.tv.components.DetailsRow
import io.github.m201200.anime365.tv.components.ExternalLinkIcon
import io.github.m201200.anime365.tv.components.SectionTitle
import io.github.m201200.anime365.tv.components.contentStart
import io.github.m201200.anime365.tv.components.detailsInset
import io.github.m201200.anime365.tv.components.detailsWidth
import io.github.m201200.anime365.tv.components.screenEdge
import io.github.m201200.anime365.tv.dimming.DimmingPanel
import io.github.m201200.anime365.tv.dimming.dimmingText

@Composable
fun SettingsScreen(services: AppServices) {
    val settings = services.settings
    val isSignedIn = services.session.isSignedIn
    var seekSeconds by remember(isSignedIn) { mutableIntStateOf(settings.seekSeconds) }
    var dimmingMinutes by remember { mutableIntStateOf(settings.dimmingMinutes) }
    var dimmingPercent by remember { mutableIntStateOf(settings.dimmingPercent) }
    var isDimmingOpen by rememberSaveable { mutableStateOf(false) }
    var isSiteOpen by rememberSaveable { mutableStateOf(false) }
    var isSeekStepOpen by rememberSaveable { mutableStateOf(false) }
    SettingsContent(
        site = siteName(settings.siteAddress),
        onSite = { isSiteOpen = true },
        seekSeconds = seekSeconds.takeIf { isSignedIn },
        onSeekStep = { isSeekStepOpen = true },
        showsClosedMenu = settings.showsClosedMenu,
        onClosedMenu = settings::toggleClosedMenu,
        dimming = dimmingText(dimmingMinutes, dimmingPercent),
        onDimming = { isDimmingOpen = true },
        version = services.updates.version,
        versionDetails = versionDetails(services.updates),
        onVersion = services.updates::openOrCheck,
        onLink = linkOpener(),
    )
    if (isSiteOpen) {
        SitePanel(
            title = stringResource(R.string.settings_site),
            selected = settings.siteAddress,
            onSelect = settings::chooseSite,
            onClose = { isSiteOpen = false },
        )
    }
    if (isSeekStepOpen) {
        SeekStepPanel(
            selected = seekSeconds,
            onSelect = {
                seekSeconds = it
                settings.seekSeconds = it
            },
            onClose = { isSeekStepOpen = false },
        )
    }
    if (isDimmingOpen) {
        DimmingPanel(
            minutes = dimmingMinutes,
            percent = dimmingPercent,
            onMinutes = {
                dimmingMinutes = it
                settings.dimmingMinutes = it
            },
            onPercent = {
                dimmingPercent = it
                settings.dimmingPercent = it
            },
            onClose = { isDimmingOpen = false },
        )
    }
}

@Composable
internal fun SettingsContent(
    site: String,
    onSite: () -> Unit,
    seekSeconds: Int?,
    onSeekStep: () -> Unit,
    showsClosedMenu: Boolean,
    onClosedMenu: () -> Unit,
    dimming: String,
    onDimming: () -> Unit,
    version: String,
    versionDetails: String,
    onVersion: () -> Unit,
    onLink: (String) -> Unit,
) {
    Column(
        Modifier
            .fillMaxSize()
            .padding(start = contentStart, top = screenEdge)
            .wrapContentWidth(Alignment.Start)
            .width(detailsWidth),
        Arrangement.spacedBy(4.dp),
    ) {
        SectionTitle(
            rememberVectorPainter(Icons.Default.Settings),
            stringResource(R.string.settings),
            Modifier.padding(start = detailsInset, bottom = 12.dp),
        )
        DetailsRow(stringResource(R.string.settings_site), onSite, details = { Text(site) })
        if (seekSeconds != null) {
            DetailsRow(
                title = stringResource(R.string.settings_seek_step),
                onClick = onSeekStep,
                details = { Text(stringResource(R.string.seconds, seekSeconds)) },
            )
        }
        DetailsRow(
            title = stringResource(R.string.settings_menu),
            onClick = onClosedMenu,
            details = {
                val state = if (showsClosedMenu) R.string.settings_menu_shown else R.string.settings_menu_hidden
                Text(stringResource(state))
            },
            trailing = { Switch(showsClosedMenu, onCheckedChange = null) },
        )
        DetailsRow(stringResource(R.string.dimming), onDimming, details = { Text(dimming) })
        DetailsRow(stringResource(R.string.settings_version, version), onVersion, details = { Text(versionDetails) })
        DetailsRow(
            title = stringResource(R.string.settings_source_code),
            onClick = { onLink("https://$SOURCE_CODE") },
            details = { Text(SOURCE_CODE) },
            trailing = { ExternalLinkIcon() },
        )
        Text(
            stringResource(R.string.unofficial),
            Modifier.padding(horizontal = detailsInset, vertical = 12.dp),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodySmall,
        )
    }
}
