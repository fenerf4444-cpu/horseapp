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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.shape.RoundedCornerShape
import com.example.R
import com.example.domain.Race
import com.example.domain.SurfaceType
import com.example.ui.components.ClayButton
import com.example.ui.components.ClayCard
import com.example.ui.components.FintechMetricItem
import com.example.ui.components.FintechSymmetricRow
import com.example.ui.components.GlassIconTile
import com.example.ui.components.GlassPill
import com.example.ui.components.ProvenanceBanner
import com.example.ui.theme.ArenaGold
import com.example.ui.theme.ClayCobalt
import com.example.ui.theme.ClayLavender
import com.example.ui.theme.ClaySunnyGold
import com.example.ui.theme.ClaySurfaceBottom
import com.example.ui.theme.ClaySurfaceTop
import com.example.ui.theme.CrimsonDanger
import com.example.ui.theme.EmeraldOk
import com.example.ui.theme.NeonCyan
import com.example.viewmodel.DerbiUiState

@Composable
fun RaceListScreen(
    state: DerbiUiState,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    onSelectRace: (Race) -> Unit
) {
    val hip = state.selectedHippodrome
    val license = state.careerProfile.license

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
                IconButton(onClick = onBack, modifier = Modifier.testTag("race_list_back")) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Geri", tint = Color.White)
                }
                Spacer(Modifier.width(6.dp))
                GlassIconTile(
                    iconRes = R.drawable.ic_finish_flags,
                    tint = ArenaGold,
                    size = 34.dp,
                    iconSize = 18.dp
                )
                Spacer(Modifier.width(10.dp))
                Column {
                    Text(hip?.name ?: "Koşular", style = MaterialTheme.typography.headlineMedium, color = ArenaGold)
                    Text("Lisans: ${license.titleTr} (Sv.${license.level})", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            if (state.isLoadingRaces) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator(color = ArenaGold)
                        Spacer(Modifier.height(10.dp))
                        Text("Koşular ve safkan verileri yükleniyor...", style = MaterialTheme.typography.bodyMedium)
                    }
                }
            } else if (state.racesErrorTr != null) {
                Box(Modifier.fillMaxSize().padding(16.dp), contentAlignment = Alignment.Center) {
                    ClayCard(rimColor = CrimsonDanger.copy(alpha = 0.65f)) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text(state.racesErrorTr, style = MaterialTheme.typography.bodyMedium, color = Color.White)
                            ClayButton(text = "TEKRAR DENE", onClick = onRetry, modifier = Modifier.fillMaxWidth())
                        }
                    }
                }
            } else if (hip != null) {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item { ProvenanceBanner(hip.provenance) }

                    items(hip.races.size) { idx ->
                        val race = hip.races[idx]
                        val activeCount = race.activeRunners.size
                        val scratchedCount = race.runners.size - activeCount
                        val topFav = race.activeRunners.minByOrNull { it.scoring?.favoriteRank ?: Int.MAX_VALUE }
                        val surfaceRim = when (race.surface) {
                            SurfaceType.CIM -> EmeraldOk.copy(alpha = 0.45f)
                            SurfaceType.KUM -> ClaySunnyGold.copy(alpha = 0.45f)
                            SurfaceType.SENTETIK -> ClayLavender.copy(alpha = 0.48f)
                            SurfaceType.UNKNOWN -> ClayCobalt.copy(alpha = 0.42f)
                        }

                        ClayCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("race_card_${race.raceNo}"),
                            shape = RoundedCornerShape(24.dp),
                            topColor = ClaySurfaceTop.copy(alpha = 0.92f),
                            bottomColor = ClaySurfaceBottom.copy(alpha = 0.95f),
                            rimColor = surfaceRim,
                            shadowElevation = 11.dp,
                            onClick = { onSelectRace(race) }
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
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        GlassIconTile(
                                            iconRes = R.drawable.ic_finish_flags,
                                            tint = ArenaGold,
                                            containerColor = ArenaGold.copy(alpha = 0.14f),
                                            borderColor = ArenaGold.copy(alpha = 0.42f),
                                            size = 36.dp,
                                            iconSize = 18.dp
                                        )
                                        Column {
                                            Text(
                                                text = "${race.raceNo}. KOŞU • ${race.timeText}",
                                                style = MaterialTheme.typography.titleLarge,
                                                fontWeight = FontWeight.Black,
                                                color = ClaySunnyGold
                                            )
                                            Text(
                                                text = "${race.groupText} • ${race.breed.labelTr}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = Color.White
                                            )
                                        }
                                    }
                                    GlassPill(
                                        text = "${race.distanceMeters}m",
                                        color = NeonCyan
                                    )
                                }
                                if (race.conditionText.isNotBlank()) {
                                    Text(
                                        text = race.conditionText,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                FintechSymmetricRow(
                                    items = listOf(
                                        FintechMetricItem(
                                            label = "MESAFE / PİST",
                                            value = "${race.distanceMeters} m",
                                            accentColor = NeonCyan,
                                            iconRes = R.drawable.ic_lane_track,
                                            subLabel = "${race.surface.labelTr} • ${race.trackCondition.labelTr}"
                                        ),
                                        FintechMetricItem(
                                            label = "AKTİF SAFKAN",
                                            value = "$activeCount At",
                                            accentColor = EmeraldOk,
                                            iconRes = R.drawable.ic_horse_emblem,
                                            subLabel = if (scratchedCount > 0) "$scratchedCount Koşmaz" else "Tümü Açık"
                                        ),
                                        FintechMetricItem(
                                            label = "1. FAVORİ",
                                            value = topFav?.let { "#${it.no} ${it.name.take(9)}" } ?: "Açık",
                                            accentColor = ArenaGold,
                                            iconRes = R.drawable.ic_favori_crown,
                                            subLabel = topFav?.scoring?.let { "Bülten: ${it.favoriteRank}. Sıra • %${(it.finalProbability * 100).toInt()}" } ?: "Seçime Hazır"
                                        )
                                    ),
                                    cellPaddingVertical = 7.dp
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
