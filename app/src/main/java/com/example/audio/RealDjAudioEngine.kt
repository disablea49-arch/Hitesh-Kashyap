package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.net.Uri
import android.os.Build
import android.os.Process
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

data class EngineTelemetry(
    val deckA: DeckUiState = DeckUiState(DeckId.A),
    val deckB: DeckUiState = DeckUiState(DeckId.B),
    val crossfader: Float = 0.5f,
    val masterFx: MasterFxState = MasterFxState(),
    val masterPeakL: Float = 0f,
    val masterPeakR: Float = 0f,
    val isRecording: Boolean = false,
    val recordingElapsedMs: Long = 0L,
    val isSequencerPlaying: Boolean = false,
    val sequencerBpm: Int = 128,
    val sequencerSwing: Float = 0.08f,
    val sequencerStep: Int = -1,
    val sequencerPattern: List<List<Boolean>> = emptyList(),
    val beatPeak: Float = 0f
)

/**
 * Central real-time low-latency stereo DJ audio engine.
 * Combines Deck A, Deck B, Equal-Power Crossfader, Live Beat Maker, Per-Deck & Master DSP FX,
 * Live Peak Metering, and Lossless WAV Mix Recording on a dedicated audio-priority thread.
 */
class RealDjAudioEngine(private val context: Context) {
    private val sampleRate = SynthGenerator.SAMPLE_RATE
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    val deckA = DeckAudioChannel(DeckId.A, sampleRate)
    val deckB = DeckAudioChannel(DeckId.B, sampleRate)
    val beatEngine = BeatEngine(sampleRate)
    val recorder = MixRecorder(context, sampleRate)
    private val masterDsp = ChannelDspChain(sampleRate)

    @Volatile var crossfader: Float = 0.5f // 0 = A, 1 = B
    @Volatile var crossfaderCurve: CrossfaderCurve = CrossfaderCurve.SMOOTH
    @Volatile var masterFx: MasterFxState = MasterFxState()
    @Volatile var scratchSensitivity: Float = 1.0f
    @Volatile var autoSyncOnLoad: Boolean = false

    @Volatile private var masterPeakL: Float = 0f
    @Volatile private var masterPeakR: Float = 0f
    @Volatile private var running: Boolean = false
    @Volatile private var currentBufferFrames: Int = 512

    private var audioTrack: AudioTrack? = null
    private var renderThread: Thread? = null

    private val builtInCache = mutableMapOf<String, Pair<FloatArray, FloatArray>>()

    private val _telemetry = MutableStateFlow(
        EngineTelemetry(
            sequencerPattern = beatEngine.getPatternCopy(),
            sequencerBpm = beatEngine.bpm.toInt()
        )
    )
    val telemetry: StateFlow<EngineTelemetry> = _telemetry.asStateFlow()

    val isAnyAudioActive: Boolean
        get() = deckA.isPlaying || deckB.isPlaying || beatEngine.isSequencerPlaying || recorder.isRecording

    init {
        startTelemetryTicker()
        preloadBuiltInDecks()
    }

    private fun preloadBuiltInDecks() {
        scope.launch {
            val specA = SynthGenerator.builtInTracks[0]
            val specB = SynthGenerator.builtInTracks[1]
            val dataA = getOrGenerateBuiltIn(specA)
            val dataB = getOrGenerateBuiltIn(specB)
            if (!deckA.getUiState().isLoaded) {
                deckA.loadPcm(specA.title, specA.artist, 1L, specA.bpm, dataA.first, dataA.second, autoPlay = false)
            }
            if (!deckB.getUiState().isLoaded) {
                deckB.loadPcm(specB.title, specB.artist, 2L, specB.bpm, dataB.first, dataB.second, autoPlay = false)
            }
            pushTelemetry()
        }
    }

    private fun getOrGenerateBuiltIn(spec: SynthGenerator.BuiltInTrackSpec): Pair<FloatArray, FloatArray> {
        synchronized(builtInCache) {
            return builtInCache.getOrPut(spec.key) { SynthGenerator.generateTrack(spec) }
        }
    }

