package com.dhun.music.ui.screens

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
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
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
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
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.Player
import androidx.core.graphics.drawable.toBitmap
import androidx.palette.graphics.Palette
import coil.compose.AsyncImage
import coil.imageLoader
import coil.request.ImageRequest
import coil.request.SuccessResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import com.dhun.music.data.model.Lyrics
import com.dhun.music.data.model.Track
import com.dhun.music.data.model.formatDuration
import com.dhun.music.playback.PlayerUiState
import com.dhun.music.ui.components.Artwork
import com.dhun.music.ui.components.DiscoverCard
import com.dhun.music.ui.components.PillButton
import com.dhun.music.ui.components.TrackRow
import com.dhun.music.ui.components.Waveform
import com.dhun.music.ui.components.rememberVm
import com.dhun.music.vm.LibraryViewModel
import com.dhun.music.vm.PlayerViewModel

@Composable
fun PlayerScreen(
    player: PlayerViewModel,
    lib: LibraryViewModel,
    onBack: () -> Unit,
    onOpenArtist: (String, String) -> Unit,
    onOpenAlbum: (String, String) -> Unit,
    onOpenFullscreenLyrics: () -> Unit,
    layout: String = "classic",
    modifier: Modifier = Modifier
) {
    val state by player.state.collectAsStateWithLifecycle()
    val library by lib.state.collectAsStateWithLifecycle()
    val similar by player.similar.collectAsStateWithLifecycle()
    val downloadEntries by player.downloadEntries.collectAsStateWithLifecycle()
    val fallbackOffer by player.fallbackOffer.collectAsStateWithLifecycle()
    val lyricsOffset by player.lyricsOffsetMs.collectAsStateWithLifecycle()
    val downloadProgress by player.downloadProgress.collectAsStateWithLifecycle()

    val track = state.currentTrack
    val likedIds = library.liked.map { it.id }.toSet()
    val downloadedIds = downloadEntries.map { it.track.id }.toSet()

    var showQueue by remember { mutableStateOf(false) }
    var showLyrics by remember { mutableStateOf(false) }
    var showPlaylists by remember { mutableStateOf(false) }

    val lyricsVm = rememberVm<com.dhun.music.vm.LyricsViewModel>()
    LaunchedEffect(track?.id) { lyricsVm.load(track) }
    val lyrics by lyricsVm.state.collectAsStateWithLifecycle()

    LaunchedEffect(track?.id) {
        track?.let { player.loadSimilar(it.id) }
    }

    if (track == null) {
        Column(
            modifier = modifier
                .fillMaxSize()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = "Abhi kuch play nahi ho raha",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = "Home, Explore ya Library se koi track chunein.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(16.dp))
            PillButton(text = "Back", onClick = onBack)
        }
        return
    }

    val liked = likedIds.contains(track.id)
    val downloaded = downloadedIds.contains(track.id)
    val progressForTrack = downloadProgress[track.id]

    val gestureModifier = Modifier.playerGestures(
        onSwipeLeft = { player.previous() },
        onSwipeRight = { player.next() },
        onSwipeUp = { showLyrics = true },
        onSwipeDown = onBack
    )

    when (layout) {
        "minimal" -> MinimalPlayer(
            track = track,
            state = state,
            liked = liked,
            player = player,
            lib = lib,
            onClose = onBack,
            onQueue = { showQueue = true },
            onLyrics = { showLyrics = true },
            gestureModifier = gestureModifier,
            modifier = modifier
        )

        "immersive" -> ImmersivePlayer(
            track = track,
            state = state,
            liked = liked,
            player = player,
            lib = lib,
            onClose = onBack,
            onQueue = { showQueue = true },
            onLyrics = { showLyrics = true },
            gestureModifier = gestureModifier,
            modifier = modifier
        )

        else -> ClassicPlayer(
            track = track,
            state = state,
            liked = liked,
            downloaded = downloaded,
            downloadProgress = progressForTrack,
            similar = similar,
            player = player,
            lib = lib,
            onClose = onBack,
            onOpenArtist = onOpenArtist,
            onOpenAlbum = onOpenAlbum,
            onQueue = { showQueue = true },
            onLyrics = { showLyrics = true },
            onPlaylists = { showPlaylists = true },
            gestureModifier = gestureModifier,
            modifier = modifier
        )
    }

    val offer = fallbackOffer
    if (offer != null) {
        ModalBottomSheet(
            onDismissRequest = { player.dismissFallback() },
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            Column(Modifier.padding(horizontal = 20.dp, vertical = 8.dp)) {
                Text(
                    text = "Ye track nahi chal raha",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "${offer.failed.title} · ${offer.failed.artist}" +
                        (offer.reason?.let { " (${it})" } ?: ""),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(14.dp))
                if (offer.alternative != null) {
                    Text(
                        text = "Wahi gaana ${offer.alternative.provider} par mila:",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "${offer.alternative.title} · ${offer.alternative.artist}",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        PillButton(text = "Play this", onClick = { player.acceptFallback() })
                        PillButton(
                            text = "Skip",
                            filled = false,
                            onClick = { player.skipFailedTrack() }
                        )
                    }
                } else {
                    Text(
                        text = "Doosre enabled sources par bhi yahi recording nahi mili. " +
                            "Alag recording apne aap nahi bajayenge.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        PillButton(text = "Skip track", onClick = { player.skipFailedTrack() })
                        PillButton(
                            text = "Close",
                            filled = false,
                            onClick = { player.dismissFallback() }
                        )
                    }
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }

    if (showQueue) {
        ModalBottomSheet(
            onDismissRequest = { showQueue = false },
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "Queue",
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = { player.clearQueue() }) {
                        Text(text = "Clear", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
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
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(
                                        onClick = { player.moveInQueue(index, index - 1) },
                                        enabled = index > 0
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.ArrowUpward,
                                            contentDescription = "Move up",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    IconButton(
                                        onClick = { player.moveInQueue(index, index + 1) },
                                        enabled = index < state.queue.lastIndex
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.ArrowDownward,
                                            contentDescription = "Move down",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    IconButton(onClick = { player.removeFromQueue(index) }) {
                                        Icon(
                                            imageVector = Icons.Rounded.Close,
                                            contentDescription = "Remove",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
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
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            LyricsSheet(
                lyrics = lyrics,
                positionMs = state.positionMs,
                offsetMs = lyricsOffset,
                onOffsetChange = { player.setLyricsOffset(it) },
                onSeek = { lineTime ->
                    player.seekTo((lineTime + lyricsOffset).coerceAtLeast(0L))
                },
                onFullscreen = {
                    showLyrics = false
                    onOpenFullscreenLyrics()
                }
            )
        }
    }

    if (showPlaylists) {
        ModalBottomSheet(
            onDismissRequest = { showPlaylists = false },
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            AddToPlaylistSheet(
                library = lib,
                playlists = library.playlists.map { it.id to it.name },
                onPick = { playlistId ->
                    track.let { lib.addToPlaylist(playlistId, it) }
                    showPlaylists = false
                },
                onClose = { showPlaylists = false }
            )
        }
    }
}

// ---------------------------------------------------------------- layouts

@Composable
private fun ClassicPlayer(
    track: Track,
    state: PlayerUiState,
    liked: Boolean,
    downloaded: Boolean,
    downloadProgress: Float?,
    similar: List<Track>,
    player: PlayerViewModel,
    lib: LibraryViewModel,
    onClose: () -> Unit,
    onOpenArtist: (String, String) -> Unit,
    onOpenAlbum: (String, String) -> Unit,
    onQueue: () -> Unit,
    onLyrics: () -> Unit,
    onPlaylists: () -> Unit,
    gestureModifier: Modifier,
    modifier: Modifier = Modifier
) {
    var dragFraction by remember { mutableStateOf<Float?>(null) }
    val durationMs = state.durationMs.coerceAtLeast(1L)
    val fraction = dragFraction ?: (state.positionMs.toFloat() / durationMs).coerceIn(0f, 1f)

    Column(
        modifier = modifier
            .fillMaxSize()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
    ) {
        PlayerTopBar(title = "Now playing", onClose = onClose)
        Spacer(Modifier.height(10.dp))

        val artworkColor = rememberArtworkPalette(track.imageUrl)
        AnimatedArtwork(
            url = track.imageUrl,
            accent = artworkColor,
            corner = 30.dp,
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .then(gestureModifier)
        )
        Spacer(Modifier.height(22.dp))

        TrackHeadline(track = track, onOpenArtist = onOpenArtist, onOpenAlbum = onOpenAlbum)
        Spacer(Modifier.height(14.dp))

        Waveform(
            fraction = fraction,
            modifier = Modifier
                .fillMaxWidth()
                .height(46.dp),
            activeColor = artworkColor
        )
        SeekSlider(
            fraction = fraction,
            durationMs = durationMs,
            accent = artworkColor,
            onDrag = { dragFraction = it },
            onCommit = {
                dragFraction?.let { player.seekTo((it * durationMs).toLong()) }
                dragFraction = null
            }
        )
        TimeRow(fraction = fraction, durationMs = durationMs)
        Spacer(Modifier.height(6.dp))

        ControlsRow(state = state, player = player, accent = artworkColor)
        Spacer(Modifier.height(8.dp))

        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = Icons.Rounded.VolumeUp,
                contentDescription = "Volume",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
            Spacer(Modifier.width(8.dp))
            Slider(
                value = state.volume,
                onValueChange = player::setVolume,
                colors = SliderDefaults.colors(
                    thumbColor = MaterialTheme.colorScheme.primary,
                    activeTrackColor = MaterialTheme.colorScheme.primary,
                    inactiveTrackColor = MaterialTheme.colorScheme.surfaceVariant
                ),
                modifier = Modifier.weight(1f)
            )
        }

        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item { PlayerChip(Icons.Rounded.Lyrics, "Lyrics", true, onLyrics) }
            item { PlayerChip(Icons.Rounded.QueueMusic, "Queue ${state.queue.size}", true, onQueue) }
            item {
                PlayerChip(
                    Icons.Rounded.Radio,
                    if (state.radioEnabled) "Radio on" else "Radio off",
                    state.radioEnabled,
                    { player.setRadioEnabled(!state.radioEnabled) }
                )
            }
            item { SpeedChip(state = state, player = player) }
            item { SleepChip(state = state, player = player) }
        }

        Spacer(Modifier.height(6.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            IconButton(onClick = {
                if (downloaded) player.removeDownload(track.id) else player.download(track)
            }) {
                when {
                    downloadProgress != null -> Text(
                        text = "${(downloadProgress * 100).toInt()}%",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )

                    downloaded -> Icon(
                        imageVector = Icons.Rounded.DownloadDone,
                        contentDescription = "Remove download",
                        tint = MaterialTheme.colorScheme.primary
                    )

                    else -> Icon(
                        imageVector = Icons.Rounded.Download,
                        contentDescription = "Download for offline",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            IconButton(onClick = { lib.toggleLike(track) }) {
                Icon(
                    imageVector = if (liked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                    contentDescription = "Like",
                    tint = if (liked) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }
                )
            }
            IconButton(onClick = onPlaylists) {
                Icon(
                    imageVector = Icons.Rounded.PlaylistAdd,
                    contentDescription = "Add to playlist",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        if (similar.isNotEmpty()) {
            Spacer(Modifier.height(10.dp))
            Text(
                text = "More like this",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(Modifier.height(10.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                itemsIndexed(similar) { index, similarTrack ->
                    DiscoverCard(
                        track = similarTrack,
                        onClick = { player.playList(similar, index) },
                        width = 168.dp,
                        height = 126.dp
                    )
                }
            }
        }

        Spacer(Modifier.height(28.dp))
    }
}

@Composable
private fun MinimalPlayer(
    track: Track,
    state: PlayerUiState,
    liked: Boolean,
    player: PlayerViewModel,
    lib: LibraryViewModel,
    onClose: () -> Unit,
    onQueue: () -> Unit,
    onLyrics: () -> Unit,
    gestureModifier: Modifier,
    modifier: Modifier = Modifier
) {
    var dragFraction by remember { mutableStateOf<Float?>(null) }
    val durationMs = state.durationMs.coerceAtLeast(1L)
    val fraction = dragFraction ?: (state.positionMs.toFloat() / durationMs).coerceIn(0f, 1f)

    Column(
        modifier = modifier
            .fillMaxSize()
            .navigationBarsPadding()
            .padding(horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        PlayerTopBar(title = "Minimal", onClose = onClose)
        Spacer(Modifier.weight(0.4f))
        Artwork(
            url = track.imageUrl,
            size = 240.dp,
            corner = 28.dp,
            modifier = Modifier
                .fillMaxWidth(0.78f)
                .aspectRatio(1f)
                .then(gestureModifier)
        )
        Spacer(Modifier.height(24.dp))
        Text(
            text = track.title,
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
        Text(
            text = track.artist,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.height(20.dp))
        SeekSlider(
            fraction = fraction,
            durationMs = durationMs,
            onDrag = { dragFraction = it },
            onCommit = {
                dragFraction?.let { player.seekTo((it * durationMs).toLong()) }
                dragFraction = null
            }
        )
        TimeRow(fraction = fraction, durationMs = durationMs)
        Spacer(Modifier.height(14.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            IconButton(onClick = player::previous) {
                Icon(
                    imageVector = Icons.Rounded.SkipPrevious,
                    contentDescription = "Previous",
                    tint = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.size(34.dp)
                )
            }
            Box(
                modifier = Modifier
                    .size(66.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary)
                    .clickable { player.toggle() },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (state.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = if (state.isPlaying) "Pause" else "Play",
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(34.dp)
                )
            }
            IconButton(onClick = player::next) {
                Icon(
                    imageVector = Icons.Rounded.SkipNext,
                    contentDescription = "Next",
                    tint = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.size(34.dp)
                )
            }
        }
        Spacer(Modifier.height(10.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            item { PlayerChip(Icons.Rounded.Lyrics, "Lyrics", true, onLyrics) }
            item { PlayerChip(Icons.Rounded.QueueMusic, "Queue", true, onQueue) }
            item {
                PlayerChip(
                    Icons.Rounded.Favorite,
                    if (liked) "Liked" else "Like",
                    liked,
                    { lib.toggleLike(track) }
                )
            }
            item { SpeedChip(state = state, player = player) }
            item { SleepChip(state = state, player = player) }
        }
        Spacer(Modifier.weight(0.6f))
    }
}

@Composable
private fun ImmersivePlayer(
    track: Track,
    state: PlayerUiState,
    liked: Boolean,
    player: PlayerViewModel,
    lib: LibraryViewModel,
    onClose: () -> Unit,
    onQueue: () -> Unit,
    onLyrics: () -> Unit,
    gestureModifier: Modifier,
    modifier: Modifier = Modifier
) {
    var dragFraction by remember { mutableStateOf<Float?>(null) }
    val durationMs = state.durationMs.coerceAtLeast(1L)
    val fraction = dragFraction ?: (state.positionMs.toFloat() / durationMs).coerceIn(0f, 1f)

    Box(modifier = modifier.fillMaxSize()) {
        if (track.imageUrl.isNotBlank()) {
            AsyncImage(
                model = track.imageUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.surfaceVariant)
            )
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color.Black.copy(alpha = 0.55f),
                            Color.Black.copy(alpha = 0.25f),
                            Color.Black.copy(alpha = 0.92f)
                        )
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp)
                .then(gestureModifier),
            verticalArrangement = Arrangement.Bottom
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onClose) {
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowDown,
                        contentDescription = "Minimise",
                        tint = Color.White
                    )
                }
                Text(
                    text = "Immersive",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.7f),
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.width(48.dp))
            }

            Spacer(Modifier.height(20.dp))
            Text(
                text = track.title,
                style = MaterialTheme.typography.headlineMedium,
                color = Color.White,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = track.artist,
                style = MaterialTheme.typography.bodyLarge,
                color = Color.White.copy(alpha = 0.75f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(18.dp))

            Waveform(
                fraction = fraction,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
            )
            Slider(
                value = fraction,
                onValueChange = { dragFraction = it },
                onValueChangeFinished = {
                    dragFraction?.let { player.seekTo((it * durationMs).toLong()) }
                    dragFraction = null
                },
                colors = SliderDefaults.colors(
                    thumbColor = Color.White,
                    activeTrackColor = Color.White,
                    inactiveTrackColor = Color.White.copy(alpha = 0.25f)
                ),
                modifier = Modifier.fillMaxWidth()
            )
            Row(Modifier.fillMaxWidth()) {
                Text(
                    text = formatDuration((fraction * durationMs).toLong()),
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.7f)
                )
                Spacer(Modifier.weight(1f))
                Text(
                    text = formatDuration(durationMs),
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.7f)
                )
            }

            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                IconButton(onClick = { player.setShuffle(!state.shuffle) }) {
                    Icon(
                        imageVector = Icons.Rounded.Shuffle,
                        contentDescription = "Shuffle",
                        tint = if (state.shuffle) MaterialTheme.colorScheme.primary else Color.White
                    )
                }
                IconButton(onClick = player::previous) {
                    Icon(
                        imageVector = Icons.Rounded.SkipPrevious,
                        contentDescription = "Previous",
                        tint = Color.White,
                        modifier = Modifier.size(36.dp)
                    )
                }
                Box(
                    modifier = Modifier
                        .size(76.dp)
                        .clip(CircleShape)
                        .background(Color.White)
                        .clickable { player.toggle() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (state.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = if (state.isPlaying) "Pause" else "Play",
                        tint = Color.Black,
                        modifier = Modifier.size(38.dp)
                    )
                }
                IconButton(onClick = player::next) {
                    Icon(
                        imageVector = Icons.Rounded.SkipNext,
                        contentDescription = "Next",
                        tint = Color.White,
                        modifier = Modifier.size(36.dp)
                    )
                }
                IconButton(onClick = player::cycleRepeat) {
                    Icon(
                        imageVector = if (state.repeatMode == Player.REPEAT_MODE_ONE) {
                            Icons.Rounded.RepeatOne
                        } else {
                            Icons.Rounded.Repeat
                        },
                        contentDescription = "Repeat",
                        tint = if (state.repeatMode == Player.REPEAT_MODE_OFF) {
                            Color.White.copy(alpha = 0.6f)
                        } else {
                            MaterialTheme.colorScheme.primary
                        }
                    )
                }
            }

            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item { PlayerChip(Icons.Rounded.Lyrics, "Lyrics", true, onLyrics) }
                item { PlayerChip(Icons.Rounded.QueueMusic, "Queue", true, onQueue) }
                item {
                    PlayerChip(
                        Icons.Rounded.Favorite,
                        if (liked) "Liked" else "Like",
                        liked,
                        { lib.toggleLike(track) }
                    )
                }
                item { SpeedChip(state = state, player = player) }
                item { SleepChip(state = state, player = player) }
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

// ---------------------------------------------------------------- shared bits

@Composable
private fun PlayerTopBar(title: String, onClose: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onClose) {
            Icon(
                imageVector = Icons.Rounded.KeyboardArrowDown,
                contentDescription = "Close player",
                tint = MaterialTheme.colorScheme.onBackground
            )
        }
        Text(
            text = title,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.width(48.dp))
    }
}

@Composable
private fun TrackHeadline(
    track: Track,
    onOpenArtist: (String, String) -> Unit,
    onOpenAlbum: (String, String) -> Unit
) {
    Column {
        Text(
            text = track.title,
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = track.artist,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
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
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = track.album,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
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
}

@Composable
private fun SeekSlider(
    fraction: Float,
    durationMs: Long,
    onDrag: (Float) -> Unit,
    onCommit: () -> Unit,
    accent: Color = Color.Unspecified
) {
    val tint = if (accent == Color.Unspecified) MaterialTheme.colorScheme.primary else accent
    Slider(
        value = fraction,
        onValueChange = onDrag,
        onValueChangeFinished = onCommit,
        colors = SliderDefaults.colors(
            thumbColor = tint,
            activeTrackColor = tint,
            inactiveTrackColor = MaterialTheme.colorScheme.surfaceVariant
        ),
        modifier = Modifier.fillMaxWidth()
    )
}

@Composable
private fun TimeRow(fraction: Float, durationMs: Long) {
    Row(Modifier.fillMaxWidth()) {
        Text(
            text = formatDuration((fraction * durationMs).toLong()),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.weight(1f))
        Text(
            text = formatDuration(durationMs),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun ControlsRow(
    state: PlayerUiState,
    player: PlayerViewModel,
    accent: Color = Color.Unspecified
) {
    val tint = if (accent == Color.Unspecified) MaterialTheme.colorScheme.primary else accent
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        IconButton(onClick = { player.setShuffle(!state.shuffle) }) {
            Icon(
                imageVector = Icons.Rounded.Shuffle,
                contentDescription = "Shuffle",
                tint = if (state.shuffle) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                }
            )
        }
        IconButton(onClick = player::previous) {
            Icon(
                imageVector = Icons.Rounded.SkipPrevious,
                contentDescription = "Previous",
                tint = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.size(36.dp)
            )
        }
        Box(
            modifier = Modifier
                .size(72.dp)
                .clip(CircleShape)
                .background(tint)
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
                tint = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.size(36.dp)
            )
        }
        IconButton(onClick = player::cycleRepeat) {
            Icon(
                imageVector = if (state.repeatMode == Player.REPEAT_MODE_ONE) {
                    Icons.Rounded.RepeatOne
                } else {
                    Icons.Rounded.Repeat
                },
                contentDescription = "Repeat",
                tint = if (state.repeatMode == Player.REPEAT_MODE_OFF) {
                    MaterialTheme.colorScheme.onSurfaceVariant
                } else {
                    MaterialTheme.colorScheme.primary
                }
            )
        }
    }
}

@Composable
private fun PlayerChip(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    active: Boolean,
    onClick: () -> Unit
) {
    Surface(
        color = if (active) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceVariant
        },
        shape = CircleShape,
        modifier = Modifier
            .clip(CircleShape)
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (active) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                modifier = Modifier.size(16.dp)
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = if (active) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                }
            )
        }
    }
}

/** Swipe left/right = track change, up = lyrics, down = minimise. */
private fun Modifier.playerGestures(
    onSwipeLeft: () -> Unit,
    onSwipeRight: () -> Unit,
    onSwipeUp: () -> Unit,
    onSwipeDown: () -> Unit
): Modifier = this.pointerInput(Unit) {
    var totalX = 0f
    var totalY = 0f
    detectDragGestures(
        onDragStart = {
            totalX = 0f
            totalY = 0f
        },
        onDragEnd = {
            val threshold = 140f
            val horizontal = kotlin.math.abs(totalX) > kotlin.math.abs(totalY)
            when {
                horizontal && totalX > threshold -> onSwipeRight()
                horizontal && totalX < -threshold -> onSwipeLeft()
                !horizontal && totalY > threshold -> onSwipeDown()
                !horizontal && totalY < -threshold -> onSwipeUp()
            }
        },
        onDrag = { change, amount ->
            change.consume()
            totalX += amount.x
            totalY += amount.y
        }
    )
}

@Composable
private fun rememberArtworkPalette(url: String): Color {
    val context = LocalContext.current
    var color by remember(url) { mutableStateOf(Color.Unspecified) }

    LaunchedEffect(url) {
        if (url.isBlank()) return@LaunchedEffect
        runCatching {
            val request = ImageRequest.Builder(context).data(url).build()
            val result = context.imageLoader.execute(request)
            val bitmap = (result as? SuccessResult)?.drawable?.toBitmap()
            if (bitmap != null) {
                val palette = withContext(Dispatchers.Default) { Palette.from(bitmap).generate() }
                val picked = palette.getVibrantColor(0).takeIf { it != 0 }
                    ?: palette.getDominantColor(0).takeIf { it != 0 }
                    ?: palette.getMutedColor(0).takeIf { it != 0 }
                if (picked != null) color = Color(picked)
            }
        }
    }
    return color
}

/** Album canvas: the artwork slowly breathes (Ken Burns) inside a coloured frame. */
@Composable
private fun AnimatedArtwork(
    url: String,
    accent: Color,
    corner: Dp,
    modifier: Modifier = Modifier
) {
    val frameColor = if (accent == Color.Unspecified) {
        MaterialTheme.colorScheme.surfaceVariant
    } else {
        accent
    }
    val transition = rememberInfiniteTransition(label = "albumCanvas")
    val scale by transition.animateFloat(
        initialValue = 1f,
        targetValue = 1.09f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 12000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "scale"
    )
    val drift by transition.animateFloat(
        initialValue = -8f,
        targetValue = 8f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 15000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "drift"
    )

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(corner))
            .background(
                Brush.linearGradient(
                    listOf(frameColor.copy(alpha = 0.55f), MaterialTheme.colorScheme.surfaceVariant)
                )
            )
    ) {
        if (url.isNotBlank()) {
            AsyncImage(
                model = url,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                        translationX = drift
                    }
            )
        }
    }
}

private fun speedLabel(speed: Float): String {
    val rounded = kotlin.math.round(speed * 100f) / 100f
    return if (rounded == rounded.toInt().toFloat()) "${rounded.toInt()}x" else "${rounded}x"
}

private fun sleepLabel(state: PlayerUiState): String = when {
    state.sleepEndOfTrack -> "Sleep: track end"
    state.sleepRemainingSec > 0 ->
        "Sleep ${state.sleepRemainingSec / 60}:${"%02d".format(state.sleepRemainingSec % 60)}"
    else -> "Sleep"
}

@Composable
private fun SpeedChip(state: PlayerUiState, player: PlayerViewModel) {
    var show by remember { mutableStateOf(false) }
    PlayerChip(
        icon = Icons.Rounded.Speed,
        label = speedLabel(state.playbackSpeed),
        active = state.playbackSpeed != 1f,
        onClick = { show = true }
    )
    if (show) {
        SpeedSheet(
            current = state.playbackSpeed,
            onPick = {
                player.setPlaybackSpeed(it)
                show = false
            },
            onClose = { show = false }
        )
    }
}

@Composable
private fun SleepChip(state: PlayerUiState, player: PlayerViewModel) {
    var show by remember { mutableStateOf(false) }
    PlayerChip(
        icon = Icons.Rounded.Bedtime,
        label = sleepLabel(state),
        active = state.sleepRemainingSec > 0 || state.sleepEndOfTrack,
        onClick = { show = true }
    )
    if (show) {
        SleepSheet(
            state = state,
            onPick = {
                player.startSleepTimer(it)
                show = false
            },
            onEndOfTrack = {
                player.stopAfterCurrentTrack()
                show = false
            },
            onCancel = {
                player.cancelSleepTimer()
                show = false
            },
            onClose = { show = false }
        )
    }
}

@Composable
private fun SpeedSheet(current: Float, onPick: (Float) -> Unit, onClose: () -> Unit) {
    ModalBottomSheet(
        onDismissRequest = onClose,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(Modifier.padding(horizontal = 20.dp, vertical = 8.dp)) {
            Text(
                text = "Playback speed",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(Modifier.height(8.dp))
            listOf(0.5f, 0.75f, 1f, 1.25f, 1.5f, 1.75f, 2f).forEach { speed ->
                val selected = kotlin.math.abs(speed - current) < 0.01f
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { onPick(speed) }
                        .padding(horizontal = 8.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = speedLabel(speed),
                        style = MaterialTheme.typography.titleMedium,
                        color = if (selected) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        },
                        modifier = Modifier.weight(1f)
                    )
                    if (selected) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
        }
    }
}

@Composable
private fun SleepSheet(
    state: PlayerUiState,
    onPick: (Int) -> Unit,
    onEndOfTrack: () -> Unit,
    onCancel: () -> Unit,
    onClose: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onClose,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(Modifier.padding(horizontal = 20.dp, vertical = 8.dp)) {
            Text(
                text = "Sleep timer",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            if (state.sleepRemainingSec > 0) {
                Text(
                    text = "Bacha hua: ${state.sleepRemainingSec / 60} min ${state.sleepRemainingSec % 60} sec",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            if (state.sleepEndOfTrack) {
                Text(
                    text = "Current track khatam hote hi playback ruk jayega.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Spacer(Modifier.height(10.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(listOf(5, 10, 15, 30, 45, 60)) { minutes ->
                    PlayerChip(
                        icon = Icons.Rounded.Bedtime,
                        label = "$minutes min",
                        active = false,
                        onClick = { onPick(minutes) }
                    )
                }
            }
            Spacer(Modifier.height(14.dp))
            Text(
                text = "Stop after current track",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .clickable(onClick = onEndOfTrack)
                    .padding(vertical = 12.dp, horizontal = 8.dp)
            )
            Text(
                text = "Turn off timer",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .clickable(onClick = onCancel)
                    .padding(vertical = 12.dp, horizontal = 8.dp)
            )
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun LyricsSheet(
    lyrics: Lyrics?,
    positionMs: Long,
    offsetMs: Int,
    onOffsetChange: (Int) -> Unit,
    onSeek: (Long) -> Unit,
    onFullscreen: () -> Unit
) {
    val effectivePosition = (positionMs - offsetMs).coerceAtLeast(0L)
    val primary = MaterialTheme.colorScheme.primary
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    val strong = MaterialTheme.colorScheme.onSurface

    Column(Modifier.padding(horizontal = 20.dp, vertical = 8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "Lyrics",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = if (offsetMs == 0) "offset 0.0s" else "offset ${"%.1f".format(offsetMs / 1000f)}s",
                style = MaterialTheme.typography.labelSmall,
                color = if (offsetMs == 0) muted else primary
            )
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = { onOffsetChange(offsetMs - 500) }) {
                Text(text = "-0.5s", color = primary)
            }
            TextButton(onClick = { onOffsetChange(offsetMs + 500) }) {
                Text(text = "+0.5s", color = primary)
            }
            TextButton(onClick = { onOffsetChange(0) }) {
                Text(text = "Reset", color = muted)
            }
            Spacer(Modifier.weight(1f))
            TextButton(onClick = onFullscreen) {
                Text(text = "Fullscreen", color = primary)
            }
        }
        Text(
            text = "Kisi bhi line par tap karein to wahan se playback shuru hogi.",
            style = MaterialTheme.typography.labelSmall,
            color = muted
        )
        Spacer(Modifier.height(10.dp))

        when (lyrics) {
            null -> Text(
                text = "Lyrics load ho rahe hain…",
                style = MaterialTheme.typography.bodyMedium,
                color = muted
            )

            Lyrics.Instrumental -> Text(
                text = "Ye instrumental track hai, lyrics nahi hain.",
                style = MaterialTheme.typography.bodyMedium,
                color = muted
            )

            Lyrics.NotFound -> Text(
                text = "Is track ke lyrics LRCLIB par nahi mile.",
                style = MaterialTheme.typography.bodyMedium,
                color = muted
            )

            is Lyrics.Plain -> Text(
                text = lyrics.text,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface
            )

            is Lyrics.Synced -> {
                val activeIndex = lyrics.lines.indexOfLast { it.timeMs <= effectivePosition }
                val listState = rememberLazyListState()
                LaunchedEffect(activeIndex) {
                    if (activeIndex >= 0) listState.animateScrollToItem(activeIndex)
                }
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(380.dp)
                ) {
                    items(lyrics.lines) { line ->
                        val isActive = line == lyrics.lines.getOrNull(activeIndex)
                        val styled = buildAnnotatedString {
                            if (line.words.isEmpty()) {
                                withStyle(
                                    SpanStyle(
                                        color = if (isActive) primary else muted,
                                        fontWeight = if (isActive) FontWeight.Bold else FontWeight.Normal
                                    )
                                ) { append(line.text) }
                            } else {
                                line.words.forEach { word ->
                                    val reached = word.timeMs <= effectivePosition
                                    withStyle(
                                        SpanStyle(
                                            color = when {
                                                reached && isActive -> primary
                                                reached -> strong
                                                else -> muted
                                            },
                                            fontWeight = if (reached && isActive) {
                                                FontWeight.Bold
                                            } else {
                                                FontWeight.Normal
                                            }
                                        )
                                    ) { append(word.text) }
                                }
                            }
                        }
                        Text(
                            text = styled,
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onSeek(line.timeMs) }
                                .padding(vertical = 7.dp, horizontal = 4.dp)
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
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(Modifier.height(12.dp))

        if (playlists.isEmpty()) {
            Text(
                text = "Abhi koi playlist nahi hai. Neeche naam likh kar bana lein.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(8.dp))
        } else {
            LazyColumn(modifier = Modifier.height(200.dp)) {
                items(playlists) { entry ->
                    Text(
                        text = entry.second,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface,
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
            shape = RoundedCornerShape(16.dp),
            placeholder = { Text("New playlist ka naam") },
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
            Text(text = "Close", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(Modifier.height(12.dp))
    }
}

