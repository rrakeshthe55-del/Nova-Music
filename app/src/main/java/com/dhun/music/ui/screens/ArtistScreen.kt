package com.dhun.music.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dhun.music.ui.components.Artwork
import com.dhun.music.ui.components.PillButton
import com.dhun.music.ui.components.SectionHeader
import com.dhun.music.ui.components.TrackRow
import com.dhun.music.ui.components.rememberVm
import com.dhun.music.ui.theme.NovaOrange
import com.dhun.music.vm.ArtistViewModel
import com.dhun.music.vm.LibraryViewModel
import com.dhun.music.vm.PlayerViewModel

@Composable
fun ArtistScreen(
    artistId: String,
    artistName: String,
    player: PlayerViewModel,
    lib: LibraryViewModel,
    onBack: () -> Unit,
    onOpenAlbum: (String, String) -> Unit,
    modifier: Modifier = Modifier
) {
    val vm = rememberVm<ArtistViewModel> { ArtistViewModel(it.graph.music) }
    val state by vm.state.collectAsStateWithLifecycle()
    val library by lib.state.collectAsStateWithLifecycle()
    val playerState by player.state.collectAsStateWithLifecycle()
    val likedIds = library.liked.map { it.id }.toSet()

    LaunchedEffect(artistId) { vm.load(artistId, artistName) }

    Column(modifier = modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 8.dp, end = 20.dp, top = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = Icons.Rounded.ArrowBack,
                    contentDescription = "Back",
                    tint = MaterialTheme.colorScheme.onBackground
                )
            }
            Text(
                text = "Artist",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        when {
            state.loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = NovaOrange)
            }

            state.error != null -> Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = state.error ?: "",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(14.dp))
                PillButton(text = "Try again", onClick = vm::retry)
            }

            else -> LazyColumn(contentPadding = PaddingValues(bottom = 24.dp)) {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Artwork(
                            url = state.tracks.firstOrNull()?.imageUrl.orEmpty(),
                            size = 150.dp,
                            corner = 75.dp
                        )
                        Spacer(Modifier.height(12.dp))
                        Text(
                            text = state.name,
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${state.tracks.size} tracks · ${state.albums.size} albums",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(12.dp))
                        if (state.tracks.isNotEmpty()) {
                            PillButton(
                                text = "Play all",
                                onClick = { player.playList(state.tracks, 0) }
                            )
                        }
                        Spacer(Modifier.height(12.dp))
                    }
                }

                if (state.albums.isNotEmpty()) {
                    item { SectionHeader(title = "Albums") }
                    item {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 20.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(state.albums, key = { it.id }) { album ->
                                Column(
                                    modifier = Modifier
                                        .width(140.dp)
                                        .clickable { onOpenAlbum(album.id, album.name) }
                                ) {
                                    Artwork(url = album.imageUrl, size = 140.dp, corner = 18.dp)
                                    Spacer(Modifier.height(8.dp))
                                    Text(
                                        text = album.name,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onBackground,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${album.trackCount} tracks",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }

                item { SectionHeader(title = "Tracks") }
                itemsIndexed(state.tracks, key = { _, track -> track.id }) { index, track ->
                    TrackRow(
                        track = track,
                        isPlayingNow = playerState.currentTrack?.id == track.id,
                        isLiked = likedIds.contains(track.id),
                        onClick = { player.playList(state.tracks, index) },
                        onLike = { lib.toggleLike(track) }
                    )
                }
            }
        }
    }
}
