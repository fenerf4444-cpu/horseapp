package com.example

import android.os.Bundle
import android.view.KeyEvent
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.domain.LightingMode
import com.example.domain.SurfaceType
import com.example.domain.TrackCondition
import com.example.ui.arena.Arena3DWebView
import com.example.ui.arena.ArenaCameraMode
import com.example.ui.components.ClayLaunchSplashOverlay
import com.example.ui.components.LocalHazeState
import com.example.ui.screens.CareerScreen
import com.example.ui.screens.HippodromeSelectScreen
import com.example.ui.screens.LiveRaceScreen
import com.example.ui.screens.LobbyScreen
import com.example.ui.screens.MountSelectionScreen
import com.example.ui.screens.RaceListScreen
import com.example.ui.screens.ResultsScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.StartGateScreen
import com.example.ui.theme.DerbiArenaTheme
import com.example.viewmodel.DerbiViewModel
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withTimeoutOrNull

object DerbiRoutes {
    const val LOBBY = "lobby"
    const val HIPPODROMES = "hippodromes"
    const val RACES = "races"
    const val MOUNTS = "mounts"
    const val START_GATE = "start_gate"
    const val LIVE_RACE = "live_race"
    const val RESULTS = "results"
    const val CAREER = "career"
    const val SETTINGS = "settings"
}

class MainActivity : ComponentActivity() {

