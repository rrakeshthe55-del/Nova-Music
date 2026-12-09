package com.dhun.music.vm

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dhun.music.data.local.SettingsStore
import com.dhun.music.data.lyrics.LyricsTranslator
import com.dhun.music.data.model.Lyrics
import com.dhun.music.data.model.Track
import com.dhun.music.data.remote.LyricsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class LyricsViewModel @Inject constructor(
    private val repository: LyricsRepository,
    private val translator: LyricsTranslator,
    private val settings: SettingsStore
) : ViewModel() {

    private val _state = MutableStateFlow<Lyrics?>(null)
    val state: StateFlow<Lyrics?> = _state.asStateFlow()

    private val _translation = MutableStateFlow<Map<Int, String>>(emptyMap())
    val translation: StateFlow<Map<Int, String>> = _translation.asStateFlow()

    private val _translationStatus = MutableStateFlow<String?>(null)
    val translationStatus: StateFlow<String?> = _translationStatus.asStateFlow()

    private val _target = MutableStateFlow("hi")
    val target: StateFlow<String> = _target.asStateFlow()

    private var loadedFor: String? = null

    init {
        viewModelScope.launch {
            settings.translationTarget.collect { language -> _target.value = language }
        }
    }

    fun setTarget(language: String) {
        viewModelScope.launch { settings.setTranslationTarget(language) }
    }

    fun clearTranslation() {
        _translation.value = emptyMap()
        _translationStatus.value = null
    }

    fun translate() {
        val current = _state.value as? Lyrics.Synced ?: run {
            _translationStatus.value = "Is track ke synced lyrics nahi hain."
            return
        }
        viewModelScope.launch {
            _translationStatus.value = "Translate ho raha hai…"
            val lines = current.lines.map { it.text }
            translator.translate(lines, _target.value)
                .onSuccess { translated ->
                    _translation.value = translated.mapIndexed { index, text -> index to text }.toMap()
                    _translationStatus.value = null
                }
                .onFailure { error ->
                    _translationStatus.value = error.message ?: "Translation fail ho gaya."
                }
        }
    }

    fun load(track: Track?) {
        val id = track?.id
        if (id == loadedFor) return
        loadedFor = id
        _state.value = null
        if (track == null) return
        viewModelScope.launch {
            _state.value = repository.fetch(track)
        }
    }
}
