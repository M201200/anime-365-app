package io.github.m201200.anime365.tv.profile

import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Person
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import io.github.m201200.anime365.core.api.User
import io.github.m201200.anime365.shared.AppServices
import io.github.m201200.anime365.shared.Palette
import io.github.m201200.anime365.shared.R
import io.github.m201200.anime365.shared.TextSkeleton
import io.github.m201200.anime365.shared.loading.LoadState
import io.github.m201200.anime365.shared.premiumEndDate
import io.github.m201200.anime365.shared.premiumLeft
import io.github.m201200.anime365.shared.profile.ProfileViewModel
import io.github.m201200.anime365.shared.profile.periodText
import io.github.m201200.anime365.shared.rememberPulse
import io.github.m201200.anime365.tv.components.FocusableBox
import io.github.m201200.anime365.tv.components.Loaded
import io.github.m201200.anime365.tv.components.PlainButton
import io.github.m201200.anime365.tv.components.SectionTitle
import io.github.m201200.anime365.tv.components.contentStart
import io.github.m201200.anime365.tv.components.ghostButtonColors
import java.time.LocalDate

private val profileWidth = 480.dp

@Composable
fun ProfileScreen(services: AppServices) {
    val model = viewModel { ProfileViewModel(services) }
    val context = LocalContext.current
    val version = remember {
        context.packageManager
            .getPackageInfo(context.packageName, 0)
            .versionName
            .orEmpty()
    }
    ProfileContent(model.user.state, version, model.user::refresh, model::logout)
}

@Composable
internal fun ProfileContent(user: LoadState<User>, version: String, onRetry: () -> Unit, onLogout: () -> Unit) {
    Column(
        Modifier.fillMaxSize().padding(start = contentStart, top = 24.dp).width(profileWidth),
        Arrangement.spacedBy(16.dp),
    ) {
        SectionTitle(rememberVectorPainter(Icons.Default.Person), stringResource(R.string.profile))
        Loaded(user, onRetry, loading = { AccountSkeleton() }) { AccountCard(it) }
        Column(
            Modifier.width(profileWidth).background(Palette.card, MaterialTheme.shapes.medium).padding(16.dp),
        ) {
            Block(
                title = R.string.profile_about,
                text = stringResource(R.string.profile_version, version),
                details = stringResource(R.string.unofficial),
            )
        }
        PlainButton(
            onLogout,
            colors = ghostButtonColors(),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.border),
        ) { Text(stringResource(R.string.logout)) }
    }
}

@Composable
private fun AccountCard(user: User) {
    val timeLeft = user.premiumLeft(LocalDate.now())?.let { periodText(it) }.orEmpty()
    FocusableBox(Modifier.width(profileWidth).background(Palette.card, MaterialTheme.shapes.small)) {
        Column(Modifier.fillMaxWidth().padding(16.dp), Arrangement.spacedBy(16.dp)) {
            Block(R.string.profile_account, user.name, stringResource(R.string.profile_id, user.id))
            Block(
                title = R.string.profile_subscription,
                text = if (user.isPremium) {
                    stringResource(R.string.profile_premium, user.premiumEndDate)
                } else {
                    stringResource(R.string.profile_no_premium)
                },
                details = if (user.isPremium && timeLeft.isNotEmpty()) {
                    stringResource(R.string.profile_premium_left, timeLeft)
                } else {
                    null
                },
            )
        }
    }
}

@Composable
private fun Block(@StringRes title: Int, text: String, details: String?) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            stringResource(title),
            color = MaterialTheme.colorScheme.primary,
            style = MaterialTheme.typography.titleSmall,
        )
        Text(text, style = MaterialTheme.typography.bodyLarge)
        if (details != null) {
            Text(
                details,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }
}

@Composable
private fun AccountSkeleton() {
    val pulse = rememberPulse()
    FocusableBox(
        Modifier
            .graphicsLayer { alpha = pulse.value }
            .width(profileWidth)
            .background(Palette.card, MaterialTheme.shapes.small),
    ) {
        Column(Modifier.padding(16.dp), Arrangement.spacedBy(16.dp)) {
            repeat(2) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    TextSkeleton(MaterialTheme.typography.titleSmall, Modifier.width(88.dp))
                    TextSkeleton(MaterialTheme.typography.bodyLarge, Modifier.width(200.dp))
                    TextSkeleton(MaterialTheme.typography.bodySmall, Modifier.width(120.dp))
                }
            }
        }
    }
}
