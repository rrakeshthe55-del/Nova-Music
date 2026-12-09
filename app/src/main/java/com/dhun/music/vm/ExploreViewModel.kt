package com.dhun.music.vm

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dhun.music.data.model.Track
import com.dhun.music.data.source.SourceManager
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ExploreUiState(
    val loadingMood: String? = null,
    val message: String? = null
)

@HiltViewModel
class ExploreViewModel @Inject constructor(
    private val sources: SourceManager
) : ViewModel() {

    private val _state = MutableStateFlow(ExploreUiState())
    val state: StateFlow<ExploreUiState> = _state.asStateFlow()

    fun loadMood(label: String, query: String, onReady: (List<Track>) -> Unit) {
        viewModelScope.launch {
            _state.value = ExploreUiState(loadingMood = label)
            val tracks = runCatching { sources.moodTracks(query, 40) }.getOrDefault(emptyList())
            _state.value = ExploreUiState(
                loadingMood = null,
                message = if (tracks.isEmpty()) {
                    "\"$label\" ke liye koi track nahi mila. Sources enable karein (Settings → Music sources)."
                } else null
            )
            if (tracks.isNotEmpty()) onReady(tracks)
        }
    }

    fun clearMessage() {
        _state.value = _state.value.copy(message = null)
    }
}
