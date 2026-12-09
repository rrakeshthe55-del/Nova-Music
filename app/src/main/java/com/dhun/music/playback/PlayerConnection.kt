package com.dhun.music.playback

import android.content.ComponentName
import android.content.Context
import androidx.media3.common.C
import androidx.media3.common.Format
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.dhun.music.data.model.Track
import com.google.common.util.concurrent.ListenableFuture
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.guava.await
import kotlinx.coroutines.launch

data class AlternativeOffer(
    val failed: Track,
    val alternative: Track?,
    val reason: String? = null
)

data class PlayerUiState(
    val isConnected: Boolean = false,
    val currentTrack: Track? = null,
    val isPlaying: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val shuffle: Boolean = false,
    val repeatMode: Int = Player.REPEAT_MODE_OFF,
    val queue: List<Track> = emptyList(),
    val currentIndex: Int = 0,
    val volume: Float = 1f,
    val radioEnabled: Boolean = true,
    val radioLoading: Boolean = false,
    val playbackSpeed: Float = 1f,
    val sleepRemainingSec: Int = 0,
    val sleepEndOfTrack: Boolean = false
)

/**
 * Single MediaController connected to [PlaybackService], shared by every screen
 * through the app graph. All playback state reaches Compose as StateFlow.
 *
 * [localPath] returns the downloaded file for a track (offline playback) and
 * [radio] supplies similar tracks for endless playback when the queue ends.
 */
