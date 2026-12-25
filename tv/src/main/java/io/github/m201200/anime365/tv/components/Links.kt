package io.github.m201200.anime365.tv.components

import android.widget.Toast
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler

@Composable
fun linkOpener(): (String) -> Unit {
    val context = LocalContext.current
    val browser = LocalUriHandler.current
    return { url ->
        try {
            browser.openUri(url)
        } catch (_: IllegalArgumentException) {
            Toast.makeText(context, url, Toast.LENGTH_LONG).show()
        }
    }
}
