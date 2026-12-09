package com.dhun.music

import android.app.Application
import com.dhun.music.data.backup.BackupManager
import com.dhun.music.data.local.AccountRepository
import androidx.room.Room
import com.dhun.music.data.local.DownloadRepository
import com.dhun.music.data.local.NetworkQualityProvider
import com.dhun.music.data.local.NovaDatabase
import com.dhun.music.data.local.QueueStore
import com.dhun.music.data.local.StorageManager
import com.dhun.music.data.local.LibraryRepository
import com.dhun.music.data.local.SettingsStore
import com.dhun.music.data.remote.LyricsRepository
import com.dhun.music.data.remote.Network
import com.dhun.music.data.repo.HistoryRepository
import com.dhun.music.data.repo.MusicRepository
import com.dhun.music.data.source.AudiusSource
import com.dhun.music.data.source.Diagnostics
import com.dhun.music.data.source.JamendoSource
import com.dhun.music.data.source.LocalMusicSource
import com.dhun.music.data.source.SourceManager
import com.dhun.music.data.source.SourcePreferences
import com.dhun.music.data.source.SubsonicSource
import com.dhun.music.data.sync.FirebaseSyncBackend
import com.dhun.music.data.sync.LocalOnlySync
import com.dhun.music.data.sync.SyncBackend
import com.dhun.music.playback.PlayerConnection
import com.google.firebase.FirebaseApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class DhunApplication : Application() {

    lateinit var graph: Graph
        private set

    override fun onCreate() {
        super.onCreate()
        Network.init(this)
        graph = Graph(this)
        graph.player.connect()
        graph.observePlaybackSettings()
    }
}

/** Tiny hand-rolled service locator: one place that owns every long-lived object. */
class Graph(application: Application) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    val settings = SettingsStore(application)
    val library = LibraryRepository(application, scope)
    val downloads = DownloadRepository(application, scope)
    val music = MusicRepository(Network.jamendo, settings)
    val lyrics = LyricsRepository(Network.lyrics)

    private val syncBackend: SyncBackend =
        if (runCatching { FirebaseApp.getApps(application).isNotEmpty() }.getOrDefault(false)) {
            FirebaseSyncBackend(application)
        } else {
            LocalOnlySync()
        }

    val account = AccountRepository(application, library, syncBackend, scope)
    val backup = BackupManager(library, settings)
    val storage = StorageManager(application, downloads)

    private val database: NovaDatabase = Room.databaseBuilder(
        application,
        NovaDatabase::class.java,
        "nova.db"
    ).fallbackToDestructiveMigration().build()

    val history = HistoryRepository(database.recentPlayDao(), database.playCountDao(), scope)

    val quality = NetworkQualityProvider(application, settings)
    val diagnostics = Diagnostics()
    val sourcePreferences = SourcePreferences(application)

    val sources = SourceManager(
        sources = listOf(
            LocalMusicSource(application),
            JamendoSource(Network.jamendo, settings, quality),
            AudiusSource(Network.audius),
            SubsonicSource(sourcePreferences, Network.http, com.google.gson.Gson(), quality)
        ),
        prefs = sourcePreferences,
        diagnostics = diagnostics,
        scope = scope
    )

    fun observePlaybackSettings() {
        scope.launch {
            kotlinx.coroutines.flow.combine(
                settings.crossfadeEnabled,
                settings.crossfadeSeconds
            ) { enabled, seconds -> enabled to seconds }
                .collect { (enabled, seconds) -> player.setCrossfade(enabled, seconds) }
        }
        scope.launch {
            settings.retryLimit.collect { limit -> player.setRetryLimit(limit) }
        }
        scope.launch {
            val days = settings.downloadCleanupDays.first()
            if (days > 0) downloads.cleanupOlderThan(days)
        }
    }

    private val queueStore = QueueStore(application)

    val player = PlayerConnection(
        context = application,
        scope = scope,
        localPath = { trackId -> downloads.localPath(trackId) },
        radio = { seed -> music.similar(seed.id) },
        fallback = { failed -> sources.resolveAlternative(failed) },
        persistQueue = { tracks, index, position ->
            scope.launch { queueStore.save(tracks, index, position) }
        },
        savedQueue = { queueStore.load() }
    )
}
