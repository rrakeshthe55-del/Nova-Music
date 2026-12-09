package com.dhun.music.data.source

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class DiagEntry(
    val timeMs: Long,
    val source: String,
    val action: String,
    val ok: Boolean,
    val durationMs: Long,
    val detail: String? = null
)

/**
 * In-memory ring buffer for the developer dashboard. Only provider names, action
 * names and timings are stored — never URLs, tokens or credentials.
 */
class Diagnostics(private val limit: Int = 120) {

    private val _entries = MutableStateFlow<List<DiagEntry>>(emptyList())
    val entries: StateFlow<List<DiagEntry>> = _entries.asStateFlow()

    fun log(source: String, action: String, ok: Boolean, durationMs: Long, detail: String? = null) {
        val entry = DiagEntry(
            timeMs = System.currentTimeMillis(),
            source = source,
            action = action,
            ok = ok,
            durationMs = durationMs,
            detail = detail?.take(120)
        )
        _entries.value = (listOf(entry) + _entries.value).take(limit)
    }

    fun clear() {
        _entries.value = emptyList()
    }
}
