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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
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
import com.dhun.music.ui.components.rememberVm
import com.dhun.music.vm.LibraryBrowserViewModel
import com.dhun.music.vm.LibraryViewModel
import com.dhun.music.vm.PlayerViewModel
import kotlinx.coroutines.launch

private data class Station(
    val title: String,
    val subtitle: String,
    val colors: List<Color>
)

@Composable
fun RadioScreen(
    player: PlayerViewModel,
    lib: LibraryViewModel,
    modifier: Modifier = Modifier
) {
    val library by lib.state.collectAsStateWithLifecycle()
    val browser = rememberVm<LibraryBrowserViewModel>()
    val local by browser.state.collectAsStateWithLifecycle()
    val mostPlayed by browser.mostPlayed.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()

    val supermix: List<Track> = (library.liked + local.tracks + mostPlayed)
        .distinctBy { "${it.provider}|${it.id}" }

    val stations = buildList {
        if (supermix.isNotEmpty()) {
            add(Station("Supermix", "${supermix.size} tracks · sab mila kar", listOf(Color(0xFF2B5876), Color(0xFF4E4376))))
        }
        if (library.liked.isNotEmpty()) {
            add(Station("Liked music", "${library.liked.size} tracks", listOf(Color(0xFF8E2DE2), Color(0xFFE44D8B))))
        }
        if (mostPlayed.isNotEmpty()) {
            add(Station("Most played", "${mostPlayed.size} tracks", listOf(Color(0xFFB24592), Color(0xFFF15F79))))
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        Text(
            text = "Radio",
            style = MaterialTheme.typography.displaySmall,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.padding(start = 20.dp, top = 12.dp, bottom = 8.dp)
        )

        if (stations.isEmpty() && local.genres.isEmpty()) {
            EmptyState(
                title = "Radio ke liye data chahiye",
                subtitle = "Kuch gaane play karein ya liked karein — phir yahan mixes banengi."
            )
            return@Column
        }

        LazyColumn(contentPadding = PaddingValues(bottom = 24.dp)) {
            if (stations.isNotEmpty()) {
                item {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 20.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(stations) { station ->
                            Box(
                                modifier = Modifier
                                    .width(170.dp)
                                    .height(110.dp)
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(Brush.linearGradient(station.colors))
                                    .clickable {
                                        val tracks = when (station.title) {
                                            "Liked music" -> library.liked
                                            "Most played" -> mostPlayed
                                            else -> supermix
                                        }
                                        if (tracks.isNotEmpty()) player.playList(tracks, 0)
                                    }
                                    .padding(14.dp)
                            ) {
                                Text(
                                    text = station.title,
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    modifier = Modifier.align(Alignment.TopStart)
                                )
                                Text(
                                    text = station.subtitle,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White.copy(alpha = 0.85f),
                                    modifier = Modifier.align(Alignment.BottomStart)
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(16.dp))
                }
            }

            if (local.genres.isNotEmpty()) {
                item {
                    Text(
                        text = "Your mixes",
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.padding(start = 20.dp, bottom = 8.dp)
                    )
                }
                item {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 20.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(local.genres.take(10)) { genre ->
                            val cover = local.tracks.firstOrNull()?.imageUrl.orEmpty()
                            Column(
                                modifier = Modifier
                                    .width(150.dp)
                                    .clickable {
                                        scope.launch {
                                            val tracks = browser.tracksForGenre(genre.second)
                                            if (tracks.isNotEmpty()) player.playList(tracks, 0)
                                        }
                                    }
                            ) {
                                Box {
                                    Artwork(url = cover, size = 150.dp, corner = 16.dp)
                                    Box(
                                        modifier = Modifier
                                            .width(150.dp)
                                            .height(150.dp)
                                            .clip(RoundedCornerShape(16.dp))
                                            .background(
                                                Brush.verticalGradient(
                                                    listOf(Color.Transparent, Color.Black.copy(alpha = 0.75f))
                                                )
                                            )
                                    )
                                    Text(
                                        text = "My Mix",
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White,
                                        modifier = Modifier
                                            .align(Alignment.BottomStart)
                                            .padding(10.dp)
                                    )
                                }
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = genre.first,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onBackground,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
