package com.dhun.music.vm

import androidx.lifecycle.ViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import androidx.lifecycle.viewModelScope
import com.dhun.music.BuildConfig
import com.dhun.music.data.local.DownloadEntry
import com.dhun.music.data.local.DownloadRepository
import com.dhun.music.data.local.LibraryRepository
import com.dhun.music.data.local.SettingsStore
import com.dhun.music.data.model.LibraryState
import com.dhun.music.data.model.Track
import com.dhun.music.data.repo.HistoryRepository
import com.dhun.music.data.repo.MusicRepository
import com.dhun.music.data.source.SourceManager
import com.dhun.music.data.source.SourceResults
import com.dhun.music.playback.PlayerConnection
import com.dhun.music.playback.PlayerUiState
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class HomeSection(val title: String, val tracks: List<Track>)

data class HomeUiState(
    val loading: Boolean = true,
    val recent: List<Track> = emptyList(),
    val trending: List<Track> = emptyList(),
    val newReleases: List<Track> = emptyList(),
    val sections: List<HomeSection> = emptyList(),
    val error: String? = null,
    val needsKey: Boolean = false
)

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val sources: SourceManager,
    private val history: HistoryRepository,
    private val music: MusicRepository
) : ViewModel() {

    private val _state = MutableStateFlow(HomeUiState())
    val state: StateFlow<HomeUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            history.recent.collect { recent ->
                _state.value = _state.value.copy(recent = recent)
            }
        }
        load()
    }

    fun load() {
        viewModelScope.launch {
            _state.value = _state.value.copy(loading = true, error = null, needsKey = false)
            val hasKey = music.clientId().isNotBlank()
            runCatching {
                val trending = sources.trending(20)
                val fresh = sources.newReleases(20)
                val collections = sources.collections().map { HomeSection(it.first, it.second) }
                Triple(trending, fresh, collections)
            }
                .onSuccess { (trending, fresh, collections) ->
                    val empty = trending.isEmpty() && fresh.isEmpty() && collections.isEmpty()
                    _state.value = _state.value.copy(
                        loading = false,
                        trending = trending,
                        newReleases = fresh,
                        sections = collections,
                        error = if (empty) {
                            "Abhi koi source data nahi mila. Jamendo client id daalein, ya device par audio files hon."
                        } else null,
                        needsKey = empty && !hasKey
                    )
                }
                .onFailure { error ->
                    _state.value = _state.value.copy(
                        loading = false,
                        error = error.message ?: "Home load nahi hua.",
                        needsKey = !hasKey
                    )
                }
        }
    }
}

data class SearchUiState(
    val query: String = "",
    val loading: Boolean = false,
    val groups: List<SourceResults> = emptyList(),
    val recent: List<String> = emptyList(),
    val error: String? = null,
    val sourceFilter: String? = null
) {
    val visibleGroups: List<SourceResults>
        get() = if (sourceFilter == null) groups else groups.filter { it.source.id == sourceFilter }

    val total: Int get() = visibleGroups.sumOf { it.tracks.size }

    val availableFilters: List<Pair<String, String>>
        get() = groups.map { it.source.id to it.source.name }
}

@HiltViewModel
class SearchViewModel @Inject constructor(
    private val sources: SourceManager,
    private val settings: SettingsStore
) : ViewModel() {

    private val _state = MutableStateFlow(SearchUiState())
    val state: StateFlow<SearchUiState> = _state.asStateFlow()
    private var searchJob: Job? = null

    init {
        viewModelScope.launch {
            settings.recentSearches.collect { recent ->
                _state.value = _state.value.copy(recent = recent)
            }
        }
    }

    fun onQueryChange(query: String) {
        _state.value = _state.value.copy(query = query)
        searchJob?.cancel()
        if (query.isBlank()) {
            _state.value = _state.value.copy(groups = emptyList(), loading = false, error = null)
            return
        }
        searchJob = viewModelScope.launch {
            delay(400L)
            _state.value = _state.value.copy(loading = true, error = null)
            runCatching { sources.search(query) }
                .onSuccess { groups ->
                    _state.value = _state.value.copy(loading = false, groups = groups)
                    if (groups.isNotEmpty()) settings.addRecentSearch(query)
                }
                .onFailure { error ->
                    _state.value = _state.value.copy(
                        loading = false,
                        groups = emptyList(),
                        error = error.message ?: "Search fail ho gaya."
                    )
                }
        }
    }

    fun searchNow(query: String) {
        onQueryChange(query)
    }

    fun clearRecent() {
        viewModelScope.launch { settings.clearRecentSearches() }
    }

    fun removeRecent(query: String) {
        viewModelScope.launch { settings.removeRecentSearch(query) }
    }

    fun setSourceFilter(sourceId: String?) {
        _state.value = _state.value.copy(sourceFilter = sourceId)
    }
}

