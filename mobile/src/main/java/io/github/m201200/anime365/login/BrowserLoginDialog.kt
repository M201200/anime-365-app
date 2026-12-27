package io.github.m201200.anime365.login

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenu
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.m201200.anime365.components.MainButton
import io.github.m201200.anime365.components.PlainButton
import io.github.m201200.anime365.core.api.siteAddresses
import io.github.m201200.anime365.core.api.siteName
import io.github.m201200.anime365.shared.R
import io.github.m201200.anime365.shared.login.BrowserLoginState

@Composable
internal fun BrowserLoginDialog(
    state: BrowserLoginState,
    site: String,
    onSite: (String) -> Unit,
    onLink: (String) -> Unit,
    onRestart: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.widthIn(max = 400.dp),
        title = {
            Text(
                stringResource(R.string.login_browser_title),
                Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center,
            )
        },
        text = {
            Column(
                Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(20.dp),
            ) {
                Text(
                    stringResource(R.string.login_browser_hint),
                    Modifier.fillMaxWidth(),
                    textAlign = TextAlign.Center,
                    style = LocalTextStyle.current.copy(lineBreak = LineBreak.Heading),
                )
                CodeBox(state)
                SitePicker(site, onSite)
            }
        },
        confirmButton = {
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                if (state is BrowserLoginState.Failed) {
                    MainButton(onRestart, Modifier.fillMaxWidth()) { Text(stringResource(R.string.login_code_new)) }
                } else {
                    val url = (state as? BrowserLoginState.Waiting)?.url
                    MainButton({ url?.let(onLink) }, Modifier.fillMaxWidth(), enabled = url != null) {
                        Text(stringResource(R.string.login_browser_open))
                    }
                }
                PlainButton(onDismiss, Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.cancel), color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SitePicker(site: String, onSite: (String) -> Unit) {
    var isOpen by remember { mutableStateOf(false) }
    ExposedDropdownMenuBox(isOpen, { isOpen = it }) {
        OutlinedTextField(
            siteName(site),
            onValueChange = {},
            Modifier.fillMaxWidth().menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable),
            readOnly = true,
            singleLine = true,
            label = { Text(stringResource(R.string.login_site)) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(isOpen) },
        )
        ExposedDropdownMenu(isOpen, { isOpen = false }) {
            siteAddresses.forEach {
                DropdownMenuItem(
                    text = { Text(siteName(it)) },
                    onClick = {
                        isOpen = false
                        onSite(it)
                    },
                )
            }
        }
    }
}

@Composable
private fun CodeBox(state: BrowserLoginState) {
    Box(
        Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface, MaterialTheme.shapes.small)
            .heightIn(min = 72.dp)
            .padding(16.dp),
        contentAlignment = Alignment.Center,
    ) {
        when (state) {
            BrowserLoginState.Starting, BrowserLoginState.SigningIn -> CircularProgressIndicator(Modifier.size(32.dp))

            is BrowserLoginState.Waiting -> Text(
                state.code,
                color = MaterialTheme.colorScheme.onSurface,
                letterSpacing = 6.sp,
                style = MaterialTheme.typography.headlineMedium,
            )

            is BrowserLoginState.Failed -> Text(
                stringResource(state.error),
                color = MaterialTheme.colorScheme.error,
                textAlign = TextAlign.Center,
            )
        }
    }
}
