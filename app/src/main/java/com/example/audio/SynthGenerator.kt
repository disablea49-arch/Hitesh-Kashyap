package com.example.audio

import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.tanh
import kotlin.random.Random

/**
 * Generates real studio-quality procedural EDM / Cyberpunk tracks and
 * 12 authentic synthesized electronic drum/SFX one-shots at 44.1 kHz stereo.
 * Gives users immediate, copyright-free playable audio right on first launch.
 */
object SynthGenerator {
    const val SAMPLE_RATE = 44100

    data class BuiltInTrackSpec(
        val key: String,
        val title: String,
        val artist: String,
        val bpm: Float,
        val bars: Int,
        val rootMidi: Int,
        val style: Int
    )

    val builtInTracks = listOf(
        BuiltInTrackSpec(
            key = "builtin://neon_overdrive",
            title = "Neon Overdrive",
            artist = "REAL DJ X Studio",
            bpm = 128f,
            bars = 16,
            rootMidi = 45, // A2
            style = 0
        ),
        BuiltInTrackSpec(
            key = "builtin://cyber_pulse",
            title = "Cyber Pulse",
            artist = "REAL DJ X Studio",
            bpm = 134f,
            bars = 16,
            rootMidi = 40, // E2
            style = 1
        ),
        BuiltInTrackSpec(
            key = "builtin://void_bassline",
            title = "Void Bassline",
            artist = "REAL DJ X Studio",
            bpm = 122f,
            bars = 16,
            rootMidi = 41, // F2
            style = 2
        ),
        BuiltInTrackSpec(
            key = "builtin://quantum_rave",
            title = "Quantum Rave",
            artist = "REAL DJ X Studio",
            bpm = 140f,
            bars = 16,
            rootMidi = 43, // G2
            style = 1
        ),
        BuiltInTrackSpec(
            key = "builtin://midnight_synth",
            title = "Midnight Synth",
            artist = "REAL DJ X Studio",
            bpm = 118f,
            bars = 16,
            rootMidi = 48, // C3
            style = 0
        )
    )

    private fun midiToFreq(midi: Float): Double = 440.0 * 2.0.pow((midi - 69.0) / 12.0)

