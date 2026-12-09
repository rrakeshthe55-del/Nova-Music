package com.dhun.music.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dhun.music.ui.components.EmptyState
import com.dhun.music.ui.components.PillButton
import com.dhun.music.ui.components.TrackRow
import com.dhun.music.ui.theme.Coral
import com.dhun.music.ui.theme.TextPrimary
import com.dhun.music.ui.theme.TextSecondary
import com.dhun.music.vm.LibraryViewModel
import com.dhun.music.vm.PlayerViewModel

const val LIKED_PLAYLIST_ID = "__liked__"

@Composable
fun PlaylistScreen(
    playlistId: String,
    lib: LibraryViewModel,
    player: PlayerViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val library by lib.state.collectAsStateWithLifecycle()
    val playerState by player.state.collectAsStateWithLifecycle()
    val isLiked = playlistId == LIKED_PLAYLIST_ID
    val playlist = library.playlists.firstOrNull { it.id == playlistId }
    val tracks = if (isLiked) library.liked else playlist?.tracks.orEmpty()
    val title = if (isLiked) "Liked songs" else (playlist?.name ?: "Playlist")
    val likedIds = library.liked.map { it.id }.toSet()

    Column(modifier = modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 4.dp, end = 16.dp, top = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = Icons.Rounded.ArrowBack,
                    contentDescription = "Back",
                    tint = TextPrimary
                )
            }
            Column(Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineSmall,
                    color = TextPrimary
                )
                Text(
                    text = "${tracks.size} tracks",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }
            if (tracks.isNotEmpty()) {
                PillButton(
                    text = "Play",
                    onClick = { player.playList(tracks, 0) }
                )
            }
        }

        if (!isLiked && playlist != null) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Delete playlist",
                    style = MaterialTheme.typography.bodySmall,
                    color = Coral,
                    modifier = Modifier.padding(vertical = 6.dp)
                )
            }
        }

        Spacer(Modifier.height(6.dp))

        if (tracks.isEmpty()) {
            EmptyState(
                title = if (isLiked) "Abhi koi liked song nahi" else "Playlist khaali hai",
                subtitle = if (isLiked) {
                    "Kisi bhi track ke heart icon par tap karein."
                } else {
                    "Track ke player screen se \"Add to playlist\" use karein."
                }
            )
        } else {
            LazyColumn(contentPadding = PaddingValues(bottom = 20.dp)) {
                itemsIndexed(tracks, key = { _, track -> track.id }) { index, track ->
                    TrackRow(
                        track = track,
                        isPlayingNow = playerState.currentTrack?.id == track.id,
                        isLiked = likedIds.contains(track.id),
                        onClick = { player.playList(tracks, index) },
                        onLike = { lib.toggleLike(track) },
                        trailing = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (!isLiked) {
                                    IconButton(onClick = { lib.removeFromPlaylist(playlistId, track.id) }) {
                                        Icon(
                                            imageVector = Icons.Rounded.Close,
                                            contentDescription = "Remove",
                                            tint = TextSecondary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    )
                }
            }
        }
    }
}
