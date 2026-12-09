package com.dhun.music.data.remote

import com.dhun.music.data.model.Lyrics
import com.dhun.music.data.model.LyricsLine
import com.dhun.music.data.model.Track
import retrofit2.http.GET
import retrofit2.http.Headers
import retrofit2.http.Query

interface LyricsApi {

    @Headers("User-Agent: Dhun/1.0 (https://github.com/dhun-music/dhun)")
    @GET("api/get")
    suspend fun get(
        @Query("track_name") trackName: String,
        @Query("artist_name") artistName: String,
        @Query("album_name") albumName: String? = null,
        @Query("duration") durationSec: Int? = null
    ): LrcResponse

    @Headers("User-Agent: Dhun/1.0 (https://github.com/dhun-music/dhun)")
    @GET("api/search")
    suspend fun search(@Query("q") query: String): List<LrcResponse>
}

data class LrcResponse(
    val id: Long? = null,
    val trackName: String? = null,
    val artistName: String? = null,
    val albumName: String? = null,
    val duration: Int? = null,
    val instrumental: Boolean? = null,
    val plainLyrics: String? = null,
    val syncedLyrics: String? = null
)

private val LRC_TAG = Regex("\\[(\\d{1,2}):(\\d{1,2})(?:[.:](\\d{1,3}))?]")

fun parseLrc(lrc: String): List<LyricsLine> {
    return lrc.lineSequence().mapNotNull { raw ->
        val match = LRC_TAG.find(raw) ?: return@mapNotNull null
        val minutes = match.groupValues[1].toLongOrNull() ?: 0L
        val seconds = match.groupValues[2].toLongOrNull() ?: 0L
        val fractionRaw = match.groupValues[3]
        val millis = if (fractionRaw.isEmpty()) 0L
        else fractionRaw.padEnd(3, '0').take(3).toLongOrNull() ?: 0L
        val text = raw.substring(match.range.last + 1).trim()
        if (text.isEmpty()) null else LyricsLine(minutes * 60000L + seconds * 1000L + millis, text)
    }.sortedBy { it.timeMs }.toList()
}

class LyricsRepository(private val api: LyricsApi) {

    suspend fun fetch(track: Track): Lyrics {
        val response = runCatching {
            api.get(
                trackName = track.title,
                artistName = track.artist,
                albumName = track.album.takeIf { it.isNotBlank() },
                durationSec = track.durationSec.takeIf { it in 1..3600 }
            )
        }.getOrNull() ?: return Lyrics.NotFound

        if (response.instrumental == true) return Lyrics.Instrumental
        val synced = response.syncedLyrics?.let { parseLrc(it) }.orEmpty()
        if (synced.isNotEmpty()) return Lyrics.Synced(synced)
        val plain = response.plainLyrics?.takeIf { it.isNotBlank() }
        return if (plain != null) Lyrics.Plain(plain) else Lyrics.NotFound
    }
}
