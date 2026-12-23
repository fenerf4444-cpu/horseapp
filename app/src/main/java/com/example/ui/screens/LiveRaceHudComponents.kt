package com.example.ui.screens

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.simulation.HorseMood
import com.example.simulation.JockeyControlMode
import com.example.simulation.PaceGestureBand
import com.example.simulation.SimConfig
import com.example.simulation.SimTuningConfig
import com.example.simulation.SimulationSnapshot
import com.example.ui.arena.ArenaCameraMode
import com.example.ui.components.FintechBorderColor
import com.example.ui.components.GlassCard
import com.example.ui.components.TelemetrySparklineCanvas
import com.example.ui.components.toWeatherDisplayLabel
import com.example.ui.theme.AmberWarn
import com.example.ui.theme.ArenaGold
import com.example.ui.theme.ClayMint
import com.example.ui.theme.ClaySunnyGold
import com.example.ui.theme.ClaySunnyOrange
import com.example.ui.theme.CrimsonDanger
import com.example.ui.theme.EmeraldOk
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.NeonCyan
import com.example.viewmodel.DerbiUiState
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
internal fun TopActionCircleIcon(
    onClick: () -> Unit,
    bgColor: Color,
    borderColor: Color = Color.White.copy(alpha = 0.22f),
    testTag: String,
    content: @Composable () -> Unit
) {
    Box(
        modifier = Modifier
            .size(34.dp)
            .testTag(testTag)
            .clip(CircleShape)
            .background(bgColor)
            .border(1.dp, borderColor, CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        content()
    }
}

@Composable
internal fun CameraPerspectiveBar(
    selectedMode: ArenaCameraMode,
    onSelectCamera: (ArenaCameraMode) -> Unit,
    modifier: Modifier = Modifier,
    autoTvDirectorEnabled: Boolean = false,
    onToggleAutoTvDirector: () -> Unit = {}
) {
    val options = remember {
        listOf(
            Triple("Takip", ArenaCameraMode.CHASE, "cam_follow_btn"),
            Triple("Kask", ArenaCameraMode.JOCKEY_FPV, "cam_jockey_btn"),
            Triple("Geniş", ArenaCameraMode.CHASE_WIDE, "cam_wide_btn"),
            Triple("TV", ArenaCameraMode.TV_BROADCAST, "tv_camera_toggle"),
            Triple("Dron", ArenaCameraMode.HELICAM, "drone_camera_toggle"),
            Triple("360°", ArenaCameraMode.ORBIT_360, "cam_orbit360_btn")
        )
    }
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(Color(0x9E070E20))
            .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(14.dp))
            .padding(horizontal = 4.dp, vertical = 3.dp),
        horizontalArrangement = Arrangement.spacedBy(3.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        options.forEach { (label, mode, tag) ->
            val selected = !autoTvDirectorEnabled && selectedMode == mode
            val accent = when (mode) {
                ArenaCameraMode.JOCKEY_FPV -> ClaySunnyGold
                ArenaCameraMode.CHASE_WIDE -> ClayMint
                ArenaCameraMode.TV_BROADCAST -> ArenaGold
                ArenaCameraMode.HELICAM -> NeonCyan
                ArenaCameraMode.ORBIT_360 -> ClaySunnyOrange
                else -> Color(0xFF60A5FA)
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .minimumInteractiveComponentSize()
                    .testTag(tag)
                    .clickable { onSelectCamera(mode) },
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(30.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(
                            if (selected) Brush.verticalGradient(
                                listOf(accent.copy(alpha = 0.34f), accent.copy(alpha = 0.16f))
                            ) else Brush.verticalGradient(
                                listOf(Color(0x661E293B), Color(0x660F172A))
                            )
                        )
                        .border(
                            width = if (selected) 1.2.dp else 0.7.dp,
                            color = if (selected) accent else Color.White.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(10.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                        color = if (selected) Color.White else Color(0xFFCBD5E1),
                        fontWeight = if (selected) FontWeight.Black else FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
        val autoAccent = ClaySunnyGold
        Box(
            modifier = Modifier
                .weight(1.18f)
                .minimumInteractiveComponentSize()
                .testTag("auto_tv_director_toggle")
                .clickable(onClick = onToggleAutoTvDirector),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(30.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(
                        if (autoTvDirectorEnabled) Brush.verticalGradient(
                            listOf(autoAccent.copy(alpha = 0.42f), ClaySunnyOrange.copy(alpha = 0.24f))
                        ) else Brush.verticalGradient(
                            listOf(Color(0x661E293B), Color(0x660F172A))
                        )
                    )
                    .border(
                        width = if (autoTvDirectorEnabled) 1.3.dp else 0.7.dp,
                        color = if (autoTvDirectorEnabled) autoAccent else Color.White.copy(alpha = 0.20f),
                        shape = RoundedCornerShape(10.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (autoTvDirectorEnabled) "Oto TV ●" else "Oto TV",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp),
                    color = if (autoTvDirectorEnabled) autoAccent else Color(0xFFE2E8F0),
                    fontWeight = if (autoTvDirectorEnabled) FontWeight.Black else FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
internal fun Orbit360QuickBar(
    autoRotate: Boolean,
    onSelectPreset: (Float, Float, Float) -> Unit,
    onToggleAutoRotate: () -> Unit,
    onZoomDelta: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0xAD070E20))
            .border(1.dp, ClaySunnyOrange.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
            .padding(horizontal = 6.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        val presets = remember {
            listOf(
                Triple("Yan", 1.57f, 0.22f to 5.4f),
                Triple("Ön", 0.08f, 0.24f to 5.6f),
                Triple("Arka", 3.14f, 0.28f to 5.6f),
                Triple("3/4", 0.72f, 0.34f to 5.2f)
            )
        }
        presets.forEach { (label, yaw, pitchDist) ->
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(28.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0x801E293B))
                    .border(0.8.dp, Color.White.copy(alpha = 0.18f), RoundedCornerShape(8.dp))
                    .clickable { onSelectPreset(yaw, pitchDist.first, pitchDist.second) },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                )
            }
        }
        Box(
            modifier = Modifier
                .weight(1f)
                .height(28.dp)
                .testTag("orbit360_autorotate_btn")
                .clip(RoundedCornerShape(8.dp))
                .background(if (autoRotate) ClaySunnyOrange.copy(alpha = 0.34f) else Color(0x801E293B))
                .border(0.8.dp, if (autoRotate) ClaySunnyOrange else Color.White.copy(alpha = 0.18f), RoundedCornerShape(8.dp))
                .clickable(onClick = onToggleAutoRotate),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = if (autoRotate) "Tur ✓" else "360 Tur",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                color = if (autoRotate) ClaySunnyGold else Color.White,
                fontWeight = FontWeight.ExtraBold
            )
        }
        Box(
            modifier = Modifier
                .width(30.dp)
                .height(28.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(Color(0x801E293B))
                .border(0.8.dp, Color.White.copy(alpha = 0.18f), RoundedCornerShape(8.dp))
                .clickable { onZoomDelta(-0.9f) },
            contentAlignment = Alignment.Center
        ) {
            Text("+", color = Color.White, fontWeight = FontWeight.Black, fontSize = 13.sp)
        }
        Box(
            modifier = Modifier
                .width(30.dp)
                .height(28.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(Color(0x801E293B))
                .border(0.8.dp, Color.White.copy(alpha = 0.18f), RoundedCornerShape(8.dp))
                .clickable { onZoomDelta(+0.9f) },
            contentAlignment = Alignment.Center
        ) {
            Text("−", color = Color.White, fontWeight = FontWeight.Black, fontSize = 13.sp)
        }
    }
}

@Composable
internal fun CompactStandingsTicker(
    snap: SimulationSnapshot,
    modifier: Modifier = Modifier
) {
    val top3 = snap.horses.take(3)
    val player = snap.playerHorse
    val items = remember(top3, player.rank, player.runner.compoundId) {
        if (top3.any { it.isPlayer }) top3 else top3 + player
    }
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(Color(0xB0070E20))
            .border(1.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(14.dp))
            .padding(horizontal = 9.dp, vertical = 4.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items.forEach { h ->
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        text = "${h.rank}.",
                        style = TextStyle(
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            fontFeatureSettings = "tnum",
                            color = if (h.isPlayer) ClaySunnyGold else Color(0xFF94A3B8)
                        )
                    )
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(h.runner.silk.primaryColor)
                    )
                    Text(
                        text = if (h.isPlayer) "SEN" else h.runner.name,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                        color = if (h.isPlayer) ClaySunnyGold else Color.White,
                        fontWeight = if (h.isPlayer) FontWeight.Black else FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
internal fun LiveOvalRadarCompact(snap: SimulationSnapshot) {
    GlassCard(
        shape = RoundedCornerShape(16.dp),
        tintColor = Color(0xCC070E20),
        borderAccent = FintechBorderColor,
        blurRadius = 12.dp
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 5.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(
                modifier = Modifier
                    .width(66.dp)
                    .height(36.dp)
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
                    size = Size(rectW + rectH, rectH),
                    cornerRadius = CornerRadius(rectH * 0.5f, rectH * 0.5f),
                    style = Stroke(width = 4.dp.toPx())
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
                    strokeWidth = 1.8.dp.toPx()
                )

                snap.horses.filter { !it.isPlayer }.forEach { h ->
                    val px = cx + h.worldX * scale
                    val py = cy + h.worldZ * scale
                    drawCircle(
                        color = h.runner.silk.primaryColor,
                        radius = 2.2.dp.toPx(),
                        center = Offset(px, py)
                    )
                }
                val pl = snap.playerHorse
                val plX = cx + pl.worldX * scale
                val plY = cy + pl.worldZ * scale
                drawCircle(
                    color = if (snap.isFlowActive) ArenaGold else NeonCyan,
                    radius = 4.2.dp.toPx(),
                    center = Offset(plX, plY),
                    style = Stroke(width = 1.4.dp.toPx())
                )
                drawCircle(
                    color = Color.White,
                    radius = 2.2.dp.toPx(),
                    center = Offset(plX, plY)
                )
            }
        }
    }
}

/**
 * Peripheral HUD curved cleanly around the horse:
 * - Above horse: compact speed + remaining distance pill (+ boxed-in / SON SPURT / spook badges)
 * - Left arc: tempo band (style ideal band + live throttle needle)
 * - Right arc: stamina (green -> yellow -> red)
 * - Draft wind lines when slipstream draft is active
 * - Under horse: stride-synced whip pulse ring in final 400m (or blue reins-rhythm ring mid-race)
 */
@Composable
internal fun HorsePeripheralHud(
    snap: SimulationSnapshot,
    remainingM: Int,
    reinsPulseAlpha: Float,
    whipTapLabel: String?,
    whipTapQuality: Float,
    modifier: Modifier = Modifier
) {
    val player = snap.playerHorse
    val stmFrac = (player.stamina / player.staminaMax.coerceAtLeast(1f)).coerceIn(0f, 1f)
    val stmColor = when {
        player.stamina >= 50f -> EmeraldOk
        player.stamina >= 20f -> AmberWarn
        else -> CrimsonDanger
    }

    val throttle = snap.lockedThrottleLevel.coerceIn(0f, 1f)
    val swMin = snap.sweetSpotMin.coerceIn(0.05f, 0.90f)
    val swMax = snap.sweetSpotMax.coerceIn(swMin + 0.08f, 0.98f)
    val needleColor = when {
        snap.reinsHeld -> NeonCyan
        player.isStyleRestless -> CrimsonDanger
        player.inSweetSpot -> EmeraldOk
        else -> ClaySunnyGold
    }
    val inFinal400 = remainingM <= 400
    val isBoxed = player.isBoxedIn || player.blockedLevel > 0.55f

    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {
        // Draft slipstream wind streaks when drafting behind an opponent
        if (player.isDrafting) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("draft_wind_lines")
            ) {
                val cx = size.width * 0.5f
                val cy = size.height * 0.5f
                val phase = (snap.elapsedSeconds * 3.8f) % 1f
                val streakCol = NeonCyan.copy(alpha = (0.28f + player.draftBonus * 6f).coerceIn(0.25f, 0.72f))
                for (i in 0..5) {
                    val side = if (i % 2 == 0) -1f else 1f
                    val xOff = side * (64.dp.toPx() + (i / 2) * 22.dp.toPx())
                    val yStart = cy - 95.dp.toPx() + ((phase + i * 0.23f) % 1f) * 140.dp.toPx()
                    drawLine(
                        color = streakCol,
                        start = Offset(cx + xOff, yStart),
                        end = Offset(cx + xOff * 0.90f, yStart + 34.dp.toPx()),
                        strokeWidth = 2.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }
            }
        }

        // Left Tempo Arc + Right Stamina Arc in sleek lower peripheral dial
        Canvas(
            modifier = Modifier
                .size(176.dp)
                .testTag("horse_peripheral_arcs")
        ) {
            val strokeW = 4.8.dp.toPx()
            val pad = 10.dp.toPx()
            val arcSize = Size(size.width - pad * 2, size.height - pad * 2)
            val tl = Offset(pad, pad)
            val radius = arcSize.width * 0.5f
            val cx = size.width * 0.5f
            val cy = size.height * 0.5f

            // LEFT ARC (TEMPO): 135 deg -> 225 deg (90 deg sweep upward on left side)
            val leftStart = 135f
            val leftSweep = 90f
            drawArc(
                color = Color(0x99081124),
                startAngle = leftStart,
                sweepAngle = leftSweep,
                useCenter = false,
                topLeft = tl,
                size = arcSize,
                style = Stroke(width = strokeW + 2.5.dp.toPx(), cap = StrokeCap.Round)
            )
            // Soft outer glow when player is in the ideal tempo sweet-spot
            if (player.inSweetSpot) {
                drawArc(
                    color = EmeraldOk.copy(alpha = 0.24f),
                    startAngle = leftStart + leftSweep * swMin,
                    sweepAngle = leftSweep * (swMax - swMin),
                    useCenter = false,
                    topLeft = tl,
                    size = arcSize,
                    style = Stroke(width = strokeW + 8.dp.toPx(), cap = StrokeCap.Round)
                )
            }
            // Style Ideal Band inside left arc
            drawArc(
                color = EmeraldOk.copy(alpha = if (player.inSweetSpot) 0.88f else 0.45f),
                startAngle = leftStart + leftSweep * swMin,
                sweepAngle = leftSweep * (swMax - swMin),
                useCenter = false,
                topLeft = tl,
                size = arcSize,
                style = Stroke(width = strokeW + 2.dp.toPx(), cap = StrokeCap.Round)
            )
            // Sweet-spot boundary tick marks
            for (bound in arrayOf(swMin, swMax)) {
                val bRad = ((leftStart + leftSweep * bound) * PI / 180.0)
                val cosB = cos(bRad).toFloat()
                val sinB = sin(bRad).toFloat()
                drawLine(
                    color = Color.White.copy(alpha = 0.58f),
                    start = Offset(cx + (radius - 4.5.dp.toPx()) * cosB, cy + (radius - 4.5.dp.toPx()) * sinB),
                    end = Offset(cx + (radius + 4.5.dp.toPx()) * cosB, cy + (radius + 4.5.dp.toPx()) * sinB),
                    strokeWidth = 1.4.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }
            // Live Throttle Needle dot with outer luminous halo
            val needleAngleRad = ((leftStart + leftSweep * throttle) * PI / 180.0)
            val nx = cx + radius * cos(needleAngleRad).toFloat()
            val ny = cy + radius * sin(needleAngleRad).toFloat()
            drawCircle(color = needleColor.copy(alpha = 0.30f), radius = 9.5.dp.toPx(), center = Offset(nx, ny))
            drawCircle(color = Color.White, radius = 5.6.dp.toPx(), center = Offset(nx, ny))
            drawCircle(color = needleColor, radius = 3.6.dp.toPx(), center = Offset(nx, ny))

            // RIGHT ARC (STAMINA): 45 deg -> -45 deg (90 deg sweep upward from bottom-right)
            val rightBottom = 45f
            val rightSweep = -90f
            drawArc(
                color = Color(0x99081124),
                startAngle = rightBottom,
                sweepAngle = rightSweep,
                useCenter = false,
                topLeft = tl,
                size = arcSize,
                style = Stroke(width = strokeW + 2.5.dp.toPx(), cap = StrokeCap.Round)
            )
            if (stmFrac > 0.01f) {
                drawArc(
                    color = stmColor.copy(alpha = 0.22f),
                    startAngle = rightBottom,
                    sweepAngle = rightSweep * stmFrac,
                    useCenter = false,
                    topLeft = tl,
                    size = arcSize,
                    style = Stroke(width = strokeW + 7.dp.toPx(), cap = StrokeCap.Round)
                )
                drawArc(
                    color = stmColor,
                    startAngle = rightBottom,
                    sweepAngle = rightSweep * stmFrac,
                    useCenter = false,
                    topLeft = tl,
                    size = arcSize,
                    style = Stroke(width = strokeW, cap = StrokeCap.Round)
                )
                val endRad = ((rightBottom + rightSweep * stmFrac) * PI / 180.0)
                val sx = cx + radius * cos(endRad).toFloat()
                val sy = cy + radius * sin(endRad).toFloat()
                drawCircle(color = Color.White.copy(alpha = 0.85f), radius = 3.dp.toPx(), center = Offset(sx, sy))
            }
        }

        // Top Compact Speed + Distance + Urgent Warnings above horse
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 4.dp)
                .testTag("horse_compact_hud"),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            val gaitBadge: Pair<String, Color> = when {
                snap.isSuperSpurtActive -> "SON SPURT" to ClaySunnyGold
                player.stamina < 18f && player.speedMps < 11.5f -> "YORGUN" to CrimsonDanger
                snap.reinsHeld -> "DİZGİN" to NeonCyan
                throttle >= 0.88f && player.speedMps >= 14.2f -> "ZORLA" to ClaySunnyOrange
                player.speedMps >= 13.5f -> "DÖRTNAL" to EmeraldOk
                player.speedMps >= 9.0f -> "KENTER" to Color(0xFF93C5FD)
                player.speedMps >= 5.0f -> "TIRAS" to Color(0xFFCBD5E1)
                player.speedMps >= 1.2f -> "YÜRÜYÜŞ" to Color(0xFF94A3B8)
                else -> "BEKLEME" to Color(0xFF94A3B8)
            }
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(Color(0xB8070E20))
                    .border(
                        width = 1.dp,
                        color = when {
                            snap.isSuperSpurtActive -> ClaySunnyGold
                            player.inSweetSpot -> EmeraldOk.copy(alpha = 0.65f)
                            else -> Color.White.copy(alpha = 0.22f)
                        },
                        shape = RoundedCornerShape(50)
                    )
                    .padding(horizontal = 10.dp, vertical = 3.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${player.speedKmh.roundToInt()} km/sa",
                    style = TextStyle(
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        fontFeatureSettings = "tnum",
                        color = Color.White
                    )
                )
                Text(
                    text = "•",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFF94A3B8)
                )
                Text(
                    text = "${remainingM}m",
                    style = TextStyle(
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                        fontFeatureSettings = "tnum",
                        color = if (inFinal400) ClaySunnyGold else NeonCyan
                    )
                )
                Text(
                    text = gaitBadge.first,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 8.5.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 0.4.sp
                    ),
                    color = gaitBadge.second,
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(gaitBadge.second.copy(alpha = 0.14f))
                        .padding(horizontal = 5.dp, vertical = 1.dp)
                )
            }

            if (isBoxed) {
                Box(
                    modifier = Modifier
                        .testTag("boxed_in_warning")
                        .clip(RoundedCornerShape(50))
                        .background(CrimsonDanger.copy(alpha = 0.90f))
                        .padding(horizontal = 8.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = "SIKIŞTI!",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp, fontWeight = FontWeight.Black),
                        color = Color.White
                    )
                }
            } else if (snap.isSuperSpurtActive) {
                Box(
                    modifier = Modifier
                        .testTag("super_spurt_badge")
                        .clip(RoundedCornerShape(50))
                        .background(Brush.horizontalGradient(listOf(ClaySunnyGold, ClaySunnyOrange)))
                        .padding(horizontal = 9.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = "SON SPURT!",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp, fontWeight = FontWeight.Black),
                        color = Color(0xFF070E20)
                    )
                }
            } else if (snap.isWhipSpooked) {
                Box(
                    modifier = Modifier
                        .testTag("whip_spook_badge")
                        .clip(RoundedCornerShape(50))
                        .background(CrimsonDanger.copy(alpha = 0.92f))
                        .padding(horizontal = 9.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = "İRKİLDİ!",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp, fontWeight = FontWeight.Black),
                        color = Color.White
                    )
                }
            }
        }

        // Bottom Stride Whip Pulse Ring (final 400m) / Blue Reins Rhythm Ring (mid-race)
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 2.dp)
                .size(54.dp)
                .testTag("whip_rhythm_ring"),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val cx = size.width * 0.5f
                val cy = size.height * 0.5f
                val maxR = size.minDimension * 0.44f
                if (inFinal400) {
                    // Stride-synced pulse ring peaking at stridePhase ~ 0/1 (sweet spot ±70ms)
                    val strideAlign = ((cos(player.stridePhase * 2f * PI.toFloat()) + 1f) * 0.5f).coerceIn(0f, 1f)
                    val ringR = maxR * (0.64f + 0.34f * strideAlign)
                    val ringColor = when {
                        snap.isWhipSpooked -> CrimsonDanger
                        snap.isSuperSpurtActive -> ClaySunnyGold
                        strideAlign >= 0.80f -> ClaySunnyGold
                        else -> Color.White.copy(alpha = 0.65f)
                    }
                    if (strideAlign >= 0.80f || snap.isSuperSpurtActive) {
                        drawCircle(
                            color = ringColor.copy(alpha = 0.18f + 0.14f * strideAlign),
                            radius = ringR + 4.dp.toPx(),
                            center = Offset(cx, cy)
                        )
                    }
                    drawCircle(
                        color = ringColor.copy(alpha = if (snap.isWhipSpooked) 0.92f else 0.42f + 0.52f * strideAlign),
                        radius = ringR,
                        center = Offset(cx, cy),
                        style = Stroke(width = (2.2f + 2.2f * strideAlign).dp.toPx())
                    )
                    // Inner charge segments (max 5)
                    val pad = 7.dp.toPx()
                    val sz = Size(size.width - pad * 2, size.height - pad * 2)
                    for (i in 0 until SimConfig.WHIP_MAX_CHARGES) {
                        val lit = i < snap.whipCharges
                        drawArc(
                            color = if (lit) ringColor else Color.White.copy(alpha = 0.14f),
                            startAngle = -90f + i * 72f + 6f,
                            sweepAngle = 60f,
                            useCenter = false,
                            topLeft = Offset(pad, pad),
                            size = sz,
                            style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round)
                        )
                    }
                } else {
                    // Mid-race blue reins-rhythm ring (1..5 charges + tap blue pulse)
                    val pulseScale = 1f + 0.24f * reinsPulseAlpha
                    val pad = 8.dp.toPx()
                    val sz = Size(size.width - pad * 2, size.height - pad * 2)
                    for (i in 0 until 5) {
                        val lit = i < snap.reinsRhythmCount
                        drawArc(
                            color = if (lit) NeonCyan else Color.White.copy(alpha = 0.14f),
                            startAngle = -90f + i * 72f + 6f,
                            sweepAngle = 60f,
                            useCenter = false,
                            topLeft = Offset(pad, pad),
                            size = sz,
                            style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round)
                        )
                    }
                    if (reinsPulseAlpha > 0.02f) {
                        drawCircle(
                            color = NeonCyan.copy(alpha = reinsPulseAlpha * 0.22f),
                            radius = maxR * 0.80f * pulseScale,
                            center = Offset(cx, cy)
                        )
                        drawCircle(
                            color = NeonCyan.copy(alpha = reinsPulseAlpha * 0.85f),
                            radius = maxR * 0.72f * pulseScale,
                            center = Offset(cx, cy),
                            style = Stroke(width = 3.dp.toPx())
                        )
                    }
                }
            }

            if (whipTapLabel != null) {
                val badgeCol = when {
                    whipTapQuality >= 0.85f -> ClaySunnyGold
                    whipTapQuality >= 0.40f -> EmeraldOk
                    else -> CrimsonDanger
                }
                Text(
                    text = whipTapLabel,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp, fontWeight = FontWeight.Black),
                    color = badgeCol
                )
            } else if (inFinal400) {
                Text(
                    text = "${snap.whipCharges}",
                    style = TextStyle(
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                        fontFeatureSettings = "tnum",
                        color = if (snap.isWhipSpooked) CrimsonDanger else ClaySunnyGold
                    )
                )
            } else if (snap.reinsRhythmCount > 0) {
                Text(
                    text = "${snap.reinsRhythmCount}/5",
                    style = TextStyle(
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        fontFeatureSettings = "tnum",
                        color = NeonCyan
                    )
                )
            }
        }
    }
}

