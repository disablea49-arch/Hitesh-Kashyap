package com.example.audio

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tanh

/**
 * Direct Form II Transposed stereo Biquad filter.
 */
class StereoBiquad {
    private var b0 = 1.0
    private var b1 = 0.0
    private var b2 = 0.0
    private var a1 = 0.0
    private var a2 = 0.0

    private var z1L = 0.0
    private var z2L = 0.0
    private var z1R = 0.0
    private var z2R = 0.0

    fun reset() {
        z1L = 0.0; z2L = 0.0; z1R = 0.0; z2R = 0.0
    }

    fun setLowShelf(sampleRate: Double, freq: Double, gainDb: Double, q: Double = 0.707) {
        val a = 10.0.pow(gainDb / 40.0)
        val w0 = 2.0 * PI * freq / sampleRate
        val cosW0 = cos(w0)
        val sinW0 = sin(w0)
        val alpha = sinW0 / (2.0 * q)
        val twoSqrtAAlpha = 2.0 * sqrt(a) * alpha

        val a0 = (a + 1.0) + (a - 1.0) * cosW0 + twoSqrtAAlpha
        b0 = (a * ((a + 1.0) - (a - 1.0) * cosW0 + twoSqrtAAlpha)) / a0
        b1 = (2.0 * a * ((a - 1.0) - (a + 1.0) * cosW0)) / a0
        b2 = (a * ((a + 1.0) - (a - 1.0) * cosW0 - twoSqrtAAlpha)) / a0
        a1 = (-2.0 * ((a - 1.0) + (a + 1.0) * cosW0)) / a0
        a2 = ((a + 1.0) + (a - 1.0) * cosW0 - twoSqrtAAlpha) / a0
    }

    fun setHighShelf(sampleRate: Double, freq: Double, gainDb: Double, q: Double = 0.707) {
        val a = 10.0.pow(gainDb / 40.0)
        val w0 = 2.0 * PI * freq / sampleRate
        val cosW0 = cos(w0)
        val sinW0 = sin(w0)
        val alpha = sinW0 / (2.0 * q)
        val twoSqrtAAlpha = 2.0 * sqrt(a) * alpha

        val a0 = (a + 1.0) - (a - 1.0) * cosW0 + twoSqrtAAlpha
        b0 = (a * ((a + 1.0) + (a - 1.0) * cosW0 + twoSqrtAAlpha)) / a0
        b1 = (-2.0 * a * ((a - 1.0) + (a + 1.0) * cosW0)) / a0
        b2 = (a * ((a + 1.0) + (a - 1.0) * cosW0 - twoSqrtAAlpha)) / a0
        a1 = (2.0 * ((a - 1.0) - (a + 1.0) * cosW0)) / a0
        a2 = ((a + 1.0) - (a - 1.0) * cosW0 - twoSqrtAAlpha) / a0
    }

    fun setPeaking(sampleRate: Double, freq: Double, gainDb: Double, q: Double = 1.0) {
        val a = 10.0.pow(gainDb / 40.0)
        val w0 = 2.0 * PI * freq / sampleRate
        val cosW0 = cos(w0)
        val sinW0 = sin(w0)
        val alpha = sinW0 / (2.0 * q)

        val a0 = 1.0 + alpha / a
        b0 = (1.0 + alpha * a) / a0
        b1 = (-2.0 * cosW0) / a0
        b2 = (1.0 - alpha * a) / a0
        a1 = (-2.0 * cosW0) / a0
        a2 = (1.0 - alpha / a) / a0
    }

    fun setLowPass(sampleRate: Double, freq: Double, q: Double = 1.1) {
        val clamped = freq.coerceIn(60.0, sampleRate * 0.45)
        val w0 = 2.0 * PI * clamped / sampleRate
        val cosW0 = cos(w0)
        val alpha = sin(w0) / (2.0 * q)

        val a0 = 1.0 + alpha
        b0 = ((1.0 - cosW0) * 0.5) / a0
        b1 = (1.0 - cosW0) / a0
        b2 = ((1.0 - cosW0) * 0.5) / a0
        a1 = (-2.0 * cosW0) / a0
        a2 = (1.0 - alpha) / a0
    }

