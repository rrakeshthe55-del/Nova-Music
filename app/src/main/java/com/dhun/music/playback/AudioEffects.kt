package com.dhun.music.playback

import android.content.Context
import android.media.audiofx.BassBoost
import android.media.audiofx.Equalizer
import android.media.audiofx.LoudnessEnhancer
import android.media.audiofx.Virtualizer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlin.math.abs
import kotlin.math.ln
import kotlin.math.pow

/**
 * Thin wrapper over Android's audio effects. Everything is attached to the
 * ExoPlayer audio session, so it changes what you actually hear (no fake UI).
 * Devices that refuse an effect simply report null.
 */
class EqualizerEngine(context: Context, audioSessionId: Int) {

    private val equalizer: Equalizer? = runCatching { Equalizer(0, audioSessionId) }.getOrNull()
    private val bassBoost: BassBoost? = runCatching { BassBoost(0, audioSessionId) }.getOrNull()
    private val virtualizer: Virtualizer? = runCatching { Virtualizer(0, audioSessionId) }.getOrNull()
    private val loudness: LoudnessEnhancer? = runCatching { LoudnessEnhancer(audioSessionId) }.getOrNull()

    val available: Boolean get() = equalizer != null

    val bandCount: Int get() = equalizer?.numberOfBands?.toInt() ?: 0

    val levelRange: IntRange
        get() {
            val range = runCatching { equalizer?.bandLevelRange }.getOrNull() ?: return -1500..1500
            if (range.size < 2) return -1500..1500
            return range[0].toInt()..range[1].toInt()
        }

    fun centerFrequencyHz(band: Int): Int =
        (runCatching { equalizer?.getCenterFreq(band.toShort()) }.getOrNull() ?: 0) / 1000

    fun bandLevel(band: Int): Int =
        runCatching { equalizer?.getBandLevel(band.toShort())?.toInt() }.getOrNull() ?: 0

    fun setBandLevel(band: Int, levelMillibels: Int) {
        val clamped = levelMillibels.coerceIn(levelRange.first, levelRange.last)
        runCatching { equalizer?.setBandLevel(band.toShort(), clamped.toShort()) }
    }

    fun applyPreset(preset: EqPreset) {
        val eq = equalizer ?: return
        for (band in 0 until bandCount) {
            val hz = centerFrequencyHz(band).coerceAtLeast(60)
            val gainDb = preset.gainDb(hz)
            setBandLevel(band, (gainDb * 100).toInt())
        }
        runCatching { eq.enabled = true }
    }

    fun setEnabled(enabled: Boolean) {
        runCatching { equalizer?.enabled = enabled }
        runCatching { if (enabled) bassBoost?.enabled = true else bassBoost?.enabled = false }
        runCatching { if (enabled) virtualizer?.enabled = true else virtualizer?.enabled = false }
    }

    fun isEnabled(): Boolean = runCatching { equalizer?.enabled ?: false }.getOrDefault(false)

    fun bassBoostStrength(): Int =
        runCatching { bassBoost?.roundedStrength?.toInt() }.getOrNull() ?: 0

    fun setBassBoost(strength: Int) {
        runCatching {
            bassBoost?.setStrength(strength.coerceIn(0, 1000).toShort())
            bassBoost?.enabled = strength > 0
        }
    }

    fun virtualizerStrength(): Int =
        runCatching { virtualizer?.roundedStrength?.toInt() }.getOrNull() ?: 0

    fun setVirtualizer(strength: Int) {
        runCatching {
            virtualizer?.setStrength(strength.coerceIn(0, 1000).toShort())
            virtualizer?.enabled = strength > 0
        }
    }

    fun loudnessGainMb(): Int =
        runCatching { loudness?.targetGain?.toInt() }.getOrNull() ?: 0

    fun setLoudnessGain(gainMb: Int) {
        runCatching {
            val clamped = gainMb.coerceIn(0, 1500)
            loudness?.setTargetGain(clamped)
            loudness?.enabled = clamped > 0
        }
    }

