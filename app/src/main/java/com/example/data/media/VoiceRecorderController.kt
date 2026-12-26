package com.example.data.media

import android.content.Context
import android.media.MediaRecorder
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

sealed interface VoiceRecordingState {
    data object Idle : VoiceRecordingState
    data class Recording(val elapsedMs: Long, val amplitude: Float = 0f) : VoiceRecordingState
}

data class VoiceRecordingResult(
    val filePath: String,
    val durationMs: Long
)

class VoiceRecorderController(
    private val context: Context
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val _state = MutableStateFlow<VoiceRecordingState>(VoiceRecordingState.Idle)
    val state: StateFlow<VoiceRecordingState> = _state.asStateFlow()

    private var recorder: MediaRecorder? = null
    private var outputFile: File? = null
    private var startedAtMs: Long = 0L
    private var timerJob: Job? = null

    fun start(onMaxDurationReached: ((VoiceRecordingResult) -> Unit)? = null): Result<Unit> {
        if (_state.value is VoiceRecordingState.Recording) {
            return Result.success(Unit)
        }
        return runCatching {
            val dir = File(context.filesDir, "voice_notes").apply { mkdirs() }
            val file = File(dir, "voice_${System.currentTimeMillis()}.m4a")
            outputFile = file

            val instance = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(context)
            } else {
                @Suppress("DEPRECATION")
                MediaRecorder()
            }

            instance.apply {
                setAudioSource(MediaRecorder.AudioSource.MIC)
                setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                setAudioChannels(1)
                setAudioSamplingRate(44_100)
                setAudioEncodingBitRate(48_000)
                setMaxDuration(MAX_DURATION_MS.toInt())
                setOutputFile(file.absolutePath)
                setOnInfoListener { _, what, _ ->
                    if (what == MediaRecorder.MEDIA_RECORDER_INFO_MAX_DURATION_REACHED) {
                        val result = this@VoiceRecorderController.stop()
                        if (result != null) {
                            onMaxDurationReached?.invoke(result)
                        }
                    }
                }
                prepare()
                start()
            }
            recorder = instance
            startedAtMs = System.currentTimeMillis()
            _state.value = VoiceRecordingState.Recording(0L, 0f)

            timerJob?.cancel()
            timerJob = scope.launch {
                while (isActive && _state.value is VoiceRecordingState.Recording) {
                    val elapsed = (System.currentTimeMillis() - startedAtMs).coerceAtMost(MAX_DURATION_MS)
                    val rawAmp = runCatching { recorder?.maxAmplitude ?: 0 }.getOrDefault(0)
                    val normalizedAmp = (rawAmp / 18_000f).coerceIn(0f, 1f)
                    _state.value = VoiceRecordingState.Recording(elapsed, normalizedAmp)
                    delay(110L)
                }
            }
        }.onFailure { error ->
            Log.w(TAG, "No se pudo iniciar la grabación: ${error.message}")
            cleanupRecorder()
            outputFile?.delete()
            outputFile = null
            _state.value = VoiceRecordingState.Idle
        }
    }

    fun stop(): VoiceRecordingResult? {
        val currentRecorder = recorder ?: run {
            _state.value = VoiceRecordingState.Idle
            return null
        }
        val file = outputFile
        val elapsed = (System.currentTimeMillis() - startedAtMs).coerceIn(0L, MAX_DURATION_MS)
        timerJob?.cancel()
        timerJob = null

        var stoppedCleanly = false
        try {
            currentRecorder.stop()
            stoppedCleanly = true
        } catch (e: RuntimeException) {
            Log.w(TAG, "Grabación demasiado corta o interrumpida: ${e.message}")
        } finally {
            cleanupRecorder()
            _state.value = VoiceRecordingState.Idle
            outputFile = null
        }

        if (!stoppedCleanly || file == null || !file.exists() || file.length() == 0L || elapsed < MIN_DURATION_MS) {
            file?.delete()
            return null
        }
        return VoiceRecordingResult(filePath = file.absolutePath, durationMs = elapsed)
    }

    fun cancel() {
        timerJob?.cancel()
        timerJob = null
        try {
            recorder?.stop()
        } catch (_: Exception) {
            // Ignored on short cancel.
        } finally {
            cleanupRecorder()
            outputFile?.delete()
            outputFile = null
            _state.value = VoiceRecordingState.Idle
        }
    }

    private fun cleanupRecorder() {
        runCatching { recorder?.reset() }
        runCatching { recorder?.release() }
        recorder = null
    }

    companion object {
        private const val TAG = "VoiceRecorder"
        const val MAX_DURATION_MS = 120_000L
        const val MIN_DURATION_MS = 500L
    }
}