@HiltViewModel
class LibraryViewModel @Inject constructor(private val library: LibraryRepository) : ViewModel() {

    val state: StateFlow<LibraryState> = library.state

    fun toggleLike(track: Track) = library.toggleLike(track)

    fun isLiked(trackId: String): Boolean = library.isLiked(trackId)

    fun createPlaylist(name: String): String = library.createPlaylist(name)

    fun addToPlaylist(playlistId: String, track: Track) = library.addToPlaylist(playlistId, track)

    fun removeFromPlaylist(playlistId: String, trackId: String) =
        library.removeFromPlaylist(playlistId, trackId)

    fun renamePlaylist(playlistId: String, name: String) = library.renamePlaylist(playlistId, name)

    fun deletePlaylist(playlistId: String) = library.deletePlaylist(playlistId)

    fun playlist(playlistId: String) = library.state.value.playlists.firstOrNull { it.id == playlistId }
}

@HiltViewModel
class PlayerViewModel @Inject constructor(
    private val player: PlayerConnection,
    private val music: MusicRepository,
    private val downloads: DownloadRepository,
    private val history: HistoryRepository,
    private val settings: SettingsStore
) : ViewModel() {

    private val _lyricsOffsetMs = MutableStateFlow(0)
    val lyricsOffsetMs: StateFlow<Int> = _lyricsOffsetMs.asStateFlow()

    init {
        viewModelScope.launch {
            settings.lyricsOffsetMs.collect { offset -> _lyricsOffsetMs.value = offset }
        }
    }

    fun setLyricsOffset(ms: Int) {
        viewModelScope.launch { settings.setLyricsOffset(ms) }
    }

    val state: StateFlow<PlayerUiState> = player.state

    private val _similar = MutableStateFlow<List<Track>>(emptyList())
    val similar: StateFlow<List<Track>> = _similar.asStateFlow()

    val fallbackOffer: StateFlow<com.dhun.music.playback.AlternativeOffer?> = player.fallbackOffer

    val downloadEntries: StateFlow<List<DownloadEntry>> = downloads.entries
    val downloadProgress: StateFlow<Map<String, Float>> = downloads.progress

    fun playList(tracks: List<Track>, startIndex: Int) {
        player.playTracks(tracks, startIndex)
        tracks.getOrNull(startIndex)?.let { history.record(it) }
    }

    fun playAt(index: Int) = player.playAt(index)

    fun toggle() = player.togglePlayPause()

    fun next() = player.next()

    fun previous() = player.previous()

    fun seekTo(positionMs: Long) = player.seekTo(positionMs)

    fun setShuffle(enabled: Boolean) = player.setShuffle(enabled)

    fun cycleRepeat() = player.cycleRepeat()

    fun setVolume(volume: Float) = player.setVolume(volume)

    fun setRadioEnabled(enabled: Boolean) = player.setRadioEnabled(enabled)

    fun playNext(track: Track) = player.playNext(track)

    fun addToQueue(track: Track) = player.addToQueue(track)

    fun removeFromQueue(index: Int) = player.removeFromQueue(index)

    fun moveInQueue(from: Int, to: Int) = player.moveInQueue(from, to)

    fun clearQueue() = player.clearQueue()

    fun setPlaybackSpeed(speed: Float) = player.setPlaybackSpeed(speed)

    fun acceptFallback() = player.acceptFallback()

    fun skipFailedTrack() = player.skipFailedTrack()

    fun dismissFallback() = player.dismissFallback()

    fun startSleepTimer(minutes: Int) = player.startSleepTimer(minutes)

    fun stopAfterCurrentTrack() = player.stopAfterCurrentTrack()

    fun cancelSleepTimer() = player.cancelSleepTimer()

    fun download(track: Track) = downloads.download(track)

    fun removeDownload(trackId: String) = downloads.remove(trackId)

    fun isDownloaded(trackId: String): Boolean = downloads.isDownloaded(trackId)

    fun loadSimilar(trackId: String) {
        viewModelScope.launch {
            _similar.value = emptyList()
            runCatching { music.similar(trackId) }
                .onSuccess { _similar.value = it.filterNot { track -> track.id == trackId } }
        }
    }
}

