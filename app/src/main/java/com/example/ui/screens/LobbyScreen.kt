package com.example.ui.screens

import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Whatshot
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.DataSourceStatus
import com.example.domain.Hippodrome
import com.example.domain.LightingMode
import com.example.domain.SurfaceType
import com.example.domain.TrackCondition
import com.example.ui.components.AudioHudControl
import com.example.ui.components.FintechBorderColor
import com.example.ui.components.FintechMetricItem
import com.example.ui.components.FintechSymmetricRow
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassIconTile
import com.example.ui.components.GlassPill
import com.example.ui.components.GlassPrimaryButton
import com.example.ui.components.ProvenanceBanner
import com.example.ui.theme.ArenaGold
import com.example.ui.theme.CrimsonDanger
import com.example.ui.theme.EmeraldOk
import com.example.ui.theme.NeonCyan
import com.example.viewmodel.DerbiUiState

@Composable
fun LobbyScreen(
    state: DerbiUiState,
    isMuted: Boolean,
    onToggleMute: () -> Unit,
    onVolumeChange: (Float) -> Unit,
    onSetLobbyPreview: (SurfaceType, TrackCondition, LightingMode) -> Unit,
    onShiftDate: (Int) -> Unit,
    onRefreshProgram: () -> Unit,
    onActivateDemo: () -> Unit,
    onEnterRacing: () -> Unit,
    onOpenCareer: () -> Unit,
    onOpenSettings: () -> Unit,
    onSelectHippodromeDirect: (Hippodrome) -> Unit
) {
    val profile = state.careerProfile
    val license = profile.license
    val nextLic = profile.nextLicense
    val xpProgress = if (nextLic != null && nextLic.requiredXp > license.requiredXp) {
        ((profile.xp - license.requiredXp).toFloat() / (nextLic.requiredXp - license.requiredXp)).coerceIn(0f, 1f)
    } else 1f
    val pendingQuests = profile.dailyQuests.count { it.progress >= it.target && !it.claimed }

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
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1) Clean App Bar: Brand Emblem + Clear Title + Sound & Settings
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        GlassIconTile(
                            iconRes = R.drawable.ic_horse_emblem,
                            contentDescription = "TJK Derbi Arena Amblemi",
                            tint = ArenaGold,
                            containerColor = ArenaGold.copy(alpha = 0.16f),
                            borderColor = ArenaGold.copy(alpha = 0.50f),
                            size = 44.dp,
                            iconSize = 24.dp
                        )
                        Column {
                            Text(
                                text = "TJK DERBİ ARENA",
                                style = MaterialTheme.typography.headlineSmall,
                                color = ArenaGold,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1
                            )
                            Text(
                                text = "3B Gerçekçi At Yarışı Simülasyonu",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFFCBD5E1),
                                maxLines = 1
                            )
                        }
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AudioHudControl(
                            isMuted = isMuted,
                            masterVolume = state.settings.masterVolume,
                            onToggleMute = onToggleMute,
                            onVolumeChange = onVolumeChange
                        )
                        GlassCard(
                            shape = RoundedCornerShape(12.dp),
                            onClick = onOpenSettings,
                            borderAccent = FintechBorderColor,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("settings_button")
                        ) {
                            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                Icon(Icons.Default.Settings, contentDescription = "Ayarlar", tint = Color(0xFFE2E8F0))
                            }
                        }
                    }
                }
            }

            // 2) Hero Derby Banner + Jockey Summary + Primary Play CTA
            item {
                GlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("profile_card"),
                    shape = RoundedCornerShape(20.dp),
                    tintColor = Color(0xBD060D1E),
                    borderAccent = ArenaGold.copy(alpha = 0.50f)
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(164.dp)
                        ) {
                            Image(
                                painter = painterResource(R.drawable.img_lobby_hero_derby),
                                contentDescription = "Gece Derbi Koşusu",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.verticalGradient(
                                            colors = listOf(
                                                Color(0x22040814),
                                                Color(0x66040814),
                                                Color(0xEE060D1E)
                                            )
                                        )
                                    )
                            )

                            // Top-right streak or live status pill
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                GlassPill(
                                    text = "${license.titleTr} • Sv.${license.level}",
                                    color = ArenaGold
                                )
                                if (profile.currentStreak > 0) {
                                    GlassPill(
                                        text = "${profile.currentStreak} Galibiyet Serisi",
                                        color = EmeraldOk,
                                        icon = {
                                            Icon(Icons.Default.Whatshot, contentDescription = null, tint = EmeraldOk, modifier = Modifier.size(13.dp))
                                        }
                                    )
                                }
                            }

                            // Bottom-left Jockey Profile Strip over Hero Scrim
                            Row(
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(modifier = Modifier.size(44.dp), contentAlignment = Alignment.Center) {
                                    Canvas(modifier = Modifier.fillMaxSize()) {
                                        drawArc(
                                            color = Color.White.copy(alpha = 0.16f),
                                            startAngle = -90f,
                                            sweepAngle = 360f,
                                            useCenter = false,
                                            style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round)
                                        )
                                        drawArc(
                                            color = ArenaGold,
                                            startAngle = -90f,
                                            sweepAngle = 360f * xpProgress,
                                            useCenter = false,
                                            style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round)
                                        )
                                    }
                                    Text(
                                        text = "Sv${license.level}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = ArenaGold,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = state.settings.jockeyNickname,
                                        style = MaterialTheme.typography.titleLarge,
                                        color = Color.White,
                                        fontWeight = FontWeight.ExtraBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${profile.totalWins} Galibiyet / ${profile.totalRaces} Koşu • ${profile.pts} Puan",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color(0xFFCBD5E1),
                                        maxLines = 1
                                    )
                                }
                            }
                        }

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            GlassPrimaryButton(
                                text = if (state.hippodromes.isNotEmpty()) {
                                    "YARIŞA GİR (${state.hippodromes.size} Hipodrom Hazır)"
                                } else {
                                    "PROGRAMI İNCELE"
                                },
                                onClick = onEnterRacing,
                                enabled = state.hippodromes.isNotEmpty(),
                                modifier = Modifier.fillMaxWidth(),
                                testTag = "enter_race_button"
                            )

                            // Clean 2-Button Quick Menu Row: Kariyer & Görevler | Ayarlar
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                GlassCard(
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("career_button"),
                                    shape = RoundedCornerShape(14.dp),
                                    tintColor = Color(0x880B1428),
                                    borderAccent = if (pendingQuests > 0) ArenaGold.copy(alpha = 0.65f) else FintechBorderColor,
                                    onClick = onOpenCareer
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 11.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            Icons.Default.EmojiEvents,
                                            contentDescription = "Kariyer",
                                            tint = ArenaGold,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text("Kariyer & Ödüller", style = MaterialTheme.typography.labelLarge, color = Color.White, fontWeight = FontWeight.Bold)
                                            Text(
                                                text = if (pendingQuests > 0) "$pendingQuests ödül hazır!" else "${profile.pts} PTS • Rozetler",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (pendingQuests > 0) ArenaGold else Color(0xFF94A3B8)
                                            )
                                        }
                                    }
                                }

                                GlassCard(
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(14.dp),
                                    tintColor = Color(0x880B1428),
                                    borderAccent = FintechBorderColor,
                                    onClick = onOpenSettings
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 11.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            Icons.Default.Settings,
                                            contentDescription = "Ayarlar",
                                            tint = NeonCyan,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text("Ses & Kontroller", style = MaterialTheme.typography.labelLarge, color = Color.White, fontWeight = FontWeight.Bold)
                                            Text(
                                                text = "Spiker, Kalite & Sesler",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = Color(0xFF94A3B8)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 3) Clean Race Program Header + Date Picker
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "GÜNÜN YARIŞ PROGRAMI",
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White,
                            fontWeight = FontWeight.ExtraBold
                        )
                        if (state.programProvenance.source != DataSourceStatus.DEMO && state.hippodromes.isNotEmpty()) {
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .border(1.dp, NeonCyan.copy(alpha = 0.40f), RoundedCornerShape(10.dp))
                                    .clickable(onClick = onActivateDemo)
                                    .padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.Science, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(14.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Demo Program", style = MaterialTheme.typography.labelSmall, color = NeonCyan)
                            }
                        }
                    }

                    GlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        borderAccent = FintechBorderColor
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            IconButton(
                                onClick = { onShiftDate(-1) },
                                modifier = Modifier.testTag("date_prev_button")
                            ) {
                                Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Önceki gün", tint = Color.White)
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = state.programDateIso,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = ArenaGold,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Türkiye Saati Programı",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFF94A3B8)
                                )
                            }
                            Row {
                                IconButton(
                                    onClick = { onShiftDate(1) },
                                    modifier = Modifier.testTag("date_next_button")
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Sonraki gün", tint = Color.White)
                                }
                                IconButton(
                                    onClick = onRefreshProgram,
                                    modifier = Modifier.testTag("refresh_program_button")
                                ) {
                                    Icon(Icons.Default.Refresh, contentDescription = "Programı yenile", tint = NeonCyan)
                                }
                            }
                        }
                    }

                    ProvenanceBanner(provenance = state.programProvenance)
                }
            }

            // 4) Hippodrome Cards (clean, scannable rows)
            if (state.isLoadingProgram) {
                item {
                    GlassCard(modifier = Modifier.fillMaxWidth(), borderAccent = FintechBorderColor) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            CircularProgressIndicator(color = ArenaGold, modifier = Modifier.size(22.dp), strokeWidth = 2.5.dp)
                            Spacer(Modifier.width(12.dp))
                            Text("Yarış programı yükleniyor...", style = MaterialTheme.typography.bodyMedium, color = Color.White)
                        }
                    }
                }
            } else if (state.programErrorTr != null || state.hippodromes.isEmpty()) {
                item {
                    GlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        borderAccent = CrimsonDanger.copy(alpha = 0.55f)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = state.programErrorTr ?: "Seçilen tarih için yarış programı bulunamadı.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                GlassPrimaryButton(
                                    text = "TEKRAR DENE",
                                    onClick = onRefreshProgram,
                                    accentGold = false,
                                    modifier = Modifier.weight(1f),
                                    testTag = "retry_program_button"
                                )
                                GlassPrimaryButton(
                                    text = "DEMO AÇ",
                                    onClick = onActivateDemo,
                                    accentGold = true,
                                    modifier = Modifier.weight(1f),
                                    testTag = "activate_demo_button"
                                )
                            }
                        }
                    }
                }
            } else {
                items(state.hippodromes.size) { idx ->
                    val hip = state.hippodromes[idx]
                    val accent = if (hip.isNightRace) NeonCyan else ArenaGold
                    GlassCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("lobby_hippodrome_${hip.key}"),
                        shape = RoundedCornerShape(16.dp),
                        borderAccent = accent.copy(alpha = 0.35f),
                        onClick = { onSelectHippodromeDirect(hip) }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            GlassIconTile(
                                iconRes = R.drawable.ic_finish_flags,
                                tint = accent,
                                containerColor = accent.copy(alpha = 0.14f),
                                borderColor = accent.copy(alpha = 0.42f),
                                size = 42.dp,
                                iconSize = 20.dp
                            )
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(hip.name, style = MaterialTheme.typography.titleMedium, color = Color.White, fontWeight = FontWeight.Bold)
                                Text(
                                    text = "${hip.city} • İlk Koşu: ${hip.firstRaceTime.ifBlank { "--:--" }} • ${if (hip.raceCount > 0) "${hip.raceCount} Koşu" else "Aktif"}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFF94A3B8)
                                )
                            }
                            GlassPill(
                                text = if (hip.isNightRace) "Gece" else "Gündüz",
                                color = accent
                            )
                            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Seç", tint = accent)
                        }
                    }
                }
            }

            // 5) Compact Last Race Summary (when available)
            profile.lastRaceSummary?.let { last ->
                item {
                    GlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        borderAccent = FintechBorderColor
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text("SON KOŞU ÖZETİ • ${last.raceName}", style = MaterialTheme.typography.labelLarge, color = ArenaGold, fontWeight = FontWeight.Bold)
                            FintechSymmetricRow(
                                items = listOf(
                                    FintechMetricItem("SAFKAN", last.horseName, ArenaGold),
                                    FintechMetricItem("DERECE", "${last.finishPos}/${last.fieldSize}", if (last.finishPos == 1) EmeraldOk else Color.White),
                                    FintechMetricItem("TEMPO", "%${last.tempoScore}", NeonCyan),
                                    FintechMetricItem("KAZANIM", "+${last.earnedXp} XP", ArenaGold)
                                ),
                                cellPaddingVertical = 6.dp
                            )
                        }
                    }
                }
            }

            // 6) Compact 3D Background Atmosphere Selector tucked unobtrusively at bottom
            item {
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    tintColor = Color(0x8A071022),
                    borderAccent = FintechBorderColor
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "3B Arka Plan Pist Atmosferi",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color(0xFFCBD5E1),
                            fontWeight = FontWeight.SemiBold
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            val presets = listOf(
                                Triple("Gece Çim", SurfaceType.CIM, TrackCondition.IYI) to LightingMode.NIGHT,
                                Triple("Gündüz Çim", SurfaceType.CIM, TrackCondition.IYI) to LightingMode.DAY,
                                Triple("Yağmurlu Kum", SurfaceType.KUM, TrackCondition.AGIR) to LightingMode.SUNSET,
                                Triple("Gece Sentetik", SurfaceType.SENTETIK, TrackCondition.NEMLI) to LightingMode.NIGHT
                            )
                            presets.forEach { (triple, light) ->
                                val (label, surf, cond) = triple
                                val active = state.lobbyShowcaseSurface == surf &&
                                    state.lobbyShowcaseCond == cond &&
                                    state.lobbyShowcaseLighting == light
                                GlassCard(
                                    shape = RoundedCornerShape(10.dp),
                                    tintColor = if (active) ArenaGold.copy(alpha = 0.22f) else Color(0x660B1326),
                                    borderAccent = if (active) ArenaGold else FintechBorderColor,
                                    onClick = { onSetLobbyPreview(surf, cond, light) }
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (active) ArenaGold else Color(0xFFE2E8F0),
                                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item {
                Text(
                    text = "Derbi Arena, gerçek para veya bahis içermeyen bir at yarışı simülasyonu oyunudur.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
                    modifier = Modifier.padding(bottom = 10.dp)
                )
            }
        }
    }
}
