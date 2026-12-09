package com.dhun.music.data.model

import java.util.UUID

data class Track(
    val id: String,
    val title: String,
    val artist: String,
    val album: String = "",
    val durationSec: Int = 0,
    val imageUrl: String = "",
    val streamUrl: String = "",
    val shareUrl: String = "",
    val tags: List<String> = emptyList(),
    val artistId: String? = null,
    val albumId: String? = null,
    val provider: String = "",
    val folder: String? = null,
    val addedAt: Long? = null
) {
    val durationLabel: String get() = formatDuration(durationSec * 1000L)
}

data class Playlist(
    val id: String = UUID.randomUUID().toString(),
    val name: String = "New playlist",
    val tracks: List<Track> = emptyList(),
    val createdAt: Long = System.currentTimeMillis()
)

data class LibraryState(
    val liked: List<Track> = emptyList(),
    val playlists: List<Playlist> = emptyList()
)

data class HomeRow(val title: String, val tracks: List<Track>)

data class AlbumSummary(val id: String, val name: String, val imageUrl: String, val trackCount: Int)

data class LyricsWord(val timeMs: Long, val text: String)

data class LyricsLine(
    val timeMs: Long,
    val text: String,
    val words: List<LyricsWord> = emptyList()
)

sealed interface Lyrics {
    data class Synced(val lines: List<LyricsLine>) : Lyrics
    data class Plain(val text: String) : Lyrics
    data object Instrumental : Lyrics
    data object NotFound : Lyrics
}

fun formatDuration(ms: Long): String {
    if (ms <= 0L) return "0:00"
    val totalSec = ms / 1000L
    val minutes = totalSec / 60L
    val seconds = totalSec % 60L
    return if (minutes >= 60L) {
        val hours = minutes / 60L
        "%d:%02d:%02d".format(hours, minutes % 60L, seconds)
    } else {
        "%d:%02d".format(minutes, seconds)
    }
}