    /**
     * Synthesizes a full stereo interleaved PCM float track seamlessly loopable at the exact BPM.
     */
    fun generateTrack(spec: BuiltInTrackSpec): Pair<FloatArray, FloatArray> {
        val beatDuration = 60.0 / spec.bpm
        val totalBeats = spec.bars * 4
        val totalFrames = (totalBeats * beatDuration * SAMPLE_RATE).toInt()
        val pcm = FloatArray(totalFrames * 2)
        val rng = Random(spec.style * 1337 + 42)

        val bassPattern = when (spec.style) {
            0 -> intArrayOf(0, -1, 0, 12, 0, -1, 3, -1, 5, -1, 5, 12, 7, -1, 3, 2)
            1 -> intArrayOf(0, 0, -1, 0, 7, -1, 0, -1, 3, 3, -1, 5, 7, -1, 10, 7)
            else -> intArrayOf(0, -1, -1, 0, -1, 3, -1, 5, -1, -1, 7, -1, 5, -1, 3, -1)
        }
        val leadChords = when (spec.style) {
            0 -> listOf(
                intArrayOf(0, 3, 7, 12),
                intArrayOf(5, 8, 12, 15),
                intArrayOf(3, 7, 10, 14),
                intArrayOf(7, 10, 14, 19)
            )
            1 -> listOf(
                intArrayOf(0, 7, 12, 15),
                intArrayOf(3, 7, 10, 15),
                intArrayOf(5, 8, 12, 17),
                intArrayOf(7, 10, 14, 17)
            )
            else -> listOf(
                intArrayOf(0, 3, 7, 10),
                intArrayOf(0, 5, 7, 12),
                intArrayOf(-2, 3, 5, 10),
                intArrayOf(-4, 0, 3, 7)
            )
        }

        val samplesPerStep = (beatDuration * 0.25 * SAMPLE_RATE).toInt()
        val totalSteps = spec.bars * 16

        for (step in 0 until totalSteps) {
            val startFrame = step * samplesPerStep
            val bar = step / 16
            val stepInBar = step % 16
            val isDrop = bar in 4..11
            val isBreakdown = bar in 12..13

            // Kick drum (4-on-the-floor or break)
            val hitKick = when (spec.style) {
                0 -> stepInBar % 4 == 0 && !isBreakdown
                1 -> (stepInBar % 4 == 0 || (stepInBar == 14 && bar % 2 == 1)) && !isBreakdown
                else -> (stepInBar == 0 || stepInBar == 6 || stepInBar == 10 || (isDrop && stepInBar == 4)) && !isBreakdown
            }
            if (hitKick) mixKick(pcm, startFrame, totalFrames, punchy = spec.style == 1, gain = if (isDrop) 0.72f else 0.58f)

            // Snare / Clap
            if ((stepInBar == 4 || stepInBar == 12) && !isBreakdown) {
                mixSnare(pcm, startFrame, totalFrames, rng, gain = if (isDrop) 0.42f else 0.3f)
            }
            if (isBreakdown && (stepInBar % 2 == 0) && bar == 13) {
                mixSnare(pcm, startFrame, totalFrames, rng, gain = 0.14f + (stepInBar / 16f) * 0.3f)
            }

            // Hi-Hats
            if (stepInBar % 2 == 1) {
                mixHat(pcm, startFrame, totalFrames, rng, open = (stepInBar == 2 || stepInBar == 10) && isDrop, gain = if (isDrop) 0.22f else 0.13f)
            } else if (isDrop && spec.style == 1) {
                mixHat(pcm, startFrame, totalFrames, rng, open = false, gain = 0.12f)
            }

            // Driving Cyberpunk Bassline
            val bassInterval = bassPattern[stepInBar]
            if (bassInterval >= 0 && !isBreakdown) {
                val freq = midiToFreq((spec.rootMidi + bassInterval - 12).toFloat())
                mixBassNote(pcm, startFrame, totalFrames, samplesPerStep * 1.15, freq, sidechain = stepInBar % 4 == 0, gain = if (isDrop) 0.36f else 0.24f)
            }

            // Neon Arp / Synth Chord Stabs
            val chord = leadChords[bar % leadChords.size]
            if (isDrop || isBreakdown) {
                val arpNote = chord[(stepInBar + bar) % chord.size]
                val freq = midiToFreq((spec.rootMidi + 24 + arpNote).toFloat())
                mixArpNote(pcm, startFrame, totalFrames, samplesPerStep * 0.9, freq, pan = if (stepInBar % 2 == 0) -0.35f else 0.35f, gain = if (isBreakdown) 0.18f else 0.14f)
            }
            if (stepInBar == 0 && (bar % 2 == 0)) {
                chord.forEachIndexed { idx, semi ->
                    val freq = midiToFreq((spec.rootMidi + 12 + semi).toFloat())
                    mixPadChord(pcm, startFrame, totalFrames, samplesPerStep * 16, freq, pan = (idx - 1.5f) * 0.3f, gain = 0.055f)
                }
            }
        }

        // Normalize gently with soft limiter
        for (i in pcm.indices) {
            pcm[i] = tanh(pcm[i] * 1.15).toFloat() * 0.92f
        }

        return pcm to computeWaveformPeaks(pcm, 160)
    }

    private fun mixKick(pcm: FloatArray, start: Int, totalFrames: Int, punchy: Boolean, gain: Float) {
        val len = (SAMPLE_RATE * 0.28).toInt()
        var phase = 0.0
        for (i in 0 until len) {
            val f = start + i
            if (f >= totalFrames) break
            val t = i.toDouble() / SAMPLE_RATE
            val freq = (if (punchy) 165.0 else 138.0) * exp(-t * 28.0) + 46.0
            phase += 2.0 * PI * freq / SAMPLE_RATE
            val env = exp(-t * (if (punchy) 11.0 else 8.5))
            val click = if (t < 0.008) sin(2.0 * PI * 1800.0 * t) * exp(-t * 400.0) * 0.25 else 0.0
            val s = (sin(phase) * env + click).toFloat() * gain
            pcm[f * 2] += s
            pcm[f * 2 + 1] += s
        }
    }

