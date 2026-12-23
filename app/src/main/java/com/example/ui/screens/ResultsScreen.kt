package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.audio.AiAudioUiState
import com.example.audio.AiGeneratedAudio
import com.example.simulation.HorseSimState
import com.example.simulation.SimulationSnapshot
import com.example.ui.components.ClayButton
import com.example.ui.components.ClayCard
import com.example.ui.components.FintechHairlineColor
import com.example.ui.components.FintechMetricItem
import com.example.ui.components.FintechSymmetricRow
import com.example.ui.components.GlassIconTile
import com.example.ui.components.GlassPill
import com.example.ui.components.SilkBadge
import com.example.ui.theme.AmberWarn
import com.example.ui.theme.ArenaGold
import com.example.ui.theme.ClayCobalt
import com.example.ui.theme.ClayCobaltDeep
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
import java.util.Locale
import kotlin.math.roundToInt

private enum class ResultsTab(val labelTr: String) {
    OZET("Özet"),
    FOTO("Foto"),
    SIRA("Sıra"),
    ANALIZ("Analiz")
}

@Composable
fun ResultsScreen(
    state: DerbiUiState,
    onPlayAiVerdict: (AiGeneratedAudio) -> Unit = {},
    onReplayRace: () -> Unit,
    onReplayFinalStretch: () -> Unit = {},
    onBackToRaces: () -> Unit,
    onBackToLobby: () -> Unit
) {
    val snap = state.liveSnapshot ?: return
    BackHandler(onBack = onBackToRaces)
    val player = snap.playerHorse
    val reward = state.lastRewardBreakdown
    val top3 = snap.horses.take(3)
    var activeTab by remember { mutableStateOf(ResultsTab.OZET) }
    var photoZoom2x by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 640.dp)
                .fillMaxSize()
        ) {
            // Compact Open 3D Showcase Window for Post-Race Close-up
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(142.dp)
                    .padding(top = 10.dp),
                contentAlignment = Alignment.TopCenter
            ) {
                GlassPill(
                    text = "YARIŞ SONU • SAFKAN YAKIN ÇEKİM",
                    color = ArenaGold,
                    icon = {
                        Icon(
                            painter = painterResource(R.drawable.ic_horse_emblem),
                            contentDescription = null,
                            tint = ArenaGold,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                )
            }

            // Claymorphism 4-Tab Bar (Özet | Foto | Sıra | Analiz)
            ClayCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp),
                shape = RoundedCornerShape(18.dp),
                shadowElevation = 8.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(5.dp),
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    ResultsTab.entries.forEach { tab ->
                        val selected = tab == activeTab
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .testTag("results_tab_${tab.name.lowercase(Locale.US)}")
                                .clip(RoundedCornerShape(14.dp))
                                .background(
                                    if (selected) Brush.verticalGradient(listOf(ClaySunnyGold, ClaySunnyOrange))
                                    else Brush.verticalGradient(listOf(Color(0x551E293B), Color(0x550F172A)))
                                )
                                .border(
                                    width = if (selected) 1.4.dp else 0.8.dp,
                                    color = if (selected) Color.White.copy(alpha = 0.65f) else Color.White.copy(alpha = 0.12f),
                                    shape = RoundedCornerShape(14.dp)
                                )
                                .clickable { activeTab = tab }
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = tab.labelTr,
                                style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp),
                                color = if (selected) NightNavy else Color(0xFFE2E8F0),
                                fontWeight = FontWeight.Black,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            // Tab Content Body
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                when (activeTab) {
                    ResultsTab.OZET -> {
                        // Hero Banner
                        item {
                            ClayCard(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(20.dp),
                                rimColor = if (player.rank == 1) ClaySunnyGold else NeonCyan.copy(alpha = 0.55f)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    GlassPill(
                                        text = if (snap.photoMarginSeconds in 0.001f..0.15f) {
                                            "FOTOFİNİŞ! (${String.format(Locale.US, "%.2f", snap.photoMarginSeconds)}s fark)"
                                        } else {
                                            "SİMÜLASYON SONUCU"
                                        },
                                        color = if (player.rank == 1) ArenaGold else NeonCyan,
                                        icon = {
                                            Icon(
                                                painter = painterResource(R.drawable.ic_finish_flags),
                                                contentDescription = null,
                                                tint = if (player.rank == 1) ArenaGold else NeonCyan,
                                                modifier = Modifier.size(14.dp)
                                            )
                                        }
                                    )
                                    Text(
                                        text = "${player.rank}. SIRA — ${player.runner.name}",
                                        style = MaterialTheme.typography.headlineSmall,
                                        fontWeight = FontWeight.Black,
                                        color = if (player.rank == 1) ClaySunnyGold else Color.White,
                                        textAlign = TextAlign.Center
                                    )
                                    FintechSymmetricRow(
                                        items = listOf(
                                            FintechMetricItem(
                                                label = "DERECE",
                                                value = "${player.rank}. / ${snap.horses.size}",
                                                accentColor = if (player.rank == 1) ArenaGold else Color.White,
                                                iconRes = R.drawable.ic_favori_crown,
                                                subLabel = player.finishTimeSeconds?.let(::formatRaceMinutes) ?: "-"
                                            ),
                                            FintechMetricItem(
                                                label = "TEMPO",
                                                value = "%${snap.tempoScore}",
                                                accentColor = EmeraldOk,
                                                iconRes = R.drawable.ic_telemetry_gauge,
                                                progressFraction = snap.tempoScore / 100f
                                            ),
                                            FintechMetricItem(
                                                label = "FLOW",
                                                value = "${String.format(Locale.US, "%.1f", snap.flowTotalSeconds)}s",
                                                accentColor = NeonCyan,
                                                iconRes = R.drawable.ic_stamina_bolt,
                                                subLabel = "${snap.perfectWhipCount} Mük. Kamçı"
                                            )
                                        )
                                    )
                                }
                            }
                        }

                        // Symmetric Top 3 Podium
                        item {
                            PodiumTop3Card(top3 = top3)
                        }

                        // Firebase AI Spiker Yorumu Card (Loading / Ready / Error transparent UI)
                        item {
                            AiVerdictCard(
                                verdictState = state.aiVerdictAudioState,
                                onPlayAiVerdict = onPlayAiVerdict
                            )
                        }

                        // Career Rewards
                        if (reward != null) {
                            item {
                                ClayCard(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(20.dp),
                                    rimColor = EmeraldOk.copy(alpha = 0.55f)
                                ) {
                                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text("KARİYER ÖDÜLÜ", style = MaterialTheme.typography.titleMedium, color = EmeraldOk, fontWeight = FontWeight.Black)
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(
                                                "+${reward.totalXp} XP",
                                                style = MaterialTheme.typography.headlineMedium.copy(
                                                    fontFamily = JetBrainsMonoFamily,
                                                    fontFeatureSettings = "tnum"
                                                ),
                                                color = ClaySunnyGold,
                                                fontWeight = FontWeight.ExtraBold
                                            )
                                            Text(
                                                "+${reward.totalPts} PTS",
                                                style = MaterialTheme.typography.headlineMedium.copy(
                                                    fontFamily = JetBrainsMonoFamily,
                                                    fontFeatureSettings = "tnum"
                                                ),
                                                color = NeonCyan,
                                                fontWeight = FontWeight.ExtraBold
                                            )
                                        }
                                        Text(
                                            text = "Derece XP: ${reward.placementXp} • Risk x${String.format(Locale.US, "%.2f", reward.riskMultiplier)} • Tempo x${String.format(Locale.US, "%.2f", reward.tempoMultiplier)} • Seri x${String.format(Locale.US, "%.2f", reward.streakMultiplier)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color(0xFFCBD5E1)
                                        )
                                        if (reward.surpriseBonusPct > 0 || reward.randomMountBonusPct > 0) {
                                            Text(
                                                text = "Ek Bonuslar: Sürpriz +%${reward.surpriseBonusPct} • Rastgele Binek +%${reward.randomMountBonusPct}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = ClaySunnyGold
                                            )
                                        }
                                        reward.leveledUpTo?.let { lvl ->
                                            GlassPill(text = "SEVİYE ATLADIN: ${lvl.titleTr} (Sv.${lvl.level})", color = ArenaGold)
                                        }
                                        if (reward.newlyUnlockedBadges.isNotEmpty()) {
                                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                reward.newlyUnlockedBadges.forEach { b ->
                                                    GlassPill(
                                                        text = "Rozet: ${b.titleTr}",
                                                        color = EmeraldOk,
                                                        icon = { Icon(Icons.Default.EmojiEvents, contentDescription = null, tint = EmeraldOk, modifier = Modifier.size(13.dp)) }
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    ResultsTab.FOTO -> {
                        item {
                            PhotoFinishMirrorCard(
                                snap = snap,
                                zoom2x = photoZoom2x,
                                onToggleZoom = { photoZoom2x = !photoZoom2x }
                            )
                        }
                        if (state.replayRecordedFrames.isNotEmpty() || state.lastReplayFrames.isNotEmpty()) {
                            item {
                                ClayButton(
                                    text = "AĞIR ÇEKİM TEKRARDA İNCELE",
                                    subtitle = "0.25× – 2× hız ve zaman çubuğuyla tüm açılardan izle",
                                    onClick = onReplayFinalStretch,
                                    topColor = ClaySunnyGold,
                                    bottomColor = ClaySunnyOrange,
                                    contentColor = NightNavy,
                                    modifier = Modifier.fillMaxWidth(),
                                    testTag = "photo_tab_slowmo_replay_button"
                                )
                            }
                        }
                    }

                    ResultsTab.SIRA -> {
                        item {
                            FavoriteOutcomesCard(snap = snap, player = player)
                        }
                        item {
                            FullStandingsCard(snap = snap)
                        }
                        item {
                            OfficialTjkResultCard(state = state)
                        }
                    }

                    ResultsTab.ANALIZ -> {
                        item {
                            AnalysisTelemetryCard(snap = snap, player = player, diagnosis = state.postRaceDiagnosisTr)
                        }
                        item {
                            FavoriteOutcomesCard(snap = snap, player = player)
                        }
                    }
                }

                // Ensure favorite_outcomes_card is always discoverable even if user starts on Özet
                if (activeTab == ResultsTab.OZET) {
                    item {
                        FavoriteOutcomesCard(snap = snap, player = player)
                    }
                }
            }

            // Persistent Bottom Clay Action Footer
            ClayCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                shape = RoundedCornerShape(20.dp),
                shadowElevation = 10.dp
            ) {
                Column(
                    modifier = Modifier.padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (state.lastReplayFrames.isNotEmpty()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ClayCard(
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("replay_stretch_button"),
                                shape = RoundedCornerShape(14.dp),
                                onClick = onReplayFinalStretch,
                                rimColor = ClaySunnyGold.copy(alpha = 0.65f)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 8.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Default.Replay, contentDescription = "Son Düzlük Tekrarı", tint = ClaySunnyGold, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(5.dp))
                                    Text(
                                        text = "SON DÜZLÜK",
                                        style = MaterialTheme.typography.labelLarge.copy(fontSize = 11.5.sp),
                                        color = ClaySunnyGold,
                                        fontWeight = FontWeight.Black,
                                        maxLines = 1
                                    )
                                }
                            }
                            ClayCard(
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("replay_race_button"),
                                shape = RoundedCornerShape(14.dp),
                                onClick = onReplayRace,
                                rimColor = NeonCyan.copy(alpha = 0.60f)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 8.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Default.Replay, contentDescription = "Tam Tekrar İzle", tint = NeonCyan, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(5.dp))
                                    Text(
                                        text = "TAM TEKRAR",
                                        style = MaterialTheme.typography.labelLarge.copy(fontSize = 11.5.sp),
                                        color = NeonCyan,
                                        fontWeight = FontWeight.Black,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ClayButton(
                            text = "KOŞULARA DÖN",
                            onClick = onBackToRaces,
                            topColor = ClayCobalt,
                            bottomColor = ClayCobaltDeep,
                            contentColor = Color.White,
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp),
                            testTag = "results_back_races"
                        )
                        ClayButton(
                            text = "ANA MENÜ",
                            onClick = onBackToLobby,
                            topColor = ClaySunnyGold,
                            bottomColor = ClaySunnyOrange,
                            contentColor = NightNavy,
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp),
                            testTag = "results_back_lobby"
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PodiumTop3Card(top3: List<HorseSimState>) {
    ClayCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp)
    ) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                GlassIconTile(iconRes = R.drawable.ic_favori_crown, tint = ArenaGold, borderColor = ArenaGold.copy(alpha = 0.45f), size = 26.dp, iconSize = 14.dp)
                Text("PODYUM SIRALAMASI", style = MaterialTheme.typography.titleSmall, color = ArenaGold, fontWeight = FontWeight.Black)
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                top3.forEachIndexed { idx, h ->
                    val podiumColor = when (idx) {
                        0 -> ClaySunnyGold
                        1 -> NeonCyan
                        else -> EmeraldOk
                    }
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color(0x66060C1A))
                            .border(1.2.dp, podiumColor.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                            .padding(vertical = 8.dp, horizontal = 6.dp)
                    ) {
                        Text(
                            text = "${idx + 1}. SIRA",
                            style = MaterialTheme.typography.labelSmall,
                            color = podiumColor,
                            fontWeight = FontWeight.Black
                        )
                        Spacer(Modifier.height(4.dp))
                        SilkBadge(h.runner.silk, h.runner.no, size = 38.dp)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = h.runner.name,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (h.isPlayer) ClaySunnyGold else Color.White,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = h.finishTimeSeconds?.let(::formatRaceMinutes) ?: "-",
                            style = TextStyle(fontSize = 11.sp, fontFeatureSettings = "tnum", color = NeonCyan, fontWeight = FontWeight.SemiBold)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PhotoFinishMirrorCard(
    snap: SimulationSnapshot,
    zoom2x: Boolean,
    onToggleZoom: () -> Unit
) {
    val runners = snap.horses.take(5)
    val leadTime = runners.firstOrNull()?.finishTimeSeconds ?: 0f

    ClayCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("photo_finish_mirror_card"),
        shape = RoundedCornerShape(20.dp),
        rimColor = ClaySunnyGold.copy(alpha = 0.55f)
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "AYNA HATTI • FOTOFİNİŞ",
                        style = MaterialTheme.typography.titleSmall,
                        color = ClaySunnyGold,
                        fontWeight = FontWeight.Black
                    )
                    Text(
                        text = "1. ve 2. arası: ${String.format(Locale.US, "%.3f", snap.photoMarginSeconds)} sn (${formatMarginTr(snap.photoMarginSeconds)})",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFFCBD5E1)
                    )
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(Brush.verticalGradient(listOf(ClayCobalt, ClayCobaltDeep)))
                        .border(1.dp, Color.White.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
                        .clickable(onClick = onToggleZoom)
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Icon(Icons.Default.ZoomIn, contentDescription = "Yakınlaştır", tint = Color.White, modifier = Modifier.size(14.dp))
                        Text(
                            text = if (zoom2x) "2x YAKIN" else "1x GENİŞ",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            fontWeight = FontWeight.Black
                        )
                    }
                }
            }

            // Photo Finish Mirror Wire Strip Canvas
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(if (zoom2x) 186.dp else 156.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0xFF040914))
                    .border(1.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(14.dp))
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val wireX = size.width * 0.80f
                    val scalePxPerSec = if (zoom2x) size.width * 1.45f else size.width * 0.72f
                    val rowStep = size.height / (runners.size + 0.6f)

                    // Turf / Mirror track bands
                    runners.forEachIndexed { idx, h ->
                        val cy = rowStep * (idx + 0.8f)
                        val dt = ((h.finishTimeSeconds ?: leadTime) - leadTime).coerceAtLeast(0f)
                        val noseX = (wireX - dt * scalePxPerSec).coerceIn(28f, wireX)

                        drawLine(
                            color = Color.White.copy(alpha = 0.06f),
                            start = Offset(0f, cy + rowStep * 0.45f),
                            end = Offset(size.width, cy + rowStep * 0.45f),
                            strokeWidth = 1.dp.toPx()
                        )
                        // Horse silhouette bar + silk dot representing nose at finish wire
                        drawLine(
                            color = h.runner.silk.primaryColor.copy(alpha = 0.85f),
                            start = Offset((noseX - 42.dp.toPx()).coerceAtLeast(8f), cy),
                            end = Offset(noseX, cy),
                            strokeWidth = (if (zoom2x) 12.dp else 9.dp).toPx(),
                            cap = androidx.compose.ui.graphics.StrokeCap.Round
                        )
                        drawCircle(
                            color = if (h.isPlayer) ClaySunnyGold else Color.White,
                            radius = (if (zoom2x) 6.dp else 4.5.dp).toPx(),
                            center = Offset(noseX, cy)
                        )
                    }

                    // Official Red Mirror Line
                    drawLine(
                        color = CrimsonDanger,
                        start = Offset(wireX, 0f),
                        end = Offset(wireX, size.height),
                        strokeWidth = 2.2.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 6f))
                    )
                }
            }

            runners.forEach { h ->
                val dt = ((h.finishTimeSeconds ?: leadTime) - leadTime).coerceAtLeast(0f)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("${h.rank}.", style = MaterialTheme.typography.labelLarge, color = if (h.isPlayer) ClaySunnyGold else Color.White, fontWeight = FontWeight.Black)
                        SilkBadge(h.runner.silk, h.runner.no, size = 22.dp)
                        Text(
                            text = h.runner.name + if (h.isPlayer) " (SEN)" else "",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (h.isPlayer) ClaySunnyGold else Color.White,
                            fontWeight = if (h.isPlayer) FontWeight.Bold else FontWeight.Medium
                        )
                    }
                    Text(
                        text = if (h.rank == 1) "AYNADA LİDER" else "+${String.format(Locale.US, "%.2f", dt)}s • ${formatMarginTr(dt)}",
                        style = TextStyle(fontSize = 10.5.sp, fontWeight = FontWeight.Bold, fontFeatureSettings = "tnum", color = NeonCyan)
                    )
                }
            }
        }
    }
}

