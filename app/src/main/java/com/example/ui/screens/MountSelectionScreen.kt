package com.example.ui.screens

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.CompareArrows
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.domain.HorseCoat
import com.example.domain.ModelConfidence
import com.example.domain.RiskTier
import com.example.domain.Runner
import com.example.player.MountEligibility
import com.example.simulation.JockeyControlMode
import com.example.ui.components.FintechBorderColor
import com.example.ui.components.FintechHairlineColor
import com.example.ui.components.FintechMetricItem
import com.example.ui.components.FintechSymmetricRow
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassIconTile
import com.example.ui.components.GlassPill
import com.example.ui.components.GlassPrimaryButton
import com.example.ui.components.ScoringFactorBreakdownGrid
import com.example.ui.components.SilkBadge
import com.example.ui.theme.AmberWarn
import com.example.ui.theme.ArenaGold
import com.example.ui.theme.CrimsonDanger
import com.example.ui.theme.EmeraldOk
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NightNavyElevated
import com.example.viewmodel.DerbiUiState
import kotlin.math.roundToInt

@Composable
fun MountSelectionScreen(
    state: DerbiUiState,
    onBack: () -> Unit,
    onReroll: () -> Unit,
    onPickRandom: () -> Unit,
    onSelectMount: (MountEligibility) -> Unit,
    onToggleCompare: (Runner) -> Unit,
    onSelectControlMode: (JockeyControlMode) -> Unit,
    onStartRace: () -> Unit
) {
    val race = state.selectedRace ?: return
    val mountState = state.mountSelection ?: return
    var detailRunner by remember { mutableStateOf<Runner?>(null) }
    var showFullField by remember { mutableStateOf(true) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 680.dp)
                .fillMaxSize()
        ) {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("mount_back_button")) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Geri", tint = Color.White)
                }
                Spacer(Modifier.width(6.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("${race.raceNo}. Koşu • Binek Seçimi", style = MaterialTheme.typography.headlineMedium, color = ArenaGold)
                    Text(
                        text = "${race.distanceMeters}m ${race.surface.labelTr} (${race.trackCondition.labelTr}) • ${race.groupText} • ${race.breed.labelTr}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                // Reroll Pips ●●●
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.padding(end = 8.dp)
                ) {
                    repeat(3) { i ->
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(if (i < mountState.rerollsRemaining) ArenaGold else Color(0xFF334155))
                        )
                    }
                }
            }

            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Action Row: YENİLE + RASTGELE AT
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        GlassCard(
                            modifier = Modifier
                                .weight(1f)
                                .testTag("reroll_button"),
                            onClick = onReroll,
                            borderAccent = NeonCyan.copy(alpha = 0.45f)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.Refresh, contentDescription = "Yenile", tint = NeonCyan, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = if (mountState.rerollsRemaining > 0) "YENİLE (${mountState.rerollsRemaining})" else "OTOMATİK ÖNER",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = NeonCyan
                                )
                            }
                        }
                        GlassCard(
                            modifier = Modifier
                                .weight(1f)
                                .testTag("random_mount_button"),
                            onClick = onPickRandom,
                            borderAccent = ArenaGold.copy(alpha = 0.5f)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.Casino, contentDescription = "Rastgele At", tint = ArenaGold, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = "RASTGELE AT (+%15)",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = ArenaGold
                                )
                            }
                        }
                    }
                }

                item {
                    Text(
                        text = if (mountState.usedRandomMount) "Rastgele Seçilen Binek" else "Sana Sunulan 3 Aday",
                        style = MaterialTheme.typography.titleLarge,
                        color = Color.White
                    )
                }

                // 3 Candidates (or selected random mount)
                val visibleCandidates = if (mountState.usedRandomMount && mountState.selectedMount != null) {
                    listOf(mountState.selectedMount)
                } else {
                    mountState.candidates
                }
                items(visibleCandidates.size) { idx ->
                    val elig = visibleCandidates[idx]
                    val isSelected = mountState.selectedMount?.runner?.compoundId == elig.runner.compoundId
                    RunnerGlassCard(
                        elig = elig,
                        isSelected = isSelected,
                        isCompared = state.compareRunners.any { it.compoundId == elig.runner.compoundId },
                        onSelect = { onSelectMount(elig) },
                        onOpenDetails = { detailRunner = elig.runner },
                        onToggleCompare = { onToggleCompare(elig.runner) }
                    )
                }

                // Side-by-Side Fintech Comparison Strip (max 3)
                if (state.compareRunners.isNotEmpty()) {
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                GlassIconTile(iconRes = R.drawable.ic_chart_bars, tint = NeonCyan, size = 26.dp, iconSize = 14.dp)
                                Text("KARŞILAŞTIRMA MATRİSİ (${state.compareRunners.size}/3)", style = MaterialTheme.typography.titleMedium, color = NeonCyan)
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                state.compareRunners.forEach { r ->
                                    val cFav = r.scoring?.favoriteRank
                                    val cPow = r.scoring?.powerScore ?: 0
                                    val cProb = ((r.scoring?.finalProbability ?: 0f) * 100f).roundToInt()
                                    GlassCard(
                                        modifier = Modifier.width(214.dp),
                                        shape = RoundedCornerShape(14.dp),
                                        borderAccent = NeonCyan.copy(alpha = 0.45f)
                                    ) {
                                        Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                SilkBadge(r.silk, r.no, size = 28.dp)
                                                Column(Modifier.weight(1f)) {
                                                    Text("#${r.no} ${r.name}", style = MaterialTheme.typography.titleSmall, color = ArenaGold, maxLines = 1)
                                                    Text(r.jockeyName, style = MaterialTheme.typography.labelSmall, color = Color(0xFF94A3B8), maxLines = 1)
                                                }
                                            }
                                            FintechSymmetricRow(
                                                items = listOf(
                                                    FintechMetricItem("FAVORİ", cFav?.let { "$it." } ?: "-", if (cFav == 1) ArenaGold else Color.White),
                                                    FintechMetricItem("GÜÇ", "$cPow", ArenaGold, progressFraction = cPow / 100f),
                                                    FintechMetricItem("OLASILIK", "%$cProb", NeonCyan, progressFraction = cProb / 100f)
                                                ),
                                                cellPaddingVertical = 6.dp
                                            )
                                            Text("Stil: ${r.style.labelTr} • K${r.startBox} • ${r.weightKg ?: "-"}kg", style = MaterialTheme.typography.labelSmall, color = Color(0xFFCBD5E1))
                                            Text("HP: ${r.handicapPoints ?: "-"} • Son6: ${r.last6Text.ifBlank { "-" }}", style = MaterialTheme.typography.labelSmall, color = Color(0xFF94A3B8))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Control Mode Selector
                item {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Jokey Kontrol Modu", style = MaterialTheme.typography.titleMedium, color = Color.White)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                JockeyControlMode.entries.forEach { mode ->
                                    val active = state.controlMode == mode
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("mode_${mode.name}")
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(if (active) ArenaGold else Color(0x331E293B))
                                            .clickable { onSelectControlMode(mode) }
                                            .padding(vertical = 10.dp, horizontal = 6.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = mode.labelTr,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = if (active) Color(0xFF050914) else Color.White
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Full Race Field Row-by-Row (expanded by default, including locked & KOSMAZ horses)
                item {
                    GlassCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("toggle_full_field"),
                        onClick = { showFullField = !showFullField }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "TÜM KOŞU LİSTESİ (${race.runners.size} Safkan • Satır Satır)",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = ArenaGold,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Favori sırası, güç puanı, kulvar ve kiloyu tek bakışta incele",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFF94A3B8)
                                )
                            }
                            Text(if (showFullField) "▲" else "▼", color = ArenaGold)
                        }
                    }
                }

                if (showFullField) {
                    val eligById = mountState.allField.associateBy { it.runner.compoundId }
                    items(race.runners.size) { idx ->
                        val r = race.runners[idx]
                        if (r.isScratched) {
                            GlassCard(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("field_row_${r.no}"),
                                shape = RoundedCornerShape(12.dp),
                                tintColor = Color(0x551E293B),
                                borderAccent = Color(0x4464748B)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    SilkBadge(r.silk, r.no, size = 32.dp)
                                    Spacer(Modifier.width(10.dp))
                                    Column(Modifier.weight(1f)) {
                                        Text(r.name, style = MaterialTheme.typography.bodyMedium, color = Color(0xFF94A3B8), fontWeight = FontWeight.Bold)
                                        Text("${r.jockeyName} • ${r.scratchReason ?: "Koşmuyor / Çıkarıldı"}", style = MaterialTheme.typography.labelSmall, color = CrimsonDanger)
                                    }
                                    GlassPill(text = "KOŞMUYOR", color = CrimsonDanger)
                                }
                            }
                        } else {
                            val elig = eligById[r.compoundId]
                            if (elig != null) {
                                FullFieldRunnerRow(
                                    elig = elig,
                                    isSelected = mountState.selectedMount?.runner?.compoundId == r.compoundId,
                                    isCompared = state.compareRunners.any { it.compoundId == r.compoundId },
                                    onSelect = { onSelectMount(elig) },
                                    onOpenDetails = { detailRunner = r },
                                    onToggleCompare = { onToggleCompare(r) }
                                )
                            }
                        }
                    }
                }

                item { Spacer(Modifier.height(8.dp)) }
            }

            // Bottom Sticky Start CTA
            val selected = mountState.selectedMount
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                GlassPrimaryButton(
                    text = if (selected != null) {
                        "BİN / START AL — #${selected.runner.no} ${selected.runner.name}"
                    } else {
                        "BİNEK SEÇ"
                    },
                    onClick = onStartRace,
                    enabled = selected != null,
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "board_start_button"
                )
            }
        }
    }

    detailRunner?.let { runner ->
        RunnerAnalysisDialog(
            runner = runner,
            scoutingUnlocked = state.careerProfile.scoutingUnlocked,
            onDismiss = { detailRunner = null }
        )
    }
}

