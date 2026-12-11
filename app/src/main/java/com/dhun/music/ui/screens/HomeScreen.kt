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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dhun.music.data.model.Track
import com.dhun.music.ui.components.Artwork
import com.dhun.music.ui.components.DiscoverCard
import com.dhun.music.ui.components.PillButton
import com.dhun.music.ui.components.SectionHeader
import com.dhun.music.ui.components.TrackMenu
import com.dhun.music.ui.components.TrackRow
import com.dhun.music.ui.theme.blurRadiusFromPercent
import com.dhun.music.ui.theme.novaBlur
import com.dhun.music.vm.HomeViewModel
import com.dhun.music.vm.LibraryViewModel
import com.dhun.music.vm.PlayerViewModel
import java.util.Calendar

@Composable
fun HomeScreen(
    vm: HomeViewModel,
    player: PlayerViewModel,
    lib: LibraryViewModel,
    blurPercent: Int,
    onOpenSettings: () -> Unit,
    onOpenSearch: () -> Unit,
    onOpenDownloads: () -> Unit,
    modifier: Modifier = Modifier
) {
    val state by vm.state.collectAsStateWithLifecycle()
    val library by lib.state.collectAsStateWithLifecycle()
    val playerState by player.state.collectAsStateWithLifecycle()
    val likedIds = library.liked.map { it.id }.toSet()
    val heroImage = state.recent.firstOrNull()?.imageUrl ?: state.trending.firstOrNull()?.imageUrl.orEmpty()

    Column(modifier = modifier.fillMaxSize()) {
        Box {
            if (heroImage.isNotBlank() && blurPercent > 0) {
                Artwork(
                    url = heroImage,
                    size = 220.dp,
                    corner = 0.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(220.dp)
                        .novaBlur(blurRadiusFromPercent(blurPercent))
                )
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 20.dp, end = 8.dp, top = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        text = "Nova",
                        style = MaterialTheme.typography.displaySmall,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = greeting(),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onOpenSearch) {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = "Search",
                        tint = MaterialTheme.colorScheme.onBackground
                    )
                }
                IconButton(onClick = onOpenSettings) {
                    Icon(
                        imageVector = Icons.Rounded.Settings,
                        contentDescription = "Settings",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        Surface(
            color = MaterialTheme.colorScheme.surface,
            shape = CircleShape,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 6.dp)
                .clip(CircleShape)
                .clickable(onClick = onOpenSearch)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    text = "Songs, artists, moods",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        when {
            state.loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
            }

            state.error != null && state.trending.isEmpty() && state.recent.isEmpty() -> Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = state.error ?: "",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(16.dp))
                if (state.needsKey) {
                    PillButton(text = "Add Jamendo client id", onClick = onOpenSettings)
                    Spacer(Modifier.height(10.dp))
                }
                PillButton(text = "Try again", onClick = vm::load)
            }

            else -> LazyColumn(contentPadding = PaddingValues(top = 8.dp, bottom = 16.dp)) {
                if (state.recent.isNotEmpty()) {
                    item { SectionHeader(title = "Continue listening") }
                    item {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 20.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            itemsIndexed(state.recent) { index, track ->
                                RecentCard(
                                    track = track,
                                    onClick = { player.playList(state.recent, index) }
                                )
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                    }
                }

                if (state.trending.isNotEmpty()) {
                    item { SectionHeader(title = "Trending now") }
                    item {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 20.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            itemsIndexed(state.trending) { index, track ->
                                DiscoverCard(
                                    track = track,
                                    onClick = { player.playList(state.trending, index) }
                                )
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                    }
                }

                if (state.newReleases.isNotEmpty()) {
                    item { SectionHeader(title = "New releases") }
                    item {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 20.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            itemsIndexed(state.newReleases) { index, track ->
                                DiscoverCard(
                                    track = track,
                                    onClick = { player.playList(state.newReleases, index) },
                                    width = 172.dp,
                                    height = 130.dp
                                )
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                    }
                }

                itemsIndexed(state.sections) { _, section ->
                    SectionHeader(title = section.title)
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 20.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        itemsIndexed(section.tracks) { index, track ->
                            DiscoverCard(
                                track = track,
                                onClick = { player.playList(section.tracks, index) },
                                width = 168.dp,
                                height = 126.dp
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                }

                if (library.liked.isNotEmpty()) {
                    item { SectionHeader(title = "Favorites") }
                    item {
                        Column {
                            library.liked.take(4).forEachIndexed { index, track ->
                                TrackRow(
                                    track = track,
                                    isPlayingNow = playerState.currentTrack?.id == track.id,
                                    isLiked = likedIds.contains(track.id),
                                    onClick = { player.playList(library.liked, index) },
                                    onLike = { lib.toggleLike(track) },
                                    trailing = {
                                        TrackMenu(
                                            onPlayNext = { player.playNext(track) },
                                            onAddToQueue = { player.addToQueue(track) },
                                            onLike = { lib.toggleLike(track) }
                                        )
                                    }
                                )
                            }
                        }
                    }
                }

                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 10.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surface)
                            .clickable(onClick = onOpenDownloads)
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Download,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(12.dp))
                        Text(
                            text = "Downloads — offline sunne ke liye",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RecentCard(track: Track, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .width(210.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surface)
            .clickable(onClick = onClick)
            .padding(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Artwork(url = track.imageUrl, size = 48.dp, corner = 24.dp)
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = track.title,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = track.provider.ifBlank { track.artist },
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

private fun greeting(): String {
    val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
    return when {
        hour < 5 -> "Late night session"
        hour < 12 -> "Good morning"
        hour < 17 -> "Good afternoon"
        hour < 21 -> "Good evening"
        else -> "Good night"
    }
}
