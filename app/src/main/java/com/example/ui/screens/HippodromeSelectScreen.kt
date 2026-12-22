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
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.Hippodrome
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassPill
import com.example.ui.components.ProvenanceBanner
import com.example.ui.theme.ArenaGold
import com.example.ui.theme.EmeraldOk
import com.example.ui.theme.NeonCyan
import com.example.viewmodel.DerbiUiState

@Composable
fun HippodromeSelectScreen(
    state: DerbiUiState,
    onBack: () -> Unit,
    onSelectHippodrome: (Hippodrome) -> Unit
) {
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
                IconButton(onClick = onBack, modifier = Modifier.testTag("hip_back_button")) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Geri", tint = Color.White)
                }
                Spacer(Modifier.width(6.dp))
                Column {
                    Text("Günün Hipodromları", style = MaterialTheme.typography.headlineMedium, color = ArenaGold)
                    Text("Tarih: ${state.programDateIso}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item { ProvenanceBanner(state.programProvenance) }

                if (state.hippodromes.isEmpty()) {
                    item {
                        GlassCard(modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier.padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = if (state.isLoadingProgram) "Hipodrom Programı Yükleniyor..." else "Bugün İçin Koşu Programı Bulunamadı",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = ArenaGold
                                )
                                Text(
                                    text = "Ana ekrandan tarih seçebilir veya Çevrimdışı TJK Programı ile hemen yarışa katılabilirsiniz.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                items(state.hippodromes.size) { idx ->
                    val hip = state.hippodromes[idx]
                    GlassCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("hippodrome_card_${hip.key}"),
                        onClick = { onSelectHippodrome(hip) }
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(
                                                (if (hip.isNightRace) NeonCyan else ArenaGold).copy(alpha = 0.16f)
                                            )
                                            .border(
                                                1.dp,
                                                (if (hip.isNightRace) NeonCyan else ArenaGold).copy(alpha = 0.45f),
                                                RoundedCornerShape(12.dp)
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            painter = painterResource(R.drawable.ic_horse_emblem),
                                            contentDescription = null,
                                            tint = if (hip.isNightRace) NeonCyan else ArenaGold,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                    Text(hip.name, style = MaterialTheme.typography.titleLarge, color = Color.White)
                                }
                                GlassPill(
                                    text = if (hip.isNightRace) "Gece" else "Gündüz",
                                    color = if (hip.isNightRace) NeonCyan else ArenaGold,
                                    icon = {
                                        Icon(
                                            if (hip.isNightRace) Icons.Default.NightsStay else Icons.Default.WbSunny,
                                            contentDescription = null,
                                            tint = if (hip.isNightRace) NeonCyan else ArenaGold,
                                            modifier = Modifier.height(14.dp)
                                        )
                                    }
                                )
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = "${hip.city} • İlk Koşu: ${hip.firstRaceTime}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (hip.raceCount > 0) {
                                    GlassPill(text = "${hip.raceCount} Koşu", color = EmeraldOk)
                                }
                                hip.surfacesSummary.forEach { surf ->
                                    GlassPill(text = surf.labelTr, color = Color(0xFFCBD5E1))
                                }
                            }
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = hip.profile.notesTr,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
                            )
                        }
                    }
                }
            }
        }
    }
}
