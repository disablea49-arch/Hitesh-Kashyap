package com.example.ui

import android.app.Application
import android.content.Intent
import android.media.MediaPlayer
import android.net.Uri
import androidx.core.content.FileProvider
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.RealDjApplication
import com.example.audio.BeatSequencerPreset
import com.example.audio.CrossfaderCurve
import com.example.audio.DeckFxState
import com.example.audio.DeckId
import com.example.audio.DjAudioService
import com.example.audio.EngineTelemetry
import com.example.audio.LatencyMode
import com.example.audio.MasterFxState
import com.example.data.BeatPatternEntity
import com.example.data.DjSettings
import com.example.data.RecordingEntity
import com.example.data.TrackEntity
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.File

data class RecordingPlaybackState(
    val playingId: Long? = null,
    val isPlaying: Boolean = false,
    val positionMs: Int = 0,
    val durationMs: Int = 1
)

class DjViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as RealDjApplication
    val audioEngine = app.audioEngine
    private val repository = app.repository
    private val settingsRepo = app.settingsRepository

    val telemetry: StateFlow<EngineTelemetry> = audioEngine.telemetry

    val settings: StateFlow<DjSettings> = settingsRepo.settingsFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = DjSettings()
    )

    val tracks: StateFlow<List<TrackEntity>> = repository.allTracks.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val recentTracks: StateFlow<List<TrackEntity>> = repository.recentTracks.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val recordings: StateFlow<List<RecordingEntity>> = repository.allRecordings.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val savedPatterns: StateFlow<List<BeatPatternEntity>> = repository.allPatterns.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    private val _playbackState = MutableStateFlow(RecordingPlaybackState())
    val playbackState: StateFlow<RecordingPlaybackState> = _playbackState.asStateFlow()

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    private val _isExporting = MutableStateFlow(false)
    val isExporting: StateFlow<Boolean> = _isExporting.asStateFlow()

    private val _isAutoMixing = MutableStateFlow(false)
    val isAutoMixing: StateFlow<Boolean> = _isAutoMixing.asStateFlow()

    private var mediaPlayer: MediaPlayer? = null
    private var autoMixJob: Job? = null

    init {
        viewModelScope.launch {
            repository.ensureBuiltInTracksSeeded()
        }
        viewModelScope.launch {
            settings.collect { s ->
                audioEngine.crossfaderCurve = s.crossfaderCurve
                audioEngine.scratchSensitivity = s.scratchSensitivity
                audioEngine.autoSyncOnLoad = s.autoSyncOnLoad
                audioEngine.updateMasterFx { it.copy(limiterEnabled = s.limiterEnabled) }
            }
        }
        viewModelScope.launch {
            while (isActive) {
                val mp = mediaPlayer
                if (mp != null && _playbackState.value.isPlaying) {
                    try {
                        _playbackState.value = _playbackState.value.copy(
                            positionMs = mp.currentPosition,
                            durationMs = mp.duration.coerceAtLeast(1)
                        )
                    } catch (_: Exception) {
                    }
                }
                delay(150L)
            }
        }
    }

    private fun ensureAudioRunning() {
        audioEngine.ensureStarted(settings.value.latencyMode)
        if (settings.value.backgroundPlayback) {
            DjAudioService.startIfEnabled(app)
        }
    }

    // ---- Deck Transport & Controls ----

    fun togglePlayPause(deckId: DeckId) {
        ensureAudioRunning()
        audioEngine.getDeck(deckId).togglePlayPause()
    }

    fun stopDeck(deckId: DeckId) {
        audioEngine.getDeck(deckId).stop()
    }

    fun cueDeck(deckId: DeckId) {
        ensureAudioRunning()
        val deck = audioEngine.getDeck(deckId)
        if (deck.isPlaying) {
            deck.jumpToCue()
        } else {
            deck.setCueHere()
            _messages.tryEmit("Cue point set on Deck ${deckId.name}")
        }
    }

    fun setCuePoint(deckId: DeckId) {
        audioEngine.getDeck(deckId).setCueHere()
        _messages.tryEmit("Cue saved on Deck ${deckId.name}")
    }

    fun toggleLoop(deckId: DeckId, beats: Float? = null) {
        val deck = audioEngine.getDeck(deckId)
        deck.toggleLoop(beats ?: deck.loopBeats)
    }

    fun setLoopBeats(deckId: DeckId, beats: Float) {
        audioEngine.getDeck(deckId).setLoopLength(beats)
    }

    fun seekDeck(deckId: DeckId, fraction: Float) {
        audioEngine.getDeck(deckId).seekFraction(fraction)
    }

    fun setPitch(deckId: DeckId, pitchPercent: Float) {
        val deck = audioEngine.getDeck(deckId)
        deck.pitchPercent = pitchPercent.coerceIn(-45f, 45f)
        deck.isSynced = false
    }

    fun setDeckVolume(deckId: DeckId, vol: Float) {
        audioEngine.getDeck(deckId).volume = vol.coerceIn(0f, 1f)
    }

    fun syncDeck(deckId: DeckId) {
        ensureAudioRunning()
        audioEngine.syncDeck(deckId)
        _messages.tryEmit("Deck ${deckId.name} synced to master BPM")
    }

    fun beginScratch(deckId: DeckId) {
        ensureAudioRunning()
        audioEngine.getDeck(deckId).beginScratch()
    }

    fun scratchDelta(deckId: DeckId, angleDeltaDeg: Float) {
        audioEngine.getDeck(deckId).applyScratchDelta(angleDeltaDeg, settings.value.scratchSensitivity)
    }

    fun endScratch(deckId: DeckId) {
        audioEngine.getDeck(deckId).endScratch()
    }

    fun setCrossfader(value: Float) {
        autoMixJob?.cancel()
        _isAutoMixing.value = false
        audioEngine.crossfader = value.coerceIn(0f, 1f)
    }

    fun triggerHotCue(deckId: DeckId, slot: Int) {
        ensureAudioRunning()
        val deck = audioEngine.getDeck(deckId)
        val wasSet = deck.triggerHotCue(slot)
        if (wasSet) {
            _messages.tryEmit("Deck ${deckId.name} Hot Cue ${slot + 1} set")
        }
    }

    fun clearHotCue(deckId: DeckId, slot: Int) {
        audioEngine.getDeck(deckId).clearHotCue(slot)
        _messages.tryEmit("Deck ${deckId.name} Hot Cue ${slot + 1} cleared")
    }

    fun startAutoMix() {
        ensureAudioRunning()
        if (_isAutoMixing.value) {
            autoMixJob?.cancel()
            _isAutoMixing.value = false
            _messages.tryEmit("Auto-Mix cancelled")
            return
        }
        val startX = audioEngine.crossfader
        val targetX = if (startX < 0.5f) 1f else 0f
        val targetDeckId = if (targetX == 1f) DeckId.B else DeckId.A
        val targetDeck = audioEngine.getDeck(targetDeckId)
        if (targetDeck.getUiState().isLoaded && !targetDeck.isPlaying) {
            audioEngine.syncDeck(targetDeckId)
            targetDeck.play()
        }
        _isAutoMixing.value = true
        _messages.tryEmit("Auto-Mixing to Deck ${targetDeckId.name}...")
        autoMixJob = viewModelScope.launch {
            val steps = 80
            val durationMs = 4000L
            for (i in 1..steps) {
                val frac = i.toFloat() / steps
                audioEngine.crossfader = startX + (targetX - startX) * frac
                delay(durationMs / steps)
            }
            _isAutoMixing.value = false
        }
    }

    // ---- DSP Effects ----

    fun updateDeckFx(deckId: DeckId, transform: (DeckFxState) -> DeckFxState) {
        audioEngine.updateDeckFx(deckId, transform)
    }

    fun resetDeckFx(deckId: DeckId) {
        audioEngine.updateDeckFx(deckId) { DeckFxState() }
        _messages.tryEmit("Deck ${deckId.name} EQ & FX reset")
    }

    fun updateMasterFx(transform: (MasterFxState) -> MasterFxState) {
        audioEngine.updateMasterFx(transform)
    }

    fun resetMasterFx() {
        audioEngine.updateMasterFx {
            MasterFxState(masterVolume = it.masterVolume, limiterEnabled = settings.value.limiterEnabled)
        }
        _messages.tryEmit("Master FX reset")
    }

    // ---- Library & Track Loading ----

    fun importAudioFile(uri: Uri) {
        viewModelScope.launch {
            try {
                try {
                    app.contentResolver.takePersistableUriPermission(
                        uri,
                        Intent.FLAG_GRANT_READ_URI_PERMISSION
                    )
                } catch (_: Exception) {
                }
                val track = repository.importLocalAudioUri(uri)
                _messages.tryEmit("Imported: ${track.title} (${track.format})")
            } catch (e: Exception) {
                _messages.tryEmit("Could not import audio: ${e.message ?: "unsupported format"}")
            }
        }
    }

    fun loadTrackToDeck(track: TrackEntity, deckId: DeckId) {
        ensureAudioRunning()
        viewModelScope.launch {
            repository.markTrackPlayed(track.id)
            if (track.isBuiltIn) {
                audioEngine.loadBuiltInTrack(
                    deckId = deckId,
                    uriString = track.uriString,
                    title = track.title,
                    artist = track.artist,
                    trackId = track.id,
                    bpm = track.bpm
                )
                _messages.tryEmit("Loaded '${track.title}' to Deck ${deckId.name}")
            } else {
                _messages.tryEmit("Decoding '${track.title}'...")
                val result = audioEngine.loadLocalUri(
                    deckId = deckId,
                    uri = Uri.parse(track.uriString),
                    title = track.title,
                    artist = track.artist,
                    trackId = track.id,
                    knownBpm = if (track.bpm in 60f..200f && track.durationMs > 0L) track.bpm else null
                )
                result.onSuccess { decoded ->
                    repository.updateTrackAnalysis(track.id, decoded.estimatedBpm, decoded.durationMs)
                    _messages.tryEmit("Ready on Deck ${deckId.name} • ${decoded.estimatedBpm.toInt()} BPM")
                }.onFailure { err ->
                    _messages.tryEmit("Decode error: ${err.message ?: "file unavailable"}")
                }
            }
        }
    }

    fun deleteTrack(track: TrackEntity) {
        if (track.isBuiltIn) {
            _messages.tryEmit("Built-in studio tracks cannot be deleted")
            return
        }
        viewModelScope.launch {
            repository.deleteTrack(track)
            _messages.tryEmit("Removed '${track.title}'")
        }
    }

    // ---- Beat Maker ----

    fun triggerPad(padIndex: Int) {
        ensureAudioRunning()
        audioEngine.triggerPad(padIndex)
    }

    fun toggleSequencer() {
        ensureAudioRunning()
        audioEngine.toggleSequencer()
    }

    fun toggleSequencerStep(row: Int, step: Int) {
        audioEngine.toggleSequencerStep(row, step)
    }

    fun setSequencerBpm(bpm: Int) {
        audioEngine.beatEngine.bpm = bpm.toFloat().coerceIn(60f, 180f)
    }

    fun setSequencerSwing(swing: Float) {
        audioEngine.beatEngine.swing = swing.coerceIn(0f, 0.35f)
    }

    fun setBeatVolume(vol: Float) {
        audioEngine.beatEngine.volume = vol.coerceIn(0f, 1f)
    }

    fun applyBeatPreset(preset: BeatSequencerPreset) {
        audioEngine.applyBeatPreset(preset)
        _messages.tryEmit("Loaded preset: ${preset.name}")
    }

    fun clearSequencer() {
        audioEngine.clearSequencer()
    }

    fun saveCurrentPattern(name: String) {
        viewModelScope.launch {
            val serialized = audioEngine.beatEngine.serializePattern()
            val bpm = audioEngine.beatEngine.bpm.toInt()
            repository.saveBeatPattern(name, bpm, serialized)
            _messages.tryEmit("Saved pattern '$name'")
        }
    }

    fun loadSavedPattern(pattern: BeatPatternEntity) {
        audioEngine.beatEngine.loadSerializedPattern(pattern.serializedGrid, pattern.bpm)
        _messages.tryEmit("Loaded '${pattern.name}' (${pattern.bpm} BPM)")
    }

    fun deleteSavedPattern(pattern: BeatPatternEntity) {
        viewModelScope.launch {
            repository.deleteBeatPattern(pattern)
        }
    }

    // ---- Recording Studio ----

    fun toggleRecording(customTitle: String? = null) {
        ensureAudioRunning()
        if (audioEngine.recorder.isRecording) {
            val saved = audioEngine.recorder.stopRecording()
            if (saved != null) {
                viewModelScope.launch {
                    repository.saveRecording(
                        RecordingEntity(
                            title = saved.title,
                            filePath = saved.filePath,
                            format = "WAV",
                            durationMs = saved.durationMs,
                            sizeBytes = saved.sizeBytes
                        )
                    )
                    _messages.tryEmit("Saved mix: ${saved.title}.wav")
                }
            }
        } else {
            val ok = audioEngine.recorder.startRecording(customTitle)
            if (ok) {
                _messages.tryEmit("Recording live master bus...")
            }
        }
    }

    fun playOrPauseRecording(recording: RecordingEntity) {
        val current = _playbackState.value
        if (current.playingId == recording.id) {
            val mp = mediaPlayer ?: return
            if (mp.isPlaying) {
                mp.pause()
                _playbackState.value = current.copy(isPlaying = false)
            } else {
                audioEngine.pauseAll()
                mp.start()
                _playbackState.value = current.copy(isPlaying = true)
            }
            return
        }

        stopRecordingPlayback()
        val file = File(recording.filePath)
        if (!file.exists()) {
            _messages.tryEmit("Recording file missing")
            return
        }

        audioEngine.pauseAll()
        try {
            val mp = MediaPlayer().apply {
                setDataSource(file.absolutePath)
                prepare()
                setOnCompletionListener {
                    _playbackState.value = RecordingPlaybackState()
                }
                start()
            }
            mediaPlayer = mp
            _playbackState.value = RecordingPlaybackState(
                playingId = recording.id,
                isPlaying = true,
                positionMs = 0,
                durationMs = mp.duration.coerceAtLeast(1)
            )
        } catch (e: Exception) {
            _messages.tryEmit("Playback failed: ${e.message}")
        }
    }

    fun seekRecording(positionMs: Int) {
        mediaPlayer?.seekTo(positionMs)
        _playbackState.value = _playbackState.value.copy(positionMs = positionMs)
    }

    fun stopRecordingPlayback() {
        try {
            mediaPlayer?.stop()
            mediaPlayer?.release()
        } catch (_: Exception) {
        }
        mediaPlayer = null
        _playbackState.value = RecordingPlaybackState()
    }

    fun deleteRecording(recording: RecordingEntity) {
        if (_playbackState.value.playingId == recording.id) {
            stopRecordingPlayback()
        }
        viewModelScope.launch {
            repository.deleteRecording(recording)
            _messages.tryEmit("Deleted '${recording.title}'")
        }
    }

    fun exportRecording(recording: RecordingEntity, asAac: Boolean, saveToMusic: Boolean) {
        val wavFile = File(recording.filePath)
        if (!wavFile.exists()) {
            _messages.tryEmit("File not found")
            return
        }
        viewModelScope.launch {
            _isExporting.value = true
            try {
                val targetFile = if (asAac) {
                    _messages.tryEmit("Encoding AAC (.m4a)...")
                    audioEngine.recorder.exportToAac(wavFile)
                } else {
                    wavFile
                }
                val mime = if (asAac) "audio/mp4" else "audio/wav"

                if (saveToMusic) {
                    val uri = audioEngine.recorder.saveToDeviceMusic(targetFile, mime)
                    if (uri != null) {
                        _messages.tryEmit("Saved to Music/RealDJX/${targetFile.name}")
                    } else {
                        _messages.tryEmit("Export failed")
                    }
                } else {
                    val shareUri = FileProvider.getUriForFile(
                        app,
                        "${app.packageName}.fileprovider",
                        targetFile
                    )
                    val intent = Intent(Intent.ACTION_SEND).apply {
                        type = mime
                        putExtra(Intent.EXTRA_STREAM, shareUri)
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    app.startActivity(Intent.createChooser(intent, "Share ${targetFile.name}").apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    })
                }
            } catch (e: Exception) {
                _messages.tryEmit("Export error: ${e.message ?: "encoding failed"}")
            } finally {
                _isExporting.value = false
            }
        }
    }

    // ---- Settings ----

    fun setLatencyMode(mode: LatencyMode) {
        viewModelScope.launch {
            settingsRepo.setLatencyMode(mode)
            audioEngine.ensureStarted(mode)
            _messages.tryEmit("Audio buffer: ${mode.label}")
        }
    }

    fun setCrossfaderCurve(curve: CrossfaderCurve) {
        viewModelScope.launch { settingsRepo.setCrossfaderCurve(curve) }
    }

    fun setScratchSensitivity(value: Float) {
        viewModelScope.launch { settingsRepo.setScratchSensitivity(value) }
    }

    fun setLimiterEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsRepo.setLimiterEnabled(enabled) }
    }

    fun setAutoSyncOnLoad(enabled: Boolean) {
        viewModelScope.launch { settingsRepo.setAutoSyncOnLoad(enabled) }
    }

    fun setBackgroundPlayback(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepo.setBackgroundPlayback(enabled)
            if (!enabled) DjAudioService.stop(app)
        }
    }

    fun setNeonGlowEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsRepo.setNeonGlowEnabled(enabled) }
    }

    fun setHapticFeedbackEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsRepo.setHapticFeedbackEnabled(enabled) }
    }

    override fun onCleared() {
        stopRecordingPlayback()
        super.onCleared()
    }
}
