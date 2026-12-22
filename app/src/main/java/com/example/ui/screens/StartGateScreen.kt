package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.audio.AiAudioUiState
import com.example.domain.RaceStyle
import com.example.simulation.GateFlickTier
import com.example.simulation.StartGateGestureInterpreter
import com.example.ui.components.ClayCard
import com.example.ui.components.GlassPill
import com.example.ui.components.SilkBadge
import com.example.ui.theme.ClayMint
import com.example.ui.theme.ClayMintDeep
import com.example.ui.theme.ClaySunnyGold
import com.example.ui.theme.ClaySunnyOrange
import com.example.ui.theme.CrimsonDanger
import com.example.ui.theme.EmeraldOk
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NightNavy
import com.example.viewmodel.DerbiUiState
import kotlinx.coroutines.delay

@Composable
fun StartGateScreen(
    state: DerbiUiState,
    onEnterGate: () -> Unit = {},
    onCancelGate: () -> Unit = {},
    onGateReleased: (reactionScore: Float) -> Unit
) {
    val race = state.selectedRace ?: return
    val mount = state.mountSelection?.selectedMount?.runner ?: return
    val fieldCount = race.activeRunners.size.coerceIn(4, 14)

    val density = LocalDensity.current.density
    val gateInterpreter = remember { StartGateGestureInterpreter() }
    val gateOpenAtMs = remember { System.currentTimeMillis() + 2800L }

    var countdownSec by remember { mutableFloatStateOf(2.8f) }
    var holdTension by remember { mutableFloatStateOf(0f) }
    var isHoldingThumb by remember { mutableStateOf(false) }
    var isSpooked by remember { mutableStateOf(false) }
    var released by remember { mutableStateOf(false) }
    var resultLabel by remember { mutableStateOf<String?>(null) }

    val currentOnGateReleased by rememberUpdatedState(onGateReleased)

    BackHandler(enabled = !released) {
        released = true
        gateInterpreter.reset()
        onCancelGate()
    }

    LaunchedEffect(Unit) {
        onEnterGate()
        while (!released) {
            val nowMs = System.currentTimeMillis()
            gateInterpreter.updateHold(nowMs)
            holdTension = gateInterpreter.holdTension
            isHoldingThumb = gateInterpreter.isHolding
            isSpooked = nowMs < gateInterpreter.spookedUntilMs
            if (!isSpooked && !released && resultLabel != null) {
                resultLabel = null
            }
            countdownSec = ((gateOpenAtMs - nowMs) / 1000f).coerceAtLeast(0f)

            if (nowMs >= gateOpenAtMs + 700L) {
                released = true
                resultLabel = "GEÇ ÇIKIŞ! (+%62)"
                delay(220L)
                currentOnGateReleased(0.62f)
                break
            }
            delay(16L)
        }
    }

    val totalGateWindowSec = 2.8f
    val progress = (1f - (countdownSec / totalGateWindowSec)).coerceIn(0f, 1f)
    val inFlickWindow = countdownSec <= 0.20f
    val lightsLit = when {
        countdownSec > 2.0f -> 1
        countdownSec > 1.25f -> 2
        countdownSec > 0.55f -> 3
        else -> 4
    }

    val breakHint = when (mount.style) {
        RaceStyle.KACAK -> "Kaçak Stil: Başparmağını basılı tut, kapılar açıldığı an yukarı fiskele ve iç kulvara yerleş!"
        RaceStyle.ON_GRUP -> "Ön Grup: Gerginliği doldur, kapı açılışında yukarı fiskeleyip liderin arkasına otur."
        RaceStyle.ORTA -> "Orta Grup: Gerginlik halkasını koru ve temiz bir yukarı fiske ile trafiğe kapılmadan çık."
        RaceStyle.BEKLEME, RaceStyle.SURATLI_KAPANIS -> "Bekleme: Dengeli bir yukarı fiske yeterli — enerjini son 400m sprintine sakla."
    }

    val tapPopScale by animateFloatAsState(
        targetValue = when {
            released -> 1.08f
            isSpooked -> 0.94f
            isHoldingThumb -> 0.97f
            else -> 1f
        },
        animationSpec = spring(dampingRatio = 0.42f, stiffness = 520f),
        label = "gate_pop"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent()
                        val nowMs = System.currentTimeMillis()
                        for (change in event.changes) {
                            if (change.isConsumed) continue
                            val pid = change.id.value
                            val y = change.position.y
                            if (change.pressed && !change.previousPressed) {
                                gateInterpreter.onPointerDown(pid, y, nowMs)
                            } else if (change.pressed) {
                                val res = gateInterpreter.onPointerMove(pid, y, nowMs, density, gateOpenAtMs)
                                if (res != null && !released) {
                                    if (res.tier == GateFlickTier.HUYSUZLANMA) {
                                        isSpooked = true
                                        resultLabel = null
                                    } else if (res.triggeredRelease) {
                                        released = true
                                        resultLabel = res.labelTr
                                        currentOnGateReleased(res.reactionScore)
                                    }
                                }
                            } else if (!change.pressed && change.previousPressed) {
                                val res = gateInterpreter.onPointerUp(pid, y, nowMs, density, gateOpenAtMs)
                                if (res != null && !released) {
                                    if (res.tier == GateFlickTier.HUYSUZLANMA) {
                                        isSpooked = true
                                        resultLabel = null
                                    } else if (res.triggeredRelease) {
                                        released = true
                                        resultLabel = res.labelTr
                                        currentOnGateReleased(res.reactionScore)
                                    }
                                }
                            }
                        }
                    }
                }
            }
            .padding(14.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 540.dp)
                .fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top Clay Info + Starting Box Stall Visualizer + Lights
            ClayCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        SilkBadge(mount.silk, mount.no, size = 48.dp)
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = "${mount.name} • Kulvar ${mount.startBox}",
                                style = MaterialTheme.typography.titleLarge,
                                color = ClaySunnyGold,
                                fontWeight = FontWeight.Black
                            )
                            Text(
                                text = "${race.raceNo}. Koşu • ${race.distanceMeters}m ${race.surface.labelTr}",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFFCBD5E1)
                            )
                        }
                        GlassPill(text = mount.style.labelTr, color = NeonCyan)
                    }

                    // Mini starting gate stalls row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        for (box in 1..fieldCount) {
                            val isPlayerBox = box == mount.startBox
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(26.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (isPlayerBox) ClaySunnyGold.copy(alpha = 0.28f) else Color(0x660F172A))
                                    .border(
                                        width = if (isPlayerBox) 1.6.dp else 0.8.dp,
                                        color = if (isPlayerBox) ClaySunnyGold else Color(0x3394A3B8),
                                        shape = RoundedCornerShape(8.dp)
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "$box",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = JetBrainsMonoFamily,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    color = if (isPlayerBox) ClaySunnyGold else Color(0xFF94A3B8),
                                    fontWeight = if (isPlayerBox) FontWeight.ExtraBold else FontWeight.Medium
                                )
                            }
                        }
                    }

                    // 4 Sequential Starting Gate Lights
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        repeat(4) { i ->
                            val active = i < lightsLit
                            val lightColor = when {
                                !active -> Color(0xFF1E293B)
                                i == 3 && inFlickWindow -> EmeraldOk
                                else -> CrimsonDanger
                            }
                            Box(
                                modifier = Modifier
                                    .padding(horizontal = 6.dp)
                                    .size(16.dp)
                                    .clip(CircleShape)
                                    .background(lightColor)
                                    .border(1.2.dp, Color.White.copy(alpha = 0.32f), CircleShape)
                            )
                        }
                    }

                    // Transparent AI Gate Announcer Status
                    val (aiText, aiCol) = when (val ai = state.aiGateAudioState) {
                        is AiAudioUiState.Idle -> "Start Anonsu Bekleniyor..." to Color(0xFF94A3B8)
                        is AiAudioUiState.Loading -> "Start Anonsörü Hazırlanıyor..." to NeonCyan
                        is AiAudioUiState.Ready -> "Start Sesi Hazır" to EmeraldOk
                        is AiAudioUiState.Error -> "Anons Hatası: ${ai.message}" to CrimsonDanger
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("ai_gate_audio_status"),
                        horizontalArrangement = Arrangement.Center
                    ) {
                        GlassPill(text = aiText, color = aiCol)
                    }
                }
            }

            // Center: Hold-Tension Orbital Ring + Upward Flick Launch Indicator
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(218.dp)
                        .graphicsLayer {
                            scaleX = tapPopScale
                            scaleY = tapPopScale
                        }
                        .shadow(14.dp, CircleShape, ambientColor = Color.Black.copy(alpha = 0.5f))
                        .clip(CircleShape)
                        .background(
                            Brush.verticalGradient(
                                when {
                                    isSpooked -> listOf(Color(0xFF7F1D1D), Color(0xFF450A0A))
                                    inFlickWindow -> listOf(ClayMint, ClayMintDeep)
                                    isHoldingThumb -> listOf(ClaySunnyGold, ClaySunnyOrange)
                                    else -> listOf(Color(0xFF1E325F), Color(0xFF0A142D))
                                }
                            )
                        )
                        .border(
                            width = 2.dp,
                            color = when {
                                isSpooked -> CrimsonDanger
                                inFlickWindow -> ClayMint
                                isHoldingThumb -> ClaySunnyGold
                                else -> Color.White.copy(alpha = 0.30f)
                            },
                            shape = CircleShape
                        )
                        .testTag("start_gate_tap_zone")
                        .semantics {
                            role = Role.Button
                            onClick {
                                if (!released) {
                                    released = true
                                    resultLabel = "İYİ ÇIKIŞ! (+%80)"
                                    currentOnGateReleased(0.80f)
                                }
                                true
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val pad = 8.dp.toPx()
                        val sz = Size(size.width - pad * 2, size.height - pad * 2)
                        val tl = Offset(pad, pad)
                        drawArc(
                            color = Color.White.copy(alpha = 0.14f),
                            startAngle = 0f,
                            sweepAngle = 360f,
                            useCenter = false,
                            topLeft = tl,
                            size = sz,
                            style = Stroke(width = 11.dp.toPx())
                        )
                        // Outer gate countdown progress arc
                        drawArc(
                            color = if (inFlickWindow) EmeraldOk else NeonCyan.copy(alpha = 0.72f),
                            startAngle = -90f,
                            sweepAngle = 360f * progress,
                            useCenter = false,
                            topLeft = tl,
                            size = sz,
                            style = Stroke(width = 7.dp.toPx(), cap = StrokeCap.Round)
                        )
                        // Inner thumb tension arc
                        val innerPad = 21.dp.toPx()
                        val innerSz = Size(size.width - innerPad * 2, size.height - innerPad * 2)
                        val innerTl = Offset(innerPad, innerPad)
                        drawArc(
                            color = Color.White.copy(alpha = 0.10f),
                            startAngle = 0f,
                            sweepAngle = 360f,
                            useCenter = false,
                            topLeft = innerTl,
                            size = innerSz,
                            style = Stroke(width = 6.dp.toPx())
                        )
                        drawArc(
                            color = when {
                                isSpooked -> CrimsonDanger
                                holdTension >= 0.85f -> ClaySunnyGold
                                else -> Color.White
                            },
                            startAngle = -90f,
                            sweepAngle = 360f * holdTension,
                            useCenter = false,
                            topLeft = innerTl,
                            size = innerSz,
                            style = Stroke(width = 6.dp.toPx(), cap = StrokeCap.Round)
                        )
                    }
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(horizontal = 18.dp)
                    ) {
                        val countLabel = when {
                            isSpooked -> "HUYSUZ!"
                            resultLabel != null -> "GO!"
                            countdownSec <= 0.08f -> "FİSKE!"
                            countdownSec > 2.0f -> "BASILI TUT"
                            countdownSec > 1.25f -> "GERİL"
                            else -> "HAZIR"
                        }
                        val darkText = !isSpooked && (inFlickWindow || isHoldingThumb)
                        Text(
                            text = countLabel,
                            style = MaterialTheme.typography.displayMedium,
                            fontSize = if (countLabel.length > 5) 23.sp else 36.sp,
                            fontWeight = FontWeight.Black,
                            color = if (darkText) NightNavy else if (isSpooked) CrimsonDanger else ClaySunnyGold
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = resultLabel ?: when {
                                isSpooked -> "0.5s Gecikme — Sabret!"
                                inFlickWindow -> "YUKARI FİSKELE! ↑"
                                isHoldingThumb -> "Gerginlik %${(holdTension * 100).toInt()} • Açılınca Yukarı Fiskele ↑"
                                else -> "Parmağını Basılı Tut"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (darkText) NightNavy else Color.White,
                            textAlign = TextAlign.Center
                        )
                    }
                }

                // Horizontal Gate Tension & Flick Window Gauge
                ClayCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "ÇIKIŞ GERGİNLİĞİ",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black, letterSpacing = 0.6.sp),
                                color = Color(0xFFCBD5E1)
                            )
                            Text(
                                text = when {
                                    isSpooked -> "ERKEN FİSKE (-0.5s)"
                                    inFlickWindow && isHoldingThumb -> "ŞİMDİ YUKARI FİSKE! (±90ms)"
                                    isHoldingThumb -> "GERİLİM HAZIR (%${(holdTension * 100).toInt()})"
                                    else -> "BASILI TUT & BEKLE"
                                },
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black),
                                color = when {
                                    isSpooked -> CrimsonDanger
                                    inFlickWindow -> ClaySunnyGold
                                    isHoldingThumb -> EmeraldOk
                                    else -> NeonCyan
                                }
                            )
                        }
                        Canvas(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(16.dp)
                        ) {
                            val w = size.width
                            val h = size.height
                            val cy = h * 0.5f
                            val barH = 10.dp.toPx()

                            drawRoundRect(
                                color = Color(0xFF1E293B),
                                topLeft = Offset(0f, cy - barH * 0.5f),
                                size = Size(w, barH),
                                cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                            )
                            // Tension fill
                            if (holdTension > 0.01f) {
                                drawRoundRect(
                                    color = if (isHoldingThumb) EmeraldOk.copy(alpha = 0.72f) else ClaySunnyGold.copy(alpha = 0.55f),
                                    topLeft = Offset(0f, cy - barH * 0.5f),
                                    size = Size(w * holdTension, barH),
                                    cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                                )
                            }
                            // Gate open needle
                            val nx = (w * progress).coerceIn(5.dp.toPx(), w - 5.dp.toPx())
                            drawCircle(color = Color.White, radius = 6.dp.toPx(), center = Offset(nx, cy))
                            drawCircle(
                                color = if (inFlickWindow) ClaySunnyGold else NeonCyan,
                                radius = 3.5.dp.toPx(),
                                center = Offset(nx, cy)
                            )
                        }
                    }
                }
            }

            // Bottom Strategy Tip + Skip (ÇIKIŞ YAP button removed per spec; ATLA stays)
            ClayCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Start Çıkış Stratejisi",
                        style = MaterialTheme.typography.labelLarge,
                        color = ClaySunnyGold,
                        fontWeight = FontWeight.Black
                    )
                    Text(
                        text = breakHint,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFFE2E8F0)
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Basılı tut → Kapı açılınca yukarı fiskele ↑",
                            style = MaterialTheme.typography.labelSmall,
                            color = NeonCyan,
                            fontWeight = FontWeight.SemiBold
                        )
                        TextButton(
                            onClick = {
                                if (!released) {
                                    released = true
                                    gateInterpreter.reset()
                                    onGateReleased(0.78f)
                                }
                            },
                            modifier = Modifier.testTag("start_gate_skip_button")
                        ) {
                            Text("ATLA", color = NeonCyan, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}
