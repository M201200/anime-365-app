package io.github.m201200.anime365.tv.login

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Warning
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.tv.material3.Icon
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Surface
import androidx.tv.material3.SurfaceDefaults
import androidx.tv.material3.Text
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import com.google.zxing.qrcode.encoder.Encoder
import io.github.m201200.anime365.core.api.siteLink
import io.github.m201200.anime365.core.api.siteName
import io.github.m201200.anime365.shared.Palette
import io.github.m201200.anime365.shared.R
import io.github.m201200.anime365.shared.login.BrowserLoginState
import io.github.m201200.anime365.tv.components.MainButton
import io.github.m201200.anime365.tv.components.PlainButton
import io.github.m201200.anime365.tv.components.Spinner
import io.github.m201200.anime365.tv.settings.SitePanel

private const val QUIET_ZONE = 4
private val qrSize = 260.dp
private val codeHeight = 40.dp

@Composable
internal fun QrLoginDialog(
    state: BrowserLoginState,
    site: String,
    onSite: (String) -> Unit,
    onRestart: () -> Unit,
    onDismiss: () -> Unit,
) {
    val focus = remember { FocusRequester() }
    val hasFailed = state is BrowserLoginState.Failed
    var isSiteOpen by remember { mutableStateOf(false) }
    Dialog(onDismiss, DialogProperties(usePlatformDefaultWidth = false)) {
        QrLoginContent(state, site, focus, { isSiteOpen = true }, onRestart, onDismiss)
        LaunchedEffect(hasFailed) { focus.requestFocus() }
    }
    if (isSiteOpen) {
        SitePanel(stringResource(R.string.login_site), site, onSite, onClose = { isSiteOpen = false })
    }
}

@Composable
internal fun QrLoginContent(
    state: BrowserLoginState,
    site: String,
    focus: FocusRequester,
    onSite: () -> Unit,
    onRestart: () -> Unit,
    onDismiss: () -> Unit,
) {
    Surface(
        shape = MaterialTheme.shapes.large,
        colors = SurfaceDefaults.colors(containerColor = Palette.raised, contentColor = Palette.text),
    ) {
        Row(Modifier.padding(32.dp), Arrangement.spacedBy(32.dp), Alignment.CenterVertically) {
            Box(
                Modifier.size(qrSize).background(Palette.card, MaterialTheme.shapes.small),
                contentAlignment = Alignment.Center,
            ) {
                when (state) {
                    BrowserLoginState.Starting, BrowserLoginState.SigningIn -> Spinner()

                    is BrowserLoginState.Waiting -> QrCode(siteLink(state.url, site))

                    is BrowserLoginState.Failed -> Icon(
                        Icons.Default.Warning,
                        contentDescription = null,
                        Modifier.size(64.dp),
                        tint = MaterialTheme.colorScheme.error,
                    )
                }
            }
            Column(Modifier.width(340.dp), Arrangement.spacedBy(16.dp)) {
                Text(stringResource(R.string.login_qr), style = MaterialTheme.typography.titleLarge)
                Text(stringResource(R.string.login_qr_hint))
                Box(Modifier.heightIn(min = codeHeight), contentAlignment = Alignment.CenterStart) {
                    if (state is BrowserLoginState.Waiting) {
                        Text(state.code, style = MaterialTheme.typography.headlineMedium)
                    }
                    if (state is BrowserLoginState.Failed) {
                        Text(stringResource(state.error), color = MaterialTheme.colorScheme.error)
                    }
                }
                PlainButton(onSite) { Text(stringResource(R.string.login_site_button, siteName(site))) }
                if (state is BrowserLoginState.Failed) {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        MainButton(onRestart, Modifier.focusRequester(focus)) {
                            Text(stringResource(R.string.login_code_new))
                        }
                        PlainButton(onDismiss) { Text(stringResource(R.string.cancel)) }
                    }
                } else {
                    PlainButton(onDismiss, Modifier.focusRequester(focus)) { Text(stringResource(R.string.cancel)) }
                }
            }
        }
    }
}

@Composable
private fun QrCode(url: String) {
    val cells = remember(url) { Encoder.encode(url, ErrorCorrectionLevel.M).matrix }
    Canvas(Modifier.fillMaxSize().background(Color.White, MaterialTheme.shapes.small)) {
        val cell = (size.width / (cells.width + 2 * QUIET_ZONE)).toInt().toFloat()
        val start = ((size.width - cell * cells.width) / 2).toInt().toFloat()
        for (row in 0 until cells.height) {
            for (column in 0 until cells.width) {
                if (cells.get(column, row).toInt() == 1) {
                    drawRect(Color.Black, Offset(start + column * cell, start + row * cell), Size(cell, cell))
                }
            }
        }
    }
}
