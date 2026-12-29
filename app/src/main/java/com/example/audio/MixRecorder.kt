package com.example.audio

import android.content.ContentValues
import android.content.Context
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaFormat
import android.media.MediaMuxer
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.RandomAccessFile
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class SavedRecordingResult(
    val title: String,
    val filePath: String,
    val durationMs: Long,
    val sizeBytes: Long
)

/**
 * Captures the live stereo master bus PCM directly into lossless 16-bit WAV files,
 * and supports encoding to AAC (.m4a) plus exporting to the device Music directory via MediaStore.
 */
class MixRecorder(
    private val context: Context,
    private val sampleRate: Int = SynthGenerator.SAMPLE_RATE
) {
    private val recordingsDir: File = File(context.filesDir, "recordings").apply { mkdirs() }

    @Volatile var isRecording: Boolean = false
        private set

    private var activeFile: File? = null
    private var activeTitle: String = ""
    private var outStream: BufferedOutputStream? = null
    private var totalFramesWritten: Long = 0L
    private val lock = Any()

    fun getElapsedDurationMs(): Long = (totalFramesWritten * 1000L) / sampleRate

    fun startRecording(customTitle: String? = null): Boolean {
        synchronized(lock) {
            if (isRecording) return false
            val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
            val title = customTitle?.takeIf { it.isNotBlank() } ?: "RealDJX_Mix_$stamp"
            val safeName = title.replace(Regex("[^a-zA-Z0-9_-]"), "_") + ".wav"
            val file = File(recordingsDir, safeName)

            val fos = FileOutputStream(file)
            val bos = BufferedOutputStream(fos, 16 * 1024)
            // Reserve 44-byte WAV header
            bos.write(ByteArray(44))

            activeFile = file
            activeTitle = title
            outStream = bos
            totalFramesWritten = 0L
            isRecording = true
            return true
        }
    }

    fun writeMasterBlock(stereoPcm: FloatArray, frameCount: Int) {
        if (!isRecording) return
        val bytes = ByteArray(frameCount * 4) // 2 channels * 2 bytes (16-bit PCM)
        for (i in 0 until frameCount * 2) {
            val s = (stereoPcm[i].coerceIn(-1f, 1f) * 32767f).toInt().toShort()
            bytes[i * 2] = (s.toInt() and 0xFF).toByte()
            bytes[i * 2 + 1] = ((s.toInt() shr 8) and 0xFF).toByte()
        }
        synchronized(lock) {
            val stream = outStream ?: return
            try {
                stream.write(bytes)
                totalFramesWritten += frameCount
            } catch (_: Exception) {
                isRecording = false
            }
        }
    }

    fun stopRecording(): SavedRecordingResult? {
        synchronized(lock) {
            if (!isRecording) return null
            isRecording = false
            val stream = outStream
            val file = activeFile
            val frames = totalFramesWritten
            val title = activeTitle
            outStream = null
            activeFile = null

            try {
                stream?.flush()
                stream?.close()
            } catch (_: Exception) {
            }

            if (file == null || !file.exists() || frames == 0L) {
                file?.delete()
                return null
            }

            val dataBytes = frames * 4L
            writeWavHeader(file, dataBytes, sampleRate, channels = 2, bitsPerSample = 16)
            val durationMs = (frames * 1000L) / sampleRate
            return SavedRecordingResult(
                title = title,
                filePath = file.absolutePath,
                durationMs = durationMs,
                sizeBytes = file.length()
            )
        }
    }

    private fun writeWavHeader(file: File, dataSize: Long, sampleRate: Int, channels: Int, bitsPerSample: Int) {
        val totalDataLen = dataSize + 36
        val byteRate = sampleRate * channels * bitsPerSample / 8
        val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN)
        header.put("RIFF".toByteArray(Charsets.US_ASCII))
        header.putInt(totalDataLen.toInt())
        header.put("WAVE".toByteArray(Charsets.US_ASCII))
        header.put("fmt ".toByteArray(Charsets.US_ASCII))
        header.putInt(16) // PCM chunk size
        header.putShort(1) // PCM format
        header.putShort(channels.toShort())
        header.putInt(sampleRate)
        header.putInt(byteRate)
        header.putShort((channels * bitsPerSample / 8).toShort())
        header.putShort(bitsPerSample.toShort())
        header.put("data".toByteArray(Charsets.US_ASCII))
        header.putInt(dataSize.toInt())

        RandomAccessFile(file, "rw").use { raf ->
            raf.seek(0)
            raf.write(header.array())
        }
    }

    /**
     * Converts a recorded WAV file to AAC (.m4a) format using Android MediaCodec + MediaMuxer.
     */
    suspend fun exportToAac(wavFile: File): File = withContext(Dispatchers.IO) {
        val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val outFile = File(exportDir, wavFile.nameWithoutExtension + ".m4a")
        if (outFile.exists()) outFile.delete()

        val format = MediaFormat.createAudioFormat(MediaFormat.MIMETYPE_AUDIO_AAC, sampleRate, 2).apply {
            setInteger(MediaFormat.KEY_AAC_PROFILE, MediaCodecInfo.CodecProfileLevel.AACObjectLC)
            setInteger(MediaFormat.KEY_BIT_RATE, 192_000)
            setInteger(MediaFormat.KEY_MAX_INPUT_SIZE, 16384)
        }

        val codec = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_AUDIO_AAC)
        codec.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
        codec.start()

        val muxer = MediaMuxer(outFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
        var trackIndex = -1
        var muxerStarted = false
        val info = MediaCodec.BufferInfo()
        val readBuf = ByteArray(4096)
        var presentationTimeUs = 0L
        var inputEos = false
        var outputEos = false

        FileInputStream(wavFile).use { fis ->
            fis.skip(44) // skip WAV header
            try {
                while (!outputEos) {
                    if (!inputEos) {
                        val inIdx = codec.dequeueInputBuffer(10_000)
                        if (inIdx >= 0) {
                            val inBuf = codec.getInputBuffer(inIdx)
                            if (inBuf != null) {
                                inBuf.clear()
                                val bytesRead = fis.read(readBuf, 0, minOf(readBuf.size, inBuf.remaining()))
                                if (bytesRead <= 0) {
                                    codec.queueInputBuffer(inIdx, 0, 0, presentationTimeUs, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                                    inputEos = true
                                } else {
                                    inBuf.put(readBuf, 0, bytesRead)
                                    val framesRead = bytesRead / 4
                                    codec.queueInputBuffer(inIdx, 0, bytesRead, presentationTimeUs, 0)
                                    presentationTimeUs += (framesRead * 1_000_000L) / sampleRate
                                }
                            }
                        }
                    }

                    val outIdx = codec.dequeueOutputBuffer(info, 10_000)
                    when {
                        outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                            trackIndex = muxer.addTrack(codec.outputFormat)
                            muxer.start()
                            muxerStarted = true
                        }
                        outIdx >= 0 -> {
                            val encoded = codec.getOutputBuffer(outIdx)
                            if (encoded != null && info.size > 0 && muxerStarted && (info.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) == 0) {
                                encoded.position(info.offset)
                                encoded.limit(info.offset + info.size)
                                muxer.writeSampleData(trackIndex, encoded, info)
                            }
                            codec.releaseOutputBuffer(outIdx, false)
                            if ((info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                                outputEos = true
                            }
                        }
                    }
                }
            } finally {
                codec.stop()
                codec.release()
                if (muxerStarted) muxer.stop()
                muxer.release()
            }
        }
        outFile
    }

    /**
     * Zero-permission export to public Music/RealDJX directory using MediaStore (Android 10+).
     */
    suspend fun saveToDeviceMusic(sourceFile: File, mimeType: String): Uri? = withContext(Dispatchers.IO) {
        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, sourceFile.name)
            put(MediaStore.MediaColumns.MIME_TYPE, mimeType)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(MediaStore.MediaColumns.RELATIVE_PATH, "${Environment.DIRECTORY_MUSIC}/RealDJX")
                put(MediaStore.MediaColumns.IS_PENDING, 1)
            }
        }
        val resolver = context.contentResolver
        val uri = resolver.insert(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, values) ?: return@withContext null
        try {
            resolver.openOutputStream(uri)?.use { out ->
                FileInputStream(sourceFile).use { input ->
                    input.copyTo(out)
                }
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                values.clear()
                values.put(MediaStore.MediaColumns.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
            }
            uri
        } catch (_: Exception) {
            resolver.delete(uri, null, null)
            null
        }
    }
}
