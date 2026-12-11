package com.dhun.music.data.source

import com.dhun.music.data.model.Track
import com.google.gson.annotations.SerializedName
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

interface AudiusApi {

    @GET("v1/tracks/search")
    suspend fun search(
        @Query("query") query: String,
        @Query("app_name") appName: String = "Nova",
        @Query("limit") limit: Int = 25
    ): AudiusResponse

    @GET("v1/tracks/trending")
    suspend fun trending(
        @Query("app_name") appName: String = "Nova",
        @Query("limit") limit: Int = 20
    ): AudiusResponse

    @GET("v1/playlists/trending")
    suspend fun trendingPlaylists(
        @Query("app_name") appName: String = "Nova",
        @Query("limit") limit: Int = 12
    ): AudiusPlaylistResponse

    @GET("v1/playlists/{id}")
    suspend fun playlist(
        @Path("id") playlistId: String,
        @Query("app_name") appName: String = "Nova"
    ): AudiusPlaylistResponse

    @GET("v1/users/{id}/tracks")
    suspend fun userTracks(
        @Path("id") userId: String,
        @Query("app_name") appName: String = "Nova",
        @Query("limit") limit: Int = 30
    ): AudiusResponse
}

data class AudiusResponse(val data: List<AudiusTrack> = emptyList())

data class AudiusPlaylistResponse(val data: List<AudiusPlaylistDto> = emptyList())

data class AudiusPlaylistDto(
    val id: String? = null,
    @SerializedName("playlist_name") val name: String? = null,
    @SerializedName("track_count") val trackCount: Int? = null,
    val user: AudiusUser? = null,
    val artwork: AudiusArtwork? = null,
    val tracks: List<AudiusTrack>? = null
)

data class AudiusTrack(
    val id: String? = null,
    val title: String? = null,
    val duration: Int? = null,
    val user: AudiusUser? = null,
    val artwork: AudiusArtwork? = null,
    @SerializedName("is_streamable") val isStreamable: Boolean? = null
)

data class AudiusUser(
    val id: String? = null,
    val name: String? = null,
    val handle: String? = null
)

data class AudiusArtwork(
    @SerializedName("150x150") val small: String? = null,
    @SerializedName("480x480") val medium: String? = null,
    @SerializedName("1000x1000") val large: String? = null
)

/** A playlist card from Audius (no tracks loaded until the user taps it). */
data class AudiusPlaylistCard(
    val id: String,
    val name: String,
    val owner: String,
    val imageUrl: String,
    val trackCount: Int
)

/**
 * Audius: free, official public API. Streams come from /v1/tracks/{id}/stream and
 * the app_name parameter is required by their terms.
 */
class AudiusSource(private val api: AudiusApi) : MusicSource {

    override val info = SourceInfo(
        id = "audius",
        name = "Audius",
        description = "Free decentralised catalogue · official API",
        canSearch = true,
        canStream = true,
        canDownload = false,
        requiresKey = false,
        requiresNetwork = true,
        enabledByDefault = false
    )

    private val appName = "Nova"

    override suspend fun searchTracks(query: String, limit: Int): List<Track> {
        val cleaned = query.trim()
        if (cleaned.isEmpty()) return emptyList()
        return api.search(query = cleaned, limit = limit).data.mapNotNull { it.toTrack() }
    }

    override suspend fun trending(limit: Int): List<Track> =
        api.trending(limit = limit).data.mapNotNull { it.toTrack() }

    suspend fun trendingPlaylists(limit: Int = 12): List<AudiusPlaylistCard> =
        api.trendingPlaylists(limit = limit).data.mapNotNull { it.toCard() }

    suspend fun playlistTracks(playlistId: String): List<Track> =
        api.playlist(playlistId).data.firstOrNull()?.tracks.orEmpty().mapNotNull { it.toTrack() }

    suspend fun artistTracks(userId: String, limit: Int = 30): List<Track> =
        api.userTracks(userId, limit = limit).data.mapNotNull { it.toTrack() }

    private fun AudiusPlaylistDto.toCard(): AudiusPlaylistCard? {
        val playlistId = id?.takeIf { it.isNotBlank() } ?: return null
        return AudiusPlaylistCard(
            id = playlistId,
            name = name?.takeIf { it.isNotBlank() } ?: "Audius playlist",
            owner = user?.name?.takeIf { it.isNotBlank() } ?: (user?.handle ?: "Audius"),
            imageUrl = artwork?.large ?: artwork?.medium ?: artwork?.small ?: "",
            trackCount = trackCount ?: tracks?.size ?: 0
        )
    }

    private fun AudiusTrack.toTrack(): Track? {
        val trackId = id?.takeIf { it.isNotBlank() } ?: return null
        if (isStreamable == false) return null
        return Track(
            id = "audius-$trackId",
            title = title?.takeIf { it.isNotBlank() } ?: "Untitled",
            artist = user?.name?.takeIf { it.isNotBlank() } ?: (user?.handle ?: "Audius artist"),
            album = "",
            durationSec = duration ?: 0,
            imageUrl = artwork?.large ?: artwork?.medium ?: artwork?.small ?: "",
            streamUrl = "https://api.audius.co/v1/tracks/$trackId/stream?app_name=$appName",
            provider = info.name,
            artistId = user?.id
        )
    }
}