    fun setHighPass(sampleRate: Double, freq: Double, q: Double = 1.1) {
        val clamped = freq.coerceIn(30.0, sampleRate * 0.42)
        val w0 = 2.0 * PI * clamped / sampleRate
        val cosW0 = cos(w0)
        val alpha = sin(w0) / (2.0 * q)

        val a0 = 1.0 + alpha
        b0 = ((1.0 + cosW0) * 0.5) / a0
        b1 = (-(1.0 + cosW0)) / a0
        b2 = ((1.0 + cosW0) * 0.5) / a0
        a1 = (-2.0 * cosW0) / a0
        a2 = (1.0 - alpha) / a0
    }

    fun processLeft(input: Float): Float {
        val x = input.toDouble()
        val y = b0 * x + z1L
        z1L = b1 * x - a1 * y + z2L
        z2L = b2 * x - a2 * y
        return y.toFloat()
    }

    fun processRight(input: Float): Float {
        val x = input.toDouble()
        val y = b0 * x + z1R
        z1R = b1 * x - a1 * y + z2R
        z2R = b2 * x - a2 * y
        return y.toFloat()
    }
}

/**
 * Stereo ping-pong feedback delay (Echo).
 */
class StereoEchoEffect(private val sampleRate: Int) {
    private val maxDelay = sampleRate // 1 second max
    private val bufL = FloatArray(maxDelay)
    private val bufR = FloatArray(maxDelay)
    private var writeIdx = 0

    fun processBlock(buffer: FloatArray, frameCount: Int, wet: Float, delaySeconds: Float, feedback: Float = 0.48f) {
        if (wet <= 0.005f) return
        val delaySamples = (delaySeconds * sampleRate).toInt().coerceIn(220, maxDelay - 1)
        val fb = feedback.coerceIn(0f, 0.8f)

        for (i in 0 until frameCount) {
            val lIdx = i * 2
            val rIdx = lIdx + 1
            val inL = buffer[lIdx]
            val inR = buffer[rIdx]

            var readIdx = writeIdx - delaySamples
            if (readIdx < 0) readIdx += maxDelay

            val dL = bufL[readIdx]
            val dR = bufR[readIdx]

            // Ping-pong cross-feed
            bufL[writeIdx] = (inL + dR * fb).coerceIn(-1.5f, 1.5f)
            bufR[writeIdx] = (inR + dL * fb).coerceIn(-1.5f, 1.5f)

            buffer[lIdx] = inL + dL * wet
            buffer[rIdx] = inR + dR * wet

            writeIdx++
            if (writeIdx >= maxDelay) writeIdx = 0
        }
    }

    fun reset() {
        bufL.fill(0f)
        bufR.fill(0f)
        writeIdx = 0
    }
}

/**
 * Schroeder stereo reverb network (4 parallel comb filters + 2 series all-pass filters).
 */
class StereoReverbEffect(sampleRate: Int) {
    private class CombFilter(size: Int, private val feedback: Float, private val damp: Float) {
        private val buf = FloatArray(size)
        private var idx = 0
        private var filterStore = 0f

        fun process(input: Float): Float {
            val out = buf[idx]
            filterStore = out * (1f - damp) + filterStore * damp
            buf[idx] = input + filterStore * feedback
            idx++
            if (idx >= buf.size) idx = 0
            return out
        }

        fun reset() {
            buf.fill(0f)
            filterStore = 0f
            idx = 0
        }
    }

    private class AllPassFilter(size: Int, private val gain: Float = 0.5f) {
        private val buf = FloatArray(size)
        private var idx = 0

        fun process(input: Float): Float {
            val bufOut = buf[idx]
            val out = -input + bufOut
            buf[idx] = input + bufOut * gain
            idx++
            if (idx >= buf.size) idx = 0
            return out
        }

        fun reset() {
            buf.fill(0f)
            idx = 0
        }
    }

