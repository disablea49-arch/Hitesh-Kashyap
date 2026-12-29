package com.example.audio

enum class DeckId { A, B }

enum class CrossfaderCurve(val label: String) {
    SMOOTH("Smooth"),
    SHARP_CUT("Sharp Cut"),
    LINEAR("Linear")
}

enum class LatencyMode(val label: String, val framesPerBuffer: Int) {
    LOW("Low Latency", 256),
    BALANCED("Balanced", 512),
    SAFE("Safe / Stable", 1024)
}

data class DeckFxState(
    val eqLow: Float = 0.5f,       // 0..1 (0.5 = 0 dB)
    val eqMid: Float = 0.5f,       // 0..1 (0.5 = 0 dB)
    val eqHigh: Float = 0.5f,      // 0..1 (0.5 = 0 dB)
    val bassBoost: Float = 0f,     // 0..1
    val trebleBoost: Float = 0f,   // 0..1
    val filter: Float = 0f,        // -1 (LPF) .. 0 (bypass) .. +1 (HPF)
    val echo: Float = 0f,          // 0..1 wet
    val reverb: Float = 0f,        // 0..1 wet
    val flanger: Float = 0f        // 0..1 wet
)

data class DeckUiState(
    val id: DeckId,
    val trackTitle: String = "Empty Deck",
    val trackArtist: String = "Tap to load track",
    val trackId: Long? = null,
    val isLoaded: Boolean = false,
    val isLoading: Boolean = false,
    val isPlaying: Boolean = false,
    val isLooping: Boolean = false,
    val loopBeats: Float = 4f,
    val isSynced: Boolean = false,
    val baseBpm: Float = 128f,
    val pitchPercent: Float = 0f,   // -50% .. +50%
    val volume: Float = 0.85f,      // 0..1
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val cueMs: Long = 0L,
    val hotCueFractions: List<Float?> = listOf(null, null, null, null),
    val rotationDeg: Float = 0f,
    val isScratching: Boolean = false,
    val peakLevel: Float = 0f,
    val waveform: FloatArray = FloatArray(0),
    val fx: DeckFxState = DeckFxState()
) {
    val effectiveBpm: Float
        get() = baseBpm * (1f + pitchPercent / 100f)

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is DeckUiState) return false
        return id == other.id &&
            trackTitle == other.trackTitle &&
            trackArtist == other.trackArtist &&
            trackId == other.trackId &&
            isLoaded == other.isLoaded &&
            isLoading == other.isLoading &&
            isPlaying == other.isPlaying &&
            isLooping == other.isLooping &&
            loopBeats == other.loopBeats &&
            isSynced == other.isSynced &&
            baseBpm == other.baseBpm &&
            pitchPercent == other.pitchPercent &&
            volume == other.volume &&
            positionMs == other.positionMs &&
            durationMs == other.durationMs &&
            cueMs == other.cueMs &&
            hotCueFractions == other.hotCueFractions &&
            rotationDeg == other.rotationDeg &&
            isScratching == other.isScratching &&
            peakLevel == other.peakLevel &&
            waveform.contentEquals(other.waveform) &&
            fx == other.fx
    }

    override fun hashCode(): Int {
        var result = id.hashCode()
        result = 31 * result + trackTitle.hashCode()
        result = 31 * result + positionMs.hashCode()
        result = 31 * result + isPlaying.hashCode()
        result = 31 * result + rotationDeg.hashCode()
        result = 31 * result + peakLevel.hashCode()
        result = 31 * result + fx.hashCode()
        return result
    }
}

data class MasterFxState(
    val bassBoost: Float = 0.15f,
    val trebleBoost: Float = 0.05f,
    val echo: Float = 0f,
    val echoTimeBeats: Float = 0.5f,
    val reverb: Float = 0.1f,
    val flanger: Float = 0f,
    val filter: Float = 0f,
    val masterVolume: Float = 0.9f,
    val limiterEnabled: Boolean = true
)

data class DrumPadInfo(
    val index: Int,
    val name: String,
    val shortCode: String,
    val category: String
)

val DEFAULT_DRUM_PADS = listOf(
    DrumPadInfo(0, "Kick 808", "KCK1", "DRUMS"),
    DrumPadInfo(1, "Punch Kick", "KCK2", "DRUMS"),
    DrumPadInfo(2, "Cyber Snare", "SNRE", "DRUMS"),
    DrumPadInfo(3, "Clap FX", "CLAP", "DRUMS"),
    DrumPadInfo(4, "Closed Hat", "CHH", "HATS"),
    DrumPadInfo(5, "Open Hat", "OHH", "HATS"),
    DrumPadInfo(6, "Sub Drop", "SUB!", "FX"),
    DrumPadInfo(7, "Laser Zap", "LASR", "FX"),
    DrumPadInfo(8, "Air Horn", "HORN", "FX"),
    DrumPadInfo(9, "Synth Stab", "STAB", "SYNTH"),
    DrumPadInfo(10, "Cyber Riser", "RISE", "FX"),
    DrumPadInfo(11, "Crash Cym", "CRSH", "HATS")
)

data class BeatSequencerPreset(
    val name: String,
    val bpm: Int,
    val grid: Array<BooleanArray>
)
