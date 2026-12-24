package io.github.m201200.anime365.core

import org.junit.Assert.assertEquals
import org.junit.Test

class SubtitleShiftTest {
    @Test
    fun assLinesAreShifted() {
        val text = "[Events]\r\n" +
            "Format: Layer, Start, End, Style, Text\r\n" +
            "Dialogue: 0,0:00:59.95,0:01:02.10,Main,{\\k20}At 0:00:01.00, he said\r\n" +
            "Comment: 0,0:00:01.00,0:00:02.00,Main,note\r\n"
        val expected = "[Events]\r\n" +
            "Format: Layer, Start, End, Style, Text\r\n" +
            "Dialogue: 0,0:01:00.05,0:01:02.20,Main,{\\k20}At 0:00:01.00, he said\r\n" +
            "Comment: 0,0:00:01.00,0:00:02.00,Main,note\r\n"
        assertEquals(expected, shiftSubtitles(text, 100))
    }

    @Test
    fun assLinesMovedBeforeTheStartAreHidden() {
        val text = "Dialogue: 0,0:00:00.10,0:00:00.40,Main,a\nDialogue: 0,0:00:00.10,0:00:00.90,Main,b"
        val expected = "Comment: 0,0:00:00.00,0:00:00.00,Main,a\nDialogue: 0,0:00:00.00,0:00:00.40,Main,b"
        assertEquals(expected, shiftSubtitles(text, -500))
    }

    @Test
    fun vttCuesAreShifted() {
        val text = "WEBVTT\n\n00:59.950 --> 01:02.100 line:90%\nText\n\n01:00:00.000 --> 01:00:01.000\nText"
        val expected = "WEBVTT\n\n00:00:59.850 --> 00:01:02.000 line:90%\nText\n\n00:59:59.900 --> 01:00:00.900\nText"
        assertEquals(expected, shiftSubtitles(text, -100))
    }
}
