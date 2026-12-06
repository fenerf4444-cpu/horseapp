package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.simulation.JockeyControlMode
import com.example.simulation.SimTuningConfig
import com.example.simulation.SimulationSnapshot
import com.example.simulation.TempoZone
import com.example.simulation.WhipFeedback
import com.example.ui.components.AudioHudControl
import com.example.ui.components.FintechBorderColor
import com.example.ui.components.FintechHairlineColor
import com.example.ui.components.FintechMetricItem
import com.example.ui.components.FintechSymmetricRow
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassIconTile
import com.example.ui.components.GlassPill
import com.example.ui.components.SilkBadge
import com.example.ui.components.TelemetrySparklineCanvas
import com.example.ui.theme.AmberWarn
import com.example.ui.theme.ArenaGold
import com.example.ui.theme.CrimsonDanger
import com.example.ui.theme.EmeraldOk
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NightNavyElevated
import com.example.viewmodel.DerbiUiState
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun LiveRaceScreen(
    state: DerbiUiState,
    subtitleText: String?,
    isMuted: Boolean,
    onToggleMute: () -> Unit,
    onVolumeChange: (Float) -> Unit,
    onSetAccelerating: (Boolean) -> Unit,
    onShiftLane: (Int) -> Unit,
    onShiftLaneAnalog: (Float) -> Unit,
    onTriggerWhip: () -> Unit,
    onSwitchMode: (JockeyControlMode) -> Unit,
    onCycleCamera: () -> Unit,
    onToggleTuneOverlay: () -> Unit,
    onUpdateTuning: (SimTuningConfig) -> Unit,
    onPauseChanged: (Boolean) -> Unit,
    onAbandonRace: () -> Unit
) {
    val snap = state.liveSnapshot ?: return
    val player = snap.playerHorse
    val leader = snap.horses.firstOrNull() ?: player
    val remainingM = max(0, snap.raceDistanceMeters - player.distanceMeters.roundToInt())
    val clockSec = snap.elapsedSeconds.coerceAtLeast(0f)
    val clockMins = (clockSec / 60f).toInt()
    val clockRemSec = clockSec - clockMins * 60f
    val raceClockStr = String.format(Locale.US, "%02d:%04.1f", clockMins, clockRemSec)

    val currentShiftLane by rememberUpdatedState(onShiftLane)
    val currentShiftLaneAnalog by rememberUpdatedState(onShiftLaneAnalog)
    val currentCycleCamera by rememberUpdatedState(onCycleCamera)
    var heldSideSteer by remember { mutableFloatStateOf(0f) } // +1 = left (+N), -1 = right (-N)
    var accelPressedUi by remember { mutableStateOf(false) }

    // Live Telemetry Sparkline Ring Buffers (sampled ~10 Hz)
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

    // Continuous smooth side-hold steering ticker while user holds left/right side of screen
    LaunchedEffect(heldSideSteer) {
        if (heldSideSteer != 0f) {
            delay(130L)
            while (isActive && heldSideSteer != 0f) {
                currentShiftLaneAnalog(heldSideSteer * 3.4f * 0.016f)
                delay(16L)
            }
        }
    }

    // Reset pressed state if screen leaves composition
    DisposableEffect(Unit) {
        onDispose {
            heldSideSteer = 0f
            onSetAccelerating(false)
        }
    }

    BackHandler {
        onPauseChanged(true)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // Multi-touch Playfield Gesture Layer (underneath HUD buttons so simultaneous thumbs work seamlessly):
        // - Upper screen double-tap (< 42% height): Switch Camera
        // - Left / Right side tap or hold (>= 34% height): Steer Left (+N) / Right (-N)
        // - Horizontal drag anywhere: Smooth analog steering matching screen direction
        Box(
            modifier = Modifier
                .fillMaxSize()
                .testTag("race_playfield_touch")
                .pointerInput(Unit) {
                    val activePointers = mutableMapOf<Long, PlayfieldTouchState>()
                    var lastUpperTapMs = 0L
                    var lastUpperTapX = 0f
                    var lastUpperTapY = 0f

                    awaitPointerEventScope {
                        while (true) {
                            val event = awaitPointerEvent()
                            val nowMs = System.currentTimeMillis()
                            val w = size.width.toFloat().coerceAtLeast(1f)
                            val h = size.height.toFloat().coerceAtLeast(1f)

                            for (change in event.changes) {
                                val pid = change.id.value
                                val pos = change.position
                                if (change.pressed && !change.previousPressed) {
                                    // Pointer DOWN
                                    val inUpperZone = pos.y < h * 0.42f
                                    var doubleTapHit = false
                                    if (inUpperZone && lastUpperTapMs > 0L && (nowMs - lastUpperTapMs) <= 340L) {
                                        val dist = kotlin.math.hypot(pos.x - lastUpperTapX, pos.y - lastUpperTapY)
                                        if (dist < w * 0.28f) {
                                            doubleTapHit = true
                                            lastUpperTapMs = 0L
                                            currentCycleCamera()
                                        }
                                    }
                                    activePointers[pid] = PlayfieldTouchState(
                                        startX = pos.x,
                                        startY = pos.y,
                                        lastX = pos.x,
                                        lastY = pos.y,
                                        downTimeMs = nowMs,
                                        maxTravelPx = 0f,
                                        suppressedCameraDoubleTap = doubleTapHit
                                    )
                                } else if (change.pressed) {
                                    // Pointer MOVE / HOLD
                                    val st = activePointers[pid]
                                    if (st != null && !st.suppressedCameraDoubleTap) {
                                        val dx = pos.x - st.lastX
                                        val travel = kotlin.math.hypot(pos.x - st.startX, pos.y - st.startY)
                                        st.maxTravelPx = maxOf(st.maxTravelPx, travel)
                                        if (st.maxTravelPx > 10f && kotlin.math.abs(dx) > 0.1f) {
                                            // Drag Right (dx > 0) -> decrease N (move right on screen)
                                            // Drag Left  (dx < 0) -> increase N (move left on screen)
                                            currentShiftLaneAnalog(-dx * 0.032f)
                                        }
                                        st.lastX = pos.x
                                        st.lastY = pos.y
                                    }
                                } else if (!change.pressed && change.previousPressed) {
                                    // Pointer UP
                                    val st = activePointers.remove(pid)
                                    if (st != null && !st.suppressedCameraDoubleTap) {
                                        val heldMs = nowMs - st.downTimeMs
                                        val isTap = st.maxTravelPx < 24f && heldMs < 280L
                                        if (isTap) {
                                            if (st.startY < h * 0.42f) {
                                                lastUpperTapMs = nowMs
                                                lastUpperTapX = st.startX
                                                lastUpperTapY = st.startY
                                            }
                                            if (st.startY >= h * 0.34f) {
                                                if (st.startX < w * 0.46f) {
                                                    currentShiftLane(+1) // Left side touch -> move LEFT
                                                } else if (st.startX > w * 0.54f) {
                                                    currentShiftLane(-1) // Right side touch -> move RIGHT
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            // Update side-hold steering based on any stationary held pointer in the steering zone
                            var sideDir = 0f
                            for (st in activePointers.values) {
                                if (!st.suppressedCameraDoubleTap && st.maxTravelPx < 26f && st.startY >= h * 0.34f) {
                                    sideDir = when {
                                        st.startX < w * 0.46f -> 1f  // Left side -> +N (screen Left)
                                        st.startX > w * 0.54f -> -1f // Right side -> -N (screen Right)
                                        else -> 0f
                                    }
                                    if (sideDir != 0f) break
                                }
                            }
                            heldSideSteer = sideDir
                        }
                    }
                }
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // TOP SPATIAL TELEMETRY COCKPIT STRIP
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    // Left Symmetric Cockpit Telemetry: Rank | Time | Phase
                    GlassCard(
                        shape = RoundedCornerShape(12.dp),
                        tintColor = Color(0xAD060C1A),
                        borderAccent = FintechBorderColor,
                        blurRadius = 16.dp
                    ) {
                        Row(
                            modifier = Modifier
                                .height(IntrinsicSize.Min)
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            GlassIconTile(
                                iconRes = R.drawable.ic_favori_crown,
                                tint = if (player.rank == 1) ArenaGold else Color(0xFFE2E8F0),
                                size = 28.dp,
                                iconSize = 15.dp
                            )
                            Column {
                                Text(
                                    text = "SIRA",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp, letterSpacing = 0.5.sp),
                                    color = Color(0xFF94A3B8)
                                )
                                Text(
                                    text = "${player.rank}/${snap.horses.size}",
                                    style = TextStyle(
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontFeatureSettings = "tnum",
                                        color = if (player.rank == 1) ArenaGold else Color.White
                                    )
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .width(1.dp)
                                    .fillMaxHeight()
                                    .background(FintechHairlineColor)
                            )
                            Column {
                                Text(
                                    text = "SÜRE / FAZ",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp, letterSpacing = 0.5.sp),
                                    color = Color(0xFF94A3B8)
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Text(
                                        text = raceClockStr,
                                        style = TextStyle(
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            fontFeatureSettings = "tnum",
                                            color = ArenaGold
                                        )
                                    )
                                    Text(
                                        text = "• ${snap.currentPhase.labelTr}",
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                        color = NeonCyan,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }

                    // Top Right: Audio + Symmetric Distance/Lane + Tune + Pause
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        AudioHudControl(
                            isMuted = isMuted,
                            masterVolume = state.settings.masterVolume,
                            onToggleMute = onToggleMute,
                            onVolumeChange = onVolumeChange
                        )
                        GlassCard(
                            shape = RoundedCornerShape(12.dp),
                            tintColor = Color(0xAD060C1A),
                            borderAccent = FintechBorderColor,
                            blurRadius = 16.dp
                        ) {
                            Row(
                                modifier = Modifier
                                    .height(IntrinsicSize.Min)
                                    .padding(start = 8.dp, end = 2.dp, top = 2.dp, bottom = 2.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    painter = painterResource(R.drawable.ic_lane_track),
                                    contentDescription = null,
                                    tint = NeonCyan,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(Modifier.width(5.dp))
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = "${remainingM}m",
                                        style = TextStyle(
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            fontFeatureSettings = "tnum",
                                            color = ArenaGold
                                        )
                                    )
                                    Text(
                                        text = "KULVAR ${player.lane}",
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp, letterSpacing = 0.4.sp),
                                        color = Color(0xFF94A3B8)
                                    )
                                }
                                Spacer(Modifier.width(4.dp))
                                Box(
                                    modifier = Modifier
                                        .width(1.dp)
                                        .fillMaxHeight(0.7f)
                                        .background(FintechHairlineColor)
                                )
                                IconButton(
                                    onClick = onToggleTuneOverlay,
                                    modifier = Modifier
                                        .size(44.dp)
                                        .testTag("tune_overlay_button")
                                ) {
                                    Icon(
                                        Icons.Default.Tune,
                                        contentDescription = "Fizik & Telemetri",
                                        tint = if (state.showTuneOverlay) ArenaGold else NeonCyan,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                IconButton(
                                    onClick = { onPauseChanged(true) },
                                    modifier = Modifier
                                        .size(44.dp)
                                        .testTag("pause_race_button")
                                ) {
                                    Icon(
                                        Icons.Default.Pause,
                                        contentDescription = "Duraklat",
                                        tint = Color.White,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // Cockpit Track Distance Progress Bar
                LinearProgressIndicator(
                    progress = { (player.distanceMeters / snap.raceDistanceMeters).coerceIn(0f, 1f) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .clip(RoundedCornerShape(3.dp)),
                    color = if (snap.isFlowActive) ArenaGold else NeonCyan,
                    trackColor = Color(0x551E293B)
                )

                // Control Mode + Multi-Camera Switcher + Dynamic Flight Pills
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (state.isReplayMode) {
                            GlassPill(
                                text = if (state.isFinalStretchReplay) "SON DÜZLÜK TEKRARI" else "YARIŞ TEKRARI",
                                color = ArenaGold
                            )
                        } else {
                            val nextMode = when (snap.controlMode) {
                                JockeyControlMode.MANUEL -> JockeyControlMode.AI_YARDIMCI
                                JockeyControlMode.AI_YARDIMCI -> JockeyControlMode.AI_OTOMATIK
                                JockeyControlMode.AI_OTOMATIK -> JockeyControlMode.MANUEL
                            }
                            GlassCard(
                                shape = RoundedCornerShape(10.dp),
                                tintColor = Color(0x9E060D1D),
                                borderAccent = NeonCyan.copy(alpha = 0.42f),
                                onClick = { onSwitchMode(nextMode) },
                                modifier = Modifier.testTag("toggle_ai_mode_pill")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(
                                        painter = painterResource(R.drawable.ic_telemetry_gauge),
                                        contentDescription = null,
                                        tint = NeonCyan,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Text(
                                        text = snap.controlMode.labelTr,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }

                        // Broadcast Multi-Camera Switcher
                        GlassCard(
                            shape = RoundedCornerShape(10.dp),
                            tintColor = Color(0x9E060D1D),
                            onClick = onCycleCamera,
                            borderAccent = ArenaGold.copy(alpha = 0.45f),
                            modifier = Modifier.testTag("camera_mode_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    painter = painterResource(R.drawable.ic_camera_lens),
                                    contentDescription = "Kamera Açısı",
                                    tint = ArenaGold,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = state.selectedCameraMode.labelTr,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        if (snap.isFinal30mPhotoZone || snap.isSlowMoPhotoFinish) {
                            GlassPill(text = "SON 30m FOTOFİNİŞ", color = ArenaGold)
                        }
                        if (player.draftBonus > 0.01f) {
                            GlassPill(
                                text = "DRAFT +%${(player.draftBonus * 100).roundToInt()}",
                                color = EmeraldOk
                            )
                        }
                        if (snap.isFlowActive) {
                            GlassPill(
                                text = "FLOW AKTİF",
                                color = ArenaGold,
                                icon = { Icon(Icons.Default.Bolt, contentDescription = null, tint = ArenaGold, modifier = Modifier.size(13.dp)) }
                            )
                        } else if (player.isBoxedIn) {
                            GlassPill(
                                text = "KAPANDIN!",
                                color = CrimsonDanger,
                                icon = { Icon(Icons.Default.WarningAmber, contentDescription = null, tint = CrimsonDanger, modifier = Modifier.size(13.dp)) }
                            )
                        }
                    }
                }

                // Mid Compact Spatial Wing: Left (4-row Tabular Leaderboard + Live Sparkline) | Right (Cockpit Radar + Corner Readout)
                if (!state.showTuneOverlay) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(
                            modifier = Modifier.width(152.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            // 4-Row Tabular Cockpit Standings Ticker
                            GlassCard(
                                shape = RoundedCornerShape(10.dp),
                                tintColor = Color(0x8C060C1A),
                                borderAccent = FintechBorderColor,
                                blurRadius = 12.dp
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 7.dp, vertical = 4.dp),
                                    verticalArrangement = Arrangement.spacedBy(1.5.dp)
                                ) {
                                    snap.horses.take(4).forEachIndexed { idx, h ->
                                        val gapBoy = ((leader.distanceMeters - h.distanceMeters).coerceAtLeast(0f)) / 2.4f
                                        val gapText = when {
                                            idx == 0 -> "Lider"
                                            gapBoy < 0.25f -> "Burun"
                                            else -> "+${String.format(Locale.US, "%.1f", gapBoy)}b"
                                        }
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(vertical = 0.5.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Text(
                                                text = "${idx + 1}.",
                                                style = TextStyle(
                                                    fontSize = 8.5.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    fontFeatureSettings = "tnum",
                                                    color = if (h.isPlayer) ArenaGold else Color(0xFF94A3B8)
                                                ),
                                                modifier = Modifier.width(12.dp)
                                            )
                                            SilkBadge(h.runner.silk, h.runner.no, size = 16.dp)
                                            Text(
                                                text = if (h.isPlayer) "SEN" else h.runner.name,
                                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp),
                                                color = if (h.isPlayer) ArenaGold else Color(0xFFE2E8F0),
                                                fontWeight = if (h.isPlayer) FontWeight.ExtraBold else FontWeight.Medium,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f)
                                            )
                                            Text(
                                                text = gapText,
                                                style = TextStyle(
                                                    fontSize = 8.5.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    fontFeatureSettings = "tnum",
                                                    color = if (idx == 0) EmeraldOk else Color(0xFFCBD5E1)
                                                )
                                            )
                                        }
                                        if (idx < minOf(3, snap.horses.size - 1)) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(0.5.dp)
                                                    .background(FintechHairlineColor)
                                            )
                                        }
                                    }
                                }
                            }

                            // Live Speed (Cyan) vs Stamina (Emerald) Micro-Sparkline Graph
                            GlassCard(
                                shape = RoundedCornerShape(10.dp),
                                tintColor = Color(0x8C060C1A),
                                borderAccent = FintechBorderColor,
                                blurRadius = 10.dp
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 7.dp, vertical = 4.dp),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(
                                                painter = painterResource(R.drawable.ic_chart_bars),
                                                contentDescription = null,
                                                tint = NeonCyan,
                                                modifier = Modifier.size(10.dp)
                                            )
                                            Text(
                                                text = "HIZ / STAMİNA",
                                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 7.5.sp, letterSpacing = 0.4.sp),
                                                color = Color(0xFF94A3B8)
                                            )
                                        }
                                        Text(
                                            text = "D' ${player.anaerobicD.roundToInt()}m",
                                            style = TextStyle(
                                                fontSize = 7.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                fontFeatureSettings = "tnum",
                                                color = EmeraldOk
                                            )
                                        )
                                    }
                                    TelemetrySparklineCanvas(
                                        primarySeries = speedHistory,
                                        secondarySeries = staminaHistory,
                                        primaryColor = NeonCyan,
                                        secondaryColor = EmeraldOk,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(19.dp)
                                    )
                                }
                            }
                        }

                        LiveOvalRadarCard(snap = snap)
                    }
                }

                // Live Telemetry & Physics Calibration Overlay (?tune=1)
                if (state.showTuneOverlay) {
                    TuneTelemetryPanel(
                        state = state,
                        snap = snap,
                        onUpdateTuning = onUpdateTuning
                    )
                }
            }

            // MIDDLE/LOWER SUBTITLE + AI COACH + SPATIAL COCKPIT DECK
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (!subtitleText.isNullOrBlank()) {
                    GlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        tintColor = Color(0xCC050914),
                        borderAccent = ArenaGold.copy(alpha = 0.42f)
                    ) {
                        Text(
                            text = subtitleText,
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                        )
                    }
                }

                if (snap.controlMode == JockeyControlMode.AI_YARDIMCI || player.isBoxedIn) {
                    GlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        tintColor = NeonCyan.copy(alpha = 0.14f),
                        borderAccent = NeonCyan.copy(alpha = 0.45f)
                    ) {
                        Text(
                            text = "Koç: ${snap.aiCoachHintTr}",
                            style = MaterialTheme.typography.labelSmall,
                            color = NeonCyan,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                        )
                    }
                }

                if (snap.elapsedSeconds < 6.0f && !state.isReplayMode) {
                    GlassCard(
                        modifier = Modifier.align(Alignment.CenterHorizontally),
                        shape = RoundedCornerShape(10.dp),
                        tintColor = Color(0x99050914),
                        borderAccent = FintechBorderColor,
                        blurRadius = 10.dp
                    ) {
                        Text(
                            text = "Sol / Sağ Dokun veya Kaydır: Yön  •  Üst Ekran 2x Dokun: Kamera",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFFE2E8F0),
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                        )
                    }
                }

                // Bottom Spatial Cockpit Deck: Concentric HIZLAN Pod | Symmetric Cockpit Telemetry Card | Concentric KAMÇI Pod
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    // LEFT THUMB: Concentric Double-Ring HIZLAN Pod (multi-touch hold)
                    Box(
                        modifier = Modifier
                            .size(90.dp)
                            .testTag("accelerate_button")
                            .clip(CircleShape)
                            .background(if (accelPressedUi) Color(0xE60D3055) else Color(0xCC091328))
                            .semantics { role = Role.Button }
                            .pointerInput(Unit) {
                                awaitPointerEventScope {
                                    while (true) {
                                        val event = awaitPointerEvent()
                                        val pressedNow = event.changes.any { it.pressed }
                                        if (pressedNow != accelPressedUi) {
                                            accelPressedUi = pressedNow
                                            onSetAccelerating(pressedNow)
                                        }
                                        event.changes.forEach { it.consume() }
                                    }
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(Modifier.fillMaxSize()) {
                            drawCircle(
                                color = (if (accelPressedUi) ArenaGold else NeonCyan).copy(alpha = 0.28f),
                                radius = size.minDimension * 0.48f,
                                style = Stroke(width = 1.5.dp.toPx())
                            )
                            drawCircle(
                                color = if (accelPressedUi) ArenaGold else NeonCyan,
                                radius = size.minDimension * 0.42f,
                                style = Stroke(width = (if (accelPressedUi) 4.dp else 3.dp).toPx())
                            )
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                painter = painterResource(R.drawable.ic_telemetry_gauge),
                                contentDescription = "Hızlan",
                                tint = if (accelPressedUi) ArenaGold else NeonCyan,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = "HIZLAN",
                                style = MaterialTheme.typography.labelLarge,
                                color = Color.White,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }

                    // CENTER: Spatial Cockpit Tempo Dial + 3-Column Symmetric Telemetry Matrix
                    GlassCard(
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 8.dp),
                        shape = RoundedCornerShape(16.dp),
                        tintColor = Color(0xB8060C1A),
                        borderAccent = FintechBorderColor,
                        blurRadius = 18.dp
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            TempoDialGauge(snap = snap)
                            val stmFrac = (player.stamina / player.staminaMax).coerceIn(0f, 1f)
                            val stmColor = when {
                                player.stamina > 50f -> EmeraldOk
                                player.stamina > 25f -> AmberWarn
                                else -> CrimsonDanger
                            }
                            FintechSymmetricRow(
                                items = listOf(
                                    FintechMetricItem(
                                        label = "HIZ",
                                        value = "${player.speedKmh.roundToInt()} km/h",
                                        accentColor = NeonCyan
                                    ),
                                    FintechMetricItem(
                                        label = "KALAN",
                                        value = "${remainingM}m",
                                        accentColor = ArenaGold
                                    )
                                ),
                                cellPaddingVertical = 4.dp
                            )
                            // Dedicated Stamina Bar (replaces stride count indicator)
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("stamina_bar"),
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            painter = painterResource(R.drawable.ic_stamina_bolt),
                                            contentDescription = "Stamina",
                                            tint = stmColor,
                                            modifier = Modifier.size(12.dp)
                                        )
                                        Text(
                                            text = "STAMİNA",
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, letterSpacing = 0.6.sp),
                                            color = Color(0xFFCBD5E1),
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    Text(
                                        text = "%${player.stamina.roundToInt()}",
                                        style = TextStyle(
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            fontFeatureSettings = "tnum",
                                            color = stmColor
                                        )
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(9.dp)
                                        .clip(RoundedCornerShape(5.dp))
                                        .background(Color(0x801E293B))
                                        .border(0.8.dp, stmColor.copy(alpha = 0.45f), RoundedCornerShape(5.dp))
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth(stmFrac)
                                            .fillMaxHeight()
                                            .clip(RoundedCornerShape(5.dp))
                                            .background(stmColor)
                                    )
                                }
                            }
                            // Whip Peak-to-Taper Surge Bar (fills to 100% when whipped, drains gradually)
                            val whipRemFrac = if (player.whipBoostTimer > 0f && player.whipBoostTotal > 0.1f) {
                                (player.whipBoostTimer / player.whipBoostTotal).coerceIn(0f, 1f)
                            } else 0f
                            if (whipRemFrac > 0f || snap.whipCooldownRemaining > 0f) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("whip_surge_bar"),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "KAMÇI İVMESİ",
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp, letterSpacing = 0.5.sp),
                                            color = ArenaGold,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "%${(whipRemFrac * 100f).roundToInt()}",
                                            style = TextStyle(
                                                fontSize = 9.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                fontFeatureSettings = "tnum",
                                                color = ArenaGold
                                            )
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(6.dp)
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(Color(0x801E293B))
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth(whipRemFrac)
                                                .fillMaxHeight()
                                                .clip(RoundedCornerShape(4.dp))
                                                .background(ArenaGold)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // RIGHT THUMB: Concentric Double-Ring Rhythm KAMÇI Pod
                    val canWhip = snap.whipCharges > 0 && snap.whipCooldownRemaining <= 0f
                    val currentTriggerWhip by rememberUpdatedState(onTriggerWhip)
                    Box(
                        modifier = Modifier
                            .size(90.dp)
                            .testTag("whip_button")
                            .clip(CircleShape)
                            .background(if (canWhip) Color(0xCC241505) else Color(0x9E0F172A))
                            .semantics {
                                role = Role.Button
                                onClick {
                                    if (canWhip) {
                                        currentTriggerWhip()
                                        true
                                    } else false
                                }
                            }
                            .pointerInput(canWhip) {
                                awaitPointerEventScope {
                                    while (true) {
                                        val event = awaitPointerEvent()
                                        val downHit = event.changes.any { it.pressed && !it.previousPressed }
                                        if (downHit && canWhip) {
                                            currentTriggerWhip()
                                        }
                                        event.changes.forEach { it.consume() }
                                    }
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        val whipPodBoostFrac = if (player.whipBoostTimer > 0f && player.whipBoostTotal > 0.1f) {
                            (player.whipBoostTimer / player.whipBoostTotal).coerceIn(0f, 1f)
                        } else 0f
                        Canvas(Modifier.fillMaxSize()) {
                            drawCircle(
                                color = Color.White.copy(alpha = 0.14f),
                                radius = size.minDimension * 0.45f,
                                style = Stroke(width = 4.dp.toPx())
                            )
                            if (whipPodBoostFrac > 0f) {
                                drawArc(
                                    color = ArenaGold.copy(alpha = 0.88f),
                                    startAngle = -90f,
                                    sweepAngle = 360f * whipPodBoostFrac,
                                    useCenter = false,
                                    style = Stroke(width = 3.2.dp.toPx(), cap = StrokeCap.Round)
                                )
                            }
                            drawArc(
                                color = if (canWhip) ArenaGold else Color(0xFF64748B),
                                startAngle = (snap.whipRhythmPhase * 360f) - 35f,
                                sweepAngle = 70f,
                                useCenter = false,
                                style = Stroke(width = 5.dp.toPx(), cap = StrokeCap.Round)
                            )
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                painter = painterResource(R.drawable.ic_whip_crop),
                                contentDescription = "Kamçı Kullan",
                                tint = if (canWhip) ArenaGold else Color(0xFF94A3B8),
                                modifier = Modifier.size(19.dp)
                            )
                            Text(
                                text = "KAMÇI",
                                style = MaterialTheme.typography.labelLarge,
                                color = if (canWhip) ArenaGold else Color(0xFF94A3B8),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                text = "${snap.whipCharges}/5",
                                style = TextStyle(fontSize = 10.sp, fontWeight = FontWeight.Bold, fontFeatureSettings = "tnum", color = Color.White)
                            )
                            if (snap.lastWhipFeedback != WhipFeedback.NONE) {
                                Text(
                                    text = snap.lastWhipFeedback.labelTr,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontSize = 8.sp,
                                    color = ArenaGold
                                )
                            }
                        }
                    }
                }
            }
        }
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
private fun TempoDialGauge(snap: SimulationSnapshot) {
    val zoneColor = when (snap.tempoZone) {
        TempoZone.GREEN -> EmeraldOk
        TempoZone.YELLOW -> AmberWarn
        TempoZone.LOW_RED, TempoZone.HIGH_RED -> CrimsonDanger
    }
    val delta = ((snap.playerHorse.speedMps - snap.targetSpeedMps) / (snap.greenBandHalfWidthMps * 2.5f))
        .coerceIn(-1f, 1f)
    val baseNeedleFrac = (delta + 1f) * 0.5f
    val whipBoostFrac = if (snap.playerHorse.whipBoostTimer > 0f && snap.playerHorse.whipBoostTotal > 0.1f) {
        (snap.playerHorse.whipBoostTimer / snap.playerHorse.whipBoostTotal).coerceIn(0f, 1f)
    } else 0f
    // When whipped, needle snaps immediately to full peak (1.0) and gradually glides back down
    val needleFrac = if (whipBoostFrac > 0f) {
        maxOf(baseNeedleFrac, 0.50f + 0.50f * whipBoostFrac)
    } else {
        baseNeedleFrac
    }
    val needleColor = if (whipBoostFrac > 0.05f) ArenaGold else Color.White

    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Canvas(
            modifier = Modifier
                .width(132.dp)
                .height(54.dp)
        ) {
            val w = size.width
            val h = size.height
            val radius = minOf(w * 0.44f, h * 0.86f)
            val cx = w * 0.5f
            val cy = h * 0.90f
            val arcTopLeft = Offset(cx - radius, cy - radius)
            val arcSize = androidx.compose.ui.geometry.Size(radius * 2f, radius * 2f)
            val stroke = Stroke(width = 8.dp.toPx(), cap = StrokeCap.Butt)

            drawArc(CrimsonDanger.copy(alpha = 0.72f), 180f, 36f, false, arcTopLeft, arcSize, style = stroke)
            drawArc(AmberWarn.copy(alpha = 0.82f), 216f, 28f, false, arcTopLeft, arcSize, style = stroke)
            drawArc(EmeraldOk, 244f, 52f, false, arcTopLeft, arcSize, style = stroke)
            drawArc(AmberWarn.copy(alpha = 0.82f), 296f, 28f, false, arcTopLeft, arcSize, style = stroke)
            drawArc(CrimsonDanger.copy(alpha = 0.72f), 324f, 36f, false, arcTopLeft, arcSize, style = stroke)

            if (whipBoostFrac > 0.01f) {
                drawArc(
                    color = ArenaGold.copy(alpha = 0.92f),
                    startAngle = 180f,
                    sweepAngle = 180f * whipBoostFrac,
                    useCenter = false,
                    topLeft = arcTopLeft,
                    size = arcSize,
                    style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                )
            }

            val angleRad = (PI + needleFrac * PI).toFloat()
            val nx = cx + cos(angleRad) * (radius * 0.85f)
            val ny = cy + sin(angleRad) * (radius * 0.85f)
            drawLine(needleColor, Offset(cx, cy), Offset(nx, ny), strokeWidth = 2.8.dp.toPx(), cap = StrokeCap.Round)
            drawCircle(if (whipBoostFrac > 0.05f) ArenaGold else zoneColor, radius = 4.5.dp.toPx(), center = Offset(cx, cy))
        }
        Text(
            text = if (whipBoostFrac > 0.05f) "KAMÇI GÜÇ • %${(whipBoostFrac * 100f).roundToInt()}" else "${snap.tempoZone.labelTr} • %${snap.tempoScore}",
            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
            color = if (whipBoostFrac > 0.05f) ArenaGold else zoneColor,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun TuneTelemetryPanel(
    state: DerbiUiState,
    snap: SimulationSnapshot,
    onUpdateTuning: (SimTuningConfig) -> Unit
) {
    val p = snap.playerHorse
    val t = state.tuningConfig
    val cornerLabel = if (snap.cornerLimitMps.isFinite()) {
        "${String.format(Locale.US, "%.1f", snap.cornerLimitMps * 3.6f)} km/h"
    } else "Düzlük"

    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        tintColor = Color(0xD9070E20),
        borderAccent = NeonCyan.copy(alpha = 0.5f)
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "TELEMETRİ & FİZİK (?tune=1)",
                    style = MaterialTheme.typography.labelSmall,
                    color = ArenaGold,
                    fontWeight = FontWeight.Bold
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    GlassCard(
                        shape = RoundedCornerShape(8.dp),
                        onClick = { onUpdateTuning(t.copy(gripScale = 1.0f, accScale = 1.0f, assist = 0.0f)) },
                        borderAccent = NeonCyan.copy(alpha = 0.5f)
                    ) {
                        Text("Sim", style = MaterialTheme.typography.labelSmall, color = NeonCyan, modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp))
                    }
                    GlassCard(
                        shape = RoundedCornerShape(8.dp),
                        onClick = { onUpdateTuning(t.copy(gripScale = 1.55f, accScale = 1.22f, assist = 0.80f)) },
                        borderAccent = ArenaGold.copy(alpha = 0.5f)
                    ) {
                        Text("Arcade", style = MaterialTheme.typography.labelSmall, color = ArenaGold, modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp))
                    }
                }
            }

            Text(
                text = "Hız ${String.format(Locale.US, "%.1f", p.speedKmh)} km/h • f=${String.format(Locale.US, "%.2f", p.strideFreqHz)}Hz • L=${String.format(Locale.US, "%.2f", p.strideLengthM)}m\n" +
                    "D'=${p.anaerobicD.roundToInt()}/${p.anaerobicDMax.roundToInt()}m • Viraj=$cornerLabel • Draft=%${(p.draftBonus * 100).roundToInt()} • ${state.telemetryFps}fps (${String.format(Locale.US, "%.2f", state.telemetrySimMs)}ms)",
                style = MaterialTheme.typography.labelSmall,
                color = Color(0xFFE2E8F0)
            )

            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("G:${String.format(Locale.US, "%.2f", t.gripScale)}", style = MaterialTheme.typography.labelSmall, color = NeonCyan, modifier = Modifier.width(52.dp))
                Slider(
                    value = t.gripScale,
                    onValueChange = { onUpdateTuning(t.copy(gripScale = it)) },
                    valueRange = 1.0f..1.8f,
                    modifier = Modifier.weight(1f).height(24.dp),
                    colors = SliderDefaults.colors(thumbColor = NeonCyan, activeTrackColor = NeonCyan)
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("A:${String.format(Locale.US, "%.2f", t.accScale)}", style = MaterialTheme.typography.labelSmall, color = ArenaGold, modifier = Modifier.width(52.dp))
                Slider(
                    value = t.accScale,
                    onValueChange = { onUpdateTuning(t.copy(accScale = it)) },
                    valueRange = 1.0f..1.3f,
                    modifier = Modifier.weight(1f).height(24.dp),
                    colors = SliderDefaults.colors(thumbColor = ArenaGold, activeTrackColor = ArenaGold)
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Y:${String.format(Locale.US, "%.2f", t.assist)}", style = MaterialTheme.typography.labelSmall, color = EmeraldOk, modifier = Modifier.width(52.dp))
                Slider(
                    value = t.assist,
                    onValueChange = { onUpdateTuning(t.copy(assist = it)) },
                    valueRange = 0.0f..1.0f,
                    modifier = Modifier.weight(1f).height(24.dp),
                    colors = SliderDefaults.colors(thumbColor = EmeraldOk, activeTrackColor = EmeraldOk)
                )
            }
        }
    }
}

