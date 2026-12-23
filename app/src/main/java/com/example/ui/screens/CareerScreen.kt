package com.example.ui.screens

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
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.SurfaceType
import com.example.player.CareerCatalog
import com.example.player.CareerProfile
import com.example.player.LicenseLevel
import com.example.ui.components.ClayButton
import com.example.ui.components.ClayCard
import com.example.ui.components.FintechMetricItem
import com.example.ui.components.FintechSymmetricRow
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassPill
import com.example.ui.components.GlassPrimaryButton
import com.example.ui.theme.ArenaGold
import com.example.ui.theme.ClayCobalt
import com.example.ui.theme.ClayCobaltDeep
import com.example.ui.theme.ClayMint
import com.example.ui.theme.ClayMintDeep
import com.example.ui.theme.ClaySunnyGold
import com.example.ui.theme.ClaySunnyOrange
import com.example.ui.theme.EmeraldOk
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NightNavy
import com.example.viewmodel.DerbiUiState
import java.util.Locale

private enum class CareerTab(val labelTr: String, val tag: String) {
    WEEKLY_CUP("Haftalık Kupa", "career_tab_cup"),
    STABLE("Ahır & Ekipman", "career_tab_stable"),
    CAREER("Kariyer", "career_tab_career")
}

@Composable
fun CareerScreen(
    state: DerbiUiState,
    onBack: () -> Unit,
    onClaimQuest: (String) -> Unit,
    onClaimWeeklyCupGoal: (String) -> Unit = {},
    onBuyStableUpgrade: (String) -> Unit = {},
    onBuyScouting: () -> Unit,
    onBuyExtraReroll: () -> Unit,
    onBuyOrEquipCosmetic: (String) -> Unit
) {
    val profile = state.careerProfile
    var activeTab by remember { mutableStateOf(CareerTab.WEEKLY_CUP) }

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
                    Text(
                        text = "Kupa, Ahır & Kariyer",
                        style = MaterialTheme.typography.headlineMedium,
                        color = ArenaGold,
                        fontWeight = FontWeight.Black,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${profile.license.titleTr} • ${profile.xp} XP • ${profile.pts} PTS",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = JetBrainsMonoFamily,
                            fontFeatureSettings = "tnum"
                        ),
                        color = NeonCyan
                    )
                }
            }

            // 3-Tab Clay Segmented Header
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
                    CareerTab.entries.forEach { tab ->
                        val selected = tab == activeTab
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag(tab.tag)
                                .clip(RoundedCornerShape(14.dp))
                                .background(
                                    if (selected) Brush.verticalGradient(listOf(ClaySunnyGold, ClaySunnyOrange))
                                    else Brush.verticalGradient(listOf(Color(0x551E293B), Color(0x550F172A)))
                                )
                                .border(
                                    width = if (selected) 1.4.dp else 0.8.dp,
                                    color = if (selected) Color.White.copy(alpha = 0.65f) else Color.White.copy(alpha = 0.14f),
                                    shape = RoundedCornerShape(14.dp)
                                )
                                .clickable { activeTab = tab }
                                .padding(horizontal = 6.dp, vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = tab.labelTr,
                                style = MaterialTheme.typography.labelMedium.copy(fontSize = 11.5.sp),
                                color = if (selected) NightNavy else Color(0xFFE2E8F0),
                                fontWeight = FontWeight.Black,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                when (activeTab) {
                    CareerTab.WEEKLY_CUP -> {
                        weeklyCupItems(profile = profile, onClaimWeeklyCupGoal = onClaimWeeklyCupGoal)
                    }
                    CareerTab.STABLE -> {
                        stableAndShopItems(
                            profile = profile,
                            onBuyStableUpgrade = onBuyStableUpgrade,
                            onBuyScouting = onBuyScouting,
                            onBuyExtraReroll = onBuyExtraReroll,
                            onBuyOrEquipCosmetic = onBuyOrEquipCosmetic
                        )
                    }
                    CareerTab.CAREER -> {
                        careerProgressionItems(profile = profile, onClaimQuest = onClaimQuest)
                    }
                }
            }
        }
    }
}

