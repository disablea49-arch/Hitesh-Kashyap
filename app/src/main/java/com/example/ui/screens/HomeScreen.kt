package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.FiberManualRecord
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.audio.DeckId
import com.example.audio.EngineTelemetry
import com.example.data.TrackEntity
import com.example.ui.components.NeonPanelCard
import com.example.ui.components.StereoMeterStrip
import com.example.ui.components.formatTimeMs
import com.example.ui.navigation.DjRoute
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonGreen
import com.example.ui.theme.NeonPink
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.NeonRed
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.TextSecondary

@Composable
fun HomeScreen(
    telemetry: EngineTelemetry,
    recentTracks: List<TrackEntity>,
    glowEnabled: Boolean,
    onNavigate: (DjRoute) -> Unit,
    onToggleDeckPlay: (DeckId) -> Unit,
    onLoadTrack: (TrackEntity, DeckId) -> Unit
) {
    val previewPainter = if (LocalInspectionMode.current) painterResource(R.drawable.img_hero_console) else null
    val isLive = telemetry.deckA.isPlaying || telemetry.deckB.isPlaying || telemetry.isSequencerPlaying

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(top = 12.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Brand Hero Banner
        item {
            NeonPanelCard(
                accentColor = NeonCyan,
                glowIntensity = if (glowEnabled) 0.85f else 0.15f,
                cornerRadius = 24.dp,
                onClick = { onNavigate(DjRoute.Mixer) },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("hero_studio_card")
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 9.2f)
                ) {
                    AsyncImage(
                        model = R.drawable.img_hero_console,
                        contentDescription = "Real DJ X 3D Console",
                        placeholder = previewPainter,
                        error = previewPainter,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    0f to ObsidianVoid.copy(alpha = 0.25f),
                                    0.45f to ObsidianVoid.copy(alpha = 0.55f),
                                    1f to ObsidianVoid.copy(alpha = 0.94f)
                                )
                            )
                    )
                    // Status badge
                    Row(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(14.dp)
                            .clip(RoundedCornerShape(50))
                            .background(ObsidianVoid.copy(alpha = 0.78f))
                            .padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(
                                    when {
                                        telemetry.isRecording -> NeonRed
                                        isLive -> NeonGreen
                                        else -> NeonCyan
                                    }
                                )
                        )
                        Text(
                            text = when {
                                telemetry.isRecording -> "REC LIVE"
                                isLive -> "ENGINE LIVE"
                                else -> "STUDIO READY"
                            },
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                        )
                    }

                    // Bottom hero info & launch button
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .fillMaxWidth()
                            .padding(16.dp)
                    ) {
                        Text(
                            text = "REAL DJ X",
                            style = MaterialTheme.typography.displayMedium.copy(color = Color.White)
                        )
                        Text(
                            text = "Futuristic 3D Dual-Deck Console • DSP FX • Beat Studio",
                            style = MaterialTheme.typography.bodySmall.copy(color = NeonCyan.copy(alpha = 0.92f))
                        )
                        Spacer(Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            StereoMeterStrip(
                                peakL = telemetry.masterPeakL,
                                peakR = telemetry.masterPeakR,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(Modifier.width(12.dp))
                            Button(
                                onClick = { onNavigate(DjRoute.Mixer) },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = NeonCyan,
                                    contentColor = Color.Black
                                ),
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                                modifier = Modifier.testTag("launch_mixer_button")
                            ) {
                                Icon(Icons.Filled.Album, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("OPEN DECKS", style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                }
            }
        }

        // Live Dual Deck Quick Control Strip
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                QuickDeckPill(
                    label = "DECK A",
                    title = telemetry.deckA.trackTitle,
                    bpm = telemetry.deckA.effectiveBpm,
                    isPlaying = telemetry.deckA.isPlaying,
                    accent = NeonCyan,
                    onToggle = { onToggleDeckPlay(DeckId.A) },
                    onOpen = { onNavigate(DjRoute.Mixer) },
                    modifier = Modifier.weight(1f)
                )
                QuickDeckPill(
                    label = "DECK B",
                    title = telemetry.deckB.trackTitle,
                    bpm = telemetry.deckB.effectiveBpm,
                    isPlaying = telemetry.deckB.isPlaying,
                    accent = NeonPurple,
                    onToggle = { onToggleDeckPlay(DeckId.B) },
                    onOpen = { onNavigate(DjRoute.Mixer) },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Studio Modules Grid Header
        item {
            Text(
                text = "STUDIO CONSOLES",
                style = MaterialTheme.typography.labelLarge.copy(color = TextSecondary)
            )
        }

        // 2x3 Module Hub Cards
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    HubTile(
                        title = "3D DJ Mixer",
                        subtitle = "Dual Decks & FX",
                        icon = Icons.Filled.Tune,
                        accent = NeonCyan,
                        glowEnabled = glowEnabled,
                        testTag = "tile_mixer",
                        onClick = { onNavigate(DjRoute.Mixer) },
                        modifier = Modifier.weight(1f)
                    )
                    HubTile(
                        title = "Beat Maker",
                        subtitle = "Pads & Sequencer",
                        icon = Icons.Filled.GridView,
                        accent = NeonPurple,
                        glowEnabled = glowEnabled,
                        testTag = "tile_beats",
                        onClick = { onNavigate(DjRoute.Beats) },
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    HubTile(
                        title = "Music Library",
                        subtitle = "MP3 / WAV / AAC",
                        icon = Icons.Filled.LibraryMusic,
                        accent = NeonGreen,
                        glowEnabled = glowEnabled,
                        testTag = "tile_library",
                        onClick = { onNavigate(DjRoute.Library) },
                        modifier = Modifier.weight(1f)
                    )
                    HubTile(
                        title = "Recording Studio",
                        subtitle = "Record & Export",
                        icon = Icons.Filled.FiberManualRecord,
                        accent = NeonRed,
                        glowEnabled = glowEnabled,
                        testTag = "tile_record",
                        onClick = { onNavigate(DjRoute.Recording) },
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    HubTile(
                        title = "YouTube",
                        subtitle = "Official Player",
                        icon = Icons.Filled.PlayCircle,
                        accent = NeonPink,
                        glowEnabled = glowEnabled,
                        testTag = "tile_youtube",
                        onClick = { onNavigate(DjRoute.YouTube) },
                        modifier = Modifier.weight(1f)
                    )
                    HubTile(
                        title = "Settings",
                        subtitle = "Audio & Latency",
                        icon = Icons.Filled.Settings,
                        accent = NeonCyan,
                        glowEnabled = glowEnabled,
                        testTag = "tile_settings",
                        onClick = { onNavigate(DjRoute.Settings) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Recently Played Section
        if (recentTracks.isNotEmpty()) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "RECENTLY PLAYED",
                        style = MaterialTheme.typography.labelLarge.copy(color = TextSecondary)
                    )
                    Text(
                        text = "View All",
                        style = MaterialTheme.typography.labelMedium.copy(color = NeonCyan),
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onNavigate(DjRoute.Library) }
                            .padding(horizontal = 8.dp, vertical = 6.dp)
                    )
                }
            }
            item {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(recentTracks, key = { it.id }) { track ->
                        NeonPanelCard(
                            accentColor = if (track.isBuiltIn) NeonCyan else NeonPurple,
                            glowIntensity = if (glowEnabled) 0.4f else 0.1f,
                            modifier = Modifier.width(205.dp)
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = "${track.bpm.toInt()} BPM",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            color = NeonCyan,
                                            fontFamily = JetBrainsMonoFamily
                                        )
                                    )
                                    Text(
                                        text = track.format,
                                        style = MaterialTheme.typography.labelSmall.copy(color = TextSecondary)
                                    )
                                }
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = track.title,
                                    style = MaterialTheme.typography.titleSmall.copy(color = Color.White),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${track.artist} • ${formatTimeMs(track.durationMs)}",
                                    style = MaterialTheme.typography.bodySmall.copy(color = TextSecondary),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(Modifier.height(10.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Surface(
                                        onClick = {
                                            onLoadTrack(track, DeckId.A)
                                            onNavigate(DjRoute.Mixer)
                                        },
                                        shape = RoundedCornerShape(8.dp),
                                        color = NeonCyan.copy(alpha = 0.18f),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Box(
                                            modifier = Modifier.padding(vertical = 8.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text("LOAD A", style = MaterialTheme.typography.labelSmall.copy(color = NeonCyan, fontWeight = FontWeight.Bold))
                                        }
                                    }
                                    Surface(
                                        onClick = {
                                            onLoadTrack(track, DeckId.B)
                                            onNavigate(DjRoute.Mixer)
                                        },
                                        shape = RoundedCornerShape(8.dp),
                                        color = NeonPurple.copy(alpha = 0.22f),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Box(
                                            modifier = Modifier.padding(vertical = 8.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text("LOAD B", style = MaterialTheme.typography.labelSmall.copy(color = NeonPurple, fontWeight = FontWeight.Bold))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickDeckPill(
    label: String,
    title: String,
    bpm: Float,
    isPlaying: Boolean,
    accent: Color,
    onToggle: () -> Unit,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier
) {
    NeonPanelCard(
        accentColor = accent,
        glowIntensity = if (isPlaying) 0.9f else 0.25f,
        onClick = onOpen,
        modifier = modifier
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "$label • ${"%.0f".format(bpm)}",
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = accent,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp
                    )
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodySmall.copy(color = Color.White),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(
                onClick = onToggle,
                modifier = Modifier.testTag("home_toggle_${label.lowercase().replace(" ", "_")}")
            ) {
                Icon(
                    imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                    contentDescription = if (isPlaying) "Pause $label" else "Play $label",
                    tint = accent,
                    modifier = Modifier.size(24.dp)
                )
            }
        }
    }
}

@Composable
private fun HubTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    glowEnabled: Boolean,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    NeonPanelCard(
        accentColor = accent,
        glowIntensity = if (glowEnabled) 0.65f else 0.15f,
        cornerRadius = 18.dp,
        onClick = onClick,
        modifier = modifier.testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(accent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(24.dp)
                )
            }
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall.copy(color = TextSecondary),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
