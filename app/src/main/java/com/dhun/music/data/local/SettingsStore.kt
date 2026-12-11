package com.dhun.music.data.local

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.settingsDataStore by preferencesDataStore(name = "dhun_settings")

class SettingsStore(private val context: Context) {

    private val gson = Gson()
    private val clientIdKey = stringPreferencesKey("jamendo_client_id")
    private val recentKey = stringPreferencesKey("recent_searches")
    private val themeKey = stringPreferencesKey("theme_mode")
    private val visualKey = stringPreferencesKey("visual_mode")
    private val accentKey = stringPreferencesKey("accent_id")
    private val blurKey = androidx.datastore.preferences.core.intPreferencesKey("blur_percent")
    private val playerLayoutKey = stringPreferencesKey("player_layout")
    private val skipSilenceKey = androidx.datastore.preferences.core.booleanPreferencesKey("skip_silence")
    private val crossfadeKey = androidx.datastore.preferences.core.booleanPreferencesKey("crossfade_enabled")
    private val crossfadeSecKey = androidx.datastore.preferences.core.intPreferencesKey("crossfade_seconds")
    private val wifiQualityKey = stringPreferencesKey("wifi_quality")
    private val mobileQualityKey = stringPreferencesKey("mobile_quality")
    private val bufferKey = stringPreferencesKey("buffer_size")
    private val retryKey = androidx.datastore.preferences.core.intPreferencesKey("retry_limit")
    private val timeoutKey = androidx.datastore.preferences.core.intPreferencesKey("network_timeout")
    private val lyricsOffsetKey = androidx.datastore.preferences.core.intPreferencesKey("lyrics_offset_ms")
    private val cleanupKey = androidx.datastore.preferences.core.intPreferencesKey("download_cleanup_days")
    private val translatorUrlKey = stringPreferencesKey("translator_url")
    private val translationTargetKey = stringPreferencesKey("translation_target")
    private val downloadQualityKey = stringPreferencesKey("download_quality")
    private val scrobbleEnabledKey = androidx.datastore.preferences.core.booleanPreferencesKey("scrobble_enabled")
    private val listenBrainzKey = stringPreferencesKey("listenbrainz_token")
    private val lastFmKeyKey = stringPreferencesKey("lastfm_api_key")
    private val lastFmSecretKey = stringPreferencesKey("lastfm_secret")
    private val lastFmSessionPrefKey = stringPreferencesKey("lastfm_session")

    val clientId: Flow<String> = context.settingsDataStore.data.map { it[clientIdKey].orEmpty() }

    val themeMode: Flow<String> = context.settingsDataStore.data.map { it[themeKey] ?: "system" }

    val visualMode: Flow<String> = context.settingsDataStore.data.map { it[visualKey] ?: "glass" }

    val accentId: Flow<String> = context.settingsDataStore.data.map { it[accentKey] ?: "orange" }

    val blurPercent: Flow<Int> = context.settingsDataStore.data.map { it[blurKey] ?: 40 }

    val playerLayout: Flow<String> = context.settingsDataStore.data.map { it[playerLayoutKey] ?: "classic" }

    val skipSilence: Flow<Boolean> = context.settingsDataStore.data.map { it[skipSilenceKey] ?: true }

    val crossfadeEnabled: Flow<Boolean> = context.settingsDataStore.data.map { it[crossfadeKey] ?: false }

    val crossfadeSeconds: Flow<Int> = context.settingsDataStore.data.map { it[crossfadeSecKey] ?: 6 }

    val wifiQuality: Flow<String> = context.settingsDataStore.data.map { it[wifiQualityKey] ?: "normal" }

    val mobileQuality: Flow<String> = context.settingsDataStore.data.map { it[mobileQualityKey] ?: "low" }

    val bufferSize: Flow<String> = context.settingsDataStore.data.map { it[bufferKey] ?: "medium" }

    val retryLimit: Flow<Int> = context.settingsDataStore.data.map { it[retryKey] ?: 1 }

    val networkTimeoutSec: Flow<Int> = context.settingsDataStore.data.map { it[timeoutKey] ?: 20 }

    val lyricsOffsetMs: Flow<Int> = context.settingsDataStore.data.map { it[lyricsOffsetKey] ?: 0 }

    val downloadCleanupDays: Flow<Int> = context.settingsDataStore.data.map { it[cleanupKey] ?: 0 }

    val translatorUrl: Flow<String> = context.settingsDataStore.data.map { it[translatorUrlKey].orEmpty() }

    val translationTarget: Flow<String> =
        context.settingsDataStore.data.map { it[translationTargetKey] ?: "hi" }

    val downloadQuality: Flow<String> =
        context.settingsDataStore.data.map { it[downloadQualityKey] ?: "normal" }

    val scrobbleEnabled: Flow<Boolean> =
        context.settingsDataStore.data.map { it[scrobbleEnabledKey] ?: false }

    val listenBrainzToken: Flow<String> =
        context.settingsDataStore.data.map { it[listenBrainzKey].orEmpty() }

