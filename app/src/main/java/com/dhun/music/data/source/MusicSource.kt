package com.dhun.music.data.source

import com.dhun.music.data.model.Track

/** What one provider can actually do. Capabilities are declared, never assumed. */
data class SourceInfo(
    val id: String,
    val name: String,
    val description: String,
    val canSearch: Boolean = true,
    val canStream: Boolean = true,
    val canDownload: Boolean = false,
    val requiresKey: Boolean = false,
    val requiresNetwork: Boolean = true,
    val enabledByDefault: Boolean = true
)

/**
 * One music provider. A source implements only what it supports; callers check
 * [SourceInfo] before offering search, stream or download.
 */
interface MusicSource {

    val info: SourceInfo

    suspend fun searchTracks(query: String, limit: Int = 25): List<Track>

    suspend fun trending(limit: Int = 20): List<Track> = emptyList()

    suspend fun newReleases(limit: Int = 20): List<Track> = emptyList()

    /** Named rows for the home dashboard ("Chill", "Electronic", ...). */
    suspend fun collections(): List<Pair<String, List<Track>>> = emptyList()
}
