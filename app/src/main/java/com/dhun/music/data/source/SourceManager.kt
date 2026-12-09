package com.dhun.music.data.source

import com.dhun.music.data.model.Track
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** One search hit group: which source answered, and what it returned. */
data class SourceResults(val source: SourceInfo, val tracks: List<Track>)

/**
 * Central registry for every music provider. Search runs all enabled sources in
 * parallel; results stay grouped by provider so two different recordings with the
 * same title are never merged into one.
 */
class SourceManager(sources: List<MusicSource>) {

    private val sources: List<MusicSource> = sources

    private val _enabledIds = MutableStateFlow(
        sources.filter { it.info.enabledByDefault }.map { it.info.id }.toSet()
    )
    val enabledIds: StateFlow<Set<String>> = _enabledIds.asStateFlow()

    fun all(): List<SourceInfo> = sources.map { it.info }

    /** Every audio file on the device (empty when the permission was denied). */
    suspend fun allLocalTracks(): List<Track> {
        val local = sources.firstOrNull { it.info.id == "local" } as? LocalMusicSource ?: return emptyList()
        return runCatching { local.allTracks() }.getOrDefault(emptyList())
    }

    fun enabledSources(): List<MusicSource> =
        sources.filter { _enabledIds.value.contains(it.info.id) }

    fun setEnabled(sourceId: String, enabled: Boolean) {
        val current = _enabledIds.value
        _enabledIds.value = if (enabled) current + sourceId else current - sourceId
    }

    suspend fun search(query: String, limit: Int = 25): List<SourceResults> = coroutineScope {
        val cleaned = query.trim()
        if (cleaned.isEmpty()) return@coroutineScope emptyList()
        enabledSources()
            .filter { it.info.canSearch }
            .map { source ->
                async {
                    SourceResults(
                        source = source.info,
                        tracks = runCatching { source.searchTracks(cleaned, limit) }.getOrDefault(emptyList())
                    )
                }
            }
            .awaitAll()
            .filter { it.tracks.isNotEmpty() }
    }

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
}
