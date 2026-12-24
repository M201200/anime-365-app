package io.github.m201200.anime365.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.dp

private val railMinWidth = 600.dp
private val twoPanesMinWidth = 840.dp
private val tabletMinHeight = 480.dp

@Composable
internal fun hasSideRail(): Boolean = LocalWindowInfo.current.containerDpSize.width >= railMinWidth

@Composable
internal fun isTabletSize(): Boolean =
    hasSideRail() && LocalWindowInfo.current.containerDpSize.height >= tabletMinHeight

@Composable
internal fun hasTwoPanes(): Boolean =
    isTabletSize() && LocalWindowInfo.current.containerDpSize.width >= twoPanesMinWidth