@Composable
private fun FavoriteOutcomesCard(
    snap: SimulationSnapshot,
    player: HorseSimState
) {
    val favSorted = snap.horses.sortedBy { it.runner.scoring?.favoriteRank ?: 99 }
    val highlights = (favSorted.take(4) + listOfNotNull(player.takeIf { h -> favSorted.take(4).none { it.runner.compoundId == h.runner.compoundId } }))
    ClayCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("favorite_outcomes_card"),
        shape = RoundedCornerShape(20.dp),
        rimColor = ArenaGold.copy(alpha = 0.45f)
    ) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                GlassIconTile(iconRes = R.drawable.ic_chart_bars, tint = ArenaGold, borderColor = ArenaGold.copy(alpha = 0.45f), size = 26.dp, iconSize = 14.dp)
                Column {
                    Text("FAVORİ SIRALAMASI VE SONUÇ", style = MaterialTheme.typography.titleSmall, color = ArenaGold, fontWeight = FontWeight.Black)
                    Text("Yarış öncesi favorilerin bitiriş sıralaması", style = MaterialTheme.typography.labelSmall, color = Color(0xFF94A3B8))
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0x55060C1A))
                    .border(1.dp, FintechHairlineColor, RoundedCornerShape(8.dp))
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("ÖNCE", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = Color(0xFF94A3B8), modifier = Modifier.width(60.dp))
                Text("SAFKAN", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = Color(0xFF94A3B8), modifier = Modifier.weight(1f))
                Text("GÜÇ/%", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = Color(0xFF94A3B8), modifier = Modifier.width(54.dp), textAlign = TextAlign.End)
                Text("SONUÇ", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = Color(0xFF94A3B8), modifier = Modifier.width(72.dp), textAlign = TextAlign.End)
            }

            highlights.forEachIndexed { rIdx, h ->
                val preRank = h.runner.scoring?.favoriteRank ?: h.rank
                val winPct = ((h.runner.scoring?.finalProbability ?: 0f) * 100f).roundToInt()
                val finishColor = when {
                    h.rank == 1 -> ArenaGold
                    h.rank <= 3 -> EmeraldOk
                    else -> CrimsonDanger
                }
                val diffFromExpectation = preRank - h.rank
                val deltaText = when {
                    diffFromExpectation > 0 -> "▲+$diffFromExpectation"
                    diffFromExpectation < 0 -> "▼$diffFromExpectation"
                    else -> "="
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Bülten: $preRank. Sıra",
                        style = TextStyle(fontSize = 10.sp, fontWeight = FontWeight.Bold, fontFeatureSettings = "tnum", color = if (preRank == 1) ArenaGold else NeonCyan),
                        modifier = Modifier.width(68.dp)
                    )
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        SilkBadge(h.runner.silk, h.runner.no, size = 22.dp)
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = h.runner.name + if (h.isPlayer) " (SEN)" else "",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (h.isPlayer) ArenaGold else Color.White,
                            fontWeight = if (h.isPlayer) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text(
                        text = "${h.runner.scoring?.powerScore ?: "-"} / %$winPct",
                        style = TextStyle(fontSize = 11.sp, fontFeatureSettings = "tnum", color = Color(0xFFCBD5E1)),
                        modifier = Modifier.width(54.dp),
                        textAlign = TextAlign.End
                    )
                    Box(modifier = Modifier.width(72.dp), contentAlignment = Alignment.CenterEnd) {
                        GlassPill(text = "${h.rank}. ($deltaText)", color = finishColor)
                    }
                }
                if (rIdx < highlights.lastIndex) {
                    Box(Modifier.fillMaxWidth().height(1.dp).background(FintechHairlineColor))
                }
            }
        }
    }
}

