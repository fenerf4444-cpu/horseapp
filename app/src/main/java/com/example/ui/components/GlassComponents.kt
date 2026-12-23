package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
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
import com.example.ui.theme.ClayCobalt
import com.example.ui.theme.ClayCobaltDeep
import com.example.ui.theme.ClaySunnyGold
import com.example.ui.theme.ClaySunnyOrange
import com.example.ui.theme.ClaySurfaceBottom
import com.example.ui.theme.ClaySurfaceTop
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
 * Puffy Soft-3D Claymorphism + Haze translucent card with outer drop shadow,
 * inner top specular cushion highlight, bottom bevel shadow, and bouncy spring tap feedback.
 */
@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(22.dp),
    tintColor: Color = ClaySurfaceTop.copy(alpha = 0.80f),
    borderAccent: Color = Color.White.copy(alpha = 0.34f),
    blurRadius: Dp = 18.dp,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val hazeState = LocalHazeState.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val bounceScale by animateFloatAsState(
        targetValue = if (onClick != null && isPressed) 0.96f else 1f,
        animationSpec = spring(dampingRatio = 0.42f, stiffness = 540f),
        label = "glass_clay_bounce"
    )
    val borderBrush = Brush.verticalGradient(
        colors = listOf(
            Color.White.copy(alpha = 0.44f),
            borderAccent,
            Color.Black.copy(alpha = 0.25f)
        )
    )
    val baseModifier = modifier
        .scale(bounceScale)
        .shadow(
            elevation = if (onClick != null && isPressed) 3.dp else 8.dp,
            shape = shape,
            ambientColor = Color(0xFF020612),
            spotColor = Color(0xAA020612)
        )
        .clip(shape)
        .let { m ->
            if (hazeState != null) {
                m.hazeEffect(
                    state = hazeState,
                    style = HazeStyle(
                        backgroundColor = ClaySurfaceBottom,
                        tint = HazeTint(tintColor),
                        blurRadius = blurRadius,
                        noiseFactor = 0.04f
                    )
                )
            } else {
                m.background(
                    Brush.verticalGradient(
                        listOf(
                            tintColor.copy(alpha = 0.92f),
                            ClaySurfaceBottom.copy(alpha = 0.96f)
                        )
                    )
                )
            }
        }
        .drawBehind {
            drawRect(
                brush = Brush.verticalGradient(
                    0f to Color.White.copy(alpha = 0.22f),
                    0.22f to Color.White.copy(alpha = 0.04f),
                    0.78f to Color.Transparent,
                    1f to Color.Black.copy(alpha = 0.30f)
                )
            )
            drawLine(
                brush = Brush.horizontalGradient(
                    listOf(
                        Color.Transparent,
                        Color.White.copy(alpha = 0.34f),
                        Color.Transparent
                    )
                ),
                start = Offset(size.width * 0.08f, 1.2.dp.toPx()),
                end = Offset(size.width * 0.92f, 1.2.dp.toPx()),
                strokeWidth = 1.2.dp.toPx()
            )
        }
        .border(width = 1.25.dp, brush = borderBrush, shape = shape)
        .let { m ->
            if (onClick != null) {
                m.clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    onClick = onClick
                )
            } else m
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
        modifier = modifier.shadow(elevation = 4.dp, shape = RoundedCornerShape(50), ambientColor = Color.Black, spotColor = Color.Black),
        shape = RoundedCornerShape(50),
        color = Color(0xDC081122),
        border = BorderStroke(
            1.dp,
            Brush.verticalGradient(listOf(color.copy(alpha = 0.72f), color.copy(alpha = 0.36f)))
        )
    ) {
        Row(
            modifier = Modifier
                .background(
                    Brush.verticalGradient(
                        listOf(color.copy(alpha = 0.18f), color.copy(alpha = 0.06f))
                    )
                )
                .padding(horizontal = 11.dp, vertical = 5.dp),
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
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1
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
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.94f else 1f,
        animationSpec = spring(dampingRatio = 0.38f, stiffness = 540f),
        label = "clay_primary_btn_bounce"
    )
    val bgBrush = if (accentGold) {
        Brush.verticalGradient(listOf(ClaySunnyGold, ArenaGold, ClaySunnyOrange))
    } else {
        Brush.verticalGradient(listOf(ClayCobalt, NeonCyan, ClayCobaltDeep))
    }
    val shape = RoundedCornerShape(24.dp)
    Box(
        modifier = modifier
            .let { if (testTag.isNotEmpty()) it.testTag(testTag) else it }
            .scale(scale)
            .defaultMinSize(minHeight = 56.dp)
            .shadow(
                elevation = if (isPressed) 4.dp else 12.dp,
                shape = shape,
                ambientColor = if (accentGold) ClaySunnyOrange else ClayCobaltDeep,
                spotColor = if (accentGold) ClaySunnyOrange else ClayCobaltDeep
            )
            .clip(shape)
            .background(if (enabled) bgBrush else Brush.verticalGradient(listOf(Color(0xFF334155), Color(0xFF1E293B))))
            .drawBehind {
                val w = size.width
                val h = size.height
                drawRoundRect(
                    color = Color.White.copy(alpha = if (enabled) 0.30f else 0.08f),
                    topLeft = Offset(w * 0.08f, 3.dp.toPx()),
                    size = Size(w * 0.84f, h * 0.32f),
                    cornerRadius = CornerRadius(18.dp.toPx(), 18.dp.toPx())
                )
                drawRoundRect(
                    color = Color.Black.copy(alpha = 0.22f),
                    topLeft = Offset(0f, h - 6.dp.toPx()),
                    size = Size(w, 6.dp.toPx()),
                    cornerRadius = CornerRadius(12.dp.toPx(), 12.dp.toPx())
                )
            }
            .border(
                1.5.dp,
                Color.White.copy(alpha = if (enabled) 0.56f else 0.14f),
                shape
            )
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
            .padding(horizontal = 20.dp, vertical = 14.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Black,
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
        tintColor = Color(0xE8091324),
        borderAccent = color.copy(alpha = 0.62f),
        blurRadius = 12.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.horizontalGradient(
                        listOf(color.copy(alpha = 0.16f), Color.Transparent)
                    )
                )
                .padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(26.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(color.copy(alpha = 0.18f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = provenance.source.labelTr, tint = color, modifier = Modifier.size(16.dp))
            }
            Spacer(Modifier.width(9.dp))
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text(
                    text = "${provenance.source.labelTr} • ${provenance.programDate} ($timeStr)",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
                if (provenance.note.isNotBlank()) {
                    Text(
                        text = provenance.note,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        color = Color(0xFFCBD5E1),
                        maxLines = 1
                    )
                }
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
                shape = RoundedCornerShape(14.dp),
                tintColor = Color(0xE00A1324),
                onClick = { expanded = !expanded },
                modifier = Modifier
                    .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                    .testTag("audio_slider_toggle_button"),
                borderAccent = if (isMuted) CrimsonDanger.copy(alpha = 0.7f) else ArenaGold.copy(alpha = 0.40f)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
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