    private val viewModel: DerbiViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        configureAppCheck(this, intent)
        enableEdgeToEdge()
        setContent {
            val state by viewModel.uiState.collectAsStateWithLifecycle()
            val subtitle by viewModel.soundEngine.subtitleText.collectAsStateWithLifecycle()
            val ttsReady by viewModel.soundEngine.ttsTurkishAvailable.collectAsStateWithLifecycle()
            val isMuted by viewModel.soundEngine.isMuted.collectAsStateWithLifecycle()
            val loadedAudioSummary by viewModel.soundEngine.loadedAssetSummary.collectAsStateWithLifecycle()

            DerbiArenaTheme(largeTextMode = state.settings.largeTextMode) {
                DerbiAppRoot(
                    viewModel = viewModel,
                    subtitleText = subtitle,
                    ttsTurkishAvailable = ttsReady,
                    isMuted = isMuted,
                    loadedAudioSummary = loadedAudioSummary,
                    onKeepScreenOnChanged = { keepOn ->
                        if (keepOn) {
                            window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                        } else {
                            window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                        }
                    }
                )
            }
        }
    }

    override fun onPause() {
        super.onPause()
        // Safely pause active race simulation, release held inputs, and stop speech when app enters background
        viewModel.resetRaceInputs()
        if (viewModel.uiState.value.liveSnapshot?.isFinished == false) {
            viewModel.setRacePaused(true)
            viewModel.soundEngine.stopSpeech()
        }
        viewModel.soundEngine.stopRaceAudioLoops()
        viewModel.soundEngine.pauseMenuMusic()
    }

    override fun onResume() {
        super.onResume()
        viewModel.refreshMenuMusicOnResume()
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        val snap = viewModel.uiState.value.liveSnapshot
        val isInitialPress = (event?.repeatCount ?: 0) == 0
        if (snap != null && !snap.isFinished && !viewModel.uiState.value.isRacePaused) {
            when (keyCode) {
                KeyEvent.KEYCODE_W, KeyEvent.KEYCODE_SPACE, KeyEvent.KEYCODE_DPAD_UP -> {
                    viewModel.setAccelerating(true)
                    return true
                }
                KeyEvent.KEYCODE_S, KeyEvent.KEYCODE_DPAD_DOWN -> {
                    viewModel.setReinsHeld(true)
                    return true
                }
                // -1 shifts lateralN inward toward rail (screen LEFT); +1 shifts lateralN outward (screen RIGHT)
                KeyEvent.KEYCODE_A, KeyEvent.KEYCODE_DPAD_LEFT -> {
                    if (isInitialPress) viewModel.shiftLane(-1)
                    viewModel.setSteerHold(-1)
                    return true
                }
                KeyEvent.KEYCODE_D, KeyEvent.KEYCODE_DPAD_RIGHT -> {
                    if (isInitialPress) viewModel.shiftLane(1)
                    viewModel.setSteerHold(1)
                    return true
                }
                KeyEvent.KEYCODE_SHIFT_LEFT, KeyEvent.KEYCODE_SHIFT_RIGHT, KeyEvent.KEYCODE_F -> {
                    if (isInitialPress) viewModel.triggerWhip(1.0f)
                    return true
                }
                KeyEvent.KEYCODE_E, KeyEvent.KEYCODE_R, KeyEvent.KEYCODE_ENTER -> {
                    if (isInitialPress) viewModel.triggerRhythmTap()
                    return true
                }
                KeyEvent.KEYCODE_Q -> {
                    if (isInitialPress) viewModel.tapReinsRhythm()
                    return true
                }
                KeyEvent.KEYCODE_1 -> {
                    if (isInitialPress) viewModel.setCameraMode(ArenaCameraMode.CHASE)
                    return true
                }
                KeyEvent.KEYCODE_2 -> {
                    if (isInitialPress) viewModel.setCameraMode(ArenaCameraMode.JOCKEY_FPV)
                    return true
                }
                KeyEvent.KEYCODE_3 -> {
                    if (isInitialPress) viewModel.setCameraMode(ArenaCameraMode.CHASE_WIDE)
                    return true
                }
                KeyEvent.KEYCODE_4 -> {
                    if (isInitialPress) viewModel.setCameraMode(ArenaCameraMode.TV_BROADCAST)
                    return true
                }
                KeyEvent.KEYCODE_5 -> {
                    if (isInitialPress) viewModel.setCameraMode(ArenaCameraMode.HELICAM)
                    return true
                }
                KeyEvent.KEYCODE_6 -> {
                    if (isInitialPress) viewModel.setCameraMode(ArenaCameraMode.ORBIT_360)
                    return true
                }
                KeyEvent.KEYCODE_T -> {
                    if (isInitialPress) viewModel.toggleTuneOverlay()
                    return true
                }
                KeyEvent.KEYCODE_C -> {
                    if (isInitialPress) viewModel.cycleCameraMode()
                    return true
                }
                KeyEvent.KEYCODE_ESCAPE -> {
                    if (isInitialPress) viewModel.setRacePaused(true)
                    return true
                }
            }
        }
        return super.onKeyDown(keyCode, event)
    }

    override fun onKeyUp(keyCode: Int, event: KeyEvent?): Boolean {
        when (keyCode) {
            KeyEvent.KEYCODE_W, KeyEvent.KEYCODE_SPACE, KeyEvent.KEYCODE_DPAD_UP -> {
                viewModel.setAccelerating(false)
                return true
            }
            KeyEvent.KEYCODE_S, KeyEvent.KEYCODE_DPAD_DOWN -> {
                viewModel.setReinsHeld(false)
                return true
            }
            KeyEvent.KEYCODE_A, KeyEvent.KEYCODE_DPAD_LEFT,
            KeyEvent.KEYCODE_D, KeyEvent.KEYCODE_DPAD_RIGHT -> {
                viewModel.setSteerHold(0)
                return true
            }
        }
        return super.onKeyUp(keyCode, event)
    }
}

