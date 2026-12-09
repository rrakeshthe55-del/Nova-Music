package com.dhun.music.vm

import androidx.lifecycle.ViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import androidx.lifecycle.viewModelScope
import com.dhun.music.data.source.SourceHealth
import com.dhun.music.data.source.SourceInfo
import com.dhun.music.data.source.SourceManager
import com.dhun.music.data.source.SourcePreferences
import com.dhun.music.data.source.SubsonicConfig
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class SourceCard(
    val info: SourceInfo,
    val enabled: Boolean,
    val health: SourceHealth
)

data class SourcesUiState(
    val cards: List<SourceCard> = emptyList(),
    val testingId: String? = null,
    val subsonic: SubsonicConfig = SubsonicConfig(),
    val subsonicMessage: String? = null
)

@HiltViewModel
class SourcesViewModel @Inject constructor(
    private val sources: SourceManager,
    private val prefs: SourcePreferences
) : ViewModel() {

    private val _state = MutableStateFlow(SourcesUiState())
    val state: StateFlow<SourcesUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            sources.state.collect { managerState ->
                val cards = sources.orderedInfos().map { info ->
                    SourceCard(
                        info = info,
                        enabled = managerState.enabled.contains(info.id),
                        health = managerState.health[info.id] ?: SourceHealth()
                    )
                }
                _state.value = _state.value.copy(cards = cards)
            }
        }
        viewModelScope.launch {
            prefs.subsonic.collect { config ->
                _state.value = _state.value.copy(subsonic = config)
            }
        }
    }

    fun setEnabled(id: String, enabled: Boolean) = sources.setEnabled(id, enabled)

    fun move(id: String, delta: Int) = sources.move(id, delta)

    fun test(id: String) {
        viewModelScope.launch {
            _state.value = _state.value.copy(testingId = id)
            sources.testSource(id)
            _state.value = _state.value.copy(testingId = null)
        }
    }

    fun saveSubsonic(baseUrl: String, user: String, password: String) {
        val cleanedUrl = baseUrl.trim()
        if (!cleanedUrl.startsWith("https://") && !cleanedUrl.startsWith("http://")) {
            _state.value = _state.value.copy(subsonicMessage = "URL http:// ya https:// se shuru hona chahiye.")
            return
        }
        if (user.isBlank() || password.isBlank()) {
            _state.value = _state.value.copy(subsonicMessage = "Username aur password dono chahiye.")
            return
        }
        viewModelScope.launch {
            prefs.saveSubsonic(SubsonicConfig(cleanedUrl, user.trim(), password))
            val health = sources.testSource("subsonic")
            _state.value = _state.value.copy(
                subsonicMessage = if (health.ok) {
                    "Server connect ho gaya (${health.latencyMs} ms)."
                } else {
                    health.error ?: "Server se connect nahi hua."
                }
            )
        }
    }
}
