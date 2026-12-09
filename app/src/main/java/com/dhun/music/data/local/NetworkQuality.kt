package com.dhun.music.data.local

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import kotlinx.coroutines.flow.first

/**
 * Stream quality ceilings per network type. Only formats the provider really
 * offers are requested — nothing is advertised as lossless unless the source is.
 */
enum class AudioQuality(
    val id: String,
    val label: String,
    val detail: String,
    val jamendoFormat: String,
    val subsonicMaxKbps: Int,
    val subsonicFormat: String
) {
    LOW("low", "Data saver", "96 kbps MP3", "mp31", 96, "mp3"),
    NORMAL("normal", "Balanced", "VBR MP3 (~192)", "mp32", 192, "mp3"),
    HIGH("high", "High", "FLAC / best available", "flac", 320, "raw");

    companion object {
        fun from(id: String?): AudioQuality = entries.firstOrNull { it.id == id } ?: NORMAL
    }
}

class NetworkQualityProvider(
    private val context: Context,
    private val settings: SettingsStore
) {

    fun isUnmetered(): Boolean {
        val manager = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return true
        val network = manager.activeNetwork ?: return true
        val capabilities = manager.getNetworkCapabilities(network) ?: return true
        return capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED)
    }

    /** Wi-Fi (or unmetered) uses the Wi-Fi ceiling, mobile data uses the mobile one. */
    suspend fun current(): AudioQuality {
        val wifi = settings.wifiQuality.first()
        val mobile = settings.mobileQuality.first()
        return if (isUnmetered()) AudioQuality.from(wifi) else AudioQuality.from(mobile)
    }
}
