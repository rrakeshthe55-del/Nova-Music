package com.dhun.music.data.local

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.dhun.music.data.model.Track
import com.google.gson.Gson
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext

data class SavedQueue(val tracks: List<Track>, val index: Int, val positionMs: Long)

private val Context.queueDataStore by preferencesDataStore(name = "nova_queue")

/** Keeps the queue across app restarts; restoring never starts playback by itself. */
class QueueStore(private val context: Context) {

    private val gson = Gson()
    private val key = stringPreferencesKey("queue_json")

    suspend fun save(tracks: List<Track>, index: Int, positionMs: Long) {
        if (tracks.isEmpty()) return
        val payload = gson.toJson(SavedQueue(tracks = tracks, index = index, positionMs = positionMs))
        withContext(Dispatchers.IO) {
            runCatching { context.queueDataStore.edit { it[key] = payload } }
        }
    }

    suspend fun load(): SavedQueue? = withContext(Dispatchers.IO) {
        runCatching {
            val prefs = context.queueDataStore.data.first()
            prefs[key]?.let { gson.fromJson(it, SavedQueue::class.java) }
        }.getOrNull()
    }

    suspend fun clear() {
        withContext(Dispatchers.IO) {
            runCatching { context.queueDataStore.edit { it.remove(key) } }
        }
    }
}
