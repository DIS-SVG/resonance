package org.openmusic.resonance.playback

import android.content.ComponentName
import android.content.Context
import android.net.Uri
import android.os.Bundle
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.google.common.util.concurrent.ListenableFuture
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import org.openmusic.resonance.data.model.RepeatMode
import org.openmusic.resonance.data.model.Track

data class PlaybackState(
    val queue: List<Track> = emptyList(),
    val currentTrack: Track? = null,
    val isPlaying: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val shuffleEnabled: Boolean = false,
    val repeatMode: RepeatMode = RepeatMode.ALL,
    val playbackSpeed: Float = 1.0f,
    val sleepTimerRemainingSec: Int = 0
)

class PlaybackController(
    context: Context,
    private val onTrackChanged: (Track) -> Unit = {}
) {
    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var controller: MediaController? = null
    private var progressJob: Job? = null
    private var sleepTimerJob: Job? = null

    private var trackMap: Map<String, Track> = emptyMap()
    private var pendingQueue: Pair<List<Track>, Int>? = null
    private var pendingAutoPlay: Boolean = false

    private val _state = MutableStateFlow(PlaybackState())
    val state: StateFlow<PlaybackState> = _state.asStateFlow()

    private val playerListener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            syncState()
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            syncState()
        }

        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            syncState()
            val id = mediaItem?.mediaId ?: return
            trackMap[id]?.let(onTrackChanged)
        }

        override fun onShuffleModeEnabledChanged(shuffleModeEnabled: Boolean) {
            syncState()
        }

        override fun onRepeatModeChanged(repeatMode: Int) {
            syncState()
        }
    }

    fun connect(initialShuffle: Boolean, initialRepeat: RepeatMode, initialSpeed: Float) {
        _state.value = _state.value.copy(
            shuffleEnabled = initialShuffle,
            repeatMode = initialRepeat,
            playbackSpeed = initialSpeed
        )
        val token = SessionToken(appContext, ComponentName(appContext, ResonancePlaybackService::class.java))
        val future = MediaController.Builder(appContext, token).buildAsync()
        controllerFuture = future
        future.addListener({
            val mc = runCatching { future.get() }.getOrNull() ?: return@addListener
            controller = mc
            mc.addListener(playerListener)
            mc.shuffleModeEnabled = _state.value.shuffleEnabled
            mc.repeatMode = toMedia3Repeat(_state.value.repeatMode)
            mc.setPlaybackSpeed(_state.value.playbackSpeed)

            pendingQueue?.let { (tracks, startIndex) ->
                setQueueInternal(mc, tracks, startIndex, pendingAutoPlay)
                pendingQueue = null
            } ?: syncState()

            startProgressLoop()
        }, ContextCompat.getMainExecutor(appContext))
    }

    fun setQueueAndPlay(tracks: List<Track>, startIndex: Int, autoPlay: Boolean = true) {
        if (tracks.isEmpty()) return
        val safeIdx = startIndex.coerceIn(0, tracks.lastIndex)
        trackMap = tracks.associateBy { it.id }
        _state.value = _state.value.copy(
            queue = tracks,
            currentTrack = tracks[safeIdx],
            durationMs = tracks[safeIdx].durationMs
        )
        val mc = controller
        if (mc == null) {
            pendingQueue = tracks to safeIdx
            pendingAutoPlay = autoPlay
            return
        }
        setQueueInternal(mc, tracks, safeIdx, autoPlay)
    }

    fun loadQueueIfEmpty(tracks: List<Track>) {
        if (_state.value.queue.isEmpty() && tracks.isNotEmpty()) {
            setQueueAndPlay(tracks, 0, autoPlay = false)
        }
    }

    private fun setQueueInternal(
        mc: MediaController,
        tracks: List<Track>,
        startIndex: Int,
        autoPlay: Boolean
    ) {
        val items = tracks.map { it.toMediaItem() }
        mc.setMediaItems(items, startIndex, 0L)
        mc.prepare()
        if (autoPlay) {
            mc.play()
            tracks.getOrNull(startIndex)?.let(onTrackChanged)
        }
        syncState()
    }

    fun togglePlayPause() {
        val mc = controller ?: return
        if (mc.isPlaying) {
            mc.pause()
        } else {
            if (mc.playbackState == Player.STATE_ENDED) {
                mc.seekTo(0L)
            }
            mc.play()
        }
        syncState()
    }

    fun skipNext() {
        val mc = controller ?: return
        if (mc.hasNextMediaItem()) {
            mc.seekToNextMediaItem()
        } else if (mc.mediaItemCount > 0) {
            mc.seekTo(0, 0L)
        }
        mc.play()
        syncState()
    }

    fun skipPrevious() {
        val mc = controller ?: return
        if (mc.currentPosition > 3_500L) {
            mc.seekTo(0L)
        } else if (mc.hasPreviousMediaItem()) {
            mc.seekToPreviousMediaItem()
        } else if (mc.mediaItemCount > 0) {
            mc.seekTo(mc.mediaItemCount - 1, 0L)
        }
        syncState()
    }

    fun seekTo(positionMs: Long) {
        val mc = controller ?: return
        val clamped = positionMs.coerceIn(0L, _state.value.durationMs.coerceAtLeast(1L))
        mc.seekTo(clamped)
        _state.value = _state.value.copy(positionMs = clamped)
    }

    fun toggleShuffle() {
        val next = !_state.value.shuffleEnabled
        controller?.shuffleModeEnabled = next
        _state.value = _state.value.copy(shuffleEnabled = next)
    }

    fun cycleRepeatMode(): RepeatMode {
        val next = _state.value.repeatMode.next()
        controller?.repeatMode = toMedia3Repeat(next)
        _state.value = _state.value.copy(repeatMode = next)
        return next
    }

    fun setPlaybackSpeed(speed: Float) {
        val clamped = speed.coerceIn(0.5f, 2.0f)
        controller?.setPlaybackSpeed(clamped)
        _state.value = _state.value.copy(playbackSpeed = clamped)
    }

    fun setSleepTimerMinutes(minutes: Int) {
        sleepTimerJob?.cancel()
        if (minutes <= 0) {
            _state.value = _state.value.copy(sleepTimerRemainingSec = 0)
            return
        }
        var remaining = minutes * 60
        _state.value = _state.value.copy(sleepTimerRemainingSec = remaining)
        sleepTimerJob = scope.launch {
            while (remaining > 0 && isActive) {
                delay(1000L)
                remaining -= 1
                _state.value = _state.value.copy(sleepTimerRemainingSec = remaining)
            }
            if (remaining <= 0) {
                controller?.pause()
                syncState()
            }
        }
    }

    fun release() {
        progressJob?.cancel()
        sleepTimerJob?.cancel()
        controller?.removeListener(playerListener)
        controllerFuture?.let { MediaController.releaseFuture(it) }
        controller = null
        controllerFuture = null
        scope.cancel()
    }

    private fun startProgressLoop() {
        progressJob?.cancel()
        progressJob = scope.launch {
            while (isActive) {
                syncState()
                delay(if (_state.value.isPlaying) 200L else 500L)
            }
        }
    }

    private fun syncState() {
        val mc = controller ?: return
        val currentId = mc.currentMediaItem?.mediaId
        val track = currentId?.let { trackMap[it] } ?: _state.value.currentTrack
        val duration = mc.duration.takeIf { it > 0L } ?: track?.durationMs ?: 0L
        _state.value = _state.value.copy(
            currentTrack = track,
            isPlaying = mc.isPlaying,
            positionMs = mc.currentPosition.coerceAtLeast(0L),
            durationMs = duration,
            shuffleEnabled = mc.shuffleModeEnabled,
            repeatMode = fromMedia3Repeat(mc.repeatMode)
        )
    }

    private fun toMedia3Repeat(mode: RepeatMode): Int = when (mode) {
        RepeatMode.OFF -> Player.REPEAT_MODE_OFF
        RepeatMode.ALL -> Player.REPEAT_MODE_ALL
        RepeatMode.ONE -> Player.REPEAT_MODE_ONE
    }

    private fun fromMedia3Repeat(mode: Int): RepeatMode = when (mode) {
        Player.REPEAT_MODE_ONE -> RepeatMode.ONE
        Player.REPEAT_MODE_ALL -> RepeatMode.ALL
        else -> RepeatMode.OFF
    }

    private fun Track.toMediaItem(): MediaItem {
        val extras = Bundle().apply {
            putBoolean("isDemo", isDemo)
            putInt("bpm", bpm)
        }
        val metadata = MediaMetadata.Builder()
            .setTitle(title)
            .setArtist(artist)
            .setAlbumTitle(album)
            .setGenre(genre)
            .setArtworkUri(artworkUri?.let(Uri::parse))
            .setExtras(extras)
            .build()
        return MediaItem.Builder()
            .setMediaId(id)
            .setUri(uri)
            .setMediaMetadata(metadata)
            .build()
    }
}