private fun androidx.compose.foundation.lazy.LazyListScope.weeklyCupItems(
    profile: CareerProfile,
    onClaimWeeklyCupGoal: (String) -> Unit
) {
    val cup = profile.weeklyCup
    val surfaceLabel = SurfaceType.entries.firstOrNull { it.name == cup.targetSurfaceName }?.labelTr ?: "Tüm Pistler"

    item {
        ClayCard(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("weekly_cup_hero_card"),
            shape = RoundedCornerShape(22.dp),
            rimColor = ClaySunnyGold.copy(alpha = 0.65f)
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Default.WorkspacePremium,
                            contentDescription = null,
                            tint = ClaySunnyGold,
                            modifier = Modifier.size(26.dp)
                        )
                        Column {
                            Text(
                                text = cup.cupTitleTr,
                                style = MaterialTheme.typography.titleMedium,
                                color = ClaySunnyGold,
                                fontWeight = FontWeight.Black,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "Gerçek haftalık hedefler • Kişisel rekorlar",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFFCBD5E1)
                            )
                        }
                    }
                    GlassPill(text = "$surfaceLabel • ${cup.targetDistanceMin}m+", color = NeonCyan)
                }

                FintechSymmetricRow(
                    items = listOf(
                        FintechMetricItem("KUPA PUANI", "${cup.cupPoints}", ClaySunnyGold),
                        FintechMetricItem("KOŞU", "${cup.racesCompleted}", Color.White),
                        FintechMetricItem("GALİBİYET", "${cup.cupWins}", EmeraldOk)
                    )
                )
                FintechSymmetricRow(
                    items = listOf(
                        FintechMetricItem(
                            label = "EN İYİ SIRA",
                            value = if (cup.bestFinishPos > 0) "${cup.bestFinishPos}." else "-",
                            accentColor = if (cup.bestFinishPos == 1) ClaySunnyGold else Color.White
                        ),
                        FintechMetricItem(
                            label = "EN İYİ TEMPO",
                            value = if (cup.bestTempoScore > 0) "%${cup.bestTempoScore}" else "-",
                            accentColor = NeonCyan
                        ),
                        FintechMetricItem(
                            label = "EN İYİ SÜRE",
                            value = cup.bestTimeSeconds?.let(::formatCupSeconds) ?: "-",
                            accentColor = ClayMint
                        )
                    )
                )
            }
        }
    }

    item {
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("HAFTALIK KUPA HEDEFLERİ", style = MaterialTheme.typography.titleLarge, color = NeonCyan)
                cup.goals.forEach { g ->
                    val done = g.progress >= g.target
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                Text(g.titleTr, style = MaterialTheme.typography.bodyMedium, color = Color.White, fontWeight = FontWeight.SemiBold)
                                Text("+${g.ptsReward} PTS • +${g.xpReward} XP", style = MaterialTheme.typography.labelSmall, color = ArenaGold)
                            }
                            if (g.claimed) {
                                GlassPill("Alındı", EmeraldOk)
                            } else if (done) {
                                ClayButton(
                                    text = "AL (+${g.ptsReward})",
                                    onClick = { onClaimWeeklyCupGoal(g.id) },
                                    topColor = ClayMint,
                                    bottomColor = ClayMintDeep,
                                    contentColor = NightNavy,
                                    modifier = Modifier.heightIn(min = 48.dp),
                                    testTag = "claim_cup_goal_${g.id}"
                                )
                            } else {
                                Text(
                                    text = "${g.progress}/${g.target}",
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontFamily = JetBrainsMonoFamily,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    color = ArenaGold
                                )
                            }
                        }
                        LinearProgressIndicator(
                            progress = { (g.progress.toFloat() / g.target.coerceAtLeast(1)).coerceIn(0f, 1f) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(50)),
                            color = if (done) EmeraldOk else NeonCyan,
                            trackColor = Color(0x441E293B)
                        )
                    }
                }
            }
        }
    }

    item {
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("GEÇMİŞ HAFTALARIM", style = MaterialTheme.typography.titleLarge, color = ArenaGold)
                if (cup.pastWeeks.isEmpty()) {
                    Text(
                        text = "Henüz tamamlanmış önceki hafta kaydın yok. Bu hafta koşularını tamamlayarak ilk kupa arşivini oluşturabilirsin.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFF94A3B8)
                    )
                } else {
                    cup.pastWeeks.forEach { rec ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(0x55060C1A))
                                .border(1.dp, Color.White.copy(alpha = 0.10f), RoundedCornerShape(12.dp))
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(rec.cupTitleTr, style = MaterialTheme.typography.bodySmall, color = Color.White, fontWeight = FontWeight.Bold)
                                Text(
                                    text = "${rec.wins} Galibiyet • En iyi tempo %${rec.bestTempo}" +
                                        (rec.bestTimeSeconds?.let { " • ${formatCupSeconds(it)}" } ?: ""),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFF94A3B8)
                                )
                            }
                            GlassPill("${rec.cupPoints} Puan", ClaySunnyGold)
                        }
                    }
                }
            }
        }
    }
}

