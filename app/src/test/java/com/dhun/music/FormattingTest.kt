package com.dhun.music

import com.dhun.music.data.local.formatBytes
import com.dhun.music.data.model.formatDuration
import com.dhun.music.data.source.normalizeTitle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FormattingTest {

    @Test
    fun formatsDurations() {
        assertEquals("0:00", formatDuration(0))
        assertEquals("0:59", formatDuration(59_000))
        assertEquals("3:05", formatDuration(185_000))
        assertEquals("1:01:01", formatDuration(3_661_000))
    }

    @Test
    fun formatsByteSizes() {
        assertEquals("0 B", formatBytes(0))
        assertTrue(formatBytes(2048).contains("KB"))
        assertTrue(formatBytes(5L * 1024 * 1024).contains("MB"))
    }

    @Test
    fun normalizesTitlesForCrossSourceMatching() {
        assertEquals("shape of you", normalizeTitle("Shape of You!"))
        assertEquals("shape of you", normalizeTitle("  SHAPE   of   You  "))
        assertEquals("", normalizeTitle("!!!"))
    }
}
