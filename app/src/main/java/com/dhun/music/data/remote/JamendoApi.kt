package com.dhun.music.data.remote

import com.dhun.music.data.model.Track
import retrofit2.http.GET
import retrofit2.http.Query

interface JamendoApi {

    @GET("v3.0/tracks")
    suspend fun tracks(
        @Query("client_id") clientId: String,
        @Query("format") format: String = "json",
        @Query("limit") limit: Int = 20,
        @Query("offset") offset: Int = 0,
        @Query("search") search: String? = null,
        @Query("tags") tags: String? = null,
        @Query("featured") featured: String? = null,
        @Query("order") order: String? = null,
        @Query("artist_id") artistId: String? = null,
        @Query("album_id") albumId: String? = null,
        @Query("audioformat") audioFormat: String = "mp32",
        @Query("imagesize") imageSize: Int = 500,
        @Query("include") include: String = "musicinfo",
        @Query("groupby") groupBy: String? = null
    ): JamendoResponse

    @GET("v3.0/tracks/similar")
    suspend fun similar(
        @Query("client_id") clientId: String,
        @Query("id") trackId: String,
        @Query("format") format: String = "json",
        @Query("limit") limit: Int = 15,
        @Query("audioformat") audioFormat: String = "mp32",
        @Query("imagesize") imageSize: Int = 500
    ): JamendoResponse
}

data class JamendoResponse(
    val headers: JamendoHeaders? = null,
    val results: List<JamendoTrack> = emptyList()
)

data class JamendoHeaders(
    val status: String? = null,
    val code: Int? = null,
    val error_message: String? = null,
    val warnings: String? = null,
    val results_count: Int? = null
)

data class JamendoTrack(
    val id: String? = null,
    val name: String? = null,
    val duration: Int? = null,
    val artist_id: String? = null,
    val artist_name: String? = null,
    val album_id: String? = null,
    val album_name: String? = null,
    val album_image: String? = null,
    val image: String? = null,
    val audio: String? = null,
    val audiodownload: String? = null,
    val audiodownload_allowed: Boolean? = null,
    val shareurl: String? = null,
    val releasedate: String? = null,
    val musicinfo: MusicInfo? = null
)

data class MusicInfo(
    val vocalinstrumental: String? = null,
    val lang: String? = null,
    val gender: String? = null,
    val acousticelectric: String? = null,
    val speed: String? = null,
    val tags: MusicTags? = null
)

data class MusicTags(
    val genres: List<String> = emptyList(),
    val instruments: List<String> = emptyList(),
    val vartags: List<String> = emptyList()
)

/**
 * A Jamendo track is only usable when it has a stream URL. Singles have no album
 * fields, so every field is treated as optional here.
 */
fun JamendoTrack.toTrack(): Track? {
    val trackId = id?.takeIf { it.isNotBlank() } ?: return null
    val stream = audio?.takeIf { it.isNotBlank() } ?: return null
    return Track(
        id = trackId,
        title = name?.takeIf { it.isNotBlank() } ?: "Untitled",
        artist = artist_name?.takeIf { it.isNotBlank() } ?: "Unknown artist",
        album = album_name.orEmpty(),
        durationSec = duration ?: 0,
        imageUrl = (album_image?.takeIf { it.isNotBlank() } ?: image).orEmpty(),
        streamUrl = stream,
        shareUrl = shareurl.orEmpty(),
        tags = musicinfo?.tags?.genres.orEmpty(),
        artistId = artist_id?.takeIf { it.isNotBlank() },
        albumId = album_id?.takeIf { it.isNotBlank() }
    )
}
