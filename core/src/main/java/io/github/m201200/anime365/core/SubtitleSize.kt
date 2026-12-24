package io.github.m201200.anime365.core

import kotlin.math.roundToInt

private const val STYLE = "Style:"
private const val DIALOGUE = "Dialogue:"
private const val FORMAT = "Format:"
private const val FONT_SIZE = "Fontsize"
private const val STYLE_FIELD = 3
private val positionOrDrawing = Regex("""\\(?:pos\(|move\(|p[1-9])""")
private val sizeTag = Regex("""\\fs(\d+(?:\.\d+)?)""")

fun resizeSubtitles(text: String, percent: Int): String {
    val lines = text.split('\n')
    val format = lines.firstOrNull { it.startsWith(FORMAT) && FONT_SIZE in it } ?: return text
    val sizeField = format.removePrefix(FORMAT).split(',').indexOfFirst { it.trim() == FONT_SIZE }
    val speechStyles = lines.filter { it.startsWith(DIALOGUE) }
        .groupBy(::dialogueStyle) { positionOrDrawing.containsMatchIn(it) }
        .filterValues { positioned -> positioned.count { it } * 2 < positioned.size }
        .keys

    return lines.joinToString("\n") { line ->
        when {
            line.startsWith(STYLE) -> {
                val fields = line.removePrefix(STYLE).split(',').toMutableList()
                val size = fields.getOrNull(sizeField)?.trim()?.toDoubleOrNull()
                if (size == null || fields.first().trim() !in speechStyles) {
                    line
                } else {
                    fields[sizeField] = scaled(size, percent)
                    STYLE + fields.joinToString(",")
                }
            }

            line.startsWith(DIALOGUE) && dialogueStyle(line) in speechStyles ->
                sizeTag.replace(line) { "\\fs" + scaled(it.groupValues[1].toDouble(), percent) }

            else -> line
        }
    }
}

private fun dialogueStyle(line: String): String =
    line.split(',', limit = STYLE_FIELD + 2).getOrNull(STYLE_FIELD).orEmpty().trim().removePrefix("*")

private fun scaled(size: Double, percent: Int): String = ((size * percent / 10).roundToInt() / 10.0).toString()