@Composable
private fun LiveOvalRadarCard(snap: SimulationSnapshot) {
    val cornerText = if (snap.cornerLimitMps.isFinite()) {
        "Viraj Max ${String.format(Locale.US, "%.0f", snap.cornerLimitMps * 3.6f)} km/h"
    } else {
        "Düzlük • Tam Gaz"
    }
    GlassCard(
        shape = RoundedCornerShape(10.dp),
        tintColor = Color(0x8C060C1A),
        borderAccent = FintechBorderColor,
        blurRadius = 12.dp
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Canvas(
                modifier = Modifier
                    .width(108.dp)
                    .height(46.dp)
            ) {
                val halfL = snap.trackStraightL * 0.5f
                val rOuter = snap.trackTurnR + snap.trackWidthW
                val maxWorldX = halfL + rOuter + 14f
                val maxWorldZ = rOuter + 14f
                val scale = minOf(size.width / (maxWorldX * 2f), size.height / (maxWorldZ * 2f))
                val cx = size.width * 0.5f
                val cy = size.height * 0.5f

                val rectW = snap.trackStraightL * scale
                val rectH = snap.trackTurnR * 2f * scale
                drawRoundRect(
                    color = Color(0xFF334155),
                    topLeft = Offset(cx - rectW * 0.5f - rectH * 0.5f, cy - rectH * 0.5f),
                    size = androidx.compose.ui.geometry.Size(rectW + rectH, rectH),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(rectH * 0.5f, rectH * 0.5f),
                    style = Stroke(width = 5.5.dp.toPx())
                )

                val track = com.example.simulation.OvalTrack(
                    straightL = snap.trackStraightL,
                    turnR = snap.trackTurnR,
                    widthW = snap.trackWidthW,
                    finishS = snap.trackFinishS
                )
                val finIn = track.pose(snap.trackFinishS, -4f)
                val finOut = track.pose(snap.trackFinishS, snap.trackWidthW + 4f)
                drawLine(
                    color = ArenaGold,
                    start = Offset(cx + finIn.x * scale, cy + finIn.z * scale),
                    end = Offset(cx + finOut.x * scale, cy + finOut.z * scale),
                    strokeWidth = 2.dp.toPx()
                )

                snap.horses.filter { !it.isPlayer }.forEach { h ->
                    val px = cx + h.worldX * scale
                    val py = cy + h.worldZ * scale
                    drawCircle(
                        color = h.runner.silk.primaryColor,
                        radius = 2.8.dp.toPx(),
                        center = Offset(px, py)
                    )
                }
                val pl = snap.playerHorse
                val plX = cx + pl.worldX * scale
                val plY = cy + pl.worldZ * scale
                drawCircle(
                    color = if (snap.isFlowActive) ArenaGold else NeonCyan,
                    radius = 5.dp.toPx(),
                    center = Offset(plX, plY),
                    style = Stroke(width = 1.6.dp.toPx())
                )
                drawCircle(
                    color = Color.White,
                    radius = 2.6.dp.toPx(),
                    center = Offset(plX, plY)
                )
            }
            Box(
                modifier = Modifier
                    .width(108.dp)
                    .height(0.5.dp)
                    .background(FintechHairlineColor)
            )
            Text(
                text = cornerText,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp, fontFeatureSettings = "tnum"),
                color = if (snap.cornerLimitMps.isFinite()) AmberWarn else NeonCyan,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

private data class PlayfieldTouchState(
    val startX: Float,
    val startY: Float,
    var lastX: Float,
    var lastY: Float,
    val downTimeMs: Long,
    var maxTravelPx: Float,
    val suppressedCameraDoubleTap: Boolean
)

