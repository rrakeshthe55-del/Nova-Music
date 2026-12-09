package com.dhun.music

import com.dhun.music.playback.EqPreset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class EqPresetTest {

    @Test
    fun flatPresetIsSilentAtEveryFrequency() {
        listOf(60, 230, 910, 3600, 14000).forEach { hz ->
            assertEquals(0f, EqPreset.FLAT.gainDb(hz), 0.0001f)
        }
    }

    @Test
    fun everyPresetStaysInsideSafeGainRange() {
        EqPreset.entries.forEach { preset ->
            listOf(40, 100, 500, 1000, 4000, 12000).forEach { hz ->
                val gain = preset.gainDb(hz)
                assertTrue("${preset.name} at $hz Hz was $gain", gain in -8f..8f)
            }
        }
    }

    @Test
    fun bassHeavyPresetsBoostLowEndMoreThanTreble() {
        assertTrue(EqPreset.HIPHOP.gainDb(70) > EqPreset.HIPHOP.gainDb(10000))
        assertTrue(EqPreset.ROCK.gainDb(70) > 2f)
    }
}
