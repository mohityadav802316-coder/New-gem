package com.mohityadav.mohitmusic.engine

import android.content.ComponentName
import android.content.Context
import android.net.Uri
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.mohityadav.mohitmusic.core.model.AudioQuality
import com.mohityadav.mohitmusic.core.model.PlaybackState
import com.mohityadav.mohitmusic.core.model.PlaybackStatus
import com.mohityadav.mohitmusic.core.model.RepeatMode
import com.mohityadav.mohitmusic.core.model.Track
import com.mohityadav.mohitmusic.core.result.AppResult
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

/**
 * Independent reactive playback controller wrapping Media3 MediaController & QueueManager.
 */
class MusicEngineController(
    private val context: Context,
    private val streamResolver: TrackStreamResolver,
    private val onTrackStarted: (Track) -> Unit = {}
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val queueManager = QueueManager()

    private val _playbackState = MutableStateFlow(PlaybackState())
    val playbackState: StateFlow<PlaybackState> = _playbackState.asStateFlow()

    private var mediaController: MediaController? = null
    private var positionJob: Job? = null
    private var resolveJob: Job? = null
    private var preferredQuality: AudioQuality = AudioQuality.HIGH
    private var autoplayNext: Boolean = true
    private var retriedTrackId: String? = null

    private val playerListener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            syncPlayerState()
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            syncPlayerState()
            if (playbackState == Player.STATE_ENDED) {
                if (queueManager.repeatMode == RepeatMode.ONE) {
                    mediaController?.seekTo(0L)
                    mediaController?.play()
                } else if (autoplayNext) {
                    next()
                }
            }
        }

        override fun onPlayerError(error: PlaybackException) {
            val current = queueManager.currentTrack()
            val lastPos = mediaController?.currentPosition ?: 0L
            // Attempt one automatic re-extraction if stream URL expired (HTTP 403/410/IO)
            if (current != null && retriedTrackId != current.id) {
                retriedTrackId = current.id
                loadAndPlayCurrentTrack(forceRefresh = true, resumePositionMs = lastPos)
            } else {
                _playbackState.update {
                    it.copy(
                        status = PlaybackStatus.ERROR,
                        isPlaying = false,
                        errorMessage = error.localizedMessage ?: "Playback failed for this track."
                    )
                }
            }
        }
    }

    fun updatePreferences(quality: AudioQuality, autoplay: Boolean) {
        preferredQuality = quality
        autoplayNext = autoplay
    }

    suspend fun ensureConnected(): MediaController? {
        mediaController?.let { if (it.isConnected) return it }
        val token = SessionToken(context, ComponentName(context, MohitMusicPlaybackService::class.java))
        val future = MediaController.Builder(context, token).buildAsync()
        val controller = suspendCancellableCoroutine<MediaController?> { cont ->
            future.addListener(
                {
                    runCatching { future.get() }
                        .onSuccess { cont.resume(it) }
                        .onFailure { cont.resume(null) }
                },
                ContextCompat.getMainExecutor(context)
            )
        }
        if (controller != null) {
            mediaController = controller
            controller.addListener(playerListener)
            startPositionTicker()
        }
        return controller
    }

    fun playTrack(track: Track) {
        playQueue(listOf(track), 0)
    }

    fun playQueue(tracks: List<Track>, startIndex: Int = 0) {
        if (tracks.isEmpty()) return
        queueManager.setQueue(tracks, startIndex)
        retriedTrackId = null
        loadAndPlayCurrentTrack(forceRefresh = false, resumePositionMs = 0L)
    }

    fun playAtIndex(index: Int) {
        if (queueManager.selectIndex(index) != null) {
            retriedTrackId = null
            loadAndPlayCurrentTrack(forceRefresh = false, resumePositionMs = 0L)
        }
    }

    fun addToQueue(track: Track) {
        val wasEmpty = queueManager.getQueue().isEmpty()
        queueManager.addToQueue(track)
        publishQueueState()
        if (wasEmpty) {
            loadAndPlayCurrentTrack(forceRefresh = false, resumePositionMs = 0L)
        }
    }

    fun playNextInQueue(track: Track) {
        val wasEmpty = queueManager.getQueue().isEmpty()
        queueManager.playNext(track)
        publishQueueState()
        if (wasEmpty) {
            loadAndPlayCurrentTrack(forceRefresh = false, resumePositionMs = 0L)
        }
    }

    fun removeFromQueue(index: Int) {
        val removingCurrent = index == queueManager.currentIndex
        if (queueManager.removeAt(index)) {
            publishQueueState()
            if (removingCurrent) {
                if (queueManager.currentTrack() != null) {
                    loadAndPlayCurrentTrack(forceRefresh = false, resumePositionMs = 0L)
                } else {
                    stop()
                }
            }
        }
    }

    fun moveQueueItem(fromIndex: Int, toIndex: Int) {
        if (queueManager.moveItem(fromIndex, toIndex)) {
            publishQueueState()
        }
    }

    fun clearQueue() {
        queueManager.clear()
        stop()
    }

    fun pause() {
        mediaController?.pause()
        syncPlayerState()
    }

    fun resume() {
        mediaController?.play()
        syncPlayerState()
    }

    fun togglePlayPause() {
        val controller = mediaController
        if (controller == null) {
            if (queueManager.currentTrack() != null) {
                loadAndPlayCurrentTrack(forceRefresh = false, resumePositionMs = _playbackState.value.positionMs)
            }
            return
        }
        if (controller.isPlaying) controller.pause() else controller.play()
        syncPlayerState()
    }

    fun stop() {
        resolveJob?.cancel()
        mediaController?.stop()
        mediaController?.clearMediaItems()
        _playbackState.update {
            it.copy(
                currentTrack = queueManager.currentTrack(),
                queue = queueManager.getQueue(),
                currentIndex = queueManager.currentIndex,
                status = PlaybackStatus.IDLE,
                isPlaying = false,
                positionMs = 0L,
                errorMessage = null
            )
        }
    }

    fun next() {
        val nextIdx = queueManager.nextIndex() ?: return
        queueManager.selectIndex(nextIdx)
        retriedTrackId = null
        loadAndPlayCurrentTrack(forceRefresh = false, resumePositionMs = 0L)
    }

    fun previous() {
        val currentPos = mediaController?.currentPosition ?: 0L
        if (currentPos > 3000L) {
            seekTo(0L)
            return
        }
        val prevIdx = queueManager.previousIndex() ?: return
        queueManager.selectIndex(prevIdx)
        retriedTrackId = null
        loadAndPlayCurrentTrack(forceRefresh = false, resumePositionMs = 0L)
    }

    fun seekTo(positionMs: Long) {
        val clamped = positionMs.coerceAtLeast(0L)
        mediaController?.seekTo(clamped)
        _playbackState.update { it.copy(positionMs = clamped) }
    }

    fun seekForward(deltaMs: Long = 10_000L) {
        val current = mediaController?.currentPosition ?: _playbackState.value.positionMs
        val duration = mediaController?.duration?.takeIf { it > 0L } ?: _playbackState.value.durationMs
        val target = if (duration > 0L) (current + deltaMs).coerceAtMost(duration) else current + deltaMs
        seekTo(target)
    }

    fun seekBackward(deltaMs: Long = 10_000L) {
        val current = mediaController?.currentPosition ?: _playbackState.value.positionMs
        seekTo((current - deltaMs).coerceAtLeast(0L))
    }

    fun cycleRepeatMode() {
        queueManager.repeatMode = when (queueManager.repeatMode) {
            RepeatMode.OFF -> RepeatMode.ALL
            RepeatMode.ALL -> RepeatMode.ONE
            RepeatMode.ONE -> RepeatMode.OFF
        }
        publishQueueState()
    }

    fun toggleShuffle() {
        queueManager.shuffleEnabled = !queueManager.shuffleEnabled
        publishQueueState()
    }

    fun release() {
        positionJob?.cancel()
        resolveJob?.cancel()
        mediaController?.removeListener(playerListener)
        mediaController?.release()
        mediaController = null
    }

    private fun loadAndPlayCurrentTrack(forceRefresh: Boolean, resumePositionMs: Long) {
        val track = queueManager.currentTrack() ?: return
        resolveJob?.cancel()
        _playbackState.update {
            it.copy(
                currentTrack = track,
                queue = queueManager.getQueue(),
                currentIndex = queueManager.currentIndex,
                status = PlaybackStatus.BUFFERING,
                isPlaying = false,
                durationMs = track.durationMs,
                errorMessage = null
            )
        }

        resolveJob = scope.launch {
            val controller = ensureConnected()
            if (controller == null) {
                _playbackState.update {
                    it.copy(status = PlaybackStatus.ERROR, errorMessage = "Unable to connect to playback service.")
                }
                return@launch
            }

            when (val resolved = streamResolver.resolve(track, preferredQuality, forceRefresh)) {
                is AppResult.Success -> {
                    val mediaMetadata = MediaMetadata.Builder()
                        .setTitle(track.title)
                        .setArtist(track.artist)
                        .apply {
                            track.thumbnailUrl?.let { setArtworkUri(Uri.parse(it)) }
                        }
                        .build()

                    val mediaItem = MediaItem.Builder()
                        .setMediaId(track.id)
                        .setUri(resolved.data)
                        .setMediaMetadata(mediaMetadata)
                        .build()

                    controller.setMediaItem(mediaItem, resumePositionMs)
                    controller.prepare()
                    controller.play()
                    onTrackStarted(track.copy(streamUrl = resolved.data))
                    syncPlayerState()
                }
                is AppResult.Error -> {
                    _playbackState.update {
                        it.copy(
                            status = PlaybackStatus.ERROR,
                            isPlaying = false,
                            errorMessage = resolved.message
                        )
                    }
                }
            }
        }
    }

    private fun publishQueueState() {
        _playbackState.update {
            it.copy(
                currentTrack = queueManager.currentTrack(),
                queue = queueManager.getQueue(),
                currentIndex = queueManager.currentIndex,
                repeatMode = queueManager.repeatMode,
                shuffleEnabled = queueManager.shuffleEnabled
            )
        }
    }

    private fun syncPlayerState() {
        val controller = mediaController ?: return
        val status = when (controller.playbackState) {
            Player.STATE_BUFFERING -> PlaybackStatus.BUFFERING
            Player.STATE_READY -> if (controller.isPlaying) PlaybackStatus.PLAYING else PlaybackStatus.PAUSED
            Player.STATE_ENDED -> PlaybackStatus.ENDED
            else -> PlaybackStatus.IDLE
        }
        val duration = controller.duration.takeIf { it > 0L }
            ?: queueManager.currentTrack()?.durationMs
            ?: 0L

        _playbackState.update {
            it.copy(
                currentTrack = queueManager.currentTrack(),
                queue = queueManager.getQueue(),
                currentIndex = queueManager.currentIndex,
                status = status,
                isPlaying = controller.isPlaying,
                positionMs = controller.currentPosition.coerceAtLeast(0L),
                durationMs = duration,
                bufferedPositionMs = controller.bufferedPosition.coerceAtLeast(0L),
                repeatMode = queueManager.repeatMode,
                shuffleEnabled = queueManager.shuffleEnabled
            )
        }
    }

    private fun startPositionTicker() {
        positionJob?.cancel()
        positionJob = scope.launch {
            while (isActive) {
                val controller = mediaController
                if (controller != null && controller.isPlaying) {
                    _playbackState.update {
                        it.copy(
                            positionMs = controller.currentPosition.coerceAtLeast(0L),
                            bufferedPositionMs = controller.bufferedPosition.coerceAtLeast(0L),
                            durationMs = controller.duration.takeIf { d -> d > 0L } ?: it.durationMs
                        )
                    }
                }
                delay(500L)
            }
        }
    }
}
