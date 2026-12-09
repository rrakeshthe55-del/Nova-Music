package com.dhun.music

import android.app.Application
import com.dhun.music.data.local.DownloadRepository
import com.dhun.music.data.local.SettingsStore
import com.dhun.music.data.remote.Network
import com.dhun.music.di.ApplicationScope
import com.dhun.music.playback.PlayerConnection
import dagger.hilt.android.HiltAndroidApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltAndroidApp
class DhunApplication : Application() {

    @Inject
    lateinit var player: PlayerConnection

    @Inject
    lateinit var settings: SettingsStore

    @Inject
    lateinit var downloads: DownloadRepository

    @Inject
    @ApplicationScope
    lateinit var scope: CoroutineScope

    override fun onCreate() {
        super.onCreate()
        Network.init(this)
        player.connect()
        observePlaybackSettings()
    }

    private fun observePlaybackSettings() {
        scope.launch {
            combine(settings.crossfadeEnabled, settings.crossfadeSeconds) { enabled, seconds ->
                enabled to seconds
            }.collect { (enabled, seconds) -> player.setCrossfade(enabled, seconds) }
        }
        scope.launch {
            settings.retryLimit.collect { limit -> player.setRetryLimit(limit) }
        }
        scope.launch {
            val days = settings.downloadCleanupDays.first()
            if (days > 0) downloads.cleanupOlderThan(days)
        }
    }
}
