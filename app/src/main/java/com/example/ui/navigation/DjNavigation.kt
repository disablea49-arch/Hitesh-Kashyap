package com.example.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FiberManualRecord
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Tune
import androidx.compose.ui.graphics.vector.ImageVector

enum class DjRoute(
    val route: String,
    val label: String,
    val icon: ImageVector,
    val showInBottomBar: Boolean = true
) {
    Home("home", "Studio", Icons.Filled.Home, true),
    Mixer("mixer", "Mixer", Icons.Filled.Tune, true),
    Beats("beats", "Beats", Icons.Filled.GridView, true),
    Library("library", "Library", Icons.Filled.LibraryMusic, true),
    Recording("recording", "Record", Icons.Filled.FiberManualRecord, true),
    YouTube("youtube", "YouTube", Icons.Filled.PlayCircle, false),
    Settings("settings", "Settings", Icons.Filled.Settings, false)
}
