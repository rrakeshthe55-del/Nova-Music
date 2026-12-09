package com.dhun.music.data.scrobble

import com.dhun.music.data.local.SettingsStore
import com.dhun.music.data.model.Track
import com.google.gson.Gson
import com.google.gson.annotations.SerializedName
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import okhttp3.FormBody
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.security.MessageDigest

private const val LISTENBRAINZ_URL = "https://api.listenbrainz.org/1/submit-listens"
private const val LASTFM_URL = "https://ws.audioscrobbler.com/2.0/"

data class ListenBrainzPayload(
    @SerializedName("listen_type") val listenType: String,
    val payload: List<ListenBrainzListen>
)

data class ListenBrainzListen(
    @SerializedName("listened_at") val listenedAt: Long? = null,
    @SerializedName("track_metadata") val trackMetadata: ListenBrainzTrackMetadata
)

data class ListenBrainzTrackMetadata(
    @SerializedName("artist_name") val artistName: String,
    @SerializedName("track_name") val trackName: String,
    @SerializedName("release_name") val releaseName: String? = null
)

/**
 * Scrobbling to ListenBrainz (token) and Last.fm (api key + secret + session key).
 * Every call is skipped silently until the user fills in the matching settings,
 * and no credentials are ever logged.
 */
class Scrobbler(
    private val client: OkHttpClient,
    private val gson: Gson,
    private val settings: SettingsStore
) {

    private val jsonType = "application/json; charset=utf-8".toMediaType()

    suspend fun nowPlaying(track: Track) {
        if (!isEnabled()) return
        runCatching { listenBrainz(track, "playing_now", null) }
        runCatching { lastFm(track, "track.updateNowPlaying", null) }
    }

    suspend fun scrobble(track: Track, startedAtSeconds: Long) {
        if (!isEnabled()) return
        runCatching { listenBrainz(track, "single", startedAtSeconds) }
        runCatching { lastFm(track, "track.scrobble", startedAtSeconds) }
    }

    suspend fun isEnabled(): Boolean = settings.scrobbleEnabled.first()

    suspend fun testListenBrainz(): Result<String> = runCatching {
        val token = settings.listenBrainzToken.first()
        if (token.isBlank()) throw IllegalStateException("ListenBrainz token set nahi hai.")
        val body = gson.toJson(
            ListenBrainzPayload(
                listenType = "playing_now",
                payload = listOf(
                    ListenBrainzListen(
                        trackMetadata = ListenBrainzTrackMetadata(
                            artistName = "Nova",
                            trackName = "Connection test"
                        )
                    )
                )
            )
        )
        withContext(Dispatchers.IO) {
            val request = Request.Builder()
                .url(LISTENBRAINZ_URL)
                .addHeader("Authorization", "Token $token")
                .post(body.toRequestBody(jsonType))
                .build()
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    throw IllegalStateException("ListenBrainz error (${response.code})")
                }
                "ListenBrainz connect ho gaya."
            }
        }
    }

    private suspend fun listenBrainz(track: Track, type: String, listenedAt: Long?) {
        val token = settings.listenBrainzToken.first()
        if (token.isBlank()) return
        val body = gson.toJson(
            ListenBrainzPayload(
                listenType = type,
                payload = listOf(
                    ListenBrainzListen(
                        listenedAt = listenedAt,
                        trackMetadata = ListenBrainzTrackMetadata(
                            artistName = track.artist,
                            trackName = track.title,
                            releaseName = track.album.takeIf { it.isNotBlank() }
                        )
                    )
                )
            )
        )
        withContext(Dispatchers.IO) {
            val request = Request.Builder()
                .url(LISTENBRAINZ_URL)
                .addHeader("Authorization", "Token $token")
                .post(body.toRequestBody(jsonType))
                .build()
            client.newCall(request).execute().close()
        }
    }

    private suspend fun lastFm(track: Track, method: String, timestamp: Long?) {
        val apiKey = settings.lastFmApiKey.first()
        val secret = settings.lastFmSecret.first()
        val session = settings.lastFmSessionKey.first()
        if (apiKey.isBlank() || secret.isBlank() || session.isBlank()) return

        val params = linkedMapOf(
            "method" to method,
            "api_key" to apiKey,
            "sk" to session,
            "artist" to track.artist,
            "track" to track.title
        )
        if (track.album.isNotBlank()) params["album"] = track.album
        if (track.durationSec > 0) params["duration"] = track.durationSec.toString()
        if (timestamp != null) params["timestamp"] = timestamp.toString()
        params["api_sig"] = sign(params, secret)
        params["format"] = "json"

        val form = FormBody.Builder()
        params.forEach { (key, value) -> form.add(key, value) }
        withContext(Dispatchers.IO) {
            val request = Request.Builder().url(LASTFM_URL).post(form.build()).build()
            client.newCall(request).execute().close()
        }
    }

    /** Last.fm signature: md5 of sorted key+value pairs plus the shared secret. */
    private fun sign(params: Map<String, String>, secret: String): String {
        val raw = params.toSortedMap().entries.joinToString("") { (key, value) -> key + value } + secret
        val digest = MessageDigest.getInstance("MD5").digest(raw.toByteArray())
        return digest.joinToString("") { "%02x".format(it) }
    }
}
