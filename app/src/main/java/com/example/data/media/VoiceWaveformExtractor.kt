package com.example.data.media

import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.nio.ByteOrder
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.abs
import kotlin.math.sin
import kotlin.math.sqrt

object VoiceWaveformExtractor {
    const val DEFAULT_BAR_COUNT = 32
    private val cache = ConcurrentHashMap<String, List<Float>>()

    suspend fun getWaveform(
        cacheKey: String,
        source: String,
        barCount: Int = DEFAULT_BAR_COUNT
    ): List<Float> {
        cache[cacheKey]?.let { if (it.size == barCount) return it }

        val computed = withContext(Dispatchers.IO) {
            val localFile = when {
                source.startsWith("https://", ignoreCase = true) ||
                    source.startsWith("http://", ignoreCase = true) -> null
                source.startsWith("file://", ignoreCase = true) -> File(source.removePrefix("file://"))
                source.startsWith("content://", ignoreCase = true) -> null
                else -> File(source)
            }

            if (localFile != null && localFile.exists() && localFile.length() > 0L) {
                extractFromLocalFile(localFile, barCount)
                    ?: generateFallbackEnvelope(cacheKey, barCount)
            } else {
                generateFallbackEnvelope(cacheKey, barCount)
            }
        }

        cache[cacheKey] = computed
        return computed
    }

    fun generateFallbackEnvelope(seedKey: String, barCount: Int = DEFAULT_BAR_COUNT): List<Float> {
        val hash = seedKey.hashCode()
        return List(barCount) { idx ->
            val phase = (hash and 0xFF) * 0.05f
            val wave1 = abs(sin(idx * 0.42f + phase))
            val wave2 = abs(sin(idx * 0.91f + phase * 1.7f))
            val env = 0.45f + 0.55f * sin(idx.toFloat() / (barCount - 1).coerceAtLeast(1) * Math.PI.toFloat())
            (0.18f + (wave1 * 0.52f + wave2 * 0.30f) * env).coerceIn(0.15f, 1.0f)
        }
    }

    private fun extractFromLocalFile(file: File, barCount: Int): List<Float>? {
        var extractor: MediaExtractor? = null
        var codec: MediaCodec? = null
        return runCatching {
            extractor = MediaExtractor().apply { setDataSource(file.absolutePath) }
            val trackIndex = (0 until extractor!!.trackCount).firstOrNull { i ->
                val mime = extractor!!.getTrackFormat(i).getString(MediaFormat.KEY_MIME).orEmpty()
                mime.startsWith("audio/")
            } ?: return null

            val format = extractor!!.getTrackFormat(trackIndex)
            val mime = format.getString(MediaFormat.KEY_MIME) ?: return null
            extractor!!.selectTrack(trackIndex)

            codec = MediaCodec.createDecoderByType(mime).apply {
                configure(format, null, null, 0)
                start()
            }

            val samples = mutableListOf<Float>()
            val bufferInfo = MediaCodec.BufferInfo()
            var inputDone = false
            var outputDone = false
            var iterations = 0

            while (!outputDone && iterations < 1200) {
                iterations++
                if (!inputDone) {
                    val inIndex = codec!!.dequeueInputBuffer(5_000L)
                    if (inIndex >= 0) {
                        val inBuf = codec!!.getInputBuffer(inIndex) ?: continue
                        val sampleSize = extractor!!.readSampleData(inBuf, 0)
                        if (sampleSize < 0) {
                            codec!!.queueInputBuffer(inIndex, 0, 0, 0L, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                            inputDone = true
                        } else {
                            codec!!.queueInputBuffer(inIndex, 0, sampleSize, extractor!!.sampleTime, 0)
                            extractor!!.advance()
                        }
                    }
                }

                val outIndex = codec!!.dequeueOutputBuffer(bufferInfo, 5_000L)
                if (outIndex >= 0) {
                    val outBuf = codec!!.getOutputBuffer(outIndex)
                    if (outBuf != null && bufferInfo.size > 0) {
                        outBuf.order(ByteOrder.LITTLE_ENDIAN)
                        outBuf.position(bufferInfo.offset)
                        outBuf.limit(bufferInfo.offset + bufferInfo.size)
                        val shortCount = bufferInfo.size / 2
                        if (shortCount > 0) {
                            var sumSq = 0.0
                            val step = (shortCount / 16).coerceAtLeast(1)
                            var taken = 0
                            var s = 0
                            while (s < shortCount) {
                                val v = outBuf.getShort(bufferInfo.offset + s * 2) / 32768.0
                                sumSq += v * v
                                taken++
                                s += step
                            }
                            if (taken > 0) {
                                samples.add(sqrt(sumSq / taken).toFloat())
                            }
                        }
                    }
                    codec!!.releaseOutputBuffer(outIndex, false)
                    if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                        outputDone = true
                    }
                }
            }

            if (samples.isEmpty()) return null
            val bucketSize = (samples.size.toFloat() / barCount).coerceAtLeast(1f)
            val peaks = MutableList(barCount) { idx ->
                val start = (idx * bucketSize).toInt().coerceIn(0, samples.lastIndex)
                val end = (((idx + 1) * bucketSize).toInt()).coerceIn(start + 1, samples.size)
                var maxPeak = 0f
                for (i in start until end) {
                    if (samples[i] > maxPeak) maxPeak = samples[i]
                }
                maxPeak
            }
            val globalMax = peaks.maxOrNull()?.takeIf { it > 0.001f } ?: return null
            peaks.map { (it / globalMax).coerceIn(0.16f, 1.0f) }
        }.getOrNull().also {
            runCatching { codec?.stop() }
            runCatching { codec?.release() }
            runCatching { extractor?.release() }
        }
    }
}