    fun release() {
        runCatching { equalizer?.release() }
        runCatching { bassBoost?.release() }
        runCatching { virtualizer?.release() }
        runCatching { loudness?.release() }
    }
}

/** Presets are computed from a frequency response curve, so they work on 5-band and 10-band devices. */
enum class EqPreset(val label: String) {
    FLAT("Flat"),
    ROCK("Rock"),
    POP("Pop"),
    CLASSICAL("Classical"),
    JAZZ("Jazz"),
    HIPHOP("Hip-Hop"),
    ELECTRONIC("Electronic"),
    VOCAL("Vocal"),
    ACOUSTIC("Acoustic");

    fun gainDb(hz: Int): Float {
        val f = hz.coerceAtLeast(40).toFloat()
        val bass = bell(f, 90f, 1.1f)
        val lowMid = bell(f, 300f, 0.9f)
        val mid = bell(f, 1200f, 1.0f)
        val highMid = bell(f, 3500f, 1.1f)
        val treble = bell(f, 9000f, 1.2f)
        return when (this) {
            FLAT -> 0f
            ROCK -> 5.5f * bass - 1.5f * mid + 4.5f * treble + 2f * highMid
            POP -> -1.5f * bass + 3.5f * mid + 3f * highMid - 1f * treble
            CLASSICAL -> 3f * bass + 1.5f * lowMid - 1f * highMid + 2.5f * treble
            JAZZ -> 3f * bass + 2f * lowMid - 1f * mid + 2.5f * treble
            HIPHOP -> 6.5f * bass + 2.5f * lowMid - 2f * mid + 1.5f * treble
            ELECTRONIC -> 4.5f * bass - 1f * lowMid + 2f * mid + 3.5f * treble
            VOCAL -> -2.5f * bass + 2.5f * mid + 4.5f * highMid - 1.5f * treble
            ACOUSTIC -> 2f * bass + 3f * lowMid + 1.5f * mid + 1f * treble
        }.coerceIn(-8f, 8f)
    }

    private fun bell(hz: Float, center: Float, width: Float): Float {
        val octaves = ln(hz / center) / ln(2f)
        return (1f / (1f + (octaves / width).pow(2f))).coerceIn(0f, 1f)
    }
}

/**
 * The equalizer lives in the playback process; the UI reaches it through this holder.
 * [revision] changes whenever a new audio session is attached so Compose can refresh.
 */
object AudioEffectsHolder {

    private var engine: EqualizerEngine? = null
    private var sessionId: Int = 0

    val revision = MutableStateFlow(0)

    fun attach(context: Context, audioSessionId: Int) {
        if (audioSessionId <= 0) return
        if (engine != null && sessionId == audioSessionId) return
        engine?.release()
        sessionId = audioSessionId
        engine = EqualizerEngine(context.applicationContext, audioSessionId)
        revision.value = revision.value + 1
    }

    fun loudnessGainMb(): Int =
        runCatching { loudness?.targetGain?.toInt() }.getOrNull() ?: 0

    fun setLoudnessGain(gainMb: Int) {
        runCatching {
            val clamped = gainMb.coerceIn(0, 1500)
            loudness?.setTargetGain(clamped)
            loudness?.enabled = clamped > 0
        }
    }

    fun release() {
        engine?.release()
        engine = null
        sessionId = 0
        revision.value = revision.value + 1
    }

    fun current(): EqualizerEngine? = engine
}

/** Real audio format of the playing track, straight from Media3. */
data class AudioInfo(
    val codec: String,
    val sampleRateHz: Int,
    val channels: Int,
    val bitrateKbps: Int,
    val bitsPerSample: Int,
    val lossless: Boolean
) {
    val sampleRateLabel: String
        get() = if (sampleRateHz > 0) "${"%.1f".format(sampleRateHz / 1000f)} kHz" else "—"

    val bitrateLabel: String
        get() = if (bitrateKbps > 0) "$bitrateKbps kbps" else "—"

    val channelLabel: String
        get() = when (channels) {
            1 -> "Mono"
            2 -> "Stereo"
            else -> if (channels > 2) "$channels ch" else "—"
        }
}