/**
 * Floating translucent thumb ring drawn exclusively when the player touches the lower 70% riding surface.
 */
@Composable
internal fun FloatingThumbRingOverlay(
    visible: Boolean,
    thumbX: Float,
    thumbY: Float,
    steer: Float,
    paceBand: PaceGestureBand,
    modifier: Modifier = Modifier
) {
    if (!visible) return
    val ringColor = when (paceBand) {
        PaceGestureBand.URGE -> ClaySunnyGold
        PaceGestureBand.REINS -> NeonCyan
        PaceGestureBand.NEUTRAL -> Color.White
    }
    Canvas(
        modifier = modifier
            .fillMaxSize()
            .testTag("thumb_ring_indicator")
    ) {
        val baseR = 35.dp.toPx()
        val center = Offset(thumbX, thumbY)
        // Outer radial halo
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    ringColor.copy(alpha = 0.24f),
                    ringColor.copy(alpha = 0.06f),
                    Color.Transparent
                ),
                center = center,
                radius = baseR * 1.45f
            ),
            radius = baseR * 1.45f,
            center = center
        )
        // Outer translucent rim + crisp primary ring
        drawCircle(
            color = ringColor.copy(alpha = 0.22f),
            radius = baseR * 1.18f,
            center = center,
            style = Stroke(width = 1.2.dp.toPx())
        )
        drawCircle(
            color = ringColor.copy(alpha = 0.74f),
            radius = baseR,
            center = center,
            style = Stroke(width = 2.6.dp.toPx())
        )
        // Subtle inner precision ring
        drawCircle(
            color = Color.White.copy(alpha = 0.26f),
            radius = baseR * 0.42f,
            center = center,
            style = Stroke(width = 1.dp.toPx())
        )
        // Directional steer & pace vector line + dot
        val dotOffsetX = steer.coerceIn(-1f, 1f) * (baseR * 0.58f)
        val dotOffsetY = when (paceBand) {
            PaceGestureBand.URGE -> -baseR * 0.48f
            PaceGestureBand.REINS -> baseR * 0.48f
            PaceGestureBand.NEUTRAL -> 0f
        }
        val dotCenter = Offset(center.x + dotOffsetX, center.y + dotOffsetY)
        drawLine(
            color = ringColor.copy(alpha = 0.55f),
            start = center,
            end = dotCenter,
            strokeWidth = 2.dp.toPx(),
            cap = StrokeCap.Round
        )
        drawCircle(
            color = ringColor.copy(alpha = 0.35f),
            radius = 8.5.dp.toPx(),
            center = dotCenter
        )
        drawCircle(
            color = ringColor.copy(alpha = 0.94f),
            radius = 5.2.dp.toPx(),
            center = dotCenter
        )
    }
}

