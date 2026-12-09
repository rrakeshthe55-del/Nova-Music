package com.dhun.music.vm

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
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
    private val repository: LyricsRepository
) : ViewModel() {

    private val _state = MutableStateFlow<Lyrics?>(null)
    val state: StateFlow<Lyrics?> = _state.asStateFlow()

    private var loadedFor: String? = null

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
