package com.example.ui.screens

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.Whatshot
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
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
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.domain.DataSourceStatus
import com.example.domain.Hippodrome
import com.example.domain.LightingMode
import com.example.domain.SurfaceType
import com.example.domain.TrackCondition
import com.example.ui.components.AudioHudControl
import com.example.ui.components.ClayButton
import com.example.ui.components.ClayCard
import com.example.ui.components.ClayCircleBubble
import com.example.ui.components.FintechMetricItem
import com.example.ui.components.FintechSymmetricRow
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassPill
import com.example.ui.components.GlassPrimaryButton
import com.example.ui.components.ProvenanceBanner
import com.example.ui.components.toWeatherDisplayLabel
import com.example.ui.theme.ArenaGold
import com.example.ui.theme.ClayCobalt
import com.example.ui.theme.ClayCobaltDeep
import com.example.ui.theme.ClayCoral
import com.example.ui.theme.ClayCoralDeep
import com.example.ui.theme.ClayLavender
import com.example.ui.theme.ClayMint
import com.example.ui.theme.ClayMintDeep
import com.example.ui.theme.ClaySunnyGold
import com.example.ui.theme.ClaySunnyOrange
import com.example.ui.theme.ClaySurfaceBottom
import com.example.ui.theme.ClaySurfaceTop
import com.example.ui.theme.CrimsonDanger
import com.example.ui.theme.EmeraldOk
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NightNavy
import com.example.viewmodel.DerbiUiState
import kotlinx.coroutines.launch

