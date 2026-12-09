package com.dhun.music.data.backup

import com.dhun.music.data.local.LibraryRepository
import com.dhun.music.data.local.SettingsStore
import com.dhun.music.data.model.LibraryState
import com.google.gson.Gson
import kotlinx.coroutines.flow.first

data class BackupSettings(
    val themeMode: String? = null,
    val visualMode: String? = null,
    val accentId: String? = null,
    val playerLayout: String? = null,
    val blurPercent: Int? = null,
    val skipSilence: Boolean? = null
)

data class BackupPayload(
    val version: Int = 1,
    val createdAt: Long = System.currentTimeMillis(),
    val library: LibraryState = LibraryState(),
    val settings: BackupSettings? = null
)

/** One JSON file holds liked songs, playlists and the visible settings. */
class BackupManager(
    private val library: LibraryRepository,
    private val settings: SettingsStore
) {

    private val gson = Gson()

    suspend fun exportJson(): String {
        val payload = BackupPayload(
            library = library.state.value,
            settings = BackupSettings(
                themeMode = settings.themeMode.first(),
                visualMode = settings.visualMode.first(),
                accentId = settings.accentId.first(),
                playerLayout = settings.playerLayout.first(),
                blurPercent = settings.blurPercent.first(),
                skipSilence = settings.skipSilence.first()
            )
        )
        return gson.toJson(payload)
    }

    suspend fun importJson(text: String): Result<String> = runCatching {
        val payload = gson.fromJson(text, BackupPayload::class.java)
            ?: throw IllegalStateException("Backup file padhi nahi ja saki.")
        if (payload.version > 1) {
            throw IllegalStateException("Ye backup naye version ka hai (v${payload.version}).")
        }
        library.replaceAll(payload.library)
        payload.settings?.let { saved ->
            saved.themeMode?.let { settings.setThemeMode(it) }
            saved.visualMode?.let { settings.setVisualMode(it) }
            saved.accentId?.let { settings.setAccent(it) }
            saved.playerLayout?.let { settings.setPlayerLayout(it) }
            saved.blurPercent?.let { settings.setBlurPercent(it) }
            saved.skipSilence?.let { settings.setSkipSilence(it) }
        }
        "Restore ho gaya: ${payload.library.liked.size} liked songs, ${payload.library.playlists.size} playlists."
    }
}
