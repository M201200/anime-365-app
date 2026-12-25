package io.github.m201200.anime365.tv.series

import android.widget.Toast
import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.ParagraphStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextIndent
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Icon
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import io.github.m201200.anime365.core.api.Link
import io.github.m201200.anime365.core.api.Series
import io.github.m201200.anime365.shared.Palette
import io.github.m201200.anime365.shared.R
import io.github.m201200.anime365.shared.displayTitle
import io.github.m201200.anime365.shared.originalTitle
import io.github.m201200.anime365.shared.otherTitles
import io.github.m201200.anime365.shared.pageUrl
import io.github.m201200.anime365.shared.webLinks
import io.github.m201200.anime365.tv.components.PanelRow
import io.github.m201200.anime365.tv.components.PlainButton
import io.github.m201200.anime365.tv.components.SidePanel
import io.github.m201200.anime365.tv.components.ghostButtonColors

private const val TITLES_LINES = 8
internal val referenceInset = 12.dp
internal val referenceButtonHeight = 36.dp

@Composable
internal fun SeriesReferences(series: Series, modifier: Modifier) {
    val context = LocalContext.current
    val browser = LocalUriHandler.current
    val pageUrl = series.pageUrl
    val webLinks = series.webLinks
    var isLinksPanelOpen by rememberSaveable { mutableStateOf(false) }

    fun open(url: String) {
        try {
            browser.openUri(url)
        } catch (_: IllegalArgumentException) {
            Toast.makeText(context, url, Toast.LENGTH_LONG).show()
        }
    }

    Column(modifier, Arrangement.spacedBy(12.dp)) {
        Column {
            val title = stringResource(R.string.series_all_titles)
            Text(
                title,
                Modifier.padding(start = referenceInset),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.labelMedium,
            )
            ExpandableText(
                title = title,
                text = allTitles(series),
                maxLines = TITLES_LINES,
                style = MaterialTheme.typography.bodySmall,
                color = Palette.outline,
                modifier = Modifier.padding(start = referenceInset - expandableTextInset),
            )
        }
        if (pageUrl != null || webLinks.isNotEmpty()) {
            Column {
                if (pageUrl != null) {
                    LinkButton(R.drawable.external_link, stringResource(R.string.series_open_site)) { open(pageUrl) }
                }
                if (webLinks.isNotEmpty()) {
                    LinkButton(R.drawable.view_list, stringResource(R.string.series_all_links, webLinks.size)) {
                        isLinksPanelOpen = true
                    }
                }
            }
        }
    }
    if (isLinksPanelOpen) LinksPanel(webLinks, onOpen = { open(it.url) }) { isLinksPanelOpen = false }
}

private fun allTitles(series: Series): AnnotatedString = buildAnnotatedString {
    val titles = listOf(series.displayTitle, series.originalTitle) + series.otherTitles
    titles.filter { it.isNotEmpty() }.distinct().forEach {
        withStyle(ParagraphStyle(textIndent = TextIndent(restLine = 8.sp))) { append(it) }
    }
}

@Composable
private fun LinkButton(@DrawableRes icon: Int, text: String, onClick: () -> Unit) {
    PlainButton(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().height(referenceButtonHeight),
        colors = ghostButtonColors(),
        contentPadding = PaddingValues(horizontal = referenceInset),
    ) {
        Icon(painterResource(icon), contentDescription = null, Modifier.size(18.dp))
        Text(text, Modifier.padding(start = 8.dp), style = MaterialTheme.typography.labelLarge, maxLines = 1)
    }
}

@Composable
private fun LinksPanel(links: List<Link>, onOpen: (Link) -> Unit, onClose: () -> Unit) {
    val focus = remember { FocusRequester() }
    SidePanel(stringResource(R.string.series_links), onClose) {
        LazyColumn(
            Modifier.weight(1f),
            contentPadding = PaddingValues(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            itemsIndexed(links) { index, link ->
                PanelRow(
                    text = link.title,
                    onClick = { onOpen(link) },
                    modifier = if (index == 0) Modifier.focusRequester(focus) else Modifier,
                )
            }
        }
        LaunchedEffect(Unit) {
            withFrameNanos {}
            focus.requestFocus()
        }
    }
}
