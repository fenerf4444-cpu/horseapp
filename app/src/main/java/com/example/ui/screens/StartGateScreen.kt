package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassPill
import com.example.ui.components.SilkBadge
import com.example.ui.theme.ArenaGold
import com.example.ui.theme.EmeraldOk
import com.example.ui.theme.NeonCyan
import com.example.viewmodel.DerbiUiState
import kotlinx.coroutines.delay

@Composable
fun StartGateScreen(
    state: DerbiUiState,
    onEnterGate: () -> Unit = {},
    onGateReleased: (reactionScore: Float) -> Unit
) {
    val race = state.selectedRace ?: return
    val mount = state.mountSelection?.selectedMount?.runner ?: return

    var countdownSec by remember { mutableFloatStateOf(3.0f) }
    var tapped by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        onEnterGate()
        while (countdownSec > 0f && !tapped) {
            delay(16L)
            countdownSec = (countdownSec - 0.016f).coerceAtLeast(0f)
        }
        if (!tapped) {
            tapped = true
            onGateReleased(0.60f)
        }
    }

    val inPerfectWindow = countdownSec in 0.05f..0.75f
    val progress = (1f - (countdownSec / 3.0f)).coerceIn(0f, 1f)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(16.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 520.dp)
                .fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top Info
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    SilkBadge(mount.silk, mount.no, size = 50.dp)
                    Column(Modifier.weight(1f)) {
                        Text("${mount.name} • Kulvar ${mount.startBox}", style = MaterialTheme.typography.titleLarge, color = ArenaGold)
                        Text("${race.raceNo}. Koşu • ${race.distanceMeters}m ${race.surface.labelTr}", style = MaterialTheme.typography.bodyMedium)
                    }
                    GlassPill(text = mount.style.labelTr, color = NeonCyan)
                }
            }

            // Reaction Ring
            Box(
                modifier = Modifier
                    .size(220.dp)
                    .clip(CircleShape)
                    .testTag("start_gate_tap_zone")
                    .clickable(enabled = !tapped) {
                        tapped = true
                        val score = when {
                            inPerfectWindow -> 1.0f
                            countdownSec < 1.3f -> 0.72f
                            else -> 0.35f // Early jump penalty
                        }
                        onGateReleased(score)
                    },
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawCircle(color = Color(0xAA0A1328))
                    drawCircle(
                        color = Color.White.copy(alpha = 0.16f),
                        style = Stroke(width = 12.dp.toPx())
                    )
                    drawArc(
                        color = if (inPerfectWindow) EmeraldOk else ArenaGold,
                        startAngle = -90f,
                        sweepAngle = 360f * progress,
                        useCenter = false,
                        style = Stroke(width = 12.dp.toPx())
                    )
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    val countLabel = when {
                        countdownSec > 2.0f -> "3"
                        countdownSec > 1.0f -> "2"
                        countdownSec > 0.45f -> "1"
                        else -> "ÇIK!"
                    }
                    Text(
                        text = countLabel,
                        style = MaterialTheme.typography.displayLarge,
                        fontSize = 54.sp,
                        color = if (inPerfectWindow) EmeraldOk else ArenaGold
                    )
                    Text(
                        text = if (inPerfectWindow) "ŞİMDİ DOKUN!" else "Kapı Açılışına Hazırlan",
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.White
                    )
                }
            }

            // Strategy Tip + Skip
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp)) {
                    Text("AI Yarış Koçu İpucu", style = MaterialTheme.typography.labelLarge, color = ArenaGold)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = mount.scoring?.coachAdviceTr ?: "İlk bölümde yeşil tempo bandında kalarak staminayı son 400m'ye sakla.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White
                    )
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        TextButton(onClick = {
                            if (!tapped) {
                                tapped = true
                                onGateReleased(0.75f)
                            }
                        }) {
                            Text("ATLA", color = NeonCyan, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}