    private fun mixSnare(pcm: FloatArray, start: Int, totalFrames: Int, rng: Random, gain: Float) {
        val len = (SAMPLE_RATE * 0.18).toInt()
        var prev = 0f
        for (i in 0 until len) {
            val f = start + i
            if (f >= totalFrames) break
            val t = i.toDouble() / SAMPLE_RATE
            val noise = rng.nextFloat() * 2f - 1f
            val hp = noise - prev * 0.7f
            prev = noise
            val body = sin(2.0 * PI * (190.0 * exp(-t * 14.0) + 120.0) * t) * exp(-t * 25.0)
            val env = exp(-t * 19.0)
            val s = (hp * env * 0.8 + body * 0.45).toFloat() * gain
            pcm[f * 2] += s
            pcm[f * 2 + 1] += s * 0.96f
        }
    }

    private fun mixHat(pcm: FloatArray, start: Int, totalFrames: Int, rng: Random, open: Boolean, gain: Float) {
        val len = (SAMPLE_RATE * (if (open) 0.22 else 0.055)).toInt()
        var prev = 0f
        for (i in 0 until len) {
            val f = start + i
            if (f >= totalFrames) break
            val t = i.toDouble() / SAMPLE_RATE
            val noise = rng.nextFloat() * 2f - 1f
            val hp = noise - prev * 0.92f
            prev = noise
            val env = exp(-t * (if (open) 14.0 else 58.0))
            val s = hp * env.toFloat() * gain
            pcm[f * 2] += s * 0.92f
            pcm[f * 2 + 1] += s
        }
    }

    private fun mixBassNote(pcm: FloatArray, start: Int, totalFrames: Int, durationSamples: Double, freq: Double, sidechain: Boolean, gain: Float) {
        val len = durationSamples.toInt()
        var phase = 0.0
        for (i in 0 until len) {
            val f = start + i
            if (f >= totalFrames) break
            val t = i.toDouble() / SAMPLE_RATE
            phase += freq / SAMPLE_RATE
            val frac = phase - phase.toInt()
            val saw = (frac * 2.0 - 1.0)
            val sub = sin(2.0 * PI * phase)
            val env = exp(-t * 7.5) * if (sidechain) (1.0 - exp(-t * 45.0)) else 1.0
            val sample = ((saw * 0.48 + sub * 0.52) * env).toFloat() * gain
            pcm[f * 2] += sample
            pcm[f * 2 + 1] += sample
        }
    }

    private fun mixArpNote(pcm: FloatArray, start: Int, totalFrames: Int, durationSamples: Double, freq: Double, pan: Float, gain: Float) {
        val len = durationSamples.toInt()
        var phase = 0.0
        val lGain = (1f - pan).coerceIn(0f, 1.5f) * gain
        val rGain = (1f + pan).coerceIn(0f, 1.5f) * gain
        for (i in 0 until len) {
            val f = start + i
            if (f >= totalFrames) break
            val t = i.toDouble() / SAMPLE_RATE
            phase += freq / SAMPLE_RATE
            val frac = phase - phase.toInt()
            val wave = if (frac < 0.5) 0.7 else -0.7
            val env = exp(-t * 14.0) * (1.0 - exp(-t * 180.0))
            val s = (wave * 0.45 + sin(2.0 * PI * phase) * 0.55) * env
            pcm[f * 2] += (s * lGain).toFloat()
            pcm[f * 2 + 1] += (s * rGain).toFloat()
        }
    }

    private fun mixPadChord(pcm: FloatArray, start: Int, totalFrames: Int, durationSamples: Int, freq: Double, pan: Float, gain: Float) {
        val lGain = (1f - pan * 0.6f) * gain
        val rGain = (1f + pan * 0.6f) * gain
        for (i in 0 until durationSamples) {
            val f = start + i
            if (f >= totalFrames) break
            val norm = i.toDouble() / durationSamples
            val env = sin(norm * PI).coerceAtLeast(0.0)
            val s = (sin(2.0 * PI * freq * i / SAMPLE_RATE) * 0.6 +
                sin(2.0 * PI * freq * 1.003 * i / SAMPLE_RATE) * 0.4) * env
            pcm[f * 2] += (s * lGain).toFloat()
            pcm[f * 2 + 1] += (s * rGain).toFloat()
        }
    }

    /**
     * Generates all 12 authentic drum pad / SFX stereo PCM samples.
     */
    fun generateDrumSamples(): Array<FloatArray> {
        val rng = Random(999)
        return Array(12) { index ->
            when (index) {
                0 -> makeKick808()
                1 -> makePunchKick()
                2 -> makeSnare(rng)
                3 -> makeClap(rng)
                4 -> makeHat(rng, open = false)
                5 -> makeHat(rng, open = true)
                6 -> makeSubDrop()
                7 -> makeLaserZap()
                8 -> makeAirHorn()
                9 -> makeSynthStab()
                10 -> makeRiser(rng)
                else -> makeCrash(rng)
            }
        }
    }

