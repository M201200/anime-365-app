package io.github.m201200.anime365.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import io.github.m201200.anime365.components.Loaded
import io.github.m201200.anime365.components.MainButton
import io.github.m201200.anime365.components.PlainButton
import io.github.m201200.anime365.components.hasSideRail
import io.github.m201200.anime365.core.api.User
import io.github.m201200.anime365.shared.AppServices
import io.github.m201200.anime365.shared.Palette
import io.github.m201200.anime365.shared.R
import io.github.m201200.anime365.shared.TextSkeleton
import io.github.m201200.anime365.shared.linkOpener
import io.github.m201200.anime365.shared.loading.LoadState
import io.github.m201200.anime365.shared.profile.ProfileViewModel
import io.github.m201200.anime365.shared.profile.SITE_PROFILE_URL
import io.github.m201200.anime365.shared.profile.SITE_SUBSCRIPTION_URL
import io.github.m201200.anime365.shared.profile.SOURCE_CODE
import io.github.m201200.anime365.shared.profile.subscriptionText
import io.github.m201200.anime365.shared.rememberPulse
import io.github.m201200.anime365.shared.updates.versionDetails

private val contentMaxWidth = 600.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(services: AppServices, onBack: () -> Unit) {
    val model = viewModel { ProfileViewModel(services) }
    val isWifiOnly by services.downloads.isWifiOnly.collectAsStateWithLifecycle()
    val openLink = linkOpener()
    LifecycleResumeEffect(model) {
        model.onShown()
        onPauseOrDispose {}
    }

    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
        TopAppBar(
            title = { Text(stringResource(R.string.profile)) },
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
        ProfileContent(
            user = model.user.state,
            version = services.updates.version,
            versionDetails = versionDetails(services.updates),
            onVersion = services.updates::openOrCheck,
            screenshotFolder = screenshotFolderOptions(services),
            downloadFolder = downloadFolderOptions(services),
            isWifiOnly = isWifiOnly,
            onWifiOnly = services.downloads::setWifiOnly,
            onRetry = model.user::refresh,
            onLink = openLink,
            onLogout = model::logout,
        )
    }
}

@Composable
internal fun ProfileContent(
    user: LoadState<User>,
    version: String,
    versionDetails: String,
    onVersion: () -> Unit,
    screenshotFolder: FolderOptions?,
    downloadFolder: FolderOptions,
    isWifiOnly: Boolean,
    onWifiOnly: (Boolean) -> Unit,
    onRetry: () -> Unit,
    onLink: (String) -> Unit,
    onLogout: () -> Unit,
) {
    var isLoggingOut by rememberSaveable { mutableStateOf(false) }
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding()
            .wrapContentWidth()
            .widthIn(max = contentMaxWidth),
    ) {
        Loaded(user, onRetry, Modifier.fillMaxWidth(), loading = { AccountSkeleton() }) { AccountRows(it, onLink) }
        FolderRow(R.string.profile_downloads, downloadFolder)
        ListItem(
            checked = isWifiOnly,
            onCheckedChange = onWifiOnly,
            trailingContent = { Switch(isWifiOnly, onCheckedChange = null) },
            verticalAlignment = Alignment.CenterVertically,
            colors = ListItemDefaults.colors(
                selectedContainerColor = Color.Transparent,
                selectedContentColor = MaterialTheme.colorScheme.onSurface,
            ),
        ) { Text(stringResource(R.string.profile_downloads_wifi)) }
        if (screenshotFolder != null) FolderRow(R.string.profile_screenshots, screenshotFolder)
        ListItem(
            onClick = { onLink(SITE_PROFILE_URL) },
            supportingContent = { Text(stringResource(R.string.profile_settings_details)) },
            trailingContent = { ExternalLinkIcon() },
            verticalAlignment = Alignment.CenterVertically,
        ) { Text(stringResource(R.string.profile_settings)) }
        ListItem(
            onClick = { onLink("https://$SOURCE_CODE") },
            supportingContent = { Text(SOURCE_CODE) },
            trailingContent = { ExternalLinkIcon() },
            verticalAlignment = Alignment.CenterVertically,
        ) { Text(stringResource(R.string.profile_source_code)) }
        ListItem(onClick = onVersion, supportingContent = { Text(versionDetails) }) {
            Text(stringResource(R.string.profile_version, version))
        }
        HorizontalDivider(Modifier.padding(horizontal = 16.dp, vertical = 8.dp))
        ListItem(onClick = { isLoggingOut = true }) { Text(stringResource(R.string.logout)) }
        Text(
            stringResource(R.string.unofficial),
            Modifier.padding(16.dp),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodySmall,
        )
    }
    if (isLoggingOut) {
        LogoutDialog(
            onConfirm = {
                isLoggingOut = false
                onLogout()
            },
            onDismiss = { isLoggingOut = false },
        )
    }
}

@Composable
private fun LogoutDialog(onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.widthIn(max = 400.dp),
        title = {
            Text(stringResource(R.string.logout_question), Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
        },
        confirmButton = {
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                MainButton(onConfirm, Modifier.fillMaxWidth()) { Text(stringResource(R.string.logout)) }
                PlainButton(onDismiss, Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.cancel), color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        },
    )
}

@Composable
private fun AccountRows(user: User, onLink: (String) -> Unit) {
    Column {
        AccountHeader {
            Text(user.name, style = MaterialTheme.typography.headlineSmall)
            Text(
                stringResource(R.string.profile_id, user.id),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodyMedium,
            )
        }
        ListItem(
            onClick = { onLink(SITE_SUBSCRIPTION_URL) },
            supportingContent = { Text(subscriptionText(user)) },
            trailingContent = {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        stringResource(if (user.isPremium) R.string.profile_extend else R.string.profile_subscribe),
                        color = MaterialTheme.colorScheme.primary,
                        style = MaterialTheme.typography.labelLarge,
                    )
                    ExternalLinkIcon()
                }
            },
            verticalAlignment = Alignment.CenterVertically,
        ) { Text(stringResource(R.string.profile_subscription)) }
    }
}

@Composable
private fun AccountSkeleton() {
    val pulse = rememberPulse()
    Column(Modifier.graphicsLayer { alpha = pulse.value }) {
        AccountHeader {
            TextSkeleton(MaterialTheme.typography.headlineSmall, Modifier.width(160.dp))
            TextSkeleton(MaterialTheme.typography.bodyMedium, Modifier.width(80.dp))
        }
        ListItem(
            onClick = {},
            supportingContent = {
                Column(Modifier.padding(vertical = 2.dp)) {
                    TextSkeleton(MaterialTheme.typography.bodyMedium, Modifier.width(200.dp))
                    if (!hasSideRail()) TextSkeleton(MaterialTheme.typography.bodyMedium, Modifier.width(120.dp))
                }
            },
            verticalAlignment = Alignment.CenterVertically,
        ) { Text(stringResource(R.string.profile_subscription)) }
    }
}

@Composable
private fun AccountHeader(content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 16.dp), content = content)
}

@Composable
private fun ExternalLinkIcon() {
    Icon(painterResource(R.drawable.external_link), contentDescription = null, Modifier.size(ButtonDefaults.IconSize))
}
