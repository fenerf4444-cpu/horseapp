package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Science
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.DataProvenance
import com.example.domain.DataSourceStatus
import com.example.domain.SilkDesign
import com.example.domain.SilkPattern
import com.example.ui.theme.AmberWarn
import com.example.ui.theme.ArenaGold
import com.example.ui.theme.ArenaGoldDeep
import com.example.ui.theme.CrimsonDanger
import com.example.ui.theme.EmeraldOk
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NightNavy
import com.example.ui.theme.NightNavyElevated
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeEffect
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

val LocalHazeState = compositionLocalOf<HazeState?> { null }

/**
 * Glassmorphism card backed by Chris Banes' Haze backdrop blur + specular frost border.
 */
@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(20.dp),
    tintColor: Color = Color(0xAA0C152B),
    borderAccent: Color = Color.White.copy(alpha = 0.28f),
    blurRadius: Dp = 20.dp,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val hazeState = LocalHazeState.current
    val borderBrush = Brush.linearGradient(
        colors = listOf(
            borderAccent,
            ArenaGold.copy(alpha = 0.14f),
            Color.White.copy(alpha = 0.06f)
        )
    )
    val baseModifier = modifier
        .clip(shape)
        .let { m ->
            if (hazeState != null) {
                m.hazeEffect(
                    state = hazeState,
                    style = HazeStyle(
                        backgroundColor = NightNavy,
                        tint = HazeTint(tintColor),
                        blurRadius = blurRadius,
                        noiseFactor = 0.06f
                    )
                )
            } else {
                m.background(
                    Brush.verticalGradient(
                        listOf(
                            tintColor.copy(alpha = 0.88f),
                            NightNavyElevated.copy(alpha = 0.92f)
                        )
                    )
                )
            }
        }
        .border(width = 1.dp, brush = borderBrush, shape = shape)
        .let { m ->
            if (onClick != null) m.clickable(onClick = onClick) else m
        }

    Box(modifier = baseModifier, content = content)
}

@Composable
fun GlassPill(
    text: String,
    color: Color,
    modifier: Modifier = Modifier,
    icon: (@Composable () -> Unit)? = null
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = color.copy(alpha = 0.16f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.55f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (icon != null) {
                icon()
                Spacer(Modifier.width(5.dp))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall,
                color = color,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
fun GlassPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    accentGold: Boolean = true,
    testTag: String = ""
) {
    val bgBrush = if (accentGold) {
        Brush.horizontalGradient(listOf(ArenaGold, Color(0xFFFFD875), ArenaGoldDeep))
    } else {
        Brush.horizontalGradient(listOf(NeonCyan, Color(0xFF0EA5E9)))
    }
    Box(
        modifier = modifier
            .let { if (testTag.isNotEmpty()) it.testTag(testTag) else it }
            .defaultMinSize(minHeight = 52.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(if (enabled) bgBrush else Brush.horizontalGradient(listOf(Color(0xFF334155), Color(0xFF1E293B))))
            .border(
                1.dp,
                Color.White.copy(alpha = if (enabled) 0.45f else 0.12f),
                RoundedCornerShape(16.dp)
            )
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 14.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = if (enabled) NightNavy else Color(0xFF94A3B8),
            letterSpacing = 0.7.sp
        )
    }
}

@Composable
fun ProvenanceBanner(
    provenance: DataProvenance,
    modifier: Modifier = Modifier
) {
    val (color, icon) = when (provenance.source) {
        DataSourceStatus.CANLI_TJK, DataSourceStatus.DOGRULANDI -> EmeraldOk to Icons.Default.CloudDone
        DataSourceStatus.ONBELLEK -> AmberWarn to Icons.Default.History
        DataSourceStatus.DEMO -> NeonCyan to Icons.Default.Science
        DataSourceStatus.VERI_BEKLENIYOR -> AmberWarn to Icons.Default.History
        DataSourceStatus.VERI_HATASI -> CrimsonDanger to Icons.Default.ErrorOutline
    }
    val timeStr = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(provenance.retrievedAtMillis))
    GlassCard(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        tintColor = color.copy(alpha = 0.10f),
        borderAccent = color.copy(alpha = 0.50f),
        blurRadius = 12.dp
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = provenance.source.labelTr, tint = color, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(
                text = "${provenance.source.labelTr} • ${provenance.programDate} ($timeStr)",
                style = MaterialTheme.typography.labelSmall,
                color = color,
                fontWeight = FontWeight.Bold
            )
            if (provenance.note.isNotBlank()) {
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "— ${provenance.note}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }
        }
    }
}

/**
 * Renders jockey silk jersey + cap + saddle number accurately from parsed Turkish FORMA data.
 */
@Composable
fun SilkBadge(
    silk: SilkDesign,
    horseNo: Int,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp
) {
    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val w = this.size.width
            val h = this.size.height
            drawCircle(color = Color(0xFF0A1224))
            drawCircle(color = silk.primaryColor, radius = w * 0.44f)

            when (silk.pattern) {
                SilkPattern.CIZGILI -> {
                    for (i in -2..2) {
                        val x = w * 0.5f + i * (w * 0.14f)
                        drawLine(
                            color = silk.secondaryColor,
                            start = Offset(x, h * 0.12f),
                            end = Offset(x, h * 0.88f),
                            strokeWidth = w * 0.06f
                        )
                    }
                }
                SilkPattern.KARELI -> {
                    drawRect(
                        color = silk.secondaryColor.copy(alpha = 0.85f),
                        topLeft = Offset(w * 0.22f, h * 0.22f),
                        size = androidx.compose.ui.geometry.Size(w * 0.28f, h * 0.28f)
                    )
                    drawRect(
                        color = silk.secondaryColor.copy(alpha = 0.85f),
                        topLeft = Offset(w * 0.50f, h * 0.50f),
                        size = androidx.compose.ui.geometry.Size(w * 0.28f, h * 0.28f)
                    )
                }
                SilkPattern.CAPRAZ -> {
                    drawLine(
                        color = silk.secondaryColor,
                        start = Offset(w * 0.18f, h * 0.82f),
                        end = Offset(w * 0.82f, h * 0.18f),
                        strokeWidth = w * 0.14f
                    )
                }
                SilkPattern.YILDIZLI -> {
                    val path = Path().apply {
                        val cx = w * 0.5f
                        val cy = h * 0.5f
                        val r = w * 0.22f
                        moveTo(cx, cy - r)
                        lineTo(cx + r * 0.35f, cy - r * 0.3f)
                        lineTo(cx + r, cy - r * 0.2f)
                        lineTo(cx + r * 0.45f, cy + r * 0.25f)
                        lineTo(cx + r * 0.65f, cy + r * 0.9f)
                        lineTo(cx, cy + r * 0.5f)
                        lineTo(cx - r * 0.65f, cy + r * 0.9f)
                        lineTo(cx - r * 0.45f, cy + r * 0.25f)
                        lineTo(cx - r, cy - r * 0.2f)
                        lineTo(cx - r * 0.35f, cy - r * 0.3f)
                        close()
                    }
                    drawPath(path, color = silk.secondaryColor)
                }
                SilkPattern.BENEKLI -> {
                    listOf(
                        Offset(w * 0.33f, h * 0.34f),
                        Offset(w * 0.67f, h * 0.34f),
                        Offset(w * 0.33f, h * 0.66f),
                        Offset(w * 0.67f, h * 0.66f)
                    ).forEach { c ->
                        drawCircle(silk.secondaryColor, radius = w * 0.08f, center = c)
                    }
                }
                SilkPattern.DUZ -> Unit
            }

            // Cap ring
            drawCircle(
                color = silk.capColor,
                radius = w * 0.46f,
                style = androidx.compose.ui.graphics.drawscope.Stroke(width = w * 0.08f)
            )
        }
        Box(
            modifier = Modifier
                .clip(CircleShape)
                .background(Color(0xCC050914))
                .padding(horizontal = 6.dp, vertical = 1.dp)
        ) {
            Text(
                text = "$horseNo",
                style = MaterialTheme.typography.labelLarge,
                color = Color.White,
                fontSize = 13.sp
            )
        }
    }
}

