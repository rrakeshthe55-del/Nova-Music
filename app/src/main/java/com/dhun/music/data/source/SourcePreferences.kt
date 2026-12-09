package com.dhun.music.data.source

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.google.gson.Gson
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

data class SubsonicConfig(
    val baseUrl: String = "",
    val user: String = "",
    val password: String = ""
) {
    val isConfigured: Boolean
        get() = baseUrl.isNotBlank() && user.isNotBlank() && password.isNotBlank()
}

private val Context.sourceDataStore by preferencesDataStore(name = "nova_sources")

/** Which providers are on, in what order, and the credentials of user-owned servers. */
class SourcePreferences(private val context: Context) {

    private val gson = Gson()
    private val enabledKey = stringPreferencesKey("enabled_ids")
    private val priorityKey = stringPreferencesKey("priority")
    private val subsonicKey = stringPreferencesKey("subsonic_config")

    val enabledIds: Flow<Set<String>> = context.sourceDataStore.data.map { prefs ->
        val raw = prefs[enabledKey] ?: return@map DEFAULT_ENABLED
        runCatching { gson.fromJson(raw, Array<String>::class.java).toSet() }
            .getOrDefault(DEFAULT_ENABLED)
    }

    val priority: Flow<List<String>> = context.sourceDataStore.data.map { prefs ->
        val raw = prefs[priorityKey] ?: return@map DEFAULT_PRIORITY
        runCatching { gson.fromJson(raw, Array<String>::class.java).toList() }
            .getOrDefault(DEFAULT_PRIORITY)
    }

    val subsonic: Flow<SubsonicConfig> = context.sourceDataStore.data.map { prefs ->
        val raw = prefs[subsonicKey] ?: return@map SubsonicConfig()
        runCatching { gson.fromJson(raw, SubsonicConfig::class.java) }.getOrDefault(SubsonicConfig())
    }

    suspend fun setEnabled(id: String, enabled: Boolean) {
        val current = runCatching { enabledIds.first() }.getOrDefault(DEFAULT_ENABLED)
        val next = if (enabled) current + id else current - id
        context.sourceDataStore.edit { it[enabledKey] = gson.toJson(next.toTypedArray()) }
    }

    suspend fun setPriority(order: List<String>) {
        context.sourceDataStore.edit { it[priorityKey] = gson.toJson(order.toTypedArray()) }
    }

    suspend fun saveSubsonic(config: SubsonicConfig) {
        context.sourceDataStore.edit { it[subsonicKey] = gson.toJson(config) }
    }

    companion object {
        val DEFAULT_PRIORITY = listOf("local", "jamendo", "audius", "subsonic")
        val DEFAULT_ENABLED = setOf("local", "jamendo")
    }
}