private fun androidx.compose.foundation.lazy.LazyListScope.stableAndShopItems(
    profile: CareerProfile,
    onBuyStableUpgrade: (String) -> Unit,
    onBuyScouting: () -> Unit,
    onBuyExtraReroll: () -> Unit,
    onBuyOrEquipCosmetic: (String) -> Unit
) {
    item {
        ClayCard(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("stable_upgrades_card"),
            shape = RoundedCornerShape(22.dp),
            rimColor = ClayMint.copy(alpha = 0.55f)
        ) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text("AHIR GELİŞTİRMELERİ", style = MaterialTheme.typography.titleLarge, color = ClayMint)
                        Text(
                            text = "Yarışlardan kazanılan PTS ile dengeli ekipman katkısı (gerçek para yok)",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFFCBD5E1)
                        )
                    }
                    GlassPill("${profile.pts} PTS", ClaySunnyGold)
                }

                CareerCatalog.stableUpgrades.forEach { up ->
                    val lvl = (profile.stableUpgradeLevels[up.id] ?: 0).coerceIn(0, up.maxLevel)
                    val isMax = lvl >= up.maxLevel
                    val cost = up.costForNextLevel(lvl)
                    val canBuy = !isMax && profile.pts >= cost

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color(0x55060C1A))
                            .border(1.dp, if (isMax) EmeraldOk.copy(alpha = 0.45f) else Color.White.copy(alpha = 0.12f), RoundedCornerShape(14.dp))
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Default.Speed, contentDescription = null, tint = if (lvl > 0) ClayMint else Color(0xFF94A3B8), modifier = Modifier.size(16.dp))
                                Text(up.titleTr, style = MaterialTheme.typography.titleMedium, color = Color.White, fontWeight = FontWeight.ExtraBold)
                            }
                            Text(up.perkLabelTr, style = MaterialTheme.typography.labelSmall, color = NeonCyan)
                            Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
                                repeat(up.maxLevel) { pip ->
                                    Box(
                                        modifier = Modifier
                                            .size(width = 18.dp, height = 6.dp)
                                            .clip(CircleShape)
                                            .background(if (pip < lvl) EmeraldOk else Color(0x4494A3B8))
                                    )
                                }
                                Text(
                                    text = "Sv.$lvl/${up.maxLevel}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                    color = if (isMax) EmeraldOk else Color(0xFFCBD5E1)
                                )
                            }
                        }

                        if (isMax) {
                            GlassPill("Maks.", EmeraldOk)
                        } else {
                            ClayButton(
                                text = "$cost PTS",
                                onClick = { onBuyStableUpgrade(up.id) },
                                enabled = canBuy,
                                topColor = if (canBuy) ClaySunnyGold else Color(0xFF334155),
                                bottomColor = if (canBuy) ClaySunnyOrange else Color(0xFF1E293B),
                                contentColor = if (canBuy) NightNavy else Color(0xFF94A3B8),
                                modifier = Modifier.heightIn(min = 48.dp),
                                testTag = "buy_upgrade_${up.id}"
                            )
                        }
                    }
                }
            }
        }
    }

    item {
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("PTS MAĞAZASI & KOZMETİK", style = MaterialTheme.typography.titleLarge, color = NeonCyan)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f).padding(end = 8.dp)) {
                        Text("Scouting Raporu", style = MaterialTheme.typography.titleMedium, color = Color.White)
                        Text("Saf model vs piyasa olasılığı detayını aç", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    if (profile.scoutingUnlocked) {
                        GlassPill("Açık", EmeraldOk)
                    } else {
                        GlassPrimaryButton(
                            text = "120 PTS",
                            onClick = onBuyScouting,
                            enabled = profile.pts >= 120,
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f).padding(end = 8.dp)) {
                        Text("Ek Aday Yenileme Hakkı (${profile.extraRerolls}/2)", style = MaterialTheme.typography.titleMedium, color = Color.White)
                        Text("Her koşuda +1 kalıcı binek yenileme hakkı", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    if (profile.extraRerolls >= 2) {
                        GlassPill("Maks.", EmeraldOk)
                    } else {
                        GlassPrimaryButton(
                            text = "180 PTS",
                            onClick = onBuyExtraReroll,
                            enabled = profile.pts >= 180,
                            modifier = Modifier.heightIn(min = 48.dp)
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
                        Column(Modifier.weight(1f).padding(end = 8.dp)) {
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
                            accentGold = !equipped,
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }
            }
        }
    }
}

private fun androidx.compose.foundation.lazy.LazyListScope.careerProgressionItems(
    profile: CareerProfile,
    onClaimQuest: (String) -> Unit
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
                            Text(q.titleTr, style = MaterialTheme.typography.bodyMedium, color = Color.White, modifier = Modifier.weight(1f).padding(end = 8.dp))
                            if (q.claimed) {
                                GlassPill("Alındı", EmeraldOk)
                            } else if (done) {
                                ClayButton(
                                    text = "ÖDÜL (+${q.ptsReward})",
                                    onClick = { onClaimQuest(q.id) },
                                    topColor = ClayCobalt,
                                    bottomColor = ClayCobaltDeep,
                                    contentColor = Color.White,
                                    modifier = Modifier.heightIn(min = 48.dp)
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

    // Career Story Chapters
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

    // Badges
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

private fun formatCupSeconds(totalSeconds: Float): String {
    val safeSec = totalSeconds.coerceAtLeast(0f)
    val mins = (safeSec / 60f).toInt()
    val remSec = safeSec - mins * 60f
    return String.format(Locale.US, "%d:%05.2f", mins, remSec)
}
