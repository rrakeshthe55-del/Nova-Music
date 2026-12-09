package com.dhun.music.vm

import androidx.lifecycle.ViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import androidx.lifecycle.viewModelScope
import com.dhun.music.data.local.AccountRepository
import com.dhun.music.data.local.AccountState
import com.dhun.music.data.local.DownloadEntry
import com.dhun.music.data.local.DownloadRepository
import com.dhun.music.data.model.AlbumSummary
import com.dhun.music.data.model.Track
import com.dhun.music.data.repo.MusicRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class ArtistUiState(
    val loading: Boolean = true,
    val name: String = "",
    val tracks: List<Track> = emptyList(),
    val albums: List<AlbumSummary> = emptyList(),
    val error: String? = null
)

@HiltViewModel
class ArtistViewModel @Inject constructor(private val music: MusicRepository) : ViewModel() {

    private val _state = MutableStateFlow(ArtistUiState())
    val state: StateFlow<ArtistUiState> = _state.asStateFlow()

    private var loadedFor: String? = null

    fun load(artistId: String, artistName: String) {
        if (loadedFor == artistId) return
        loadedFor = artistId
        viewModelScope.launch {
            _state.value = ArtistUiState(loading = true, name = artistName)
            runCatching { music.artistTracks(artistId) }
                .onSuccess { tracks ->
                    _state.value = ArtistUiState(
                        loading = false,
                        name = tracks.firstOrNull()?.artist?.takeIf { it.isNotBlank() } ?: artistName,
                        tracks = tracks,
                        albums = music.albumsOf(tracks)
                    )
                }
                .onFailure { error ->
                    _state.value = ArtistUiState(
                        loading = false,
                        name = artistName,
                        error = error.message ?: "Artist load nahi hua."
                    )
                }
        }
    }

    fun retry() {
        val id = loadedFor ?: return
        loadedFor = null
        load(id, _state.value.name)
    }
}

data class AlbumUiState(
    val loading: Boolean = true,
    val name: String = "",
    val artist: String = "",
    val imageUrl: String = "",
    val tracks: List<Track> = emptyList(),
    val error: String? = null
)

@HiltViewModel
class AlbumViewModel @Inject constructor(private val music: MusicRepository) : ViewModel() {

    private val _state = MutableStateFlow(AlbumUiState())
    val state: StateFlow<AlbumUiState> = _state.asStateFlow()

    private var loadedFor: String? = null

    fun load(albumId: String, albumName: String) {
        if (loadedFor == albumId) return
        loadedFor = albumId
        viewModelScope.launch {
            _state.value = AlbumUiState(loading = true, name = albumName)
            runCatching { music.albumTracks(albumId) }
                .onSuccess { tracks ->
                    val first = tracks.firstOrNull()
                    _state.value = AlbumUiState(
                        loading = false,
                        name = first?.album?.takeIf { it.isNotBlank() } ?: albumName,
                        artist = first?.artist.orEmpty(),
                        imageUrl = first?.imageUrl.orEmpty(),
                        tracks = tracks
                    )
                }
                .onFailure { error ->
                    _state.value = AlbumUiState(
                        loading = false,
                        name = albumName,
                        error = error.message ?: "Album load nahi hua."
                    )
                }
        }
    }

    fun retry() {
        val id = loadedFor ?: return
        loadedFor = null
        load(id, _state.value.name)
    }
}

@HiltViewModel
class DownloadsViewModel @Inject constructor(private val downloads: DownloadRepository) : ViewModel() {

    val entries: StateFlow<List<DownloadEntry>> = downloads.entries
    val progress: StateFlow<Map<String, Float>> = downloads.progress
    val failed: StateFlow<Map<String, String>> = downloads.failed

    fun remove(trackId: String) = downloads.remove(trackId)

    fun download(track: Track) = downloads.download(track)

    fun retry(track: Track) = downloads.retry(track)

    fun clearFailure(trackId: String) = downloads.clearFailure(trackId)
}

@HiltViewModel
class AccountViewModel @Inject constructor(private val account: AccountRepository) : ViewModel() {

    val state: StateFlow<AccountState> = account.state

    fun backendName(): String = account.backendName()

    fun setDisplayName(name: String) = account.setDisplayName(name)

    fun signIn(email: String, password: String) = account.signIn(email, password)

    fun signUp(email: String, password: String) = account.signUp(email, password)

    fun signOut() = account.signOut()

    fun syncNow() = account.syncNow()

    fun restore() = account.restore()
}

@HiltViewModel
class DeveloperViewModel @Inject constructor(private val diagnostics: com.dhun.music.data.source.Diagnostics) : ViewModel() {

    val entries: StateFlow<List<com.dhun.music.data.source.DiagEntry>> = diagnostics.entries

    fun clear() = diagnostics.clear()
}
