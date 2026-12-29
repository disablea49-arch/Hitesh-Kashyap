package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FiberManualRecord
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.Loop
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.audio.CrossfaderCurve
import com.example.audio.DeckFxState
import com.example.audio.DeckId
import com.example.audio.DeckUiState
import com.example.audio.EngineTelemetry
import com.example.audio.MasterFxState
import com.example.ui.components.InteractiveWaveform
import com.example.ui.components.JogWheel3D
import com.example.ui.components.LedPeakMeter
import com.example.ui.components.NeonPanelCard
import com.example.ui.components.RotaryKnob
import com.example.ui.components.formatTimeMs
import com.example.ui.theme.CarbonElevated
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonGreen
import com.example.ui.theme.NeonPink
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.NeonRed
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.TextSecondary

@Composable
fun MixerScreen(
    telemetry: EngineTelemetry,
    crossfaderCurve: CrossfaderCurve,
    glowEnabled: Boolean,
    isAutoMixing: Boolean,
    onTogglePlay: (DeckId) -> Unit,
    onStop: (DeckId) -> Unit,
    onCue: (DeckId) -> Unit,
    onTriggerHotCue: (DeckId, Int) -> Unit,
    onClearHotCue: (DeckId, Int) -> Unit,
    onToggleLoop: (DeckId, Float?) -> Unit,
    onSync: (DeckId) -> Unit,
    onSeek: (DeckId, Float) -> Unit,
    onPitchChange: (DeckId, Float) -> Unit,
    onVolumeChange: (DeckId, Float) -> Unit,
    onCrossfaderChange: (Float) -> Unit,
    onAutoMix: () -> Unit,
    onBeginScratch: (DeckId) -> Unit,
    onScratchDelta: (DeckId, Float) -> Unit,
    onEndScratch: (DeckId) -> Unit,
    onUpdateDeckFx: (DeckId, (DeckFxState) -> DeckFxState) -> Unit,
    onResetDeckFx: (DeckId) -> Unit,
    onUpdateMasterFx: ((MasterFxState) -> MasterFxState) -> Unit,
    onResetMasterFx: () -> Unit,
    onToggleRecording: () -> Unit,
    onOpenLibrary: () -> Unit
) {
    // 0 = Dual Decks, 1 = Focus A, 2 = Focus B, 3 = FX Rack
    var selectedTab by remember { mutableIntStateOf(0) }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isWide = maxWidth >= 680.dp

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Top mode bar + Live Master Meter + REC button
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (!isWide) {
                    val tabs = listOf("DUAL", "DECK A", "DECK B", "FX")
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(CarbonElevated)
                            .padding(3.dp),
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        tabs.forEachIndexed { idx, label ->
                            val selected = selectedTab == idx
                            val accent = when (idx) {
                                1 -> NeonCyan
                                2 -> NeonPurple
                                3 -> NeonPink
                                else -> NeonCyan
                            }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(40.dp)
                                    .clip(RoundedCornerShape(9.dp))
                                    .background(if (selected) accent.copy(alpha = 0.22f) else Color.Transparent)
                                    .clickable { selectedTab = idx }
                                    .testTag("mixer_tab_${label.lowercase().replace(" ", "_")}"),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        color = if (selected) accent else TextSecondary,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 10.sp
                                    ),
                                    maxLines = 1
                                )
                            }
                        }
                    }
                } else {
                    Text(
                        text = "PRO DUAL-DECK CONSOLE",
                        style = MaterialTheme.typography.labelLarge.copy(color = NeonCyan),
                        modifier = Modifier.weight(1f)
                    )
                }

                // Instant Record Toggle
                Surface(
                    onClick = onToggleRecording,
                    shape = RoundedCornerShape(12.dp),
                    color = if (telemetry.isRecording) NeonRed.copy(alpha = 0.28f) else CarbonElevated,
                    border = BorderStroke(
                        1.dp,
                        if (telemetry.isRecording) NeonRed else HairlineBorder
                    ),
                    modifier = Modifier.testTag("mixer_record_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            Icons.Filled.FiberManualRecord,
                            contentDescription = "Toggle recording",
                            tint = if (telemetry.isRecording) NeonRed else TextSecondary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = if (telemetry.isRecording) formatTimeMs(telemetry.recordingElapsedMs) else "REC",
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = if (telemetry.isRecording) Color.White else TextSecondary,
                                fontFamily = JetBrainsMonoFamily,
                                fontWeight = FontWeight.Bold
                            )
                        )
                    }
                }
            }

            // Main Deck / FX Content
            Box(modifier = Modifier.weight(1f)) {
                if (isWide) {
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        DeckConsolePanel(
                            state = telemetry.deckA,
                            accent = NeonCyan,
                            vinylRes = R.drawable.img_deck_a_vinyl,
                            glowEnabled = glowEnabled,
                            compact = false,
                            onTogglePlay = { onTogglePlay(DeckId.A) },
                            onStop = { onStop(DeckId.A) },
                            onCue = { onCue(DeckId.A) },
                            onToggleLoop = { beats -> onToggleLoop(DeckId.A, beats) },
                            onSync = { onSync(DeckId.A) },
                            onSeek = { onSeek(DeckId.A, it) },
                            onPitchChange = { onPitchChange(DeckId.A, it) },
                            onVolumeChange = { onVolumeChange(DeckId.A, it) },
                            onBeginScratch = { onBeginScratch(DeckId.A) },
                            onScratchDelta = { onScratchDelta(DeckId.A, it) },
                            onEndScratch = { onEndScratch(DeckId.A) },
                            onOpenLibrary = onOpenLibrary,
                            modifier = Modifier.weight(1f)
                        )
                        CenterMixerColumn(
                            telemetry = telemetry,
                            onUpdateDeckFx = onUpdateDeckFx,
                            onUpdateMasterFx = onUpdateMasterFx,
                            modifier = Modifier.width(190.dp)
                        )
                        DeckConsolePanel(
                            state = telemetry.deckB,
                            accent = NeonPurple,
                            vinylRes = R.drawable.img_deck_b_vinyl,
                            glowEnabled = glowEnabled,
                            compact = false,
                            onTogglePlay = { onTogglePlay(DeckId.B) },
                            onStop = { onStop(DeckId.B) },
                            onCue = { onCue(DeckId.B) },
                            onToggleLoop = { beats -> onToggleLoop(DeckId.B, beats) },
                            onSync = { onSync(DeckId.B) },
                            onSeek = { onSeek(DeckId.B, it) },
                            onPitchChange = { onPitchChange(DeckId.B, it) },
                            onVolumeChange = { onVolumeChange(DeckId.B, it) },
                            onBeginScratch = { onBeginScratch(DeckId.B) },
                            onScratchDelta = { onScratchDelta(DeckId.B, it) },
                            onEndScratch = { onEndScratch(DeckId.B) },
                            onOpenLibrary = onOpenLibrary,
                            modifier = Modifier.weight(1f)
                        )
                    }
                } else {
                    when (selectedTab) {
                        0 -> DualCompactDecksView(
                            telemetry = telemetry,
                            glowEnabled = glowEnabled,
                            onTogglePlay = onTogglePlay,
                            onStop = onStop,
                            onCue = onCue,
                            onToggleLoop = onToggleLoop,
                            onSync = onSync,
                            onSeek = onSeek,
                            onPitchChange = onPitchChange,
                            onVolumeChange = onVolumeChange,
                            onBeginScratch = onBeginScratch,
                            onScratchDelta = onScratchDelta,
                            onEndScratch = onEndScratch,
                            onUpdateDeckFx = onUpdateDeckFx,
                            onOpenLibrary = onOpenLibrary
                        )
                        1 -> DeckFocusView(
                            state = telemetry.deckA,
                            accent = NeonCyan,
                            vinylRes = R.drawable.img_deck_a_vinyl,
                            glowEnabled = glowEnabled,
                            onTogglePlay = { onTogglePlay(DeckId.A) },
                            onStop = { onStop(DeckId.A) },
                            onCue = { onCue(DeckId.A) },
                            onToggleLoop = { beats -> onToggleLoop(DeckId.A, beats) },
                            onSync = { onSync(DeckId.A) },
                            onSeek = { onSeek(DeckId.A, it) },
                            onPitchChange = { onPitchChange(DeckId.A, it) },
                            onVolumeChange = { onVolumeChange(DeckId.A, it) },
                            onBeginScratch = { onBeginScratch(DeckId.A) },
                            onScratchDelta = { onScratchDelta(DeckId.A, it) },
                            onEndScratch = { onEndScratch(DeckId.A) },
                            onUpdateFx = { transform -> onUpdateDeckFx(DeckId.A, transform) },
                            onResetFx = { onResetDeckFx(DeckId.A) },
                            onTriggerHotCue = { slot -> onTriggerHotCue(DeckId.A, slot) },
                            onClearHotCue = { slot -> onClearHotCue(DeckId.A, slot) },
                            onOpenLibrary = onOpenLibrary
                        )
                        2 -> DeckFocusView(
                            state = telemetry.deckB,
                            accent = NeonPurple,
                            vinylRes = R.drawable.img_deck_b_vinyl,
                            glowEnabled = glowEnabled,
                            onTogglePlay = { onTogglePlay(DeckId.B) },
                            onStop = { onStop(DeckId.B) },
                            onCue = { onCue(DeckId.B) },
                            onToggleLoop = { beats -> onToggleLoop(DeckId.B, beats) },
                            onSync = { onSync(DeckId.B) },
                            onSeek = { onSeek(DeckId.B, it) },
                            onPitchChange = { onPitchChange(DeckId.B, it) },
                            onVolumeChange = { onVolumeChange(DeckId.B, it) },
                            onBeginScratch = { onBeginScratch(DeckId.B) },
                            onScratchDelta = { onScratchDelta(DeckId.B, it) },
                            onEndScratch = { onEndScratch(DeckId.B) },
                            onUpdateFx = { transform -> onUpdateDeckFx(DeckId.B, transform) },
                            onResetFx = { onResetDeckFx(DeckId.B) },
                            onTriggerHotCue = { slot -> onTriggerHotCue(DeckId.B, slot) },
                            onClearHotCue = { slot -> onClearHotCue(DeckId.B, slot) },
                            onOpenLibrary = onOpenLibrary
                        )
                        else -> FxRackView(
                            telemetry = telemetry,
                            glowEnabled = glowEnabled,
                            onUpdateDeckFx = onUpdateDeckFx,
                            onResetDeckFx = onResetDeckFx,
                            onUpdateMasterFx = onUpdateMasterFx,
                            onResetMasterFx = onResetMasterFx
                        )
                    }
                }
            }

            // Master Crossfader Console Strip
            NeonPanelCard(
                accentColor = NeonCyan,
                glowIntensity = if (glowEnabled) 0.45f else 0.12f,
                cornerRadius = 16.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("A", style = MaterialTheme.typography.labelLarge.copy(color = NeonCyan))
                        Surface(
                            onClick = onAutoMix,
                            shape = RoundedCornerShape(8.dp),
                            color = if (isAutoMixing) NeonGreen.copy(alpha = 0.25f) else CarbonElevated,
                            border = BorderStroke(1.dp, if (isAutoMixing) NeonGreen else HairlineBorder),
                            modifier = Modifier.testTag("automix_button")
                        ) {
                            Text(
                                text = if (isAutoMixing) "AUTO-MIXING..." else "AUTO-MIX • ${crossfaderCurve.label.uppercase()}",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = if (isAutoMixing) NeonGreen else TextSecondary,
                                    fontWeight = FontWeight.Bold
                                ),
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                        Text("B", style = MaterialTheme.typography.labelLarge.copy(color = NeonPurple))
                    }
                    Slider(
                        value = telemetry.crossfader,
                        onValueChange = onCrossfaderChange,
                        valueRange = 0f..1f,
                        colors = SliderDefaults.colors(
                            thumbColor = Color.White,
                            activeTrackColor = NeonCyan,
                            inactiveTrackColor = NeonPurple
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(34.dp)
                            .testTag("master_crossfader")
                    )
                }
            }
        }
    }
}

