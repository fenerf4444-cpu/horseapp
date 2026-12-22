package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Thunderstorm
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.SurfaceType
import com.example.domain.TrackCondition
import com.example.simulation.SimConfig
import com.example.ui.theme.AmberWarn
import com.example.ui.theme.ArenaGold
import com.example.ui.theme.ClaySunnyGold
import com.example.ui.theme.ClaySunnyOrange
import com.example.ui.theme.CrimsonDanger
import com.example.ui.theme.EmeraldOk
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NightNavy
import kotlin.math.roundToInt

data class WeatherOptionSpec(
    val condition: TrackCondition,
    val labelTr: String,
    val badgeTr: String,
    val accentColor: Color,
    val icon: ImageVector
)

fun weatherOptionsList(): List<WeatherOptionSpec> = listOf(
    WeatherOptionSpec(
        condition = TrackCondition.IYI,
        labelTr = "Güneşli",
        badgeTr = "Kuru • Hızlı Pist",
        accentColor = ClaySunnyGold,
        icon = Icons.Default.WbSunny
    ),
    WeatherOptionSpec(
        condition = TrackCondition.NEMLI,
        labelTr = "Yağmurlu",
        badgeTr = "Islak • Viraj Dikkat",
        accentColor = NeonCyan,
        icon = Icons.Default.WaterDrop
    ),
    WeatherOptionSpec(
        condition = TrackCondition.AGIR,
        labelTr = "Çamurlu",
        badgeTr = "Ağır • +%24 Efor",
        accentColor = AmberWarn,
        icon = Icons.Default.Thunderstorm
    )
)

fun TrackCondition.toWeatherDisplayLabel(): String = when (this) {
    TrackCondition.IYI -> "Güneşli (İyi)"
    TrackCondition.NEMLI -> "Yağmurlu (Islak)"
    TrackCondition.YUMUSAK -> "Yumuşak Zemin"
    TrackCondition.AGIR -> "Çamurlu (Ağır)"
}

/**
 * Read-only daily bulletin weather & track condition label helper.
 */

/**
 * Read-only daily TJK bulletin weather & track condition card showing real-time speed, grip, and stamina effects
 * for the race's official bulletin track condition.
 */
@Composable
fun WeatherConditionCard(
    surfaceType: SurfaceType,
    activeCondition: TrackCondition,
    modifier: Modifier = Modifier
) {
    val specs = remember(surfaceType, activeCondition) {
        SimConfig.surfaceMatrix(surfaceType, activeCondition)
    }
    val speedPct = (specs.speed * 100f).roundToInt()
    val gripPct = (specs.grip * 100f).roundToInt()
    val staminaPct = (specs.staminaDrainMult * 100f).roundToInt()
    val weatherIcon = when (activeCondition) {
        TrackCondition.IYI -> Icons.Default.WbSunny
        TrackCondition.NEMLI, TrackCondition.YUMUSAK -> Icons.Default.WaterDrop
        TrackCondition.AGIR -> Icons.Default.Thunderstorm
    }
    val badgeColor = when (activeCondition) {
        TrackCondition.IYI -> ClaySunnyGold
        TrackCondition.NEMLI, TrackCondition.YUMUSAK -> NeonCyan
        TrackCondition.AGIR -> ClaySunnyOrange
    }

    GlassCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("bulletin_weather_card"),
        borderAccent = badgeColor.copy(alpha = 0.45f)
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
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(badgeColor.copy(alpha = 0.16f))
                            .border(1.dp, badgeColor.copy(alpha = 0.45f), RoundedCornerShape(10.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = weatherIcon,
                            contentDescription = activeCondition.toWeatherDisplayLabel(),
                            tint = badgeColor,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Column {
                        Text(
                            text = "Günün Bülten Hava & Pist Durumu",
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${surfaceType.labelTr} Pist • ${activeCondition.toWeatherDisplayLabel()}",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFFCBD5E1)
                        )
                    }
                }
                GlassPill(
                    text = when (activeCondition) {
                        TrackCondition.IYI -> "TAM PERFORMANS"
                        TrackCondition.NEMLI -> "ISLAK ZEMİN"
                        TrackCondition.YUMUSAK -> "YUMUŞAK"
                        TrackCondition.AGIR -> "AĞIR ÇAMUR"
                    },
                    color = badgeColor
                )
            }

            FintechSymmetricRow(
                items = listOf(
                    FintechMetricItem(
                        label = "PİST HIZI",
                        value = "%$speedPct",
                        accentColor = if (speedPct >= 99) EmeraldOk else if (speedPct >= 96) ArenaGold else AmberWarn,
                        progressFraction = ((speedPct - 85) / 18f).coerceIn(0.1f, 1f)
                    ),
                    FintechMetricItem(
                        label = "VİRAJ TUTUŞU",
                        value = "%$gripPct",
                        accentColor = if (gripPct >= 98) EmeraldOk else if (gripPct >= 88) NeonCyan else CrimsonDanger,
                        progressFraction = ((gripPct - 65) / 40f).coerceIn(0.1f, 1f)
                    ),
                    FintechMetricItem(
                        label = "EFOR TÜKETİMİ",
                        value = "%$staminaPct",
                        accentColor = if (staminaPct <= 102) EmeraldOk else if (staminaPct <= 112) AmberWarn else CrimsonDanger,
                        progressFraction = ((staminaPct - 85) / 45f).coerceIn(0.1f, 1f)
                    )
                ),
                cellPaddingVertical = 7.dp
            )
        }
    }
}
