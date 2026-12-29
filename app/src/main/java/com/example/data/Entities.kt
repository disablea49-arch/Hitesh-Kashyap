package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "tracks")
data class TrackEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String,
    val artist: String,
    val uriString: String,
    val format: String, // "MP3", "WAV", "AAC", "SYNTH"
    val bpm: Float,
    val durationMs: Long,
    val isBuiltIn: Boolean = false,
    val playCount: Int = 0,
    val lastPlayedAt: Long = 0L,
    val addedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "recordings")
data class RecordingEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String,
    val filePath: String,
    val format: String = "WAV",
    val durationMs: Long,
    val sizeBytes: Long,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "beat_patterns")
data class BeatPatternEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val bpm: Int,
    val serializedGrid: String,
    val updatedAt: Long = System.currentTimeMillis()
)
