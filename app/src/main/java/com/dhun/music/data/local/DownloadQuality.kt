package com.dhun.music.data.local

/**
 * Download quality. Only providers that expose a quality parameter in their
 * stream URL are changed; others are downloaded exactly as they stream.
 */
enum class DownloadQuality(val id: String, val label: String, val detail: String) {
    LOW("low", "Data saver", "96 kbps"),
    NORMAL("normal", "Balanced", "VBR / ~192 kbps"),
    HIGH("high", "High", "FLAC ya best available");

    fun applyToUrl(url: String): String {
        if (url.isBlank()) return url
        var result = url
        if (result.contains("format=")) {
            val jamendo = when (this) {
                LOW -> "mp31"
                NORMAL -> "mp32"
                HIGH -> "flac"
            }
            result = result.replace(Regex("format=[A-Za-z0-9]+"), "format=$jamendo")
        }
        if (result.contains("maxBitRate=")) {
            val kbps = when (this) {
                LOW -> 96
                NORMAL -> 192
                HIGH -> 320
            }
            result = result.replace(Regex("maxBitRate=[0-9]+"), "maxBitRate=$kbps")
        }
        return result
    }

    companion object {
        fun from(id: String?): DownloadQuality = entries.firstOrNull { it.id == id } ?: NORMAL
    }
}
