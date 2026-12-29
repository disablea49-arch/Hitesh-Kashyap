package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.audio.CrossfaderCurve
import com.example.audio.LatencyMode
import com.example.data.DjSettings
import com.example.ui.components.NeonPanelCard
import com.example.ui.theme.CarbonElevated
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonGreen
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.TextSecondary

@Composable
fun SettingsScreen(
    settings: DjSettings,
    onLatencyChange: (LatencyMode) -> Unit,
    onCrossfaderCurveChange: (CrossfaderCurve) -> Unit,
    onScratchSensitivityChange: (Float) -> Unit,
    onLimiterChange: (Boolean) -> Unit,
    onAutoSyncChange: (Boolean) -> Unit,
    onBackgroundPlaybackChange: (Boolean) -> Unit,
    onNeonGlowChange: (Boolean) -> Unit,
    onHapticsChange: (Boolean) -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(top = 12.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column {
                Text("SETTINGS", style = MaterialTheme.typography.headlineMedium.copy(color = Color.White))
                Text(
                    text = "Audio Engine • Latency • Console Feel",
                    style = MaterialTheme.typography.bodySmall.copy(color = TextSecondary)
                )
            }
        }

        // Low-Latency Audio Buffer Mode
        item {
            NeonPanelCard(accentColor = NeonCyan, glowIntensity = if (settings.neonGlowEnabled) 0.45f else 0.12f, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("AUDIO BUFFER / LATENCY", style = MaterialTheme.typography.labelLarge.copy(color = NeonCyan))
                    Text(
                        text = "Smaller buffers give faster scratch and drum-pad response. Increase if you hear crackles.",
                        style = MaterialTheme.typography.bodySmall.copy(color = TextSecondary)
                    )
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        LatencyMode.entries.forEach { mode ->
                            val selected = settings.latencyMode == mode
                            Surface(
                                onClick = { onLatencyChange(mode) },
                                shape = RoundedCornerShape(10.dp),
                                color = if (selected) NeonCyan.copy(alpha = 0.22f) else CarbonElevated,
                                border = BorderStroke(1.dp, if (selected) NeonCyan else HairlineBorder),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(52.dp)
                                    .testTag("latency_${mode.name.lowercase()}")
                            ) {
                                Column(
                                    verticalArrangement = Arrangement.Center,
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier.padding(4.dp)
                                ) {
                                    Text(
                                        text = mode.label.substringBefore(" "),
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            color = if (selected) NeonCyan else Color.White,
                                            fontWeight = FontWeight.Bold
                                        )
                                    )
                                    Text(
                                        text = "${mode.framesPerBuffer} smp",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            color = TextSecondary,
                                            fontFamily = JetBrainsMonoFamily
                                        )
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Crossfader Curve
        item {
            NeonPanelCard(accentColor = NeonPurple, glowIntensity = if (settings.neonGlowEnabled) 0.4f else 0.12f, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("CROSSFADER CURVE", style = MaterialTheme.typography.labelLarge.copy(color = NeonPurple))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CrossfaderCurve.entries.forEach { curve ->
                            val selected = settings.crossfaderCurve == curve
                            Surface(
                                onClick = { onCrossfaderCurveChange(curve) },
                                shape = RoundedCornerShape(10.dp),
                                color = if (selected) NeonPurple.copy(alpha = 0.26f) else CarbonElevated,
                                border = BorderStroke(1.dp, if (selected) NeonPurple else HairlineBorder),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("curve_${curve.name.lowercase()}")
                            ) {
                                Column(
                                    verticalArrangement = Arrangement.Center,
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = curve.label,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            color = if (selected) Color.White else TextSecondary,
                                            fontWeight = FontWeight.Bold
                                        )
                                    )
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(4.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("SCRATCH SENSITIVITY", style = MaterialTheme.typography.labelSmall.copy(color = Color.White))
                        Text(
                            text = "%.2fx".format(settings.scratchSensitivity),
                            style = MaterialTheme.typography.labelSmall.copy(color = NeonPurple, fontFamily = JetBrainsMonoFamily)
                        )
                    }
                    Slider(
                        value = settings.scratchSensitivity,
                        onValueChange = onScratchSensitivityChange,
                        valueRange = 0.5f..2.0f,
                        colors = SliderDefaults.colors(thumbColor = NeonPurple, activeTrackColor = NeonPurple)
                    )
                }
            }
        }

        // Engine & UI Toggles
        item {
            NeonPanelCard(accentColor = NeonGreen, glowIntensity = if (settings.neonGlowEnabled) 0.35f else 0.1f, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("ENGINE & CONSOLE", style = MaterialTheme.typography.labelLarge.copy(color = NeonGreen))
                    SettingSwitchRow(
                        title = "Master Limiter (Anti-Clip)",
                        subtitle = "Soft-saturates peaks so loud mixes never distort",
                        checked = settings.limiterEnabled,
                        onCheckedChange = onLimiterChange,
                        testTag = "switch_limiter"
                    )
                    SettingSwitchRow(
                        title = "Auto-Sync BPM on Load",
                        subtitle = "Automatically tempo-match newly loaded tracks",
                        checked = settings.autoSyncOnLoad,
                        onCheckedChange = onAutoSyncChange,
                        testTag = "switch_autosync"
                    )
                    SettingSwitchRow(
                        title = "Background Audio Playback",
                        subtitle = "Keep live mixing active via media foreground service",
                        checked = settings.backgroundPlayback,
                        onCheckedChange = onBackgroundPlaybackChange,
                        testTag = "switch_bg_playback"
                    )
                    SettingSwitchRow(
                        title = "Cyberpunk Neon Glow",
                        subtitle = "Enable ambient nightclub glow & animated halos",
                        checked = settings.neonGlowEnabled,
                        onCheckedChange = onNeonGlowChange,
                        testTag = "switch_neon_glow"
                    )
                    SettingSwitchRow(
                        title = "Pad & Step Haptics",
                        subtitle = "Crisp tactile vibration on drum pads and sequencer",
                        checked = settings.hapticFeedbackEnabled,
                        onCheckedChange = onHapticsChange,
                        testTag = "switch_haptics"
                    )
                }
            }
        }

        // About Info
        item {
            NeonPanelCard(accentColor = HairlineBorder, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("REAL DJ X • v1.0", style = MaterialTheme.typography.labelLarge.copy(color = NeonCyan))
                    Text(
                        text = "44.1 kHz Stereo Low-Latency DSP Engine • Offline MP3/WAV/AAC Decoding • Lossless WAV & AAC Export • Policy-Compliant YouTube Player",
                        style = MaterialTheme.typography.bodySmall.copy(color = TextSecondary)
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall.copy(color = Color.White))
            Text(subtitle, style = MaterialTheme.typography.bodySmall.copy(color = TextSecondary))
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.Black,
                checkedTrackColor = NeonCyan
            ),
            modifier = Modifier.testTag(testTag)
        )
    }
}
