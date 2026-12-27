package io.github.m201200.anime365.shared

import android.widget.Toast
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import io.github.m201200.anime365.core.api.SITE_URL
import io.github.m201200.anime365.core.api.siteLink

val LocalSiteAddress = compositionLocalOf { SITE_URL }

@Composable
fun linkOpener(): (String) -> Unit {
    val context = LocalContext.current
    val browser = LocalUriHandler.current
    val siteAddress = LocalSiteAddress.current
    return { link ->
        val url = siteLink(link, siteAddress)
        try {
            browser.openUri(url)
        } catch (_: IllegalArgumentException) {
            Toast.makeText(context, url, Toast.LENGTH_LONG).show()
        }
    }
}
