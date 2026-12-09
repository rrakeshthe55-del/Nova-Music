package com.dhun.music.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.DownloadDone
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.Player
import com.dhun.music.DhunApplication
import com.dhun.music.data.model.Lyrics
import com.dhun.music.data.model.Track
import com.dhun.music.data.model.formatDuration
import com.dhun.music.ui.components.Artwork
import com.dhun.music.ui.components.PillButton
import com.dhun.music.ui.components.TrackCard
import com.dhun.music.ui.components.TrackRow
import com.dhun.music.ui.theme.Coral
import com.dhun.music.ui.theme.Mint
import com.dhun.music.ui.theme.SurfaceTwo
import com.dhun.music.ui.theme.TextPrimary
import com.dhun.music.ui.theme.TextSecondary
import com.dhun.music.ui.theme.Violet
import com.dhun.music.vm.LibraryViewModel
import com.dhun.music.vm.PlayerViewModel

@Composable
fun PlayerScreen(
    player: PlayerViewModel,
    lib: LibraryViewModel,
    onBack: () -> Unit,
    onOpenArtist: (String, String) -> Unit,
    onOpenAlbum: (String, String) -> Unit,
    modifier: Modifier = Modifier
) {
    val state by player.state.collectAsStateWithLifecycle()
    val library by lib.state.collectAsStateWithLifecycle()
    val similar by player.similar.collectAsStateWithLifecycle()
    val track = state.currentTrack
    val likedIds = library.liked.map { it.id }.toSet()
    val downloadEntries by player.downloadEntries.collectAsStateWithLifecycle()
    val downloadProgress by player.downloadProgress.collectAsStateWithLifecycle()
    val downloadedIds = downloadEntries.map { it.track.id }.toSet()

    var showQueue by remember { mutableStateOf(false) }
    var showLyrics by remember { mutableStateOf(false) }
    var showPlaylists by remember { mutableStateOf(false) }
    var dragFraction by remember { mutableStateOf<Float?>(null) }

    val lyrics = rememberLyrics(track)

    LaunchedEffect(track?.id) {
        track?.let { player.loadSimilar(it.id) }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = Icons.Rounded.KeyboardArrowDown,
                    contentDescription = "Close player",
                    tint = TextPrimary
                )
            }
            Text(
                text = "Now playing",
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary,
                modifier = Modifier.weight(1f),
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.width(48.dp))
        }

        if (track == null) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 80.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "Abhi kuch play nahi ho raha",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "Home ya Search se koi track chunein.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }
            return@Column
        }

        Spacer(Modifier.height(14.dp))
        Artwork(
            url = track.imageUrl,
            size = 320.dp,
            corner = 24.dp,
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
        )
        Spacer(Modifier.height(22.dp))

        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(
                    text = track.title,
                    style = MaterialTheme.typography.headlineSmall,
                    color = TextPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = track.artist,
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.clickable {
                            val artistId = track.artistId
                            if (!artistId.isNullOrBlank()) onOpenArtist(artistId, track.artist)
                        }
                    )
                    if (track.album.isNotBlank()) {
                        Text(
                            text = " · ",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                        Text(
                            text = track.album,
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.clickable {
                                val albumId = track.albumId
                                if (!albumId.isNullOrBlank()) onOpenAlbum(albumId, track.album)
                            }
                        )
                    }
                }
            }
            val progressForTrack = downloadProgress[track.id]
            IconButton(onClick = {
                if (downloadedIds.contains(track.id)) player.removeDownload(track.id) else player.download(track)
            }) {
                when {
                    progressForTrack != null -> Text(
                        text = "${(progressForTrack * 100).toInt()}%",
                        style = MaterialTheme.typography.labelSmall,
                        color = Violet
                    )

                    downloadedIds.contains(track.id) -> Icon(
                        imageVector = Icons.Rounded.DownloadDone,
                        contentDescription = "Remove download",
                        tint = Mint
                    )

                    else -> Icon(
                        imageVector = Icons.Rounded.Download,
                        contentDescription = "Download for offline",
                        tint = TextSecondary
                    )
                }
            }
            IconButton(onClick = { lib.toggleLike(track) }) {
                Icon(
                    imageVector = if (likedIds.contains(track.id)) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                    contentDescription = "Like",
                    tint = if (likedIds.contains(track.id)) Coral else TextSecondary
                )
            }
            IconButton(onClick = { showPlaylists = true }) {
                Icon(
                    imageVector = Icons.Rounded.PlaylistAdd,
                    contentDescription = "Add to playlist",
                    tint = TextSecondary
                )
            }
        }

        Spacer(Modifier.height(14.dp))

        val durationMs = state.durationMs.coerceAtLeast(1L)
        val fraction = dragFraction ?: (state.positionMs.toFloat() / durationMs).coerceIn(0f, 1f)
        Slider(
            value = fraction,
            onValueChange = { dragFraction = it },
            onValueChangeFinished = {
                dragFraction?.let { player.seekTo((it * durationMs).toLong()) }
                dragFraction = null
            },
            modifier = Modifier.fillMaxWidth()
        )
        Row(Modifier.fillMaxWidth()) {
            Text(
                text = formatDuration((fraction * durationMs).toLong()),
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary
            )
            Spacer(Modifier.weight(1f))
            Text(
                text = formatDuration(durationMs),
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary
            )
        }

        Spacer(Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(onClick = { player.setShuffle(!state.shuffle) }) {
                Icon(
                    imageVector = Icons.Rounded.Shuffle,
                    contentDescription = "Shuffle",
                    tint = if (state.shuffle) Violet else TextSecondary
                )
            }
            IconButton(onClick = player::previous) {
                Icon(
                    imageVector = Icons.Rounded.SkipPrevious,
                    contentDescription = "Previous",
                    tint = TextPrimary,
                    modifier = Modifier.size(36.dp)
                )
            }
            Box(
                modifier = Modifier
                    .size(70.dp)
                    .clip(CircleShape)
                    .background(Violet)
                    .clickable { player.toggle() },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (state.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = if (state.isPlaying) "Pause" else "Play",
                    tint = Color.White,
                    modifier = Modifier.size(38.dp)
                )
            }
            IconButton(onClick = player::next) {
                Icon(
                    imageVector = Icons.Rounded.SkipNext,
                    contentDescription = "Next",
                    tint = TextPrimary,
                    modifier = Modifier.size(36.dp)
                )
            }
            IconButton(onClick = player::cycleRepeat) {
                Icon(
                    imageVector = if (state.repeatMode == Player.REPEAT_MODE_ONE) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
                    contentDescription = "Repeat",
                    tint = if (state.repeatMode == Player.REPEAT_MODE_OFF) TextSecondary else Violet
                )
            }
        }

        Spacer(Modifier.height(10.dp))

        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = Icons.Rounded.VolumeUp,
                contentDescription = "Volume",
                tint = TextSecondary,
                modifier = Modifier.size(20.dp)
            )
            Spacer(Modifier.width(8.dp))
            Slider(
                value = state.volume,
                onValueChange = player::setVolume,
                modifier = Modifier.weight(1f)
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            TextButton(onClick = { showLyrics = true }) {
                Icon(
                    imageVector = Icons.Rounded.Lyrics,
                    contentDescription = null,
                    tint = Violet,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(text = "Lyrics", color = Violet)
            }
            TextButton(onClick = { player.setRadioEnabled(!state.radioEnabled) }) {
                Icon(
                    imageVector = Icons.Rounded.Radio,
                    contentDescription = null,
                    tint = if (state.radioEnabled) Violet else TextSecondary,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = if (state.radioEnabled) "Radio on" else "Radio off",
                    color = if (state.radioEnabled) Violet else TextSecondary
                )
            }
            TextButton(onClick = { showQueue = true }) {
                Icon(
                    imageVector = Icons.Rounded.QueueMusic,
                    contentDescription = null,
                    tint = Violet,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(text = "Queue (${state.queue.size})", color = Violet)
            }
        }

        if (similar.isNotEmpty()) {
            Spacer(Modifier.height(6.dp))
            Text(
                text = "More like this",
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary
            )
            Spacer(Modifier.height(8.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                itemsIndexed(similar) { index, similarTrack ->
                    TrackCard(
                        track = similarTrack,
                        onClick = { player.playList(similar, index) }
                    )
                }
            }
        }

        Spacer(Modifier.height(28.dp))
    }

    if (showQueue) {
        ModalBottomSheet(
            onDismissRequest = { showQueue = false },
            containerColor = SurfaceTwo
        ) {
            Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                Text(
                    text = "Queue",
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary
                )
                Spacer(Modifier.height(10.dp))
                LazyColumn(modifier = Modifier.fillMaxWidth()) {
                    itemsIndexed(state.queue) { index, queueTrack ->
                        TrackRow(
                            track = queueTrack,
                            isPlayingNow = index == state.currentIndex,
                            isLiked = likedIds.contains(queueTrack.id),
                            onClick = {
                                player.playAt(index)
                                showQueue = false
                            },
                            onLike = { lib.toggleLike(queueTrack) },
                            trailing = {
                                TextButton(onClick = { player.removeFromQueue(index) }) {
                                    Text(text = "Remove", color = TextSecondary)
                                }
                            }
                        )
                    }
                }
            }
        }
    }

    if (showLyrics) {
        ModalBottomSheet(
            onDismissRequest = { showLyrics = false },
            containerColor = SurfaceTwo
        ) {
            LyricsSheet(lyrics = lyrics, positionMs = state.positionMs)
        }
    }

    if (showPlaylists) {
        ModalBottomSheet(
            onDismissRequest = { showPlaylists = false },
            containerColor = SurfaceTwo
        ) {
            AddToPlaylistSheet(
                library = lib,
                playlists = library.playlists.map { it.id to it.name },
                onPick = { playlistId ->
                    track?.let { lib.addToPlaylist(playlistId, it) }
                    showPlaylists = false
                },
                onClose = { showPlaylists = false }
            )
        }
    }
}

