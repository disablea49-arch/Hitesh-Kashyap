package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import com.example.audio.DeckId
import com.example.data.TrackEntity
import com.example.ui.components.NeonPanelCard
import com.example.ui.components.formatTimeMs
import com.example.ui.theme.CarbonElevated
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonGreen
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.NeonRed
import com.example.ui.theme.TextSecondary

@Composable
fun LibraryScreen(
    tracks: List<TrackEntity>,
    recentTracks: List<TrackEntity>,
    glowEnabled: Boolean,
    onImportAudio: (Uri) -> Unit,
    onLoadToDeck: (TrackEntity, DeckId) -> Unit,
    onDeleteTrack: (TrackEntity) -> Unit
) {
    var query by remember { mutableStateOf("") }
    var filterIndex by remember { mutableIntStateOf(0) } // 0=All, 1=Built-In, 2=Imported, 3=Recent

    // Zero-permission SAF audio document picker (supports MP3, WAV, AAC/M4A)
    val audioPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            onImportAudio(uri)
        }
    }

    val displayed = remember(tracks, recentTracks, query, filterIndex) {
        val base = when (filterIndex) {
            1 -> tracks.filter { it.isBuiltIn }
            2 -> tracks.filter { !it.isBuiltIn }
            3 -> recentTracks
            else -> tracks
        }
        val q = query.trim()
        if (q.isEmpty()) base else base.filter {
            it.title.contains(q, ignoreCase = true) ||
                it.artist.contains(q, ignoreCase = true) ||
                it.format.contains(q, ignoreCase = true)
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(top = 12.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Header & Import CTA
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("MUSIC LIBRARY", style = MaterialTheme.typography.headlineMedium.copy(color = Color.White))
                    Text(
                        text = "Offline MP3 • WAV • AAC Audio Import",
                        style = MaterialTheme.typography.bodySmall.copy(color = TextSecondary)
                    )
                }
                Button(
                    onClick = {
                        audioPicker.launch(
                            arrayOf("audio/mpeg", "audio/wav", "audio/x-wav", "audio/aac", "audio/mp4", "audio/*")
                        )
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = NeonGreen, contentColor = Color.Black),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.testTag("import_audio_button")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("IMPORT", style = MaterialTheme.typography.labelLarge)
                }
            }
        }

        // Search Input
        item {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Search tracks, artists, format...") },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, tint = NeonCyan) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = NeonCyan,
                    unfocusedBorderColor = HairlineBorder,
                    focusedContainerColor = CarbonElevated.copy(alpha = 0.7f),
                    unfocusedContainerColor = CarbonElevated.copy(alpha = 0.5f)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("library_search_input")
            )
        }

        // Filter Chips
        item {
            val labels = listOf("All", "Studio Built-In", "Imported", "Recent")
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(labels.size) { idx ->
                    FilterChip(
                        selected = filterIndex == idx,
                        onClick = { filterIndex = idx },
                        label = { Text(labels[idx]) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = NeonCyan.copy(alpha = 0.2f),
                            selectedLabelColor = NeonCyan
                        )
                    )
                }
            }
        }

        if (displayed.isEmpty()) {
            item {
                NeonPanelCard(accentColor = HairlineBorder, modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Filled.LibraryMusic, contentDescription = null, tint = NeonGreen, modifier = Modifier.size(44.dp))
                        Text("No Tracks Found", style = MaterialTheme.typography.titleMedium.copy(color = Color.White))
                        Text(
                            text = stringResource(R.string.import_audio_hint),
                            style = MaterialTheme.typography.bodySmall.copy(color = TextSecondary)
                        )
                    }
                }
            }
        } else {
            items(displayed, key = { it.id }) { track ->
                NeonPanelCard(
                    accentColor = if (track.isBuiltIn) NeonCyan else NeonPurple,
                    glowIntensity = if (glowEnabled) 0.3f else 0.1f,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background((if (track.isBuiltIn) NeonCyan else NeonPurple).copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Filled.MusicNote,
                                contentDescription = null,
                                tint = if (track.isBuiltIn) NeonCyan else NeonPurple
                            )
                        }
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = track.title,
                                style = MaterialTheme.typography.titleSmall.copy(color = Color.White),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${track.artist} • ${track.format} • ${track.bpm.toInt()} BPM • ${formatTimeMs(track.durationMs)}",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = TextSecondary,
                                    fontFamily = JetBrainsMonoFamily
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(Modifier.width(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            Surface(
                                onClick = { onLoadToDeck(track, DeckId.A) },
                                shape = RoundedCornerShape(10.dp),
                                color = NeonCyan.copy(alpha = 0.2f),
                                border = BorderStroke(1.dp, NeonCyan),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("load_a_${track.id}")
                            ) {
                                Box(
                                    modifier = Modifier.padding(horizontal = 12.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text("A", style = MaterialTheme.typography.labelLarge.copy(color = NeonCyan))
                                }
                            }
                            Surface(
                                onClick = { onLoadToDeck(track, DeckId.B) },
                                shape = RoundedCornerShape(10.dp),
                                color = NeonPurple.copy(alpha = 0.22f),
                                border = BorderStroke(1.dp, NeonPurple),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("load_b_${track.id}")
                            ) {
                                Box(
                                    modifier = Modifier.padding(horizontal = 12.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text("B", style = MaterialTheme.typography.labelLarge.copy(color = NeonPurple))
                                }
                            }
                            if (!track.isBuiltIn) {
                                IconButton(onClick = { onDeleteTrack(track) }) {
                                    Icon(Icons.Filled.Delete, contentDescription = "Remove track", tint = NeonRed)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
