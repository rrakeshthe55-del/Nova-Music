package com.dhun.music.vm

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dhun.music.data.model.Track
import com.dhun.music.data.source.AudiusPlaylistCard
import com.dhun.music.data.source.SourceManager
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ExploreUiState(
    val loadingMood: String? = null,
    val message: String? = null,
    val trending: List<Track> = emptyList(),
    val playlists: List<AudiusPlaylistCard> = emptyList(),
    val loadingCatalogue: Boolean = true
)

@HiltViewModel
class ExploreViewModel @Inject constructor(
    private val sources: SourceManager
) : ViewModel() {

    private val _state = MutableStateFlow(ExploreUiState())
    val state: StateFlow<ExploreUiState> = _state.asStateFlow()

    init {
        loadCatalogue()
    }

    fun loadCatalogue() {
        viewModelScope.launch {
            _state.value = _state.value.copy(loadingCatalogue = true)
            val trending = runCatching { sources.audiusTrending(20) }.getOrDefault(emptyList())
            val playlists = runCatching { sources.audiusPlaylists(12) }.getOrDefault(emptyList())
            _state.value = _state.value.copy(
                trending = trending,
                playlists = playlists,
                loadingCatalogue = false
            )
        }
    }

    fun loadMood(label: String, query: String, onReady: (List<Track>) -> Unit) {
        viewModelScope.launch {
            _state.value = _state.value.copy(loadingMood = label, message = null)
            val tracks = runCatching { sources.moodTracks(query, 40) }.getOrDefault(emptyList())
            _state.value = _state.value.copy(
                loadingMood = null,
                message = if (tracks.isEmpty()) {
                    "\"$label\" ke liye koi track nahi mila. Sources enable karein (Settings → Music sources)."
                } else null
            )
            if (tracks.isNotEmpty()) onReady(tracks)
        }
    }

    fun playPlaylist(playlistId: String, onReady: (List<Track>) -> Unit) {
        viewModelScope.launch {
            _state.value = _state.value.copy(loadingMood = "Playlist")
            val tracks = runCatching { sources.audiusPlaylistTracks(playlistId) }
                .getOrDefault(emptyList())
            _state.value = _state.value.copy(
                loadingMood = null,
                message = if (tracks.isEmpty()) "Is playlist ke tracks nahi mile." else null
            )
            if (tracks.isNotEmpty()) onReady(tracks)
        }
    }

    fun clearMessage() {
        _state.value = _state.value.copy(message = null)
    }
}
