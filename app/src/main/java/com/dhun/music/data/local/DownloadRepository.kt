package com.dhun.music.data.local

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.dhun.music.data.model.Track
import com.dhun.music.data.remote.Network
import com.google.gson.Gson
import com.mpatric.mp3agic.ID3v24Tag
import com.mpatric.mp3agic.Mp3File
import com.google.gson.reflect.TypeToken
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.Request
import java.io.File

data class DownloadEntry(val track: Track, val path: String)

private val Context.downloadDataStore by preferencesDataStore(name = "dhun_downloads")

/**
 * Offline downloads. Audio files are saved in app-private storage
 * (filesDir/audio) and played from there, so they work with no network.
 */
class DownloadRepository(
    private val context: Context,
    private val scope: CoroutineScope,
    private val settings: SettingsStore
) {

    private val gson = Gson()
    private val key = stringPreferencesKey("downloads_json")
    private val audioDir: File = File(context.filesDir, "audio").also { it.mkdirs() }

    private val _entries = MutableStateFlow<List<DownloadEntry>>(emptyList())
    val entries: StateFlow<List<DownloadEntry>> = _entries.asStateFlow()

    private val _progress = MutableStateFlow<Map<String, Float>>(emptyMap())
    val progress: StateFlow<Map<String, Float>> = _progress.asStateFlow()

    /** trackId -> reason, so the Downloads screen can offer a retry. */
    private val _failed = MutableStateFlow<Map<String, String>>(emptyMap())
    val failed: StateFlow<Map<String, String>> = _failed.asStateFlow()

    init {
        scope.launch {
            context.downloadDataStore.data.collectLatest { prefs ->
                val raw = prefs[key] ?: return@collectLatest
                val type = object : TypeToken<List<DownloadEntry>>() {}.type
                val parsed = runCatching { gson.fromJson<List<DownloadEntry>>(raw, type) }
                    .getOrNull()
                    .orEmpty()
                _entries.value = parsed.filter { File(it.path).exists() }
            }
        }
    }

    fun localPath(trackId: String): String? =
        _entries.value.firstOrNull { it.track.id == trackId }?.path?.takeIf { File(it).exists() }

    fun isDownloaded(trackId: String): Boolean = localPath(trackId) != null

    fun download(track: Track) {
        if (track.streamUrl.isBlank() || isDownloaded(track.id)) return
        if (_progress.value.containsKey(track.id)) return

        scope.launch(Dispatchers.IO) {
            val quality = DownloadQuality.from(
                runCatching { settings.downloadQuality.first() }.getOrNull()
            )
            val downloadUrl = quality.applyToUrl(track.streamUrl)
            val target = File(audioDir, "${track.id}.mp3")
            val part = File(audioDir, "${track.id}.part")
            _progress.value = _progress.value + (track.id to 0f)

            val finished = runCatching {
                val request = Request.Builder().url(downloadUrl).build()
                Network.http.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) throw IllegalStateException("HTTP ${response.code}")
                    val body = response.body ?: throw IllegalStateException("Empty response body")
                    val total = body.contentLength()
                    part.outputStream().use { out ->
                        body.byteStream().use { input ->
                            val buffer = ByteArray(64 * 1024)
                            var written = 0L
                            while (true) {
                                val read = input.read(buffer)
                                if (read <= 0) break
                                out.write(buffer, 0, read)
                                written += read
                                if (total > 0L) {
                                    _progress.value = _progress.value + (
                                        track.id to (written.toFloat() / total.toFloat()).coerceIn(0f, 1f)
                                        )
                                }
                            }
                        }
                    }
                }
                if (part.length() <= 0L) throw IllegalStateException("Downloaded file is empty")
                if (target.exists()) target.delete()
                part.renameTo(target)
                target.exists()
            }.getOrDefault(false)

            _progress.value = _progress.value - track.id

            if (finished && target.exists()) {
                embedTags(target, track)
                val next = _entries.value.filterNot { it.track.id == track.id } +
                    DownloadEntry(track, target.absolutePath)
                _entries.value = next
                _failed.value = _failed.value - track.id
                persist(next)
            } else {
                part.delete()
                _failed.value = _failed.value + (track.id to "Download fail ho gaya")
            }
        }
    }

    fun retry(track: Track) {
        _failed.value = _failed.value - track.id
        download(track)
    }

    fun clearFailure(trackId: String) {
        _failed.value = _failed.value - trackId
    }

    /** Deletes downloads older than [days] (0 = keep everything). */
    suspend fun cleanupOlderThan(days: Int) {
        if (days <= 0) return
        val cutoff = System.currentTimeMillis() - days * 24L * 60L * 60L * 1000L
        withContext(Dispatchers.IO) {
            val keep = mutableListOf<DownloadEntry>()
            _entries.value.forEach { entry ->
                val file = File(entry.path)
                if (file.exists() && file.lastModified() >= cutoff) {
                    keep += entry
                } else {
                    runCatching { file.delete() }
                }
            }
            if (keep.size != _entries.value.size) {
                _entries.value = keep
                persist(keep)
            }
        }
    }

    /**
     * Writes ID3 tags (title/artist/album + artwork) into the downloaded MP3.
     * Other formats are left untouched — no fake "tagged" state.
     */
    private fun embedTags(file: File, track: Track) {
        if (!file.name.endsWith(".mp3", ignoreCase = true)) return
        runCatching {
            val artworkBytes = fetchArtwork(track.imageUrl)
            val mp3 = Mp3File(file)
            val tag = if (mp3.hasId3v2Tag()) mp3.id3v2Tag else ID3v24Tag()
            tag.title = track.title
            tag.artist = track.artist
            tag.album = track.album
            if (artworkBytes != null) {
                tag.setAlbumImage(artworkBytes, "image/jpeg")
            }
            mp3.id3v2Tag = tag

            val tagged = File(file.parentFile, file.nameWithoutExtension + ".tagged.mp3")
            mp3.save(tagged.absolutePath)
            if (tagged.exists() && tagged.length() > 0) {
                file.delete()
                tagged.renameTo(file)
            } else {
                tagged.delete()
            }
        }
    }

    private fun fetchArtwork(url: String): ByteArray? {
        if (url.isBlank()) return null
        return runCatching {
            val request = Request.Builder().url(url).build()
            Network.http.newCall(request).execute().use { response ->
                val body = response.body ?: return null
                if (body.contentLength() > 2L * 1024L * 1024L) return null
                body.bytes()
            }
        }.getOrNull()
    }

    fun remove(trackId: String) {
        val entry = _entries.value.firstOrNull { it.track.id == trackId } ?: return
        File(entry.path).delete()
        val next = _entries.value.filterNot { it.track.id == trackId }
        _entries.value = next
        persist(next)
    }

    private fun persist(list: List<DownloadEntry>) {
        scope.launch {
            context.downloadDataStore.edit { it[key] = gson.toJson(list) }
        }
    }
}
