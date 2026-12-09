package com.dhun.music.data.repo

import com.dhun.music.data.local.RecentPlayDao
import com.dhun.music.data.local.RecentPlayEntity
import com.dhun.music.data.model.Track
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Recently played, stored in Room. */
class HistoryRepository(
    private val dao: RecentPlayDao,
    private val scope: CoroutineScope
) {

    private val _recent = MutableStateFlow<List<Track>>(emptyList())
    val recent: StateFlow<List<Track>> = _recent.asStateFlow()

    init {
        scope.launch { refresh() }
    }

    private suspend fun refresh() {
        val rows = withContext(Dispatchers.IO) { runCatching { dao.recent(20) }.getOrDefault(emptyList()) }
        _recent.value = rows.map { it.toTrack() }
    }

    fun record(track: Track) {
        scope.launch {
            withContext(Dispatchers.IO) {
                runCatching {
                    dao.insert(
                        RecentPlayEntity(
                            trackId = track.id,
                            title = track.title,
                            artist = track.artist,
                            album = track.album,
                            imageUrl = track.imageUrl,
                            streamUrl = track.streamUrl,
                            durationSec = track.durationSec,
                            provider = track.provider,
                            playedAt = System.currentTimeMillis()
                        )
                    )
                }
            }
            refresh()
        }
    }

    fun clear() {
        scope.launch {
            withContext(Dispatchers.IO) { runCatching { dao.clear() } }
            refresh()
        }
    }
}

private fun RecentPlayEntity.toTrack(): Track = Track(
    id = trackId,
    title = title,
    artist = artist,
    album = album,
    durationSec = durationSec,
    imageUrl = imageUrl,
    streamUrl = streamUrl,
    provider = provider
)
