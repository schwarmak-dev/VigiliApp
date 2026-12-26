package com.example.data.media

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.PlaybackParams
import android.net.Uri
import android.os.Build
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.File

data class VoicePlaybackState(
    val activeMessageId: String? = null,
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val speed: Float = 1.0f,
    val error: String? = null
)

object VoicePlayerManager {
    private const val TAG = "VoicePlayerManager"
    private val SPEED_OPTIONS = listOf(1.0f, 1.5f, 2.0f)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val _state = MutableStateFlow(VoicePlaybackState())
    val state: StateFlow<VoicePlaybackState> = _state.asStateFlow()

    private var player: MediaPlayer? = null
    private var progressJob: Job? = null
    private var preferredSpeed: Float = 1.0f

    fun toggle(context: Context, messageId: String, source: String, fallbackDurationMs: Long = 0L) {
        val current = _state.value
        if (current.activeMessageId == messageId && player != null && !current.isBuffering) {
            if (current.isPlaying) {
                runCatching { player?.pause() }
                progressJob?.cancel()
                _state.value = current.copy(isPlaying = false)
            } else {
                runCatching {
                    player?.start()
                    applySpeed(player, preferredSpeed)
                    _state.value = current.copy(isPlaying = true, speed = preferredSpeed, error = null)
                    startProgressPolling()
                }.onFailure {
                    stop()
                }
            }
            return
        }

        stop()
        if (source.isBlank()) return

        _state.value = VoicePlaybackState(
            activeMessageId = messageId,
            isPlaying = false,
            isBuffering = true,
            positionMs = 0L,
            durationMs = fallbackDurationMs,
            speed = preferredSpeed,
            error = null
        )

        val mp = MediaPlayer()
        player = mp
        runCatching {
            mp.setAudioAttributes(
                AudioAttributes.Builder()
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .build()
            )
            when {
                source.startsWith("https://", ignoreCase = true) ||
                    source.startsWith("http://", ignoreCase = true) -> {
                    mp.setDataSource(source)
                }
                source.startsWith("content://", ignoreCase = true) ||
                    source.startsWith("file://", ignoreCase = true) -> {
                    mp.setDataSource(context.applicationContext, Uri.parse(source))
                }
                else -> {
                    val file = File(source)
                    if (!file.exists()) {
                        throw IllegalStateException("El archivo de audio ya no está disponible.")
                    }
                    mp.setDataSource(file.absolutePath)
                }
            }

            mp.setOnPreparedListener { ready ->
                if (player !== ready) return@setOnPreparedListener
                val actualDuration = ready.duration.toLong().takeIf { it > 0L } ?: fallbackDurationMs
                ready.start()
                applySpeed(ready, preferredSpeed)
                _state.value = VoicePlaybackState(
                    activeMessageId = messageId,
                    isPlaying = true,
                    isBuffering = false,
                    positionMs = 0L,
                    durationMs = actualDuration,
                    speed = preferredSpeed,
                    error = null
                )
                startProgressPolling()
            }
            mp.setOnCompletionListener { finished ->
                if (player !== finished) return@setOnCompletionListener
                progressJob?.cancel()
                val total = _state.value.durationMs
                _state.value = _state.value.copy(
                    isPlaying = false,
                    positionMs = 0L,
                    durationMs = total
                )
                runCatching { finished.seekTo(0) }
            }
            mp.setOnErrorListener { failed, what, extra ->
                if (player !== failed) return@setOnErrorListener true
                Log.w(TAG, "Error de reproducción: what=$what extra=$extra")
                releasePlayer()
                _state.value = VoicePlaybackState(
                    activeMessageId = messageId,
                    isPlaying = false,
                    isBuffering = false,
                    error = "No se pudo reproducir el audio."
                )
                true
            }
            mp.prepareAsync()
        }.onFailure { error ->
            Log.w(TAG, "No se pudo preparar el audio: ${error.message}")
            releasePlayer()
            _state.value = VoicePlaybackState(
                activeMessageId = messageId,
                isPlaying = false,
                isBuffering = false,
                error = "Audio no disponible."
            )
        }
    }

    fun seekTo(messageId: String, fraction: Float) {
        val current = _state.value
        val mp = player ?: return
        if (current.activeMessageId != messageId || current.durationMs <= 0L) return
        val clamped = fraction.coerceIn(0f, 1f)
        val targetMs = (current.durationMs * clamped).toInt()
        runCatching {
            mp.seekTo(targetMs)
            _state.value = current.copy(positionMs = targetMs.toLong())
        }
    }

    fun cycleSpeed() {
        val currentIdx = SPEED_OPTIONS.indexOfFirst { kotlin.math.abs(it - preferredSpeed) < 0.05f }
        val nextSpeed = SPEED_OPTIONS[(currentIdx + 1) % SPEED_OPTIONS.size]
        preferredSpeed = nextSpeed
        val mp = player
        if (mp != null && _state.value.isPlaying) {
            applySpeed(mp, nextSpeed)
        }
        _state.value = _state.value.copy(speed = nextSpeed)
    }

    fun formatSpeedLabel(speed: Float): String = when {
        kotlin.math.abs(speed - 1.5f) < 0.05f -> "1.5x"
        kotlin.math.abs(speed - 2.0f) < 0.05f -> "2x"
        else -> "1x"
    }

    fun stop() {
        progressJob?.cancel()
        progressJob = null
        releasePlayer()
        _state.value = VoicePlaybackState(speed = preferredSpeed)
    }

    private fun applySpeed(mp: MediaPlayer?, speed: Float) {
        if (mp == null || Build.VERSION.SDK_INT < Build.VERSION_CODES.M) return
        runCatching {
            val params = mp.playbackParams ?: PlaybackParams()
            params.speed = speed.coerceIn(0.5f, 2.5f)
            mp.playbackParams = params
        }
    }

    private fun startProgressPolling() {
        progressJob?.cancel()
        progressJob = scope.launch {
            while (isActive) {
                val mp = player ?: break
                val isPlaying = runCatching { mp.isPlaying }.getOrDefault(false)
                if (!isPlaying) break
                val pos = runCatching { mp.currentPosition.toLong() }.getOrDefault(_state.value.positionMs)
                val dur = runCatching { mp.duration.toLong() }.getOrDefault(_state.value.durationMs)
                    .takeIf { it > 0L } ?: _state.value.durationMs
                _state.value = _state.value.copy(
                    isPlaying = true,
                    positionMs = pos.coerceAtLeast(0L),
                    durationMs = dur
                )
                delay(120L)
            }
        }
    }

    private fun releasePlayer() {
        runCatching { player?.stop() }
        runCatching { player?.reset() }
        runCatching { player?.release() }
        player = null
    }
}