@Composable
private fun DualCompactDecksView(
    telemetry: EngineTelemetry,
    glowEnabled: Boolean,
    onTogglePlay: (DeckId) -> Unit,
    onStop: (DeckId) -> Unit,
    onCue: (DeckId) -> Unit,
    onToggleLoop: (DeckId, Float?) -> Unit,
    onSync: (DeckId) -> Unit,
    onSeek: (DeckId, Float) -> Unit,
    onPitchChange: (DeckId, Float) -> Unit,
    onVolumeChange: (DeckId, Float) -> Unit,
    onBeginScratch: (DeckId) -> Unit,
    onScratchDelta: (DeckId, Float) -> Unit,
    onEndScratch: (DeckId) -> Unit,
    onUpdateDeckFx: (DeckId, (DeckFxState) -> DeckFxState) -> Unit,
    onOpenLibrary: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(bottom = 8.dp)
    ) {
        item {
            DeckConsolePanel(
                state = telemetry.deckA,
                accent = NeonCyan,
                vinylRes = R.drawable.img_deck_a_vinyl,
                glowEnabled = glowEnabled,
                compact = true,
                onTogglePlay = { onTogglePlay(DeckId.A) },
                onStop = { onStop(DeckId.A) },
                onCue = { onCue(DeckId.A) },
                onToggleLoop = { beats -> onToggleLoop(DeckId.A, beats) },
                onSync = { onSync(DeckId.A) },
                onSeek = { onSeek(DeckId.A, it) },
                onPitchChange = { onPitchChange(DeckId.A, it) },
                onVolumeChange = { onVolumeChange(DeckId.A, it) },
                onBeginScratch = { onBeginScratch(DeckId.A) },
                onScratchDelta = { onScratchDelta(DeckId.A, it) },
                onEndScratch = { onEndScratch(DeckId.A) },
                onOpenLibrary = onOpenLibrary
            )
        }
        item {
            // Quick live 3-Band EQ & Filter Bridge
            NeonPanelCard(
                accentColor = NeonPink,
                glowIntensity = if (glowEnabled) 0.35f else 0.1f,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RotaryKnob(
                        label = "A LOW",
                        value = telemetry.deckA.fx.eqLow,
                        accentColor = NeonCyan,
                        bipolar = true,
                        onValueChange = { v -> onUpdateDeckFx(DeckId.A) { it.copy(eqLow = v) } },
                        size = 48.dp
                    )
                    RotaryKnob(
                        label = "A FLT",
                        value = (telemetry.deckA.fx.filter + 1f) * 0.5f,
                        accentColor = NeonCyan,
                        bipolar = true,
                        valueText = filterLabel(telemetry.deckA.fx.filter),
                        onValueChange = { v -> onUpdateDeckFx(DeckId.A) { it.copy(filter = v * 2f - 1f) } },
                        size = 48.dp
                    )
                    LedPeakMeter(
                        level = telemetry.deckA.peakLevel,
                        vertical = true,
                        modifier = Modifier
                            .width(8.dp)
                            .height(54.dp)
                    )
                    LedPeakMeter(
                        level = telemetry.deckB.peakLevel,
                        vertical = true,
                        modifier = Modifier
                            .width(8.dp)
                            .height(54.dp)
                    )
                    RotaryKnob(
                        label = "B FLT",
                        value = (telemetry.deckB.fx.filter + 1f) * 0.5f,
                        accentColor = NeonPurple,
                        bipolar = true,
                        valueText = filterLabel(telemetry.deckB.fx.filter),
                        onValueChange = { v -> onUpdateDeckFx(DeckId.B) { it.copy(filter = v * 2f - 1f) } },
                        size = 48.dp
                    )
                    RotaryKnob(
                        label = "B LOW",
                        value = telemetry.deckB.fx.eqLow,
                        accentColor = NeonPurple,
                        bipolar = true,
                        onValueChange = { v -> onUpdateDeckFx(DeckId.B) { it.copy(eqLow = v) } },
                        size = 48.dp
                    )
                }
            }
        }
        item {
            DeckConsolePanel(
                state = telemetry.deckB,
                accent = NeonPurple,
                vinylRes = R.drawable.img_deck_b_vinyl,
                glowEnabled = glowEnabled,
                compact = true,
                onTogglePlay = { onTogglePlay(DeckId.B) },
                onStop = { onStop(DeckId.B) },
                onCue = { onCue(DeckId.B) },
                onToggleLoop = { beats -> onToggleLoop(DeckId.B, beats) },
                onSync = { onSync(DeckId.B) },
                onSeek = { onSeek(DeckId.B, it) },
                onPitchChange = { onPitchChange(DeckId.B, it) },
                onVolumeChange = { onVolumeChange(DeckId.B, it) },
                onBeginScratch = { onBeginScratch(DeckId.B) },
                onScratchDelta = { onScratchDelta(DeckId.B, it) },
                onEndScratch = { onEndScratch(DeckId.B) },
                onOpenLibrary = onOpenLibrary
            )
        }
    }
}

