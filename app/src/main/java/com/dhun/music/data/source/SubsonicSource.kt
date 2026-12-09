package com.dhun.music.data.source

import com.dhun.music.data.model.Track
import com.google.gson.Gson
import com.google.gson.annotations.SerializedName
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.net.URLEncoder
import java.security.MessageDigest
import kotlin.random.Random

/**
 * Subsonic-compatible servers (Subsonic, Navidrome, Airsonic). The user supplies
 * their own server URL and login; auth uses the standard salt+token scheme.
 */
class SubsonicSource(
    private val prefs: SourcePreferences,
    private val client: OkHttpClient,
    private val gson: Gson,
    private val quality: com.dhun.music.data.local.NetworkQualityProvider
) : MusicSource {

    override val info = SourceInfo(
        id = "subsonic",
        name = "Subsonic / Navidrome",
        description = "Aapka apna music server",
        canSearch = true,
        canStream = true,
        canDownload = false,
        requiresKey = true,
        requiresNetwork = true,
        enabledByDefault = false
    )

    private suspend fun config(): SubsonicConfig = prefs.subsonic.first()

    private fun authQuery(config: SubsonicConfig): String {
        val salt = buildString {
            repeat(8) { append(Random.nextInt(0, 10)) }
        }
        val token = md5(config.password + salt)
        val user = URLEncoder.encode(config.user, "UTF-8")
        return "u=$user&t=$token&s=$salt&v=1.16.1&c=Nova&f=json"
    }

    private fun md5(value: String): String {
        val digest = MessageDigest.getInstance("MD5").digest(value.toByteArray())
        return digest.joinToString("") { "%02x".format(it) }
    }

    private suspend fun fetch(config: SubsonicConfig, path: String, params: String): SubsonicResponse? =
        withContext(Dispatchers.IO) {
            runCatching {
                val url = "${config.baseUrl.trimEnd('/')}$path?${authQuery(config)}&$params"
                val request = Request.Builder().url(url).build()
                client.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) {
                        throw IllegalStateException("HTTP ${response.code}")
                    }
                    val body = response.body?.string()
                    if (body.isNullOrBlank()) throw IllegalStateException("Empty response")
                    val parsed = gson.fromJson(body, SubsonicEnvelope::class.java)?.response
                        ?: throw IllegalStateException("Unreadable response")
                    if (parsed.status != "ok") {
                        throw IllegalStateException(parsed.error?.message ?: "Server ne error diya")
                    }
                    parsed
                }
            }.getOrNull()
        }

    private suspend fun streamUrl(config: SubsonicConfig, songId: String): String {
        val q = quality.current()
        return "${config.baseUrl.trimEnd('/')}/rest/stream.view?${authQuery(config)}" +
            "&id=${URLEncoder.encode(songId, "UTF-8")}" +
            "&maxBitRate=${q.subsonicMaxKbps}&format=${q.subsonicFormat}"
    }

    private fun coverUrl(config: SubsonicConfig, coverId: String): String =
        "${config.baseUrl.trimEnd('/')}/rest/getCoverArt.view?${authQuery(config)}&id=${URLEncoder.encode(coverId, "UTF-8")}"

    override suspend fun searchTracks(query: String, limit: Int): List<Track> {
        val config = config()
        if (!config.isConfigured) return emptyList()
        val cleaned = query.trim()
        if (cleaned.isEmpty()) return emptyList()
        val encoded = URLEncoder.encode(cleaned, "UTF-8")
        val response = fetch(
            config,
            "/rest/search3.view",
            "query=$encoded&songCount=$limit&artistCount=0&albumCount=0"
        ) ?: return emptyList()
        return response.searchResult3?.song.orEmpty().mapNotNull { song -> song.toTrack(config) }
    }

    override suspend fun trending(limit: Int): List<Track> {
        val config = config()
        if (!config.isConfigured) return emptyList()
        val response = fetch(config, "/rest/getRandomSongs.view", "size=$limit") ?: return emptyList()
        return response.randomSongs?.song.orEmpty().mapNotNull { song -> song.toTrack(config) }
    }

    private suspend fun SubsonicSong.toTrack(config: SubsonicConfig): Track? {
        val songId = id?.takeIf { it.isNotBlank() } ?: return null
        return Track(
            id = "subsonic-$songId",
            title = title?.takeIf { it.isNotBlank() } ?: "Untitled",
            artist = artist?.takeIf { it.isNotBlank() } ?: "Unknown artist",
            album = album.orEmpty(),
            durationSec = duration ?: 0,
            imageUrl = coverArt?.takeIf { it.isNotBlank() }?.let { coverUrl(config, it) } ?: "",
            streamUrl = streamUrl(config, songId),
            provider = info.name,
            albumId = albumId
        )
    }
}

data class SubsonicEnvelope(
    @SerializedName("subsonic-response") val response: SubsonicResponse? = null
)

data class SubsonicResponse(
    val status: String? = null,
    val version: String? = null,
    val error: SubsonicError? = null,
    val searchResult3: SubsonicSearchResult? = null,
    val randomSongs: SubsonicSongList? = null
)

data class SubsonicError(val code: Int? = null, val message: String? = null)

data class SubsonicSearchResult(val song: List<SubsonicSong> = emptyList())

data class SubsonicSongList(val song: List<SubsonicSong> = emptyList())

data class SubsonicSong(
    val id: String? = null,
    val title: String? = null,
    val artist: String? = null,
    val album: String? = null,
    val albumId: String? = null,
    val duration: Int? = null,
    val coverArt: String? = null
)