@Composable
private fun FullStandingsCard(snap: SimulationSnapshot) {
    ClayCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp)
    ) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                GlassIconTile(iconRes = R.drawable.ic_lane_track, tint = Color.White, size = 26.dp, iconSize = 14.dp)
                Text("SİMÜLASYON SIRALAMASI (Gerçek TJK sonucu değildir)", style = MaterialTheme.typography.titleSmall, color = Color.White, fontWeight = FontWeight.Black)
            }
            val leadTime = snap.horses.firstOrNull()?.finishTimeSeconds ?: 0f
            snap.horses.forEachIndexed { idx, h ->
                val diff = ((h.finishTimeSeconds ?: leadTime) - leadTime).coerceAtLeast(0f)
                val winPct = ((h.runner.scoring?.finalProbability ?: 0f) * 100f).roundToInt()
                val favRank = h.runner.scoring?.favoriteRank
                val luckSign = if (h.startLuckPercent >= 0) "+" else ""
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${h.rank}.",
                        style = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, fontFeatureSettings = "tnum", color = if (h.isPlayer) ArenaGold else Color.White),
                        modifier = Modifier.width(24.dp)
                    )
                    SilkBadge(h.runner.silk, h.runner.no, size = 26.dp)
                    Spacer(Modifier.width(8.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = h.runner.name + if (h.isPlayer) " (SEN)" else "",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (h.isPlayer) ArenaGold else Color.White,
                            fontWeight = if (h.isPlayer) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        val favStr = if (favRank != null) "Bülten: $favRank. Sıra→${h.rank}." else ""
                        Text(
                            text = "$favStr • ${h.runner.jockeyName} • Güç ${h.runner.scoring?.powerScore ?: "-"} (%$winPct) • Şans $luckSign%${h.startLuckPercent}",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            color = if (favRank == 1) ArenaGold.copy(alpha = 0.9f) else Color(0xFF94A3B8),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text(
                        text = if (h.rank == 1) formatRaceMinutes(leadTime) else "+${String.format(Locale.US, "%.2f", diff)} sn",
                        style = TextStyle(fontSize = 11.sp, fontWeight = FontWeight.Bold, fontFeatureSettings = "tnum", color = NeonCyan),
                        modifier = Modifier.width(68.dp),
                        textAlign = TextAlign.End
                    )
                }
                if (idx < snap.horses.lastIndex) {
                    Box(Modifier.fillMaxWidth().height(1.dp).background(FintechHairlineColor))
                }
            }
        }
    }
}

