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
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CompareArrows
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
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
import com.example.domain.TrackCondition
import com.example.player.MountEligibility
import com.example.simulation.JockeyControlMode
import com.example.ui.components.ClayButton
import com.example.ui.components.ClayCard
import com.example.ui.components.FintechBorderColor
import com.example.ui.components.FintechMetricItem
import com.example.ui.components.FintechSymmetricRow
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassIconTile
import com.example.ui.components.GlassPill
import com.example.ui.components.ScoringFactorBreakdownGrid
import com.example.ui.components.SilkBadge
import com.example.ui.components.WeatherConditionCard
import com.example.ui.components.toWeatherDisplayLabel
import com.example.ui.theme.AmberWarn
import com.example.ui.theme.ArenaGold
import com.example.ui.theme.ClayCobalt
import com.example.ui.theme.ClaySunnyGold
import com.example.ui.theme.ClaySunnyOrange
import com.example.ui.theme.ClaySurfaceBottom
import com.example.ui.theme.ClaySurfaceTop
import com.example.ui.theme.CrimsonDanger
import com.example.ui.theme.EmeraldOk
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NightNavy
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
    onUpdateCustomCoatHex: (String) -> Unit = {},
    onUpdateCustomSilkHex: (String) -> Unit = {},
    onStartRace: () -> Unit
) {
    val race = state.selectedRace ?: return
    val mountState = state.mountSelection ?: return
    var detailRunner by remember { mutableStateOf<Runner?>(null) }
    var showFullField by remember { mutableStateOf(true) }
    var showRecommended by remember { mutableStateOf(true) }
    var sortByFavorite by remember { mutableStateOf(false) }
    var styleFilter by remember { mutableStateOf<com.example.domain.RaceStyle?>(null) }
    var colorPickerTarget by remember { mutableStateOf<String?>(null) } // "coat" | "silk" | null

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
                        text = "${race.distanceMeters}m ${race.surface.labelTr} (${race.trackCondition.toWeatherDisplayLabel()}) • ${race.groupText} • ${race.breed.labelTr}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                GlassPill(text = "TÜM ATLAR AÇIK", color = EmeraldOk)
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
                        ClayCard(
                            modifier = Modifier
                                .weight(1f)
                                .testTag("reroll_button"),
                            shape = RoundedCornerShape(20.dp),
                            rimColor = ClayCobalt.copy(alpha = 0.58f),
                            shadowElevation = 9.dp,
                            onClick = onReroll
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
                                    fontWeight = FontWeight.ExtraBold,
                                    color = NeonCyan
                                )
                            }
                        }
                        ClayCard(
                            modifier = Modifier
                                .weight(1f)
                                .testTag("random_mount_button"),
                            shape = RoundedCornerShape(20.dp),
                            rimColor = ClaySunnyGold.copy(alpha = 0.62f),
                            shadowElevation = 9.dp,
                            onClick = onPickRandom
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.Casino, contentDescription = "Rastgele At", tint = ClaySunnyGold, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = "RASTGELE AT (+%15)",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = ClaySunnyGold
                                )
                            }
                        }
                    }
                }

                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showRecommended = !showRecommended },
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (mountState.usedRandomMount) "Rastgele Seçilen Binek" else "Öne Çıkan 3 Aday",
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (showRecommended) "Gizle ▲" else "Göster ▼",
                            style = MaterialTheme.typography.labelSmall,
                            color = NeonCyan
                        )
                    }
                }

                // 3 Candidates (or selected random mount)
                if (showRecommended) {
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
                                    ClayCard(
                                        modifier = Modifier.width(214.dp),
                                        shape = RoundedCornerShape(18.dp),
                                        rimColor = ClayCobalt.copy(alpha = 0.52f),
                                        shadowElevation = 7.dp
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
                                                    FintechMetricItem("BÜLTEN", cFav?.let { "$it. Sıra" } ?: "-", if (cFav == 1) ArenaGold else Color.White),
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
                    ClayCard(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(22.dp),
                        rimColor = ClaySunnyGold.copy(alpha = 0.35f)
                    ) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Jokey Kontrol Modu", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Black, color = Color.White)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                JockeyControlMode.entries.forEach { mode ->
                                    val active = state.controlMode == mode
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("mode_${mode.name}")
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(
                                                if (active) Brush.verticalGradient(listOf(ClaySunnyGold, ClaySunnyOrange))
                                                else Brush.verticalGradient(listOf(Color(0x66233A70), Color(0x88101D3D)))
                                            )
                                            .border(
                                                1.dp,
                                                if (active) Color.White.copy(alpha = 0.65f) else Color.White.copy(alpha = 0.14f),
                                                RoundedCornerShape(14.dp)
                                            )
                                            .clickable { onSelectControlMode(mode) }
                                            .padding(vertical = 12.dp, horizontal = 6.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = mode.labelTr,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Black,
                                            color = if (active) NightNavy else Color.White
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Live 3D Coat & Jockey Silk Color Customizer (shader-masked on GLB mesh)
                item {
                    CoatAndSilkStudioCard(
                        customCoatHex = state.settings.customCoatHex,
                        customSilkHex = state.settings.customSilkHex,
                        onSelectCoatHex = onUpdateCustomCoatHex,
                        onSelectSilkHex = onUpdateCustomSilkHex,
                        onOpenCustomPicker = { target -> colorPickerTarget = target }
                    )
                }

                // Read-only Daily TJK Bulletin Weather & Track Surface Card
                item {
                    WeatherConditionCard(
                        surfaceType = race.surface,
                        activeCondition = race.trackCondition
                    )
                }

                // Full Race Field Row-by-Row with Sort & Style Filter Bar
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        ClayCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("toggle_full_field"),
                            shape = RoundedCornerShape(20.dp),
                            rimColor = ClaySunnyGold.copy(alpha = 0.42f),
                            shadowElevation = 8.dp,
                            onClick = { showFullField = !showFullField }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 11.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = "TÜM KOŞU KADROSU (${race.activeRunners.size} Açık Safkan)",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = ArenaGold,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "İstediğin herhangi bir ata dokunarak hemen binebilirsin",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color(0xFF94A3B8)
                                    )
                                }
                                Text(if (showFullField) "▲" else "▼", color = ArenaGold)
                            }
                        }

                        if (showFullField) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                FilterChipPill(
                                    text = if (sortByFavorite) "Sıra: Favori ↓" else "Sıra: Start No",
                                    selected = sortByFavorite,
                                    accent = NeonCyan,
                                    onClick = { sortByFavorite = !sortByFavorite }
                                )
                                FilterChipPill(
                                    text = "Tümü",
                                    selected = styleFilter == null,
                                    accent = ArenaGold,
                                    onClick = { styleFilter = null }
                                )
                                com.example.domain.RaceStyle.entries.forEach { st ->
                                    FilterChipPill(
                                        text = st.labelTr,
                                        selected = styleFilter == st,
                                        accent = EmeraldOk,
                                        onClick = { styleFilter = if (styleFilter == st) null else st }
                                    )
                                }
                            }
                        }
                    }
                }

                if (showFullField) {
                    val eligById = mountState.allField.associateBy { it.runner.compoundId }
                    val filteredRunners = race.runners
                        .filter { r ->
                            styleFilter == null || (!r.isScratched && r.style == styleFilter)
                        }
                        .let { list ->
                            if (sortByFavorite) {
                                list.sortedWith(
                                    compareBy<Runner> { it.isScratched }
                                        .thenBy { it.scoring?.favoriteRank ?: Int.MAX_VALUE }
                                        .thenBy { it.no }
                                )
                            } else list
                        }
                    items(filteredRunners.size) { idx ->
                        val r = filteredRunners[idx]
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
                ClayButton(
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

    colorPickerTarget?.let { target ->
        val isCoat = target == "coat"
        val initialHex = if (isCoat) {
            state.settings.customCoatHex.ifBlank { "#8a4b1f" }
        } else {
            state.settings.customSilkHex.ifBlank { "#1f7a5a" }
        }
        RgbColorPickerDialog(
            title = if (isCoat) "Özel Tüy Rengi" else "Özel Forma Rengi",
            initialHex = initialHex,
            onConfirm = { pickedHex ->
                if (isCoat) onUpdateCustomCoatHex(pickedHex) else onUpdateCustomSilkHex(pickedHex)
                colorPickerTarget = null
            },
            onDismiss = { colorPickerTarget = null }
        )
    }
}

private data class ColorSwatchPreset(val label: String, val hex: String)

private val HORSE_COAT_PRESETS = listOf(
    ColorSwatchPreset("Doru", "#8a4b1f"),
    ColorSwatchPreset("Kula", "#b8864b"),
    ColorSwatchPreset("Yağız", "#1c1a19"),
    ColorSwatchPreset("Al", "#b5532a"),
    ColorSwatchPreset("Boz", "#9a9a9a"),
    ColorSwatchPreset("Kır", "#e8e4dc")
)

private val JOCKEY_SILK_PRESETS = listOf(
    ColorSwatchPreset("Yeşil", "#1f7a5a"),
    ColorSwatchPreset("Kırmızı", "#c8321e"),
    ColorSwatchPreset("Mavi", "#1f4fa0"),
    ColorSwatchPreset("Sarı", "#e0b020"),
    ColorSwatchPreset("Mor", "#6b2fa0"),
    ColorSwatchPreset("Turuncu", "#e8652a")
)

@Composable
private fun CoatAndSilkStudioCard(
    customCoatHex: String,
    customSilkHex: String,
    onSelectCoatHex: (String) -> Unit,
    onSelectSilkHex: (String) -> Unit,
    onOpenCustomPicker: (String) -> Unit
) {
    ClayCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        rimColor = ClayCobalt.copy(alpha = 0.45f)
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Default.Palette, contentDescription = "Renk Stüdyosu", tint = ArenaGold, modifier = Modifier.size(18.dp))
                    Text("Tüy & Forma Renk Stüdyosu", style = MaterialTheme.typography.titleMedium, color = Color.White)
                }
                if (customCoatHex.isNotBlank() || customSilkHex.isNotBlank()) {
                    Text(
                        text = "Sıfırla",
                        style = MaterialTheme.typography.labelSmall,
                        color = NeonCyan,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable {
                                onSelectCoatHex("")
                                onSelectSilkHex("")
                            }
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            // Coat Swatches
            Text("At Tüy Rengi", style = MaterialTheme.typography.labelSmall, color = Color(0xFFCBD5E1))
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                HORSE_COAT_PRESETS.forEach { preset ->
                    SwatchPill(
                        label = preset.label,
                        hex = preset.hex,
                        selected = customCoatHex.equals(preset.hex, ignoreCase = true),
                        tag = "coat_${preset.label}",
                        onClick = { onSelectCoatHex(preset.hex) }
                    )
                }
                FilterChipPill(
                    text = "Özel",
                    selected = customCoatHex.isNotBlank() && HORSE_COAT_PRESETS.none { it.hex.equals(customCoatHex, true) },
                    accent = ArenaGold,
                    onClick = { onOpenCustomPicker("coat") }
                )
            }

            // Silk Swatches
            Text("Jokey Forma (Üst Giyim)", style = MaterialTheme.typography.labelSmall, color = Color(0xFFCBD5E1))
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                JOCKEY_SILK_PRESETS.forEach { preset ->
                    SwatchPill(
                        label = preset.label,
                        hex = preset.hex,
                        selected = customSilkHex.equals(preset.hex, ignoreCase = true),
                        tag = "silk_${preset.label}",
                        onClick = { onSelectSilkHex(preset.hex) }
                    )
                }
                FilterChipPill(
                    text = "Özel",
                    selected = customSilkHex.isNotBlank() && JOCKEY_SILK_PRESETS.none { it.hex.equals(customSilkHex, true) },
                    accent = NeonCyan,
                    onClick = { onOpenCustomPicker("silk") }
                )
            }
        }
    }
}