data class SettingsUiState(
    val clientId: String = "",
    val saved: Boolean = false,
    val error: String? = null,
    val themeMode: String = "system",
    val visualMode: String = "glass",
    val accentId: String = "orange",
    val blurPercent: Int = 40,
    val playerLayout: String = "classic",
    val skipSilence: Boolean = true,
    val crossfadeEnabled: Boolean = false,
    val crossfadeSeconds: Int = 6,
    val wifiQuality: String = "normal",
    val mobileQuality: String = "low",
    val bufferSize: String = "medium",
    val retryLimit: Int = 1,
    val networkTimeoutSec: Int = 20,
    val downloadCleanupDays: Int = 0,
    val translatorUrl: String = "",
    val translationTarget: String = "hi",
    val downloadQuality: String = "normal",
    val scrobbleEnabled: Boolean = false,
    val listenBrainzToken: String = "",
    val lastFmApiKey: String = "",
    val lastFmSecret: String = "",
    val lastFmSession: String = "",
    val scrobbleMessage: String? = null
)

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val settings: SettingsStore,
    private val music: MusicRepository,
    private val scrobbler: com.dhun.music.data.scrobble.Scrobbler
) : ViewModel() {

    private val _state = MutableStateFlow(SettingsUiState())
    val state: StateFlow<SettingsUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            settings.clientId.collect { stored ->
                if (!_state.value.saved) {
                    val shown = stored.ifBlank { BuildConfig.JAMENDO_CLIENT_ID }
                    _state.value = _state.value.copy(clientId = shown)
                }
            }
        }
        viewModelScope.launch {
            settings.themeMode.collect { mode -> _state.value = _state.value.copy(themeMode = mode) }
        }
        viewModelScope.launch {
            settings.visualMode.collect { mode -> _state.value = _state.value.copy(visualMode = mode) }
        }
        viewModelScope.launch {
            settings.accentId.collect { id -> _state.value = _state.value.copy(accentId = id) }
        }
        viewModelScope.launch {
            settings.blurPercent.collect { value -> _state.value = _state.value.copy(blurPercent = value) }
        }
        viewModelScope.launch {
            settings.playerLayout.collect { layout -> _state.value = _state.value.copy(playerLayout = layout) }
        }
        viewModelScope.launch {
            settings.skipSilence.collect { enabled -> _state.value = _state.value.copy(skipSilence = enabled) }
        }
        viewModelScope.launch {
            settings.crossfadeEnabled.collect { on -> _state.value = _state.value.copy(crossfadeEnabled = on) }
        }
        viewModelScope.launch {
            settings.crossfadeSeconds.collect { sec -> _state.value = _state.value.copy(crossfadeSeconds = sec) }
        }
        viewModelScope.launch {
            settings.wifiQuality.collect { q -> _state.value = _state.value.copy(wifiQuality = q) }
        }
        viewModelScope.launch {
            settings.mobileQuality.collect { q -> _state.value = _state.value.copy(mobileQuality = q) }
        }
        viewModelScope.launch {
            settings.bufferSize.collect { b -> _state.value = _state.value.copy(bufferSize = b) }
        }
        viewModelScope.launch {
            settings.retryLimit.collect { r -> _state.value = _state.value.copy(retryLimit = r) }
        }
        viewModelScope.launch {
            settings.networkTimeoutSec.collect { t -> _state.value = _state.value.copy(networkTimeoutSec = t) }
        }
        viewModelScope.launch {
            settings.downloadCleanupDays.collect { d ->
                _state.value = _state.value.copy(downloadCleanupDays = d)
            }
        }
        viewModelScope.launch {
            settings.translatorUrl.collect { url ->
                _state.value = _state.value.copy(translatorUrl = url)
            }
        }
        viewModelScope.launch {
            settings.translationTarget.collect { lang ->
                _state.value = _state.value.copy(translationTarget = lang)
            }
        }
        viewModelScope.launch {
            settings.downloadQuality.collect { quality ->
                _state.value = _state.value.copy(downloadQuality = quality)
            }
        }
        viewModelScope.launch {
            settings.scrobbleEnabled.collect { on ->
                _state.value = _state.value.copy(scrobbleEnabled = on)
            }
        }
        viewModelScope.launch {
            settings.listenBrainzToken.collect { token ->
                _state.value = _state.value.copy(listenBrainzToken = token)
            }
        }
        viewModelScope.launch {
            settings.lastFmApiKey.collect { key -> _state.value = _state.value.copy(lastFmApiKey = key) }
        }
        viewModelScope.launch {
            settings.lastFmSecret.collect { secret ->
                _state.value = _state.value.copy(lastFmSecret = secret)
            }
        }
        viewModelScope.launch {
            settings.lastFmSessionKey.collect { session ->
                _state.value = _state.value.copy(lastFmSession = session)
            }
        }
    }

    fun onClientIdChange(value: String) {
        _state.value = _state.value.copy(clientId = value, saved = false, error = null)
    }

    fun setThemeMode(mode: String) {
        viewModelScope.launch { settings.setThemeMode(mode) }
    }

    fun setVisualMode(mode: String) {
        viewModelScope.launch { settings.setVisualMode(mode) }
    }

    fun setAccent(id: String) {
        viewModelScope.launch { settings.setAccent(id) }
    }

    fun setBlurPercent(value: Int) {
        viewModelScope.launch { settings.setBlurPercent(value) }
    }

    fun setPlayerLayout(layout: String) {
        viewModelScope.launch { settings.setPlayerLayout(layout) }
    }

    fun setSkipSilence(enabled: Boolean) {
        viewModelScope.launch { settings.setSkipSilence(enabled) }
    }

    fun setCrossfade(enabled: Boolean) {
        viewModelScope.launch { settings.setCrossfade(enabled) }
    }

    fun setCrossfadeSeconds(seconds: Int) {
        viewModelScope.launch { settings.setCrossfadeSeconds(seconds) }
    }

    fun setWifiQuality(quality: String) {
        viewModelScope.launch { settings.setWifiQuality(quality) }
    }

    fun setMobileQuality(quality: String) {
        viewModelScope.launch { settings.setMobileQuality(quality) }
    }

    fun setBufferSize(size: String) {
        viewModelScope.launch { settings.setBufferSize(size) }
    }

    fun setRetryLimit(limit: Int) {
        viewModelScope.launch { settings.setRetryLimit(limit) }
    }

    fun setNetworkTimeout(seconds: Int) {
        viewModelScope.launch { settings.setNetworkTimeout(seconds) }
    }

    fun setDownloadCleanupDays(days: Int) {
        viewModelScope.launch { settings.setDownloadCleanupDays(days) }
    }

    fun setScrobbleEnabled(enabled: Boolean) {
        viewModelScope.launch { settings.setScrobbleEnabled(enabled) }
    }

    fun setListenBrainzToken(token: String) {
        viewModelScope.launch {
            settings.setListenBrainzToken(token)
            _state.value = _state.value.copy(scrobbleMessage = "ListenBrainz token save ho gaya.")
        }
    }

    fun setLastFmCredentials(apiKey: String, secret: String, session: String) {
        viewModelScope.launch {
            settings.setLastFmCredentials(apiKey, secret, session)
            _state.value = _state.value.copy(scrobbleMessage = "Last.fm credentials save ho gaye.")
        }
    }

    fun testListenBrainz() {
        viewModelScope.launch {
            _state.value = _state.value.copy(scrobbleMessage = "Test chal raha hai…")
            scrobbler.testListenBrainz().fold(
                onSuccess = { message -> _state.value = _state.value.copy(scrobbleMessage = message) },
                onFailure = { error ->
                    _state.value = _state.value.copy(
                        scrobbleMessage = error.message ?: "Test fail ho gaya."
                    )
                }
            )
        }
    }

    fun setDownloadQuality(quality: String) {
        viewModelScope.launch { settings.setDownloadQuality(quality) }
    }

    fun setTranslatorUrl(url: String) {
        viewModelScope.launch { settings.setTranslatorUrl(url) }
    }

    fun setTranslationTarget(language: String) {
        viewModelScope.launch { settings.setTranslationTarget(language) }
    }

    fun save() {
        val value = _state.value.clientId.trim()
        if (value.isEmpty()) {
            _state.value = _state.value.copy(error = "Client ID khaali nahi ho sakta.")
            return
        }
        viewModelScope.launch {
            settings.setClientId(value)
            val works = runCatching { music.home().isNotEmpty() }.getOrDefault(false)
            _state.value = _state.value.copy(
                saved = works,
                error = if (works) null else "Client ID save hui, lekin Jamendo se response nahi aaya. ID aur internet check karein."
            )
        }
    }
}