@Composable
private fun OfficialTjkResultCard(state: DerbiUiState) {
    ClayCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        rimColor = EmeraldOk.copy(alpha = 0.45f)
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Verified, contentDescription = null, tint = EmeraldOk, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("RESMİ TJK SONUCU (AYRI TABLO)", style = MaterialTheme.typography.titleMedium, color = EmeraldOk, fontWeight = FontWeight.Black)
            }
            when {
                state.isLoadingOfficialResult -> {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = EmeraldOk)
                        Spacer(Modifier.width(8.dp))
                        Text("Resmi TJK sonucu kontrol ediliyor...", style = MaterialTheme.typography.labelSmall, color = Color.White)
                    }
                }
                state.officialRaceResult != null -> {
                    state.officialRaceResult.entries.take(5).forEach { e ->
                        Text(
                            text = "${e.position}. #${e.horseNo} ${e.horseName} (${e.jockeyName}) • ${e.finishTimeText}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White
                        )
                    }
                }
                else -> {
                    Text(
                        text = "Bu koşu için henüz resmi TJK sonucu yayınlanmadı veya Demo Modundasınız. Simülasyon sonuçları resmi TJK sıralamasını değiştirmez.",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFF94A3B8)
                    )
                }
            }
        }
    }
}

@Composable
private fun AnalysisTelemetryCard(
    snap: SimulationSnapshot,
    player: HorseSimState,
    diagnosis: String
) {
    ClayCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        rimColor = NeonCyan.copy(alpha = 0.45f)
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("YARIŞ ANALİZİ & SÜRÜŞ KARNESİ", style = MaterialTheme.typography.titleSmall, color = NeonCyan, fontWeight = FontWeight.Black)
            FintechSymmetricRow(
                items = listOf(
                    FintechMetricItem(
                        label = "İDEAL TEMPO",
                        value = "%${(snap.greenTimeRatio * 100f).roundToInt()}",
                        accentColor = EmeraldOk
                    ),
                    FintechMetricItem(
                        label = "DENGE SKORU",
                        value = "%${(player.balanceScore * 100f).roundToInt()}",
                        accentColor = NeonCyan
                    ),
                    FintechMetricItem(
                        label = "RİTİM UYUMU",
                        value = "%${snap.rhythmHarmony}",
                        accentColor = ClaySunnyGold
                    )
                )
            )
            if (diagnosis.isNotBlank()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0x66060C1A))
                        .border(1.dp, NeonCyan.copy(alpha = 0.28f), RoundedCornerShape(12.dp))
                        .padding(10.dp)
                ) {
                    Text(
                        text = diagnosis,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White
                    )
                }
            }
        }
    }
}