    val lastFmApiKey: Flow<String> =
        context.settingsDataStore.data.map { it[lastFmKeyKey].orEmpty() }

    val lastFmSecret: Flow<String> =
        context.settingsDataStore.data.map { it[lastFmSecretKey].orEmpty() }

    val lastFmSessionKey: Flow<String> =
        context.settingsDataStore.data.map { it[lastFmSessionPrefKey].orEmpty() }

    val recentSearches: Flow<List<String>> = context.settingsDataStore.data.map { prefs ->
        val raw = prefs[recentKey] ?: return@map emptyList()
        runCatching {
            val type = object : TypeToken<List<String>>() {}.type
            gson.fromJson<List<String>>(raw, type)
        }.getOrNull().orEmpty()
    }

    suspend fun currentClientId(): String = clientId.first()

    suspend fun setCrossfade(enabled: Boolean) {
        context.settingsDataStore.edit { it[crossfadeKey] = enabled }
    }

    suspend fun setCrossfadeSeconds(seconds: Int) {
        context.settingsDataStore.edit { it[crossfadeSecKey] = seconds.coerceIn(0, 12) }
    }

    suspend fun setWifiQuality(quality: String) {
        context.settingsDataStore.edit { it[wifiQualityKey] = quality }
    }

    suspend fun setMobileQuality(quality: String) {
        context.settingsDataStore.edit { it[mobileQualityKey] = quality }
    }

    suspend fun setScrobbleEnabled(enabled: Boolean) {
        context.settingsDataStore.edit { it[scrobbleEnabledKey] = enabled }
    }

    suspend fun setListenBrainzToken(token: String) {
        context.settingsDataStore.edit { it[listenBrainzKey] = token.trim() }
    }

    suspend fun setLastFmCredentials(apiKey: String, secret: String, session: String) {
        context.settingsDataStore.edit {
            it[lastFmKeyKey] = apiKey.trim()
            it[lastFmSecretKey] = secret.trim()
            it[lastFmSessionPrefKey] = session.trim()
        }
    }

    suspend fun setDownloadQuality(quality: String) {
        context.settingsDataStore.edit { it[downloadQualityKey] = quality }
    }

    suspend fun setTranslatorUrl(url: String) {
        context.settingsDataStore.edit { it[translatorUrlKey] = url.trim() }
    }

    suspend fun setTranslationTarget(language: String) {
        context.settingsDataStore.edit { it[translationTargetKey] = language }
    }

    suspend fun setDownloadCleanupDays(days: Int) {
        context.settingsDataStore.edit { it[cleanupKey] = days.coerceIn(0, 365) }
    }

    suspend fun setLyricsOffset(ms: Int) {
        context.settingsDataStore.edit { it[lyricsOffsetKey] = ms.coerceIn(-10000, 10000) }
    }

    suspend fun setRetryLimit(limit: Int) {
        context.settingsDataStore.edit { it[retryKey] = limit.coerceIn(0, 3) }
    }

    suspend fun setNetworkTimeout(seconds: Int) {
        context.settingsDataStore.edit { it[timeoutKey] = seconds.coerceIn(10, 60) }
    }

    suspend fun setBufferSize(size: String) {
        context.settingsDataStore.edit { it[bufferKey] = size }
    }

    suspend fun setSkipSilence(enabled: Boolean) {
        context.settingsDataStore.edit { it[skipSilenceKey] = enabled }
    }

    suspend fun setPlayerLayout(layout: String) {
        context.settingsDataStore.edit { it[playerLayoutKey] = layout }
    }

    suspend fun setVisualMode(mode: String) {
        context.settingsDataStore.edit { it[visualKey] = mode }
    }

    suspend fun setAccent(id: String) {
        context.settingsDataStore.edit { it[accentKey] = id }
    }

    suspend fun setBlurPercent(value: Int) {
        context.settingsDataStore.edit { it[blurKey] = value.coerceIn(0, 100) }
    }

    suspend fun setThemeMode(mode: String) {
        context.settingsDataStore.edit { it[themeKey] = mode }
    }

    suspend fun setClientId(value: String) {
        context.settingsDataStore.edit { it[clientIdKey] = value.trim() }
    }

    suspend fun addRecentSearch(query: String) {
        val cleaned = query.trim()
        if (cleaned.isEmpty()) return
        val current = recentSearches.first()
        val next = (listOf(cleaned) + current.filterNot { it.equals(cleaned, ignoreCase = true) }).take(10)
        context.settingsDataStore.edit { it[recentKey] = gson.toJson(next) }
    }

    suspend fun removeRecentSearch(query: String) {
        val current = recentSearches.first()
        val next = current.filterNot { it.equals(query, ignoreCase = true) }
        context.settingsDataStore.edit { it[recentKey] = gson.toJson(next) }
    }

    suspend fun clearRecentSearches() {
        context.settingsDataStore.edit { it[recentKey] = gson.toJson(emptyList<String>()) }
    }
}