@Composable
private fun SwatchPill(
    label: String,
    hex: String,
    selected: Boolean,
    tag: String,
    onClick: () -> Unit
) {
    val swatchColor = remember(hex) {
        runCatching { Color(android.graphics.Color.parseColor(hex)) }.getOrElse { Color(0xFF8A4B1F) }
    }
    Row(
        modifier = Modifier
            .testTag(tag)
            .clip(RoundedCornerShape(20.dp))
            .background(if (selected) ArenaGold.copy(alpha = 0.22f) else Color(0x660B1328))
            .border(1.dp, if (selected) ArenaGold else FintechBorderColor, RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(16.dp)
                .clip(CircleShape)
                .background(swatchColor)
                .border(1.dp, Color.White.copy(alpha = 0.65f), CircleShape)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (selected) ArenaGold else Color.White,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
        )
    }
}

@Composable
private fun RgbColorPickerDialog(
    title: String,
    initialHex: String,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val initArgb = remember(initialHex) {
        runCatching { android.graphics.Color.parseColor(initialHex) }.getOrElse { 0xFF8A4B1F.toInt() }
    }
    var r by remember { mutableStateOf(android.graphics.Color.red(initArgb).toFloat()) }
    var g by remember { mutableStateOf(android.graphics.Color.green(initArgb).toFloat()) }
    var b by remember { mutableStateOf(android.graphics.Color.blue(initArgb).toFloat()) }
    val previewColor = Color(r / 255f, g / 255f, b / 255f)
    val hexOut = String.format("#%02x%02x%02x", r.roundToInt().coerceIn(0, 255), g.roundToInt().coerceIn(0, 255), b.roundToInt().coerceIn(0, 255))

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = NightNavyElevated,
        title = { Text(title, color = ArenaGold, style = MaterialTheme.typography.titleMedium) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(previewColor)
                        .border(1.dp, Color.White.copy(alpha = 0.5f), RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(hexOut.uppercase(), color = Color.White, fontWeight = FontWeight.Bold)
                }
                Text("Kırmızı: ${r.roundToInt()}", color = Color(0xFFFCA5A5), style = MaterialTheme.typography.labelSmall)
                Slider(value = r, onValueChange = { r = it }, valueRange = 0f..255f, colors = SliderDefaults.colors(thumbColor = Color(0xFFEF4444), activeTrackColor = Color(0xFFEF4444)))
                Text("Yeşil: ${g.roundToInt()}", color = Color(0xFF86EFAC), style = MaterialTheme.typography.labelSmall)
                Slider(value = g, onValueChange = { g = it }, valueRange = 0f..255f, colors = SliderDefaults.colors(thumbColor = Color(0xFF22C55E), activeTrackColor = Color(0xFF22C55E)))
                Text("Mavi: ${b.roundToInt()}", color = Color(0xFF93C5FD), style = MaterialTheme.typography.labelSmall)
                Slider(value = b, onValueChange = { b = it }, valueRange = 0f..255f, colors = SliderDefaults.colors(thumbColor = Color(0xFF3B82F6), activeTrackColor = Color(0xFF3B82F6)))
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(hexOut) }) {
                Text("UYGULA", color = ArenaGold, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("İPTAL", color = Color(0xFF94A3B8))
            }
        }
    )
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

    ClayCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("field_row_${r.no}"),
        shape = RoundedCornerShape(18.dp),
        topColor = if (isSelected) ClaySurfaceTop else ClaySurfaceTop.copy(alpha = 0.78f),
        bottomColor = if (isSelected) Color(0xEE13244A) else ClaySurfaceBottom.copy(alpha = 0.88f),
        rimColor = if (isSelected) ClaySunnyGold else Color.White.copy(alpha = 0.18f),
        shadowElevation = if (isSelected) 10.dp else 5.dp,
        onClick = onSelect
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
                    if (isSelected) {
                        Icon(Icons.Default.CheckCircle, contentDescription = "Seçili", tint = ArenaGold, modifier = Modifier.size(14.dp))
                    }
                }
                val abilitiesTag = if (r.abilities.isNotEmpty()) {
                    " • " + r.abilities.joinToString(" ") { "[${it.shortCode}]" }
                } else ""
                Text(
                    text = "${r.jockeyName} • ${r.style.labelTr} • K${r.startBox} • ${r.weightKg?.roundToInt() ?: "-"}kg • Son6: ${r.last6Text.ifBlank { "-" }}$abilitiesTag",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = Color(0xFF94A3B8),
                    maxLines = 1,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                )
            }

            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                if (favRank != null) {
                    Text(
                        text = "Bülten: $favRank. Sıra",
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
                IconButton(onClick = onToggleCompare) {
                    Icon(
                        Icons.Default.CompareArrows,
                        contentDescription = "Karşılaştır",
                        tint = if (isCompared) NeonCyan else Color(0xFF64748B),
                        modifier = Modifier.size(19.dp)
                    )
                }
                IconButton(onClick = onOpenDetails) {
                    Icon(
                        Icons.Default.Info,
                        contentDescription = "Analiz",
                        tint = ArenaGold,
                        modifier = Modifier.size(19.dp)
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

    ClayCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("runner_card_${r.no}"),
        shape = RoundedCornerShape(22.dp),
        topColor = if (isSelected) ClaySurfaceTop else ClaySurfaceTop.copy(alpha = 0.88f),
        bottomColor = if (isSelected) Color(0xF0152852) else ClaySurfaceBottom.copy(alpha = 0.94f),
        rimColor = if (isSelected) ClaySunnyGold else Color.White.copy(alpha = 0.24f),
        shadowElevation = if (isSelected) 13.dp else 8.dp,
        onClick = onSelect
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
                        if (isSelected) {
                            Icon(Icons.Default.CheckCircle, contentDescription = "Seçili", tint = ArenaGold, modifier = Modifier.size(16.dp))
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
                            text = "Bülten: $favRank. Sıra",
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
                        label = "BÜLTEN SIRASI",
                        value = favRank?.let { "Bülten: $it. Sıra" } ?: "-",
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
                    r.abilities.forEach { ability ->
                        GlassPill(text = "${ability.shortCode} • ${ability.labelTr}", color = ArenaGold)
                    }
                    r.ekuriGroup?.let { eg ->
                        GlassPill(text = "Eküri #$eg", color = EmeraldOk)
                    }
                    if (r.tackCodes.isNotEmpty()) {
                        GlassPill(text = r.tackCodes.joinToString(" "), color = NeonCyan)
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    IconButton(onClick = onToggleCompare) {
                        Icon(
                            Icons.Default.CompareArrows,
                            contentDescription = "Karşılaştır",
                            tint = if (isCompared) NeonCyan else Color(0xFF94A3B8),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    IconButton(onClick = onOpenDetails) {
                        Icon(
                            Icons.Default.Info,
                            contentDescription = "14 Faktör Analizi",
                            tint = ArenaGold,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FilterChipPill(
    text: String,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(20.dp))
            .background(if (selected) accent.copy(alpha = 0.24f) else Color(0x770B1328))
            .border(
                1.dp,
                if (selected) accent else FintechBorderColor,
                RoundedCornerShape(20.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 7.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = if (selected) accent else Color(0xFFCBD5E1),
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
        )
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
                            label = "BÜLTEN",
                            value = sc?.favoriteRank?.let { "Bülten: $it. Sıra" } ?: "-",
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
                if (runner.abilities.isNotEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0x55101D38))
                            .border(1.dp, ArenaGold.copy(alpha = 0.30f), RoundedCornerShape(10.dp))
                            .padding(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "TJK Yetenek Kartları • ${runner.style.labelTr}",
                            style = MaterialTheme.typography.labelMedium,
                            color = ArenaGold,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = runner.style.descriptionTr,
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFFCBD5E1)
                        )
                        runner.abilities.forEach { ab ->
                            Text(
                                text = "• [${ab.shortCode}] ${ab.labelTr}: ${ab.descriptionTr}",
                                style = MaterialTheme.typography.labelSmall,
                                color = NeonCyan
                            )
                        }
                    }
                }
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