class PlayerConnection(
    private val context: Context,
    private val scope: CoroutineScope,
    private val localPath: (String) -> String?,
    private val radio: suspend (Track) -> List<Track>,
    private val fallback: suspend (Track) -> Track? = { null },
    private val onNowPlaying: (Track) -> Unit = {},
    private val onScrobble: (Track, Long) -> Unit = { _, _ -> },
    private val persistQueue: (List<Track>, Int, Long) -> Unit = { _, _, _ -> },
    private val savedQueue: suspend () -> com.dhun.music.data.local.SavedQueue? = { null }
) {

    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var controller: MediaController? = null
    private val knownTracks = LinkedHashMap<String, Track>()

    private val _state = MutableStateFlow(PlayerUiState())
    val state: StateFlow<PlayerUiState> = _state.asStateFlow()

    private val _audioInfo = MutableStateFlow<AudioInfo?>(null)
    val audioInfo: StateFlow<AudioInfo?> = _audioInfo.asStateFlow()

    private var radioLoading = false
    private var radioEnabled = true
    private var sleepJob: kotlinx.coroutines.Job? = null
    private var sleepEndOfTrack = false
    private var sleepDeadlineMs = 0L
    private var lastQueueSignature = ""
    private var startedTrack: Track? = null
    private var startedAtSeconds = 0L
    private var retryCount = 0
    private var retryLimit = 1
    private var crossfadeEnabled = false
    private var crossfadeMs = 6000L
    private var userVolume = 1f
    private var fadeInUntilMs = 0L

    private val _fallbackOffer = MutableStateFlow<AlternativeOffer?>(null)
    val fallbackOffer: StateFlow<AlternativeOffer?> = _fallbackOffer.asStateFlow()

    fun connect() {
        if (controller != null || controllerFuture != null) return
        val token = SessionToken(context, ComponentName(context, PlaybackService::class.java))
        val future = MediaController.Builder(context, token).buildAsync()
        controllerFuture = future
        scope.launch {
            val connected = runCatching { future.await() }.getOrNull() ?: return@launch
            controller = connected
            connected.addListener(object : Player.Listener {
                override fun onEvents(player: Player, events: Player.Events) {
                    publish()
                    _audioInfo.value = readAudioInfo(player)
                }

                override fun onPlaybackStateChanged(playbackState: Int) {
                    if (playbackState == Player.STATE_ENDED) {
                        loadRadioTracks()
                    }
                    if (playbackState == Player.STATE_READY) {
                        retryCount = 0
                    }
                }

                override fun onPlayerError(error: androidx.media3.common.PlaybackException) {
                    val failed = _state.value.currentTrack ?: return
                    if (retryCount < retryLimit) {
                        retryCount++
                        scope.launch {
                            delay(900L)
                            runCatching { connected.prepare() }
                        }
                        return
                    }
                    scope.launch {
                        val alternative = runCatching { fallback(failed) }.getOrNull()
                        _fallbackOffer.value = AlternativeOffer(
                            failed = failed,
                            alternative = alternative,
                            reason = error.errorCodeName
                        )
                    }
                }

                override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                    val nowSeconds = System.currentTimeMillis() / 1000L
                    startedTrack?.let { previous ->
                        if (nowSeconds - startedAtSeconds >= 30L) {
                            onScrobble(previous, startedAtSeconds)
                        }
                    }
                    val next = mediaItem?.mediaId?.let { knownTracks[it] } ?: mediaItem?.toTrack()
                    if (next != null) {
                        startedTrack = next
                        startedAtSeconds = nowSeconds
                        onNowPlaying(next)
                    }
                    if (crossfadeEnabled && crossfadeMs > 0L) {
                        fadeInUntilMs = System.currentTimeMillis() + crossfadeMs
                    }
                    if (sleepEndOfTrack) {
                        sleepEndOfTrack = false
                        connected.pause()
                        publish()
                    }
                }
            })
            publish()
            startTicker()
            runCatching { savedQueue() }.getOrNull()?.let { saved ->
                if (connected.mediaItemCount == 0 && saved.tracks.isNotEmpty()) {
                    restoreQueue(saved.tracks, saved.index, saved.positionMs)
                }
            }
        }
    }

    /** Puts a saved queue back without starting playback. */
    fun restoreQueue(tracks: List<Track>, index: Int, positionMs: Long) {
        val current = controller ?: return
        val playable = tracks.filter { it.streamUrl.isNotBlank() }
        if (playable.isEmpty()) return
        playable.forEach { knownTracks[it.id] = it }
        val safeIndex = index.coerceIn(0, playable.lastIndex)
        current.setMediaItems(playable.map { mediaItemFor(it) }, safeIndex, positionMs)
        current.prepare()
        publish()
    }

    private fun startTicker() {
        scope.launch {
            while (true) {
                val current = controller
                if (current != null && current.isPlaying) {
                    _state.value = _state.value.copy(
                        positionMs = current.currentPosition.coerceAtLeast(0L),
                        durationMs = current.duration.coerceAtLeast(0L)
                    )
                    applyFadeVolume()
                }
                delay(500L)
            }
        }
    }

    private fun mediaItemFor(track: Track): MediaItem = track.toMediaItem(localPath(track.id))

    private fun readAudioInfo(player: Player): AudioInfo? {
        for (group in player.currentTracks.groups) {
            if (group.type != C.TRACK_TYPE_AUDIO || group.length == 0) continue
            val format = group.getTrackFormat(0)
            val mime = format.sampleMimeType ?: "unknown"
            val codec = when (mime) {
                "audio/mpeg" -> "MP3"
                "audio/mp4a-latm" -> "AAC"
                "audio/flac" -> "FLAC"
                "audio/alac" -> "ALAC"
                "audio/raw" -> "PCM"
                "audio/wav", "audio/x-wav" -> "WAV"
                "audio/opus" -> "Opus"
                "audio/vorbis", "audio/ogg" -> "OGG"
                else -> mime.substringAfter('/').uppercase()
            }
            val lossless = mime in setOf(
                "audio/flac", "audio/alac", "audio/raw", "audio/wav", "audio/x-wav",
                "audio/truehd", "audio/dts", "audio/mlp"
            )
            val bits = when (format.pcmEncoding) {
                C.ENCODING_PCM_8BIT -> 8
                C.ENCODING_PCM_16BIT -> 16
                C.ENCODING_PCM_24BIT -> 24
                C.ENCODING_PCM_32BIT, C.ENCODING_PCM_FLOAT -> 32
                else -> 0
            }
            return AudioInfo(
                codec = codec,
                sampleRateHz = format.sampleRate,
                channels = format.channelCount,
                bitrateKbps = if (format.bitrate > 0) format.bitrate / 1000 else 0,
                bitsPerSample = bits,
                lossless = lossless
            )
        }
        return null
    }

    private fun publish() {
        val current = controller ?: return
        val item = current.currentMediaItem
        val track = item?.let { knownTracks[it.mediaId] ?: it.toTrack() }
        val queue = (0 until current.mediaItemCount).mapNotNull { index ->
            val mediaItem = current.getMediaItemAt(index)
            knownTracks[mediaItem.mediaId] ?: mediaItem.toTrack()
        }
        _state.value = PlayerUiState(
            isConnected = true,
            currentTrack = track,
            isPlaying = current.isPlaying,
            positionMs = current.currentPosition.coerceAtLeast(0L),
            durationMs = when {
                current.duration > 0L -> current.duration
                track != null && track.durationSec > 0 -> track.durationSec * 1000L
                else -> 0L
            },
            shuffle = current.shuffleModeEnabled,
            repeatMode = current.repeatMode,
            queue = queue,
            currentIndex = current.currentMediaItemIndex,
            volume = userVolume,
            radioEnabled = radioEnabled,
            radioLoading = radioLoading,
            playbackSpeed = current.playbackParameters.speed,
            sleepRemainingSec = sleepRemaining(),
            sleepEndOfTrack = sleepEndOfTrack
        )

        val signature = queue.joinToString(",") { it.id } + "#" + current.currentMediaItemIndex
        if (signature != lastQueueSignature) {
            lastQueueSignature = signature
            if (queue.isNotEmpty()) {
                persistQueue(queue, current.currentMediaItemIndex, current.currentPosition)
            }
        }
    }

    fun playTracks(tracks: List<Track>, startIndex: Int) {
        val current = controller ?: return
        val playable = tracks.filter { it.streamUrl.isNotBlank() }
        if (playable.isEmpty()) return
        playable.forEach { knownTracks[it.id] = it }
        val index = startIndex.coerceIn(0, playable.lastIndex)
        current.setMediaItems(playable.map { mediaItemFor(it) }, index, 0L)
        current.prepare()
        current.play()
        publish()
    }

    fun playAt(index: Int) {
        val current = controller ?: return
        if (index !in 0 until current.mediaItemCount) return
        current.seekToDefaultPosition(index)
        current.play()
        publish()
    }

    fun playNext(track: Track) {
        val current = controller ?: return
        knownTracks[track.id] = track
        val insertAt = (current.currentMediaItemIndex + 1).coerceAtMost(current.mediaItemCount)
        current.addMediaItem(insertAt, mediaItemFor(track))
        if (current.mediaItemCount == 1) {
            current.prepare()
            current.play()
        }
        publish()
    }

    fun addToQueue(track: Track) {
        val current = controller ?: return
        knownTracks[track.id] = track
        current.addMediaItem(mediaItemFor(track))
        if (current.mediaItemCount == 1) {
            current.prepare()
            current.play()
        }
        publish()
    }

    fun removeFromQueue(index: Int) {
        val current = controller ?: return
        if (index in 0 until current.mediaItemCount) {
            current.removeMediaItem(index)
            publish()
        }
    }

    fun moveInQueue(from: Int, to: Int) {
        val current = controller ?: return
        if (from in 0 until current.mediaItemCount && to in 0 until current.mediaItemCount) {
            current.moveMediaItem(from, to)
            publish()
        }
    }

    fun togglePlayPause() {
        val current = controller ?: return
        if (current.isPlaying) {
            current.pause()
        } else {
            if (current.playbackState == Player.STATE_IDLE) current.prepare()
            current.play()
        }
        publish()
    }

    fun next() {
        controller?.let {
            if (it.hasNextMediaItem()) it.seekToNextMediaItem() else it.seekTo(0L)
            it.play()
            publish()
        }
    }

    fun previous() {
        controller?.let {
            if (it.currentPosition > 4000L) {
                it.seekTo(0L)
            } else if (it.hasPreviousMediaItem()) {
                it.seekToPreviousMediaItem()
            } else {
                it.seekTo(0L)
            }
            publish()
        }
    }

    fun seekTo(positionMs: Long) {
        controller?.let {
            it.seekTo(positionMs.coerceIn(0L, maxOf(0L, it.duration)))
            _state.value = _state.value.copy(positionMs = positionMs)
        }
    }

    fun setShuffle(enabled: Boolean) {
        controller?.let {
            it.shuffleModeEnabled = enabled
            publish()
        }
    }

    fun cycleRepeat() {
        controller?.let {
            it.repeatMode = when (it.repeatMode) {
                Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
                Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
                else -> Player.REPEAT_MODE_OFF
            }
            publish()
        }
    }

    fun setVolume(volume: Float) {
        userVolume = volume.coerceIn(0f, 1f)
        _state.value = _state.value.copy(volume = userVolume)
        applyFadeVolume()
    }

    fun setRetryLimit(limit: Int) {
        retryLimit = limit.coerceIn(0, 3)
    }

    fun setCrossfade(enabled: Boolean, seconds: Int) {
        crossfadeEnabled = enabled
        crossfadeMs = (seconds.coerceIn(0, 12) * 1000L)
        if (!enabled) {
            fadeInUntilMs = 0L
            controller?.let { it.volume = userVolume }
        }
    }

    /**
     * Fade-out as the track ends and fade-in as the next one starts. This is a
     * volume ramp on one player, not two overlapping players.
     */
    private fun applyFadeVolume() {
        val current = controller ?: return
        var factor = 1f
        if (crossfadeEnabled && crossfadeMs > 0L) {
            val now = System.currentTimeMillis()
            if (now < fadeInUntilMs) {
                factor = ((crossfadeMs - (fadeInUntilMs - now)).toFloat() / crossfadeMs).coerceIn(0f, 1f)
            } else if (current.duration > 0L) {
                val remaining = current.duration - current.currentPosition
                if (remaining in 0L..crossfadeMs) {
                    factor = (remaining.toFloat() / crossfadeMs).coerceIn(0f, 1f)
                }
            }
        }
        val target = (userVolume * factor).coerceIn(0f, 1f)
        if (kotlin.math.abs(current.volume - target) > 0.01f) {
            current.volume = target
        }
    }

    /** Swaps the failed item for the same recording from another provider. */
    fun acceptFallback() {
        val offer = _fallbackOffer.value ?: return
        val alternative = offer.alternative ?: return
        val current = controller ?: return
        knownTracks[alternative.id] = alternative
        val index = current.currentMediaItemIndex
        current.replaceMediaItem(index, mediaItemFor(alternative))
        retryCount = 0
        current.prepare()
        current.play()
        _fallbackOffer.value = null
        publish()
    }

    fun skipFailedTrack() {
        _fallbackOffer.value = null
        retryCount = 0
        next()
    }

    fun dismissFallback() {
        _fallbackOffer.value = null
    }

    fun setPlaybackSpeed(speed: Float) {
        controller?.let {
            it.setPlaybackSpeed(speed.coerceIn(0.5f, 2f))
            publish()
        }
    }

    private fun sleepRemaining(): Int {
        if (sleepDeadlineMs <= 0L) return 0
        val left = sleepDeadlineMs - System.currentTimeMillis()
        return if (left <= 0L) 0 else (left / 1000L).toInt()
    }

    fun startSleepTimer(minutes: Int) {
        sleepJob?.cancel()
        sleepEndOfTrack = false
        sleepDeadlineMs = System.currentTimeMillis() + minutes * 60_000L
        publish()
        sleepJob = scope.launch {
            while (true) {
                val remaining = sleepRemaining()
                _state.value = _state.value.copy(sleepRemainingSec = remaining)
                if (remaining <= 0) {
                    controller?.pause()
                    sleepDeadlineMs = 0L
                    _state.value = _state.value.copy(sleepRemainingSec = 0)
                    publish()
                    break
                }
                delay(1000L)
            }
        }
    }

    fun stopAfterCurrentTrack() {
        sleepJob?.cancel()
        sleepDeadlineMs = 0L
        sleepEndOfTrack = true
        publish()
    }

    fun cancelSleepTimer() {
        sleepJob?.cancel()
        sleepDeadlineMs = 0L
        sleepEndOfTrack = false
        publish()
    }

    fun setRadioEnabled(enabled: Boolean) {
        radioEnabled = enabled
        publish()
    }

    /** Endless playback: when the queue finishes, similar tracks are appended. */
    private fun loadRadioTracks() {
        if (!radioEnabled || radioLoading) return
        val current = controller ?: return
        val seed = _state.value.currentTrack ?: return
        radioLoading = true
        publish()
        scope.launch {
            val queued = (0 until current.mediaItemCount)
                .map { current.getMediaItemAt(it).mediaId }
                .toSet()
            val more = runCatching { radio(seed) }.getOrDefault(emptyList())
                .filter { candidate -> candidate.id !in queued }
                .distinctBy { it.id }
                .take(10)
            if (more.isNotEmpty() && controller === current) {
                more.forEach { candidate -> knownTracks[candidate.id] = candidate }
                val firstNewIndex = current.mediaItemCount
                current.addMediaItems(more.map { mediaItemFor(it) })
                current.seekToDefaultPosition(firstNewIndex)
                current.prepare()
                current.play()
            }
            radioLoading = false
            publish()
        }
    }

    fun clearQueue() {
        controller?.let {
            it.clearMediaItems()
            publish()
        }
    }
}
