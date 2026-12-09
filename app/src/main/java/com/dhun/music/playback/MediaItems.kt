package com.dhun.music.playback

import android.net.Uri
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import com.dhun.music.data.model.Track
import java.io.File

/**
 * [localPath] points at a downloaded file: playback then works offline.
 * Without it the Jamendo stream URL is used.
 */
fun Track.toMediaItem(localPath: String? = null): MediaItem {
    val uri: Uri = if (localPath != null && File(localPath).exists()) {
        Uri.fromFile(File(localPath))
    } else {
        Uri.parse(streamUrl)
    }
    return MediaItem.Builder()
        .setMediaId(id)
        .setUri(uri)
        .setMediaMetadata(
            MediaMetadata.Builder()
                .setTitle(title)
                .setArtist(artist)
                .setAlbumTitle(album)
                .setArtworkUri(imageUrl.takeIf { it.isNotBlank() }?.let { Uri.parse(it) })
                .build()
        )
        .build()
}

fun MediaItem.toTrack(): Track = Track(
    id = mediaId,
    title = mediaMetadata.title?.toString().orEmpty().ifBlank { "Untitled" },
    artist = mediaMetadata.artist?.toString().orEmpty(),
    album = mediaMetadata.albumTitle?.toString().orEmpty(),
    imageUrl = mediaMetadata.artworkUri?.toString().orEmpty(),
    streamUrl = localConfiguration?.uri?.toString().orEmpty(),
    durationSec = ((mediaMetadata.durationMs ?: 0L) / 1000L).toInt()
)
