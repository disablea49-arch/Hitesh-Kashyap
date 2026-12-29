package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ClearAll
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.audio.BeatEngine
import com.example.audio.BeatSequencerPreset
import com.example.audio.DEFAULT_DRUM_PADS
import com.example.audio.EngineTelemetry
import com.example.data.BeatPatternEntity
import com.example.ui.components.LedPeakMeter
import com.example.ui.components.NeonPanelCard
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
import kotlinx.coroutines.delay

@Composable
fun BeatMakerScreen(
    telemetry: EngineTelemetry,
    savedPatterns: List<BeatPatternEntity>,
    hapticsEnabled: Boolean,
    glowEnabled: Boolean,
    onTriggerPad: (Int) -> Unit,
    onToggleSequencer: () -> Unit,
    onToggleStep: (Int, Int) -> Unit,
    onBpmChange: (Int) -> Unit,
    onSwingChange: (Float) -> Unit,
    onBeatVolumeChange: (Float) -> Unit,
    onApplyPreset: (BeatSequencerPreset) -> Unit,
    onClearSequencer: () -> Unit,
    onSavePattern: (String) -> Unit,
    onLoadSavedPattern: (BeatPatternEntity) -> Unit,
    onDeleteSavedPattern: (BeatPatternEntity) -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val padFlashes = remember { mutableStateMapOf<Int, Boolean>() }
    var beatVol by remember { mutableStateOf(0.85f) }
    var showSaveDialog by remember { mutableStateOf(false) }
    var patternName by remember { mutableStateOf("") }
    var flashTick by remember { mutableIntStateOf(0) }

    LaunchedEffect(flashTick) {
        if (flashTick > 0) {
            delay(110L)
            padFlashes.clear()
        }
    }

    if (showSaveDialog) {
        AlertDialog(
            onDismissRequest = { showSaveDialog = false },
            containerColor = CarbonElevated,
            title = { Text("Save Beat Pattern", color = Color.White) },
            text = {
                OutlinedTextField(
                    value = patternName,
                    onValueChange = { patternName = it },
                    label = { Text("Pattern Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSavePattern(patternName.ifBlank { "Neon Beat ${telemetry.sequencerBpm}" })
                        patternName = ""
                        showSaveDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = Color.Black)
                ) {
                    Text("SAVE")
                }
            },
            dismissButton = {
                TextButton(onClick = { showSaveDialog = false }) { Text("CANCEL", color = TextSecondary) }
            }
        )
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 14.dp),
        contentPadding = PaddingValues(top = 10.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Header + Live Beat Meter
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text("BEAT MAKER", style = MaterialTheme.typography.headlineMedium.copy(color = Color.White))
                    Text(
                        text = "Electronic Drum Pads & 16-Step Sequencer",
                        style = MaterialTheme.typography.bodySmall.copy(color = TextSecondary)
                    )
                }
                LedPeakMeter(
                    level = telemetry.beatPeak,
                    segments = 10,
                    modifier = Modifier
                        .width(96.dp)
                        .height(10.dp)
                )
            }
        }

        // 12 Multi-touch Drum & FX Pads (3 rows x 4 cols)
        item {
            NeonPanelCard(
                accentColor = NeonPurple,
                glowIntensity = if (glowEnabled) 0.55f else 0.15f,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("LIVE DRUM & SFX PADS", style = MaterialTheme.typography.labelSmall.copy(color = NeonPurple))
                    for (row in 0 until 3) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            for (col in 0 until 4) {
                                val padIndex = row * 4 + col
                                val info = DEFAULT_DRUM_PADS[padIndex]
                                val isFlashing = padFlashes[padIndex] == true
                                val accent = when (info.category) {
                                    "DRUMS" -> NeonCyan
                                    "HATS" -> NeonGreen
                                    "SYNTH" -> NeonAmber
                                    else -> NeonPink
                                }
                                val bgColor by animateColorAsState(
                                    targetValue = if (isFlashing) accent.copy(alpha = 0.6f) else accent.copy(alpha = 0.14f),
                                    label = "pad_$padIndex"
                                )
                                Surface(
                                    onClick = {
                                        if (hapticsEnabled) {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        }
                                        padFlashes[padIndex] = true
                                        flashTick++
                                        onTriggerPad(padIndex)
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    color = bgColor,
                                    border = BorderStroke(
                                        width = if (isFlashing) 2.dp else 1.dp,
                                        color = if (isFlashing) Color.White else accent.copy(alpha = 0.65f)
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(66.dp)
                                        .testTag("drum_pad_$padIndex")
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(6.dp),
                                        verticalArrangement = Arrangement.SpaceBetween,
                                        horizontalAlignment = Alignment.Start
                                    ) {
                                        Text(
                                            text = info.shortCode,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                color = if (isFlashing) Color.Black else accent,
                                                fontWeight = FontWeight.Bold,
                                                fontFamily = JetBrainsMonoFamily
                                            )
                                        )
                                        Text(
                                            text = info.name,
                                            style = MaterialTheme.typography.bodySmall.copy(
                                                color = Color.White,
                                                fontSize = 10.sp
                                            ),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Sequencer Transport & Tempo Control Card
        item {
            NeonPanelCard(
                accentColor = NeonCyan,
                glowIntensity = if (telemetry.isSequencerPlaying) 0.75f else 0.25f,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = onToggleSequencer,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (telemetry.isSequencerPlaying) NeonRed else NeonGreen,
                                contentColor = Color.Black
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.testTag("sequencer_play_button")
                        ) {
                            Icon(
                                if (telemetry.isSequencerPlaying) Icons.Filled.Stop else Icons.Filled.PlayArrow,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                if (telemetry.isSequencerPlaying) "STOP" else "PLAY",
                                style = MaterialTheme.typography.labelLarge
                            )
                        }

                        // BPM Nudge Controls
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(CarbonElevated)
                        ) {
                            IconButton(onClick = { onBpmChange((telemetry.sequencerBpm - 2).coerceAtLeast(60)) }) {
                                Icon(Icons.Filled.Remove, contentDescription = "Decrease BPM", tint = NeonCyan)
                            }
                            Text(
                                text = "${telemetry.sequencerBpm} BPM",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    color = Color.White,
                                    fontFamily = JetBrainsMonoFamily
                                )
                            )
                            IconButton(onClick = { onBpmChange((telemetry.sequencerBpm + 2).coerceAtMost(180)) }) {
                                Icon(Icons.Filled.Add, contentDescription = "Increase BPM", tint = NeonCyan)
                            }
                        }

                        Spacer(Modifier.weight(1f))

                        IconButton(
                            onClick = { showSaveDialog = true },
                            modifier = Modifier.testTag("save_pattern_button")
                        ) {
                            Icon(Icons.Filled.Save, contentDescription = "Save pattern", tint = NeonCyan)
                        }
                        IconButton(
                            onClick = onClearSequencer,
                            modifier = Modifier.testTag("clear_pattern_button")
                        ) {
                            Icon(Icons.Filled.ClearAll, contentDescription = "Clear pattern", tint = TextSecondary)
                        }
                    }

                    // Tempo & Volume sliders
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("TEMPO ${telemetry.sequencerBpm}", style = MaterialTheme.typography.labelSmall.copy(color = NeonCyan))
                            Slider(
                                value = telemetry.sequencerBpm.toFloat(),
                                onValueChange = { onBpmChange(it.toInt()) },
                                valueRange = 60f..180f,
                                colors = SliderDefaults.colors(thumbColor = NeonCyan, activeTrackColor = NeonCyan),
                                modifier = Modifier.height(28.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text("VOLUME ${(beatVol * 100).toInt()}%", style = MaterialTheme.typography.labelSmall.copy(color = NeonPurple))
                            Slider(
                                value = beatVol,
                                onValueChange = {
                                    beatVol = it
                                    onBeatVolumeChange(it)
                                },
                                colors = SliderDefaults.colors(thumbColor = NeonPurple, activeTrackColor = NeonPurple),
                                modifier = Modifier.height(28.dp)
                            )
                        }
                    }

                    // Preset chips
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(BeatEngine.PRESETS) { preset ->
                            Surface(
                                onClick = { onApplyPreset(preset) },
                                shape = RoundedCornerShape(10.dp),
                                color = CarbonElevated,
                                border = BorderStroke(1.dp, HairlineBorder)
                            ) {
                                Text(
                                    text = "${preset.name} • ${preset.bpm}",
                                    style = MaterialTheme.typography.labelSmall.copy(color = NeonCyan),
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // 16-Step Grid
        item {
            NeonPanelCard(accentColor = NeonCyan, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("16-STEP SEQUENCER", style = MaterialTheme.typography.labelSmall.copy(color = NeonCyan))
                        Text(
                            text = if (telemetry.sequencerStep >= 0) "STEP ${telemetry.sequencerStep + 1}/16" else "STOPPED",
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = NeonGreen,
                                fontFamily = JetBrainsMonoFamily
                            )
                        )
                    }
                    val scrollState = rememberScrollState()
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(scrollState)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            val pattern = telemetry.sequencerPattern
                            val rowColors = listOf(NeonCyan, NeonCyan, NeonPurple, NeonPink, NeonGreen, NeonAmber)
                            for (r in 0 until BeatEngine.NUM_TRACKS) {
                                val padInfo = DEFAULT_DRUM_PADS[r]
                                val rowAccent = rowColors[r]
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .width(48.dp)
                                            .height(40.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(rowAccent.copy(alpha = 0.16f))
                                            .clickable { onTriggerPad(r) },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = padInfo.shortCode,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                color = rowAccent,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 9.sp
                                            )
                                        )
                                    }
                                    for (s in 0 until BeatEngine.NUM_STEPS) {
                                        val active = pattern.getOrNull(r)?.getOrNull(s) == true
                                        val isPlayhead = telemetry.sequencerStep == s
                                        val beatGroupBorder = if (s % 4 == 0) NeonCyan.copy(alpha = 0.45f) else HairlineBorder
                                        Box(
                                            modifier = Modifier
                                                .size(34.dp)
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(
                                                    when {
                                                        active && isPlayhead -> Color.White
                                                        active -> rowAccent
                                                        isPlayhead -> rowAccent.copy(alpha = 0.25f)
                                                        else -> ObsidianVoid
                                                    }
                                                )
                                                .clickable {
                                                    if (hapticsEnabled) {
                                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                    }
                                                    onToggleStep(r, s)
                                                }
                                                .let {
                                                    if (!active) it.background(Color.Transparent) else it
                                                },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Surface(
                                                color = Color.Transparent,
                                                border = BorderStroke(
                                                    width = if (isPlayhead) 2.dp else 1.dp,
                                                    color = if (isPlayhead) Color.White else beatGroupBorder
                                                ),
                                                shape = RoundedCornerShape(8.dp),
                                                modifier = Modifier.fillMaxSize()
                                            ) {}
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Saved Custom Patterns
        if (savedPatterns.isNotEmpty()) {
            item {
                Text("SAVED PATTERNS", style = MaterialTheme.typography.labelLarge.copy(color = TextSecondary))
            }
            items(savedPatterns, key = { it.id }) { pat ->
                NeonPanelCard(
                    accentColor = NeonPurple,
                    glowIntensity = 0.25f,
                    onClick = { onLoadSavedPattern(pat) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(pat.name, style = MaterialTheme.typography.titleSmall.copy(color = Color.White))
                            Text("${pat.bpm} BPM • Tap to load", style = MaterialTheme.typography.bodySmall.copy(color = TextSecondary))
                        }
                        IconButton(onClick = { onDeleteSavedPattern(pat) }) {
                            Icon(Icons.Filled.Delete, contentDescription = "Delete pattern", tint = NeonRed)
                        }
                    }
                }
            }
        }
    }
}
