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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dhun.music.ui.components.rememberVm
import com.dhun.music.vm.ExploreViewModel
import com.dhun.music.vm.PlayerViewModel

private data class Mood(
    val label: String,
    val query: String,
    val colors: List<Color>
)

private val moods = listOf(
    Mood("Chill", "chillout", listOf(Color(0xFF3A6EA5), Color(0xFF7FB3D5))),
    Mood("Commute", "pop", listOf(Color(0xFFC9A227), Color(0xFFF2D06B))),
    Mood("Energize", "energetic", listOf(Color(0xFFB8860B), Color(0xFFF5C542))),
    Mood("Feel good", "happy", listOf(Color(0xFF3FA34D), Color(0xFF9BD770))),
    Mood("Focus", "ambient", listOf(Color(0xFF5C5C66), Color(0xFFA9A9B3))),
    Mood("Gaming", "electronic", listOf(Color(0xFF4A4A55), Color(0xFF8C8C99))),
    Mood("Party", "dance", listOf(Color(0xFF6A3FA0), Color(0xFFB388EB))),
    Mood("Romance", "love", listOf(Color(0xFF9B1B30), Color(0xFFE86A7A))),
    Mood("Sad", "sad", listOf(Color(0xFF4A4E57), Color(0xFF8D93A1))),
    Mood("Sleep", "ambient sleep", listOf(Color(0xFF1F3A5F), Color(0xFF4A6FA5))),
    Mood("Workout", "rock", listOf(Color(0xFFB33A3A), Color(0xFFE07A5F))),
    Mood("Acoustic", "acoustic", listOf(Color(0xFF8A6A3A), Color(0xFFD9B382)))
)

@Composable
fun ExploreScreen(
    player: PlayerViewModel,
    onOpenSearch: () -> Unit,
    modifier: Modifier = Modifier
) {
    val vm = rememberVm<ExploreViewModel>()
    val state by vm.state.collectAsStateWithLifecycle()

    Column(modifier = modifier.fillMaxSize()) {
        Text(
            text = "Explore",
            style = MaterialTheme.typography.displaySmall,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.padding(start = 20.dp, top = 12.dp)
        )

        Surface(
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(28.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 10.dp)
                .clip(RoundedCornerShape(28.dp))
                .clickable(onClick = onOpenSearch)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 13.dp),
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
                    text = "Artists, songs, moods",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        if (state.loadingMood != null) {
            Row(
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CircularProgressIndicator(
                    color = MaterialTheme.colorScheme.primary,
                    strokeWidth = 2.dp,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "${state.loadingMood} load ho raha hai…",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        if (state.message != null) {
            Text(
                text = state.message ?: "",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp)
            )
        }

        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 6.dp, bottom = 24.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            items(moods) { mood ->
                Box(
                    modifier = Modifier
                        .height(92.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(Brush.linearGradient(mood.colors))
                        .clickable {
                            vm.loadMood(mood.label, mood.query) { tracks ->
                                player.playList(tracks, 0)
                            }
                        }
                        .padding(14.dp)
                ) {
                    Text(
                        text = mood.label,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        modifier = Modifier.align(Alignment.TopStart)
                    )
                    Text(
                        text = "Station",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.8f),
                        modifier = Modifier.align(Alignment.BottomStart)
                    )
                }
            }
        }
    }
}
