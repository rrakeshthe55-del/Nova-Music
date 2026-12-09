package com.dhun.music

import com.dhun.music.data.local.AudioQuality
import org.junit.Assert.assertEquals
import org.junit.Test

class AudioQualityTest {

    @Test
    fun mapsStoredIds() {
        assertEquals(AudioQuality.LOW, AudioQuality.from("low"))
        assertEquals(AudioQuality.NORMAL, AudioQuality.from("normal"))
        assertEquals(AudioQuality.HIGH, AudioQuality.from("high"))
    }

    @Test
    fun fallsBackToBalancedForUnknownValues() {
        assertEquals(AudioQuality.NORMAL, AudioQuality.from(null))
        assertEquals(AudioQuality.NORMAL, AudioQuality.from("ultra"))
    }

    @Test
    fun eachQualityMapsToProviderFormats() {
        assertEquals("mp31", AudioQuality.LOW.jamendoFormat)
        assertEquals("mp32", AudioQuality.NORMAL.jamendoFormat)
        assertEquals("flac", AudioQuality.HIGH.jamendoFormat)
        assertEquals(96, AudioQuality.LOW.subsonicMaxKbps)
    }
}
