package com.dhun.music.data.source

import com.dhun.music.data.model.Track
import com.google.gson.annotations.SerializedName
import retrofit2.http.GET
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
}

data class AudiusResponse(val data: List<AudiusTrack> = emptyList())

data class AudiusTrack(
    val id: String? = null,
    val title: String? = null,
    val duration: Int? = null,
    val user: AudiusUser? = null,
    val artwork: AudiusArtwork? = null,
    @SerializedName("is_streamable") val isStreamable: Boolean? = null
)

data class AudiusUser(val name: String? = null, val handle: String? = null)

data class AudiusArtwork(
    @SerializedName("150x150") val small: String? = null,
    @SerializedName("480x480") val medium: String? = null,
    @SerializedName("1000x1000") val large: String? = null
)

/**
 * Audius: free, official public API. The stream endpoint is
 * /v1/tracks/{id}/stream — no key needed, but the app_name parameter is required
 * by their terms.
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

    private fun AudiusTrack.toTrack(): Track? {
        val trackId = id?.takeIf { it.isNotBlank() } ?: return null
        if (isStreamable == false) return null
        return Track(
            id = "audius-$trackId",
            title = title?.takeIf { it.isNotBlank() } ?: "Untitled",
            artist = user?.name?.takeIf { it.isNotBlank() } ?: (user?.handle ?: "Audius artist"),
            album = "",
            durationSec = duration ?: 0,
            imageUrl = artwork?.medium ?: artwork?.large ?: artwork?.small ?: "",
            streamUrl = "https://api.audius.co/v1/tracks/$trackId/stream?app_name=$appName",
            provider = info.name
        )
    }
}
