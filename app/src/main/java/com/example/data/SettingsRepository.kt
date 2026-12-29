package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.audio.CrossfaderCurve
import com.example.audio.LatencyMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.djSettingsDataStore by preferencesDataStore(name = "real_dj_x_settings")

data class DjSettings(
    val latencyMode: LatencyMode = LatencyMode.BALANCED,
    val crossfaderCurve: CrossfaderCurve = CrossfaderCurve.SMOOTH,
    val scratchSensitivity: Float = 1.0f,
    val limiterEnabled: Boolean = true,
    val autoSyncOnLoad: Boolean = false,
    val backgroundPlayback: Boolean = true,
    val neonGlowEnabled: Boolean = true,
    val hapticFeedbackEnabled: Boolean = true
)

class SettingsRepository(private val context: Context) {
    private object Keys {
        val LATENCY = stringPreferencesKey("latency_mode")
        val CROSSFADER = stringPreferencesKey("crossfader_curve")
        val SCRATCH_SENS = floatPreferencesKey("scratch_sensitivity")
        val LIMITER = booleanPreferencesKey("limiter_enabled")
        val AUTO_SYNC = booleanPreferencesKey("auto_sync_on_load")
        val BG_PLAYBACK = booleanPreferencesKey("background_playback")
        val NEON_GLOW = booleanPreferencesKey("neon_glow")
        val HAPTICS = booleanPreferencesKey("haptics")
    }

    val settingsFlow: Flow<DjSettings> = context.djSettingsDataStore.data.map { prefs ->
        val latency = prefs[Keys.LATENCY]?.let { name ->
            LatencyMode.entries.firstOrNull { it.name == name }
        } ?: LatencyMode.BALANCED
        val curve = prefs[Keys.CROSSFADER]?.let { name ->
            CrossfaderCurve.entries.firstOrNull { it.name == name }
        } ?: CrossfaderCurve.SMOOTH

        DjSettings(
            latencyMode = latency,
            crossfaderCurve = curve,
            scratchSensitivity = prefs[Keys.SCRATCH_SENS] ?: 1.0f,
            limiterEnabled = prefs[Keys.LIMITER] ?: true,
            autoSyncOnLoad = prefs[Keys.AUTO_SYNC] ?: false,
            backgroundPlayback = prefs[Keys.BG_PLAYBACK] ?: true,
            neonGlowEnabled = prefs[Keys.NEON_GLOW] ?: true,
            hapticFeedbackEnabled = prefs[Keys.HAPTICS] ?: true
        )
    }

    suspend fun setLatencyMode(mode: LatencyMode) {
        context.djSettingsDataStore.edit { it[Keys.LATENCY] = mode.name }
    }

    suspend fun setCrossfaderCurve(curve: CrossfaderCurve) {
        context.djSettingsDataStore.edit { it[Keys.CROSSFADER] = curve.name }
    }

    suspend fun setScratchSensitivity(value: Float) {
        context.djSettingsDataStore.edit { it[Keys.SCRATCH_SENS] = value.coerceIn(0.4f, 2.2f) }
    }

    suspend fun setLimiterEnabled(enabled: Boolean) {
        context.djSettingsDataStore.edit { it[Keys.LIMITER] = enabled }
    }

    suspend fun setAutoSyncOnLoad(enabled: Boolean) {
        context.djSettingsDataStore.edit { it[Keys.AUTO_SYNC] = enabled }
    }

    suspend fun setBackgroundPlayback(enabled: Boolean) {
        context.djSettingsDataStore.edit { it[Keys.BG_PLAYBACK] = enabled }
    }

    suspend fun setNeonGlowEnabled(enabled: Boolean) {
        context.djSettingsDataStore.edit { it[Keys.NEON_GLOW] = enabled }
    }

    suspend fun setHapticFeedbackEnabled(enabled: Boolean) {
        context.djSettingsDataStore.edit { it[Keys.HAPTICS] = enabled }
    }
}
