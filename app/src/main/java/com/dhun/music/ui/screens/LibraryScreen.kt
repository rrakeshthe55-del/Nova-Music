package com.dhun.music.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlaylistPlay
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dhun.music.data.model.Track
import com.dhun.music.ui.components.Artwork
import com.dhun.music.ui.components.EmptyState
import com.dhun.music.ui.components.PillButton
import com.dhun.music.ui.components.TrackRow
import com.dhun.music.ui.components.rememberVm
import com.dhun.music.vm.FolderSummary
import com.dhun.music.vm.LibraryBrowserViewModel
import com.dhun.music.vm.LibraryViewModel
import com.dhun.music.vm.PlayerViewModel
import kotlinx.coroutines.launch

private enum class LibraryTab(val label: String) {
    SONGS("Songs"),
    ALBUMS("Albums"),
    ARTISTS("Artists"),
    GENRES("Genres"),
    FOLDERS("Folders"),
    PLAYLISTS("Playlists"),
    FAVORITES("Favorites"),
    RECENT("Recent")
}

@Composable
fun LibraryScreen(
    lib: LibraryViewModel,
    player: PlayerViewModel,
    onOpenLiked: () -> Unit,
    onOpenPlaylist: (String) -> Unit,
    onOpenDownloads: () -> Unit,
    onOpenAccount: () -> Unit,
    modifier: Modifier = Modifier
) {
    val library by lib.state.collectAsStateWithLifecycle()
    val playerState by player.state.collectAsStateWithLifecycle()
    val browser = rememberVm<LibraryBrowserViewModel>()
    val local by browser.state.collectAsStateWithLifecycle()
    val recent by browser.recent.collectAsStateWithLifecycle()
    val mostPlayed by browser.mostPlayed.collectAsStateWithLifecycle()
    val stats by browser.stats.collectAsStateWithLifecycle()

    val likedIds = library.liked.map { it.id }.toSet()
    var tab by remember { mutableStateOf(LibraryTab.SONGS) }
    var showCreate by remember { mutableStateOf(false) }
    var newName by remember { mutableStateOf("") }
    var openFolder by remember { mutableStateOf<FolderSummary?>(null) }
    val scope = rememberCoroutineScope()

    val smartLists = buildList {
        if (recent.isNotEmpty()) add(Triple("Recently played", "${recent.size} tracks", recent))
        if (mostPlayed.isNotEmpty()) add(Triple("Most played", "${mostPlayed.size} tracks", mostPlayed))
        val recentlyAdded = local.tracks
            .filter { it.addedAt != null }
            .sortedByDescending { it.addedAt }
            .take(40)
        if (recentlyAdded.isNotEmpty()) {
            add(Triple("Recently added", "${recentlyAdded.size} tracks", recentlyAdded))
        }
        val longTracks = local.tracks.filter { it.durationSec >= 360 }
        if (longTracks.isNotEmpty()) {
            add(Triple("Long tracks (6 min+)", "${longTracks.size} tracks", longTracks))
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, end = 12.dp, top = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    text = "Library",
                    style = MaterialTheme.typography.displaySmall,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "${local.tracks.size} songs · ${local.albums.size} albums · ${local.artists.size} artists",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(onClick = onOpenAccount) {
                Icon(
                    imageVector = Icons.Rounded.Person,
                    contentDescription = "Account",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(onClick = onOpenDownloads) {
                Icon(
                    imageVector = Icons.Rounded.Download,
                    contentDescription = "Downloads",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 4.dp)
                .clip(RoundedCornerShape(22.dp))
                .background(
                    Brush.linearGradient(
                        listOf(Color(0xFF2A2A33), MaterialTheme.colorScheme.primary.copy(alpha = 0.45f))
                    )
                )
                .padding(16.dp)
        ) {
            Column {
                Text(
                    text = "YOUR LISTENING EXPERIENCE",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.75f)
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "${stats.totalMinutes}",
                    style = MaterialTheme.typography.displaySmall,
                    color = Color.White
                )
                Text(
                    text = "MINUTES LISTENED",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.75f)
                )
                Spacer(Modifier.height(10.dp))
                Row {
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = stats.topTrack.ifBlank { "—" },
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${stats.totalPlays} plays · all time",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.75f)
                        )
                    }
                    Text(
                        text = if (stats.firstPlayAt > 0L) {
                            "since " + java.text.SimpleDateFormat("dd/MM/yy", java.util.Locale.getDefault())
                                .format(java.util.Date(stats.firstPlayAt))
                        } else {
                            "new"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.85f)
                    )
                }
            }
        }

        LazyRow(
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(LibraryTab.entries.toList()) { entry ->
                TabChip(
                    label = entry.label,
                    selected = tab == entry,
                    onClick = { tab = entry }
                )
            }
        }

        when (tab) {
            LibraryTab.SONGS -> {
                if (local.loading) {
                    LoadingBox()
                } else if (local.tracks.isEmpty()) {
                    EmptyState(
                        title = "Koi local song nahi",
                        subtitle = local.error ?: "Audio permission allow karein."
                    )
                } else {
                    LazyColumn(contentPadding = PaddingValues(bottom = 20.dp)) {
                        item {
                            Row(
                                modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                PillButton(
                                    text = "Shuffle all",
                                    onClick = {
                                        player.setShuffle(true)
                                        player.playList(local.tracks, 0)
                                    }
                                )
                                PillButton(
                                    text = "Play all",
                                    filled = false,
                                    onClick = {
                                        player.setShuffle(false)
                                        player.playList(local.tracks, 0)
                                    }
                                )
                            }
                        }
                        itemsIndexed(local.tracks, key = { _, track -> track.id }) { index, track ->
                            TrackRow(
                                track = track,
                                isPlayingNow = playerState.currentTrack?.id == track.id,
                                isLiked = likedIds.contains(track.id),
                                onClick = { player.playList(local.tracks, index) },
                                onLike = { lib.toggleLike(track) }
                            )
                        }
                    }
                }
            }

            LibraryTab.ALBUMS -> {
                if (local.albums.isEmpty()) {
                    EmptyState(title = "Koi album nahi", subtitle = "Device par gaane hone par albums yahan aayenge.")
                } else {
                    LazyColumn(contentPadding = PaddingValues(bottom = 20.dp)) {
                        items(local.albums, key = { it.id }) { album ->
                            val albumTracks = local.tracks.filter { it.albumId == album.id }
                            MediaRow(
                                imageUrl = album.imageUrl,
                                title = album.name,
                                subtitle = "${album.trackCount} tracks",
                                onClick = { if (albumTracks.isNotEmpty()) player.playList(albumTracks, 0) }
                            )
                        }
                    }
                }
            }

            LibraryTab.ARTISTS -> {
                if (local.artists.isEmpty()) {
                    EmptyState(title = "Koi artist nahi", subtitle = "Device par gaane hone par artists yahan aayenge.")
                } else {
                    LazyColumn(contentPadding = PaddingValues(bottom = 20.dp)) {
                        items(local.artists, key = { it.name }) { artist ->
                            val artistTracks = local.tracks.filter { it.artist == artist.name }
                            MediaRow(
                                imageUrl = artist.imageUrl,
                                title = artist.name,
                                subtitle = "${artist.trackCount} tracks",
                                circular = true,
                                onClick = { if (artistTracks.isNotEmpty()) player.playList(artistTracks, 0) }
                            )
                        }
                    }
                }
            }

            LibraryTab.GENRES -> {
                if (local.genres.isEmpty()) {
                    EmptyState(
                        title = "Koi genre nahi",
                        subtitle = "Device par genre-tagged gaane hone par yahan dikhenge."
                    )
                } else {
                    LazyColumn(contentPadding = PaddingValues(bottom = 20.dp)) {
                        items(local.genres) { entry ->
                            MediaRow(
                                imageUrl = "",
                                title = entry.first,
                                subtitle = "Genre",
                                icon = Icons.Rounded.Category,
                                onClick = {
                                    scope.launch {
                                        val tracks = browser.tracksForGenre(entry.second)
                                        if (tracks.isNotEmpty()) player.playList(tracks, 0)
                                    }
                                }
                            )
                        }
                    }
                }
            }

            LibraryTab.FOLDERS -> {
                if (local.folders.isEmpty()) {
                    EmptyState(title = "Koi folder nahi", subtitle = "Audio files folder-wise yahan dikhengi.")
                } else {
                    LazyColumn(contentPadding = PaddingValues(bottom = 20.dp)) {
                        items(local.folders, key = { it.path }) { folder ->
                            MediaRow(
                                imageUrl = "",
                                title = folder.name,
                                subtitle = "${folder.tracks.size} tracks",
                                icon = Icons.Rounded.Folder,
                                onClick = { openFolder = folder }
                            )
                        }
                    }
                }
            }

            LibraryTab.PLAYLISTS -> {
                LazyColumn(contentPadding = PaddingValues(bottom = 20.dp)) {
                    if (smartLists.isNotEmpty()) {
                        item {
                            Text(
                                text = "Smart playlists",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(start = 20.dp, top = 8.dp, bottom = 4.dp)
                            )
                        }
                        items(smartLists) { entry ->
                            MediaRow(
                                imageUrl = "",
                                title = entry.first,
                                subtitle = entry.second,
                                icon = Icons.Rounded.AutoAwesome,
                                onClick = {
                                    if (entry.third.isNotEmpty()) player.playList(entry.third, 0)
                                }
                            )
                        }
                        item {
                            Text(
                                text = "Your playlists",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(start = 20.dp, top = 12.dp, bottom = 4.dp)
                            )
                        }
                    }
                    item {
                        MediaRow(
                            imageUrl = "",
                            title = "New playlist",
                            subtitle = "Apne mood ke hisaab se",
                            icon = Icons.Rounded.Add,
                            onClick = { showCreate = true }
                        )
                    }
                    if (library.playlists.isEmpty()) {
                        item {
                            EmptyState(
                                title = "Playlist banayein",
                                subtitle = "Songs ko apne mood ke hisaab se organize karein."
                            )
                        }
                    } else {
                        item {
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 20.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                items(library.playlists, key = { it.id }) { playlist ->
                                    PlaylistCardRow(playlist) { onOpenPlaylist(playlist.id) }
                                }
                            }
                        }
                    }
                }
            }

            LibraryTab.FAVORITES -> {
                if (library.liked.isEmpty()) {
                    EmptyState(
                        title = "Abhi koi liked song nahi",
                        subtitle = "Kisi bhi track ke heart icon par tap karein."
                    )
                } else {
                    LazyColumn(contentPadding = PaddingValues(bottom = 20.dp)) {
                        item {
                            Row(
                                modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp)
                            ) {
                                PillButton(text = "Play all", onClick = { player.playList(library.liked, 0) })
                            }
                        }
                        itemsIndexed(library.liked, key = { _, track -> track.id }) { index, track ->
                            TrackRow(
                                track = track,
                                isPlayingNow = playerState.currentTrack?.id == track.id,
                                isLiked = likedIds.contains(track.id),
                                onClick = { player.playList(library.liked, index) },
                                onLike = { lib.toggleLike(track) }
                            )
                        }
                    }
                }
            }

            LibraryTab.RECENT -> {
                if (recent.isEmpty()) {
                    EmptyState(
                        title = "Abhi kuch play nahi kiya",
                        subtitle = "Jo gaana bajayenge wo yahan history mein aayega."
                    )
                } else {
                    LazyColumn(contentPadding = PaddingValues(bottom = 20.dp)) {
                        itemsIndexed(recent, key = { _, track -> track.id }) { index, track ->
                            TrackRow(
                                track = track,
                                isPlayingNow = playerState.currentTrack?.id == track.id,
                                isLiked = likedIds.contains(track.id),
                                onClick = { player.playList(recent, index) },
                                onLike = { lib.toggleLike(track) }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showCreate) {
        AlertDialog(
            onDismissRequest = { showCreate = false },
            title = { Text("New playlist") },
            text = {
                OutlinedTextField(
                    value = newName,
                    onValueChange = { newName = it },
                    singleLine = true,
                    placeholder = { Text("Playlist ka naam") }
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    if (newName.isNotBlank()) {
                        val id = lib.createPlaylist(newName)
                        newName = ""
                        showCreate = false
                        onOpenPlaylist(id)
                    }
                }) { Text("Create", color = MaterialTheme.colorScheme.primary) }
            },
            dismissButton = {
                TextButton(onClick = { showCreate = false }) {
                    Text("Cancel", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            },
            containerColor = MaterialTheme.colorScheme.surface
        )
    }

    val folder = openFolder
    if (folder != null) {
        ModalBottomSheet(
            onDismissRequest = { openFolder = null },
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = folder.name,
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = folder.path,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    PillButton(
                        text = "Play",
                        onClick = {
                            player.playList(folder.tracks, 0)
                            openFolder = null
                        }
                    )
                }
                Spacer(Modifier.height(8.dp))
                LazyColumn(modifier = Modifier.fillMaxWidth()) {
                    itemsIndexed(folder.tracks, key = { _, track -> track.id }) { index, track ->
                        TrackRow(
                            track = track,
                            isPlayingNow = playerState.currentTrack?.id == track.id,
                            isLiked = likedIds.contains(track.id),
                            onClick = {
                                player.playList(folder.tracks, index)
                                openFolder = null
                            },
                            onLike = { lib.toggleLike(track) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TabChip(label: String, selected: Boolean, onClick: () -> Unit) {
    Surface(
        color = if (selected) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.surface
        },
        shape = CircleShape,
        modifier = Modifier
            .clip(CircleShape)
            .clickable(onClick = onClick)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
            color = if (selected) {
                MaterialTheme.colorScheme.onPrimary
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
        )
    }
}

@Composable
private fun MediaRow(
    imageUrl: String,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    circular: Boolean = false,
    icon: androidx.compose.ui.graphics.vector.ImageVector? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null && imageUrl.isBlank()) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surface),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        } else {
            Artwork(url = imageUrl, size = 56.dp, corner = if (circular) 28.dp else 14.dp)
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun LoadingBox() {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
    }
}

@Composable
private fun PlaylistCardRow(
    playlist: com.dhun.music.data.model.Playlist,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .width(150.dp)
            .clickable(onClick = onClick)
    ) {
        Box {
            if (playlist.tracks.firstOrNull()?.imageUrl?.isNotBlank() == true) {
                Artwork(url = playlist.tracks.first().imageUrl, size = 150.dp, corner = 18.dp)
            } else {
                Box(
                    modifier = Modifier
                        .size(150.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(
                            Brush.linearGradient(
                                listOf(
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.85f),
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
                                )
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PlaylistPlay,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(44.dp)
                    )
                }
            }
            Box(
                modifier = Modifier
                    .size(150.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(
                        Brush.verticalGradient(
                            listOf(Color.Transparent, Color.Black.copy(alpha = 0.6f))
                        )
                    )
            )
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = playlist.name,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = "${playlist.tracks.size} tracks",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