@Composable
internal fun TuneTelemetryPanel(
    state: DerbiUiState,
    snap: SimulationSnapshot,
    speedHistory: List<Float>,
    staminaHistory: List<Float>,
    onUpdateTuning: (SimTuningConfig) -> Unit,
    onSwitchMode: (JockeyControlMode) -> Unit
) {
    val p = snap.playerHorse
    val t = state.tuningConfig
    val cornerLabel = if (snap.cornerLimitMps.isFinite()) {
        "${String.format(Locale.US, "%.1f", snap.cornerLimitMps * 3.6f)} km/h"
    } else "Düzlük"

    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        tintColor = Color(0xDF070E20),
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
                    val nextMode = when (snap.controlMode) {
                        JockeyControlMode.MANUEL -> JockeyControlMode.AI_YARDIMCI
                        JockeyControlMode.AI_YARDIMCI -> JockeyControlMode.AI_OTOMATIK
                        JockeyControlMode.AI_OTOMATIK -> JockeyControlMode.MANUEL
                    }
                    GlassCard(
                        shape = RoundedCornerShape(8.dp),
                        onClick = { onSwitchMode(nextMode) },
                        borderAccent = ClayMint.copy(alpha = 0.6f),
                        modifier = Modifier.testTag("toggle_ai_mode_pill")
                    ) {
                        Text(
                            text = snap.controlMode.labelTr,
                            style = MaterialTheme.typography.labelSmall,
                            color = ClayMint,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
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
                text = "Hız ${String.format(Locale.US, "%.1f", p.speedKmh)} km/h • Pist=${snap.trackCondition.toWeatherDisplayLabel()} • f=${String.format(Locale.US, "%.2f", p.strideFreqHz)}Hz\n" +
                    "D'=${p.anaerobicD.roundToInt()}/${p.anaerobicDMax.roundToInt()}m • Viraj=$cornerLabel • Denge=%${(p.balanceScore * 100).roundToInt()} • ${state.telemetryFps}fps",
                style = MaterialTheme.typography.labelSmall,
                color = Color(0xFFE2E8F0)
            )

            TelemetrySparklineCanvas(
                primarySeries = speedHistory,
                secondarySeries = staminaHistory,
                primaryColor = NeonCyan,
                secondaryColor = EmeraldOk,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(22.dp)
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
internal fun WindAndMoodStrip(
    snap: SimulationSnapshot,
    modifier: Modifier = Modifier
) {
    val mood = snap.playerHorse.mood
    val moodColor = when (mood) {
        HorseMood.COSKULU -> ClaySunnyGold
        HorseMood.DENGELI -> EmeraldOk
        HorseMood.SAKIN -> NeonCyan
        HorseMood.HIRSLI -> ClaySunnyOrange
        HorseMood.HUYSUZ -> CrimsonDanger
    }
    val windKmh = snap.windKmh.roundToInt()
    val headwind = snap.playerHeadwindMps
    val windArrow = when {
        headwind > 1.2f -> "↓"
        headwind < -1.2f -> "↑"
        snap.playerCrosswindMps > 0.8f -> "→"
        snap.playerCrosswindMps < -0.8f -> "←"
        else -> "↗"
    }
    val windColor = when {
        headwind > 1.5f -> AmberWarn
        headwind < -1.5f -> EmeraldOk
        else -> Color(0xFFCBD5E1)
    }
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .testTag("horse_mood_chip")
                .clip(RoundedCornerShape(50))
                .background(Color(0xB8070E20))
                .border(1.dp, moodColor.copy(alpha = 0.55f), RoundedCornerShape(50))
                .padding(horizontal = 8.dp, vertical = 2.dp)
        ) {
            Text(
                text = "Ruh Hali: ${mood.labelTr}",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp, fontWeight = FontWeight.ExtraBold),
                color = moodColor,
                maxLines = 1
            )
        }
        if (windKmh >= 1) {
            val windLabel = when {
                headwind > 1.5f -> "$windArrow $windKmh km/sa Karşı"
                headwind < -1.5f -> "$windArrow $windKmh km/sa Arka"
                else -> "$windArrow $windKmh km/sa"
            }
            Box(
                modifier = Modifier
                    .testTag("race_wind_chip")
                    .clip(RoundedCornerShape(50))
                    .background(Color(0xB8070E20))
                    .border(1.dp, windColor.copy(alpha = 0.48f), RoundedCornerShape(50))
                    .padding(horizontal = 8.dp, vertical = 2.dp)
            ) {
                Text(
                    text = windLabel,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold,
                        fontFeatureSettings = "tnum"
                    ),
                    color = windColor,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
internal fun LiveAiCallerPill(
    subtitleText: String,
    modifier: Modifier = Modifier
) {
    val pulse by rememberInfiniteTransition(label = "ai_caller_eq").animateFloat(
        initialValue = 0.35f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(420),
            repeatMode = RepeatMode.Reverse
        ),
        label = "eq_bar"
    )
    Row(
        modifier = modifier
            .testTag("live_ai_caller_pill")
            .clip(RoundedCornerShape(16.dp))
            .background(Color(0xDC08132B))
            .border(1.2.dp, ClaySunnyGold.copy(alpha = 0.72f), RoundedCornerShape(16.dp))
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            verticalAlignment = Alignment.Bottom,
            modifier = Modifier.height(14.dp)
        ) {
            val h1 = (5 + 9 * pulse).dp
            val h2 = (14 - 8 * pulse).dp
            val h3 = (7 + 6 * pulse).dp
            Box(Modifier.width(3.dp).height(h1).clip(CircleShape).background(ClaySunnyGold))
            Box(Modifier.width(3.dp).height(h2).clip(CircleShape).background(NeonCyan))
            Box(Modifier.width(3.dp).height(h3).clip(CircleShape).background(ClaySunnyGold))
        }
        Column(modifier = Modifier.weight(1f, fill = false)) {
            Text(
                text = "CANLI SPİKER",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 8.5.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 0.7.sp
                ),
                color = ClaySunnyGold
            )
            Text(
                text = subtitleText,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                color = Color.White,
                fontWeight = FontWeight.SemiBold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
internal fun ReplayScrubberBar(
    timelineIndex: Int,
    totalFrames: Int,
    elapsedSeconds: Float,
    isPaused: Boolean,
    playbackSpeed: Float,
    onTogglePause: () -> Unit,
    onSetSpeed: (Float) -> Unit,
    onSeekFraction: (Float) -> Unit,
    onJumpPhotoFinish: () -> Unit,
    onExitToResults: () -> Unit,
    modifier: Modifier = Modifier
) {
    val maxIdx = (totalFrames - 1).coerceAtLeast(1)
    val fraction = (timelineIndex.toFloat() / maxIdx).coerceIn(0f, 1f)
    val speeds = remember { listOf(0.25f to "0.25×", 0.5f to "0.5×", 1f to "1×", 2f to "2×") }

    Column(
        modifier = modifier
            .testTag("replay_scrubber_bar")
            .clip(RoundedCornerShape(22.dp))
            .background(Color(0xE8070E20))
            .border(1.3.dp, ClaySunnyGold.copy(alpha = 0.58f), RoundedCornerShape(22.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            IconButton(
                onClick = onTogglePause,
                modifier = Modifier
                    .testTag("replay_play_pause_button")
                    .clip(CircleShape)
                    .background(ClaySunnyGold.copy(alpha = 0.22f))
                    .border(1.dp, ClaySunnyGold.copy(alpha = 0.65f), CircleShape)
            ) {
                Icon(
                    imageVector = if (isPaused) Icons.Default.PlayArrow else Icons.Default.Pause,
                    contentDescription = if (isPaused) "Oynat" else "Duraklat",
                    tint = ClaySunnyGold
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Slider(
                    value = fraction,
                    onValueChange = onSeekFraction,
                    valueRange = 0f..1f,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("replay_timeline_slider"),
                    colors = SliderDefaults.colors(
                        thumbColor = ClaySunnyGold,
                        activeTrackColor = ClaySunnyGold,
                        inactiveTrackColor = Color(0x55334155)
                    )
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "TEKRAR • ${String.format(Locale.US, "%.2f", elapsedSeconds)} sn",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 9.5.sp,
                            fontFeatureSettings = "tnum"
                        ),
                        color = ClaySunnyGold,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${(fraction * 100f).roundToInt()}%",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 9.5.sp,
                            fontFeatureSettings = "tnum"
                        ),
                        color = Color(0xFFCBD5E1)
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            speeds.forEach { (spd, label) ->
                val active = kotlin.math.abs(playbackSpeed - spd) < 0.05f
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("replay_speed_${label.replace("×", "x")}")
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (active) NeonCyan.copy(alpha = 0.28f) else Color(0x661E293B))
                        .border(1.dp, if (active) NeonCyan else Color.White.copy(alpha = 0.16f), RoundedCornerShape(12.dp))
                        .clickable { onSetSpeed(spd) },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                        color = if (active) Color.White else Color(0xFFCBD5E1),
                        fontWeight = if (active) FontWeight.Black else FontWeight.SemiBold,
                        maxLines = 1
                    )
                }
            }

            Box(
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("replay_jump_photo_button")
                    .clip(RoundedCornerShape(12.dp))
                    .background(ClaySunnyGold.copy(alpha = 0.24f))
                    .border(1.dp, ClaySunnyGold.copy(alpha = 0.72f), RoundedCornerShape(12.dp))
                    .clickable(onClick = onJumpPhotoFinish)
                    .padding(horizontal = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Son 30m",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                    color = ClaySunnyGold,
                    fontWeight = FontWeight.Black,
                    maxLines = 1
                )
            }

            Box(
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("replay_results_exit_button")
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0x88334155))
                    .border(1.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(12.dp))
                    .clickable(onClick = onExitToResults)
                    .padding(horizontal = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Sonuçlar",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                    color = Color.White,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1
                )
            }
        }
    }
}

