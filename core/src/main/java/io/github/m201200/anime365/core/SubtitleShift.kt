package io.github.m201200.anime365.core

private const val TIME = """((?:\d+:)?\d+:\d+[.:]\d+)"""
private val assTimes = Regex("""^Dialogue:([^,\r\n]*),\s*$TIME\s*,\s*$TIME\s*,""")
private val vttTimes = Regex("""^$TIME([ \t]+-->[ \t]+)$TIME""")

fun shiftSubtitles(text: String, offsetMs: Long): String =
    text.splitToSequence('\n').joinToString("\n") { shiftedLine(it, offsetMs) }

private fun shiftedLine(line: String, offsetMs: Long): String {
    val shiftedAss = assTimes.replace(line) { match ->
        val (layer, start, end) = match.destructured
        val newEnd = milliseconds(end) + offsetMs
        val kind = if (newEnd > 0) "Dialogue" else "Comment"
        "$kind:$layer,${assTime(milliseconds(start) + offsetMs)},${assTime(newEnd)},"
    }
    return vttTimes.replace(shiftedAss) { match ->
        val (start, arrow, end) = match.destructured
        vttTime(milliseconds(start) + offsetMs) + arrow + vttTime((milliseconds(end) + offsetMs).coerceAtLeast(1))
    }
}

private fun milliseconds(time: String): Long {
    val parts = time.split(':', '.')
    val seconds = parts.dropLast(1).fold(0L) { total, part -> total * 60 + part.toLong() }
    return seconds * 1000 + parts.last().padEnd(3, '0').take(3).toLong()
}

private fun assTime(timeMs: Long): String {
    val time = timeMs.coerceAtLeast(0)
    return "${time / 3_600_000}:${minutesAndSeconds(time)}.${digits(time % 1000 / 10, 2)}"
}

private fun vttTime(timeMs: Long): String {
    val time = timeMs.coerceAtLeast(0)
    return "${digits(time / 3_600_000, 2)}:${minutesAndSeconds(time)}.${digits(time % 1000, 3)}"
}

private fun minutesAndSeconds(time: Long) = "${digits(time / 60_000 % 60, 2)}:${digits(time / 1000 % 60, 2)}"

private fun digits(number: Long, count: Int) = number.toString().padStart(count, '0')