    private val scale = sampleRate / 44100f
    private val combsL = arrayOf(
        CombFilter((1116 * scale).toInt(), 0.78f, 0.25f),
        CombFilter((1188 * scale).toInt(), 0.76f, 0.27f),
        CombFilter((1277 * scale).toInt(), 0.75f, 0.29f),
        CombFilter((1356 * scale).toInt(), 0.74f, 0.31f)
    )
    private val combsR = arrayOf(
        CombFilter((1139 * scale).toInt(), 0.78f, 0.25f),
        CombFilter((1211 * scale).toInt(), 0.76f, 0.27f),
        CombFilter((1300 * scale).toInt(), 0.75f, 0.29f),
        CombFilter((1379 * scale).toInt(), 0.74f, 0.31f)
    )
    private val allPassL = arrayOf(
        AllPassFilter((556 * scale).toInt()),
        AllPassFilter((441 * scale).toInt())
    )
    private val allPassR = arrayOf(
        AllPassFilter((579 * scale).toInt()),
        AllPassFilter((464 * scale).toInt())
    )

    fun processBlock(buffer: FloatArray, frameCount: Int, wet: Float) {
        if (wet <= 0.005f) return
        val mix = wet.coerceIn(0f, 1f) * 0.55f
        for (i in 0 until frameCount) {
            val lIdx = i * 2
            val rIdx = lIdx + 1
            val inL = buffer[lIdx]
            val inR = buffer[rIdx]
            val monoIn = (inL + inR) * 0.25f

            var outL = 0f
            var outR = 0f
            for (c in combsL) outL += c.process(monoIn)
            for (c in combsR) outR += c.process(monoIn)

            for (ap in allPassL) outL = ap.process(outL)
            for (ap in allPassR) outR = ap.process(outR)

            buffer[lIdx] = inL + outL * mix
            buffer[rIdx] = inR + outR * mix
        }
    }

    fun reset() {
        combsL.forEach { it.reset() }
        combsR.forEach { it.reset() }
        allPassL.forEach { it.reset() }
        allPassR.forEach { it.reset() }
    }
}

/**
 * Stereo LFO-modulated Flanger effect.
 */
class StereoFlangerEffect(private val sampleRate: Int) {
    private val maxDelay = (sampleRate * 0.02f).toInt().coerceAtLeast(128) // 20 ms
    private val bufL = FloatArray(maxDelay)
    private val bufR = FloatArray(maxDelay)
    private var writeIdx = 0
    private var lfoPhase = 0.0

    fun processBlock(buffer: FloatArray, frameCount: Int, depth: Float, rateHz: Float = 0.45f) {
        if (depth <= 0.005f) return
        val phaseInc = 2.0 * PI * rateHz / sampleRate
        val wet = depth.coerceIn(0f, 1f) * 0.65f
        val fb = 0.45f * depth.coerceIn(0f, 1f)
        val baseDelaySamples = sampleRate * 0.003f
        val sweepSamples = sampleRate * 0.004f * depth

        for (i in 0 until frameCount) {
            val lIdx = i * 2
            val rIdx = lIdx + 1
            val inL = buffer[lIdx]
            val inR = buffer[rIdx]

            val lfoL = (sin(lfoPhase) * 0.5 + 0.5).toFloat()
            val lfoR = (sin(lfoPhase + PI * 0.5) * 0.5 + 0.5).toFloat()

            val dSamplesL = (baseDelaySamples + lfoL * sweepSamples).coerceIn(1f, (maxDelay - 2).toFloat())
            val dSamplesR = (baseDelaySamples + lfoR * sweepSamples).coerceIn(1f, (maxDelay - 2).toFloat())

            val wetL = readInterp(bufL, dSamplesL)
            val wetR = readInterp(bufR, dSamplesR)

            bufL[writeIdx] = (inL + wetL * fb).coerceIn(-1.5f, 1.5f)
            bufR[writeIdx] = (inR + wetR * fb).coerceIn(-1.5f, 1.5f)

            buffer[lIdx] = inL * (1f - wet * 0.4f) + wetL * wet
            buffer[rIdx] = inR * (1f - wet * 0.4f) + wetR * wet

            writeIdx++
            if (writeIdx >= maxDelay) writeIdx = 0
            lfoPhase += phaseInc
            if (lfoPhase > 2.0 * PI) lfoPhase -= 2.0 * PI
        }
    }

