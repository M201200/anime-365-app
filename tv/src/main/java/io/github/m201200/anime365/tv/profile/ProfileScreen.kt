package io.github.m201200.anime365.tv.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.tv.material3.Icon
import androidx.tv.material3.ListItem
import androidx.tv.material3.ListItemDefaults
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import io.github.m201200.anime365.core.api.User
import io.github.m201200.anime365.shared.AppServices
import io.github.m201200.anime365.shared.Palette
import io.github.m201200.anime365.shared.R
import io.github.m201200.anime365.shared.TextSkeleton
import io.github.m201200.anime365.shared.loading.LoadState
import io.github.m201200.anime365.shared.profile.ProfileViewModel
import io.github.m201200.anime365.shared.profile.SITE_PROFILE_URL
import io.github.m201200.anime365.shared.profile.SITE_SUBSCRIPTION_URL
import io.github.m201200.anime365.shared.profile.SOURCE_CODE
import io.github.m201200.anime365.shared.profile.subscriptionText
import io.github.m201200.anime365.shared.rememberPulse
import io.github.m201200.anime365.shared.updates.versionDetails
import io.github.m201200.anime365.tv.components.ConfirmDialog
import io.github.m201200.anime365.tv.components.Loaded
import io.github.m201200.anime365.tv.components.contentStart
import io.github.m201200.anime365.tv.components.linkOpener
import io.github.m201200.anime365.tv.components.screenEdge
import io.github.m201200.anime365.tv.dimming.DimmingPanel
import io.github.m201200.anime365.tv.dimming.dimmingText

private val profileWidth = 440.dp
private val rowInset = 16.dp

@Composable
fun ProfileScreen(services: AppServices) {
    val model = viewModel { ProfileViewModel(services) }
    val settings = services.settings
    var dimmingMinutes by remember { mutableIntStateOf(settings.dimmingMinutes) }
    var dimmingPercent by remember { mutableIntStateOf(settings.dimmingPercent) }
    var isDimmingOpen by rememberSaveable { mutableStateOf(false) }
    ProfileContent(
        user = model.user.state,
        version = services.updates.version,
        versionDetails = versionDetails(services.updates),
        onVersion = services.updates::openOrCheck,
        dimming = dimmingText(dimmingMinutes, dimmingPercent),
        onRetry = model.user::refresh,
        onLink = linkOpener(),
        onDimming = { isDimmingOpen = true },
        onLogout = model::logout,
    )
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
internal fun ProfileContent(
    user: LoadState<User>,
    version: String,
    versionDetails: String,
    onVersion: () -> Unit,
    dimming: String,
    onRetry: () -> Unit,
    onLink: (String) -> Unit,
    onDimming: () -> Unit,
    onLogout: () -> Unit,
) {
    var isLoggingOut by rememberSaveable { mutableStateOf(false) }
    val errorMargin = if (user is LoadState.Failed) Modifier.padding(horizontal = 8.dp) else Modifier
    Column(
        Modifier
            .fillMaxSize()
            .padding(start = contentStart, top = screenEdge)
            .wrapContentWidth(Alignment.Start)
            .width(profileWidth),
        Arrangement.spacedBy(4.dp),
    ) {
        Loaded(user, onRetry, loading = { AccountSkeleton() }, errorMargin) { AccountRows(it, onLink) }
        ProfileRow(stringResource(R.string.dimming), onDimming, details = { Text(dimming) })
        ProfileRow(
            title = stringResource(R.string.profile_settings),
            onClick = { onLink(SITE_PROFILE_URL) },
            details = { Text(stringResource(R.string.profile_settings_details)) },
            trailing = { ExternalLinkIcon() },
        )
        ProfileRow(
            title = stringResource(R.string.profile_source_code),
            onClick = { onLink("https://$SOURCE_CODE") },
            details = { Text(SOURCE_CODE) },
            trailing = { ExternalLinkIcon() },
        )
        ProfileRow(stringResource(R.string.profile_version, version), onVersion, details = { Text(versionDetails) })
        Spacer(
            Modifier
                .padding(horizontal = rowInset, vertical = 8.dp)
                .fillMaxWidth()
                .height(1.dp)
                .background(Palette.dimOutline),
        )
        ProfileRow(stringResource(R.string.logout), onClick = { isLoggingOut = true })
        Text(
            stringResource(R.string.unofficial),
            Modifier.padding(horizontal = rowInset, vertical = 12.dp),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodySmall,
        )
    }
    if (isLoggingOut) {
        ConfirmDialog(
            question = R.string.logout_question,
            action = R.string.logout,
            onConfirm = {
                isLoggingOut = false
                onLogout()
            },
            onDismiss = { isLoggingOut = false },
        )
    }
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
        ProfileRow(
            title = stringResource(R.string.profile_subscription),
            onClick = { onLink(SITE_SUBSCRIPTION_URL) },
            details = { Text(subscriptionText(user)) },
            trailing = {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        stringResource(if (user.isPremium) R.string.profile_extend else R.string.profile_subscribe),
                        style = MaterialTheme.typography.labelLarge,
                    )
                    ExternalLinkIcon()
                }
            },
        )
    }
}

@Composable
private fun AccountSkeleton() {
    val pulse = rememberPulse()
    Column(Modifier.graphicsLayer { alpha = pulse.value }) {
        AccountHeader {
            TextSkeleton(MaterialTheme.typography.headlineSmall, Modifier.size(160.dp, 29.dp))
            TextSkeleton(MaterialTheme.typography.bodyMedium, Modifier.size(80.dp, 16.dp))
        }
        ProfileRow(
            title = stringResource(R.string.profile_subscription),
            onClick = {},
            details = { TextSkeleton(MaterialTheme.typography.bodySmall, Modifier.size(280.dp, 14.dp)) },
        )
    }
}

@Composable
private fun AccountHeader(content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier.padding(start = rowInset, end = rowInset, bottom = 16.dp),
        Arrangement.spacedBy(4.dp),
        content = content,
    )
}

@Composable
private fun ProfileRow(
    title: String,
    onClick: () -> Unit,
    details: (@Composable () -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
) {
    ListItem(
        selected = false,
        onClick = onClick,
        headlineContent = { Text(title) },
        supportingContent = details,
        trailingContent = trailing,
        shape = ListItemDefaults.shape(MaterialTheme.shapes.small),
        scale = ListItemDefaults.scale(focusedScale = 1f),
    )
}

@Composable
private fun ExternalLinkIcon() {
    Icon(painterResource(R.drawable.external_link), contentDescription = null, Modifier.size(18.dp))
}
