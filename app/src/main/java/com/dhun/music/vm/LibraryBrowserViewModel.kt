package com.dhun.music.vm

import androidx.lifecycle.ViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import androidx.lifecycle.viewModelScope
import com.dhun.music.data.model.AlbumSummary
import com.dhun.music.data.model.Track
import com.dhun.music.data.repo.HistoryRepository
import com.dhun.music.data.source.SourceManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class ArtistSummary(val name: String, val imageUrl: String, val trackCount: Int)

data class FolderSummary(val path: String, val name: String, val tracks: List<Track>)

data class LocalLibraryState(
    val loading: Boolean = true,
    val tracks: List<Track> = emptyList(),
    val albums: List<AlbumSummary> = emptyList(),
    val artists: List<ArtistSummary> = emptyList(),
    val folders: List<FolderSummary> = emptyList(),
    val genres: List<Pair<String, Long>> = emptyList(),
    val error: String? = null
)

/** Device library: songs, albums, artists and folders derived from the MediaStore scan. */
@HiltViewModel
class LibraryBrowserViewModel @Inject constructor(
    private val sources: SourceManager,
    history: HistoryRepository
) : ViewModel() {

    private val _state = MutableStateFlow(LocalLibraryState())
    val state: StateFlow<LocalLibraryState> = _state.asStateFlow()

    val recent: StateFlow<List<Track>> = history.recent

    val mostPlayed: StateFlow<List<Track>> = history.mostPlayed

    val stats: StateFlow<com.dhun.music.data.repo.ListenStats> = history.stats

    init {
        load()
    }

    fun load() {
        viewModelScope.launch {
            _state.value = _state.value.copy(loading = true, error = null)
            runCatching { sources.allLocalTracks() }
                .onSuccess { tracks ->
                    _state.value = LocalLibraryState(
                        loading = false,
                        tracks = tracks,
                        albums = albumsOf(tracks),
                        artists = artistsOf(tracks),
                        folders = foldersOf(tracks),
                        genres = runCatching { sources.localGenres() }.getOrDefault(emptyList()),
                        error = if (tracks.isEmpty()) {
                            "Device par koi audio file nahi mili. Audio permission allow karein, ya phone mein gaane add karein."
                        } else null
                    )
                }
                .onFailure { error ->
                    _state.value = _state.value.copy(
                        loading = false,
                        error = error.message ?: "Library scan nahi hui."
                    )
                }
        }
    }

    suspend fun tracksForGenre(genreId: Long): List<Track> = sources.localTracksForGenre(genreId)

    private fun albumsOf(tracks: List<Track>): List<AlbumSummary> = tracks
        .filter { !it.albumId.isNullOrBlank() && it.album.isNotBlank() }
        .groupBy { it.albumId ?: "" }
        .map { (albumId, albumTracks) ->
            AlbumSummary(
                id = albumId,
                name = albumTracks.first().album,
                imageUrl = albumTracks.first().imageUrl,
                trackCount = albumTracks.size
            )
        }
        .sortedBy { it.name.lowercase() }

    private fun artistsOf(tracks: List<Track>): List<ArtistSummary> = tracks
        .filter { it.artist.isNotBlank() }
        .groupBy { it.artist }
        .map { (artist, artistTracks) ->
            ArtistSummary(
                name = artist,
                imageUrl = artistTracks.first().imageUrl,
                trackCount = artistTracks.size
            )
        }
        .sortedBy { it.name.lowercase() }

    private fun foldersOf(tracks: List<Track>): List<FolderSummary> = tracks
        .filter { !it.folder.isNullOrBlank() }
        .groupBy { it.folder ?: "" }
        .map { (path, folderTracks) ->
            FolderSummary(
                path = path,
                name = path.substringAfterLast('/', path).ifBlank { path },
                tracks = folderTracks
            )
        }
        .sortedBy { it.name.lowercase() }
}