/**
 * Top-Right Audio Mute Toggle + Expandable Master Volume Slider in Haze Glassmorphism style.
 */
@Composable
fun AudioHudControl(
    isMuted: Boolean,
    masterVolume: Float,
    onToggleMute: () -> Unit,
    onVolumeChange: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }

    androidx.compose.foundation.layout.Column(
        modifier = modifier,
        horizontalAlignment = Alignment.End,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            GlassCard(
                shape = RoundedCornerShape(50),
                onClick = { expanded = !expanded },
                modifier = Modifier
                    .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                    .testTag("audio_slider_toggle_button"),
                borderAccent = if (isMuted) CrimsonDanger.copy(alpha = 0.6f) else NeonCyan.copy(alpha = 0.55f)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = if (isMuted || masterVolume <= 0.01f) {
                            androidx.compose.material.icons.Icons.AutoMirrored.Filled.VolumeOff
                        } else {
                            androidx.compose.material.icons.Icons.AutoMirrored.Filled.VolumeUp
                        },
                        contentDescription = if (isMuted) "Sesi Aç" else "Sesi Kapat",
                        tint = if (isMuted) CrimsonDanger else ArenaGold,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = if (isMuted) "Sessiz" else "%${(masterVolume * 100).toInt()}",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isMuted) CrimsonDanger else Color.White,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        if (expanded) {
            GlassCard(
                shape = RoundedCornerShape(16.dp),
                tintColor = Color(0xD9091224),
                borderAccent = ArenaGold.copy(alpha = 0.45f),
                modifier = Modifier.width(210.dp)
            ) {
                androidx.compose.foundation.layout.Column(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Ses Seviyesi", style = MaterialTheme.typography.labelSmall, color = ArenaGold)
                        Text(
                            text = if (isMuted) "Sesi Aç" else "Sesi Kapat",
                            style = MaterialTheme.typography.labelSmall,
                            color = NeonCyan,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .clickable { onToggleMute() }
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                                .testTag("audio_mute_action")
                        )
                    }
                    androidx.compose.material3.Slider(
                        value = if (isMuted) 0f else masterVolume,
                        onValueChange = { v ->
                            if (isMuted && v > 0.02f) onToggleMute()
                            onVolumeChange(v)
                        },
                        colors = androidx.compose.material3.SliderDefaults.colors(
                            thumbColor = ArenaGold,
                            activeTrackColor = ArenaGold
                        )
                    )
                }
            }
        }
    }
}
