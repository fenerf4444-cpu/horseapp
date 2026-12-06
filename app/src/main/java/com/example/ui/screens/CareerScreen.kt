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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.player.CareerCatalog
import com.example.player.LicenseLevel
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassPill
import com.example.ui.components.GlassPrimaryButton
import com.example.ui.theme.ArenaGold
import com.example.ui.theme.EmeraldOk
import com.example.ui.theme.NeonCyan
import com.example.viewmodel.DerbiUiState

@Composable
fun CareerScreen(
    state: DerbiUiState,
    onBack: () -> Unit,
    onClaimQuest: (String) -> Unit,
    onBuyScouting: () -> Unit,
    onBuyExtraReroll: () -> Unit,
    onBuyOrEquipCosmetic: (String) -> Unit
) {
    val profile = state.careerProfile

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
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("career_back_button")) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Geri", tint = Color.White)
                }
                Spacer(Modifier.width(6.dp))
                Column(Modifier.weight(1f)) {
                    Text("Kariyer, Rozetler & PTS", style = MaterialTheme.typography.headlineMedium, color = ArenaGold)
                    Text("${profile.license.titleTr} • ${profile.xp} XP • ${profile.pts} PTS", style = MaterialTheme.typography.labelSmall, color = NeonCyan)
                }
            }

            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // License Ladder
                item {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("LİSANS SEVİYELERİ", style = MaterialTheme.typography.titleLarge, color = ArenaGold)
                            LicenseLevel.entries.forEach { lic ->
                                val unlocked = profile.license.level >= lic.level
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            if (unlocked) Icons.Default.CheckCircle else Icons.Default.Lock,
                                            contentDescription = null,
                                            tint = if (unlocked) EmeraldOk else Color(0xFF64748B)
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        Column {
                                            Text("Sv.${lic.level} ${lic.titleTr}", style = MaterialTheme.typography.titleMedium, color = if (unlocked) Color.White else Color(0xFF94A3B8))
                                            Text("${lic.groupAccessTr} • Güç %${lic.minPercentile}–${lic.maxPercentile}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    }
                                    Text("${lic.requiredWins}G / ${lic.requiredXp}XP", style = MaterialTheme.typography.labelSmall, color = ArenaGold)
                                }
                            }
                        }
                    }
                }

                // Daily Quests
                item {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("GÜNLÜK GÖREVLER", style = MaterialTheme.typography.titleLarge, color = NeonCyan)
                            profile.dailyQuests.forEach { q ->
                                val done = q.progress >= q.target
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(q.titleTr, style = MaterialTheme.typography.bodyMedium, color = Color.White, modifier = Modifier.weight(1f))
                                        if (q.claimed) {
                                            GlassPill("Alındı", EmeraldOk)
                                        } else if (done) {
                                            GlassPrimaryButton(
                                                text = "ÖDÜLÜ AL (+${q.ptsReward} PTS)",
                                                onClick = { onClaimQuest(q.id) },
                                                modifier = Modifier.height(40.dp)
                                            )
                                        } else {
                                            Text("${q.progress}/${q.target}", style = MaterialTheme.typography.labelLarge, color = ArenaGold)
                                        }
                                    }
                                    LinearProgressIndicator(
                                        progress = { (q.progress.toFloat() / q.target).coerceIn(0f, 1f) },
                                        modifier = Modifier.fillMaxWidth().height(5.dp),
                                        color = if (done) EmeraldOk else NeonCyan,
                                        trackColor = Color(0x441E293B)
                                    )
                                }
                            }
                        }
                    }
                }

                // Career Story Chapters (Fictional Mentor)
                item {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("KARİYER HİKÂYESİ (Kurgusal Anlatım)", style = MaterialTheme.typography.titleLarge, color = ArenaGold)
                            CareerCatalog.stories.forEach { ch ->
                                val unlocked = profile.license.level >= ch.requiredLevel
                                GlassCard(
                                    modifier = Modifier.fillMaxWidth(),
                                    tintColor = if (unlocked) Color(0x66172447) else Color(0x440B1120)
                                ) {
                                    Column(Modifier.padding(12.dp)) {
                                        Text(
                                            text = if (unlocked) ch.titleTr else "${ch.titleTr} (Sv.${ch.requiredLevel} Gerekli)",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = if (unlocked) ArenaGold else Color(0xFF94A3B8)
                                        )
                                        if (unlocked) {
                                            Text(ch.mentorQuoteTr, style = MaterialTheme.typography.bodyMedium, color = Color.White)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // PTS Shop (Scouting, Rerolls, Cosmetics - No Real Money / No Pay-to-Win)
                item {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("PTS MAĞAZASI (Bakiye: ${profile.pts} PTS)", style = MaterialTheme.typography.titleLarge, color = NeonCyan)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text("Scouting Raporu", style = MaterialTheme.typography.titleMedium, color = Color.White)
                                    Text("Saf model vs piyasa olasılığı detayını aç", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                if (profile.scoutingUnlocked) {
                                    GlassPill("Açık", EmeraldOk)
                                } else {
                                    GlassPrimaryButton(
                                        text = "120 PTS",
                                        onClick = onBuyScouting,
                                        enabled = profile.pts >= 120
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text("Ek Aday Yenileme Hakkı (${profile.extraRerolls}/2)", style = MaterialTheme.typography.titleMedium, color = Color.White)
                                    Text("Her koşuda +1 kalıcı binek yenileme hakkı", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                if (profile.extraRerolls >= 2) {
                                    GlassPill("Maks.", EmeraldOk)
                                } else {
                                    GlassPrimaryButton(
                                        text = "180 PTS",
                                        onClick = onBuyExtraReroll,
                                        enabled = profile.pts >= 180
                                    )
                                }
                            }
                            CareerCatalog.cosmetics.forEach { item ->
                                val owned = item.id in profile.unlockedCosmeticIds
                                val equipped = profile.equippedCosmeticId == item.id
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(Modifier.weight(1f)) {
                                        Text(item.titleTr, style = MaterialTheme.typography.titleMedium, color = Color(item.accentHex))
                                        Text("${item.categoryTr} (TJK formasını değiştirmez)", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    GlassPrimaryButton(
                                        text = when {
                                            equipped -> "TAKILI"
                                            owned -> "TAK"
                                            else -> "${item.costPts} PTS"
                                        },
                                        onClick = { onBuyOrEquipCosmetic(item.id) },
                                        enabled = owned || profile.pts >= item.costPts,
                                        accentGold = !equipped
                                    )
                                }
                            }
                        }
                    }
                }

                // 9 Badges
                item {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("ROZETLER (${profile.unlockedBadgeIds.size}/${CareerCatalog.badges.size})", style = MaterialTheme.typography.titleLarge, color = ArenaGold)
                            CareerCatalog.badges.forEach { badge ->
                                val unlocked = badge.id in profile.unlockedBadgeIds
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        Icons.Default.EmojiEvents,
                                        contentDescription = null,
                                        tint = if (unlocked) ArenaGold else Color(0xFF475569)
                                    )
                                    Spacer(Modifier.width(10.dp))
                                    Column(Modifier.weight(1f)) {
                                        Text(badge.titleTr, style = MaterialTheme.typography.titleMedium, color = if (unlocked) Color.White else Color(0xFF94A3B8))
                                        Text(badge.descriptionTr, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    GlassPill("+${badge.ptsReward} PTS", if (unlocked) EmeraldOk else Color(0xFF64748B))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
