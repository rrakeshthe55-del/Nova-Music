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
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dhun.music.ui.components.DiscoverCard
import com.dhun.music.ui.components.PillButton
import com.dhun.music.ui.components.SectionHeader
import com.dhun.music.ui.components.TrackRow
import com.dhun.music.ui.theme.NovaOrange
import com.dhun.music.vm.HomeViewModel
import com.dhun.music.vm.LibraryViewModel
import com.dhun.music.vm.PlayerViewModel
import java.util.Calendar

@Composable
fun HomeScreen(
    vm: HomeViewModel,
    player: PlayerViewModel,
    lib: LibraryViewModel,
    onOpenSettings: () -> Unit,
    onOpenSearch: () -> Unit,
    modifier: Modifier = Modifier
) {
    val state by vm.state.collectAsStateWithLifecycle()
    val library by lib.state.collectAsStateWithLifecycle()
    val playerState by player.state.collectAsStateWithLifecycle()
    val likedIds = library.liked.map { it.id }.toSet()

    Column(modifier = modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, end = 8.dp, top = 10.dp),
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

        when {
            state.loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = NovaOrange)
            }

            state.error != null -> Column(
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
                if (state.needsClientId) {
                    PillButton(text = "Add Jamendo client id", onClick = onOpenSettings)
                    Spacer(Modifier.height(10.dp))
                }
                PillButton(text = "Try again", onClick = vm::load)
            }

            else -> LazyColumn(contentPadding = PaddingValues(top = 12.dp, bottom = 16.dp)) {
                itemsIndexed(state.rows) { rowIndex, row ->
                    SectionHeader(title = row.title)

                    if (rowIndex == 0) {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 20.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            itemsIndexed(row.tracks) { index, track ->
                                DiscoverCard(
                                    track = track,
                                    onClick = { player.playList(row.tracks, index) }
                                )
                            }
                        }
                    } else {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 20.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            itemsIndexed(row.tracks) { index, track ->
                                DiscoverCard(
                                    track = track,
                                    onClick = { player.playList(row.tracks, index) },
                                    width = 172.dp,
                                    height = 130.dp
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                }

                if (library.liked.isNotEmpty()) {
                    item {
                        SectionHeader(title = "Your liked songs")
                        Column {
                            library.liked.take(4).forEachIndexed { index, track ->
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
            }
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
