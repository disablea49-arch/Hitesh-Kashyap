package com.example.audio

import kotlin.math.abs

/**
 * Independent stereo DJ deck with fractional linear-interpolation playback,
 * real touch-scratch velocity physics, cue point stutter, seamless beat loops,
 * pitch/tempo shifting, and per-channel real-time DSP FX.
 */
class DeckAudioChannel(
    val id: DeckId,
    private val sampleRate: Int = SynthGenerator.SAMPLE_RATE
) {
    private val dsp = ChannelDspChain(sampleRate)

    @Volatile var pcmStereo: FloatArray = FloatArray(0)
        private set
    @Volatile var totalFrames: Int = 0
        private set
    @Volatile var waveform: FloatArray = FloatArray(0)
        private set
    @Volatile var trackId: Long? = null
    @Volatile var trackTitle: String = "Empty Deck"
    @Volatile var trackArtist: String = "Tap to load track"
    @Volatile var baseBpm: Float = 128f
    @Volatile var pitchPercent: Float = 0f
    @Volatile var volume: Float = 0.85f
    @Volatile var isPlaying: Boolean = false
    @Volatile var isLoading: Boolean = false
    @Volatile var isLooping: Boolean = false
    @Volatile var loopBeats: Float = 4f
    @Volatile var isSynced: Boolean = false
    @Volatile var isScratching: Boolean = false
    @Volatile var scratchVelocity: Float = 0f
    @Volatile var fx: DeckFxState = DeckFxState()
    @Volatile var peakLevel: Float = 0f
        private set
    @Volatile var rotationDeg: Float = 0f
        private set

    private var playHead: Double = 0.0
    private var cueFrame: Double = 0.0
    private val hotCues = arrayOfNulls<Double>(4)
    private var loopStartFrame: Double = 0.0
    private var loopEndFrame: Double = 0.0
    private var lastLoadedKey: String? = null

    fun loadPcm(
        title: String,
        artist: String,
        trackId: Long?,
        bpm: Float,
        pcm: FloatArray,
        peaks: FloatArray,
        autoPlay: Boolean = false
    ) {
        pcmStereo = pcm
        totalFrames = pcm.size / 2
        waveform = peaks
        this.trackId = trackId
        trackTitle = title
        trackArtist = artist
        baseBpm = bpm.coerceIn(60f, 200f)
        playHead = 0.0
        cueFrame = 0.0
        hotCues.fill(null)
        loopStartFrame = 0.0
        loopEndFrame = 0.0
        isLooping = false
        isPlaying = autoPlay
        isLoading = false
        rotationDeg = 0f
        dsp.reset()
        updateLoopBounds()
    }

    fun play() {
        if (totalFrames > 0) {
            isPlaying = true
        }
    }

    fun pause() {
        isPlaying = false
    }

    fun togglePlayPause() {
        if (totalFrames > 0) {
            isPlaying = !isPlaying
        }
    }

    fun stop() {
        isPlaying = false
        playHead = cueFrame
        scratchVelocity = 0f
    }

    fun setCueHere() {
        cueFrame = playHead.coerceIn(0.0, (totalFrames - 1).coerceAtLeast(0).toDouble())
    }

    fun jumpToCue() {
        if (totalFrames > 0) {
            playHead = cueFrame.coerceIn(0.0, (totalFrames - 1).toDouble())
        }
    }

    /**
     * Triggers hot cue [slot] (0..3): sets it at playhead if empty, otherwise jumps immediately.
     * Returns true if newly set, false if jumped.
     */
    fun triggerHotCue(slot: Int): Boolean {
        if (slot !in hotCues.indices || totalFrames <= 0) return false
        val existing = hotCues[slot]
        return if (existing == null) {
            hotCues[slot] = playHead.coerceIn(0.0, (totalFrames - 1).toDouble())
            true
        } else {
            playHead = existing.coerceIn(0.0, (totalFrames - 1).toDouble())
            if (isLooping) {
                loopStartFrame = playHead
                updateLoopBounds()
            }
            false
        }
    }

    fun clearHotCue(slot: Int) {
        if (slot in hotCues.indices) {
            hotCues[slot] = null
        }
    }

    fun seekFraction(fraction: Float) {
        if (totalFrames > 0) {
            playHead = (fraction.coerceIn(0f, 1f) * (totalFrames - 1)).toDouble()
            if (isLooping) {
                loopStartFrame = playHead
                updateLoopBounds()
            }
        }
    }

    fun toggleLoop(beats: Float = loopBeats) {
        loopBeats = beats
        if (!isLooping && totalFrames > 0) {
            loopStartFrame = playHead
            updateLoopBounds()
            isLooping = true
        } else {
            isLooping = false
        }
    }

    fun setLoopLength(beats: Float) {
        loopBeats = beats
        if (isLooping) {
            updateLoopBounds()
        }
    }

    private fun updateLoopBounds() {
        val framesPerBeat = (60.0 / baseBpm.coerceIn(60f, 200f)) * sampleRate
        val loopLen = (framesPerBeat * loopBeats).coerceAtLeast(sampleRate * 0.08)
        loopEndFrame = (loopStartFrame + loopLen).coerceAtMost((totalFrames - 1).coerceAtLeast(0).toDouble())
    }

    fun beginScratch() {
        isScratching = true
        scratchVelocity = 0f
    }

    fun applyScratchDelta(angularDeltaDeg: Float, sensitivity: Float) {
        // 360 degrees = ~1.8 seconds of vinyl travel (authentic turntable feel)
        val framesDelta = (angularDeltaDeg / 360f) * sampleRate * 1.8f * sensitivity
        scratchVelocity = (framesDelta / 512f).coerceIn(-6f, 6f)
        if (totalFrames > 0) {
            playHead = (playHead + framesDelta) % totalFrames
            if (playHead < 0.0) playHead += totalFrames
            rotationDeg = (rotationDeg + angularDeltaDeg) % 360f
        }
    }

    fun endScratch() {
        isScratching = false
    }

    /**
     * Renders stereo interleaved float frames into [outBuffer].
     */
    fun renderBlock(outBuffer: FloatArray, frameCount: Int) {
        val pcm = pcmStereo
        val frames = totalFrames
        if (frames <= 2) {
            outBuffer.fill(0f, 0, frameCount * 2)
            peakLevel *= 0.85f
            return
        }

        val effectiveRate = (1f + pitchPercent / 100f).coerceIn(0.4f, 1.6f)
        val loopActive = isLooping && loopEndFrame > loopStartFrame + 64
        val activeScratch = isScratching
        var localPeak = 0f

        for (i in 0 until frameCount) {
            val rate = when {
                activeScratch -> scratchVelocity.toDouble()
                isPlaying -> {
                    if (abs(scratchVelocity) > 0.01f) {
                        scratchVelocity *= 0.992f
                        scratchVelocity.toDouble()
                    } else {
                        effectiveRate.toDouble()
                    }
                }
                abs(scratchVelocity) > 0.01f -> {
                    scratchVelocity *= 0.994f
                    scratchVelocity.toDouble()
                }
                else -> {
                    outBuffer[i * 2] = 0f
                    outBuffer[i * 2 + 1] = 0f
                    continue
                }
            }

            if (rate == 0.0) {
                outBuffer[i * 2] = 0f
                outBuffer[i * 2 + 1] = 0f
                continue
            }

            val idx0 = playHead.toInt().coerceIn(0, frames - 1)
            val idx1 = (idx0 + 1) % frames
            val frac = (playHead - idx0).toFloat()

            val l = pcm[idx0 * 2] * (1f - frac) + pcm[idx1 * 2] * frac
            val r = pcm[idx0 * 2 + 1] * (1f - frac) + pcm[idx1 * 2 + 1] * frac

            outBuffer[i * 2] = l
            outBuffer[i * 2 + 1] = r

            playHead += rate
            if (loopActive && playHead >= loopEndFrame) {
                playHead = loopStartFrame + (playHead - loopEndFrame)
            } else if (playHead >= frames) {
                playHead -= frames
            } else if (playHead < 0.0) {
                playHead += frames
            }

            // 33.3 RPM turntable feel (~200 deg/sec)
            if (!activeScratch) {
                rotationDeg = (rotationDeg + (rate * 200.0 / sampleRate).toFloat()) % 360f
            }
        }

        // Apply per-deck real-time DSP FX (EQ, Bass, Treble, Filter, Echo, Reverb, Flanger)
        if (isPlaying || activeScratch || abs(scratchVelocity) > 0.01f || fx.echo > 0.01f || fx.reverb > 0.01f) {
            dsp.processDeckFx(outBuffer, frameCount, fx, baseBpm * effectiveRate)
        }

        val vol = volume
        for (i in 0 until frameCount) {
            val l = outBuffer[i * 2] * vol
            val r = outBuffer[i * 2 + 1] * vol
            outBuffer[i * 2] = l
            outBuffer[i * 2 + 1] = r
            val m = maxOf(abs(l), abs(r))
            if (m > localPeak) localPeak = m
        }
        peakLevel = maxOf(localPeak, peakLevel * 0.88f).coerceIn(0f, 1.2f)
    }

    fun getUiState(): DeckUiState {
        val durMs = if (totalFrames > 0) (totalFrames.toLong() * 1000L) / sampleRate else 0L
        val posMs = if (totalFrames > 0) ((playHead.toLong() * 1000L) / sampleRate).coerceIn(0L, durMs) else 0L
        val cMs = if (totalFrames > 0) ((cueFrame.toLong() * 1000L) / sampleRate).coerceIn(0L, durMs) else 0L
        return DeckUiState(
            id = id,
            trackTitle = trackTitle,
            trackArtist = trackArtist,
            trackId = trackId,
            isLoaded = totalFrames > 0,
            isLoading = isLoading,
            isPlaying = isPlaying,
            isLooping = isLooping,
            loopBeats = loopBeats,
            isSynced = isSynced,
            baseBpm = baseBpm,
            pitchPercent = pitchPercent,
            volume = volume,
            positionMs = posMs,
            durationMs = durMs,
            cueMs = cMs,
            hotCueFractions = hotCues.map { frame ->
                if (frame != null && totalFrames > 0) (frame / totalFrames).toFloat().coerceIn(0f, 1f) else null
            },
            rotationDeg = rotationDeg,
            isScratching = isScratching,
            peakLevel = peakLevel,
            waveform = waveform,
            fx = fx
        )
    }
}
