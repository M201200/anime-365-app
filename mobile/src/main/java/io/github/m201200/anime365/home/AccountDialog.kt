package io.github.m201200.anime365.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.m201200.anime365.components.Loaded
import io.github.m201200.anime365.core.api.User
import io.github.m201200.anime365.shared.R
import io.github.m201200.anime365.shared.loading.LoadState
import io.github.m201200.anime365.shared.premiumEndDate

@Composable
internal fun AccountDialog(user: LoadState<User?>, onRetry: () -> Unit, onLogout: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.account)) },
        text = {
            Loaded(user, onRetry, Modifier.fillMaxWidth()) {
                if (it != null) AccountDetails(it)
            }
        },
        confirmButton = { TextButton(onDismiss) { Text(stringResource(R.string.close)) } },
        dismissButton = { TextButton(onLogout) { Text(stringResource(R.string.logout)) } },
    )
}

@Composable
private fun AccountDetails(user: User) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(user.name, style = MaterialTheme.typography.titleMedium)
        Text(
            if (user.isPremium) {
                stringResource(R.string.account_premium, user.premiumEndDate)
            } else {
                stringResource(R.string.account_no_premium)
            },
        )
        Text(stringResource(R.string.unofficial), style = MaterialTheme.typography.bodySmall)
    }
}
