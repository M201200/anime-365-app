package io.github.m201200.anime365.profile

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import io.github.m201200.anime365.components.BorderButton
import io.github.m201200.anime365.components.Loaded
import io.github.m201200.anime365.components.MainButton
import io.github.m201200.anime365.components.PlainButton
import io.github.m201200.anime365.core.api.SITE_URL
import io.github.m201200.anime365.core.api.User
import io.github.m201200.anime365.shared.AppServices
import io.github.m201200.anime365.shared.R
import io.github.m201200.anime365.shared.TextSkeleton
import io.github.m201200.anime365.shared.loading.LoadState
import io.github.m201200.anime365.shared.premiumEndDate
import io.github.m201200.anime365.shared.premiumLeft
import io.github.m201200.anime365.shared.profile.ProfileViewModel
import io.github.m201200.anime365.shared.profile.periodText
import io.github.m201200.anime365.shared.rememberPulse
import java.time.LocalDate

private const val SITE_PROFILE_URL = "${SITE_URL}users/profile"
private const val SITE_SUBSCRIPTION_URL = "${SITE_URL}support/index"
private const val SOURCE_CODE = "github.com/M201200/anime-365-app"
private val contentMaxWidth = 600.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(services: AppServices, onBack: () -> Unit) {
    val model = viewModel { ProfileViewModel(services) }
    val links = LocalUriHandler.current
    val context = LocalContext.current
    val version = remember {
        context.packageManager
            .getPackageInfo(context.packageName, 0)
            .versionName
            .orEmpty()
    }

    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
        TopAppBar(
            title = { Text(stringResource(R.string.profile)) },
            modifier = Modifier.widthIn(max = contentMaxWidth),
            navigationIcon = {
                IconButton(onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.back)) }
            },
        )
        ProfileContent(model.user.state, version, model.user::refresh, links::openUri, model::logout)
    }
}

@Composable
internal fun ProfileContent(
    user: LoadState<User>,
    version: String,
    onRetry: () -> Unit,
    onLink: (String) -> Unit,
    onLogout: () -> Unit,
) {
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding()
            .wrapContentWidth()
            .widthIn(max = contentMaxWidth),
    ) {
        Loaded(user, onRetry, Modifier.fillMaxWidth(), loading = { AccountSkeleton() }) {
            AccountSections(it, onLink)
        }
        SectionTitle(R.string.profile_manage)
        Text(
            stringResource(R.string.profile_manage_details),
            Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodyMedium,
        )
        MainButton({ onLink(SITE_PROFILE_URL) }, Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
            Text(stringResource(R.string.profile_manage_action), Modifier.padding(end = ButtonDefaults.IconSpacing))
            ExternalLinkIcon()
        }
        SectionTitle(R.string.profile_about)
        ListItem(supportingContent = { Text(stringResource(R.string.unofficial)) }) {
            Text(stringResource(R.string.profile_version, version))
        }
        ListItem(
            onClick = { onLink("https://$SOURCE_CODE") },
            supportingContent = { Text(SOURCE_CODE) },
            trailingContent = { ExternalLinkIcon() },
        ) { Text(stringResource(R.string.profile_source_code)) }
        BorderButton(onLogout, Modifier.fillMaxWidth().padding(16.dp)) { Text(stringResource(R.string.logout)) }
    }
}

@Composable
private fun AccountSections(user: User, onLink: (String) -> Unit) {
    val timeLeft = user.premiumLeft(LocalDate.now())?.let { periodText(it) }.orEmpty()
    val timeLeftText: @Composable () -> Unit = { Text(stringResource(R.string.profile_premium_left, timeLeft)) }
    Column {
        SectionTitle(R.string.profile_account)
        ListItem(supportingContent = { Text(stringResource(R.string.profile_id, user.id)) }) { Text(user.name) }
        SectionTitle(R.string.profile_subscription)
        ListItem(
            supportingContent = timeLeftText.takeIf { user.isPremium && timeLeft.isNotEmpty() },
            trailingContent = {
                PlainButton({ onLink(SITE_SUBSCRIPTION_URL) }) {
                    Text(stringResource(if (user.isPremium) R.string.profile_extend else R.string.profile_subscribe))
                }
            },
        ) {
            Text(
                if (user.isPremium) {
                    stringResource(R.string.profile_premium, user.premiumEndDate)
                } else {
                    stringResource(R.string.profile_no_premium)
                },
            )
        }
    }
}

@Composable
private fun AccountSkeleton() {
    val pulse = rememberPulse()
    val rowModifier = Modifier
        .graphicsLayer { alpha = pulse.value }
        .fillMaxWidth()
        .height(72.dp)
        .padding(horizontal = 16.dp)
    Column {
        SectionTitle(R.string.profile_account)
        Column(rowModifier, Arrangement.Center) { AccountLinesSkeleton() }
        SectionTitle(R.string.profile_subscription)
        Row(rowModifier, verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) { AccountLinesSkeleton() }
            TextSkeleton(MaterialTheme.typography.labelLarge, Modifier.width(80.dp))
        }
    }
}

@Composable
private fun AccountLinesSkeleton() {
    TextSkeleton(MaterialTheme.typography.bodyLarge, Modifier.width(160.dp))
    TextSkeleton(MaterialTheme.typography.bodyMedium, Modifier.width(120.dp))
}

@Composable
private fun ExternalLinkIcon() {
    Icon(painterResource(R.drawable.external_link), contentDescription = null, Modifier.size(ButtonDefaults.IconSize))
}

@Composable
private fun SectionTitle(@StringRes title: Int) {
    Text(
        stringResource(title),
        Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp),
        color = MaterialTheme.colorScheme.primary,
        style = MaterialTheme.typography.titleSmall,
    )
}
