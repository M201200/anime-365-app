package io.github.m201200.anime365.core

import org.junit.Assert.assertEquals
import org.junit.Test

class SubtitleLiftTest {
    private val header = "[Script Info]\r\n" +
        "PlayResY: 1000\r\n" +
        "[V4+ Styles]\r\n" +
        "Format: Name, Fontname, Alignment, MarginL, MarginR, MarginV, Encoding\r\n" +
        "Style: Main,Arial,2,10,10,40,1\r\n" +
        "Style: Thought,Arial,2,10,10,70,1\r\n" +
        "Style: Top,Arial,8,10,10,40,1\r\n" +
        "[Events]\r\n" +
        "Format: Layer, Start, End, Style, Name, MarginL, MarginR, MarginV, Effect, Text\r\n"

    private fun line(style: String, margin: String, text: String) =
        "Dialogue: 0,0:00:01.00,0:00:02.00,$style,,0,0,$margin,,$text\r\n"

    @Test
    fun bottomLinesKeepTheirDistances() {
        val text = header + line("Main", "0000", "One, two") + line("Thought", "0", "a") + line("Main", "55", "b")
        val expected = header + line("Main", "200", "One, two") + line("Thought", "230", "a") + line("Main", "215", "b")
        assertEquals(expected, liftSubtitles(text, 0.2f))
    }

    @Test
    fun placedAndTopLinesStay() {
        val still = line("Main", "0", "{\\pos(1,2)}sign") +
            line("Main", "0", "{\\clip(0,0,5,5)}sign") +
            line("Main", "0", "{\\p1}m 0 0 l 5 5") +
            line("Main", "0", "{\\an8}note") +
            line("Top", "0", "note")
        val text = header + still + line("Top", "0", "{\\an2}a") + line("Main", "0", "{\\alpha&H80&}b")
        val expected = header + still + line("Top", "200", "{\\an2}a") + line("Main", "200", "{\\alpha&H80&}b")
        assertEquals(expected, liftSubtitles(text, 0.2f))
    }

    @Test
    fun highEnoughLinesStay() {
        val text = header + line("Main", "250", "a")
        assertEquals(text, liftSubtitles(text, 0.2f))
    }

    @Test
    fun plainSubtitlesAreNotChanged() {
        val text = "WEBVTT\n\n00:01.000 --> 00:02.000\nText"
        assertEquals(text, liftSubtitles(text, 0.2f))
    }
}
