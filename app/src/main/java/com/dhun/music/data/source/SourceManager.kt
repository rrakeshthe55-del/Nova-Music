package com.dhun.music.data.source

import com.dhun.music.data.model.Track
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

/** One search hit group: which source answered, and what it returned. */
data class SourceResults(val source: SourceInfo, val tracks: List<Track>)

data class SourceHealth(
    val checked: Boolean = false,
    val ok: Boolean = false,
    val latencyMs: Long = 0,
    val lastCheckedAt: Long = 0,
    val error: String? = null
)

data class SourceManagerState(
    val enabled: Set<String> = emptySet(),
    val order: List<String> = emptyList(),
    val health: Map<String, SourceHealth> = emptyMap()
)

/**
 * Central registry for every music provider: ordering, enable/disable, health
 * checks and playback resolution with fallback. Results stay grouped per provider
 * so two different recordings with the same title are never merged.
 */
class SourceManager(
    sources: List<MusicSource>,
    private val prefs: SourcePreferences,
    private val diagnostics: Diagnostics,
    private val scope: CoroutineScope
) {

    private val sources: List<MusicSource> = sources

    private val _state = MutableStateFlow(SourceManagerState())
    val state: StateFlow<SourceManagerState> = _state.asStateFlow()

    init {
        scope.launch {
            combine(prefs.enabledIds, prefs.priority) { enabled, order ->
                enabled to order
            }.collect { (enabled, order) ->
                _state.value = _state.value.copy(
                    enabled = enabled,
                    order = order.ifEmpty { SourcePreferences.DEFAULT_PRIORITY }
                )
            }
        }
    }

    fun all(): List<SourceInfo> = sources.map { it.info }

    fun orderedInfos(): List<SourceInfo> {
        val order = _state.value.order
        return sources.map { it.info }.sortedBy { info ->
            val index = order.indexOf(info.id)
            if (index < 0) order.size + 1 else index
        }
    }

    fun isEnabled(sourceId: String): Boolean = _state.value.enabled.contains(sourceId)

    fun setEnabled(sourceId: String, enabled: Boolean) {
        scope.launch { prefs.setEnabled(sourceId, enabled) }
    }

    fun move(sourceId: String, delta: Int) {
        val order = _state.value.order.toMutableList()
        val index = order.indexOf(sourceId)
        if (index < 0) return
        val target = (index + delta).coerceIn(0, order.lastIndex)
        if (target == index) return
        val moved = order.removeAt(index)
        order.add(target, moved)
        scope.launch { prefs.setPriority(order) }
    }

    fun enabledSources(): List<MusicSource> {
        val order = _state.value.order
        return sources
            .filter { _state.value.enabled.contains(it.info.id) }
            .sortedBy { source ->
                val index = order.indexOf(source.info.id)
                if (index < 0) order.size + 1 else index
            }
    }

    suspend fun localGenres(): List<Pair<String, Long>> {
        val local = sources.firstOrNull { it.info.id == "local" } as? LocalMusicSource
            ?: return emptyList()
        return runCatching { local.genres() }.getOrDefault(emptyList())
    }

    suspend fun localTracksForGenre(genreId: Long): List<Track> {
        val local = sources.firstOrNull { it.info.id == "local" } as? LocalMusicSource
            ?: return emptyList()
        return runCatching { local.tracksForGenre(genreId) }.getOrDefault(emptyList())
    }

    suspend fun allLocalTracks(): List<Track> {
        val local = sources.firstOrNull { it.info.id == "local" } as? LocalMusicSource ?: return emptyList()
        return runCatching { local.allTracks() }.getOrDefault(emptyList())
    }

    suspend fun search(query: String, limit: Int = 25): List<SourceResults> = coroutineScope {
        val cleaned = query.trim()
        if (cleaned.isEmpty()) return@coroutineScope emptyList()
        enabledSources()
            .filter { it.info.canSearch }
            .map { source ->
                async { SourceResults(source.info, timedSearch(source, cleaned, limit)) }
            }
            .awaitAll()
            .filter { it.tracks.isNotEmpty() }
    }

    private suspend fun timedSearch(source: MusicSource, query: String, limit: Int): List<Track> {
        val started = System.currentTimeMillis()
        val result = runCatching { source.searchTracks(query, limit) }
        val duration = System.currentTimeMillis() - started
        diagnostics.log(
            source = source.info.name,
            action = "search",
            ok = result.isSuccess,
            durationMs = duration,
            detail = result.exceptionOrNull()?.message
        )
        return result.getOrDefault(emptyList())
    }

    /** Used by the Explore mood cards: plain keyword search across enabled sources. */
    suspend fun moodTracks(query: String, limit: Int = 30): List<Track> = coroutineScope {
        val cleaned = query.trim()
        if (cleaned.isEmpty()) return@coroutineScope emptyList()
        enabledSources()
            .filter { it.info.canSearch }
            .map { source -> async { runCatching { source.searchTracks(cleaned, limit) }.getOrDefault(emptyList()) } }
            .awaitAll()
            .flatten()
            .distinctBy { "${it.provider}|${it.id}" }
    }

    private fun audius(): AudiusSource? =
        sources.firstOrNull { it.info.id == "audius" } as? AudiusSource

    suspend fun audiusPlaylists(limit: Int = 12): List<AudiusPlaylistCard> =
        runCatching { audius()?.trendingPlaylists(limit) ?: emptyList() }.getOrDefault(emptyList())

    suspend fun audiusPlaylistTracks(playlistId: String): List<Track> =
        runCatching { audius()?.playlistTracks(playlistId) ?: emptyList() }.getOrDefault(emptyList())

    suspend fun audiusArtistTracks(userId: String): List<Track> =
        runCatching { audius()?.artistTracks(userId) ?: emptyList() }.getOrDefault(emptyList())

    suspend fun audiusTrending(limit: Int = 20): List<Track> =
        runCatching { audius()?.trending(limit) ?: emptyList() }.getOrDefault(emptyList())

    suspend fun trending(limit: Int = 20): List<Track> = coroutineScope {
        enabledSources()
            .map { source -> async { runCatching { source.trending(limit) }.getOrDefault(emptyList()) } }
            .awaitAll()
            .flatten()
            .distinctBy { "${it.provider}|${it.id}" }
    }

    suspend fun newReleases(limit: Int = 20): List<Track> = coroutineScope {
        enabledSources()
            .map { source -> async { runCatching { source.newReleases(limit) }.getOrDefault(emptyList()) } }
            .awaitAll()
            .flatten()
            .distinctBy { "${it.provider}|${it.id}" }
    }

    suspend fun collections(): List<Pair<String, List<Track>>> = coroutineScope {
        enabledSources()
            .map { source -> async { runCatching { source.collections() }.getOrDefault(emptyList()) } }
            .awaitAll()
            .flatten()
    }

    /** Connection test with latency, stored for the sources dashboard. */
    suspend fun testSource(sourceId: String): SourceHealth {
        val source = sources.firstOrNull { it.info.id == sourceId }
            ?: return SourceHealth(checked = true, ok = false, error = "Source nahi mila")
        val started = System.currentTimeMillis()
        val result = runCatching { source.trending(3) }
        val duration = System.currentTimeMillis() - started
        val tracks = result.getOrDefault(emptyList())
        val ok = result.isSuccess && (tracks.isNotEmpty() || !source.info.requiresNetwork)
        val health = SourceHealth(
            checked = true,
            ok = ok,
            latencyMs = duration,
            lastCheckedAt = System.currentTimeMillis(),
            error = when {
                result.isFailure -> result.exceptionOrNull()?.message ?: "Connection failed"
                tracks.isEmpty() && source.info.requiresKey -> "Koi data nahi mila — key/config check karein"
                tracks.isEmpty() -> "Connection ok, lekin koi result nahi"
                else -> null
            }
        )
        diagnostics.log(source.info.name, "health", ok, duration, health.error)
        _state.value = _state.value.copy(health = _state.value.health + (sourceId to health))
        return health
    }

    /**
     * Playback fallback: if the chosen track cannot be streamed, the same recording
     * (same title + artist, matched loosely but never a different song) is looked up
     * on the other enabled providers in priority order.
     */
    suspend fun resolveAlternative(track: Track): Track? {
        val wanted = normalize(track.title)
        if (wanted.isBlank()) return null
        for (source in enabledSources()) {
            if (source.info.name == track.provider || !source.info.canStream) continue
            val started = System.currentTimeMillis()
            val candidates = runCatching { source.searchTracks("${track.title} ${track.artist}", 10) }
                .getOrDefault(emptyList())
            val match = candidates.firstOrNull { candidate ->
                normalize(candidate.title) == wanted &&
                    normalize(candidate.artist).contains(normalize(track.artist).take(12)) &&
                    candidate.streamUrl.isNotBlank()
            }
            diagnostics.log(
                source = source.info.name,
                action = "fallback",
                ok = match != null,
                durationMs = System.currentTimeMillis() - started,
                detail = if (match == null) "no match for '${track.title}'" else null
            )
            if (match != null) return match
        }
        return null
    }

    private fun normalize(value: String): String = normalizeTitle(value)
}

/** Lowercase, strip punctuation — used to match the same recording across providers. */
internal fun normalizeTitle(value: String): String =
    value.lowercase().replace(Regex("[^a-z0-9]+"), " ").trim()