@Composable
private fun DeckConsolePanel(
    state: DeckUiState,
    accent: Color,
    vinylRes: Int,
    glowEnabled: Boolean,
    compact: Boolean,
    onTogglePlay: () -> Unit,
    onStop: () -> Unit,
    onCue: () -> Unit,
    onToggleLoop: (Float?) -> Unit,
    onSync: () -> Unit,
    onSeek: (Float) -> Unit,
    onPitchChange: (Float) -> Unit,
    onVolumeChange: (Float) -> Unit,
    onBeginScratch: () -> Unit,
    onScratchDelta: (Float) -> Unit,
    onEndScratch: () -> Unit,
    onOpenLibrary: () -> Unit,
    modifier: Modifier = Modifier
) {
    val progress = if (state.durationMs > 0L) state.positionMs.toFloat() / state.durationMs else 0f
    val cueFrac = if (state.durationMs > 0L) state.cueMs.toFloat() / state.durationMs else 0f

    NeonPanelCard(
        accentColor = accent,
        glowIntensity = if (state.isPlaying || state.isScratching) 0.9f else if (glowEnabled) 0.38f else 0.12f,
        cornerRadius = 18.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Header row: Deck label, Track title, Load Library button
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(accent.copy(alpha = 0.2f))
                        .padding(horizontal = 7.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = "DECK ${state.id.name}",
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = accent,
                            fontWeight = FontWeight.Bold
                        )
                    )
                }
                Spacer(Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (state.isLoading) "Decoding Audio..." else state.trackTitle,
                        style = MaterialTheme.typography.titleSmall.copy(color = Color.White),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${formatTimeMs(state.positionMs)} / ${formatTimeMs(state.durationMs)} • ${"%.1f".format(state.effectiveBpm)} BPM",
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = TextSecondary,
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 9.sp
                        )
                    )
                }
                Surface(
                    onClick = onOpenLibrary,
                    shape = RoundedCornerShape(10.dp),
                    color = CarbonElevated,
                    border = BorderStroke(1.dp, HairlineBorder),
                    modifier = Modifier.testTag("load_deck_${state.id.name.lowercase()}_button")
                ) {
                    Box(modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp)) {
                        Icon(
                            Icons.Filled.LibraryMusic,
                            contentDescription = "Load track to Deck ${state.id.name}",
                            tint = accent,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            // Interactive Waveform Display
            InteractiveWaveform(
                peaks = state.waveform,
                progressFraction = progress,
                cueFraction = cueFrac,
                accentColor = accent,
                isLooping = state.isLooping,
                onSeek = onSeek,
                hotCueFractions = state.hotCueFractions,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(if (compact) 40.dp else 54.dp)
                    .testTag("waveform_deck_${state.id.name.lowercase()}")
            )

            // Jog Wheel + Transport & Faders Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                JogWheel3D(
                    drawableRes = vinylRes,
                    rotationDeg = state.rotationDeg,
                    progressFraction = progress,
                    accentColor = accent,
                    isPlaying = state.isPlaying,
                    isScratching = state.isScratching,
                    bpm = state.effectiveBpm,
                    contentDesc = "Deck ${state.id.name} 3D Jog Wheel",
                    glowEnabled = glowEnabled,
                    onBeginScratch = onBeginScratch,
                    onScratchDelta = onScratchDelta,
                    onEndScratch = onEndScratch,
                    modifier = Modifier
                        .size(if (compact) 118.dp else 160.dp)
                        .testTag("jog_wheel_${state.id.name.lowercase()}")
                )

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    // Play/Pause, Stop, Cue
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        TransportButton(
                            label = if (state.isPlaying) "PAUSE" else "PLAY",
                            icon = if (state.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                            active = state.isPlaying,
                            accent = NeonGreen,
                            testTag = "play_deck_${state.id.name.lowercase()}",
                            onClick = onTogglePlay,
                            modifier = Modifier.weight(1.2f)
                        )
                        TransportButton(
                            label = "STOP",
                            icon = Icons.Filled.Stop,
                            active = false,
                            accent = NeonRed,
                            testTag = "stop_deck_${state.id.name.lowercase()}",
                            onClick = onStop,
                            modifier = Modifier.weight(0.9f)
                        )
                        TransportButton(
                            label = "CUE",
                            icon = null,
                            active = false,
                            accent = NeonAmber,
                            testTag = "cue_deck_${state.id.name.lowercase()}",
                            onClick = onCue,
                            modifier = Modifier.weight(0.9f)
                        )
                    }
                    // Sync & Loop
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        TransportButton(
                            label = "SYNC",
                            icon = Icons.Filled.Sync,
                            active = state.isSynced,
                            accent = accent,
                            testTag = "sync_deck_${state.id.name.lowercase()}",
                            onClick = onSync,
                            modifier = Modifier.weight(1f)
                        )
                        TransportButton(
                            label = if (state.isLooping) "LOOP ${formatBeat(state.loopBeats)}" else "LOOP",
                            icon = Icons.Filled.Loop,
                            active = state.isLooping,
                            accent = NeonGreen,
                            testTag = "loop_deck_${state.id.name.lowercase()}",
                            onClick = { onToggleLoop(null) },
                            modifier = Modifier.weight(1f)
                        )
                    }

                    // Volume & Pitch mini sliders
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("VOL", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, color = TextSecondary))
                            Text(
                                "${(state.volume * 100).toInt()}%",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, color = accent, fontFamily = JetBrainsMonoFamily)
                            )
                        }
                        Slider(
                            value = state.volume,
                            onValueChange = onVolumeChange,
                            colors = SliderDefaults.colors(
                                thumbColor = accent,
                                activeTrackColor = accent
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(26.dp)
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("PITCH", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, color = TextSecondary))
                            Text(
                                "%+.1f%%".format(state.pitchPercent),
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, color = accent, fontFamily = JetBrainsMonoFamily)
                            )
                        }
                        Slider(
                            value = state.pitchPercent,
                            onValueChange = onPitchChange,
                            valueRange = -25f..25f,
                            colors = SliderDefaults.colors(
                                thumbColor = Color.White,
                                activeTrackColor = accent
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(26.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DeckFocusView(
    state: DeckUiState,
    accent: Color,
    vinylRes: Int,
    glowEnabled: Boolean,
    onTogglePlay: () -> Unit,
    onStop: () -> Unit,
    onCue: () -> Unit,
    onToggleLoop: (Float?) -> Unit,
    onSync: () -> Unit,
    onSeek: (Float) -> Unit,
    onPitchChange: (Float) -> Unit,
    onVolumeChange: (Float) -> Unit,
    onBeginScratch: () -> Unit,
    onScratchDelta: (Float) -> Unit,
    onEndScratch: () -> Unit,
    onUpdateFx: ((DeckFxState) -> DeckFxState) -> Unit,
    onResetFx: () -> Unit,
    onTriggerHotCue: (Int) -> Unit,
    onClearHotCue: (Int) -> Unit,
    onOpenLibrary: () -> Unit
) {
    val progress = if (state.durationMs > 0L) state.positionMs.toFloat() / state.durationMs else 0f
    val cueFrac = if (state.durationMs > 0L) state.cueMs.toFloat() / state.durationMs else 0f

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(bottom = 12.dp)
    ) {
        item {
            NeonPanelCard(
                accentColor = accent,
                glowIntensity = if (state.isPlaying) 0.9f else 0.4f,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "DECK ${state.id.name} • ${"%.1f".format(state.effectiveBpm)} BPM",
                                style = MaterialTheme.typography.labelLarge.copy(color = accent)
                            )
                            Text(
                                text = state.trackTitle,
                                style = MaterialTheme.typography.titleMedium.copy(color = Color.White),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        TextButton(onClick = onOpenLibrary) {
                            Icon(Icons.Filled.LibraryMusic, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("LOAD", color = accent)
                        }
                    }

                    InteractiveWaveform(
                        peaks = state.waveform,
                        progressFraction = progress,
                        cueFraction = cueFrac,
                        accentColor = accent,
                        isLooping = state.isLooping,
                        onSeek = onSeek,
                        hotCueFractions = state.hotCueFractions,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(58.dp)
                    )

                    // Huge Scratchable 3D Jog Wheel
                    JogWheel3D(
                        drawableRes = vinylRes,
                        rotationDeg = state.rotationDeg,
                        progressFraction = progress,
                        accentColor = accent,
                        isPlaying = state.isPlaying,
                        isScratching = state.isScratching,
                        bpm = state.effectiveBpm,
                        contentDesc = "Deck ${state.id.name} 3D Jog Wheel",
                        glowEnabled = glowEnabled,
                        onBeginScratch = onBeginScratch,
                        onScratchDelta = onScratchDelta,
                        onEndScratch = onEndScratch,
                        modifier = Modifier
                            .fillMaxWidth(0.72f)
                            .aspectRatio(1f)
                    )

                    // Transport Controls
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        TransportButton(
                            label = if (state.isPlaying) "PAUSE" else "PLAY",
                            icon = if (state.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                            active = state.isPlaying,
                            accent = NeonGreen,
                            testTag = "focus_play_${state.id.name}",
                            onClick = onTogglePlay,
                            modifier = Modifier.weight(1.3f)
                        )
                        TransportButton(
                            label = "STOP",
                            icon = Icons.Filled.Stop,
                            active = false,
                            accent = NeonRed,
                            testTag = "focus_stop_${state.id.name}",
                            onClick = onStop,
                            modifier = Modifier.weight(1f)
                        )
                        TransportButton(
                            label = "CUE",
                            icon = null,
                            active = false,
                            accent = NeonAmber,
                            testTag = "focus_cue_${state.id.name}",
                            onClick = onCue,
                            modifier = Modifier.weight(0.9f)
                        )
                        TransportButton(
                            label = "SYNC",
                            icon = Icons.Filled.Sync,
                            active = state.isSynced,
                            accent = accent,
                            testTag = "focus_sync_${state.id.name}",
                            onClick = onSync,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    // Loop beat selector pills
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(0.5f to "1/2", 1f to "1", 2f to "2", 4f to "4", 8f to "8").forEach { (beats, label) ->
                            val isActive = state.isLooping && state.loopBeats == beats
                            Surface(
                                onClick = { onToggleLoop(beats) },
                                shape = RoundedCornerShape(10.dp),
                                color = if (isActive) NeonGreen.copy(alpha = 0.28f) else CarbonElevated,
                                border = BorderStroke(1.dp, if (isActive) NeonGreen else HairlineBorder),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = "${label}B",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            color = if (isActive) NeonGreen else Color.White,
                                            fontWeight = FontWeight.Bold
                                        )
                                    )
                                }
                            }
                        }
                    }

                    // 4 Hot Cue Pads (tap to set/jump, long-press to clear)
                    HotCuePadRow(
                        hotCueFractions = state.hotCueFractions,
                        deckName = state.id.name.lowercase(),
                        onTrigger = onTriggerHotCue,
                        onClear = onClearHotCue
                    )

                    // Pitch & Volume Faders
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "PITCH %+.1f%%".format(state.pitchPercent),
                                style = MaterialTheme.typography.labelSmall.copy(color = accent, fontFamily = JetBrainsMonoFamily)
                            )
                            Slider(
                                value = state.pitchPercent,
                                onValueChange = onPitchChange,
                                valueRange = -25f..25f,
                                colors = SliderDefaults.colors(thumbColor = Color.White, activeTrackColor = accent)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "VOLUME ${(state.volume * 100).toInt()}%",
                                style = MaterialTheme.typography.labelSmall.copy(color = accent, fontFamily = JetBrainsMonoFamily)
                            )
                            Slider(
                                value = state.volume,
                                onValueChange = onVolumeChange,
                                colors = SliderDefaults.colors(thumbColor = accent, activeTrackColor = accent)
                            )
                        }
                    }
                }
            }
        }

        // Per-Deck 3-Band EQ & FX
        item {
            NeonPanelCard(accentColor = accent, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "DECK ${state.id.name} 3-BAND EQ & FX",
                            style = MaterialTheme.typography.labelLarge.copy(color = accent)
                        )
                        TextButton(onClick = onResetFx) {
                            Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(16.dp), tint = TextSecondary)
                            Spacer(Modifier.width(4.dp))
                            Text("RESET", color = TextSecondary)
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        RotaryKnob("LOW", state.fx.eqLow, accent, bipolar = true, onValueChange = { v -> onUpdateFx { it.copy(eqLow = v) } })
                        RotaryKnob("MID", state.fx.eqMid, accent, bipolar = true, onValueChange = { v -> onUpdateFx { it.copy(eqMid = v) } })
                        RotaryKnob("HIGH", state.fx.eqHigh, accent, bipolar = true, onValueChange = { v -> onUpdateFx { it.copy(eqHigh = v) } })
                        RotaryKnob(
                            label = "FILTER",
                            value = (state.fx.filter + 1f) * 0.5f,
                            accentColor = accent,
                            bipolar = true,
                            valueText = filterLabel(state.fx.filter),
                            onValueChange = { v -> onUpdateFx { it.copy(filter = v * 2f - 1f) } }
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        RotaryKnob("BASS", state.fx.bassBoost, NeonPink, defaultValue = 0f, onValueChange = { v -> onUpdateFx { it.copy(bassBoost = v) } })
                        RotaryKnob("ECHO", state.fx.echo, NeonCyan, defaultValue = 0f, onValueChange = { v -> onUpdateFx { it.copy(echo = v) } })
                        RotaryKnob("REVERB", state.fx.reverb, NeonPurple, defaultValue = 0f, onValueChange = { v -> onUpdateFx { it.copy(reverb = v) } })
                        RotaryKnob("FLANG", state.fx.flanger, NeonGreen, defaultValue = 0f, onValueChange = { v -> onUpdateFx { it.copy(flanger = v) } })
                    }
                }
            }
        }
    }
}

