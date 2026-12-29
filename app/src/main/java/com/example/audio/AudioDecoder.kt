package com.example.audio

import android.content.Context
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.abs

data class DecodedAudio(
    val pcmStereo: FloatArray,
    val durationMs: Long,
    val waveform: FloatArray,
    val estimatedBpm: Float
)

/**
 * Decodes local MP3, WAV, AAC/M4A audio files offline via MediaExtractor + MediaCodec
 * into 44.1 kHz interleaved stereo float PCM suitable for real-time scratching,
 * pitch-shifting, looping, and DSP effects.
 */
object AudioDecoder {
    private const val TARGET_SAMPLE_RATE = SynthGenerator.SAMPLE_RATE
    // Cap decoded length at ~5 minutes to preserve phone RAM safely
    private const val MAX_OUTPUT_FRAMES = TARGET_SAMPLE_RATE * 60 * 5

    suspend fun decodeUri(context: Context, uri: Uri): DecodedAudio = withContext(Dispatchers.IO) {
        val extractor = MediaExtractor()
        try {
            extractor.setDataSource(context, uri, null)
            var audioTrackIndex = -1
            var trackFormat: MediaFormat? = null
            for (i in 0 until extractor.trackCount) {
                val fmt = extractor.getTrackFormat(i)
                val mime = fmt.getString(MediaFormat.KEY_MIME) ?: ""
                if (mime.startsWith("audio/")) {
                    audioTrackIndex = i
                    trackFormat = fmt
                    break
                }
            }
            require(audioTrackIndex >= 0 && trackFormat != null) { "No supported audio track found." }

            extractor.selectTrack(audioTrackIndex)
            val mime = trackFormat.getString(MediaFormat.KEY_MIME) ?: "audio/mpeg"
            val sampleRate = if (trackFormat.containsKey(MediaFormat.KEY_SAMPLE_RATE)) {
                trackFormat.getInteger(MediaFormat.KEY_SAMPLE_RATE)
            } else {
                TARGET_SAMPLE_RATE
            }
            val channels = if (trackFormat.containsKey(MediaFormat.KEY_CHANNEL_COUNT)) {
                trackFormat.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
            } else {
                2
            }

            val codec = MediaCodec.createDecoderByType(mime)
            codec.configure(trackFormat, null, null, 0)
            codec.start()

            val rawPcmBytes = ByteArrayOutputStream(256 * 1024)
            val info = MediaCodec.BufferInfo()
            var isInputDone = false
            var isOutputDone = false
            var currentChannels = channels
            var currentSampleRate = sampleRate

            val maxRawBytes = (currentSampleRate * currentChannels * 2L * 60L * 5L).coerceAtMost(80L * 1024L * 1024L)

            try {
                while (!isOutputDone && rawPcmBytes.size() < maxRawBytes) {
                    if (!isInputDone) {
                        val inIdx = codec.dequeueInputBuffer(10_000)
                        if (inIdx >= 0) {
                            val inBuf: ByteBuffer? = codec.getInputBuffer(inIdx)
                            if (inBuf != null) {
                                val read = extractor.readSampleData(inBuf, 0)
                                if (read < 0) {
                                    codec.queueInputBuffer(inIdx, 0, 0, 0, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                                    isInputDone = true
                                } else {
                                    codec.queueInputBuffer(inIdx, 0, read, extractor.sampleTime, 0)
                                    extractor.advance()
                                }
                            }
                        }
                    }

                    val outIdx = codec.dequeueOutputBuffer(info, 10_000)
                    when {
                        outIdx >= 0 -> {
                            val outBuf: ByteBuffer? = codec.getOutputBuffer(outIdx)
                            if (outBuf != null && info.size > 0) {
                                outBuf.position(info.offset)
                                outBuf.limit(info.offset + info.size)
                                val chunk = ByteArray(info.size)
                                outBuf.get(chunk)
                                rawPcmBytes.write(chunk)
                            }
                            codec.releaseOutputBuffer(outIdx, false)
                            if ((info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                                isOutputDone = true
                            }
                        }
                        outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                            val outFmt = codec.outputFormat
                            if (outFmt.containsKey(MediaFormat.KEY_CHANNEL_COUNT)) {
                                currentChannels = outFmt.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
                            }
                            if (outFmt.containsKey(MediaFormat.KEY_SAMPLE_RATE)) {
                                currentSampleRate = outFmt.getInteger(MediaFormat.KEY_SAMPLE_RATE)
                            }
                        }
                    }
                }
            } finally {
                codec.stop()
                codec.release()
            }

            val bytes = rawPcmBytes.toByteArray()
            val shortBuf = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN).asShortBuffer()
            val totalInputSamples = shortBuf.remaining()
            val inputFrames = totalInputSamples / currentChannels.coerceAtLeast(1)
            require(inputFrames > 0) { "Decoded audio stream is empty." }

            // Convert to float stereo
            val ratio = currentSampleRate.toDouble() / TARGET_SAMPLE_RATE.toDouble()
            val outputFrames = (inputFrames / ratio).toInt().coerceIn(1, MAX_OUTPUT_FRAMES)
            val stereoPcm = FloatArray(outputFrames * 2)

            for (f in 0 until outputFrames) {
                val srcPos = f * ratio
                val idx0 = srcPos.toInt().coerceIn(0, inputFrames - 1)
                val base0 = idx0 * currentChannels
                val l = shortBuf.get(base0) / 32768f
                val r = if (currentChannels >= 2) shortBuf.get(base0 + 1) / 32768f else l
                stereoPcm[f * 2] = l
                stereoPcm[f * 2 + 1] = r
            }

            val durationMs = (outputFrames.toLong() * 1000L) / TARGET_SAMPLE_RATE
            val waveform = SynthGenerator.computeWaveformPeaks(stereoPcm, 160)
            val bpm = estimateBpm(stereoPcm)
            DecodedAudio(stereoPcm, durationMs, waveform, bpm)
        } finally {
            extractor.release()
        }
    }

    /**
     * Energy-flux onset autocorrelation BPM estimator (90–160 BPM range).
     */
    private fun estimateBpm(stereoPcm: FloatArray): Float {
        val totalFrames = stereoPcm.size / 2
        val hop = 1024
        val windows = (totalFrames / hop).coerceAtMost(1800)
        if (windows < 120) return 128f

        val energy = FloatArray(windows)
        for (w in 0 until windows) {
            var sum = 0f
            val start = w * hop
            for (i in 0 until hop step 4) {
                val idx = (start + i) * 2
                if (idx + 1 < stereoPcm.size) {
                    val m = (abs(stereoPcm[idx]) + abs(stereoPcm[idx + 1])) * 0.5f
                    sum += m * m
                }
            }
            energy[w] = sum
        }

        // Positive first-order flux
        val flux = FloatArray(windows)
        for (w in 1 until windows) {
            flux[w] = (energy[w] - energy[w - 1]).coerceAtLeast(0f)
        }

        val fps = TARGET_SAMPLE_RATE.toFloat() / hop.toFloat()
        var bestBpm = 128f
        var bestScore = -1f
        for (bpm in 90..160) {
            val lag = ((60f / bpm) * fps).toInt().coerceAtLeast(1)
            var score = 0f
            for (i in lag until windows) {
                score += flux[i] * flux[i - lag]
            }
            if (score > bestScore) {
                bestScore = score
                bestBpm = bpm.toFloat()
            }
        }
        return bestBpm
    }
}
