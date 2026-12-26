package io.github.m201200.anime365.core

import kotlin.math.roundToInt

private const val STYLE = "Style:"
private const val DIALOGUE = "Dialogue:"
private const val FORMAT = "Format:"
private const val HEIGHT = "PlayResY:"
private const val ALIGNMENT = "Alignment"
private const val MARGIN = "MarginV"
private const val DEFAULT_HEIGHT = 288
private const val STYLE_FIELD = 3
private const val MARGIN_FIELD = 7
private val fixedPlace = Regex("""\\(?:pos\(|move\(|org\(|i?clip\(|p[1-9])""")
private val alignmentTag = Regex("""\\an?(\d+)""")
private val bottomAlignments = 1..3

private class Placement(val alignment: Int, val margin: Int)

fun liftSubtitles(text: String, share: Float): String {
    val lines = text.split('\n')
    val styles = placements(lines)
    val margins = lines.map { bottomMargin(it, styles) }
    val lowest = margins.filterNotNull().minOrNull() ?: return text
    val height = lines.firstOrNull { it.startsWith(HEIGHT) }?.removePrefix(HEIGHT)?.trim()?.toIntOrNull()
    val lift = ((height ?: DEFAULT_HEIGHT) * share).roundToInt() - lowest
    if (lift <= 0) return text

    return lines.mapIndexed { index, line ->
        val margin = margins[index] ?: return@mapIndexed line
        val fields = line.split(',', limit = MARGIN_FIELD + 2).toMutableList()
        fields[MARGIN_FIELD] = (margin + lift).toString()
        fields.joinToString(",")
    }.joinToString("\n")
}

private fun placements(lines: List<String>): Map<String, Placement> {
    val format = lines.firstOrNull { it.startsWith(FORMAT) && ALIGNMENT in it } ?: return emptyMap()
    val names = format.removePrefix(FORMAT).split(',').map { it.trim() }
    return lines.filter { it.startsWith(STYLE) }.associate { line ->
        val fields = line.removePrefix(STYLE).split(',').map { it.trim() }
        val alignment = fields.getOrNull(names.indexOf(ALIGNMENT))?.toIntOrNull() ?: 0
        val margin = fields.getOrNull(names.indexOf(MARGIN))?.toIntOrNull() ?: 0
        fields.first() to Placement(alignment, margin)
    }
}

private fun bottomMargin(line: String, styles: Map<String, Placement>): Int? {
    if (!line.startsWith(DIALOGUE) || fixedPlace.containsMatchIn(line)) return null
    val fields = line.split(',', limit = MARGIN_FIELD + 2)
    if (fields.size < MARGIN_FIELD + 2) return null
    val style = styles[fields[STYLE_FIELD].trim().removePrefix("*")] ?: return null
    val alignment = alignmentTag.find(line)?.groupValues?.get(1)?.toIntOrNull() ?: style.alignment
    if (alignment !in bottomAlignments) return null
    return fields[MARGIN_FIELD].trim().toIntOrNull()?.takeIf { it > 0 } ?: style.margin
}
