package com.example.audio

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.abs

/**
 * Low-latency 16-voice polyphonic drum sampler and sample-accurate 16-step beat sequencer.
 * Mixes directly into the RealDjAudioEngine master bus so beats can be layered live over decks
 * and captured inside MixRecorder!
 */
class BeatEngine(
    private val sampleRate: Int = SynthGenerator.SAMPLE_RATE
) {
    private class ActiveVoice(
        var sampleIndex: Int = -1,
        var posFrames: Int = 0,
        var gain: Float = 1f,
        @Volatile var active: Boolean = false
    )

    companion object {
        const val NUM_TRACKS = 6 // Sequencer rows map to pads 0..5 (Kick808, Punch, Snare, Clap, CHH, OHH)
        const val NUM_STEPS = 16
        private const val MAX_VOICES = 16

        val PRESETS: List<BeatSequencerPreset> = listOf(
            BeatSequencerPreset(
                name = "Cyber House",
                bpm = 128,
                grid = arrayOf(
                    boolStep(0, 4, 8, 12),        // Kick 808
                    boolStep(),                    // Punch Kick
                    boolStep(4, 12),               // Snare
                    boolStep(4, 12, 15),           // Clap
                    boolStep(2, 6, 10, 14),        // Closed HH
                    boolStep(6, 14)                // Open HH
                )
            ),
            BeatSequencerPreset(
                name = "Techno Drive",
                bpm = 136,
                grid = arrayOf(
                    boolStep(0, 4, 8, 12),
                    boolStep(14),
                    boolStep(4, 12),
                    boolStep(15),
                    boolStep(0, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12, 13, 14, 15),
                    boolStep(2, 6, 10, 14)
                )
            ),
            BeatSequencerPreset(
                name = "Trap Break",
                bpm = 140,
                grid = arrayOf(
                    boolStep(0, 7, 10),
                    boolStep(0, 10),
                    boolStep(4, 12),
                    boolStep(12),
                    boolStep(0, 2, 3, 4, 6, 8, 9, 10, 12, 14, 15),
                    boolStep(14)
                )
            ),
            BeatSequencerPreset(
                name = "Electro Funk",
                bpm = 122,
                grid = arrayOf(
                    boolStep(0, 6, 10),
                    boolStep(0),
                    boolStep(4, 12),
                    boolStep(4, 12),
                    boolStep(0, 2, 4, 6, 8, 10, 12, 14),
                    boolStep(6, 14)
                )
            )
        )

        private fun boolStep(vararg indices: Int): BooleanArray {
            val arr = BooleanArray(NUM_STEPS)
            indices.forEach { if (it in 0 until NUM_STEPS) arr[it] = true }
            return arr
        }
    }

    private val samples: Array<FloatArray> = SynthGenerator.generateDrumSamples()
    private val voices = Array(MAX_VOICES) { ActiveVoice() }
    private var voiceCursor = 0

    // Sequencer pattern grid
    private val pattern = Array(NUM_TRACKS) { r -> PRESETS[0].grid[r].copyOf() }

    @Volatile var isSequencerPlaying: Boolean = false
        private set
    @Volatile var bpm: Float = 128f
    @Volatile var swing: Float = 0.08f // 0..0.35
    @Volatile var volume: Float = 0.85f
    @Volatile var currentStep: Int = -1
        private set
    @Volatile var peakLevel: Float = 0f
        private set

    private var stepSampleCounter: Double = 0.0
    private var internalStep: Int = 0

    private val _lastTriggeredPad = MutableStateFlow<Pair<Int, Long>?>(null)
    val lastTriggeredPad: StateFlow<Pair<Int, Long>?> = _lastTriggeredPad.asStateFlow()

    fun triggerPad(padIndex: Int, gain: Float = 1f) {
        if (padIndex !in samples.indices) return
        val v = voices[voiceCursor]
        voiceCursor = (voiceCursor + 1) % MAX_VOICES
        v.sampleIndex = padIndex
        v.posFrames = 0
        v.gain = gain.coerceIn(0.1f, 1.4f)
        v.active = true
        _lastTriggeredPad.value = padIndex to System.nanoTime()
    }

    fun startSequencer() {
        internalStep = 0
        stepSampleCounter = 0.0
        currentStep = 0
        isSequencerPlaying = true
        triggerStepVoices(0)
    }

    fun stopSequencer() {
        isSequencerPlaying = false
        currentStep = -1
    }

    fun toggleSequencer() {
        if (isSequencerPlaying) stopSequencer() else startSequencer()
    }

    fun toggleStep(row: Int, step: Int) {
        if (row in 0 until NUM_TRACKS && step in 0 until NUM_STEPS) {
            pattern[row][step] = !pattern[row][step]
        }
    }

    fun getPatternCopy(): List<List<Boolean>> {
        return List(NUM_TRACKS) { r -> List(NUM_STEPS) { s -> pattern[r][s] } }
    }

    fun loadPattern(grid: Array<BooleanArray>, newBpm: Int? = null) {
        for (r in 0 until NUM_TRACKS) {
            for (s in 0 until NUM_STEPS) {
                pattern[r][s] = grid.getOrNull(r)?.getOrNull(s) ?: false
            }
        }
        if (newBpm != null) bpm = newBpm.toFloat().coerceIn(60f, 180f)
    }

    fun clearPattern() {
        for (r in 0 until NUM_TRACKS) {
            pattern[r].fill(false)
        }
    }

    private fun triggerStepVoices(step: Int) {
        for (r in 0 until NUM_TRACKS) {
            if (pattern[r][step]) {
                triggerPad(r, gain = if (step % 4 == 0) 0.98f else 0.78f)
            }
        }
    }

    fun renderInto(mixBuffer: FloatArray, frameCount: Int) {
        val vol = volume
        var localPeak = 0f

        for (i in 0 until frameCount) {
            if (isSequencerPlaying) {
                val baseStepFrames = (60.0 / bpm.coerceIn(60f, 180f)) * 0.25 * sampleRate
                val isOdd = internalStep % 2 == 1
                val stepLen = if (isOdd) baseStepFrames * (1.0 - swing * 0.5) else baseStepFrames * (1.0 + swing * 0.5)
                stepSampleCounter += 1.0
                if (stepSampleCounter >= stepLen) {
                    stepSampleCounter -= stepLen
                    internalStep = (internalStep + 1) % NUM_STEPS
                    currentStep = internalStep
                    triggerStepVoices(internalStep)
                }
            }

            var sumL = 0f
            var sumR = 0f
            for (v in voices) {
                if (!v.active) continue
                val smp = samples[v.sampleIndex]
                val totalF = smp.size / 2
                if (v.posFrames >= totalF) {
                    v.active = false
                    continue
                }
                sumL += smp[v.posFrames * 2] * v.gain
                sumR += smp[v.posFrames * 2 + 1] * v.gain
                v.posFrames++
            }

            val oL = sumL * vol
            val oR = sumR * vol
            mixBuffer[i * 2] += oL
            mixBuffer[i * 2 + 1] += oR
            val m = maxOf(abs(oL), abs(oR))
            if (m > localPeak) localPeak = m
        }
        peakLevel = maxOf(localPeak, peakLevel * 0.85f).coerceIn(0f, 1.2f)
    }

    fun serializePattern(): String {
        val sb = StringBuilder()
        for (r in 0 until NUM_TRACKS) {
            if (r > 0) sb.append("|")
            for (s in 0 until NUM_STEPS) {
                sb.append(if (pattern[r][s]) '1' else '0')
            }
        }
        return sb.toString()
    }

    fun loadSerializedPattern(serialized: String, savedBpm: Int) {
        val rows = serialized.split("|")
        for (r in 0 until NUM_TRACKS) {
            val rowStr = rows.getOrNull(r) ?: continue
            for (s in 0 until NUM_STEPS) {
                pattern[r][s] = rowStr.getOrNull(s) == '1'
            }
        }
        bpm = savedBpm.toFloat().coerceIn(60f, 180f)
    }
}
