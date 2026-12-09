package com.dhun.music.data.source

import com.dhun.music.BuildConfig
import com.dhun.music.data.local.SettingsStore
import com.dhun.music.data.model.Track
import com.dhun.music.data.remote.JamendoApi
import com.dhun.music.data.remote.toTrack
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope

/**
 * Jamendo (Creative Commons catalogue). Needs the free client id from
 * devportal.jamendo.com; without it every call returns an empty list.
 */
class JamendoSource(
    private val api: JamendoApi,
    private val settings: SettingsStore,
    private val quality: com.dhun.music.data.local.NetworkQualityProvider
) : MusicSource {

    override val info = SourceInfo(
        id = "jamendo",
        name = "Jamendo",
        description = "Creative Commons catalogue · free client id needed",
        canSearch = true,
        canStream = true,
        canDownload = false,
        requiresKey = true,
        requiresNetwork = true,
        enabledByDefault = true
    )

    private suspend fun clientId(): String {
        val stored = settings.currentClientId()
        return stored.ifBlank { BuildConfig.JAMENDO_CLIENT_ID.trim() }
    }

    private suspend fun requireId(): String? = clientId().takeIf { it.isNotBlank() }

    private suspend fun format(): String = quality.current().jamendoFormat

    override suspend fun searchTracks(query: String, limit: Int): List<Track> {
        val id = requireId() ?: return emptyList()
        val cleaned = query.trim()
        if (cleaned.isEmpty()) return emptyList()
        return runCatching {
            api.tracks(
                clientId = id,
                search = cleaned,
                limit = limit,
                order = "relevance",
                audioFormat = format()
            )
                .results.mapNotNull { it.toTrack() }
                .map { it.copy(provider = info.name) }
        }.getOrDefault(emptyList())
    }

    override suspend fun trending(limit: Int): List<Track> {
        val id = requireId() ?: return emptyList()
        return runCatching {
            api.tracks(clientId = id, limit = limit, order = "popularity_month", audioFormat = format())
                .results.mapNotNull { it.toTrack() }
                .map { it.copy(provider = info.name) }
        }.getOrDefault(emptyList())
    }

    override suspend fun newReleases(limit: Int): List<Track> {
        val id = requireId() ?: return emptyList()
        return runCatching {
            api.tracks(clientId = id, limit = limit, order = "releasedate_desc", audioFormat = format())
                .results.mapNotNull { it.toTrack() }
                .map { it.copy(provider = info.name) }
        }.getOrDefault(emptyList())
    }

    override suspend fun collections(): List<Pair<String, List<Track>>> = coroutineScope {
        val id = requireId() ?: return@coroutineScope emptyList()
        val tags = listOf("Chill & focus" to "chillout", "Electronic" to "electronic", "Acoustic" to "acoustic", "Hip-Hop" to "hiphop")
        tags.map { (title, tag) ->
            async {
                title to runCatching {
                    api.tracks(
                        clientId = id,
                        limit = 20,
                        tags = tag,
                        order = "popularity_week",
                        groupBy = "artist_id",
                        audioFormat = format()
                    ).results.mapNotNull { it.toTrack() }.map { it.copy(provider = info.name) }
                }.getOrDefault(emptyList())
            }
        }.map { it.await() }.filter { it.second.isNotEmpty() }
    }
}
