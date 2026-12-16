package com.example.audio

import android.content.ComponentName
import android.content.Context
import android.net.Uri
import android.util.Base64
import android.util.Log
import androidx.core.content.ContextCompat
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.example.data.Track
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
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.File
import kotlin.math.abs

enum class RepeatMode {
    OFF,
    ALL,
    ONE
}

data class PlayerState(
    val currentTrack: Track? = null,
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val currentPositionMs: Long = 0L,
    val durationMs: Long = 0L,
    val playbackSpeed: Float = 1.0f,
    val isShuffleEnabled: Boolean = false,
    val repeatMode: RepeatMode = RepeatMode.ALL,
    val errorMessage: String? = null
)

class MusicPlayerController(
    context: Context,
    private val onTrackCompleted: () -> Unit = {}
) {
    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var mediaController: MediaController? = null
    private val pendingActions = mutableListOf<(MediaController) -> Unit>()
    private var isReleased = false

    private var progressJob: Job? = null
    private var currentLocalCacheFile: File? = null

    private val _state = MutableStateFlow(PlayerState())
    val state: StateFlow<PlayerState> = _state.asStateFlow()

    init {
        ensureControllerConnected()
    }

    private fun ensureControllerConnected() {
        if (isReleased || mediaController != null || controllerFuture != null) return

        val sessionToken = SessionToken(
            appContext,
            ComponentName(appContext, PlaybackService::class.java)
        )
        val future = MediaController.Builder(appContext, sessionToken)
            .setListener(object : MediaController.Listener {
                override fun onDisconnected(controller: MediaController) {
                    handleControllerDisconnected()
                }
            })
            .buildAsync()

        controllerFuture = future
        future.addListener(
            {
                if (isReleased) {
                    MediaController.releaseFuture(future)
                    return@addListener
                }
                try {
                    val controller = future.get()
                    mediaController = controller
                    attachListener(controller)
                    val actions = pendingActions.toList()
                    pendingActions.clear()
                    actions.forEach { action -> action(controller) }
                } catch (e: Exception) {
                    Log.e("MusicPlayer", "Failed to connect MediaController", e)
                    controllerFuture = null
                    pendingActions.clear()
                    _state.update {
                        it.copy(
                            isPlaying = false,
                            isBuffering = false,
                            errorMessage = "Audio service unavailable. Tap play to retry."
                        )
                    }
                }
            },
            ContextCompat.getMainExecutor(appContext)
        )
    }

    private fun handleControllerDisconnected() {
        stopProgressTicker()
        mediaController = null
        controllerFuture = null
        pendingActions.clear()
        _state.update {
            it.copy(
                isPlaying = false,
                isBuffering = false
            )
        }
    }

    private fun withController(action: (MediaController) -> Unit) {
        if (isReleased) return
        val existing = mediaController
        if (existing != null && existing.isConnected) {
            action(existing)
            return
        }
        pendingActions.add(action)
        ensureControllerConnected()
    }

    private fun attachListener(controller: MediaController) {
        controller.addListener(object : Player.Listener {
            override fun onPlaybackStateChanged(playbackState: Int) {
                when (playbackState) {
                    Player.STATE_BUFFERING -> {
                        _state.update { it.copy(isBuffering = true) }
                    }
                    Player.STATE_READY -> {
                        val dur = controller.duration.takeIf { it != C.TIME_UNSET && it > 0L }
                        _state.update {
                            it.copy(
                                isBuffering = false,
                                durationMs = dur ?: it.durationMs,
                                currentPositionMs = controller.currentPosition.coerceAtLeast(0L),
                                errorMessage = null
                            )
                        }
                    }
                    Player.STATE_ENDED -> {
                        stopProgressTicker()
                        val finalDuration = controller.duration
                            .takeIf { it != C.TIME_UNSET && it > 0L }
                            ?: _state.value.durationMs
                        _state.update {
                            it.copy(
                                isPlaying = false,
                                isBuffering = false,
                                durationMs = finalDuration,
                                currentPositionMs = finalDuration
                            )
                        }
                        onTrackCompleted()
                    }
                    Player.STATE_IDLE -> {
                        stopProgressTicker()
                        _state.update { it.copy(isBuffering = false) }
                    }
                }
            }

            override fun onIsPlayingChanged(isPlaying: Boolean) {
                _state.update {
                    it.copy(
                        isPlaying = isPlaying,
                        currentPositionMs = controller.currentPosition.coerceAtLeast(0L)
                    )
                }
                if (isPlaying) {
                    startProgressTicker()
                } else {
                    stopProgressTicker()
                }
            }

            override fun onPlayerError(error: PlaybackException) {
                Log.e("MusicPlayer", "MediaController playback error: ${error.errorCodeName}", error)
                currentLocalCacheFile?.let { file ->
                    if (file.exists()) {
                        file.delete()
                    }
                }
                currentLocalCacheFile = null
                stopProgressTicker()
                _state.update {
                    it.copy(
                        isPlaying = false,
                        isBuffering = false,
                        errorMessage = "Unable to play this audio track cleanly. Check connection or audio format."
                    )
                }
            }
        })
    }

    fun setBufferingTrack(track: Track) {
        stopProgressTicker()
        currentLocalCacheFile = null
        pendingActions.clear()
        _state.update {
            it.copy(
                currentTrack = track,
                isPlaying = false,
                isBuffering = true,
                currentPositionMs = 0L,
                durationMs = 0L,
                errorMessage = null
            )
        }
        withController { controller ->
            controller.stop()
            controller.clearMediaItems()
        }
    }

    fun playSource(track: Track, dataSource: String) {
        stopProgressTicker()
        val desiredSpeed = _state.value.playbackSpeed
        val repeatOne = _state.value.repeatMode == RepeatMode.ONE
        val uri = if (dataSource.startsWith("/")) {
            val file = File(dataSource)
            currentLocalCacheFile = file
            Uri.fromFile(file)
        } else {
            currentLocalCacheFile = null
            Uri.parse(dataSource)
        }

        val mediaItem = buildMediaItem(track, uri)

        _state.update {
            it.copy(
                currentTrack = track,
                isPlaying = false,
                isBuffering = true,
                currentPositionMs = 0L,
                durationMs = 0L,
                errorMessage = null
            )
        }

        withController { controller ->
            try {
                controller.repeatMode = if (repeatOne) Player.REPEAT_MODE_ONE else Player.REPEAT_MODE_OFF
                applyPlaybackSpeed(controller, desiredSpeed)
                controller.setMediaItem(mediaItem)
                controller.prepare()
                controller.play()
            } catch (e: Exception) {
                Log.e("MusicPlayer", "Failed to start MediaController playback", e)
                _state.update {
                    it.copy(
                        isPlaying = false,
                        isBuffering = false,
                        errorMessage = e.localizedMessage ?: "Audio playback error"
                    )
                }
            }
        }
    }

    private fun buildMediaItem(track: Track, uri: Uri): MediaItem {
        val metadataBuilder = MediaMetadata.Builder()
            .setTitle(track.title)
            .setArtist(track.artist)
            .setAlbumTitle("Southeastern Blog")
            .setGenre(track.genre.ifBlank { "Music" })

        val cover = track.coverUrl?.trim()
        if (!cover.isNullOrBlank()) {
            if (cover.startsWith("data:image", ignoreCase = true)) {
                val base64Part = cover.substringAfter(",", missingDelimiterValue = "")
                if (base64Part.isNotEmpty()) {
                    runCatching {
                        Base64.decode(base64Part, Base64.DEFAULT)
                    }.getOrNull()?.takeIf { it.isNotEmpty() }?.let { artworkBytes ->
                        metadataBuilder.setArtworkData(artworkBytes, MediaMetadata.PICTURE_TYPE_FRONT_COVER)
                    }
                }
            } else {
                metadataBuilder.setArtworkUri(Uri.parse(cover))
            }
        }

        return MediaItem.Builder()
            .setMediaId(track.id)
            .setUri(uri)
            .setMediaMetadata(metadataBuilder.build())
            .build()
    }

    private fun applyPlaybackSpeed(controller: MediaController, speed: Float) {
        if (abs(speed - 1.0f) < 0.01f) {
            controller.playbackParameters = PlaybackParameters.DEFAULT
        } else {
            controller.setPlaybackSpeed(speed)
        }
    }

    fun togglePlayPause() {
        withController { controller ->
            if (_state.value.isBuffering && controller.playbackState == Player.STATE_BUFFERING) return@withController
            if (controller.playbackState == Player.STATE_ENDED) {
                controller.seekTo(0L)
                controller.play()
                return@withController
            }
            if (controller.isPlaying) {
                controller.pause()
            } else {
                controller.play()
            }
        }
    }

    fun pause() {
        withController { controller ->
            if (controller.isPlaying) {
                controller.pause()
            }
        }
    }

    fun seekTo(positionMs: Long) {
        withController { controller ->
            val maxDur = _state.value.durationMs.coerceAtLeast(0L)
            val clamped = if (maxDur > 0L) positionMs.coerceIn(0L, maxDur) else positionMs.coerceAtLeast(0L)
            controller.seekTo(clamped)
            _state.update { it.copy(currentPositionMs = clamped) }
        }
    }

    fun seekBy(deltaMs: Long) {
        seekTo(_state.value.currentPositionMs + deltaMs)
    }

    fun setPlaybackSpeed(speed: Float) {
        _state.update { it.copy(playbackSpeed = speed) }
        mediaController?.takeIf { it.isConnected }?.let { controller ->
            applyPlaybackSpeed(controller, speed)
        }
    }

    fun toggleShuffle() {
        _state.update { it.copy(isShuffleEnabled = !it.isShuffleEnabled) }
    }

    fun cycleRepeatMode() {
        _state.update { state ->
            val next = when (state.repeatMode) {
                RepeatMode.OFF -> RepeatMode.ALL
                RepeatMode.ALL -> RepeatMode.ONE
                RepeatMode.ONE -> RepeatMode.OFF
            }
            mediaController?.takeIf { it.isConnected }?.repeatMode =
                if (next == RepeatMode.ONE) Player.REPEAT_MODE_ONE else Player.REPEAT_MODE_OFF
            state.copy(repeatMode = next)
        }
    }

    fun failBuffering(message: String) {
        stopProgressTicker()
        currentLocalCacheFile = null
        pendingActions.clear()
        _state.update {
            it.copy(
                isPlaying = false,
                isBuffering = false,
                errorMessage = message
            )
        }
        mediaController?.takeIf { it.isConnected }?.let { controller ->
            controller.stop()
            controller.clearMediaItems()
        }
    }

    fun stop() {
        stopProgressTicker()
        currentLocalCacheFile = null
        pendingActions.clear()
        mediaController?.takeIf { it.isConnected }?.let { controller ->
            controller.stop()
            controller.clearMediaItems()
        }
        _state.update {
            PlayerState(
                playbackSpeed = it.playbackSpeed,
                isShuffleEnabled = it.isShuffleEnabled,
                repeatMode = it.repeatMode
            )
        }
    }

    fun release() {
        isReleased = true
        stopProgressTicker()
        pendingActions.clear()
        currentLocalCacheFile = null
        mediaController?.let { controller ->
            controller.stop()
            controller.clearMediaItems()
        }
        mediaController = null
        controllerFuture?.let { MediaController.releaseFuture(it) }
        controllerFuture = null
        scope.cancel()
    }

    private fun startProgressTicker() {
        progressJob?.cancel()
        progressJob = scope.launch {
            while (isActive) {
                val controller = mediaController
                if (controller != null && controller.isConnected) {
                    val dur = controller.duration.takeIf { it != C.TIME_UNSET && it > 0L }
                    val pos = controller.currentPosition.coerceAtLeast(0L)
                    _state.update {
                        it.copy(
                            currentPositionMs = pos,
                            durationMs = dur ?: it.durationMs
                        )
                    }
                }
                delay(150L)
            }
        }
    }

    private fun stopProgressTicker() {
        progressJob?.cancel()
        progressJob = null
    }
}
