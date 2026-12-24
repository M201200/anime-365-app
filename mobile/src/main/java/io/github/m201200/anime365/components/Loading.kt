package io.github.m201200.anime365.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.github.m201200.anime365.shared.R
import io.github.m201200.anime365.shared.errorText
import io.github.m201200.anime365.shared.loading.LoadState
import io.github.m201200.anime365.shared.loading.Pager

@Composable
fun LoadingBox(modifier: Modifier = Modifier) {
    Box(modifier.padding(24.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
}

@Composable
fun MessageBox(text: String, modifier: Modifier = Modifier, onRetry: (() -> Unit)? = null) {
    Column(
        modifier.padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(text, textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurfaceVariant)
        if (onRetry != null) OutlinedButton(onRetry) { Text(stringResource(R.string.retry)) }
    }
}

@Composable
fun <T> Loaded(
    state: LoadState<T>,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
    loading: @Composable () -> Unit = { LoadingBox(modifier) },
    content: @Composable (T) -> Unit,
) {
    when (state) {
        LoadState.Loading -> loading()
        is LoadState.Failed -> MessageBox(stringResource(errorText(state.error)), modifier, onRetry)
        is LoadState.Ready -> content(state.value)
    }
}

@Composable
fun PagerStatus(pager: Pager<*>, isEmpty: Boolean, emptyText: String) {
    val modifier = Modifier.fillMaxWidth()
    val error = pager.error
    when {
        pager.isLoading -> Unit
        error != null -> MessageBox(stringResource(errorText(error)), modifier, pager::retry)
        isEmpty -> MessageBox(emptyText, modifier)
    }
}
