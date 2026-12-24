package io.github.m201200.anime365.tv.series

import android.widget.Toast
import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import io.github.m201200.anime365.core.api.Series
import io.github.m201200.anime365.shared.Palette
import io.github.m201200.anime365.shared.R
import io.github.m201200.anime365.shared.otherTitles
import io.github.m201200.anime365.shared.pageUrl
import io.github.m201200.anime365.shared.webLinks
import io.github.m201200.anime365.tv.components.PlainButton
import io.github.m201200.anime365.tv.components.ghostButtonColors

private val siteButtonHeight = 36.dp
private val linkHeight = 28.dp

@Composable
internal fun SeriesReferences(series: Series, modifier: Modifier) {
    val context = LocalContext.current
    val browser = LocalUriHandler.current
    val pageUrl = series.pageUrl

    fun open(url: String) {
        try {
            browser.openUri(url)
        } catch (_: IllegalArgumentException) {
            Toast.makeText(context, url, Toast.LENGTH_LONG).show()
        }
    }

    Column(modifier, Arrangement.spacedBy(12.dp)) {
        if (series.otherTitles.isNotEmpty()) {
            ReferenceBlock(R.string.series_other_titles) {
                series.otherTitles.forEach { Text(it, style = MaterialTheme.typography.bodySmall) }
            }
        }
        if (pageUrl != null || series.webLinks.isNotEmpty()) {
            ReferenceBlock(R.string.series_links) {
                if (pageUrl != null) {
                    PlainButton(
                        onClick = { open(pageUrl) },
                        modifier = Modifier.fillMaxWidth().height(siteButtonHeight),
                        colors = ghostButtonColors(),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.border),
                        contentPadding = PaddingValues(horizontal = 12.dp),
                    ) {
                        Text(
                            stringResource(R.string.series_open_site),
                            Modifier.weight(1f),
                            textAlign = TextAlign.Center,
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    series.webLinks.forEach { link ->
                        PlainButton(
                            onClick = { open(link.url) },
                            modifier = Modifier.height(linkHeight),
                            colors = ghostButtonColors(MaterialTheme.colorScheme.tertiary),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.borderVariant),
                            contentPadding = PaddingValues(horizontal = 10.dp),
                        ) {
                            Text(link.title, style = MaterialTheme.typography.labelMedium, maxLines = 1)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ReferenceBlock(@StringRes title: Int, content: @Composable () -> Unit) {
    Column(
        Modifier.fillMaxWidth().background(Palette.card, MaterialTheme.shapes.medium).padding(12.dp),
        Arrangement.spacedBy(8.dp),
    ) {
        Text(stringResource(title), style = MaterialTheme.typography.titleSmall)
        content()
    }
}
