package com.dhun.music.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.dhun.music.data.model.Lyrics
import com.dhun.music.ui.components.rememberVm
import com.dhun.music.ui.theme.novaBlur
import com.dhun.music.vm.LyricsViewModel
import com.dhun.music.vm.PlayerViewModel

@Composable
fun FullscreenLyricsScreen(
    player: PlayerViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val state by player.state.collectAsStateWithLifecycle()
    val offset by player.lyricsOffsetMs.collectAsStateWithLifecycle()
    val lyricsVm = rememberVm<LyricsViewModel>()
    val lyrics by lyricsVm.state.collectAsStateWithLifecycle()
    val translation by lyricsVm.translation.collectAsStateWithLifecycle()
    val translationStatus by lyricsVm.translationStatus.collectAsStateWithLifecycle()
    val target by lyricsVm.target.collectAsStateWithLifecycle()

    LaunchedEffect(state.currentTrack?.id) { lyricsVm.load(state.currentTrack) }

    val track = state.currentTrack
    val effective = (state.positionMs - offset).coerceAtLeast(0L)
    val primary = MaterialTheme.colorScheme.primary
    val muted = Color.White.copy(alpha = 0.6f)

    Box(modifier = modifier.fillMaxSize()) {
        if (track?.imageUrl?.isNotBlank() == true) {
            AsyncImage(
                model = track.imageUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .novaBlur(32.dp)
            )
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color.Black.copy(alpha = 0.82f),
                            Color.Black.copy(alpha = 0.9f),
                            Color.Black.copy(alpha = 0.96f)
                        )
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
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
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Close",
                        tint = Color.White
                    )
                }
                Column(Modifier.weight(1f)) {
                    Text(
                        text = track?.title ?: "Lyrics",
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White,
                        maxLines = 1
                    )
                    Text(
                        text = track?.artist.orEmpty(),
                        style = MaterialTheme.typography.labelSmall,
                        color = muted,
                        maxLines = 1
                    )
                }
                IconButton(onClick = { lyricsVm.translate() }) {
                    Icon(
                        imageVector = Icons.Rounded.Translate,
                        contentDescription = "Translate lyrics",
                        tint = primary
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = { player.setLyricsOffset(offset - 500) }) {
                    Text(text = "-0.5s", color = primary)
                }
                TextButton(onClick = { player.setLyricsOffset(offset + 500) }) {
                    Text(text = "+0.5s", color = primary)
                }
                Text(
                    text = "offset ${"%.1f".format(offset / 1000f)}s · ${target.uppercase()}",
                    style = MaterialTheme.typography.labelSmall,
                    color = muted
                )
            }

            if (translationStatus != null) {
                Text(
                    text = translationStatus ?: "",
                    style = MaterialTheme.typography.labelSmall,
                    color = primary
                )
            }

            val synced = lyrics as? Lyrics.Synced
            if (synced == null) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(
                        text = when (lyrics) {
                            null -> "Lyrics load ho rahe hain…"
                            Lyrics.Instrumental -> "Ye instrumental track hai."
                            Lyrics.NotFound -> "Is track ke lyrics nahi mile."
                            is Lyrics.Plain -> "Is track ke sirf plain lyrics hain."
                            else -> "Kuch nahi mila."
                        },
                        style = MaterialTheme.typography.bodyLarge,
                        color = muted
                    )
                }
            } else {
                val activeIndex = synced.lines.indexOfLast { it.timeMs <= effective }
                val listState = rememberLazyListState()
                LaunchedEffect(activeIndex) {
                    if (activeIndex >= 0) {
                        listState.animateScrollToItem(activeIndex.coerceAtMost(synced.lines.lastIndex))
                    }
                }
                LazyColumn(state = listState, modifier = Modifier.fillMaxSize()) {
                    itemsIndexed(synced.lines) { index, line ->
                        val isActive = index == activeIndex
                        val styled = buildAnnotatedString {
                            if (line.words.isEmpty()) {
                                withStyle(
                                    SpanStyle(
                                        color = if (isActive) primary else Color.White.copy(alpha = 0.72f),
                                        fontWeight = if (isActive) FontWeight.Bold else FontWeight.Normal
                                    )
                                ) { append(line.text) }
                            } else {
                                line.words.forEach { word ->
                                    val reached = word.timeMs <= effective
                                    withStyle(
                                        SpanStyle(
                                            color = when {
                                                reached && isActive -> primary
                                                reached -> Color.White
                                                else -> Color.White.copy(alpha = 0.5f)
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
                        Column(
                            Modifier
                                .fillMaxWidth()
                                .clip(MaterialTheme.shapes.small)
                                .clickable {
                                    player.seekTo((line.timeMs + offset).coerceAtLeast(0L))
                                }
                                .padding(vertical = 10.dp, horizontal = 4.dp)
                        ) {
                            Text(
                                text = styled,
                                style = MaterialTheme.typography.headlineSmall,
                                modifier = Modifier.fillMaxWidth()
                            )
                            val translated = translation[index]
                            if (translated != null) {
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = translated,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = muted
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