@Composable
fun LobbyScreen(
    state: DerbiUiState,
    isMuted: Boolean,
    onToggleMute: () -> Unit,
    onVolumeChange: (Float) -> Unit,
    onSetLobbyPreview: (SurfaceType, TrackCondition, LightingMode) -> Unit,
    onShowcaseHop: () -> Unit = {},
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
    val listState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()

    val heroPulse by rememberInfiniteTransition(label = "lobby_play_pulse").animateFloat(
        initialValue = 1.0f,
        targetValue = 1.022f,
        animationSpec = infiniteRepeatable(
            animation = tween(1250, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "play_cta_scale"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .widthIn(max = 640.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // 1) AAA Mobile Game Top HUD Bar: Crest + Jockey XP + PTS Gold Coin Counter + Audio + Settings
            item {
                ClayCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    topColor = Color(0xCC112042),
                    bottomColor = Color(0xDC081024),
                    rimColor = Color.White.copy(alpha = 0.24f),
                    shadowElevation = 8.dp
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(9.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .shadow(8.dp, CircleShape, ambientColor = ClaySunnyOrange, spotColor = ClaySunnyOrange)
                                    .clip(CircleShape)
                                    .background(Brush.verticalGradient(listOf(ClaySunnyGold, ClaySunnyOrange)))
                                    .border(2.dp, Color.White.copy(alpha = 0.78f), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Image(
                                    painter = painterResource(R.drawable.img_derbi_launch_logo_1796631273706),
                                    contentDescription = "Derbi Arena Şampiyon Amblemi",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(CircleShape)
                                )
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = "DERBİ ARENA",
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontWeight = FontWeight.Black,
                                        letterSpacing = 0.8.sp
                                    ),
                                    color = ClaySunnyGold,
                                    maxLines = 1
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Text(
                                        text = state.settings.jockeyNickname,
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                        color = Color.White,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(50))
                                            .background(ClayMint.copy(alpha = 0.22f))
                                            .border(1.dp, ClayMint.copy(alpha = 0.55f), RoundedCornerShape(50))
                                            .padding(horizontal = 6.dp, vertical = 1.dp)
                                    ) {
                                        Text(
                                            text = "Sv.${license.level}",
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp, fontWeight = FontWeight.Black),
                                            color = ClayMint,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // Gold Coin / PTS HUD Counter Pill
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(Brush.verticalGradient(listOf(Color(0xD92B2108), Color(0xEB141005))))
                                    .border(1.3.dp, ClaySunnyGold.copy(alpha = 0.78f), RoundedCornerShape(50))
                                    .padding(horizontal = 9.dp, vertical = 5.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(
                                        painter = painterResource(R.drawable.ic_game_coin_pts),
                                        contentDescription = "Puan",
                                        tint = Color.Unspecified,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = "${profile.pts}",
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontFamily = JetBrainsMonoFamily,
                                            fontWeight = FontWeight.ExtraBold,
                                            fontFeatureSettings = "tnum"
                                        ),
                                        color = ClaySunnyGold
                                    )
                                }
                            }

                            AudioHudControl(
                                isMuted = isMuted,
                                masterVolume = state.settings.masterVolume,
                                onToggleMute = onToggleMute,
                                onVolumeChange = onVolumeChange
                            )
                            ClayCircleBubble(
                                label = "Ayar",
                                iconPainter = painterResource(R.drawable.ic_game_settings_gear),
                                topColor = ClayCobalt,
                                bottomColor = ClayCobaltDeep,
                                iconTint = Color.Unspecified,
                                size = 44.dp,
                                onClick = onOpenSettings,
                                testTag = "settings_button"
                            )
                        }
                    }
                }
            }

            // 2) Open Borderless 3D Center Stage (Galloping Thoroughbred & Stadium right in open air!)
            item {
                val stageInteraction = remember { MutableInteractionSource() }
                val stagePressed by stageInteraction.collectIsPressedAsState()
                val stageScale by animateFloatAsState(
                    targetValue = if (stagePressed) 0.985f else 1f,
                    animationSpec = spring(dampingRatio = 0.45f, stiffness = 480f),
                    label = "stage_tap"
                )
                val featuredHip = state.hippodromes.firstOrNull()
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(292.dp)
                            .scale(stageScale)
                            .clickable(
                                interactionSource = stageInteraction,
                                indication = null,
                                onClick = onShowcaseHop
                            )
                            .testTag("profile_card")
                    ) {
                        // Top-left XP Dial & Top-right Interactive Tap Chip
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 4.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            GlassCard(
                                shape = RoundedCornerShape(50),
                                tintColor = ClaySurfaceTop.copy(alpha = 0.68f),
                                borderAccent = ClayMint.copy(alpha = 0.62f)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Box(modifier = Modifier.size(22.dp), contentAlignment = Alignment.Center) {
                                        Canvas(modifier = Modifier.fillMaxSize()) {
                                            drawArc(
                                                color = Color.White.copy(alpha = 0.22f),
                                                startAngle = -90f,
                                                sweepAngle = 360f,
                                                useCenter = false,
                                                style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                                            )
                                            drawArc(
                                                color = ClayMint,
                                                startAngle = -90f,
                                                sweepAngle = 360f * xpProgress,
                                                useCenter = false,
                                                style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                                            )
                                        }
                                        Text(
                                            text = "${license.level}",
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Black),
                                            color = ClayMint
                                        )
                                    }
                                    Text(
                                        text = "${license.titleTr} • ${profile.totalWins}G/${profile.totalRaces}K",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                        color = Color.White
                                    )
                                }
                            }

                            if (profile.currentStreak > 0) {
                                GlassPill(
                                    text = "${profile.currentStreak} Seri • Dokun ⚡",
                                    color = ClaySunnyGold,
                                    icon = {
                                        Icon(Icons.Default.Whatshot, contentDescription = null, tint = ClaySunnyGold, modifier = Modifier.size(13.dp))
                                    }
                                )
                            } else {
                                GlassPill(
                                    text = "Dokun & Şahlandır ⚡",
                                    color = ClaySunnyGold,
                                    icon = {
                                        Icon(Icons.Default.TouchApp, contentDescription = null, tint = ClaySunnyGold, modifier = Modifier.size(13.dp))
                                    }
                                )
                            }
                        }

                        // Bottom Floating Atmosphere Chips + Featured Arena Tag (no heavy box border!)
                        Column(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                                .background(
                                    Brush.verticalGradient(
                                        0f to Color.Transparent,
                                        0.35f to Color(0x44060D1E),
                                        1f to Color(0xAE060D1E)
                                    ),
                                    shape = RoundedCornerShape(22.dp)
                                )
                                .padding(horizontal = 8.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(
                                        painter = painterResource(R.drawable.ic_game_live_signal),
                                        contentDescription = null,
                                        tint = Color.Unspecified,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = if (featuredHip != null) "${featuredHip.name} • ${state.lobbyShowcaseCond.toWeatherDisplayLabel()}" else "Hipodrom • ${state.lobbyShowcaseCond.toWeatherDisplayLabel()}",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                        color = Color.White
                                    )
                                }
                                Text(
                                    text = if (state.programProvenance.source == DataSourceStatus.DEMO) "DEMO BÜLTEN" else "TJK BÜLTENİ",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp, fontWeight = FontWeight.Black),
                                    color = if (state.programProvenance.source == DataSourceStatus.DEMO) ClaySunnyGold else ClayMint
                                )
                            }

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                val presets = listOf(
                                    "Gece" to LightingMode.NIGHT,
                                    "Gündüz" to LightingMode.DAY,
                                    "Gün Batımı" to LightingMode.SUNSET
                                )
                                presets.forEach { (label, light) ->
                                    val active = state.lobbyShowcaseLighting == light
                                    ClayCard(
                                        shape = RoundedCornerShape(50),
                                        topColor = if (active) ClaySunnyGold else ClaySurfaceTop.copy(alpha = 0.78f),
                                        bottomColor = if (active) ClaySunnyOrange else ClaySurfaceBottom.copy(alpha = 0.88f),
                                        shadowElevation = if (active) 6.dp else 2.dp,
                                        onClick = { onSetLobbyPreview(state.lobbyShowcaseSurface, state.lobbyShowcaseCond, light) }
                                    ) {
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                            color = if (active) NightNavy else Color.White,
                                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp)
                                        )
                                    }
                                }
                                val surfacePresets = listOf(
                                    "Çim" to SurfaceType.CIM,
                                    "Kum" to SurfaceType.KUM,
                                    "Sentetik" to SurfaceType.SENTETIK
                                )
                                surfacePresets.forEach { (label, surf) ->
                                    val active = state.lobbyShowcaseSurface == surf
                                    ClayCard(
                                        shape = RoundedCornerShape(50),
                                        topColor = if (active) ClayMint else ClaySurfaceTop.copy(alpha = 0.72f),
                                        bottomColor = if (active) ClayMintDeep else ClaySurfaceBottom.copy(alpha = 0.82f),
                                        shadowElevation = if (active) 6.dp else 2.dp,
                                        onClick = { onSetLobbyPreview(surf, state.lobbyShowcaseCond, state.lobbyShowcaseLighting) }
                                    ) {
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                            color = if (active) NightNavy else Color(0xFFE2E8F0),
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 3) Single-Hand Thumb Zone: Animated Cushion "KOŞ!" CTA + Multi-Color Clay Game Bubbles
            item {
                ClayCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(30.dp),
                    topColor = ClaySurfaceTop.copy(alpha = 0.90f),
                    bottomColor = ClaySurfaceBottom.copy(alpha = 0.95f),
                    shadowElevation = 14.dp
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        ClayButton(
                            text = if (state.hippodromes.isNotEmpty()) "KOŞ!" else "PROGRAM YÜKLENİYOR",
                            subtitle = if (state.hippodromes.isNotEmpty()) {
                                "${state.hippodromes.size} Hipodrom Hazır • Start Kapısına Geç"
                            } else {
                                "TJK Programı İnceleniyor"
                            },
                            onClick = onEnterRacing,
                            enabled = state.hippodromes.isNotEmpty(),
                            leadingIcon = {
                                Icon(
                                    painter = painterResource(R.drawable.ic_game_play_flag),
                                    contentDescription = null,
                                    tint = Color.Unspecified,
                                    modifier = Modifier.size(30.dp)
                                )
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .scale(if (state.hippodromes.isNotEmpty()) heroPulse else 1f),
                            testTag = "enter_race_button"
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.Top
                        ) {
                            ClayCircleBubble(
                                label = "Kariyer",
                                iconPainter = painterResource(R.drawable.ic_game_trophy),
                                topColor = ClaySunnyGold,
                                bottomColor = ClaySunnyOrange,
                                iconTint = Color.Unspecified,
                                badgeText = if (pendingQuests > 0) "$pendingQuests" else null,
                                onClick = onOpenCareer,
                                testTag = "career_button"
                            )
                            ClayCircleBubble(
                                label = "Antrenman",
                                iconPainter = painterResource(R.drawable.ic_game_jockey_crest),
                                topColor = ClayMint,
                                bottomColor = ClayMintDeep,
                                iconTint = Color.Unspecified,
                                onClick = {
                                    onShowcaseHop()
                                    val firstHip = state.hippodromes.firstOrNull()
                                    if (firstHip != null) {
                                        onSelectHippodromeDirect(firstHip)
                                    } else {
                                        onEnterRacing()
                                    }
                                },
                                testTag = "quick_training_bubble"
                            )
                            ClayCircleBubble(
                                label = "Program",
                                iconPainter = painterResource(R.drawable.ic_game_stadium),
                                topColor = ClayCobalt,
                                bottomColor = ClayCobaltDeep,
                                iconTint = Color.Unspecified,
                                badgeText = if (state.hippodromes.isNotEmpty()) "${state.hippodromes.size}" else null,
                                onClick = {
                                    coroutineScope.launch { listState.animateScrollToItem(3) }
                                },
                                testTag = "scroll_program_bubble"
                            )
                            ClayCircleBubble(
                                label = if (state.programProvenance.source == DataSourceStatus.DEMO) "Canlı TJK" else "Demo Aç",
                                iconPainter = painterResource(R.drawable.ic_game_live_signal),
                                topColor = ClayCoral,
                                bottomColor = ClayCoralDeep,
                                iconTint = Color.Unspecified,
                                onClick = {
                                    if (state.programProvenance.source == DataSourceStatus.DEMO) {
                                        onRefreshProgram()
                                    } else {
                                        onActivateDemo()
                                    }
                                },
                                testTag = "toggle_demo_bubble"
                            )
                        }
                    }
                }
            }

            // 4) Daily TJK Program Header + Date Picker
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.ic_game_stadium),
                                contentDescription = null,
                                tint = Color.Unspecified,
                                modifier = Modifier.size(22.dp)
                            )
                            Text(
                                text = "GÜNÜN YARIŞ PROGRAMI",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black),
                                color = Color.White
                            )
                        }
                        GlassPill(
                            text = "${state.hippodromes.size} Pist",
                            color = ClayLavender
                        )
                    }

                    ClayCard(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(22.dp)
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
                                    color = ClaySunnyGold,
                                    fontWeight = FontWeight.Black
                                )
                                Text(
                                    text = "Türkiye Saati Programı",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFFCBD5E1)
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
                                    Icon(Icons.Default.Refresh, contentDescription = "Programı yenile", tint = ClayMint)
                                }
                            }
                        }
                    }

                    ProvenanceBanner(provenance = state.programProvenance)
                }
            }

            // 5) Hippodrome Cards (puffy Claymorphic rows with stadium emblems)
            if (state.isLoadingProgram) {
                item {
                    ClayCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            CircularProgressIndicator(color = ClaySunnyGold, modifier = Modifier.size(22.dp), strokeWidth = 2.5.dp)
                            Spacer(Modifier.width(12.dp))
                            Text("Yarış programı yükleniyor...", style = MaterialTheme.typography.bodyMedium, color = Color.White)
                        }
                    }
                }
            } else if (state.programErrorTr != null || state.hippodromes.isEmpty()) {
                item {
                    ClayCard(
                        modifier = Modifier.fillMaxWidth(),
                        rimColor = CrimsonDanger.copy(alpha = 0.65f)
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
                    val accent = if (hip.isNightRace) ClayCobalt else ClaySunnyGold
                    ClayCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("lobby_hippodrome_${hip.key}"),
                        shape = RoundedCornerShape(22.dp),
                        rimColor = accent.copy(alpha = 0.55f),
                        onClick = { onSelectHippodromeDirect(hip) }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(accent.copy(alpha = 0.22f))
                                    .border(1.2.dp, accent.copy(alpha = 0.60f), RoundedCornerShape(14.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    painter = painterResource(R.drawable.ic_game_stadium),
                                    contentDescription = hip.name,
                                    tint = Color.Unspecified,
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(hip.name, style = MaterialTheme.typography.titleMedium, color = Color.White, fontWeight = FontWeight.ExtraBold)
                                Text(
                                    text = "${hip.city} • İlk Koşu: ${hip.firstRaceTime.ifBlank { "--:--" }} • ${if (hip.raceCount > 0) "${hip.raceCount} Koşu" else "Aktif"}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFFCBD5E1)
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

            // 6) Compact Last Race Summary
            profile.lastRaceSummary?.let { last ->
                item {
                    ClayCard(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(22.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    painter = painterResource(R.drawable.ic_game_trophy),
                                    contentDescription = null,
                                    tint = Color.Unspecified,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text("SON KOŞU ÖZETİ • ${last.raceName}", style = MaterialTheme.typography.labelLarge, color = ArenaGold, fontWeight = FontWeight.Black)
                            }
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

            item {
                Text(
                    text = "Derbi Arena, gerçek para veya bahis içermeyen bir at yarışı simülasyonu oyunudur.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
                    modifier = Modifier.padding(bottom = 12.dp)
                )
            }
        }
    }
}
