package com.dhun.music.vm

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dhun.music.data.local.LibraryRepository
import com.dhun.music.data.local.M3u
import com.dhun.music.data.model.Track
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

data class PlaylistIoState(
    val busy: Boolean = false,
    val message: String? = null,
    val createdPlaylistId: String? = null
)

@HiltViewModel
class PlaylistIoViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val library: LibraryRepository
) : ViewModel() {

    private val _state = MutableStateFlow(PlaylistIoState())
    val state: StateFlow<PlaylistIoState> = _state.asStateFlow()

    fun exportM3u(uri: Uri, tracks: List<Track>, name: String) {
        viewModelScope.launch {
            _state.value = PlaylistIoState(busy = true)
            val result = runCatching {
                val text = M3u.build(tracks, name)
                withContext(Dispatchers.IO) {
                    context.contentResolver.openOutputStream(uri)?.use { it.write(text.toByteArray()) }
                        ?: throw IllegalStateException("File likhi nahi ja saki.")
                }
                tracks.size
            }
            _state.value = result.fold(
                onSuccess = { count -> PlaylistIoState(message = "$count tracks M3U mein export ho gaye.") },
                onFailure = { error -> PlaylistIoState(message = error.message ?: "Export fail ho gaya.") }
            )
        }
    }

    fun importM3u(uri: Uri) {
        viewModelScope.launch {
            _state.value = PlaylistIoState(busy = true)
            val text = withContext(Dispatchers.IO) {
                runCatching {
                    context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                }.getOrNull()
            }
            if (text.isNullOrBlank()) {
                _state.value = PlaylistIoState(message = "File padhi nahi ja saki.")
                return@launch
            }
            val tracks = M3u.parse(text)
            if (tracks.isEmpty()) {
                _state.value = PlaylistIoState(message = "Is M3U mein koi playable entry nahi mili.")
                return@launch
            }
            val name = context.contentResolver
                .query(uri, arrayOf(android.provider.OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { cursor ->
                    if (cursor.moveToFirst()) cursor.getString(0) else null
                }
                ?.substringBeforeLast('.')
                ?.takeIf { it.isNotBlank() }
                ?: "Imported playlist"

            val id = library.createPlaylist(name)
            tracks.forEach { library.addToPlaylist(id, it) }
            _state.value = PlaylistIoState(
                message = "$name ban gayi (${tracks.size} tracks). Library mein dekhein.",
                createdPlaylistId = id
            )
        }
    }

    fun removeDuplicates(playlistId: String) {
        val removed = library.removeDuplicates(playlistId)
        _state.value = PlaylistIoState(
            message = if (removed > 0) {
                "$removed duplicate track hata diye."
            } else {
                "Koi duplicate nahi mila."
            }
        )
    }

    fun clearMessage() {
        _state.value = PlaylistIoState()
    }
}
