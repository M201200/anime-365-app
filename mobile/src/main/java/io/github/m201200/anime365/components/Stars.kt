package io.github.m201200.anime365.components

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import io.github.m201200.anime365.starColor

internal fun withColoredStars(text: String): AnnotatedString = buildAnnotatedString {
    append(text)
    text.forEachIndexed { index, symbol ->
        if (symbol == '★') addStyle(SpanStyle(color = starColor), index, index + 1)
    }
}
