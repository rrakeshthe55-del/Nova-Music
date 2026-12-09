package com.dhun.music.di

import android.content.Context
import androidx.room.Room
import com.dhun.music.data.backup.BackupManager
import com.dhun.music.data.local.AccountRepository
import com.dhun.music.data.local.DownloadRepository
import com.dhun.music.data.local.LibraryRepository
import com.dhun.music.data.local.NetworkQualityProvider
import com.dhun.music.data.local.NovaDatabase
import com.dhun.music.data.local.PlayCountDao
import com.dhun.music.data.local.QueueStore
import com.dhun.music.data.local.RecentPlayDao
import com.dhun.music.data.local.SettingsStore
import com.dhun.music.data.lyrics.LyricsTranslator
import com.dhun.music.data.scrobble.Scrobbler
import com.dhun.music.data.local.StorageManager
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
import com.google.gson.Gson
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import javax.inject.Qualifier
import javax.inject.Singleton

@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class ApplicationScope

@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Provides
    @Singleton
    @ApplicationScope
    fun applicationScope(): CoroutineScope =
        CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    @Provides
    @Singleton
    fun settingsStore(@ApplicationContext context: Context): SettingsStore = SettingsStore(context)

    @Provides
    @Singleton
    fun libraryRepository(
        @ApplicationContext context: Context,
        @ApplicationScope scope: CoroutineScope
    ): LibraryRepository = LibraryRepository(context, scope)

    @Provides
    @Singleton
    fun downloadRepository(
        @ApplicationContext context: Context,
        @ApplicationScope scope: CoroutineScope,
        settings: SettingsStore
    ): DownloadRepository = DownloadRepository(context, scope, settings)

    @Provides
    @Singleton
    fun database(@ApplicationContext context: Context): NovaDatabase =
        Room.databaseBuilder(context, NovaDatabase::class.java, "nova.db")
            .fallbackToDestructiveMigration()
            .build()

    @Provides
    fun recentPlayDao(database: NovaDatabase): RecentPlayDao = database.recentPlayDao()

    @Provides
    fun playCountDao(database: NovaDatabase): PlayCountDao = database.playCountDao()

    @Provides
    @Singleton
    fun historyRepository(
        recentPlayDao: RecentPlayDao,
        playCountDao: PlayCountDao,
        @ApplicationScope scope: CoroutineScope
    ): HistoryRepository = HistoryRepository(recentPlayDao, playCountDao, scope)

    @Provides
    @Singleton
    fun musicRepository(settings: SettingsStore): MusicRepository =
        MusicRepository(Network.jamendo, settings)

    @Provides
    @Singleton
    fun lyricsRepository(): LyricsRepository = LyricsRepository(Network.lyrics)

    @Provides
    @Singleton
    fun lyricsTranslator(settings: SettingsStore): LyricsTranslator =
        LyricsTranslator(Network.http, Gson(), settings)

    @Provides
    @Singleton
    fun scrobbler(
        settings: SettingsStore,
        @ApplicationScope scope: CoroutineScope
    ): Scrobbler = Scrobbler(Network.http, Gson(), settings)

    @Provides
    @Singleton
    fun sourcePreferences(@ApplicationContext context: Context): SourcePreferences =
        SourcePreferences(context)

    @Provides
    @Singleton
    fun diagnostics(): Diagnostics = Diagnostics()

    @Provides
    @Singleton
    fun qualityProvider(
        @ApplicationContext context: Context,
        settings: SettingsStore
    ): NetworkQualityProvider = NetworkQualityProvider(context, settings)

    @Provides
    @Singleton
    fun sourceManager(
        @ApplicationContext context: Context,
        settings: SettingsStore,
        prefs: SourcePreferences,
        diagnostics: Diagnostics,
        quality: NetworkQualityProvider,
        @ApplicationScope scope: CoroutineScope
    ): SourceManager = SourceManager(
        sources = listOf(
            LocalMusicSource(context),
            JamendoSource(Network.jamendo, settings, quality),
            AudiusSource(Network.audius),
            SubsonicSource(prefs, Network.http, Gson(), quality)
        ),
        prefs = prefs,
        diagnostics = diagnostics,
        scope = scope
    )

    @Provides
    @Singleton
    fun syncBackend(@ApplicationContext context: Context): SyncBackend =
        if (runCatching { FirebaseApp.getApps(context).isNotEmpty() }.getOrDefault(false)) {
            FirebaseSyncBackend(context)
        } else {
            LocalOnlySync()
        }

    @Provides
    @Singleton
    fun accountRepository(
        @ApplicationContext context: Context,
        library: LibraryRepository,
        syncBackend: SyncBackend,
        @ApplicationScope scope: CoroutineScope
    ): AccountRepository = AccountRepository(context, library, syncBackend, scope)

    @Provides
    @Singleton
    fun backupManager(library: LibraryRepository, settings: SettingsStore): BackupManager =
        BackupManager(library, settings)

    @Provides
    @Singleton
    fun storageManager(
        @ApplicationContext context: Context,
        downloads: DownloadRepository
    ): StorageManager = StorageManager(context, downloads)

    @Provides
    @Singleton
    fun queueStore(@ApplicationContext context: Context): QueueStore = QueueStore(context)

    @Provides
    @Singleton
    fun playerConnection(
        @ApplicationContext context: Context,
        @ApplicationScope scope: CoroutineScope,
        downloads: DownloadRepository,
        music: MusicRepository,
        sources: SourceManager,
        queueStore: QueueStore,
        scrobbler: Scrobbler
    ): PlayerConnection = PlayerConnection(
        context = context,
        scope = scope,
        localPath = { trackId -> downloads.localPath(trackId) },
        radio = { seed -> music.similar(seed.id) },
        fallback = { failed -> sources.resolveAlternative(failed) },
        onNowPlaying = { track -> scope.launch { scrobbler.nowPlaying(track) } },
        onScrobble = { track, startedAt ->
            scope.launch { scrobbler.scrobble(track, startedAt) }
        },
        persistQueue = { tracks, index, position ->
            scope.launch { queueStore.save(tracks, index, position) }
        },
        savedQueue = { queueStore.load() }
    )
}