@Composable
private fun AiVerdictCard(
    verdictState: AiAudioUiState,
    onPlayAiVerdict: (AiGeneratedAudio) -> Unit
) {
    if (verdictState is AiAudioUiState.Idle) return
    ClayCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("ai_verdict_card"),
        shape = RoundedCornerShape(18.dp),
        rimColor = NeonCyan.copy(alpha = 0.55f)
    ) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "AI SPİKER YARIŞ ÖZETİ",
                    style = MaterialTheme.typography.titleSmall,
                    color = NeonCyan,
                    fontWeight = FontWeight.Black
                )
                if (verdictState is AiAudioUiState.Loading) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = NeonCyan)
                }
            }
            when (verdictState) {
                is AiAudioUiState.Loading -> {
                    Text(
                        text = "AI spiker koşu yorumunu ve sesini hazırlıyor...",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFFCBD5E1)
                    )
                }
                is AiAudioUiState.Ready -> {
                    Text(
                        text = verdictState.audio.scriptText,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White
                    )
                    ClayButton(
                        text = "SPİKER SESİNİ DİNLE",
                        onClick = { onPlayAiVerdict(verdictState.audio) },
                        topColor = ClayMint,
                        bottomColor = ClayMintDeep,
                        contentColor = NightNavy,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp),
                        testTag = "play_ai_verdict_button",
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                                contentDescription = "AI Spiker Yorumu Dinle",
                                tint = NightNavy,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    )
                }
                is AiAudioUiState.Error -> {
                    Text(
                        text = "AI yorum alınamadı: ${verdictState.message}",
                        style = MaterialTheme.typography.labelSmall,
                        color = CrimsonDanger
                    )
                }
                AiAudioUiState.Idle -> Unit
            }
        }
    }
}

private fun formatMarginTr(dtSec: Float): String {
    return when {
        dtSec < 0.04f -> "Burun Farkı"
        dtSec < 0.09f -> "Baş Farkı"
        dtSec < 0.16f -> "Boyun Farkı"
        dtSec < 0.28f -> "Yarım Boy"
        else -> "${String.format(Locale.US, "%.1f", dtSec / 0.17f)} Boy"
    }
}

private fun formatRaceMinutes(totalSeconds: Float): String {
    val safeSec = totalSeconds.coerceAtLeast(0f)
    val mins = (safeSec / 60f).toInt()
    val remSec = safeSec - mins * 60f
    return String.format(Locale.US, "%d:%05.2f dk", mins, remSec)
}
