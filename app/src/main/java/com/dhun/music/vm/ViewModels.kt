package com.dhun.music.vm

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dhun.music.data.local.DownloadEntry
import com.dhun.music.data.local.DownloadRepository
import com.dhun.music.data.local.LibraryRepository
import com.dhun.music.data.local.SettingsStore
import com.dhun.music.data.model.HomeRow
import com.dhun.music.data.model.LibraryState
import com.dhun.music.data.model.Track
import com.dhun.music.data.repo.MusicRepository
import com.dhun.music.playback.PlayerConnection
import com.dhun.music.playback.PlayerUiState
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class HomeUiState(
    val loading: Boolean = true,
    val rows: List<HomeRow> = emptyList(),
    val error: String? = null,
    val needsClientId: Boolean = false
)

class HomeViewModel(private val music: MusicRepository) : ViewModel() {

    private val _state = MutableStateFlow(HomeUiState())
    val state: StateFlow<HomeUiState> = _state.asStateFlow()

    init {
        load()
    }

    fun load() {
        viewModelScope.launch {
            _state.value = _state.value.copy(loading = true, error = null, needsClientId = false)
            val hasClientId = music.clientId().isNotBlank()
            runCatching { music.home() }
                .onSuccess { rows ->
                    _state.value = HomeUiState(loading = false, rows = rows)
                }
                .onFailure { error ->
                    _state.value = HomeUiState(
                        loading = false,
                        error = error.message ?: "Tracks load nahi ho paaye.",
                        needsClientId = !hasClientId
                    )
                }
        }
    }
}

data class SearchUiState(
    val query: String = "",
    val loading: Boolean = false,
    val results: List<Track> = emptyList(),
    val recent: List<String> = emptyList(),
    val error: String? = null
)

class SearchViewModel(
    private val music: MusicRepository,
    private val settings: SettingsStore
) : ViewModel() {

    private val _state = MutableStateFlow(SearchUiState())
    val state: StateFlow<SearchUiState> = _state.asStateFlow()
    private var searchJob: Job? = null

    init {
        viewModelScope.launch {
            settings.recentSearches.collect { recent ->
                _state.value = _state.value.copy(recent = recent)
            }
        }
    }

    fun onQueryChange(query: String) {
        _state.value = _state.value.copy(query = query)
        searchJob?.cancel()
        if (query.isBlank()) {
            _state.value = _state.value.copy(results = emptyList(), loading = false, error = null)
            return
        }
        searchJob = viewModelScope.launch {
            delay(400L)
            _state.value = _state.value.copy(loading = true, error = null)
            runCatching { music.search(query) }
                .onSuccess { results ->
                    _state.value = _state.value.copy(loading = false, results = results)
                    if (results.isNotEmpty()) settings.addRecentSearch(query)
                }
                .onFailure { error ->
                    _state.value = _state.value.copy(
                        loading = false,
                        results = emptyList(),
                        error = error.message ?: "Search fail ho gaya."
                    )
                }
        }
    }

    fun searchNow(query: String) {
        onQueryChange(query)
    }

    fun clearRecent() {
        viewModelScope.launch { settings.clearRecentSearches() }
    }
}

class LibraryViewModel(private val library: LibraryRepository) : ViewModel() {

    val state: StateFlow<LibraryState> = library.state

    fun toggleLike(track: Track) = library.toggleLike(track)

    fun isLiked(trackId: String): Boolean = library.isLiked(trackId)

    fun createPlaylist(name: String): String = library.createPlaylist(name)

    fun addToPlaylist(playlistId: String, track: Track) = library.addToPlaylist(playlistId, track)

    fun removeFromPlaylist(playlistId: String, trackId: String) =
        library.removeFromPlaylist(playlistId, trackId)

    fun renamePlaylist(playlistId: String, name: String) = library.renamePlaylist(playlistId, name)

    fun deletePlaylist(playlistId: String) = library.deletePlaylist(playlistId)

    fun playlist(playlistId: String) = library.state.value.playlists.firstOrNull { it.id == playlistId }
}

class PlayerViewModel(
    private val player: PlayerConnection,
    private val music: MusicRepository,
    private val downloads: DownloadRepository
) : ViewModel() {

    val state: StateFlow<PlayerUiState> = player.state

    private val _similar = MutableStateFlow<List<Track>>(emptyList())
    val similar: StateFlow<List<Track>> = _similar.asStateFlow()

    val downloadEntries: StateFlow<List<DownloadEntry>> = downloads.entries
    val downloadProgress: StateFlow<Map<String, Float>> = downloads.progress

    fun playList(tracks: List<Track>, startIndex: Int) = player.playTracks(tracks, startIndex)

    fun playAt(index: Int) = player.playAt(index)

    fun toggle() = player.togglePlayPause()

    fun next() = player.next()

    fun previous() = player.previous()

    fun seekTo(positionMs: Long) = player.seekTo(positionMs)

    fun setShuffle(enabled: Boolean) = player.setShuffle(enabled)

    fun cycleRepeat() = player.cycleRepeat()

    fun setVolume(volume: Float) = player.setVolume(volume)

    fun setRadioEnabled(enabled: Boolean) = player.setRadioEnabled(enabled)

    fun playNext(track: Track) = player.playNext(track)

    fun addToQueue(track: Track) = player.addToQueue(track)

    fun removeFromQueue(index: Int) = player.removeFromQueue(index)

    fun download(track: Track) = downloads.download(track)

    fun removeDownload(trackId: String) = downloads.remove(trackId)

    fun isDownloaded(trackId: String): Boolean = downloads.isDownloaded(trackId)

    fun loadSimilar(trackId: String) {
        viewModelScope.launch {
            _similar.value = emptyList()
            runCatching { music.similar(trackId) }
                .onSuccess { _similar.value = it.filterNot { track -> track.id == trackId } }
        }
    }
}

data class SettingsUiState(
    val clientId: String = "",
    val saved: Boolean = false,
    val error: String? = null,
    val themeMode: String = "system"
)

class SettingsViewModel(
    private val settings: SettingsStore,
    private val music: MusicRepository
) : ViewModel() {

    private val _state = MutableStateFlow(SettingsUiState())
    val state: StateFlow<SettingsUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            settings.clientId.collect { stored ->
                if (!_state.value.saved) {
                    val shown = stored.ifBlank { com.dhun.music.BuildConfig.JAMENDO_CLIENT_ID }
                    _state.value = _state.value.copy(clientId = shown)
                }
            }
        }
        viewModelScope.launch {
            settings.themeMode.collect { mode ->
                _state.value = _state.value.copy(themeMode = mode)
            }
        }
    }

    fun onClientIdChange(value: String) {
        _state.value = _state.value.copy(clientId = value, saved = false, error = null)
    }

    fun setThemeMode(mode: String) {
        viewModelScope.launch { settings.setThemeMode(mode) }
    }

    fun save() {
        val value = _state.value.clientId.trim()
        if (value.isEmpty()) {
            _state.value = _state.value.copy(error = "Client ID khaali nahi ho sakta.")
            return
        }
        viewModelScope.launch {
            settings.setClientId(value)
            val works = runCatching { music.home().isNotEmpty() }.getOrDefault(false)
            _state.value = _state.value.copy(
                saved = works,
                error = if (works) null else "Client ID save hui, lekin Jamendo se response nahi aaya. ID aur internet check karein."
            )
        }
    }
}
