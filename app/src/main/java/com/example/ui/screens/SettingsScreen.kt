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
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.local.GameSettings
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassPill
import com.example.ui.components.GlassPrimaryButton
import com.example.ui.theme.ArenaGold
import com.example.ui.theme.CrimsonDanger
import com.example.ui.theme.EmeraldOk
import com.example.ui.theme.NeonCyan
import com.example.viewmodel.DerbiUiState

@Composable
fun SettingsScreen(
    state: DerbiUiState,
    ttsTurkishAvailable: Boolean,
    loadedAudioSummary: String,
    onBack: () -> Unit,
    onUpdateSettings: ((GameSettings) -> GameSettings) -> Unit,
    onRunPhysicsTests: () -> Unit
) {
    val s = state.settings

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
                IconButton(onClick = onBack, modifier = Modifier.testTag("settings_back_button")) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Geri", tint = Color.White)
                }
                Spacer(Modifier.width(6.dp))
                Text("Ayarlar & Hakkında", style = MaterialTheme.typography.headlineMedium, color = ArenaGold)
            }

            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Jockey Profile Nickname
                item {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Jokey Rumuzu (Lokal)", style = MaterialTheme.typography.titleMedium, color = ArenaGold)
                            OutlinedTextField(
                                value = s.jockeyNickname,
                                onValueChange = { v -> onUpdateSettings { it.copy(jockeyNickname = v.take(24)) } },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                                label = { Text("Jokey Adı") }
                            )
                        }
                    }
                }

                // Audio Controls
                item {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Ses & Türkçe Spiker (Hibrit Motor)", style = MaterialTheme.typography.titleMedium, color = NeonCyan)
                            Text(
                                text = "Durum: $loadedAudioSummary. `assets/audio/` altına gallop_loop.mp3, whip_crack.mp3, horse_neigh.mp3, crowd_cheer.mp3, race_bell.mp3, hoof_collision.mp3 dosyaları eklendiğinde otomatik yüklenir; eksik sesler gerçek zamanlı PCM ile sentezlenir.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text("Ana Ses: ${(s.masterVolume * 100).toInt()}%", style = MaterialTheme.typography.bodyMedium)
                            Slider(
                                value = s.masterVolume,
                                onValueChange = { v -> onUpdateSettings { it.copy(masterVolume = v) } },
                                colors = SliderDefaults.colors(thumbColor = ArenaGold, activeTrackColor = ArenaGold)
                            )
                            Text("Efekt Sesi: ${(s.effectsVolume * 100).toInt()}%", style = MaterialTheme.typography.bodyMedium)
                            Slider(
                                value = s.effectsVolume,
                                onValueChange = { v -> onUpdateSettings { it.copy(effectsVolume = v) } },
                                colors = SliderDefaults.colors(thumbColor = NeonCyan, activeTrackColor = NeonCyan)
                            )
                            SettingSwitchRow(
                                title = "Türkçe Canlı Spiker (TTS)",
                                subtitle = if (ttsTurkishAvailable) "tr-TR ses motoru hazır" else "tr-TR ses paketi yok — altyazı aktif",
                                checked = s.announcerEnabled,
                                onChecked = { c -> onUpdateSettings { it.copy(announcerEnabled = c) } }
                            )
                            SettingSwitchRow(
                                title = "Dokunsal Titreşim (Haptics)",
                                subtitle = "Tempo, kamçı ve finiş geri bildirimi",
                                checked = s.hapticsEnabled,
                                onChecked = { c -> onUpdateSettings { it.copy(hapticsEnabled = c) } }
                            )
                        }
                    }
                }

                // Accessibility & Performance
                item {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Oynanış, Erişilebilirlik & 3D Kalite", style = MaterialTheme.typography.titleMedium, color = ArenaGold)
                            SettingSwitchRow(
                                title = "Basitleştirilmiş Kontrol Modu",
                                subtitle = "Daha geniş yeşil tempo bandı ve esnek kamçı penceresi",
                                checked = s.simplifiedControls,
                                onChecked = { c -> onUpdateSettings { it.copy(simplifiedControls = c) } }
                            )
                            SettingSwitchRow(
                                title = "Hareketi Azalt",
                                subtitle = "FOV sıçraması ve hız çizgilerini kapatır",
                                checked = s.reducedMotion,
                                onChecked = { c -> onUpdateSettings { it.copy(reducedMotion = c) } }
                            )
                            SettingSwitchRow(
                                title = "Büyük Yazı Tipi",
                                subtitle = "Okunabilirlik için %14 daha büyük metin ölçeği",
                                checked = s.largeTextMode,
                                onChecked = { c -> onUpdateSettings { it.copy(largeTextMode = c) } }
                            )
                            SettingSwitchRow(
                                title = "Düşük Donanım 3D Modu",
                                subtitle = "Partikül ve ekstra sahne detaylarını azaltarak FPS korur",
                                checked = s.lowQuality3D,
                                onChecked = { c -> onUpdateSettings { it.copy(lowQuality3D = c) } }
                            )
                            SettingSwitchRow(
                                title = "Yarışta Ekranı Açık Tut",
                                subtitle = "Koşu esnasında ekran kararmasını önler",
                                checked = s.keepScreenOn,
                                onChecked = { c -> onUpdateSettings { it.copy(keepScreenOn = c) } }
                            )
                        }
                    }
                }

                // Headless v4 Physics T1-T10 Verification Panel
                item {
                    GlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        borderAccent = NeonCyan.copy(alpha = 0.45f)
                    ) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("120Hz Fizik Motoru Doğrulama (T1–T10)", style = MaterialTheme.typography.titleMedium, color = NeonCyan)
                            Text(
                                text = "Determinizm, hız bandı, adım sıklığı/boyu, D' anaerobik rezerv, viraj sınırı, dış kulvar ek mesafesi ve 120Hz performans testlerini çalıştır.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            GlassPrimaryButton(
                                text = if (state.isRunningPhysicsTests) "TESTLER ÇALIŞIYOR..." else "T1–T10 TESTLERİNİ ÇALIŞTIR",
                                onClick = onRunPhysicsTests,
                                enabled = !state.isRunningPhysicsTests,
                                accentGold = false,
                                modifier = Modifier.fillMaxWidth(),
                                testTag = "run_physics_tests_button"
                            )
                            if (state.isRunningPhysicsTests) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = NeonCyan)
                                    Spacer(Modifier.width(8.dp))
                                    Text("30 koşuluk kalibrasyon simülasyonu çalışıyor...", style = MaterialTheme.typography.labelSmall)
                                }
                            }
                            state.physicsTestResults.forEach { res ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(Modifier.weight(1f).padding(end = 8.dp)) {
                                        Text("${res.id} • ${res.nameTr}", style = MaterialTheme.typography.bodyMedium, color = Color.White)
                                        Text(res.detail, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    GlassPill(
                                        text = if (res.passed) "GEÇTİ" else "KALDI",
                                        color = if (res.passed) EmeraldOk else CrimsonDanger
                                    )
                                }
                            }
                        }
                    }
                }

                // About, Licenses & TJK Disclaimer
                item {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("Hakkında, Lisans & Yasal Uyarı", style = MaterialTheme.typography.titleMedium, color = Color.White)
                            Text(
                                text = "• TJK Derbi Arena 3D, Türkiye Jokey Kulübü (TJK) ile resmi bağlantısı bulunmayan bir yarış simülasyonu oyunudur.\n" +
                                    "• Oyunda gerçek para, bahis yatırma/çekme veya kumar mekaniği yer almaz. XP ve PTS yalnızca oyun içi ilerleme birimidir.\n" +
                                    "• Tüm yarış simülasyonları kurgusal 120Hz fizik çıktılarıdır; gerçek TJK sonuçlarından ayrı gösterilir.\n" +
                                    "• Açık kaynak teknolojiler: Three.js r160.0 (MIT), Jetpack Compose, Material 3, Chris Banes Haze (Apache 2.0), OkHttp, Room, Google Fonts (Barlow Condensed & Inter, SIL OFL).",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onChecked: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, color = Color.White)
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(
            checked = checked,
            onCheckedChange = onChecked,
            colors = SwitchDefaults.colors(checkedThumbColor = ArenaGold, checkedTrackColor = ArenaGold.copy(alpha = 0.45f))
        )
    }
}
