package com.example.data

import android.content.Context
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.OpenableColumns
import com.example.audio.SynthGenerator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.io.File

class DjRepository(
    private val context: Context,
    private val db: DjDatabase
) {
    private val trackDao = db.trackDao()
    private val recordingDao = db.recordingDao()
    private val beatPatternDao = db.beatPatternDao()

    val allTracks: Flow<List<TrackEntity>> = trackDao.getAllTracks()
    val recentTracks: Flow<List<TrackEntity>> = trackDao.getRecentTracks()
    val allRecordings: Flow<List<RecordingEntity>> = recordingDao.getAllRecordings()
    val allPatterns: Flow<List<BeatPatternEntity>> = beatPatternDao.getAllPatterns()

    suspend fun ensureBuiltInTracksSeeded() = withContext(Dispatchers.IO) {
        val existingCount = trackDao.getTrackCount()
        if (existingCount < SynthGenerator.builtInTracks.size) {
            val now = System.currentTimeMillis()
            val seeds = SynthGenerator.builtInTracks.mapIndexed { idx, spec ->
                val durMs = ((spec.bars * 4 * (60.0 / spec.bpm)) * 1000.0).toLong()
                TrackEntity(
                    id = (idx + 1).toLong(),
                    title = spec.title,
                    artist = spec.artist,
                    uriString = spec.key,
                    format = "SYNTH",
                    bpm = spec.bpm,
                    durationMs = durMs,
                    isBuiltIn = true,
                    lastPlayedAt = if (idx < 2) now - (idx * 60_000L) else 0L
                )
            }
            trackDao.insertAll(seeds)
        }
    }

    suspend fun importLocalAudioUri(uri: Uri): TrackEntity = withContext(Dispatchers.IO) {
        var displayName = "Imported Track"
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0) displayName = cursor.getString(idx) ?: displayName
            }
        }

        val mime = context.contentResolver.getType(uri) ?: ""
        val format = when {
            mime.contains("wav", ignoreCase = true) || displayName.endsWith(".wav", true) -> "WAV"
            mime.contains("aac", ignoreCase = true) || mime.contains("mp4", ignoreCase = true) ||
                displayName.endsWith(".aac", true) || displayName.endsWith(".m4a", true) -> "AAC"
            else -> "MP3"
        }

        var title = displayName.substringBeforeLast('.')
        var artist = "Local Library"
        var durationMs = 0L

        val retriever = MediaMetadataRetriever()
        try {
            retriever.setDataSource(context, uri)
            retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE)?.takeIf { it.isNotBlank() }?.let {
                title = it
            }
            retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST)?.takeIf { it.isNotBlank() }?.let {
                artist = it
            }
            retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull()?.let {
                durationMs = it
            }
        } catch (_: Exception) {
        } finally {
            try {
                retriever.release()
            } catch (_: Exception) {
            }
        }

        val entity = TrackEntity(
            title = title,
            artist = artist,
            uriString = uri.toString(),
            format = format,
            bpm = 128f,
            durationMs = durationMs,
            isBuiltIn = false
        )
        val id = trackDao.insertTrack(entity)
        entity.copy(id = id)
    }

    suspend fun markTrackPlayed(trackId: Long) = trackDao.markPlayed(trackId)

    suspend fun updateTrackAnalysis(trackId: Long, bpm: Float, durationMs: Long) =
        trackDao.updateAnalysis(trackId, bpm, durationMs)

    suspend fun deleteTrack(track: TrackEntity) = trackDao.deleteTrack(track)

    suspend fun saveRecording(recording: RecordingEntity): Long = recordingDao.insertRecording(recording)

    suspend fun deleteRecording(recording: RecordingEntity) {
        recordingDao.deleteRecording(recording)
        withContext(Dispatchers.IO) {
            val f = File(recording.filePath)
            if (f.exists()) f.delete()
        }
    }

    suspend fun saveBeatPattern(name: String, bpm: Int, serializedGrid: String): Long {
        return beatPatternDao.insertPattern(
            BeatPatternEntity(
                name = name.ifBlank { "Custom Beat" },
                bpm = bpm,
                serializedGrid = serializedGrid
            )
        )
    }

    suspend fun deleteBeatPattern(pattern: BeatPatternEntity) = beatPatternDao.deletePattern(pattern)
}
