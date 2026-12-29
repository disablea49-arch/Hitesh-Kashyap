package com.example

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FiberManualRecord
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.ui.DjViewModel
import com.example.ui.components.CyberStudioBackdrop
import com.example.ui.navigation.DjRoute
import com.example.ui.screens.BeatMakerScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LibraryScreen
import com.example.ui.screens.MixerScreen
import com.example.ui.screens.RecordingStudioScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.YouTubeScreen
import com.example.ui.theme.CarbonElevated
import com.example.ui.theme.CarbonPanel
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonPink
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.NeonRed
import com.example.ui.theme.ObsidianDeep
import com.example.ui.theme.RealDjXTheme
import com.example.ui.theme.TextSecondary

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            RealDjXTheme {
                RealDjXApp()
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RealDjXApp(viewModel: DjViewModel = viewModel()) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRouteStr = backStackEntry?.destination?.route ?: DjRoute.Home.route

    val telemetry by viewModel.telemetry.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val tracks by viewModel.tracks.collectAsStateWithLifecycle()
    val recentTracks by viewModel.recentTracks.collectAsStateWithLifecycle()
    val recordings by viewModel.recordings.collectAsStateWithLifecycle()
    val savedPatterns by viewModel.savedPatterns.collectAsStateWithLifecycle()
    val playbackState by viewModel.playbackState.collectAsStateWithLifecycle()
    val isExporting by viewModel.isExporting.collectAsStateWithLifecycle()
    val isAutoMixing by viewModel.isAutoMixing.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }

    // Politely request POST_NOTIFICATIONS on Android 13+ once for foreground media playback control
    val notificationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { _ -> }

    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    LaunchedEffect(Unit) {
        viewModel.messages.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    fun navigateTo(dest: DjRoute) {
        if (currentRouteStr != dest.route) {
            navController.navigate(dest.route) {
                popUpTo(DjRoute.Home.route) { saveState = true }
                launchSingleTop = true
                restoreState = true
            }
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 720.dp

        CyberStudioBackdrop(glowEnabled = settings.neonGlowEnabled) {
            Row(modifier = Modifier.fillMaxSize()) {
                if (useRail) {
                    NavigationRail(
                        containerColor = ObsidianDeep.copy(alpha = 0.96f),
                        contentColor = Color.White,
                        modifier = Modifier
                            .fillMaxHeight()
                            .windowInsetsPadding(WindowInsets.safeDrawing)
                    ) {
                        Spacer(Modifier.weight(0.2f))
                        DjRoute.entries.forEach { dest ->
                            val selected = currentRouteStr == dest.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateTo(dest) },
                                icon = {
                                    Icon(
                                        dest.icon,
                                        contentDescription = dest.label,
                                        tint = if (selected) NeonCyan else TextSecondary
                                    )
                                },
                                label = {
                                    Text(
                                        dest.label,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            color = if (selected) NeonCyan else TextSecondary
                                        )
                                    )
                                },
                                colors = NavigationRailItemDefaults.colors(
                                    indicatorColor = NeonCyan.copy(alpha = 0.16f)
                                )
                            )
                        }
                        Spacer(Modifier.weight(1f))
                    }
                }

                Scaffold(
                    containerColor = Color.Transparent,
                    contentWindowInsets = WindowInsets.safeDrawing,
                    snackbarHost = {
                        SnackbarHost(snackbarHostState) { data ->
                            Snackbar(
                                snackbarData = data,
                                containerColor = CarbonElevated,
                                contentColor = NeonCyan
                            )
                        }
                    },
                    topBar = {
                        TopAppBar(
                            colors = TopAppBarDefaults.topAppBarColors(
                                containerColor = ObsidianDeep.copy(alpha = 0.85f),
                                titleContentColor = Color.White
                            ),
                            title = {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = stringResource(R.string.brand_title),
                                        style = MaterialTheme.typography.headlineMedium.copy(
                                            color = NeonCyan,
                                            fontWeight = FontWeight.Bold
                                        )
                                    )
                                    if (telemetry.isRecording) {
                                        Spacer(Modifier.width(8.dp))
                                        Box(
                                            modifier = Modifier
                                                .size(9.dp)
                                                .clip(CircleShape)
                                                .background(NeonRed)
                                        )
                                    }
                                }
                            },
                            actions = {
                                IconButton(
                                    onClick = { navigateTo(DjRoute.YouTube) },
                                    modifier = Modifier.testTag("topbar_youtube_button")
                                ) {
                                    Icon(
                                        Icons.Filled.PlayCircle,
                                        contentDescription = stringResource(R.string.cd_open_youtube),
                                        tint = if (currentRouteStr == DjRoute.YouTube.route) NeonPink else Color.White
                                    )
                                }
                                IconButton(
                                    onClick = { navigateTo(DjRoute.Settings) },
                                    modifier = Modifier.testTag("topbar_settings_button")
                                ) {
                                    Icon(
                                        Icons.Filled.Settings,
                                        contentDescription = stringResource(R.string.cd_open_settings),
                                        tint = if (currentRouteStr == DjRoute.Settings.route) NeonCyan else Color.White
                                    )
                                }
                            }
                        )
                    },
                    bottomBar = {
                        if (!useRail) {
                            NavigationBar(
                                containerColor = ObsidianDeep.copy(alpha = 0.96f),
                                contentColor = Color.White
                            ) {
                                DjRoute.entries.filter { it.showInBottomBar }.forEach { dest ->
                                    val selected = currentRouteStr == dest.route
                                    val isRecLive = dest == DjRoute.Recording && telemetry.isRecording
                                    val tint = when {
                                        isRecLive -> NeonRed
                                        selected -> if (dest == DjRoute.Beats) NeonPurple else NeonCyan
                                        else -> TextSecondary
                                    }
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = { navigateTo(dest) },
                                        icon = {
                                            Icon(
                                                imageVector = if (isRecLive) Icons.Filled.FiberManualRecord else dest.icon,
                                                contentDescription = dest.label,
                                                tint = tint
                                            )
                                        },
                                        label = {
                                            Text(
                                                dest.label,
                                                style = MaterialTheme.typography.labelSmall.copy(color = tint),
                                                maxLines = 1
                                            )
                                        },
                                        colors = NavigationBarItemDefaults.colors(
                                            indicatorColor = CarbonPanel
                                        ),
                                        modifier = Modifier.testTag("nav_${dest.route}")
                                    )
                                }
                            }
                        }
                    },
                    modifier = Modifier.weight(1f)
                ) { innerPadding ->
                    NavHost(
                        navController = navController,
                        startDestination = DjRoute.Home.route,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        composable(DjRoute.Home.route) {
                            HomeScreen(
                                telemetry = telemetry,
                                recentTracks = recentTracks,
                                glowEnabled = settings.neonGlowEnabled,
                                onNavigate = { navigateTo(it) },
                                onToggleDeckPlay = viewModel::togglePlayPause,
                                onLoadTrack = viewModel::loadTrackToDeck
                            )
                        }
                        composable(DjRoute.Mixer.route) {
                            MixerScreen(
                                telemetry = telemetry,
                                crossfaderCurve = settings.crossfaderCurve,
                                glowEnabled = settings.neonGlowEnabled,
                                isAutoMixing = isAutoMixing,
                                onTogglePlay = viewModel::togglePlayPause,
                                onStop = viewModel::stopDeck,
                                onCue = viewModel::cueDeck,
                                onTriggerHotCue = viewModel::triggerHotCue,
                                onClearHotCue = viewModel::clearHotCue,
                                onToggleLoop = viewModel::toggleLoop,
                                onSync = viewModel::syncDeck,
                                onSeek = viewModel::seekDeck,
                                onPitchChange = viewModel::setPitch,
                                onVolumeChange = viewModel::setDeckVolume,
                                onCrossfaderChange = viewModel::setCrossfader,
                                onAutoMix = viewModel::startAutoMix,
                                onBeginScratch = viewModel::beginScratch,
                                onScratchDelta = viewModel::scratchDelta,
                                onEndScratch = viewModel::endScratch,
                                onUpdateDeckFx = viewModel::updateDeckFx,
                                onResetDeckFx = viewModel::resetDeckFx,
                                onUpdateMasterFx = viewModel::updateMasterFx,
                                onResetMasterFx = viewModel::resetMasterFx,
                                onToggleRecording = { viewModel.toggleRecording(null) },
                                onOpenLibrary = { navigateTo(DjRoute.Library) }
                            )
                        }
                        composable(DjRoute.Beats.route) {
                            BeatMakerScreen(
                                telemetry = telemetry,
                                savedPatterns = savedPatterns,
                                hapticsEnabled = settings.hapticFeedbackEnabled,
                                glowEnabled = settings.neonGlowEnabled,
                                onTriggerPad = viewModel::triggerPad,
                                onToggleSequencer = viewModel::toggleSequencer,
                                onToggleStep = viewModel::toggleSequencerStep,
                                onBpmChange = viewModel::setSequencerBpm,
                                onSwingChange = viewModel::setSequencerSwing,
                                onBeatVolumeChange = viewModel::setBeatVolume,
                                onApplyPreset = viewModel::applyBeatPreset,
                                onClearSequencer = viewModel::clearSequencer,
                                onSavePattern = viewModel::saveCurrentPattern,
                                onLoadSavedPattern = viewModel::loadSavedPattern,
                                onDeleteSavedPattern = viewModel::deleteSavedPattern
                            )
                        }
                        composable(DjRoute.Library.route) {
                            LibraryScreen(
                                tracks = tracks,
                                recentTracks = recentTracks,
                                glowEnabled = settings.neonGlowEnabled,
                                onImportAudio = viewModel::importAudioFile,
                                onLoadToDeck = { track, deck ->
                                    viewModel.loadTrackToDeck(track, deck)
                                    navigateTo(DjRoute.Mixer)
                                },
                                onDeleteTrack = viewModel::deleteTrack
                            )
                        }
                        composable(DjRoute.Recording.route) {
                            RecordingStudioScreen(
                                telemetry = telemetry,
                                recordings = recordings,
                                playbackState = playbackState,
                                isExporting = isExporting,
                                glowEnabled = settings.neonGlowEnabled,
                                onToggleRecording = viewModel::toggleRecording,
                                onPlayPause = viewModel::playOrPauseRecording,
                                onSeek = viewModel::seekRecording,
                                onDelete = viewModel::deleteRecording,
                                onExport = viewModel::exportRecording
                            )
                        }
                        composable(DjRoute.YouTube.route) {
                            YouTubeScreen(glowEnabled = settings.neonGlowEnabled)
                        }
                        composable(DjRoute.Settings.route) {
                            SettingsScreen(
                                settings = settings,
                                onLatencyChange = viewModel::setLatencyMode,
                                onCrossfaderCurveChange = viewModel::setCrossfaderCurve,
                                onScratchSensitivityChange = viewModel::setScratchSensitivity,
                                onLimiterChange = viewModel::setLimiterEnabled,
                                onAutoSyncChange = viewModel::setAutoSyncOnLoad,
                                onBackgroundPlaybackChange = viewModel::setBackgroundPlayback,
                                onNeonGlowChange = viewModel::setNeonGlowEnabled,
                                onHapticsChange = viewModel::setHapticFeedbackEnabled
                            )
                        }
                    }
                }
            }
        }
    }
}
