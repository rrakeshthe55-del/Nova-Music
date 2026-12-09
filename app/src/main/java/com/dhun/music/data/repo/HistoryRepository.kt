package com.dhun.music.data.repo

import com.dhun.music.data.local.PlayCountDao
import com.dhun.music.data.local.PlayCountEntity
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
data class ListenStats(
    val totalPlays: Int = 0,
    val totalMinutes: Int = 0,
    val firstPlayAt: Long = 0L,
    val topTrack: String = "",
    val topArtist: String = ""
)

class HistoryRepository(
    private val dao: RecentPlayDao,
    private val playCountDao: PlayCountDao,
    private val scope: CoroutineScope
) {

    private val _recent = MutableStateFlow<List<Track>>(emptyList())
    val recent: StateFlow<List<Track>> = _recent.asStateFlow()

    private val _mostPlayed = MutableStateFlow<List<Track>>(emptyList())
    val mostPlayed: StateFlow<List<Track>> = _mostPlayed.asStateFlow()

    private val _stats = MutableStateFlow(ListenStats())
    val stats: StateFlow<ListenStats> = _stats.asStateFlow()

    init {
        scope.launch { refresh() }
        scope.launch { refreshMostPlayed() }
    }

    private suspend fun refreshStats() {
        withContext(Dispatchers.IO) {
            runCatching {
                val raw = playCountDao.stats()
                val top = playCountDao.mostPlayed(1).firstOrNull()
                _stats.value = ListenStats(
                    totalPlays = raw?.plays ?: 0,
                    totalMinutes = ((raw?.seconds ?: 0L) / 60L).toInt(),
                    firstPlayAt = raw?.firstAt ?: 0L,
                    topTrack = top?.title.orEmpty(),
                    topArtist = top?.artist.orEmpty()
                )
            }
        }
    }

    private suspend fun refreshMostPlayed() {
        val rows = withContext(Dispatchers.IO) { runCatching { playCountDao.mostPlayed(40) }.getOrDefault(emptyList()) }
        _mostPlayed.value = rows.map { entity ->
            Track(
                id = entity.trackId,
                title = entity.title,
                artist = entity.artist,
                album = entity.album,
                durationSec = entity.durationSec,
                imageUrl = entity.imageUrl,
                streamUrl = entity.streamUrl,
                provider = entity.provider
            )
        }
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
            incrementCount(track)
            refreshMostPlayed()
            refreshStats()
        }
    }

    private suspend fun incrementCount(track: Track) {
        withContext(Dispatchers.IO) {
            runCatching {
                val existing = playCountDao.find(track.id)
                playCountDao.upsert(
                    PlayCountEntity(
                        trackId = track.id,
                        title = track.title,
                        artist = track.artist,
                        album = track.album,
                        imageUrl = track.imageUrl,
                        streamUrl = track.streamUrl,
                        durationSec = track.durationSec,
                        provider = track.provider,
                        count = (existing?.count ?: 0) + 1,
                        lastPlayedAt = System.currentTimeMillis()
                    )
                )
            }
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