@Composable
private fun FxRackView(
    telemetry: EngineTelemetry,
    glowEnabled: Boolean,
    onUpdateDeckFx: (DeckId, (DeckFxState) -> DeckFxState) -> Unit,
    onResetDeckFx: (DeckId) -> Unit,
    onUpdateMasterFx: ((MasterFxState) -> MasterFxState) -> Unit,
    onResetMasterFx: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(bottom = 12.dp)
    ) {
        // Master DSP Effects Rack
        item {
            NeonPanelCard(
                accentColor = NeonPink,
                glowIntensity = if (glowEnabled) 0.6f else 0.15f,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("MASTER DSP FX RACK", style = MaterialTheme.typography.labelLarge.copy(color = NeonPink))
                        TextButton(onClick = onResetMasterFx) {
                            Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(16.dp), tint = TextSecondary)
                            Spacer(Modifier.width(4.dp))
                            Text("RESET", color = TextSecondary)
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        RotaryKnob("BASS BOOST", telemetry.masterFx.bassBoost, NeonPink, defaultValue = 0f, onValueChange = { v -> onUpdateMasterFx { it.copy(bassBoost = v) } }, size = 60.dp)
                        RotaryKnob("TREBLE", telemetry.masterFx.trebleBoost, NeonCyan, defaultValue = 0f, onValueChange = { v -> onUpdateMasterFx { it.copy(trebleBoost = v) } }, size = 60.dp)
                        RotaryKnob("ECHO", telemetry.masterFx.echo, NeonGreen, defaultValue = 0f, onValueChange = { v -> onUpdateMasterFx { it.copy(echo = v) } }, size = 60.dp)
                        RotaryKnob("REVERB", telemetry.masterFx.reverb, NeonPurple, defaultValue = 0f, onValueChange = { v -> onUpdateMasterFx { it.copy(reverb = v) } }, size = 60.dp)
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        RotaryKnob("FLANGER", telemetry.masterFx.flanger, NeonAmber, defaultValue = 0f, onValueChange = { v -> onUpdateMasterFx { it.copy(flanger = v) } }, size = 60.dp)
                        RotaryKnob(
                            label = "DJ FILTER",
                            value = (telemetry.masterFx.filter + 1f) * 0.5f,
                            accentColor = NeonCyan,
                            bipolar = true,
                            valueText = filterLabel(telemetry.masterFx.filter),
                            onValueChange = { v -> onUpdateMasterFx { it.copy(filter = v * 2f - 1f) } },
                            size = 60.dp
                        )
                        RotaryKnob("MASTER VOL", telemetry.masterFx.masterVolume, Color.White, defaultValue = 0.9f, onValueChange = { v -> onUpdateMasterFx { it.copy(masterVolume = v) } }, size = 60.dp)
                    }
                    Text(
                        text = "Tip: Drag knobs vertically to dial effects. Double-tap any knob to reset.",
                        style = MaterialTheme.typography.bodySmall.copy(color = TextSecondary)
                    )
                }
            }
        }

        // Deck A EQ
        item {
            DeckEqCard(
                title = "DECK A — 3-BAND EQ & CHANNEL FX",
                fx = telemetry.deckA.fx,
                accent = NeonCyan,
                onUpdate = { transform -> onUpdateDeckFx(DeckId.A, transform) },
                onReset = { onResetDeckFx(DeckId.A) }
            )
        }

        // Deck B EQ
        item {
            DeckEqCard(
                title = "DECK B — 3-BAND EQ & CHANNEL FX",
                fx = telemetry.deckB.fx,
                accent = NeonPurple,
                onUpdate = { transform -> onUpdateDeckFx(DeckId.B, transform) },
                onReset = { onResetDeckFx(DeckId.B) }
            )
        }
    }
}

