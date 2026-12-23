package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Thunderstorm
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.domain.TrackCondition
import com.example.simulation.ControlFrame
import com.example.simulation.JockeyControlMode
import com.example.simulation.OneHandGestureInterpreter
import com.example.simulation.PaceGestureBand
import com.example.simulation.SimTuningConfig
import com.example.simulation.TapEvent
import com.example.ui.arena.ArenaCameraMode
import com.example.ui.components.ClayCard
import com.example.ui.components.toWeatherDisplayLabel
import com.example.ui.theme.AmberWarn
import com.example.ui.theme.ArenaGold
import com.example.ui.theme.ClayCobalt
import com.example.ui.theme.ClayCobaltDeep
import com.example.ui.theme.ClayCoral
import com.example.ui.theme.ClayCoralDeep
import com.example.ui.theme.ClaySunnyGold
import com.example.ui.theme.ClaySunnyOrange
import com.example.ui.theme.CrimsonDanger
import com.example.ui.theme.EmeraldOk
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NightNavyElevated
import com.example.viewmodel.DerbiUiState
import kotlinx.coroutines.isActive
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.roundToInt

private const val FIRST_5S_RIDE_HINT =
    "Basılı tut: yön • Yukarı/aşağı kaydır: tempo • Dokun: ritim • Son düzlükte ritimle dokun: kamçı"

