package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.FiberManualRecord
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.audio.EngineTelemetry
import com.example.data.RecordingEntity
import com.example.ui.RecordingPlaybackState
import com.example.ui.components.NeonPanelCard
import com.example.ui.components.StereoMeterStrip
import com.example.ui.components.formatFileSize
import com.example.ui.components.formatTimeMs
import com.example.ui.theme.CarbonElevated
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonGreen
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.NeonRed
import com.example.ui.theme.TextSecondary
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun RecordingStudioScreen(
    telemetry: EngineTelemetry,
    recordings: List<RecordingEntity>,
    playbackState: RecordingPlaybackState,
    isExporting: Boolean,
    glowEnabled: Boolean,
    onToggleRecording: (String?) -> Unit,
    onPlayPause: (RecordingEntity) -> Unit,
    onSeek: (Int) -> Unit,
    onDelete: (RecordingEntity) -> Unit,
    onExport: (RecordingEntity, Boolean, Boolean) -> Unit
) {
    var mixName by remember { mutableStateOf("") }
    var exportTarget by remember { mutableStateOf<RecordingEntity?>(null) }

    exportTarget?.let { rec ->
        AlertDialog(
            onDismissRequest = { exportTarget = null },
            containerColor = CarbonElevated,
            title = { Text("Export '${rec.title}'", color = Color.White) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Choose output format and destination. Save directly to Music/RealDJX or share via another app.",
                        style = MaterialTheme.typography.bodySmall.copy(color = TextSecondary)
                    )
                    Button(
                        onClick = { onExport(rec, false, true); exportTarget = null },
                        colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = Color.Black),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Save Lossless WAV to Music")
                    }
                    Button(
                        onClick = { onExport(rec, true, true); exportTarget = null },
                        colors = ButtonDefaults.buttonColors(containerColor = NeonPurple, contentColor = Color.White),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Export AAC (.m4a) to Music")
                    }
                    Button(
                        onClick = { onExport(rec, true, false); exportTarget = null },
                        colors = ButtonDefaults.buttonColors(containerColor = NeonGreen, contentColor = Color.Black),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Share AAC (.m4a)")
                    }
                    TextButton(
                        onClick = { onExport(rec, false, false); exportTarget = null },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Share Raw WAV", color = NeonCyan)
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { exportTarget = null }) { Text("CLOSE", color = TextSecondary) }
            }
        )
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(top = 12.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column {
                Text("RECORDING STUDIO", style = MaterialTheme.typography.headlineMedium.copy(color = Color.White))
                Text(
                    text = "Lossless 44.1 kHz Stereo Master Bus Capture",
                    style = MaterialTheme.typography.bodySmall.copy(color = TextSecondary)
                )
            }
        }

        // Master Recorder Deck Card
        item {
            NeonPanelCard(
                accentColor = if (telemetry.isRecording) NeonRed else NeonCyan,
                glowIntensity = if (telemetry.isRecording) 0.95f else if (glowEnabled) 0.45f else 0.15f,
                cornerRadius = 22.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    if (!telemetry.isRecording) {
                        OutlinedTextField(
                            value = mixName,
                            onValueChange = { mixName = it },
                            label = { Text("Optional Mix Title") },
                            placeholder = { Text("e.g. Midnight Cyber Set") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    } else {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(12.dp)
                                    .clip(CircleShape)
                                    .background(NeonRed)
                            )
                            Text(
                                text = "RECORDING LIVE MIX",
                                style = MaterialTheme.typography.labelLarge.copy(color = NeonRed)
                            )
                        }
                    }

                    // Digital Timecode Display
                    Text(
                        text = formatTimeMs(telemetry.recordingElapsedMs),
                        style = MaterialTheme.typography.displayLarge.copy(
                            color = if (telemetry.isRecording) NeonRed else Color.White,
                            fontFamily = JetBrainsMonoFamily
                        )
                    )

                    StereoMeterStrip(
                        peakL = telemetry.masterPeakL,
                        peakR = telemetry.masterPeakR,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Button(
                        onClick = {
                            onToggleRecording(mixName.trim().takeIf { it.isNotEmpty() })
                            if (telemetry.isRecording) mixName = ""
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (telemetry.isRecording) Color.White else NeonRed,
                            contentColor = Color.Black
                        ),
                        shape = RoundedCornerShape(16.dp),
                        contentPadding = PaddingValues(horizontal = 28.dp, vertical = 14.dp),
                        modifier = Modifier.testTag("studio_record_toggle_button")
                    ) {
                        Icon(
                            imageVector = if (telemetry.isRecording) Icons.Filled.Stop else Icons.Filled.FiberManualRecord,
                            contentDescription = null,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (telemetry.isRecording) "STOP & SAVE MIX" else "START RECORDING",
                            style = MaterialTheme.typography.labelLarge
                        )
                    }

                    Text(
                        text = "Records Deck A + Deck B + Beat Maker + DSP FX directly from the master bus with zero mic noise.",
                        style = MaterialTheme.typography.bodySmall.copy(color = TextSecondary)
                    )
                }
            }
        }

        if (isExporting) {
            item {
                NeonPanelCard(accentColor = NeonPurple, modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), color = NeonPurple, strokeWidth = 2.dp)
                        Text("Encoding audio export...", style = MaterialTheme.typography.bodyMedium.copy(color = Color.White))
                    }
                }
            }
        }

        item {
            Text(
                text = "SAVED MIXES (${recordings.size})",
                style = MaterialTheme.typography.labelLarge.copy(color = TextSecondary)
            )
        }

        if (recordings.isEmpty()) {
            item {
                NeonPanelCard(accentColor = HairlineBorder, modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Filled.GraphicEq, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(44.dp))
                        Text("No Recordings Yet", style = MaterialTheme.typography.titleMedium.copy(color = Color.White))
                        Text(
                            text = stringResource(R.string.empty_recordings_hint),
                            style = MaterialTheme.typography.bodySmall.copy(color = TextSecondary)
                        )
                    }
                }
            }
        } else {
            items(recordings, key = { it.id }) { rec ->
                val isCurrent = playbackState.playingId == rec.id
                val isPlaying = isCurrent && playbackState.isPlaying
                val dateLabel = remember(rec.createdAt) {
                    SimpleDateFormat("MMM d • HH:mm", Locale.US).format(Date(rec.createdAt))
                }
                NeonPanelCard(
                    accentColor = if (isCurrent) NeonGreen else NeonCyan,
                    glowIntensity = if (isPlaying) 0.7f else 0.25f,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                onClick = { onPlayPause(rec) },
                                shape = CircleShape,
                                color = if (isPlaying) NeonGreen else NeonCyan.copy(alpha = 0.2f),
                                border = BorderStroke(1.dp, if (isPlaying) NeonGreen else NeonCyan),
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("play_recording_${rec.id}")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                        contentDescription = if (isPlaying) "Pause recording" else "Play recording",
                                        tint = if (isPlaying) Color.Black else NeonCyan,
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = rec.title,
                                    style = MaterialTheme.typography.titleSmall.copy(color = Color.White),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${rec.format} • ${formatTimeMs(rec.durationMs)} • ${formatFileSize(rec.sizeBytes)} • $dateLabel",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        color = TextSecondary,
                                        fontFamily = JetBrainsMonoFamily
                                    )
                                )
                            }
                            IconButton(onClick = { exportTarget = rec }) {
                                Icon(Icons.Filled.Share, contentDescription = "Export recording", tint = NeonPurple)
                            }
                            IconButton(onClick = { onDelete(rec) }) {
                                Icon(Icons.Filled.Delete, contentDescription = "Delete recording", tint = NeonRed)
                            }
                        }

                        if (isCurrent) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    formatTimeMs(playbackState.positionMs.toLong()),
                                    style = MaterialTheme.typography.labelSmall.copy(color = NeonGreen, fontFamily = JetBrainsMonoFamily)
                                )
                                Slider(
                                    value = playbackState.positionMs.toFloat(),
                                    onValueChange = { onSeek(it.toInt()) },
                                    valueRange = 0f..playbackState.durationMs.toFloat().coerceAtLeast(1f),
                                    colors = SliderDefaults.colors(thumbColor = NeonGreen, activeTrackColor = NeonGreen),
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(horizontal = 6.dp)
                                        .height(26.dp)
                                )
                                Text(
                                    formatTimeMs(playbackState.durationMs.toLong()),
                                    style = MaterialTheme.typography.labelSmall.copy(color = TextSecondary, fontFamily = JetBrainsMonoFamily)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
