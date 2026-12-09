package com.dhun.music

import com.dhun.music.data.remote.parseLrc
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LyricsParserTest {

    @Test
    fun parsesPlainLrcLines() {
        val lines = parseLrc("[00:12.34]Hello\n[00:15.00]World")
        assertEquals(2, lines.size)
        assertEquals(12340L, lines[0].timeMs)
        assertEquals("Hello", lines[0].text)
        assertTrue(lines[0].words.isEmpty())
    }

    @Test
    fun parsesEnhancedLrcWordTimings() {
        val lines = parseLrc("[00:10.00]<00:10.00>Hel<00:10.50>lo <00:11.00>world")
        assertEquals(1, lines.size)
        val line = lines.first()
        assertEquals("Hello world", line.text)
        assertEquals(3, line.words.size)
        assertEquals(10000L, line.words[0].timeMs)
        assertEquals(10500L, line.words[1].timeMs)
        assertEquals(11000L, line.words[2].timeMs)
        assertEquals("Hel", line.words[0].text)
    }

    @Test
    fun skipsEmptyLinesAndSortsByTime() {
        val lines = parseLrc("[00:20.00]Second\n[00:05.00]First\n[00:07.00]")
        assertEquals(listOf("First", "Second"), lines.map { it.text })
    }

    @Test
    fun ignoresLinesWithoutTimestamps() {
        assertTrue(parseLrc("just some text\n[bad] line").isEmpty())
    }
}
