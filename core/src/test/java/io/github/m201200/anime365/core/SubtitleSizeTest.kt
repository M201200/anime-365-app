package io.github.m201200.anime365.core

import org.junit.Assert.assertEquals
import org.junit.Test

class SubtitleSizeTest {
    @Test
    fun onlySpeechIsResized() {
        val text = "[V4+ Styles]\r\n" +
            "Format: Name, Fontname, Fontsize, Bold\r\n" +
            "Style: Речь,Arial,48,0\r\n" +
            "Style: Sign,Arial,30,0\r\n" +
            "[Events]\r\n" +
            "Format: Layer, Start, End, Style, Name, Text\r\n" +
            "Dialogue: 0,0:00:01.00,0:00:02.00,Речь,,Хорошо, {\\fs20\\fscx90}да\r\n" +
            "Dialogue: 0,0:00:01.00,0:00:02.00,Речь,,Ещё\r\n" +
            "Dialogue: 0,0:00:01.00,0:00:02.00,Sign,,{\\pos(1,2)\\fs20}Вывеска\r\n"
        val expected = text
            .replace("Arial,48", "Arial,57.6")
            .replace("{\\fs20\\fscx90}", "{\\fs24.0\\fscx90}")
        assertEquals(expected, resizeSubtitles(text, 120))
    }

    @Test
    fun plainSubtitlesAreNotChanged() {
        val text = "WEBVTT\n\n00:01.000 --> 00:02.000\nText"
        assertEquals(text, resizeSubtitles(text, 150))
    }
}