    private fun readInterp(buf: FloatArray, delaySamples: Float): Float {
        var readPos = writeIdx - delaySamples
        while (readPos < 0f) readPos += maxDelay
        val idx0 = readPos.toInt() % maxDelay
        val idx1 = (idx0 + 1) % maxDelay
        val frac = readPos - readPos.toInt()
        return buf[idx0] * (1f - frac) + buf[idx1] * frac
    }

    fun reset() {
        bufL.fill(0f)
        bufR.fill(0f)
        writeIdx = 0
        lfoPhase = 0.0
    }
}

/**
 * Complete per-deck or master EQ + DJ Filter + FX Chain.
 */
class ChannelDspChain(private val sampleRate: Int) {
    private val eqLow = StereoBiquad()
    private val eqMid = StereoBiquad()
    private val eqHigh = StereoBiquad()
    private val bassBoostFilter = StereoBiquad()
    private val trebleBoostFilter = StereoBiquad()
    private val djFilter = StereoBiquad()

    private val echo = StereoEchoEffect(sampleRate)
    private val reverb = StereoReverbEffect(sampleRate)
    private val flanger = StereoFlangerEffect(sampleRate)

    private var lastLow = -1f
    private var lastMid = -1f
    private var lastHigh = -1f
    private var lastBass = -1f
    private var lastTreble = -1f
    private var lastDjFilter = -99f

    fun processDeckFx(buffer: FloatArray, frameCount: Int, fx: DeckFxState, bpm: Float) {
        val sr = sampleRate.toDouble()
        if (abs(fx.eqLow - lastLow) > 0.005f) {
            val db = (fx.eqLow - 0.5f) * 28f // -14 dB to +14 dB
            eqLow.setLowShelf(sr, 220.0, db.toDouble())
            lastLow = fx.eqLow
        }
        if (abs(fx.eqMid - lastMid) > 0.005f) {
            val db = (fx.eqMid - 0.5f) * 24f
            eqMid.setPeaking(sr, 1200.0, db.toDouble(), 0.9)
            lastMid = fx.eqMid
        }
        if (abs(fx.eqHigh - lastHigh) > 0.005f) {
            val db = (fx.eqHigh - 0.5f) * 26f
            eqHigh.setHighShelf(sr, 4500.0, db.toDouble())
            lastHigh = fx.eqHigh
        }
        if (abs(fx.bassBoost - lastBass) > 0.005f) {
            bassBoostFilter.setLowShelf(sr, 85.0, (fx.bassBoost * 12f).toDouble(), 0.8)
            lastBass = fx.bassBoost
        }
        if (abs(fx.trebleBoost - lastTreble) > 0.005f) {
            trebleBoostFilter.setHighShelf(sr, 6500.0, (fx.trebleBoost * 10f).toDouble(), 0.8)
            lastTreble = fx.trebleBoost
        }
        if (abs(fx.filter - lastDjFilter) > 0.005f) {
            if (fx.filter < -0.02f) {
                // Sweep LPF from 18kHz down to 140Hz
                val norm = (1f + fx.filter).coerceIn(0f, 1f)
                val cutoff = 140.0 * (18000.0 / 140.0).pow(norm.toDouble())
                djFilter.setLowPass(sr, cutoff, 1.35)
            } else if (fx.filter > 0.02f) {
                // Sweep HPF from 40Hz up to 5500Hz
                val norm = fx.filter.coerceIn(0f, 1f)
                val cutoff = 40.0 * (5500.0 / 40.0).pow(norm.toDouble())
                djFilter.setHighPass(sr, cutoff, 1.35)
            }
            lastDjFilter = fx.filter
        }

        val applyFilter = abs(fx.filter) > 0.02f
        val applyBass = fx.bassBoost > 0.01f
        val applyTreble = fx.trebleBoost > 0.01f

        for (i in 0 until frameCount) {
            val lIdx = i * 2
            val rIdx = lIdx + 1
            var l = eqLow.processLeft(buffer[lIdx])
            var r = eqLow.processRight(buffer[rIdx])
            l = eqMid.processLeft(l)
            r = eqMid.processRight(r)
            l = eqHigh.processLeft(l)
            r = eqHigh.processRight(r)
            if (applyBass) {
                l = bassBoostFilter.processLeft(l)
                r = bassBoostFilter.processRight(r)
            }
            if (applyTreble) {
                l = trebleBoostFilter.processLeft(l)
                r = trebleBoostFilter.processRight(r)
            }
            if (applyFilter) {
                l = djFilter.processLeft(l)
                r = djFilter.processRight(r)
            }
            buffer[lIdx] = l
            buffer[rIdx] = r
        }

        val beatSec = (60f / bpm.coerceIn(60f, 200f)) * 0.5f
        flanger.processBlock(buffer, frameCount, fx.flanger)
        echo.processBlock(buffer, frameCount, fx.echo, beatSec.coerceIn(0.1f, 0.85f))
        reverb.processBlock(buffer, frameCount, fx.reverb)
    }