@Composable
fun LiveRaceScreen(
    state: DerbiUiState,
    subtitleText: String?,
    isMuted: Boolean,
    onToggleMute: () -> Unit,
    onSetSteerInput: (Float) -> Unit,
    onSetRideThrottle: (Float, Boolean) -> Unit,
    onTapReinsRhythm: () -> Unit = {},
    onTriggerWhip: (Float) -> Unit,
    onTempoThresholdHaptic: () -> Unit = {},
    onResetInputs: () -> Unit = {},
    onSwitchMode: (JockeyControlMode) -> Unit,
    onCycleCamera: () -> Unit,
    onSelectCamera: (ArenaCameraMode) -> Unit,
    onToggleAutoTvDirector: () -> Unit = {},
    onAdjustOrbit: (Float, Float) -> Unit = { _, _ -> },
    onAdjustOrbitZoom: (Float) -> Unit = {},
    onSetOrbitPreset: (Float, Float, Float) -> Unit = { _, _, _ -> },
    onToggleOrbitAutoRotate: () -> Unit = {},
    onToggleTuneOverlay: () -> Unit,
    onUpdateTuning: (SimTuningConfig) -> Unit,
    onPauseChanged: (Boolean) -> Unit,
    onToggleReplayPause: () -> Unit = {},
    onSetReplaySpeed: (Float) -> Unit = {},
    onSeekReplayFraction: (Float) -> Unit = {},
    onJumpReplayPhotoFinish: () -> Unit = {},
    onOpenResultsFromReplay: () -> Unit = {},
    onAbandonRace: () -> Unit
) {
    val snap = state.liveSnapshot ?: return
    val player = snap.playerHorse
    val remainingM = max(0, snap.raceDistanceMeters - player.distanceMeters.roundToInt())
    val inFinalStretch = remainingM <= 400
    val density = LocalDensity.current.density

    val currentSetSteerInput by rememberUpdatedState(onSetSteerInput)
    val currentSetRideThrottle by rememberUpdatedState(onSetRideThrottle)
    val currentTapReinsRhythm by rememberUpdatedState(onTapReinsRhythm)
    val currentTriggerWhip by rememberUpdatedState(onTriggerWhip)
    val currentTempoHaptic by rememberUpdatedState(onTempoThresholdHaptic)
    val currentResetInputs by rememberUpdatedState(onResetInputs)
    val currentCycleCamera by rememberUpdatedState(onCycleCamera)
    val currentSelectedCam by rememberUpdatedState(state.selectedCameraMode)
    val currentAdjustOrbit by rememberUpdatedState(onAdjustOrbit)
    val currentAdjustOrbitZoom by rememberUpdatedState(onAdjustOrbitZoom)
    val currentPaused by rememberUpdatedState(state.isRacePaused)
    val currentReplay by rememberUpdatedState(state.isReplayMode)
    val currentStyle by rememberUpdatedState(player.runner.style)
    val currentInFinalStretch by rememberUpdatedState(inFinalStretch)
    val currentStridePhase by rememberUpdatedState(player.stridePhase)
    val currentStrideFreqHz by rememberUpdatedState(player.strideFreqHz)

    val interpreter = remember { OneHandGestureInterpreter() }
    val controlFrame = remember { ControlFrame() }

    var playfieldWidthPx by remember { mutableFloatStateOf(1080f) }
    var thumbTouching by remember { mutableStateOf(false) }
    var thumbX by remember { mutableFloatStateOf(0f) }
    var thumbY by remember { mutableFloatStateOf(0f) }
    var thumbSteer by remember { mutableFloatStateOf(0f) }
    var thumbPaceBand by remember { mutableStateOf(PaceGestureBand.NEUTRAL) }
    var reinsPulseUntilMs by remember { mutableLongStateOf(0L) }
    var reinsPulseAlpha by remember { mutableFloatStateOf(0f) }
    var whipTapLabel by remember { mutableStateOf<String?>(null) }
    var whipTapQuality by remember { mutableFloatStateOf(0f) }
    var whipTapUntilMs by remember { mutableLongStateOf(0L) }
    var isCinemaViewingMode by rememberSaveable { mutableStateOf(false) }

    // Live Telemetry Sparkline Ring Buffers for ?tune=1 overlay
    val speedHistory = remember { mutableStateListOf<Float>() }
    val staminaHistory = remember { mutableStateListOf<Float>() }
    LaunchedEffect(snap.tick / 12) {
        if (snap.tick < 8 && speedHistory.size > 2) {
            speedHistory.clear()
            staminaHistory.clear()
        }
        val normSpd = ((player.speedKmh - 36f) / 36f).coerceIn(0.05f, 0.98f)
        val normStm = (player.stamina / player.staminaMax.coerceAtLeast(1f)).coerceIn(0.03f, 0.98f)
        speedHistory.add(normSpd)
        staminaHistory.add(normStm)
        if (speedHistory.size > 36) speedHistory.removeAt(0)
        if (staminaHistory.size > 36) staminaHistory.removeAt(0)
    }

    // Per-frame gesture evaluation & single-dispatch sync via withFrameNanos
    LaunchedEffect(Unit) {
        while (isActive) {
            withFrameNanos {
                val nowMs = System.currentTimeMillis()
                if (currentPaused || currentReplay) {
                    if (interpreter.hasActivePointer()) {
                        interpreter.reset()
                    }
                    if (thumbTouching) thumbTouching = false
                    if (thumbSteer != 0f) thumbSteer = 0f
                    reinsPulseAlpha = 0f
                    return@withFrameNanos
                }

                interpreter.evaluateInto(
                    nowMs = nowMs,
                    screenWidthPx = playfieldWidthPx,
                    density = density,
                    style = currentStyle,
                    out = controlFrame
                )

                currentSetSteerInput(controlFrame.steer)
                if (controlFrame.isPaceGestureActive) {
                    currentSetRideThrottle(controlFrame.throttle, controlFrame.reinsHeld)
                }
                if (controlFrame.paceBandChanged) {
                    currentTempoHaptic()
                }

                when (controlFrame.tapEvent) {
                    TapEvent.REINS_RHYTHM -> {
                        currentTapReinsRhythm()
                        reinsPulseUntilMs = nowMs + 360L
                    }
                    TapEvent.WHIP_TAP -> {
                        val eval = OneHandGestureInterpreter.evaluateWhipStrideTiming(
                            stridePhase = currentStridePhase,
                            strideFreqHz = currentStrideFreqHz
                        )
                        currentTriggerWhip(eval.quality)
                        whipTapLabel = eval.labelTr
                        whipTapQuality = eval.quality
                        whipTapUntilMs = nowMs + 750L
                    }
                    null -> Unit
                }

                thumbTouching = controlFrame.isTouching
                thumbX = controlFrame.thumbX
                thumbY = controlFrame.thumbY
                thumbSteer = controlFrame.steer
                thumbPaceBand = controlFrame.paceBand
                reinsPulseAlpha = if (nowMs < reinsPulseUntilMs) {
                    ((reinsPulseUntilMs - nowMs) / 360f).coerceIn(0f, 1f)
                } else 0f
                if (whipTapLabel != null && nowMs >= whipTapUntilMs) {
                    whipTapLabel = null
                }
            }
        }
    }

    LaunchedEffect(state.isReplayMode) {
        if (!state.isReplayMode) {
            currentSetRideThrottle(OneHandGestureInterpreter.naturalThrottle(currentStyle), false)
        } else {
            interpreter.reset()
            thumbTouching = false
            thumbSteer = 0f
        }
    }

    LaunchedEffect(state.selectedCameraMode) {
        if (state.selectedCameraMode == ArenaCameraMode.ORBIT_360) {
            interpreter.reset()
            thumbTouching = false
            thumbSteer = 0f
            currentResetInputs()
        }
    }

    LaunchedEffect(state.isRacePaused) {
        if (state.isRacePaused) {
            interpreter.reset()
            thumbTouching = false
            thumbSteer = 0f
            currentResetInputs()
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            interpreter.reset()
            currentResetInputs()
        }
    }

    BackHandler {
        onPauseChanged(true)
    }

    val whipAuraStrength = when {
        snap.isSuperSpurtActive -> (snap.superSpurtTimer / 2.5f).coerceIn(0.35f, 1f)
        player.whipBoostTimer > 0f && player.whipBoostTotal > 0.1f ->
            (player.whipBoostTimer / player.whipBoostTotal).coerceIn(0f, 1f)
        else -> 0f
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .onSizeChanged { playfieldWidthPx = it.width.toFloat().coerceAtLeast(1f) }
    ) {
        val isCompactPhone = maxWidth < 500.dp

        // Subtle radial speed / slipstream aura during Whip Surge, SON SPURT, or Slipstream Draft
        if (whipAuraStrength > 0.02f || player.isDrafting) {
            val edgeCol1 = if (whipAuraStrength > 0.02f) {
                ClaySunnyGold.copy(alpha = 0.14f * whipAuraStrength)
            } else {
                NeonCyan.copy(alpha = 0.08f)
            }
            val edgeCol2 = if (whipAuraStrength > 0.02f) {
                ClaySunnyOrange.copy(alpha = 0.28f * whipAuraStrength)
            } else {
                NeonCyan.copy(alpha = 0.16f)
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                Color.Transparent,
                                Color.Transparent,
                                edgeCol1,
                                edgeCol2
                            )
                        )
                    )
            )
        }

        // Crisp Photo-Finish Shutter Freeze Overlay
        if (snap.isPhotoFreezeFrame) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.White.copy(alpha = 0.24f))
                    .testTag("photo_freeze_overlay"),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(Color(0xDD070E20))
                        .border(1.5.dp, ArenaGold, RoundedCornerShape(50))
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = "FOTOFİNİŞ",
                        style = MaterialTheme.typography.titleMedium,
                        color = ArenaGold,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 1.2.sp
                    )
                }
            }
        }

        // Invisible Full-Screen Gesture Surface:
        // - Top 30%: Double-tap cycles camera (HUD widgets sit above and intercept button clicks first)
        // - 30%..100%: Zero-allocation single-thumb riding surface (or 360° orbit drag/pinch)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .testTag("race_playfield_touch")
                .pointerInput(Unit) {
                    var lastUpperTapMs = 0L
                    var lastUpperTapX = 0f
                    var lastUpperTapY = 0f

                    // Primitive upper-zone tap tracker (zero heap allocations)
                    var upperPid = -1L
                    var upperStartX = 0f
                    var upperStartY = 0f
                    var upperDownMs = 0L
                    var upperMaxTravel = 0f

                    // Primitive orbit 2-pointer tracker (zero heap allocations)
                    var orbP1Id = -1L
                    var orbP1X = 0f
                    var orbP1Y = 0f
                    var orbP1Moved = 0f
                    var orbP2Id = -1L
                    var orbP2X = 0f
                    var orbP2Y = 0f
                    var prevPinchDist = -1f

                    awaitPointerEventScope {
                        while (true) {
                            val event = awaitPointerEvent()
                            val nowMs = System.currentTimeMillis()
                            val w = size.width.toFloat().coerceAtLeast(1f)
                            val h = size.height.toFloat().coerceAtLeast(1f)
                            val hudBoundaryY = h * 0.24f
                            val isOrbitMode = currentSelectedCam == ArenaCameraMode.ORBIT_360

                            for (change in event.changes) {
                                val pid = change.id.value
                                val pos = change.position

                                if (change.pressed && !change.previousPressed) {
                                    if (change.isConsumed) continue
                                    if (!isOrbitMode && pos.y < hudBoundaryY) {
                                        val isDbl = lastUpperTapMs > 0L &&
                                            (nowMs - lastUpperTapMs) <= 340L &&
                                            hypot(pos.x - lastUpperTapX, pos.y - lastUpperTapY) < w * 0.28f
                                        if (isDbl) {
                                            lastUpperTapMs = 0L
                                            upperPid = -1L
                                            currentCycleCamera()
                                        } else {
                                            upperPid = pid
                                            upperStartX = pos.x
                                            upperStartY = pos.y
                                            upperDownMs = nowMs
                                            upperMaxTravel = 0f
                                        }
                                    } else if (isOrbitMode) {
                                        if (orbP1Id == -1L) {
                                            orbP1Id = pid
                                            orbP1X = pos.x
                                            orbP1Y = pos.y
                                            orbP1Moved = 0f
                                        } else if (orbP2Id == -1L && pid != orbP1Id) {
                                            orbP2Id = pid
                                            orbP2X = pos.x
                                            orbP2Y = pos.y
                                        }
                                    } else if (!currentPaused && !currentReplay) {
                                        interpreter.onPointerDown(pid, pos.x, pos.y, nowMs)
                                    }
                                } else if (change.pressed) {
                                    if (pid == upperPid) {
                                        upperMaxTravel = max(
                                            upperMaxTravel,
                                            hypot(pos.x - upperStartX, pos.y - upperStartY)
                                        )
                                    } else if (isOrbitMode) {
                                        if (pid == orbP1Id) {
                                            val dx = pos.x - orbP1X
                                            val dy = pos.y - orbP1Y
                                            orbP1Moved = max(orbP1Moved, abs(dx) + abs(dy))
                                            if (orbP2Id == -1L && (abs(dx) > 0.1f || abs(dy) > 0.1f)) {
                                                currentAdjustOrbit(-dx * 0.0095f, dy * 0.0065f)
                                            }
                                            orbP1X = pos.x
                                            orbP1Y = pos.y
                                        } else if (pid == orbP2Id) {
                                            orbP2X = pos.x
                                            orbP2Y = pos.y
                                        }
                                    } else if (!currentPaused && !currentReplay) {
                                        interpreter.onPointerMove(pid, pos.x, pos.y, density)
                                    }
                                } else if (!change.pressed && change.previousPressed) {
                                    if (pid == upperPid) {
                                        if (upperMaxTravel < 24f && (nowMs - upperDownMs) < 280L) {
                                            lastUpperTapMs = nowMs
                                            lastUpperTapX = upperStartX
                                            lastUpperTapY = upperStartY
                                        }
                                        upperPid = -1L
                                    }
                                    if (pid == orbP1Id) {
                                        if (orbP2Id != -1L) {
                                            orbP1Id = orbP2Id
                                            orbP1X = orbP2X
                                            orbP1Y = orbP2Y
                                            orbP2Id = -1L
                                        } else {
                                            orbP1Id = -1L
                                        }
                                        prevPinchDist = -1f
                                    } else if (pid == orbP2Id) {
                                        orbP2Id = -1L
                                        prevPinchDist = -1f
                                    }
                                    if (!isOrbitMode && !currentPaused && !currentReplay) {
                                        interpreter.onPointerMove(pid, pos.x, pos.y, density)
                                        interpreter.onPointerUp(pid, nowMs, currentInFinalStretch)
                                    }
                                }
                            }

                            if (isOrbitMode && orbP1Id != -1L && orbP2Id != -1L) {
                                val pinchNow = hypot(orbP1X - orbP2X, orbP1Y - orbP2Y)
                                if (prevPinchDist > 0f && abs(pinchNow - prevPinchDist) > 1.5f) {
                                    currentAdjustOrbitZoom((prevPinchDist - pinchNow) * 0.015f)
                                }
                                prevPinchDist = pinchNow
                            } else {
                                prevPinchDist = -1f
                            }
                        }
                    }
                }
        )

        // Peripheral HUD anchored cleanly in the lower riding zone so center track & rival horses stay unobstructed
        if (!isCinemaViewingMode) {
            val isCompactHeight = maxHeight < 600.dp
            val bottomClearance = when {
                state.isReplayMode && state.replayRecordedFrames.isNotEmpty() -> 142.dp
                state.isReplayMode -> 16.dp
                isCompactHeight -> 50.dp
                else -> 62.dp
            }
            val peripheralSize = if (isCompactHeight) 168.dp else 192.dp
            HorsePeripheralHud(
                snap = snap,
                remainingM = remainingM,
                reinsPulseAlpha = reinsPulseAlpha,
                whipTapLabel = whipTapLabel,
                whipTapQuality = whipTapQuality,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = bottomClearance)
                    .size(peripheralSize)
            )
        }

        // Top 30% HUD Column (rankings, camera bar, pause, radar, callouts)
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .widthIn(max = 760.dp)
                .fillMaxWidth()
                .padding(horizontal = if (isCompactPhone) 8.dp else 12.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(7.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ClayCard(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(20.dp),
                    topColor = Color(0xD90E1B38),
                    bottomColor = Color(0xE8070E22),
                    rimColor = Color.White.copy(alpha = 0.20f),
                    shadowElevation = 8.dp
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            Row(verticalAlignment = Alignment.Bottom) {
                                Text(
                                    text = "${player.rank}",
                                    style = TextStyle(
                                        fontFamily = JetBrainsMonoFamily,
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontFeatureSettings = "tnum",
                                        color = if (player.rank == 1) ClaySunnyGold else Color.White
                                    )
                                )
                                Text(
                                    text = "/${snap.horses.size}",
                                    style = TextStyle(
                                        fontFamily = JetBrainsMonoFamily,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        fontFeatureSettings = "tnum",
                                        color = Color(0xFF94A3B8)
                                    ),
                                    modifier = Modifier.padding(bottom = 1.dp)
                                )
                            }
                            Text(
                                text = "${remainingM}m",
                                style = TextStyle(
                                    fontFamily = JetBrainsMonoFamily,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontFeatureSettings = "tnum",
                                    color = Color(0xFFE2E8F0)
                                )
                            )
                            val wIcon = when (snap.trackCondition) {
                                TrackCondition.IYI -> Icons.Default.WbSunny
                                TrackCondition.NEMLI, TrackCondition.YUMUSAK -> Icons.Default.WaterDrop
                                TrackCondition.AGIR -> Icons.Default.Thunderstorm
                            }
                            val wColor = when (snap.trackCondition) {
                                TrackCondition.IYI -> ClaySunnyGold
                                TrackCondition.NEMLI, TrackCondition.YUMUSAK -> NeonCyan
                                TrackCondition.AGIR -> ClaySunnyOrange
                            }
                            Icon(
                                imageVector = wIcon,
                                contentDescription = snap.trackCondition.toWeatherDisplayLabel(),
                                tint = wColor,
                                modifier = Modifier.size(13.dp)
                            )
                        }

                        Box(
                            modifier = Modifier
                                .testTag("camera_mode_button")
                                .clip(RoundedCornerShape(12.dp))
                                .background(Brush.verticalGradient(listOf(ClayCobalt, ClayCobaltDeep)))
                                .border(1.dp, Color.White.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
                                .clickable(onClick = onCycleCamera)
                                .padding(horizontal = if (isCompactPhone) 6.dp else 8.dp, vertical = 5.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    painter = painterResource(R.drawable.ic_camera_lens),
                                    contentDescription = "Kamera Açısı",
                                    tint = Color.White,
                                    modifier = Modifier.size(13.dp)
                                )
                                if (!isCompactPhone) {
                                    Text(
                                        text = state.selectedCameraMode.labelTr,
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                        color = Color.White,
                                        fontWeight = FontWeight.ExtraBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            TopActionCircleIcon(
                                onClick = { isCinemaViewingMode = !isCinemaViewingMode },
                                bgColor = if (isCinemaViewingMode) ClaySunnyGold.copy(alpha = 0.24f) else Color(0x991E293B),
                                borderColor = if (isCinemaViewingMode) ClaySunnyGold.copy(alpha = 0.78f) else Color.White.copy(alpha = 0.22f),
                                testTag = "hud_cinema_mode_button"
                            ) {
                                Icon(
                                    imageVector = if (isCinemaViewingMode) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                                    contentDescription = if (isCinemaViewingMode) "Tam HUD Göster" else "Seyir Modu",
                                    tint = if (isCinemaViewingMode) ClaySunnyGold else Color.White,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                            TopActionCircleIcon(
                                onClick = onToggleMute,
                                bgColor = Color(0x991E293B),
                                testTag = "hud_mute_button"
                            ) {
                                Icon(
                                    imageVector = if (isMuted) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                                    contentDescription = if (isMuted) "Sesi Aç" else "Sesi Kapat",
                                    tint = if (isMuted) CrimsonDanger else Color.White,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                            TopActionCircleIcon(
                                onClick = onToggleTuneOverlay,
                                bgColor = Color(0x991E293B),
                                testTag = "tune_overlay_button"
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Tune,
                                    contentDescription = "Fizik & Telemetri",
                                    tint = if (state.showTuneOverlay) ArenaGold else Color.White,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                            TopActionCircleIcon(
                                onClick = { onPauseChanged(true) },
                                bgColor = Color(0x991E293B),
                                testTag = "pause_race_button"
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Pause,
                                    contentDescription = "Duraklat",
                                    tint = Color.White,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                            TopActionCircleIcon(
                                onClick = onAbandonRace,
                                bgColor = ClayCoralDeep.copy(alpha = 0.85f),
                                borderColor = ClayCoral.copy(alpha = 0.85f),
                                testTag = "hud_exit_button"
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ExitToApp,
                                    contentDescription = "Yarıştan Çık",
                                    tint = Color.White,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                    }
                }

                if (!isCinemaViewingMode && !isCompactPhone) {
                    LiveOvalRadarCompact(snap = snap)
                }
            }

            if (!isCinemaViewingMode) {
                if (isCompactPhone) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CompactStandingsTicker(
                            snap = snap,
                            modifier = Modifier.weight(1f)
                        )
                        LiveOvalRadarCompact(snap = snap)
                    }
                } else {
                    CompactStandingsTicker(
                        snap = snap,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            CameraPerspectiveBar(
                selectedMode = state.selectedCameraMode,
                onSelectCamera = onSelectCamera,
                autoTvDirectorEnabled = state.autoTvDirectorEnabled,
                onToggleAutoTvDirector = onToggleAutoTvDirector,
                modifier = Modifier.fillMaxWidth()
            )

            if (!isCinemaViewingMode) {
                WindAndMoodStrip(
                    snap = snap,
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                )
            }

            AnimatedVisibility(
                visible = !isCinemaViewingMode && !snap.weatherChangeAlertTr.isNullOrBlank(),
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier.align(Alignment.CenterHorizontally)
            ) {
                val alertText = snap.weatherChangeAlertTr.orEmpty()
                val alertTint = when (snap.trackCondition) {
                    TrackCondition.IYI -> ClaySunnyGold
                    TrackCondition.NEMLI, TrackCondition.YUMUSAK -> NeonCyan
                    TrackCondition.AGIR -> ClaySunnyOrange
                }
                val alertIcon = when (snap.trackCondition) {
                    TrackCondition.IYI -> Icons.Default.WbSunny
                    TrackCondition.NEMLI, TrackCondition.YUMUSAK -> Icons.Default.WaterDrop
                    TrackCondition.AGIR -> Icons.Default.Thunderstorm
                }
                Row(
                    modifier = Modifier
                        .testTag("weather_change_banner")
                        .clip(RoundedCornerShape(50))
                        .background(
                            Brush.horizontalGradient(
                                listOf(Color(0xE00A162F), Color(0xE0070E20))
                            )
                        )
                        .border(1.3.dp, alertTint.copy(alpha = 0.80f), RoundedCornerShape(50))
                        .padding(horizontal = 12.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = alertIcon,
                        contentDescription = null,
                        tint = alertTint,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = alertText,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 0.3.sp
                        ),
                        color = alertTint,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (state.selectedCameraMode == ArenaCameraMode.ORBIT_360) {
                Orbit360QuickBar(
                    autoRotate = state.orbitAutoRotate,
                    onSelectPreset = onSetOrbitPreset,
                    onToggleAutoRotate = onToggleOrbitAutoRotate,
                    onZoomDelta = onAdjustOrbitZoom,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            if (abs(thumbSteer) > 0.06f) {
                val isLeft = thumbSteer < 0f
                val steerStrength = abs(thumbSteer).coerceIn(0f, 1f)
                val pillColor = if (isLeft) NeonCyan else ClaySunnyGold
                Box(
                    modifier = Modifier
                        .align(if (isLeft) Alignment.Start else Alignment.End)
                        .clip(RoundedCornerShape(50))
                        .background(
                            Brush.horizontalGradient(
                                listOf(Color(0xD90A1C3A), Color(0xD9071024))
                            )
                        )
                        .border(
                            width = (1.1f + steerStrength * 0.8f).dp,
                            color = pillColor.copy(alpha = 0.65f + steerStrength * 0.30f),
                            shape = RoundedCornerShape(50)
                        )
                        .padding(horizontal = 13.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = if (isLeft) "◄ SOLA KAYDIR" else "SAĞA KAYDIR ►",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Black, letterSpacing = 0.4.sp),
                        color = pillColor
                    )
                }
            }

            val calloutSpec = remember(
                snap.sameSideWhipWarn,
                snap.isWhipSpooked,
                snap.isSuperSpurtActive,
                player.isBoxedIn,
                player.isDrafting,
                snap.aiCoachHintTr,
                snap.isFinal30mPhotoZone,
                snap.isSlowMoPhotoFinish,
                snap.isFlowActive,
                player.finalSpurCharge,
                subtitleText,
                snap.elapsedSeconds,
                state.isReplayMode
            ) {
                when {
                    snap.isWhipSpooked -> Pair("⚠ Çok sık hatalı kamçı! At irkildi", CrimsonDanger)
                    snap.sameSideWhipWarn -> Pair("⚠ Aynı taraf kamçı! Denge bozuluyor", AmberWarn)
                    player.isBoxedIn -> Pair("⚠ Sıkıştı! Dış kulvara yönlen", CrimsonDanger)
                    snap.isFinal30mPhotoZone || snap.isSlowMoPhotoFinish -> Pair("⚡ SON 30m FOTOFİNİŞ!", ArenaGold)
                    snap.isSuperSpurtActive -> Pair("🔥 SON SPURT AKTİF! (+%3 Tepe Hız)", ClaySunnyGold)
                    snap.isFlowActive -> Pair("🔥 FLOW AKTİF • Son Düzlük %${(player.finalSpurCharge * 100f).roundToInt()}", ArenaGold)
                    player.isDrafting && !state.isReplayMode -> Pair("💨 RÜZGAR TÜNELİ • Güç tasarrufu", NeonCyan)
                    snap.elapsedSeconds < 5.0f && !state.isReplayMode -> Pair(FIRST_5S_RIDE_HINT, NeonCyan)
                    !subtitleText.isNullOrBlank() -> Pair(subtitleText, Color(0xFFE2E8F0))
                    else -> null
                }
            }
            if (!isCinemaViewingMode && state.isLiveAiVoiceActive && !subtitleText.isNullOrBlank()) {
                LiveAiCallerPill(
                    subtitleText = subtitleText,
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .widthIn(max = 520.dp)
                )
            } else if (!isCinemaViewingMode && calloutSpec != null) {
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .testTag(if (calloutSpec.first == FIRST_5S_RIDE_HINT) "ride_first_5s_hint" else "race_callout_pill")
                        .clip(RoundedCornerShape(50))
                        .background(Color(0xB8070E20))
                        .border(1.dp, calloutSpec.second.copy(alpha = 0.50f), RoundedCornerShape(50))
                        .padding(horizontal = 12.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = calloutSpec.first,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        color = calloutSpec.second,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (state.showTuneOverlay) {
                TuneTelemetryPanel(
                    state = state,
                    snap = snap,
                    speedHistory = speedHistory,
                    staminaHistory = staminaHistory,
                    onUpdateTuning = onUpdateTuning,
                    onSwitchMode = onSwitchMode
                )
            }
        }

        // Photo-Finish Slow-Motion Replay Scrubber Bar (when replaying recorded frames)
        if (state.isReplayMode && state.replayRecordedFrames.isNotEmpty()) {
            ReplayScrubberBar(
                timelineIndex = state.replayTimelineIndex,
                totalFrames = state.replayRecordedFrames.size,
                elapsedSeconds = snap.elapsedSeconds,
                isPaused = state.replayScrubPaused,
                playbackSpeed = state.replayPlaybackSpeed,
                onTogglePause = onToggleReplayPause,
                onSetSpeed = onSetReplaySpeed,
                onSeekFraction = onSeekReplayFraction,
                onJumpPhotoFinish = onJumpReplayPhotoFinish,
                onExitToResults = onOpenResultsFromReplay,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .widthIn(max = 680.dp)
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 8.dp)
            )
        } else if (!state.isReplayMode && state.selectedCameraMode != ArenaCameraMode.ORBIT_360) {
            OneHandControlLegend(
                inFinalStretch = inFinalStretch,
                dimmed = thumbTouching,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp)
            )
        }

        // Bottom / Riding Surface Overlay: ONLY the floating translucent thumb ring when touched!
        FloatingThumbRingOverlay(
            visible = thumbTouching && !state.isReplayMode && state.selectedCameraMode != ArenaCameraMode.ORBIT_360,
            thumbX = thumbX,
            thumbY = thumbY,
            steer = thumbSteer,
            paceBand = thumbPaceBand
        )
    }

    if (state.isRacePaused) {
        AlertDialog(
            onDismissRequest = { onPauseChanged(false) },
            containerColor = NightNavyElevated,
            title = { Text("Yarış Duraklatıldı", color = ArenaGold) },
            text = { Text("Yarışa devam etmek veya koşudan ayrılmak istiyor musun?", color = Color.White) },
            confirmButton = {
                TextButton(onClick = { onPauseChanged(false) }) {
                    Text("DEVAM ET", color = EmeraldOk, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = onAbandonRace) {
                    Text("YARIŞTAN ÇIK", color = CrimsonDanger)
                }
            }
        )
    }
}

@Composable
private fun OneHandControlLegend(
    inFinalStretch: Boolean,
    dimmed: Boolean,
    modifier: Modifier = Modifier
) {
    val a = if (dimmed) 0.45f else 1f
    val items = listOf(
        Triple("⇆", "Basılı tut", "Yön") to NeonCyan,
        Triple("↑", "Yukarı kaydır", "Zorla") to ClaySunnyOrange,
        Triple("↓", "Aşağı kaydır", "Dizgin") to Color(0xFF60A5FA),
        (if (inFinalStretch) Triple("✦", "Ritimle dokun", "KAMÇI") else Triple("•", "Dokun", "Ritim")) to
            (if (inFinalStretch) ArenaGold else EmeraldOk),
        Triple("⧉", "Üstte 2× dokun", "Kamera") to Color(0xFFCBD5E1)
    )
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(Color(0xB0070E20).copy(alpha = 0.69f * a))
            .border(1.dp, Color.White.copy(alpha = 0.12f * a), RoundedCornerShape(14.dp))
            .padding(horizontal = 6.dp, vertical = 5.dp)
            .testTag("one_hand_control_legend"),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
    ) {
        items.forEach { (t, color) ->
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = t.first + " " + t.third,
                    color = color.copy(alpha = a),
                    fontWeight = FontWeight.Black,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    maxLines = 1
                )
                Text(
                    text = t.second,
                    color = Color.White.copy(alpha = 0.72f * a),
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
