package io.github.m201200.anime365.tv.profile

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import io.github.m201200.anime365.core.api.User
import io.github.m201200.anime365.shared.AppServices
import io.github.m201200.anime365.shared.R
import io.github.m201200.anime365.shared.TextSkeleton
import io.github.m201200.anime365.shared.linkOpener
import io.github.m201200.anime365.shared.loading.LoadState
import io.github.m201200.anime365.shared.profile.ProfileViewModel
import io.github.m201200.anime365.shared.profile.SITE_PROFILE_URL
import io.github.m201200.anime365.shared.profile.SITE_SUBSCRIPTION_URL
import io.github.m201200.anime365.shared.profile.subscriptionText
import io.github.m201200.anime365.shared.rememberPulse
import io.github.m201200.anime365.tv.components.ConfirmDialog
import io.github.m201200.anime365.tv.components.DetailsRow
import io.github.m201200.anime365.tv.components.ExternalLinkIcon
import io.github.m201200.anime365.tv.components.Loaded
import io.github.m201200.anime365.tv.components.contentStart
import io.github.m201200.anime365.tv.components.detailsInset
import io.github.m201200.anime365.tv.components.detailsWidth
import io.github.m201200.anime365.tv.components.screenEdge

@Composable
fun ProfileScreen(services: AppServices) {
    val model = viewModel { ProfileViewModel(services) }
    ProfileContent(
        user = model.user.state,
        onRetry = model.user::refresh,
        onLink = linkOpener(),
        onLogout = model::logout,
    )
}

@Composable
internal fun ProfileContent(
    user: LoadState<User>,
    onRetry: () -> Unit,
    onLink: (String) -> Unit,
    onLogout: () -> Unit,
) {
    var isLoggingOut by rememberSaveable { mutableStateOf(false) }
    val errorMargin = if (user is LoadState.Failed) Modifier.padding(horizontal = 8.dp) else Modifier
    Column(
        Modifier
            .fillMaxSize()
            .padding(start = contentStart, top = screenEdge)
            .wrapContentWidth(Alignment.Start)
            .width(detailsWidth),
        Arrangement.spacedBy(4.dp),
    ) {
        Loaded(user, onRetry, loading = { AccountSkeleton() }, errorMargin) { AccountRows(it, onLink) }
        DetailsRow(
            title = stringResource(R.string.profile_settings),
            onClick = { onLink(SITE_PROFILE_URL) },
            details = { Text(stringResource(R.string.profile_settings_details)) },
            trailing = { ExternalLinkIcon() },
        )
        DetailsRow(stringResource(R.string.logout), onClick = { isLoggingOut = true })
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
        DetailsRow(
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
        DetailsRow(
            title = stringResource(R.string.profile_subscription),
            onClick = {},
            details = { TextSkeleton(MaterialTheme.typography.bodySmall, Modifier.size(280.dp, 14.dp)) },
        )
    }
}

@Composable
private fun AccountHeader(content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier.padding(start = detailsInset, end = detailsInset, bottom = 16.dp),
        Arrangement.spacedBy(4.dp),
        content = content,
    )
}
