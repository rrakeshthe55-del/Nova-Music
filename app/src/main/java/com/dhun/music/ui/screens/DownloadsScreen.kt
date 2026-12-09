package com.dhun.music.ui.screens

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
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dhun.music.ui.components.EmptyState
import com.dhun.music.ui.components.PillButton
import com.dhun.music.ui.components.TrackRow
import com.dhun.music.ui.components.rememberVm
import com.dhun.music.ui.theme.NovaOrange
import com.dhun.music.vm.DownloadsViewModel
import com.dhun.music.vm.LibraryViewModel
import com.dhun.music.vm.PlayerViewModel

@Composable
fun DownloadsScreen(
    player: PlayerViewModel,
    lib: LibraryViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    showBack: Boolean = true
) {
    val vm = rememberVm<DownloadsViewModel> { DownloadsViewModel(it.graph.downloads) }
    val entries by vm.entries.collectAsStateWithLifecycle()
    val progress by vm.progress.collectAsStateWithLifecycle()
    val failed by vm.failed.collectAsStateWithLifecycle()
    val library by lib.state.collectAsStateWithLifecycle()
    val playerState by player.state.collectAsStateWithLifecycle()

    val tracks = entries.map { it.track }
    val likedIds = library.liked.map { it.id }.toSet()

    Column(modifier = modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 8.dp, end = 20.dp, top = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (showBack) {
                IconButton(onClick = onBack) {
                    Icon(
                        imageVector = Icons.Rounded.ArrowBack,
                        contentDescription = "Back",
                        tint = MaterialTheme.colorScheme.onBackground
                    )
                }
            } else {
                Spacer(Modifier.width(12.dp))
            }
            Column(Modifier.weight(1f)) {
                Text(
                    text = "Downloads",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "${tracks.size} tracks offline available",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (tracks.isNotEmpty()) {
                PillButton(text = "Play", onClick = { player.playList(tracks, 0) })
            }
        }

        if (failed.isNotEmpty()) {
            Column(Modifier.padding(horizontal = 20.dp, vertical = 4.dp)) {
                Text(
                    text = "${failed.size} download fail hue",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
                failed.entries.take(3).forEach { entry ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = entry.value,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(onClick = { vm.clearFailure(entry.key) }) {
                            Text(text = "Dismiss", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }

        if (progress.isNotEmpty()) {
            Text(
                text = "${progress.size} download chal raha hai…",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp)
            )
        }

        Spacer(Modifier.height(6.dp))

        if (tracks.isEmpty()) {
            EmptyState(
                title = "Koi download nahi",
                subtitle = "Player screen ke download icon se gaana offline save karein."
            )
        } else {
            LazyColumn(contentPadding = PaddingValues(bottom = 24.dp)) {
                itemsIndexed(tracks, key = { _, track -> track.id }) { index, track ->
                    TrackRow(
                        track = track,
                        isPlayingNow = playerState.currentTrack?.id == track.id,
                        isLiked = likedIds.contains(track.id),
                        onClick = { player.playList(tracks, index) },
                        onLike = { lib.toggleLike(track) },
                        trailing = {
                            IconButton(onClick = { vm.remove(track.id) }) {
                                Icon(
                                    imageVector = Icons.Rounded.Delete,
                                    contentDescription = "Delete download",
                                    tint = NovaOrange,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    )
                }
            }
        }
    }
}
