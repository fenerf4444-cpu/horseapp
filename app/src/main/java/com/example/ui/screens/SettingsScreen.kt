package com.example.ui.screens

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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.GameSettings
import com.example.domain.AnnouncerPace
import com.example.domain.DifficultyPreset
import com.example.domain.LightingPreference
import com.example.simulation.JockeyControlMode
import com.example.ui.arena.ArenaCameraMode
import com.example.ui.components.FintechBorderColor
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassPill
import com.example.ui.components.GlassPrimaryButton
import com.example.ui.theme.ArenaGold
import com.example.ui.theme.CrimsonDanger
import com.example.ui.theme.EmeraldOk
import com.example.ui.theme.NeonCyan
import com.example.viewmodel.DerbiUiState
import kotlin.math.roundToInt

@Composable
fun SettingsScreen(
    state: DerbiUiState,
    ttsTurkishAvailable: Boolean,
    loadedAudioSummary: String,
    onBack: () -> Unit,
    onUpdateSettings: ((GameSettings) -> GameSettings) -> Unit,
    onResetDefaults: () -> Unit,
    onRunPhysicsTests: () -> Unit
) {
    val s = state.settings
    val cameraDefaults = listOf(
        ArenaCameraMode.CHASE,
        ArenaCameraMode.CHASE_WIDE,
        ArenaCameraMode.TV_BROADCAST,
        ArenaCameraMode.JOCKEY_FPV,
        ArenaCameraMode.HELICAM
    )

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
                Column(Modifier.weight(1f)) {
                    Text("Ana Ayarlar Merkezi", style = MaterialTheme.typography.headlineSmall, color = ArenaGold, fontWeight = FontWeight.ExtraBold)
                    Text("Ses, müzik, spiker, kamera, zorluk ve erişilebilirlik", style = MaterialTheme.typography.labelSmall, color = Color(0xFF94A3B8))
                }
            }

            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // 1. Ses, Müzik & Spiker
                item {
                    GlassCard(modifier = Modifier.fillMaxWidth(), borderAccent = NeonCyan.copy(alpha = 0.42f)) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("Ses, Menü Müziği & Türkçe Spiker", style = MaterialTheme.typography.titleMedium, color = NeonCyan, fontWeight = FontWeight.Bold)
                            Text(
                                text = "Yüklü ses motoru: $loadedAudioSummary",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFFCBD5E1)
                            )

                            LabeledSlider(
                                label = "Ana Ses Seviyesi",
                                value = s.masterVolume,
                                accent = ArenaGold,
                                onValueChange = { v -> onUpdateSettings { it.copy(masterVolume = v) } }
                            )
                            LabeledSlider(
                                label = "Yarış Efektleri (Dörtnala, Kamçı, Kişneme)",
                                value = s.effectsVolume,
                                accent = NeonCyan,
                                onValueChange = { v -> onUpdateSettings { it.copy(effectsVolume = v) } }
                            )
                            LabeledSlider(
                                label = "Tribün & Stadyum Ambiyansı",
                                value = s.crowdVolume,
                                accent = EmeraldOk,
                                onValueChange = { v -> onUpdateSettings { it.copy(crowdVolume = v) } }
                            )

                            SettingSwitchRow(
                                title = "Menü Arka Plan Müziği",
                                subtitle = "Lobi, hipodrom ve binek seçiminde otomatik çalar; yarışta duraklar",
                                checked = s.menuMusicEnabled,
                                onChecked = { c -> onUpdateSettings { it.copy(menuMusicEnabled = c) } }
                            )
                            if (s.menuMusicEnabled) {
                                LabeledSlider(
                                    label = "Menü Müziği Seviyesi",
                                    value = s.menuMusicVolume,
                                    accent = ArenaGold,
                                    onValueChange = { v -> onUpdateSettings { it.copy(menuMusicVolume = v) } }
                                )
                            }

                            SettingSwitchRow(
                                title = "Canlı Türkçe Spiker (TTS)",
                                subtitle = if (ttsTurkishAvailable) "tr-TR ses motoru aktif" else "tr-TR ses paketi yok — altyazı gösterilir",
                                checked = s.announcerEnabled,
                                onChecked = { c -> onUpdateSettings { it.copy(announcerEnabled = c) } }
                            )
                            if (s.announcerEnabled) {
                                Text("Spiker Anlatım Temposu", style = MaterialTheme.typography.labelMedium, color = Color(0xFFE2E8F0))
                                Row(
                                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    AnnouncerPace.entries.forEach { pace ->
                                        SettingOptionChip(
                                            text = pace.labelTr,
                                            selected = s.announcerPace == pace,
                                            accent = NeonCyan,
                                            onClick = { onUpdateSettings { it.copy(announcerPace = pace) } }
                                        )
                                    }
                                }
                            }

                            SettingSwitchRow(
                                title = "Dokunsal Titreşim (Haptics)",
                                subtitle = "Start kapısı, kamçı vuruşu, temas ve finiş geri bildirimi",
                                checked = s.hapticsEnabled,
                                onChecked = { c -> onUpdateSettings { it.copy(hapticsEnabled = c) } }
                            )
                        }
                    }
                }

                // 2. Yarış Fiziği, Kontrol & Kamera
                item {
                    GlassCard(modifier = Modifier.fillMaxWidth(), borderAccent = ArenaGold.copy(alpha = 0.42f)) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("Yarış Zorluğu, Kontrol & Kamera", style = MaterialTheme.typography.titleMedium, color = ArenaGold, fontWeight = FontWeight.Bold)

                            Text("Zorluk & Simülasyon Seviyesi", style = MaterialTheme.typography.labelMedium, color = Color.White)
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                DifficultyPreset.entries.forEach { preset ->
                                    SettingOptionChip(
                                        text = preset.labelTr,
                                        selected = s.difficultyPreset == preset,
                                        accent = ArenaGold,
                                        onClick = {
                                            onUpdateSettings {
                                                it.copy(
                                                    difficultyPreset = preset,
                                                    simplifiedControls = (preset == DifficultyPreset.RAHAT)
                                                )
                                            }
                                        }
                                    )
                                }
                            }
                            Text(
                                text = s.difficultyPreset.descTr,
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFF94A3B8)
                            )

                            Text("Varsayılan Binicilik Modu", style = MaterialTheme.typography.labelMedium, color = Color.White)
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                JockeyControlMode.entries.forEach { mode ->
                                    SettingOptionChip(
                                        text = mode.labelTr,
                                        selected = s.defaultControlMode == mode.name,
                                        accent = NeonCyan,
                                        onClick = { onUpdateSettings { it.copy(defaultControlMode = mode.name) } }
                                    )
                                }
                            }

                            Text("Varsayılan Yarış Kamerası", style = MaterialTheme.typography.labelMedium, color = Color.White)
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                cameraDefaults.forEach { cam ->
                                    SettingOptionChip(
                                        text = cam.labelTr,
                                        selected = s.defaultCameraMode == cam.name,
                                        accent = EmeraldOk,
                                        onClick = { onUpdateSettings { it.copy(defaultCameraMode = cam.name) } }
                                    )
                                }
                            }

                            SettingSwitchRow(
                                title = "Koşu Stili & Tempo Rehber Çizgileri",
                                subtitle = "Hız kolunda atın stiline uygun yeşil tempo penceresi ve sıralama rehberini gösterir",
                                checked = s.showStyleGuides,
                                onChecked = { c -> onUpdateSettings { it.copy(showStyleGuides = c) } }
                            )
                            SettingSwitchRow(
                                title = "Son 100m Sinematik & Fotofiniş Kamerası",
                                subtitle = "Düzlüğün sonunda kamerayı otomatik TV/Fotofiniş dramatik açısına geçirir",
                                checked = s.cinematicFinishCam,
                                onChecked = { c -> onUpdateSettings { it.copy(cinematicFinishCam = c) } }
                            )
                        }
                    }
                }

                // 3. Görünüm, Profil & Erişilebilirlik
                item {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("Görünüm, Jokey Profili & Erişilebilirlik", style = MaterialTheme.typography.titleMedium, color = Color.White, fontWeight = FontWeight.Bold)

                            OutlinedTextField(
                                value = s.jockeyNickname,
                                onValueChange = { v -> onUpdateSettings { it.copy(jockeyNickname = v.take(24)) } },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                                label = { Text("Jokey Rumuzu (Lokal)") }
                            )

                            Text("Pist Aydınlatma Tercihi", style = MaterialTheme.typography.labelMedium, color = Color.White)
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                LightingPreference.entries.forEach { pref ->
                                    SettingOptionChip(
                                        text = pref.labelTr,
                                        selected = s.lightingPreference == pref,
                                        accent = ArenaGold,
                                        onClick = { onUpdateSettings { it.copy(lightingPreference = pref) } }
                                    )
                                }
                            }

                            SettingSwitchRow(
                                title = "Düşük Donanım 3D Modu",
                                subtitle = "Partikül ve ekstra sahne detaylarını azaltarak yüksek FPS korur",
                                checked = s.lowQuality3D,
                                onChecked = { c -> onUpdateSettings { it.copy(lowQuality3D = c) } }
                            )
                            SettingSwitchRow(
                                title = "Hareketi Azalt",
                                subtitle = "FOV sıçraması, kamera sarsıntısı ve hız çizgilerini kapatır",
                                checked = s.reducedMotion,
                                onChecked = { c -> onUpdateSettings { it.copy(reducedMotion = c) } }
                            )
                            SettingSwitchRow(
                                title = "Büyük Yazı Tipi",
                                subtitle = "Daha yüksek okunabilirlik için %14 büyük metin ölçeği",
                                checked = s.largeTextMode,
                                onChecked = { c -> onUpdateSettings { it.copy(largeTextMode = c) } }
                            )
                            SettingSwitchRow(
                                title = "Yarışta Ekranı Açık Tut",
                                subtitle = "Koşu esnasında ekran kararmasını önler",
                                checked = s.keepScreenOn,
                                onChecked = { c -> onUpdateSettings { it.copy(keepScreenOn = c) } }
                            )

                            OutlinedButton(
                                onClick = onResetDefaults,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Default.RestartAlt, contentDescription = "Sıfırla", tint = ArenaGold, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Tüm Ayarları Varsayılana Döndür", color = ArenaGold, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }

                // 4. Headless v4 Physics T1-T10 Verification Panel
                item {
                    GlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        borderAccent = NeonCyan.copy(alpha = 0.45f)
                    ) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Default.Tune, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(18.dp))
                                Text("120Hz Fizik Motoru Doğrulama (T1–T10)", style = MaterialTheme.typography.titleMedium, color = NeonCyan, fontWeight = FontWeight.Bold)
                            }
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

                // 5. About, Licenses & Google Play Disclaimer
                item {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("Hakkında, Lisans & Yasal Uyarı", style = MaterialTheme.typography.titleMedium, color = Color.White, fontWeight = FontWeight.Bold)
                            Text(
                                text = "• Derbi Arena 3D, Türkiye Jokey Kulübü (TJK) ile resmi bağlantısı bulunmayan bir at yarışı simülasyonu oyunudur.\n" +
                                    "• Uygulamada gerçek para, bahis yatırma/çekme veya kumar mekaniği yer almaz. XP ve PTS yalnızca oyun içi ilerleme birimidir.\n" +
                                    "• Tüm yarış simülasyonları kurgusal 120Hz fizik çıktılarıdır; gerçek yarış sonuçlarından ayrı gösterilir.\n" +
                                    "• Açık kaynak teknolojiler: Three.js r160.0 (MIT), Jetpack Compose, Material 3, Chris Banes Haze (Apache 2.0), OkHttp, Room, Google Fonts (SIL OFL).",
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
private fun LabeledSlider(
    label: String,
    value: Float,
    accent: Color,
    onValueChange: (Float) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(0.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(label, style = MaterialTheme.typography.bodySmall, color = Color(0xFFE2E8F0))
            Text(
                text = "%${(value * 100f).roundToInt()}",
                style = MaterialTheme.typography.labelMedium,
                color = accent,
                fontWeight = FontWeight.Bold
            )
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            colors = SliderDefaults.colors(
                thumbColor = accent,
                activeTrackColor = accent,
                inactiveTrackColor = Color(0x44FFFFFF)
            )
        )
    }
}

@Composable
private fun SettingOptionChip(
    text: String,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(if (selected) accent.copy(alpha = 0.24f) else Color(0x88081022))
            .border(
                width = 1.dp,
                color = if (selected) accent else FintechBorderColor,
                shape = RoundedCornerShape(10.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
            color = if (selected) accent else Color(0xFFCBD5E1),
            fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Medium
        )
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