    @Synchronized
    fun ensureStarted(latencyMode: LatencyMode = LatencyMode.BALANCED) {
        if (running && currentBufferFrames == latencyMode.framesPerBuffer) return
        if (running) stopEngine()

        currentBufferFrames = latencyMode.framesPerBuffer
        val minBufBytes = AudioTrack.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_OUT_STEREO,
            AudioFormat.ENCODING_PCM_16BIT
        ).coerceAtLeast(currentBufferFrames * 4)

        val bufBytes = maxOf(minBufBytes, currentBufferFrames * 4 * 2)

        val builder = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build()
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setSampleRate(sampleRate)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_STEREO)
                    .build()
            )
            .setBufferSizeInBytes(bufBytes)
            .setTransferMode(AudioTrack.MODE_STREAM)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            builder.setPerformanceMode(AudioTrack.PERFORMANCE_MODE_LOW_LATENCY)
        }

        val track = builder.build()
        audioTrack = track
        running = true
        track.play()

        renderThread = Thread({
            Process.setThreadPriority(Process.THREAD_PRIORITY_AUDIO)
            val frames = currentBufferFrames
            val bufA = FloatArray(frames * 2)
            val bufB = FloatArray(frames * 2)
            val mixBuf = FloatArray(frames * 2)
            val pcm16 = ShortArray(frames * 2)

            while (running) {
                deckA.renderBlock(bufA, frames)
                deckB.renderBlock(bufB, frames)

                val (gainA, gainB) = computeCrossfaderGains(crossfader, crossfaderCurve)
                for (i in 0 until frames * 2) {
                    mixBuf[i] = bufA[i] * gainA + bufB[i] * gainB
                }

                // Mix live Beat Maker drums / SFX directly onto master bus
                beatEngine.renderInto(mixBuf, frames)

                // Master DSP FX chain + limiter
                val refBpm = if (deckA.isPlaying) deckA.baseBpm else if (deckB.isPlaying) deckB.baseBpm else beatEngine.bpm
                masterDsp.processMasterFx(mixBuf, frames, masterFx, refBpm)

                // Peak meters & 16-bit conversion
                var pL = 0f
                var pR = 0f
                for (i in 0 until frames) {
                    val l = mixBuf[i * 2].coerceIn(-1f, 1f)
                    val r = mixBuf[i * 2 + 1].coerceIn(-1f, 1f)
                    val al = abs(l)
                    val ar = abs(r)
                    if (al > pL) pL = al
                    if (ar > pR) pR = ar
                    pcm16[i * 2] = (l * 32767f).toInt().toShort()
                    pcm16[i * 2 + 1] = (r * 32767f).toInt().toShort()
                }
                masterPeakL = maxOf(pL, masterPeakL * 0.85f)
                masterPeakR = maxOf(pR, masterPeakR * 0.85f)

                if (recorder.isRecording) {
                    recorder.writeMasterBlock(mixBuf, frames)
                }

                try {
                    track.write(pcm16, 0, pcm16.size, AudioTrack.WRITE_BLOCKING)
                } catch (_: Exception) {
                    break
                }
            }
        }, "RealDjAudioRenderThread").apply {
            isDaemon = true
            start()
        }
    }

    private fun computeCrossfaderGains(pos: Float, curve: CrossfaderCurve): Pair<Float, Float> {
        val x = pos.coerceIn(0f, 1f)
        return when (curve) {
            CrossfaderCurve.LINEAR -> (1f - x) to x
            CrossfaderCurve.SMOOTH -> cos(x * PI * 0.5).toFloat() to sin(x * PI * 0.5).toFloat()
            CrossfaderCurve.SHARP_CUT -> {
                val gA = if (x > 0.88f) ((1f - x) / 0.12f).coerceIn(0f, 1f) else 1f
                val gB = if (x < 0.12f) (x / 0.12f).coerceIn(0f, 1f) else 1f
                gA to gB
            }
        }
    }

    fun getDeck(id: DeckId): DeckAudioChannel = if (id == DeckId.A) deckA else deckB

    fun loadBuiltInTrack(
        deckId: DeckId,
        uriString: String,
        title: String,
        artist: String,
        trackId: Long,
        bpm: Float
    ) {
        val deck = getDeck(deckId)
        deck.isLoading = true
        pushTelemetry()
        scope.launch {
            val spec = SynthGenerator.builtInTracks.firstOrNull { it.key == uriString }
                ?: SynthGenerator.builtInTracks[0]
            val (pcm, peaks) = getOrGenerateBuiltIn(spec)
            deck.loadPcm(title, artist, trackId, bpm, pcm, peaks, autoPlay = false)
            if (autoSyncOnLoad) {
                syncDeck(deckId)
            }
            pushTelemetry()
        }
    }

    suspend fun loadLocalUri(
        deckId: DeckId,
        uri: Uri,
        title: String,
        artist: String,
        trackId: Long,
        knownBpm: Float? = null
    ): Result<DecodedAudio> {
        val deck = getDeck(deckId)
        deck.isLoading = true
        pushTelemetry()
        return try {
            val decoded = AudioDecoder.decodeUri(context, uri)
            val useBpm = knownBpm?.takeIf { it in 60f..200f } ?: decoded.estimatedBpm
            deck.loadPcm(title, artist, trackId, useBpm, decoded.pcmStereo, decoded.waveform, autoPlay = false)
            if (autoSyncOnLoad) syncDeck(deckId)
            pushTelemetry()
            Result.success(decoded)
        } catch (e: Exception) {
            deck.isLoading = false
            pushTelemetry()
            Result.failure(e)
        }
    }

    fun syncDeck(targetId: DeckId) {
        val target = getDeck(targetId)
        val master = getDeck(if (targetId == DeckId.A) DeckId.B else DeckId.A)
        val targetBpm = target.baseBpm.coerceAtLeast(60f)
        val masterEffBpm = master.baseBpm * (1f + master.pitchPercent / 100f)
        val newPitch = ((masterEffBpm / targetBpm) - 1f) * 100f
        target.pitchPercent = newPitch.coerceIn(-45f, 45f)
        target.isSynced = true
        pushTelemetry()
    }

    fun updateDeckFx(deckId: DeckId, transform: (DeckFxState) -> DeckFxState) {
        val deck = getDeck(deckId)
        deck.fx = transform(deck.fx)
        pushTelemetry()
    }

    fun updateMasterFx(transform: (MasterFxState) -> MasterFxState) {
        masterFx = transform(masterFx)
        pushTelemetry()
    }

    fun triggerPad(padIndex: Int) {
        ensureStarted()
        beatEngine.triggerPad(padIndex)
    }

    fun toggleSequencer() {
        ensureStarted()
        beatEngine.toggleSequencer()
        pushTelemetry()
    }

    fun toggleSequencerStep(row: Int, step: Int) {
        beatEngine.toggleStep(row, step)
        pushTelemetry()
    }

    fun applyBeatPreset(preset: BeatSequencerPreset) {
        beatEngine.loadPattern(preset.grid, preset.bpm)
        pushTelemetry()
    }

    fun clearSequencer() {
        beatEngine.clearPattern()
        pushTelemetry()
    }

    fun pauseAll() {
        deckA.pause()
        deckB.pause()
        beatEngine.stopSequencer()
        pushTelemetry()
    }

    @Synchronized
    fun stopEngine() {
        running = false
        try {
            renderThread?.join(500)
        } catch (_: Exception) {
        }
        renderThread = null
        try {
            audioTrack?.pause()
            audioTrack?.flush()
            audioTrack?.release()
        } catch (_: Exception) {
        }
        audioTrack = null
    }

    private fun startTelemetryTicker() {
        scope.launch {
            while (isActive) {
                pushTelemetry()
                delay(40L) // ~25 Hz smooth UI metering & vinyl spin updates
            }
        }
    }

    private fun pushTelemetry() {
        _telemetry.value = EngineTelemetry(
            deckA = deckA.getUiState(),
            deckB = deckB.getUiState(),
            crossfader = crossfader,
            masterFx = masterFx,
            masterPeakL = masterPeakL,
            masterPeakR = masterPeakR,
            isRecording = recorder.isRecording,
            recordingElapsedMs = if (recorder.isRecording) recorder.getElapsedDurationMs() else 0L,
            isSequencerPlaying = beatEngine.isSequencerPlaying,
            sequencerBpm = beatEngine.bpm.toInt(),
            sequencerSwing = beatEngine.swing,
            sequencerStep = beatEngine.currentStep,
            sequencerPattern = beatEngine.getPatternCopy(),
            beatPeak = beatEngine.peakLevel
        )
    }
}
