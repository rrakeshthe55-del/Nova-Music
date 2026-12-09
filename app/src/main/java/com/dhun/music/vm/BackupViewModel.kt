package com.dhun.music.vm

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import androidx.lifecycle.viewModelScope
import com.dhun.music.data.backup.BackupManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class BackupUiState(
    val busy: Boolean = false,
    val message: String? = null,
    val isError: Boolean = false
)

@HiltViewModel
class BackupViewModel @Inject constructor(
    private val manager: BackupManager,
    @ApplicationContext private val context: Context
) : ViewModel() {

    private val _state = MutableStateFlow(BackupUiState())
    val state: StateFlow<BackupUiState> = _state.asStateFlow()

    fun export(uri: Uri) {
        viewModelScope.launch {
            _state.value = BackupUiState(busy = true)
            val result = runCatching {
                val json = manager.exportJson()
                withContext(Dispatchers.IO) {
                    context.contentResolver.openOutputStream(uri)?.use { stream ->
                        stream.write(json.toByteArray())
                    } ?: throw IllegalStateException("File likhi nahi ja saki.")
                }
                json.length
            }
            _state.value = result.fold(
                onSuccess = { size ->
                    BackupUiState(message = "Backup save ho gaya (${size / 1024} KB).", isError = false)
                },
                onFailure = { error ->
                    BackupUiState(message = error.message ?: "Export fail ho gaya.", isError = true)
                }
            )
        }
    }

    fun import(uri: Uri) {
        viewModelScope.launch {
            _state.value = BackupUiState(busy = true)
            val text = withContext(Dispatchers.IO) {
                runCatching {
                    context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                }.getOrNull()
            }
            if (text.isNullOrBlank()) {
                _state.value = BackupUiState(message = "File khaali hai ya padhi nahi ja saki.", isError = true)
                return@launch
            }
            manager.importJson(text).fold(
                onSuccess = { message -> _state.value = BackupUiState(message = message) },
                onFailure = { error ->
                    _state.value = BackupUiState(message = error.message ?: "Restore fail ho gaya.", isError = true)
                }
            )
        }
    }

    fun defaultFileName(): String {
        val stamp = SimpleDateFormat("yyyyMMdd-HHmm", Locale.getDefault()).format(Date())
        return "nova-backup-$stamp.json"
    }
}