@Composable
private fun LyricsSheet(lyrics: Lyrics?, positionMs: Long) {
    Column(Modifier.padding(horizontal = 20.dp, vertical = 8.dp)) {
        Text(
            text = "Lyrics",
            style = MaterialTheme.typography.titleLarge,
            color = TextPrimary
        )
        Spacer(Modifier.height(12.dp))

        when (lyrics) {
            null -> Text(
                text = "Lyrics load ho rahe hain…",
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary
            )

            Lyrics.Instrumental -> Text(
                text = "Ye instrumental track hai, lyrics nahi hain.",
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary
            )

            Lyrics.NotFound -> Text(
                text = "Is track ke lyrics LRCLIB par nahi mile.",
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary
            )

            is Lyrics.Plain -> Text(
                text = lyrics.text,
                style = MaterialTheme.typography.bodyLarge,
                color = TextPrimary
            )

            is Lyrics.Synced -> {
                val activeIndex = lyrics.lines.indexOfLast { it.timeMs <= positionMs }
                val listState = rememberLazyListState()
                LaunchedEffect(activeIndex) {
                    if (activeIndex >= 0) listState.animateScrollToItem(activeIndex)
                }
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(360.dp)
                ) {
                    items(lyrics.lines) { line ->
                        val isActive = line == lyrics.lines.getOrNull(activeIndex)
                        Text(
                            text = line.text,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = if (isActive) FontWeight.Bold else FontWeight.Normal,
                            color = if (isActive) Violet else TextSecondary,
                            modifier = Modifier.padding(vertical = 7.dp)
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun AddToPlaylistSheet(
    library: LibraryViewModel,
    playlists: List<Pair<String, String>>,
    onPick: (String) -> Unit,
    onClose: () -> Unit
) {
    var newName by remember { mutableStateOf("") }

    Column(Modifier.padding(horizontal = 20.dp, vertical = 8.dp)) {
        Text(
            text = "Add to playlist",
            style = MaterialTheme.typography.titleLarge,
            color = TextPrimary
        )
        Spacer(Modifier.height(12.dp))

        if (playlists.isEmpty()) {
            Text(
                text = "Abhi koi playlist nahi hai. Neeche naam likh kar bana lein.",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary
            )
            Spacer(Modifier.height(8.dp))
        } else {
            LazyColumn(modifier = Modifier.height(200.dp)) {
                items(playlists) { entry ->
                    Text(
                        text = entry.second,
                        style = MaterialTheme.typography.bodyLarge,
                        color = TextPrimary,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onPick(entry.first) }
                            .padding(vertical = 12.dp)
                    )
                }
            }
        }

        Spacer(Modifier.height(10.dp))
        OutlinedTextField(
            value = newName,
            onValueChange = { newName = it },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            placeholder = { Text("New playlist ka naam", color = TextSecondary) },
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(10.dp))
        PillButton(
            text = "Create & add",
            onClick = {
                if (newName.isNotBlank()) {
                    val id = library.createPlaylist(newName)
                    onPick(id)
                    newName = ""
                }
            }
        )
        Spacer(Modifier.height(8.dp))
        TextButton(onClick = onClose) {
            Text(text = "Close", color = TextSecondary)
        }
        Spacer(Modifier.height(12.dp))
    }
}

@Composable
private fun rememberLyrics(track: Track?): Lyrics? {
    val app = LocalContext.current.applicationContext as DhunApplication
    var lyrics by remember(track?.id) { mutableStateOf<Lyrics?>(null) }

    LaunchedEffect(track?.id) {
        lyrics = null
        val current = track ?: return@LaunchedEffect
        lyrics = app.graph.lyrics.fetch(current)
    }
    return lyrics
}