    private fun makeKick808(): FloatArray {
        val frames = (SAMPLE_RATE * 0.55).toInt()
        val out = FloatArray(frames * 2)
        var phase = 0.0
        for (i in 0 until frames) {
            val t = i.toDouble() / SAMPLE_RATE
            val freq = 145.0 * exp(-t * 24.0) + 42.0
            phase += 2.0 * PI * freq / SAMPLE_RATE
            val s = tanh(sin(phase) * 1.35 * exp(-t * 5.2)).toFloat() * 0.9f
            out[i * 2] = s; out[i * 2 + 1] = s
        }
        return out
    }

    private fun makePunchKick(): FloatArray {
        val frames = (SAMPLE_RATE * 0.25).toInt()
        val out = FloatArray(frames * 2)
        var phase = 0.0
        for (i in 0 until frames) {
            val t = i.toDouble() / SAMPLE_RATE
            val freq = 220.0 * exp(-t * 38.0) + 52.0
            phase += 2.0 * PI * freq / SAMPLE_RATE
            val s = tanh(sin(phase) * 1.5 * exp(-t * 12.5)).toFloat() * 0.92f
            out[i * 2] = s; out[i * 2 + 1] = s
        }
        return out
    }

    private fun makeSnare(rng: Random): FloatArray {
        val frames = (SAMPLE_RATE * 0.24).toInt()
        val out = FloatArray(frames * 2)
        var prev = 0f
        for (i in 0 until frames) {
            val t = i.toDouble() / SAMPLE_RATE
            val n = rng.nextFloat() * 2f - 1f
            val hp = n - prev * 0.65f
            prev = n
            val body = sin(2.0 * PI * (210.0 * exp(-t * 18.0) + 125.0) * t) * exp(-t * 22.0)
            val s = (hp * exp(-t * 14.0) * 0.78 + body * 0.55).toFloat() * 0.85f
            out[i * 2] = s; out[i * 2 + 1] = s
        }
        return out
    }

    private fun makeClap(rng: Random): FloatArray {
        val frames = (SAMPLE_RATE * 0.28).toInt()
        val out = FloatArray(frames * 2)
        for (i in 0 until frames) {
            val t = i.toDouble() / SAMPLE_RATE
            val burst = if (t < 0.01 || (t in 0.016..0.025) || (t in 0.032..0.041)) 1.0 else exp(-(t - 0.04) * 19.0)
            val n = (rng.nextFloat() * 2f - 1f) * burst.toFloat() * 0.72f
            out[i * 2] = n; out[i * 2 + 1] = n * 0.95f
        }
        return out
    }

    private fun makeHat(rng: Random, open: Boolean): FloatArray {
        val frames = (SAMPLE_RATE * (if (open) 0.34 else 0.075)).toInt()
        val out = FloatArray(frames * 2)
        var prev = 0f
        for (i in 0 until frames) {
            val t = i.toDouble() / SAMPLE_RATE
            val n = rng.nextFloat() * 2f - 1f
            val hp = n - prev * 0.93f
            prev = n
            val env = exp(-t * (if (open) 9.5 else 48.0))
            val s = hp * env.toFloat() * 0.65f
            out[i * 2] = s; out[i * 2 + 1] = s
        }
        return out
    }

    private fun makeSubDrop(): FloatArray {
        val frames = (SAMPLE_RATE * 1.1).toInt()
        val out = FloatArray(frames * 2)
        var phase = 0.0
        for (i in 0 until frames) {
            val t = i.toDouble() / SAMPLE_RATE
            val freq = 120.0 * exp(-t * 3.1) + 28.0
            phase += 2.0 * PI * freq / SAMPLE_RATE
            val env = exp(-t * 2.2) * (1.0 - exp(-t * 80.0))
            val s = (sin(phase) * env).toFloat() * 0.9f
            out[i * 2] = s; out[i * 2 + 1] = s
        }
        return out
    }