@Composable
private fun FullFieldRunnerRow(
    elig: MountEligibility,
    isSelected: Boolean,
    isCompared: Boolean,
    onSelect: () -> Unit,
    onOpenDetails: () -> Unit,
    onToggleCompare: () -> Unit
) {
    val r = elig.runner
    val sc = r.scoring
    val favRank = sc?.favoriteRank
    val powerScore = sc?.powerScore ?: 0
    val winPct = ((sc?.finalProbability ?: 0f) * 100f).roundToInt()
    val favColor = when (favRank) {
        1 -> ArenaGold
        2 -> NeonCyan
        3 -> EmeraldOk
        else -> Color(0xFF94A3B8)
    }

    GlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("field_row_${r.no}"),
        shape = RoundedCornerShape(12.dp),
        borderAccent = when {
            !elig.isUnlocked -> Color(0x3864748B)
            isSelected -> ArenaGold
            else -> FintechBorderColor
        },
        tintColor = when {
            !elig.isUnlocked -> Color(0x550B1120)
            isSelected -> Color(0xCC162547)
            else -> Color(0x99081022)
        },
        onClick = { if (elig.isUnlocked) onSelect() }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(width = 48.dp, height = 36.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .border(
                        1.dp,
                        if (isSelected) ArenaGold else Color(0x44FFFFFF),
                        RoundedCornerShape(8.dp)
                    )
            ) {
                Image(
                    painter = painterResource(horseCoatDrawable(r.coat)),
                    contentDescription = "${r.name} ${r.coat.labelTr}",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            SilkBadge(silk = r.silk, horseNo = r.no, size = 32.dp)

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Text(
                        text = r.name,
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (isSelected) ArenaGold else Color.White,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                    if (!elig.isUnlocked) {
                        Icon(Icons.Default.Lock, contentDescription = "Kilitli", tint = AmberWarn, modifier = Modifier.size(13.dp))
                    }
                    if (isSelected) {
                        GlassPill(text = "SEÇİLİ", color = ArenaGold)
                    }
                }
                Text(
                    text = "${r.jockeyName} • ${r.style.labelTr} • K${r.startBox} • ${r.weightKg?.roundToInt() ?: "-"}kg • Son6: ${r.last6Text.ifBlank { "-" }}",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = Color(0xFF94A3B8),
                    maxLines = 1
                )
            }

            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                if (favRank != null) {
                    Text(
                        text = if (favRank <= 3) "$favRank. Fav" else "$favRank. Sıra",
                        style = MaterialTheme.typography.labelSmall,
                        color = favColor,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
                Text(
                    text = "G:$powerScore • %$winPct",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = NeonCyan,
                    fontWeight = FontWeight.SemiBold
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(0.dp)) {
                IconButton(onClick = onToggleCompare, modifier = Modifier.size(36.dp)) {
                    Icon(
                        Icons.Default.CompareArrows,
                        contentDescription = "Karşılaştır",
                        tint = if (isCompared) NeonCyan else Color(0xFF64748B),
                        modifier = Modifier.size(16.dp)
                    )
                }
                IconButton(onClick = onOpenDetails, modifier = Modifier.size(36.dp)) {
                    Icon(
                        Icons.Default.Info,
                        contentDescription = "Analiz",
                        tint = ArenaGold,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun RunnerGlassCard(
    elig: MountEligibility,
    isSelected: Boolean,
    isCompared: Boolean,
    onSelect: () -> Unit,
    onOpenDetails: () -> Unit,
    onToggleCompare: () -> Unit
) {
    val r = elig.runner
    val sc = r.scoring
    val powerScore = sc?.powerScore ?: 0
    val winPct = ((sc?.finalProbability ?: 0f) * 100f).roundToInt()
    val favRank = sc?.favoriteRank
    val favColor = when (favRank) {
        1 -> ArenaGold
        2 -> NeonCyan
        3 -> EmeraldOk
        else -> Color(0xFFCBD5E1)
    }
    val riskColor = when (sc?.riskTier) {
        RiskTier.FAVORI -> ArenaGold
        RiskTier.DENGELI -> NeonCyan
        RiskTier.SURPRIZ -> EmeraldOk
        null -> Color.Gray
    }

    GlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("runner_card_${r.no}"),
        shape = RoundedCornerShape(16.dp),
        borderAccent = when {
            !elig.isUnlocked -> Color(0x4464748B)
            isSelected -> ArenaGold
            else -> FintechBorderColor
        },
        tintColor = when {
            !elig.isUnlocked -> Color(0x660B1120)
            isSelected -> Color(0xCC162547)
            else -> Color(0xAA0B1328)
        },
        onClick = { if (elig.isUnlocked) onSelect() }
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(width = 74.dp, height = 56.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .border(
                            1.2.dp,
                            if (isSelected) ArenaGold else Color(0x44FFFFFF),
                            RoundedCornerShape(12.dp)
                        )
                ) {
                    Image(
                        painter = painterResource(horseCoatDrawable(r.coat)),
                        contentDescription = "${r.name} (${r.coat.labelTr})",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    listOf(Color.Transparent, Color(0xAA050914))
                                )
                            )
                    )
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(3.dp)
                    ) {
                        SilkBadge(silk = r.silk, horseNo = r.no, size = 24.dp)
                    }
                }
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(r.name, style = MaterialTheme.typography.titleMedium, color = Color.White, fontWeight = FontWeight.Bold)
                        if (!elig.isUnlocked) {
                            Icon(Icons.Default.Lock, contentDescription = "Kilitli", tint = AmberWarn, modifier = Modifier.size(15.dp))
                        }
                    }
                    Text(
                        text = "${r.jockeyName} • ${r.coat.labelTr} • ${r.ageText.ifBlank { "-" }}",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFFCBD5E1)
                    )
                    Text(
                        text = "Ant: ${r.trainerName} • Son6: ${r.last6Text.ifBlank { "-" }}",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFF94A3B8)
                    )
                }
                if (favRank != null) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        GlassIconTile(
                            iconRes = R.drawable.ic_favori_crown,
                            tint = favColor,
                            borderColor = favColor.copy(alpha = 0.45f),
                            size = 26.dp,
                            iconSize = 14.dp
                        )
                        GlassPill(
                            text = if (favRank <= 3) "$favRank. FAVORİ" else "$favRank. SIRA",
                            color = favColor
                        )
                    }
                }
            }

            // Symmetric 4-Column Fintech KPI Matrix (equal widths + 1dp hairline dividers + micro-bars)
            val oddsLabel = when {
                r.agfPercent != null -> "AGF %${r.agfPercent.roundToInt()}"
                r.ganyanOdds != null -> "Gny ${r.ganyanOdds}"
                else -> "HP ${r.handicapPoints ?: "-"}"
            }
            FintechSymmetricRow(
                items = listOf(
                    FintechMetricItem(
                        label = "SIRALAMA",
                        value = favRank?.let { "$it. Fav" } ?: "-",
                        accentColor = favColor,
                        iconRes = R.drawable.ic_favori_crown,
                        subLabel = sc?.riskTier?.labelTr
                    ),
                    FintechMetricItem(
                        label = "GÜÇ PUANI",
                        value = if (sc != null) "$powerScore/100" else "-",
                        accentColor = ArenaGold,
                        iconRes = R.drawable.ic_chart_bars,
                        progressFraction = powerScore / 100f
                    ),
                    FintechMetricItem(
                        label = "OLASILIK",
                        value = "%$winPct",
                        accentColor = NeonCyan,
                        iconRes = R.drawable.ic_telemetry_gauge,
                        progressFraction = (winPct / 100f).coerceIn(0.03f, 1f)
                    ),
                    FintechMetricItem(
                        label = "KULVAR / KG",
                        value = "K${r.startBox} • ${r.weightKg?.roundToInt() ?: "-"}",
                        accentColor = Color.White,
                        iconRes = R.drawable.ic_lane_track,
                        subLabel = oddsLabel
                    )
                )
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f).horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    GlassPill(text = r.style.labelTr, color = riskColor)
                    r.ekuriGroup?.let { eg ->
                        GlassPill(text = "Eküri #$eg", color = ArenaGold)
                    }
                    if (r.tackCodes.isNotEmpty()) {
                        GlassPill(text = r.tackCodes.joinToString(" "), color = NeonCyan)
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    IconButton(onClick = onToggleCompare, modifier = Modifier.size(40.dp)) {
                        Icon(
                            Icons.Default.CompareArrows,
                            contentDescription = "Karşılaştır",
                            tint = if (isCompared) NeonCyan else Color(0xFF94A3B8),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    IconButton(onClick = onOpenDetails, modifier = Modifier.size(40.dp)) {
                        Icon(
                            Icons.Default.Info,
                            contentDescription = "14 Faktör Analizi",
                            tint = ArenaGold,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            if (!elig.isUnlocked && elig.lockReasonTr != null) {
                Text(
                    text = elig.lockReasonTr,
                    style = MaterialTheme.typography.labelSmall,
                    color = AmberWarn
                )
            }
        }
    }
}

@Composable
private fun RunnerAnalysisDialog(
    runner: Runner,
    scoutingUnlocked: Boolean,
    onDismiss: () -> Unit
) {
    val sc = runner.scoring
    val power = sc?.powerScore ?: 0
    val winPct = ((sc?.finalProbability ?: 0f) * 100f).roundToInt()
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = NightNavyElevated,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                GlassIconTile(iconRes = R.drawable.ic_chart_bars, tint = ArenaGold, borderColor = ArenaGold.copy(alpha = 0.45f))
                Column {
                    Text("#${runner.no} ${runner.name}", color = ArenaGold, style = MaterialTheme.typography.titleMedium)
                    Text("${runner.jockeyName} • 14 Faktör Analizi", color = Color(0xFF94A3B8), style = MaterialTheme.typography.labelSmall)
                }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(104.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .border(1.dp, ArenaGold.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                ) {
                    Image(
                        painter = painterResource(horseCoatDrawable(runner.coat)),
                        contentDescription = "${runner.name} (${runner.coat.labelTr})",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    listOf(Color.Transparent, Color(0xCC060C1A))
                                )
                            )
                    )
                    Row(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SilkBadge(silk = runner.silk, horseNo = runner.no, size = 28.dp)
                        GlassPill(text = "${runner.coat.labelTr} • ${runner.ageText.ifBlank { "Safkan" }}", color = ArenaGold)
                    }
                }
                FintechSymmetricRow(
                    items = listOf(
                        FintechMetricItem(
                            label = "FAVORİ",
                            value = "${sc?.favoriteRank ?: "-"}. Sıra",
                            accentColor = ArenaGold,
                            subLabel = sc?.riskTier?.labelTr
                        ),
                        FintechMetricItem(
                            label = "GÜÇ PUANI",
                            value = "$power / 100",
                            accentColor = EmeraldOk,
                            progressFraction = power / 100f
                        ),
                        FintechMetricItem(
                            label = "OLASILIK",
                            value = "%$winPct",
                            accentColor = NeonCyan,
                            progressFraction = winPct / 100f
                        )
                    )
                )
                sc?.let {
                    ScoringFactorBreakdownGrid(contributions = it.featureContributions)
                    Text(
                        text = "Model Güveni: ${it.confidence.labelTr} • Son 6: ${runner.last6Text.ifBlank { "-" }} • KGS: ${runner.kgsDays ?: "-"} gün",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFFCBD5E1)
                    )
                    Text("Güçlü Yönler: ${it.topStrengthsTr.joinToString(", ")}", color = EmeraldOk, style = MaterialTheme.typography.bodySmall)
                    Text("Risk Faktörü: ${it.mainRiskTr}", color = AmberWarn, style = MaterialTheme.typography.bodySmall)
                    Text("AI Koç Stratejisi: ${it.coachAdviceTr}", color = Color.White, style = MaterialTheme.typography.bodySmall)
                    if (scoutingUnlocked) {
                        val modelPct = (it.modelProbability * 100f).roundToInt()
                        val mktPct = it.marketProbability?.let { m -> (m * 100f).roundToInt() }
                        Text(
                            text = "Scouting Raporu: Saf Model %$modelPct" + (if (mktPct != null) " • Piyasa Sinyali %$mktPct" else " • Piyasa verisi yok"),
                            color = NeonCyan,
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("KAPAT", color = ArenaGold, fontWeight = FontWeight.Bold)
            }
        }
    )
}

@DrawableRes
private fun horseCoatDrawable(coat: HorseCoat): Int = when (coat) {
    HorseCoat.DORU, HorseCoat.KULA -> R.drawable.img_horse_doru
    HorseCoat.KIR, HorseCoat.BOZ -> R.drawable.img_horse_kir
    HorseCoat.AL -> R.drawable.img_horse_al
    HorseCoat.YAGIZ -> R.drawable.img_horse_yagiz
}
