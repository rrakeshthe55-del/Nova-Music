package com.dhun.music.vm

import androidx.lifecycle.ViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import androidx.lifecycle.viewModelScope
import com.dhun.music.data.local.StorageManager
import com.dhun.music.data.local.StorageUsage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class StorageUiState(
    val usage: StorageUsage = StorageUsage(),
    val loading: Boolean = true,
    val message: String? = null
)

@HiltViewModel
class StorageViewModel @Inject constructor(private val storage: StorageManager) : ViewModel() {

    private val _state = MutableStateFlow(StorageUiState())
    val state: StateFlow<StorageUiState> = _state.asStateFlow()

    init {
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            _state.value = _state.value.copy(loading = true)
            val usage = storage.usage()
            _state.value = StorageUiState(usage = usage, loading = false, message = _state.value.message)
        }
    }

    fun clearCache() {
        viewModelScope.launch {
            storage.clearCache()
            val usage = storage.usage()
            _state.value = StorageUiState(
                usage = usage,
                loading = false,
                message = "Cache clear ho gayi."
            )
        }
    }
}
