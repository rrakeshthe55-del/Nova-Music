package com.dhun.music.vm

import androidx.lifecycle.ViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import androidx.lifecycle.viewModelScope
import com.dhun.music.playback.AudioEffectsHolder
import com.dhun.music.playback.AudioInfo
import com.dhun.music.playback.EqPreset
import com.dhun.music.playback.PlayerConnection
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class EqBand(val index: Int, val frequencyHz: Int, val levelMb: Int)

data class EqUiState(
    val available: Boolean = false,
    val enabled: Boolean = false,
    val bands: List<EqBand> = emptyList(),
    val preset: EqPreset = EqPreset.FLAT,
    val bassBoost: Int = 0,
    val loudness: Int = 0,
    val virtualizer: Int = 0,
    val rangeMb: IntRange = -1500..1500,
    val audioInfo: AudioInfo? = null
)

@HiltViewModel
class EqualizerViewModel @Inject constructor(player: PlayerConnection) : ViewModel() {

    private val _state = MutableStateFlow(EqUiState())
    val state: StateFlow<EqUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            AudioEffectsHolder.revision.collect { refresh() }
        }
        viewModelScope.launch {
            player.audioInfo.collect { info ->
                _state.value = _state.value.copy(audioInfo = info)
            }
        }
    }

    fun refresh() {
        val engine = AudioEffectsHolder.current()
        if (engine == null || !engine.available) {
            _state.value = _state.value.copy(available = false)
            return
        }
        val bands = (0 until engine.bandCount).map { index ->
            EqBand(index = index, frequencyHz = engine.centerFrequencyHz(index), levelMb = engine.bandLevel(index))
        }
        _state.value = _state.value.copy(
            available = true,
            enabled = engine.isEnabled(),
            bands = bands,
            bassBoost = engine.bassBoostStrength(),
            loudness = engine.loudnessGainMb(),
            virtualizer = engine.virtualizerStrength(),
            rangeMb = engine.levelRange
        )
    }

    fun setBandLevel(band: Int, levelMb: Int) {
        AudioEffectsHolder.current()?.setBandLevel(band, levelMb)
        _state.value = _state.value.copy(
            bands = _state.value.bands.map { if (it.index == band) it.copy(levelMb = levelMb) else it }
        )
    }

    fun setPreset(preset: EqPreset) {
        AudioEffectsHolder.current()?.applyPreset(preset)
        _state.value = _state.value.copy(preset = preset)
        refresh()
    }

    fun setEnabled(enabled: Boolean) {
        AudioEffectsHolder.current()?.setEnabled(enabled)
        _state.value = _state.value.copy(enabled = enabled)
    }

    fun setBassBoost(strength: Int) {
        AudioEffectsHolder.current()?.setBassBoost(strength)
        _state.value = _state.value.copy(bassBoost = strength)
    }

    fun setLoudness(gainMb: Int) {
        AudioEffectsHolder.current()?.setLoudnessGain(gainMb)
        _state.value = _state.value.copy(loudness = gainMb)
    }

    fun setVirtualizer(strength: Int) {
        AudioEffectsHolder.current()?.setVirtualizer(strength)
        _state.value = _state.value.copy(virtualizer = strength)
    }
}
