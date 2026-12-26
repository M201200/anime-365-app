package io.github.m201200.anime365.shared

import android.text.format.DateFormat
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.delay

private const val MINUTE_MS = 60_000L

@Composable
fun clockText(): String {
    val context = LocalContext.current
    val format = remember(context) { DateFormat.getTimeFormat(context) }
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay((MINUTE_MS - System.currentTimeMillis() % MINUTE_MS).milliseconds)
            now = System.currentTimeMillis()
        }
    }
    return format.format(now)
}