@Composable
private fun DeckEqCard(
    title: String,
    fx: DeckFxState,
    accent: Color,
    onUpdate: ((DeckFxState) -> DeckFxState) -> Unit,
    onReset: () -> Unit
) {
    NeonPanelCard(accentColor = accent, modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(title, style = MaterialTheme.typography.labelLarge.copy(color = accent))
                TextButton(onClick = onReset) { Text("RESET", color = TextSecondary) }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                RotaryKnob("LOW", fx.eqLow, accent, bipolar = true, onValueChange = { v -> onUpdate { it.copy(eqLow = v) } })
                RotaryKnob("MID", fx.eqMid, accent, bipolar = true, onValueChange = { v -> onUpdate { it.copy(eqMid = v) } })
                RotaryKnob("HIGH", fx.eqHigh, accent, bipolar = true, onValueChange = { v -> onUpdate { it.copy(eqHigh = v) } })
                RotaryKnob("TREBLE", fx.trebleBoost, accent, defaultValue = 0f, onValueChange = { v -> onUpdate { it.copy(trebleBoost = v) } })
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                RotaryKnob("BASS", fx.bassBoost, NeonPink, defaultValue = 0f, onValueChange = { v -> onUpdate { it.copy(bassBoost = v) } })
                RotaryKnob("ECHO", fx.echo, NeonGreen, defaultValue = 0f, onValueChange = { v -> onUpdate { it.copy(echo = v) } })
                RotaryKnob("REVERB", fx.reverb, NeonPurple, defaultValue = 0f, onValueChange = { v -> onUpdate { it.copy(reverb = v) } })
                RotaryKnob("FLANG", fx.flanger, NeonAmber, defaultValue = 0f, onValueChange = { v -> onUpdate { it.copy(flanger = v) } })
            }
        }
    }
}

