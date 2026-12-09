package com.dhun.music

import com.dhun.music.data.backup.BackupPayload
import com.dhun.music.data.backup.BackupSettings
import com.dhun.music.data.model.LibraryState
import com.dhun.music.data.model.Playlist
import com.dhun.music.data.model.Track
import com.google.gson.Gson
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BackupPayloadTest {

    private val gson = Gson()

    @Test
    fun librarySurvivesJsonRoundTrip() {
        val payload = BackupPayload(
            library = LibraryState(
                liked = listOf(Track(id = "1", title = "Song", artist = "Artist")),
                playlists = listOf(Playlist(id = "p1", name = "Chill", tracks = emptyList()))
            ),
            settings = BackupSettings(themeMode = "dark", accentId = "violet", blurPercent = 60)
        )

        val json = gson.toJson(payload)
        val restored = gson.fromJson(json, BackupPayload::class.java)

        assertEquals(1, restored.library.liked.size)
        assertEquals("Song", restored.library.liked[0].title)
        assertEquals("Chill", restored.library.playlists[0].name)
        assertEquals("violet", restored.settings?.accentId)
        assertEquals(60, restored.settings?.blurPercent)
        assertTrue(restored.version == 1)
    }

    @Test
    fun emptyLibraryIsStillValid() {
        val restored = gson.fromJson(gson.toJson(BackupPayload()), BackupPayload::class.java)
        assertTrue(restored.library.liked.isEmpty())
        assertTrue(restored.library.playlists.isEmpty())
    }
}
