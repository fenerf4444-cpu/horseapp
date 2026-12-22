package com.example.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.AmberWarn
import com.example.ui.theme.ArenaGold
import com.example.ui.theme.CrimsonDanger
import com.example.ui.theme.EmeraldOk
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.NeonCyan
import java.util.Locale
import kotlin.math.abs

val FintechHairlineColor = Color.White.copy(alpha = 0.14f)
val FintechBorderColor = Color.White.copy(alpha = 0.20f)
val FintechSurfaceTint = Color(0xB8081022)

data class FintechMetricItem(
    val label: String,
    val value: String,
    val accentColor: Color = Color.White,
    @DrawableRes val iconRes: Int? = null,
    val progressFraction: Float? = null,
    val subLabel: String? = null
)

/**
 * Uniform monochrome/frosted icon tile with crisp 1dp border for Fintech & Spatial Telemetry HUDs.
 */
@Composable
fun GlassIconTile(
    @DrawableRes iconRes: Int,
    contentDescription: String? = null,
    tint: Color = Color(0xFFE2E8F0),
    containerColor: Color = Color.White.copy(alpha = 0.06f),
    borderColor: Color = Color.White.copy(alpha = 0.22f),
    size: Dp = 30.dp,
    iconSize: Dp = 16.dp,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(8.dp))
            .background(containerColor)
            .border(1.dp, borderColor, RoundedCornerShape(8.dp)),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(iconSize)
        )
    }
}

/**
 * Symmetric equal-width KPI matrix divided by crisp 1dp vertical hairlines (Symmetric Glassmorphic Fintech UI).
 */
@Composable
fun FintechSymmetricRow(
    items: List<FintechMetricItem>,
    modifier: Modifier = Modifier,
    borderColor: Color = FintechBorderColor,
    cellPaddingVertical: Dp = 8.dp
) {
    if (items.isEmpty()) return
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0x66060C1A))
            .border(1.dp, borderColor, RoundedCornerShape(12.dp))
    ) {
        items.forEachIndexed { idx, item ->
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .padding(horizontal = 8.dp, vertical = cellPaddingVertical),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (item.iconRes != null) {
                        Icon(
                            painter = painterResource(item.iconRes),
                            contentDescription = null,
                            tint = Color(0xFF94A3B8),
                            modifier = Modifier.size(12.dp)
                        )
                    }
                    Text(
                        text = item.label,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 9.sp,
                            letterSpacing = 0.5.sp
                        ),
                        color = Color(0xFF94A3B8),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.height(2.dp))
                Text(
                    text = item.value,
                    style = TextStyle(
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Bold,
                        fontFeatureSettings = "tnum",
                        color = item.accentColor
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (item.progressFraction != null) {
                    Spacer(Modifier.height(4.dp))
                    FintechMicroBar(
                        fraction = item.progressFraction,
                        color = item.accentColor
                    )
                } else if (!item.subLabel.isNullOrBlank()) {
                    Text(
                        text = item.subLabel,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                        color = Color(0xFFCBD5E1),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            if (idx < items.lastIndex) {
                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .fillMaxHeight()
                        .background(FintechHairlineColor)
                )
            }
        }
    }
}

@Composable
fun FintechMicroBar(
    fraction: Float,
    color: Color,
    modifier: Modifier = Modifier,
    height: Dp = 3.dp
) {
    val clamped = fraction.coerceIn(0f, 1f)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(2.dp))
            .background(Color.White.copy(alpha = 0.10f))
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(clamped)
                .fillMaxHeight()
                .clip(RoundedCornerShape(2.dp))
                .background(color)
        )
    }
}

/**
 * Aviation-cockpit real-time micro waveform graph for Speed & Stamina telemetry.
 */
@Composable
fun TelemetrySparklineCanvas(
    primarySeries: List<Float>,
    secondarySeries: List<Float>? = null,
    primaryColor: Color = NeonCyan,
    secondaryColor: Color = EmeraldOk,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        if (w <= 2f || h <= 2f) return@Canvas

        // Subtle telemetry grid hairlines
        for (i in 1..2) {
            val gy = h * (i / 3f)
            drawLine(
                color = Color.White.copy(alpha = 0.08f),
                start = Offset(0f, gy),
                end = Offset(w, gy),
                strokeWidth = 1.dp.toPx()
            )
        }

        fun drawSeries(samples: List<Float>, strokeColor: Color, fill: Boolean) {
            if (samples.size < 2) return
            val path = Path()
            val fillPath = Path()
            val step = w / (samples.size - 1).coerceAtLeast(1)
            samples.forEachIndexed { idx, v ->
                val x = idx * step
                val y = h - (v.coerceIn(0.02f, 0.98f) * h)
                if (idx == 0) {
                    path.moveTo(x, y)
                    if (fill) {
                        fillPath.moveTo(x, h)
                        fillPath.lineTo(x, y)
                    }
                } else {
                    path.lineTo(x, y)
                    if (fill) fillPath.lineTo(x, y)
                }
            }
            if (fill) {
                fillPath.lineTo(w, h)
                fillPath.close()
                drawPath(
                    path = fillPath,
                    brush = Brush.verticalGradient(
                        listOf(strokeColor.copy(alpha = 0.24f), Color.Transparent)
                    )
                )
            }
            drawPath(
                path = path,
                color = strokeColor,
                style = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round)
            )
        }

        secondarySeries?.let { drawSeries(it, secondaryColor.copy(alpha = 0.85f), false) }
        drawSeries(primarySeries, primaryColor, true)
    }
}

private val FACTOR_LABELS_TR = mapOf(
    "form" to "Son Form",
    "rating" to "Puan/Sınıf",
    "hp" to "Handikap",
    "win6" to "Galibiyet %",
    "top3_6" to "Tabela %",
    "jock" to "Jokey",
    "trn" to "Antrenör",
    "surf" to "Pist Uyumu",
    "trend" to "İvme Trendi",
    "kilo" to "Kilo Dengesi",
    "kgs" to "Dinlenme (KGS)",
    "gate" to "Kulvar Avantajı",
    "age" to "Yaş Etkisi"
)

/**
 * 2-column symmetric micro-bar analytics breakdown for 14-factor horse scoring.
 */
@Composable
fun ScoringFactorBreakdownGrid(
    contributions: Map<String, Float>,
    modifier: Modifier = Modifier
) {
    val entries = contributions.entries
        .filter { it.key != "s20" }
        .sortedByDescending { abs(it.value) }
        .take(8)
    if (entries.isEmpty()) return

    val maxMag = entries.maxOfOrNull { abs(it.value) }?.coerceAtLeast(0.15f) ?: 0.5f

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0x55060C1A))
            .border(1.dp, FintechBorderColor, RoundedCornerShape(12.dp))
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        entries.chunked(2).forEach { pair ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                pair.forEach { (key, valFloat) ->
                    val norm = (abs(valFloat) / maxMag).coerceIn(0.08f, 1f)
                    val barColor = when {
                        valFloat >= 0.08f -> EmeraldOk
                        valFloat <= -0.08f -> CrimsonDanger
                        else -> AmberWarn
                    }
                    val sign = if (valFloat >= 0f) "+" else ""
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = FACTOR_LABELS_TR[key] ?: key.uppercase(Locale.US),
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                color = Color(0xFFCBD5E1),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "$sign${String.format(Locale.US, "%.2f", valFloat)}",
                                style = TextStyle(
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFeatureSettings = "tnum",
                                    color = barColor
                                )
                            )
                        }
                        FintechMicroBar(fraction = norm, color = barColor, height = 3.dp)
                    }
                }
                if (pair.size == 1) {
                    Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}