@Composable
private fun CenterMixerColumn(
    telemetry: EngineTelemetry,
    onUpdateDeckFx: (DeckId, (DeckFxState) -> DeckFxState) -> Unit,
    onUpdateMasterFx: ((MasterFxState) -> MasterFxState) -> Unit,
    modifier: Modifier = Modifier
) {
    NeonPanelCard(accentColor = NeonPink, modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item { Text("MIXER FX", style = MaterialTheme.typography.labelLarge.copy(color = NeonPink)) }
            item {
                Row(horizontalArrangement = Arrangement.SpaceEvenly, modifier = Modifier.fillMaxWidth()) {
                    RotaryKnob("A LOW", telemetry.deckA.fx.eqLow, NeonCyan, bipolar = true, onValueChange = { v -> onUpdateDeckFx(DeckId.A) { it.copy(eqLow = v) } }, size = 48.dp)
                    RotaryKnob("B LOW", telemetry.deckB.fx.eqLow, NeonPurple, bipolar = true, onValueChange = { v -> onUpdateDeckFx(DeckId.B) { it.copy(eqLow = v) } }, size = 48.dp)
                }
            }
            item {
                Row(horizontalArrangement = Arrangement.SpaceEvenly, modifier = Modifier.fillMaxWidth()) {
                    RotaryKnob("A MID", telemetry.deckA.fx.eqMid, NeonCyan, bipolar = true, onValueChange = { v -> onUpdateDeckFx(DeckId.A) { it.copy(eqMid = v) } }, size = 48.dp)
                    RotaryKnob("B MID", telemetry.deckB.fx.eqMid, NeonPurple, bipolar = true, onValueChange = { v -> onUpdateDeckFx(DeckId.B) { it.copy(eqMid = v) } }, size = 48.dp)
                }
            }
            item {
                Row(horizontalArrangement = Arrangement.SpaceEvenly, modifier = Modifier.fillMaxWidth()) {
                    RotaryKnob("BASS", telemetry.masterFx.bassBoost, NeonPink, defaultValue = 0f, onValueChange = { v -> onUpdateMasterFx { it.copy(bassBoost = v) } }, size = 48.dp)
                    RotaryKnob("ECHO", telemetry.masterFx.echo, NeonGreen, defaultValue = 0f, onValueChange = { v -> onUpdateMasterFx { it.copy(echo = v) } }, size = 48.dp)
                }
            }
            item {
                Row(horizontalArrangement = Arrangement.SpaceEvenly, modifier = Modifier.fillMaxWidth()) {
                    RotaryKnob("REV", telemetry.masterFx.reverb, NeonPurple, defaultValue = 0f, onValueChange = { v -> onUpdateMasterFx { it.copy(reverb = v) } }, size = 48.dp)
                    RotaryKnob("FLANG", telemetry.masterFx.flanger, NeonAmber, defaultValue = 0f, onValueChange = { v -> onUpdateMasterFx { it.copy(flanger = v) } }, size = 48.dp)
                }
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    LedPeakMeter(level = telemetry.masterPeakL, vertical = true, modifier = Modifier.width(12.dp).height(88.dp))
                    LedPeakMeter(level = telemetry.masterPeakR, vertical = true, modifier = Modifier.width(12.dp).height(88.dp))
                }
            }
        }
    }
}

