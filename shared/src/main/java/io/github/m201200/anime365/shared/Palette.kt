package io.github.m201200.anime365.shared

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString

object Palette {
    val brand = Color(0xFF2E7D32)
    val accent = Color(0xFF66BB6A)
    val onAccent = Color(0xFF06210A)
    val link = Color(0xFF4FC3F7)
    val onLink = Color(0xFF00293A)
    val linkContainer = Color(0xFF0B4A63)
    val background = Color(0xFF0C0F0D)
    val bar = Color(0xFF0C2012)
    val card = Color(0xFF161A17)
    val raised = Color(0xFF212622)
    val highest = Color(0xFF2C322D)
    val focused = Color(0xFF3F4A41)
    val text = Color(0xFFE4E8E4)
    val secondaryText = Color(0xFFA5AEA6)
    val outline = Color(0xFF7D877F)
    val dimOutline = Color(0xFF3A423C)
    val star = Color(0xFFC6D93B)
}

fun withColoredStars(text: String): AnnotatedString = buildAnnotatedString {
    append(text)
    text.forEachIndexed { index, symbol ->
        if (symbol == '★') addStyle(SpanStyle(color = Palette.star), index, index + 1)
    }
}
