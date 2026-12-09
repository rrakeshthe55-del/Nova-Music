package com.dhun.music.data.repo

import com.dhun.music.BuildConfig
import com.dhun.music.data.local.SettingsStore
import com.dhun.music.data.model.AlbumSummary
import com.dhun.music.data.model.HomeRow
import com.dhun.music.data.model.Track
import com.dhun.music.data.remote.JamendoApi
import com.dhun.music.data.remote.JamendoResponse
import com.dhun.music.data.remote.toTrack
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope

class MusicRepository(
    private val api: JamendoApi,
    private val settings: SettingsStore
) {

    suspend fun clientId(): String {
        val stored = settings.currentClientId()
        return stored.ifBlank { BuildConfig.JAMENDO_CLIENT_ID.trim() }
    }

    private suspend fun requireClientId(): String {
        val id = clientId()
        if (id.isBlank()) {
            throw IllegalStateException(
                "Jamendo Client ID missing hai. Settings screen mein apna free client id paste karein (devportal.jamendo.com)."
            )
        }
        return id
    }

    suspend fun search(query: String): List<Track> {
        val cleaned = query.trim()
        if (cleaned.isEmpty()) return emptyList()
        val id = requireClientId()
        val response = api.tracks(clientId = id, search = cleaned, limit = 40, order = "relevance")
        return response.results.mapNotNull { it.toTrack() }
    }

    suspend fun similar(trackId: String): List<Track> {
        val id = requireClientId()
        val response = api.similar(clientId = id, trackId = trackId, limit = 15)
        return response.results.mapNotNull { it.toTrack() }
    }

    /** Every track by one artist, newest catalogue order by popularity. */
    suspend fun artistTracks(artistId: String): List<Track> {
        val id = requireClientId()
        val response = api.tracks(
            clientId = id,
            artistId = artistId,
            limit = 100,
            order = "popularity_total"
        )
        return response.results.mapNotNull { it.toTrack() }
    }

    /** Every track of one album, in catalogue order. */
    suspend fun albumTracks(albumId: String): List<Track> {
        val id = requireClientId()
        val response = api.tracks(
            clientId = id,
            albumId = albumId,
            limit = 100
        )
        return response.results.mapNotNull { it.toTrack() }
    }

    /** Albums of an artist, derived from the tracks we already loaded (no extra endpoint). */
    fun albumsOf(tracks: List<Track>): List<AlbumSummary> {
        return tracks
            .filter { !it.albumId.isNullOrBlank() && it.album.isNotBlank() }
            .groupBy { it.albumId ?: "" }
            .map { (albumId, albumTracks) ->
                AlbumSummary(
                    id = albumId,
                    name = albumTracks.first().album,
                    imageUrl = albumTracks.first().imageUrl,
                    trackCount = albumTracks.size
                )
            }
            .sortedByDescending { it.trackCount }
    }

    suspend fun home(): List<HomeRow> = coroutineScope {
        val id = requireClientId()

        val featured = async {
            runCatching {
                api.tracks(clientId = id, limit = 20, featured = "1", order = "popularity_month")
            }.getOrNull()
        }
        val popular = async {
            runCatching {
                api.tracks(clientId = id, limit = 20, order = "popularity_month")
            }.getOrNull()
        }
        val chill = async { genre(id, "chillout") }
        val electronic = async { genre(id, "electronic") }
        val acoustic = async { genre(id, "acoustic") }
        val hiphop = async { genre(id, "hiphop") }
        val rock = async { genre(id, "rock") }
        val jazz = async { genre(id, "jazz") }

        val rows = listOf(
            "Featured today" to featured,
            "Popular right now" to popular,
            "Chill & focus" to chill,
            "Electronic" to electronic,
            "Acoustic" to acoustic,
            "Hip-Hop" to hiphop,
            "Rock" to rock,
            "Jazz" to jazz
        ).map { (title, deferred) ->
            async { HomeRow(title, deferred.await().toTracks()) }
        }.awaitAll()

        if (rows.all { it.tracks.isEmpty() }) {
            val firstError = featured.await()?.headers?.error_message
            throw IllegalStateException(firstError ?: "Jamendo se tracks nahi mile. Client ID aur internet check karein.")
        }
        rows.filter { it.tracks.isNotEmpty() }
    }

    private suspend fun genre(clientId: String, tag: String): JamendoResponse? = runCatching {
        api.tracks(
            clientId = clientId,
            limit = 20,
            tags = tag,
            order = "popularity_week",
            groupBy = "artist_id"
        )
    }.getOrNull()

    private fun JamendoResponse?.toTracks(): List<Track> =
        this?.results?.mapNotNull { it.toTrack() }.orEmpty()
}
