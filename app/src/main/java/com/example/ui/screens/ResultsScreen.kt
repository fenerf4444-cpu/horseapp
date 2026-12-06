package com.example.ui.screens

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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.components.FintechBorderColor
import com.example.ui.components.FintechHairlineColor
import com.example.ui.components.FintechMetricItem
import com.example.ui.components.FintechSymmetricRow
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassIconTile
import com.example.ui.components.GlassPill
import com.example.ui.components.GlassPrimaryButton
import com.example.ui.components.SilkBadge
import com.example.ui.theme.AmberWarn
import com.example.ui.theme.ArenaGold
import com.example.ui.theme.CrimsonDanger
import com.example.ui.theme.EmeraldOk
import com.example.ui.theme.NeonCyan
import com.example.viewmodel.DerbiUiState
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun ResultsScreen(
    state: DerbiUiState,
    onReplayRace: () -> Unit,
    onReplayFinalStretch: () -> Unit = {},
    onBackToRaces: () -> Unit,
    onBackToLobby: () -> Unit
) {
    val snap = state.liveSnapshot ?: return
    val player = snap.playerHorse
    val reward = state.lastRewardBreakdown
    val top3 = snap.horses.take(3)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 640.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Open Showcase Window for 3D Close-up on Exhausted Horse & Jockey
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(176.dp)
                        .padding(top = 4.dp),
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
            }

            // Hero Banner with Symmetric Fintech KPI Strip
            item {
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    borderAccent = if (player.rank == 1) ArenaGold else NeonCyan.copy(alpha = 0.5f)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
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
                            fontWeight = FontWeight.ExtraBold,
                            color = if (player.rank == 1) ArenaGold else Color.White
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

            // Symmetric Podium Top 3
            item {
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    borderAccent = FintechBorderColor
                ) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            GlassIconTile(iconRes = R.drawable.ic_favori_crown, tint = ArenaGold, borderColor = ArenaGold.copy(alpha = 0.45f), size = 26.dp, iconSize = 14.dp)
                            Text("PODYUM SIRALAMASI", style = MaterialTheme.typography.titleSmall, color = ArenaGold, fontWeight = FontWeight.Bold)
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            top3.forEachIndexed { idx, h ->
                                val podiumColor = when (idx) {
                                    0 -> ArenaGold
                                    1 -> NeonCyan
                                    else -> EmeraldOk
                                }
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(Color(0x55060C1A))
                                        .border(1.dp, podiumColor.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
                                        .padding(vertical = 8.dp, horizontal = 6.dp)
                                ) {
                                    Text(
                                        text = "${idx + 1}. SIRA",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = podiumColor,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    SilkBadge(h.runner.silk, h.runner.no, size = 38.dp)
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = h.runner.name,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (h.isPlayer) ArenaGold else Color.White,
                                        fontWeight = FontWeight.Bold,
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

            // Reward Breakdown
            if (reward != null) {
                item {
                    GlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        borderAccent = EmeraldOk.copy(alpha = 0.45f)
                    ) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("KARİYER ÖDÜLÜ", style = MaterialTheme.typography.titleMedium, color = EmeraldOk)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("+${reward.totalXp} XP", style = MaterialTheme.typography.headlineMedium, color = ArenaGold)
                                Text("+${reward.totalPts} PTS", style = MaterialTheme.typography.headlineMedium, color = NeonCyan)
                            }
                            Text(
                                text = "Derece XP: ${reward.placementXp} • Risk x${String.format(Locale.US, "%.2f", reward.riskMultiplier)} • Tempo x${String.format(Locale.US, "%.2f", reward.tempoMultiplier)} • Seri x${String.format(Locale.US, "%.2f", reward.streakMultiplier)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (reward.surpriseBonusPct > 0 || reward.randomMountBonusPct > 0) {
                                Text(
                                    text = "Ek Bonuslar: Sürpriz +%${reward.surpriseBonusPct} • Rastgele Binek +%${reward.randomMountBonusPct}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ArenaGold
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

            // AI Coach Post-Race Diagnosis
            if (state.postRaceDiagnosisTr.isNotBlank()) {
                item {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(14.dp)) {
                            Text("AI YARIŞ KOÇU DEĞERLENDİRMESİ", style = MaterialTheme.typography.titleMedium, color = NeonCyan)
                            Spacer(Modifier.height(4.dp))
                            Text(state.postRaceDiagnosisTr, style = MaterialTheme.typography.bodyMedium, color = Color.White)
                        }
                    }
                }
            }

            // Pre-race Favorite Ranks vs Finish Results Card (Symmetric Fintech Comparison Matrix)
            item {
                val favSorted = snap.horses.sortedBy { it.runner.scoring?.favoriteRank ?: 99 }
                val highlights = (favSorted.take(4) + listOfNotNull(player.takeIf { h -> favSorted.take(4).none { it.runner.compoundId == h.runner.compoundId } }))
                GlassCard(
                    modifier = Modifier.fillMaxWidth().testTag("favorite_outcomes_card"),
                    shape = RoundedCornerShape(16.dp),
                    borderAccent = ArenaGold.copy(alpha = 0.45f)
                ) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            GlassIconTile(iconRes = R.drawable.ic_chart_bars, tint = ArenaGold, borderColor = ArenaGold.copy(alpha = 0.45f), size = 26.dp, iconSize = 14.dp)
                            Column {
                                Text("FAVORİ SIRALAMASI VE YARIŞ SONUCU", style = MaterialTheme.typography.titleSmall, color = ArenaGold, fontWeight = FontWeight.Bold)
                                Text("Yarış öncesi gösterilen favorilerin bitiriş sıralaması ve sapması", style = MaterialTheme.typography.labelSmall, color = Color(0xFF94A3B8))
                            }
                        }
                        // Table Header
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color(0x55060C1A))
                                .border(1.dp, FintechHairlineColor, RoundedCornerShape(8.dp))
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("ÖNCE", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = Color(0xFF94A3B8), modifier = Modifier.width(64.dp))
                            Text("SAFKAN", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = Color(0xFF94A3B8), modifier = Modifier.weight(1f))
                            Text("GÜÇ/%", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = Color(0xFF94A3B8), modifier = Modifier.width(56.dp), textAlign = TextAlign.End)
                            Text("SONUÇ", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = Color(0xFF94A3B8), modifier = Modifier.width(74.dp), textAlign = TextAlign.End)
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
                                    text = if (preRank <= 3) "$preRank. Fav" else "$preRank. Sıra",
                                    style = TextStyle(fontSize = 11.sp, fontWeight = FontWeight.Bold, fontFeatureSettings = "tnum", color = if (preRank == 1) ArenaGold else NeonCyan),
                                    modifier = Modifier.width(64.dp)
                                )
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                    SilkBadge(h.runner.silk, h.runner.no, size = 24.dp)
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
                                    modifier = Modifier.width(56.dp),
                                    textAlign = TextAlign.End
                                )
                                Box(modifier = Modifier.width(74.dp), contentAlignment = Alignment.CenterEnd) {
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

            // Full Simulation Standings Table (Tabular Fintech Grid)
            item {
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    borderAccent = FintechBorderColor
                ) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            GlassIconTile(iconRes = R.drawable.ic_lane_track, tint = Color.White, size = 26.dp, iconSize = 14.dp)
                            Text("SİMÜLASYON SIRALAMASI (Gerçek TJK sonucu değildir)", style = MaterialTheme.typography.titleSmall, color = Color.White, fontWeight = FontWeight.Bold)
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
                                    val favStr = if (favRank != null) "$favRank. Fav→${h.rank}." else ""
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

            // Separate Official TJK Result Panel
            item {
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    borderAccent = EmeraldOk.copy(alpha = 0.35f)
                ) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Verified, contentDescription = null, tint = EmeraldOk, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("RESMİ TJK SONUCU (AYRI TABLO)", style = MaterialTheme.typography.titleMedium, color = EmeraldOk)
                        }
                        when {
                            state.isLoadingOfficialResult -> {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = EmeraldOk)
                                    Spacer(Modifier.width(8.dp))
                                    Text("Resmi TJK sonucu kontrol ediliyor...", style = MaterialTheme.typography.labelSmall)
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
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            // Action Buttons
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (state.lastReplayFrames.isNotEmpty()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            GlassCard(
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("replay_stretch_button"),
                                onClick = onReplayFinalStretch,
                                borderAccent = ArenaGold.copy(alpha = 0.65f)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 10.dp, vertical = 13.dp),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Default.Replay, contentDescription = "Son Düzlük Tekrarı", tint = ArenaGold, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = "SON DÜZLÜK TEKRARI",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = ArenaGold,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1
                                    )
                                }
                            }
                            GlassCard(
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("replay_race_button"),
                                onClick = onReplayRace,
                                borderAccent = NeonCyan.copy(alpha = 0.55f)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 10.dp, vertical = 13.dp),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Default.Replay, contentDescription = "Tam Tekrar İzle", tint = NeonCyan, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = "TAM KOŞU TEKRARI",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = NeonCyan,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        GlassPrimaryButton(
                            text = "KOŞULARA DÖN",
                            onClick = onBackToRaces,
                            accentGold = false,
                            modifier = Modifier.weight(1f),
                            testTag = "results_back_races"
                        )
                        GlassPrimaryButton(
                            text = "ANA MENÜ",
                            onClick = onBackToLobby,
                            accentGold = true,
                            modifier = Modifier.weight(1f),
                            testTag = "results_back_lobby"
                        )
                    }
                }
            }
        }
    }
}

private fun formatRaceMinutes(totalSeconds: Float): String {
    val safeSec = totalSeconds.coerceAtLeast(0f)
    val mins = (safeSec / 60f).toInt()
    val remSec = safeSec - mins * 60f
    return String.format(Locale.US, "%d:%05.2f dk", mins, remSec)
}