@Composable
private fun TransportButton(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector?,
    active: Boolean,
    accent: Color,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(10.dp),
        color = if (active) accent.copy(alpha = 0.25f) else CarbonElevated,
        border = BorderStroke(1.dp, if (active) accent else HairlineBorder),
        modifier = modifier
            .height(48.dp)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = if (active) accent else Color.White,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(2.dp))
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    color = if (active) accent else Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 9.sp
                ),
                maxLines = 1
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun HotCuePadRow(
    hotCueFractions: List<Float?>,
    deckName: String,
    onTrigger: (Int) -> Unit,
    onClear: (Int) -> Unit
) {
    val hcColors = listOf(NeonCyan, NeonPurple, NeonGreen, NeonPink)
    Column(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.fillMaxWidth()) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("HOT CUES", style = MaterialTheme.typography.labelSmall.copy(color = TextSecondary))
            Text("Tap: Set/Jump • Hold: Clear", style = MaterialTheme.typography.labelSmall.copy(color = TextSecondary, fontSize = 9.sp))
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            for (i in 0 until 4) {
                val isSet = hotCueFractions.getOrNull(i) != null
                val color = hcColors[i]
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (isSet) color.copy(alpha = 0.28f) else CarbonElevated,
                    border = BorderStroke(1.dp, if (isSet) color else HairlineBorder),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .combinedClickable(
                            onClick = { onTrigger(i) },
                            onLongClick = { if (isSet) onClear(i) }
                        )
                        .testTag("hot_cue_${deckName}_$i")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = if (isSet) "HC ${i + 1}" else "+ ${i + 1}",
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = if (isSet) Color.White else TextSecondary,
                                fontWeight = FontWeight.Bold
                            )
                        )
                    }
                }
            }
        }
    }
}

private fun filterLabel(filter: Float): String = when {
    filter < -0.04f -> "LPF ${(100 + filter * 100).toInt()}%"
    filter > 0.04f -> "HPF ${(filter * 100).toInt()}%"
    else -> "OFF"
}

private fun formatBeat(beats: Float): String = if (beats < 1f) "1/2" else "${beats.toInt()}"

