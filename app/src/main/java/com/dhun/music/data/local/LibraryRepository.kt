package com.dhun.music.data.local

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.dhun.music.data.model.LibraryState
import com.dhun.music.data.model.Playlist
import com.dhun.music.data.model.Track
import com.google.gson.Gson
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

private val Context.libraryDataStore by preferencesDataStore(name = "dhun_library")

/**
 * Liked tracks and playlists are kept on the device only (no account, no server).
 * The whole library is one small JSON document in DataStore.
 */
class LibraryRepository(private val context: Context, private val scope: CoroutineScope) {

    private val gson = Gson()
    private val libraryKey = stringPreferencesKey("library_json")

    private val _state = MutableStateFlow(LibraryState())
    val state: StateFlow<LibraryState> = _state.asStateFlow()

    init {
        scope.launch {
            context.libraryDataStore.data.collectLatest { prefs ->
                val raw = prefs[libraryKey] ?: return@collectLatest
                runCatching { gson.fromJson(raw, LibraryState::class.java) }
                    .getOrNull()
                    ?.let { _state.value = it }
            }
        }
    }

    private fun save(next: LibraryState) {
        _state.value = next
        scope.launch {
            context.libraryDataStore.edit { it[libraryKey] = gson.toJson(next) }
        }
    }

    /** Used when a cloud backup is restored. */
    fun replaceAll(next: LibraryState) {
        save(next)
    }

    fun isLiked(trackId: String): Boolean = _state.value.liked.any { it.id == trackId }

    fun toggleLike(track: Track) {
        val current = _state.value
        val next = if (current.liked.any { it.id == track.id }) {
            current.liked.filterNot { it.id == track.id }
        } else {
            listOf(track) + current.liked
        }
        save(current.copy(liked = next))
    }

    fun createPlaylist(name: String): String {
        val playlist = Playlist(name = name.trim().ifBlank { "New playlist" })
        save(_state.value.copy(playlists = _state.value.playlists + playlist))
        return playlist.id
    }

    fun addToPlaylist(playlistId: String, track: Track) {
        val current = _state.value
        val playlists = current.playlists.map { playlist ->
            if (playlist.id == playlistId && playlist.tracks.none { it.id == track.id }) {
                playlist.copy(tracks = playlist.tracks + track)
            } else {
                playlist
            }
        }
        save(current.copy(playlists = playlists))
    }

    fun removeFromPlaylist(playlistId: String, trackId: String) {
        val current = _state.value
        val playlists = current.playlists.map { playlist ->
            if (playlist.id == playlistId) {
                playlist.copy(tracks = playlist.tracks.filterNot { it.id == trackId })
            } else {
                playlist
            }
        }
        save(current.copy(playlists = playlists))
    }

    fun renamePlaylist(playlistId: String, name: String) {
        val cleaned = name.trim()
        if (cleaned.isEmpty()) return
        val current = _state.value
        save(current.copy(playlists = current.playlists.map {
            if (it.id == playlistId) it.copy(name = cleaned) else it
        }))
    }

    /** Removes repeats of the same recording (same title + artist) from a playlist. */
    fun removeDuplicates(playlistId: String): Int {
        val current = _state.value
        var removed = 0
        val updated = current.playlists.map { playlist ->
            if (playlist.id != playlistId) {
                playlist
            } else {
                val seen = mutableSetOf<String>()
                val kept = playlist.tracks.filter { track ->
                    val key = com.dhun.music.data.source.normalizeTitle(
                        track.title + " " + track.artist
                    )
                    if (seen.add(key)) {
                        true
                    } else {
                        removed++
                        false
                    }
                }
                playlist.copy(tracks = kept)
            }
        }
        if (removed > 0) save(current.copy(playlists = updated))
        return removed
    }

    fun deletePlaylist(playlistId: String) {
        val current = _state.value
        save(current.copy(playlists = current.playlists.filterNot { it.id == playlistId }))
    }
}