    private fun makeLaserZap(): FloatArray {
        val frames = (SAMPLE_RATE * 0.32).toInt()
        val out = FloatArray(frames * 2)
        var phase = 0.0
        for (i in 0 until frames) {
            val t = i.toDouble() / SAMPLE_RATE
            val freq = 1800.0 * exp(-t * 11.0) + 120.0
            phase += 2.0 * PI * freq / SAMPLE_RATE
            val s = (tanh(sin(phase) * 2.0) * exp(-t * 7.0)).toFloat() * 0.55f
            out[i * 2] = s; out[i * 2 + 1] = s
        }
        return out
    }

    private fun makeAirHorn(): FloatArray {
        val frames = (SAMPLE_RATE * 0.65).toInt()
        val out = FloatArray(frames * 2)
        val freqs = doubleArrayOf(392.0, 493.88, 587.33, 783.99)
        for (i in 0 until frames) {
            val t = i.toDouble() / SAMPLE_RATE
            var sum = 0.0
            for (fq in freqs) {
                val frac = (fq * t) % 1.0
                sum += (frac * 2.0 - 1.0) * 0.25
            }
            val env = if (t < 0.02) t / 0.02 else exp(-(t - 0.02) * 3.0)
            val s = (tanh(sum * 1.8) * env).toFloat() * 0.65f
            out[i * 2] = s; out[i * 2 + 1] = s
        }
        return out
    }

    private fun makeSynthStab(): FloatArray {
        val frames = (SAMPLE_RATE * 0.38).toInt()
        val out = FloatArray(frames * 2)
        val freqs = doubleArrayOf(220.0, 261.63, 329.63, 440.0)
        for (i in 0 until frames) {
            val t = i.toDouble() / SAMPLE_RATE
            var sum = 0.0
            for (fq in freqs) {
                val frac = (fq * t) % 1.0
                sum += (frac * 2.0 - 1.0) * 0.2
            }
            val env = exp(-t * 8.5) * (1.0 - exp(-t * 250.0))
            val s = (sum * env).toFloat() * 0.78f
            out[i * 2] = s * 0.9f; out[i * 2 + 1] = s
        }
        return out
    }

    private fun makeRiser(rng: Random): FloatArray {
        val frames = (SAMPLE_RATE * 1.2).toInt()
        val out = FloatArray(frames * 2)
        var phase = 0.0
        for (i in 0 until frames) {
            val norm = i.toDouble() / frames
            val freq = 180.0 + norm * norm * 1900.0
            phase += 2.0 * PI * freq / SAMPLE_RATE
            val n = (rng.nextFloat() * 2f - 1f) * 0.18f
            val env = (norm * 0.85).toFloat()
            val s = (sin(phase).toFloat() * 0.45f + n) * env * 0.75f
            out[i * 2] = s; out[i * 2 + 1] = s
        }
        return out
    }

    private fun makeCrash(rng: Random): FloatArray {
        val frames = (SAMPLE_RATE * 0.95).toInt()
        val out = FloatArray(frames * 2)
        var prev = 0f
        for (i in 0 until frames) {
            val t = i.toDouble() / SAMPLE_RATE
            val n = rng.nextFloat() * 2f - 1f
            val hp = n - prev * 0.88f
            prev = n
            val env = exp(-t * 3.4)
            val s = hp * env.toFloat() * 0.55f
            out[i * 2] = s; out[i * 2 + 1] = s * 0.94f
        }
        return out
    }

    fun computeWaveformPeaks(stereoPcm: FloatArray, buckets: Int = 160): FloatArray {
        val peaks = FloatArray(buckets)
        val totalFrames = stereoPcm.size / 2
        if (totalFrames == 0 || buckets == 0) return peaks
        val framesPerBucket = (totalFrames / buckets).coerceAtLeast(1)
        var maxPeak = 0.001f
        for (b in 0 until buckets) {
            val start = b * framesPerBucket
            val end = ((b + 1) * framesPerBucket).coerceAtMost(totalFrames)
            var peak = 0f
            val step = ((end - start) / 40).coerceAtLeast(1)
            var idx = start
            while (idx < end) {
                val l = kotlin.math.abs(stereoPcm[idx * 2])
                val r = kotlin.math.abs(stereoPcm[idx * 2 + 1])
                val v = (l + r) * 0.5f
                if (v > peak) peak = v
                idx += step
            }
            peaks[b] = peak
            if (peak > maxPeak) maxPeak = peak
        }
        for (b in 0 until buckets) {
            peaks[b] = (peaks[b] / maxPeak).coerceIn(0.05f, 1f)
        }
        return peaks
    }
}
