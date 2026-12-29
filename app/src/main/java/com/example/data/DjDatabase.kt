package com.example.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

@Dao
interface TrackDao {
    @Query("SELECT * FROM tracks ORDER BY isBuiltIn DESC, addedAt DESC")
    fun getAllTracks(): Flow<List<TrackEntity>>

    @Query("SELECT * FROM tracks WHERE lastPlayedAt > 0 ORDER BY lastPlayedAt DESC LIMIT 12")
    fun getRecentTracks(): Flow<List<TrackEntity>>

    @Query("SELECT COUNT(*) FROM tracks")
    suspend fun getTrackCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTrack(track: TrackEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(tracks: List<TrackEntity>)

    @Query("UPDATE tracks SET lastPlayedAt = :now, playCount = playCount + 1 WHERE id = :trackId")
    suspend fun markPlayed(trackId: Long, now: Long = System.currentTimeMillis())

    @Query("UPDATE tracks SET bpm = :bpm, durationMs = :durationMs WHERE id = :trackId")
    suspend fun updateAnalysis(trackId: Long, bpm: Float, durationMs: Long)

    @Delete
    suspend fun deleteTrack(track: TrackEntity)
}

@Dao
interface RecordingDao {
    @Query("SELECT * FROM recordings ORDER BY createdAt DESC")
    fun getAllRecordings(): Flow<List<RecordingEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRecording(recording: RecordingEntity): Long

    @Delete
    suspend fun deleteRecording(recording: RecordingEntity)
}

@Dao
interface BeatPatternDao {
    @Query("SELECT * FROM beat_patterns ORDER BY updatedAt DESC")
    fun getAllPatterns(): Flow<List<BeatPatternEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPattern(pattern: BeatPatternEntity): Long

    @Delete
    suspend fun deletePattern(pattern: BeatPatternEntity)
}

@Database(
    entities = [TrackEntity::class, RecordingEntity::class, BeatPatternEntity::class],
    version = 1,
    exportSchema = false
)
abstract class DjDatabase : RoomDatabase() {
    abstract fun trackDao(): TrackDao
    abstract fun recordingDao(): RecordingDao
    abstract fun beatPatternDao(): BeatPatternDao

    companion object {
        @Volatile
        private var INSTANCE: DjDatabase? = null

        fun getInstance(context: Context): DjDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    DjDatabase::class.java,
                    "real_dj_x.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
