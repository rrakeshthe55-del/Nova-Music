package com.dhun.music.data.remote

import com.dhun.music.data.model.Lyrics
import com.dhun.music.data.model.LyricsLine
import com.dhun.music.data.model.LyricsWord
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

/** Enhanced LRC puts word timings inline: <mm:ss.xx>word */
private val WORD_TAG = Regex("<(\\d{1,2}):(\\d{1,2})(?:[.:](\\d{1,3}))?>")

private fun timeOf(minutes: String, seconds: String, fraction: String): Long {
    val min = minutes.toLongOrNull() ?: 0L
    val sec = seconds.toLongOrNull() ?: 0L
    val millis = if (fraction.isEmpty()) {
        0L
    } else {
        fraction.padEnd(3, '0').take(3).toLongOrNull() ?: 0L
    }
    return min * 60000L + sec * 1000L + millis
}

fun parseLrc(lrc: String): List<LyricsLine> {
    return lrc.lineSequence().mapNotNull { raw ->
        val match = LRC_TAG.find(raw) ?: return@mapNotNull null
        val lineTime = timeOf(match.groupValues[1], match.groupValues[2], match.groupValues[3])
        val body = raw.substring(match.range.last + 1)

        val words = mutableListOf<LyricsWord>()
        var hasWordTags = false
        var cursor = 0
        var wordTime = lineTime
        for (wordMatch in WORD_TAG.findAll(body)) {
            hasWordTags = true
            val chunk = body.substring(cursor, wordMatch.range.first)
            if (chunk.isNotBlank()) words += LyricsWord(wordTime, chunk)
            wordTime = timeOf(
                wordMatch.groupValues[1],
                wordMatch.groupValues[2],
                wordMatch.groupValues[3]
            )
            cursor = wordMatch.range.last + 1
        }
        val tail = body.substring(cursor)
        if (hasWordTags && tail.isNotBlank()) words += LyricsWord(wordTime, tail)

        val text = body.replace(WORD_TAG, "").trim()
        if (text.isEmpty()) {
            null
        } else {
            LyricsLine(
                timeMs = lineTime,
                text = text,
                words = if (hasWordTags) words.filter { it.text.isNotBlank() } else emptyList()
            )
        }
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
