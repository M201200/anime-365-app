package io.github.m201200.anime365.components

import androidx.compose.foundation.layout.size
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import io.github.m201200.anime365.shared.R

@Composable
fun ExternalLinkIcon() {
    Icon(painterResource(R.drawable.external_link), contentDescription = null, Modifier.size(ButtonDefaults.IconSize))
}
