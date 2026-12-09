package com.dhun.music.data.local

import com.dhun.music.data.model.Track

/**
 * Minimal M3U/M3U8 handling: enough to move a playlist between players.
 * Imported entries become plain URL tracks — nothing is downloaded.
 */
object M3u {

    fun build(tracks: List<Track>, name: String): String {
        val builder = StringBuilder()
        builder.append("#EXTM3U\n")
        builder.append("#PLAYLIST:").append(name).append('\n')
        tracks.forEach { track ->
            builder.append("#EXTINF:")
                .append(track.durationSec)
                .append(',')
                .append(track.artist)
                .append(" - ")
                .append(track.title)
                .append('\n')
            builder.append(track.streamUrl).append('\n')
        }
        return builder.toString()
    }

    fun parse(text: String): List<Track> {
        val tracks = mutableListOf<Track>()
        var pendingTitle: String? = null
        var pendingArtist = ""
        var pendingDuration = 0

        text.lineSequence().forEach { rawLine ->
            val line = rawLine.trim()
            when {
                line.isEmpty() || line.startsWith("#EXTM3U") || line.startsWith("#PLAYLIST:") -> Unit
                line.startsWith("#EXTINF:") -> {
                    val payload = line.removePrefix("#EXTINF:")
                    val commaIndex = payload.indexOf(',')
                    val durationPart = if (commaIndex > 0) payload.substring(0, commaIndex) else ""
                    val label = if (commaIndex >= 0) payload.substring(commaIndex + 1) else payload
                    pendingDuration = durationPart.toIntOrNull() ?: 0
                    val separator = label.indexOf(" - ")
                    if (separator > 0) {
                        pendingArtist = label.substring(0, separator).trim()
                        pendingTitle = label.substring(separator + 3).trim()
                    } else {
                        pendingArtist = ""
                        pendingTitle = label.trim()
                    }
                }
                line.startsWith("#") -> Unit
                else -> {
                    if (line.startsWith("http://") || line.startsWith("https://") ||
                        line.startsWith("content://") || line.startsWith("file://")
                    ) {
                        val title = pendingTitle?.takeIf { it.isNotBlank() }
                            ?: line.substringAfterLast('/').ifBlank { "M3U track" }
                        tracks += Track(
                            id = "m3u-${line.hashCode()}-${tracks.size}",
                            title = title,
                            artist = pendingArtist.ifBlank { "Unknown artist" },
                            durationSec = pendingDuration,
                            streamUrl = line,
                            provider = "M3U"
                        )
                    }
                    pendingTitle = null
                    pendingArtist = ""
                    pendingDuration = 0
                }
            }
        }
        return tracks
    }
}