    fun processMasterFx(buffer: FloatArray, frameCount: Int, fx: MasterFxState, refBpm: Float) {
        val sr = sampleRate.toDouble()
        if (abs(fx.bassBoost - lastBass) > 0.005f) {
            bassBoostFilter.setLowShelf(sr, 80.0, (fx.bassBoost * 10f).toDouble(), 0.75)
            lastBass = fx.bassBoost
        }
        if (abs(fx.trebleBoost - lastTreble) > 0.005f) {
            trebleBoostFilter.setHighShelf(sr, 7000.0, (fx.trebleBoost * 9f).toDouble(), 0.75)
            lastTreble = fx.trebleBoost
        }
        if (abs(fx.filter - lastDjFilter) > 0.005f) {
            if (fx.filter < -0.02f) {
                val norm = (1f + fx.filter).coerceIn(0f, 1f)
                val cutoff = 160.0 * (18000.0 / 160.0).pow(norm.toDouble())
                djFilter.setLowPass(sr, cutoff, 1.25)
            } else if (fx.filter > 0.02f) {
                val norm = fx.filter.coerceIn(0f, 1f)
                val cutoff = 40.0 * (5200.0 / 40.0).pow(norm.toDouble())
                djFilter.setHighPass(sr, cutoff, 1.25)
            }
            lastDjFilter = fx.filter
        }

        val applyBass = fx.bassBoost > 0.01f
        val applyTreble = fx.trebleBoost > 0.01f
        val applyFilter = abs(fx.filter) > 0.02f

        for (i in 0 until frameCount) {
            val lIdx = i * 2
            val rIdx = lIdx + 1
            var l = buffer[lIdx]
            var r = buffer[rIdx]
            if (applyBass) {
                l = bassBoostFilter.processLeft(l)
                r = bassBoostFilter.processRight(r)
            }
            if (applyTreble) {
                l = trebleBoostFilter.processLeft(l)
                r = trebleBoostFilter.processRight(r)
            }
            if (applyFilter) {
                l = djFilter.processLeft(l)
                r = djFilter.processRight(r)
            }
            buffer[lIdx] = l
            buffer[rIdx] = r
        }

        val delaySec = (60f / refBpm.coerceIn(60f, 200f)) * fx.echoTimeBeats
        flanger.processBlock(buffer, frameCount, fx.flanger)
        echo.processBlock(buffer, frameCount, fx.echo, delaySec.coerceIn(0.08f, 0.9f))
        reverb.processBlock(buffer, frameCount, fx.reverb)

        val vol = fx.masterVolume
        val useLimiter = fx.limiterEnabled
        for (i in 0 until frameCount * 2) {
            var s = buffer[i] * vol
            if (useLimiter) {
                s = tanh(s * 1.05).toFloat()
            } else {
                s = s.coerceIn(-1f, 1f)
            }
            buffer[i] = s
        }
    }

    fun reset() {
        eqLow.reset(); eqMid.reset(); eqHigh.reset()
        bassBoostFilter.reset(); trebleBoostFilter.reset(); djFilter.reset()
        echo.reset(); reverb.reset(); flanger.reset()
    }
}