@Composable
private fun DerbiAppRoot(
    viewModel: DerbiViewModel,
    subtitleText: String?,
    ttsTurkishAvailable: Boolean,
    isMuted: Boolean,
    loadedAudioSummary: String,
    onKeepScreenOnChanged: (Boolean) -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: DerbiRoutes.LOBBY
    val hazeState = rememberHazeState()
    var showLaunchSplash by rememberSaveable { mutableStateOf(true) }

    // Ambient 3D motion phase for lobby & showcase camera orbit (paused during live race/results to save frame budget)
    var ambientPhase by remember { mutableFloatStateOf(0f) }
    val ambientOrbitActive = !showLaunchSplash &&
        currentRoute != DerbiRoutes.LIVE_RACE &&
        currentRoute != DerbiRoutes.RESULTS &&
        !state.settings.reducedMotion
    LaunchedEffect(ambientOrbitActive) {
        while (isActive && ambientOrbitActive) {
            delay(33L)
            ambientPhase += 0.033f
        }
    }

    // Keep screen on during live race if enabled
    DisposableEffect(currentRoute, state.settings.keepScreenOn) {
        val activeRace = currentRoute == DerbiRoutes.LIVE_RACE || currentRoute == DerbiRoutes.START_GATE
        onKeepScreenOnChanged(activeRace && state.settings.keepScreenOn)
        onDispose { onKeepScreenOnChanged(false) }
    }

    // Control menu music across routes & audio settings
    LaunchedEffect(
        currentRoute,
        state.settings.menuMusicEnabled,
        state.settings.menuMusicVolume,
        isMuted
    ) {
        val inRaceActive = currentRoute == DerbiRoutes.START_GATE || currentRoute == DerbiRoutes.LIVE_RACE
        viewModel.onRouteChanged(inRaceActive)
    }

    // Navigate automatically to Results after post-race horse close-up cool-down & closing broadcaster verdict finish cleanly
    val snap = state.liveSnapshot
    LaunchedEffect(snap?.isFinished, currentRoute) {
        if (currentRoute == DerbiRoutes.LIVE_RACE && snap?.isFinished == true) {
            withTimeoutOrNull(4200L) {
                while (viewModel.soundEngine.isAnnouncerBusy.value) {
                    delay(120L)
                }
            }
            delay(450L)
            navController.navigate(DerbiRoutes.RESULTS) {
                popUpTo(DerbiRoutes.LIVE_RACE) { inclusive = true }
            }
        }
    }

    val camMode = when (currentRoute) {
        DerbiRoutes.START_GATE -> ArenaCameraMode.START_GATE
        DerbiRoutes.LIVE_RACE -> state.selectedCameraMode
        DerbiRoutes.RESULTS -> ArenaCameraMode.PODIUM
        else -> ArenaCameraMode.LOBBY_AMBIENT
    }

    val inRaceContext = currentRoute == DerbiRoutes.START_GATE ||
        currentRoute == DerbiRoutes.LIVE_RACE ||
        currentRoute == DerbiRoutes.RESULTS ||
        currentRoute == DerbiRoutes.MOUNTS

    val activeSurface = if (inRaceContext) {
        state.selectedRace?.surface ?: state.lobbyShowcaseSurface
    } else {
        state.lobbyShowcaseSurface
    }
    val activeCond = if (inRaceContext) {
        snap?.trackCondition ?: state.selectedRace?.trackCondition ?: state.lobbyShowcaseCond
    } else {
        state.lobbyShowcaseCond
    }
    val activeLighting = if (inRaceContext && state.selectedRace != null) {
        viewModel.resolveLightingMode()
    } else {
        state.lobbyShowcaseLighting
    }

    CompositionLocalProvider(LocalHazeState provides hazeState) {
        Box(modifier = Modifier.fillMaxSize()) {
            // Live Three.js r160.0 WebGL2 3D Arena Background — blurred in real time by Haze behind all Glassmorphism cards!
            Arena3DWebView(
                snapshot = if (currentRoute == DerbiRoutes.LIVE_RACE || currentRoute == DerbiRoutes.RESULTS) snap else null,
                surfaceType = activeSurface,
                trackCondition = activeCond,
                lightingMode = activeLighting,
                cameraMode = camMode,
                ambientPhase = ambientPhase,
                lowQuality = state.settings.lowQuality3D,
                reducedMotion = state.settings.reducedMotion,
                cinematicFinishCam = state.settings.cinematicFinishCam,
                collisionPulseTick = state.lastCollisionPulseTick,
                whipPulseTick = state.lastWhipPulseTick,
                showcaseHopTick = state.lobbyShowcaseHopTick,
                previewRace = if (inRaceContext) state.selectedRace else null,
                previewPlayerId = state.mountSelection?.selectedMount?.runner?.compoundId,
                previewTrackProfile = if (inRaceContext) state.selectedHippodrome?.profile else null,
                customCoatHex = state.settings.customCoatHex,
                customSilkHex = state.settings.customSilkHex,
                orbitYawRad = state.orbitYawRad,
                orbitPitchRad = state.orbitPitchRad,
                orbitDistanceM = state.orbitDistanceM,
                orbitAutoRotate = state.orbitAutoRotate,
                autoTvDirectorEnabled = state.autoTvDirectorEnabled,
                modifier = Modifier
                    .fillMaxSize()
                    .hazeSource(state = hazeState)
            )

            NavHost(
                navController = navController,
                startDestination = DerbiRoutes.LOBBY,
                modifier = Modifier.fillMaxSize()
            ) {
                composable(DerbiRoutes.LOBBY) {
                    LobbyScreen(
                        state = state,
                        isMuted = isMuted,
                        onToggleMute = viewModel::toggleMute,
                        onVolumeChange = { vol -> viewModel.updateSettings { it.copy(masterVolume = vol) } },
                        onSetLobbyPreview = viewModel::setLobbyPreview,
                        onShowcaseHop = viewModel::triggerLobbyHop,
                        onShiftDate = viewModel::shiftProgramDate,
                        onRefreshProgram = { viewModel.loadDailyProgram(forceRefresh = true) },
                        onActivateDemo = viewModel::activateDemoMode,
                        onEnterRacing = { navController.navigate(DerbiRoutes.HIPPODROMES) },
                        onOpenCareer = { navController.navigate(DerbiRoutes.CAREER) },
                        onOpenSettings = { navController.navigate(DerbiRoutes.SETTINGS) },
                        onSelectHippodromeDirect = { hip ->
                            viewModel.selectHippodrome(hip)
                            navController.navigate(DerbiRoutes.RACES)
                        }
                    )
                }

                composable(DerbiRoutes.HIPPODROMES) {
                    HippodromeSelectScreen(
                        state = state,
                        onBack = { navController.popBackStack() },
                        onSelectHippodrome = { hip ->
                            viewModel.selectHippodrome(hip)
                            navController.navigate(DerbiRoutes.RACES)
                        }
                    )
                }

                composable(DerbiRoutes.RACES) {
                    RaceListScreen(
                        state = state,
                        onBack = { navController.popBackStack() },
                        onRetry = { state.selectedHippodrome?.let(viewModel::selectHippodrome) },
                        onSelectRace = { race ->
                            viewModel.selectRace(race)
                            navController.navigate(DerbiRoutes.MOUNTS)
                        }
                    )
                }

                composable(DerbiRoutes.MOUNTS) {
                    MountSelectionScreen(
                        state = state,
                        onBack = { navController.popBackStack() },
                        onReroll = viewModel::rerollMountCandidates,
                        onPickRandom = viewModel::pickRandomMount,
                        onSelectMount = viewModel::selectMount,
                        onToggleCompare = viewModel::toggleCompareRunner,
                        onSelectControlMode = viewModel::setControlMode,
                        onUpdateCustomCoatHex = { hex -> viewModel.updateSettings { it.copy(customCoatHex = hex) } },
                        onUpdateCustomSilkHex = { hex -> viewModel.updateSettings { it.copy(customSilkHex = hex) } },
                        onStartRace = { navController.navigate(DerbiRoutes.START_GATE) }
                    )
                }

                composable(DerbiRoutes.START_GATE) {
                    StartGateScreen(
                        state = state,
                        onEnterGate = {
                            viewModel.soundEngine.playCallToPost()
                            viewModel.prepareStartGateAiAudio()
                        },
                        onCancelGate = {
                            viewModel.cancelStartGate()
                            navController.popBackStack()
                        },
                        onGateReleased = { reaction ->
                            viewModel.startSimulation(startReactionScore = reaction, replayMode = false)
                            navController.navigate(DerbiRoutes.LIVE_RACE) {
                                popUpTo(DerbiRoutes.START_GATE) { inclusive = true }
                            }
                        }
                    )
                }

                composable(DerbiRoutes.LIVE_RACE) {
                    LiveRaceScreen(
                        state = state,
                        subtitleText = subtitleText,
                        isMuted = isMuted,
                        onToggleMute = viewModel::toggleMute,
                        onSetSteerInput = viewModel::setSteerInput,
                        onSetRideThrottle = viewModel::setRideThrottle,
                        onTapReinsRhythm = viewModel::tapReinsRhythm,
                        onTriggerWhip = viewModel::triggerWhip,
                        onTempoThresholdHaptic = viewModel::onTempoThresholdHaptic,
                        onResetInputs = viewModel::resetRaceInputs,
                        onSwitchMode = viewModel::setControlMode,
                        onCycleCamera = viewModel::cycleCameraMode,
                        onSelectCamera = viewModel::setCameraMode,
                        onToggleAutoTvDirector = viewModel::toggleAutoTvDirector,
                        onAdjustOrbit = viewModel::adjustOrbit360,
                        onAdjustOrbitZoom = viewModel::adjustOrbitZoom,
                        onSetOrbitPreset = viewModel::setOrbitPreset,
                        onToggleOrbitAutoRotate = viewModel::toggleOrbitAutoRotate,
                        onToggleTuneOverlay = viewModel::toggleTuneOverlay,
                        onUpdateTuning = viewModel::updateTuning,
                        onPauseChanged = viewModel::setRacePaused,
                        onToggleReplayPause = viewModel::toggleReplayScrubPause,
                        onSetReplaySpeed = viewModel::setReplayPlaybackSpeed,
                        onSeekReplayFraction = viewModel::seekReplayFraction,
                        onJumpReplayPhotoFinish = viewModel::jumpReplayToPhotoFinish,
                        onOpenResultsFromReplay = {
                            viewModel.finishReplayAndRestoreResults()
                            navController.navigate(DerbiRoutes.RESULTS) {
                                popUpTo(DerbiRoutes.LIVE_RACE) { inclusive = true }
                            }
                        },
                        onAbandonRace = {
                            navController.popBackStack(DerbiRoutes.RACES, inclusive = false)
                            viewModel.stopRace()
                        }
                    )
                }

                composable(DerbiRoutes.RESULTS) {
                    ResultsScreen(
                        state = state,
                        onPlayAiVerdict = viewModel::playAiVerdictClip,
                        onReplayRace = {
                            if (state.replayRecordedFrames.isNotEmpty()) {
                                viewModel.startReplayWithScrubber(startAtPhotoFinish = false)
                            } else {
                                viewModel.startSimulation(startReactionScore = 0.85f, replayMode = true, finalStretchOnly = false)
                            }
                            navController.navigate(DerbiRoutes.LIVE_RACE) {
                                popUpTo(DerbiRoutes.RESULTS) { inclusive = true }
                            }
                        },
                        onReplayFinalStretch = {
                            if (state.replayRecordedFrames.isNotEmpty()) {
                                viewModel.startReplayWithScrubber(startAtPhotoFinish = true)
                            } else {
                                viewModel.startSimulation(startReactionScore = 0.85f, replayMode = true, finalStretchOnly = true)
                            }
                            navController.navigate(DerbiRoutes.LIVE_RACE) {
                                popUpTo(DerbiRoutes.RESULTS) { inclusive = true }
                            }
                        },
                        onBackToRaces = {
                            navController.popBackStack(DerbiRoutes.RACES, inclusive = false)
                            viewModel.stopRace()
                        },
                        onBackToLobby = {
                            navController.popBackStack(DerbiRoutes.LOBBY, inclusive = false)
                            viewModel.stopRace()
                        }
                    )
                }

                composable(DerbiRoutes.CAREER) {
                    CareerScreen(
                        state = state,
                        onBack = { navController.popBackStack() },
                        onClaimQuest = viewModel::claimQuest,
                        onClaimWeeklyCupGoal = viewModel::claimWeeklyCupGoal,
                        onBuyStableUpgrade = viewModel::buyStableUpgrade,
                        onBuyScouting = viewModel::buyScoutingReport,
                        onBuyExtraReroll = viewModel::buyExtraRerollPass,
                        onBuyOrEquipCosmetic = viewModel::buyOrEquipCosmetic
                    )
                }

                composable(DerbiRoutes.SETTINGS) {
                    SettingsScreen(
                        state = state,
                        ttsTurkishAvailable = ttsTurkishAvailable,
                        loadedAudioSummary = loadedAudioSummary,
                        onBack = { navController.popBackStack() },
                        onUpdateSettings = viewModel::updateSettings,
                        onResetDefaults = viewModel::resetSettingsToDefaults,
                        onRunPhysicsTests = viewModel::runHeadlessPhysicsTests
                    )
                }
            }

            ClayLaunchSplashOverlay(
                visible = showLaunchSplash,
                onDismiss = { showLaunchSplash = false }
            )
        }
    }
}
