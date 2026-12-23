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
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SportsScore
import androidx.compose.material.icons.rounded.Stadium
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.WbTwilight
import androidx.compose.material.icons.rounded.Whatshot
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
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
import com.example.ui.components.FintechMetricItem
import com.example.ui.components.FintechSymmetricRow
import com.example.ui.components.GlassPill
import com.example.ui.components.GlassPrimaryButton
import com.example.ui.components.ProvenanceBanner
import com.example.ui.components.toWeatherDisplayLabel
import com.example.ui.theme.ArenaGold
import com.example.ui.theme.ClayMint
import com.example.ui.theme.ClaySunnyGold
import com.example.ui.theme.CrimsonDanger
import com.example.ui.theme.EmeraldOk
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.NeonCyan
import com.example.viewmodel.DerbiUiState
import kotlinx.coroutines.launch

private val ObsidianCardTop = Color(0xEC0E1729)
private val ObsidianCardBottom = Color(0xF5070C17)
private val ObsidianTileBg = Color(0xCC152138)
private val ObsidianTrackBg = Color(0xD9080F1E)
private val GoldHairline = Color(0x52F5C451)
private val SubtleHairline = Color(0x22FFFFFF)
private val EspressoInk = Color(0xFF1A1104)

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
        targetValue = 1.015f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "play_cta_scale"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    0.00f to Color(0x66060C19),
                    0.18f to Color.Transparent,
                    0.46f to Color.Transparent,
                    0.62f to Color(0x88060B16),
                    1.00f to Color(0xE6050914)
                )
            )
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .widthIn(max = 640.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // 1) Sleek Championship Top Bar
            item {
                ObsidianDeckCard(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 20.dp,
                    borderColor = GoldHairline.copy(alpha = 0.42f)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 10.dp, end = 6.dp, top = 7.dp, bottom = 7.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(42.dp)
                                    .shadow(6.dp, CircleShape, ambientColor = ArenaGold, spotColor = ArenaGold)
                                    .clip(CircleShape)
                                    .background(Brush.verticalGradient(listOf(ArenaGold, Color(0xFFB8790E))))
                                    .border(1.5.dp, Color.White.copy(alpha = 0.55f), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Image(
                                    painter = painterResource(R.drawable.img_derbi_launch_logo_1796631273706),
                                    contentDescription = "Derbi Arena Amblemi",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(39.dp)
                                        .clip(CircleShape)
                                )
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                                Text(
                                    text = "DERBİ ARENA",
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontWeight = FontWeight.Black,
                                        letterSpacing = 1.1.sp,
                                        fontSize = 15.sp
                                    ),
                                    color = ArenaGold,
                                    maxLines = 1
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = state.settings.jockeyNickname,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 11.sp
                                        ),
                                        color = Color(0xFFE2E8F0),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(EmeraldOk.copy(alpha = 0.18f))
                                            .border(0.8.dp, EmeraldOk.copy(alpha = 0.55f), RoundedCornerShape(6.dp))
                                            .padding(horizontal = 5.dp, vertical = 1.dp)
                                    ) {
                                        Text(
                                            text = "Sv.${license.level}",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontSize = 9.5.sp,
                                                fontWeight = FontWeight.ExtraBold
                                            ),
                                            color = Color(0xFF6EE7B7),
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // Sleek PTS Gold Chip
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color(0xE01A1405))
                                    .border(1.dp, ArenaGold.copy(alpha = 0.55f), RoundedCornerShape(12.dp))
                                    .padding(horizontal = 9.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    painter = painterResource(R.drawable.ic_game_coin_pts),
                                    contentDescription = "Puan",
                                    tint = Color.Unspecified,
                                    modifier = Modifier.size(16.dp)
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

                            AudioHudControl(
                                isMuted = isMuted,
                                masterVolume = state.settings.masterVolume,
                                onToggleMute = onToggleMute,
                                onVolumeChange = onVolumeChange
                            )

                            IconButton(
                                onClick = onOpenSettings,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color(0xCC121D33))
                                    .border(1.dp, SubtleHairline, RoundedCornerShape(12.dp))
                                    .testTag("settings_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Settings,
                                    contentDescription = "Ayarlar",
                                    tint = Color(0xFFE2E8F0),
                                    modifier = Modifier.size(21.dp)
                                )
                            }
                        }
                    }
                }
            }

            // 2) Clean Unobstructed 3D Horse Showcase Stage
            item {
                val stageInteraction = remember { MutableInteractionSource() }
                val stagePressed by stageInteraction.collectIsPressedAsState()
                val stageScale by animateFloatAsState(
                    targetValue = if (stagePressed) 0.99f else 1f,
                    animationSpec = spring(dampingRatio = 0.55f, stiffness = 460f),
                    label = "stage_tap"
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(262.dp)
                        .scale(stageScale)
                        .clickable(
                            interactionSource = stageInteraction,
                            indication = null,
                            onClick = onShowcaseHop
                        )
                        .testTag("profile_card")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .align(Alignment.TopCenter),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Crisp dark XP ring pill
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(Color(0xD80A1324))
                                .border(1.dp, SubtleHairline, RoundedCornerShape(50))
                                .padding(start = 6.dp, end = 12.dp, top = 5.dp, bottom = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            Box(modifier = Modifier.size(22.dp), contentAlignment = Alignment.Center) {
                                Canvas(modifier = Modifier.fillMaxSize()) {
                                    drawArc(
                                        color = Color.White.copy(alpha = 0.18f),
                                        startAngle = -90f,
                                        sweepAngle = 360f,
                                        useCenter = false,
                                        style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round)
                                    )
                                    drawArc(
                                        color = ClayMint,
                                        startAngle = -90f,
                                        sweepAngle = 360f * xpProgress,
                                        useCenter = false,
                                        style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round)
                                    )
                                }
                                Text(
                                    text = "${license.level}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Black),
                                    color = ClayMint
                                )
                            }
                            Text(
                                text = "${license.titleTr} • ${profile.totalWins}G / ${profile.totalRaces}K",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = Color.White
                            )
                        }

                        // High-contrast interactive showcase chip
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(Color(0xDC0B1324))
                                .border(1.dp, ArenaGold.copy(alpha = 0.65f), RoundedCornerShape(50))
                                .padding(horizontal = 11.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = if (profile.currentStreak > 0) Icons.Rounded.Whatshot else Icons.Rounded.TouchApp,
                                contentDescription = null,
                                tint = ArenaGold,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = if (profile.currentStreak > 0) "${profile.currentStreak} Seri • Dokun" else "Dokun & Şahlandır",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = ArenaGold
                            )
                        }
                    }
                }
            }

            // 3) Unified Premium Command Deck (Venue Status + Segmented Selectors + Gold KOŞ! CTA + 4 Quick Tiles)
            item {
                val featuredHip = state.hippodromes.firstOrNull()
                val isDemo = state.programProvenance.source == DataSourceStatus.DEMO
                ObsidianDeckCard(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 26.dp,
                    borderColor = GoldHairline
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // Active venue & bulletin badge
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
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(if (isDemo) ArenaGold else EmeraldOk)
                                )
                                Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                                    Text(
                                        text = featuredHip?.name ?: "Hipodrom Seçimi",
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                                        color = Color.White,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${state.lobbyShowcaseCond.toWeatherDisplayLabel()} • ${state.lobbyShowcaseSurface.labelTr} Pist",
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                                        color = Color(0xFF94A3B8),
                                        maxLines = 1
                                    )
                                }
                            }
                            Spacer(Modifier.width(8.dp))
                            GlassPill(
                                text = if (isDemo) "DEMO BÜLTEN" else "TJK BÜLTENİ",
                                color = if (isDemo) ArenaGold else Color(0xFF6EE7B7)
                            )
                        }

                        // Clean Segmented Selectors (Atmosphere & Surface)
                        Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                            SegmentedOptionRow(
                                options = listOf(
                                    SegmentedChoice("Gece", Icons.Rounded.NightsStay, state.lobbyShowcaseLighting == LightingMode.NIGHT) {
                                        onSetLobbyPreview(state.lobbyShowcaseSurface, state.lobbyShowcaseCond, LightingMode.NIGHT)
                                    },
                                    SegmentedChoice("Gündüz", Icons.Rounded.WbSunny, state.lobbyShowcaseLighting == LightingMode.DAY) {
                                        onSetLobbyPreview(state.lobbyShowcaseSurface, state.lobbyShowcaseCond, LightingMode.DAY)
                                    },
                                    SegmentedChoice("Gün Batımı", Icons.Rounded.WbTwilight, state.lobbyShowcaseLighting == LightingMode.SUNSET) {
                                        onSetLobbyPreview(state.lobbyShowcaseSurface, state.lobbyShowcaseCond, LightingMode.SUNSET)
                                    }
                                ),
                                activeStart = Color(0xFFF6C958),
                                activeEnd = Color(0xFFDC8D1A),
                                activeInk = EspressoInk
                            )
                            SegmentedOptionRow(
                                options = listOf(
                                    SegmentedChoice("Çim", Icons.Rounded.Layers, state.lobbyShowcaseSurface == SurfaceType.CIM) {
                                        onSetLobbyPreview(SurfaceType.CIM, state.lobbyShowcaseCond, state.lobbyShowcaseLighting)
                                    },
                                    SegmentedChoice("Kum", Icons.Rounded.Layers, state.lobbyShowcaseSurface == SurfaceType.KUM) {
                                        onSetLobbyPreview(SurfaceType.KUM, state.lobbyShowcaseCond, state.lobbyShowcaseLighting)
                                    },
                                    SegmentedChoice("Sentetik", Icons.Rounded.Layers, state.lobbyShowcaseSurface == SurfaceType.SENTETIK) {
                                        onSetLobbyPreview(SurfaceType.SENTETIK, state.lobbyShowcaseCond, state.lobbyShowcaseLighting)
                                    }
                                ),
                                activeStart = Color(0xFF34D399),
                                activeEnd = Color(0xFF059669),
                                activeInk = Color(0xFF042217)
                            )
                        }

                        // Refined Championship Primary CTA ("KOŞ!")
                        ChampionshipPlayButton(
                            title = if (state.hippodromes.isNotEmpty()) "KOŞ!" else "PROGRAM YÜKLENİYOR",
                            subtitle = if (state.hippodromes.isNotEmpty()) {
                                "${state.hippodromes.size} hipodrom hazır • Start kapısına geç"
                            } else {
                                "Günlük yarış programı hazırlanıyor"
                            },
                            enabled = state.hippodromes.isNotEmpty(),
                            onClick = onEnterRacing,
                            modifier = Modifier
                                .fillMaxWidth()
                                .scale(if (state.hippodromes.isNotEmpty()) heroPulse else 1f)
                                .testTag("enter_race_button")
                        )

                        // Cohesive 4-Tile Quick Action Dock
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            MenuActionTile(
                                label = "Kariyer",
                                icon = Icons.Rounded.EmojiEvents,
                                accent = ArenaGold,
                                badgeText = if (pendingQuests > 0) "$pendingQuests" else null,
                                onClick = onOpenCareer,
                                testTag = "career_button",
                                modifier = Modifier.weight(1f)
                            )
                            MenuActionTile(
                                label = "Antrenman",
                                icon = Icons.Rounded.Flag,
                                accent = Color(0xFF34D399),
                                onClick = {
                                    onShowcaseHop()
                                    val firstHip = state.hippodromes.firstOrNull()
                                    if (firstHip != null) {
                                        onSelectHippodromeDirect(firstHip)
                                    } else {
                                        onEnterRacing()
                                    }
                                },
                                testTag = "quick_training_bubble",
                                modifier = Modifier.weight(1f)
                            )
                            MenuActionTile(
                                label = "Program",
                                icon = Icons.Rounded.Stadium,
                                accent = NeonCyan,
                                badgeText = if (state.hippodromes.isNotEmpty()) "${state.hippodromes.size}" else null,
                                onClick = {
                                    coroutineScope.launch { listState.animateScrollToItem(4) }
                                },
                                testTag = "scroll_program_bubble",
                                modifier = Modifier.weight(1f)
                            )
                            MenuActionTile(
                                label = if (isDemo) "Canlı TJK" else "Demo Aç",
                                icon = Icons.Rounded.Science,
                                accent = Color(0xFFFB923C),
                                onClick = {
                                    if (isDemo) onRefreshProgram() else onActivateDemo()
                                },
                                testTag = "toggle_demo_bubble",
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            // 4) Weekly Cup & Stable Summary Bar
            item {
                val cup = profile.weeklyCup
                val cupSurface = SurfaceType.entries.firstOrNull { it.name == cup.targetSurfaceName }?.labelTr ?: "Tüm Pistler"
                val readyCupGoals = cup.goals.count { it.progress >= it.target && !it.claimed }
                val totalStableLvl = profile.stableUpgradeLevels.values.sum()
                ObsidianDeckCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("lobby_weekly_cup_card"),
                    cornerRadius = 20.dp,
                    borderColor = ArenaGold.copy(alpha = 0.42f),
                    onClick = onOpenCareer
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(ArenaGold.copy(alpha = 0.16f))
                                    .border(1.dp, ArenaGold.copy(alpha = 0.45f), RoundedCornerShape(12.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.EmojiEvents,
                                    contentDescription = "Haftalık Kupa",
                                    tint = ArenaGold,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = "Haftalık Kupa • ${cup.cupPoints} puan",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                    color = ArenaGold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "$cupSurface ${cup.targetDistanceMin}m+ • Ahır Sv.$totalStableLvl/12",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFFCBD5E1),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            GlassPill(
                                text = if (readyCupGoals > 0) "$readyCupGoals Ödül" else "Aç",
                                color = if (readyCupGoals > 0) Color(0xFF6EE7B7) else NeonCyan
                            )
                            Icon(
                                Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                contentDescription = null,
                                tint = ArenaGold
                            )
                        }
                    }
                }
            }

            // 5) Daily TJK Program Header + Date Picker + Live Status
            item {
                ObsidianDeckCard(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 22.dp,
                    borderColor = SubtleHairline
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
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
                                    imageVector = Icons.Rounded.CalendarMonth,
                                    contentDescription = null,
                                    tint = ArenaGold,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = "GÜNÜN YARIŞ PROGRAMI",
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontWeight = FontWeight.Black,
                                        letterSpacing = 0.6.sp
                                    ),
                                    color = Color.White
                                )
                            }
                            GlassPill(
                                text = "${state.hippodromes.size} Pist",
                                color = ArenaGold
                            )
                        }

                        // Date Stepper Track
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(ObsidianTrackBg)
                                .border(1.dp, SubtleHairline, RoundedCornerShape(14.dp))
                                .padding(horizontal = 4.dp, vertical = 2.dp),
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
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontFamily = JetBrainsMonoFamily,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    color = ArenaGold
                                )
                                Text(
                                    text = "Türkiye Saati Programı",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                    color = Color(0xFF94A3B8)
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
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
                                    Icon(Icons.Rounded.Refresh, contentDescription = "Programı yenile", tint = Color(0xFF6EE7B7))
                                }
                            }
                        }

                        ProvenanceBanner(provenance = state.programProvenance)
                    }
                }
            }

            // 6) Hippodrome List
            if (state.isLoadingProgram) {
                item {
                    ObsidianDeckCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 20.dp) {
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
                    ObsidianDeckCard(
                        modifier = Modifier.fillMaxWidth(),
                        cornerRadius = 20.dp,
                        borderColor = CrimsonDanger.copy(alpha = 0.65f)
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
                    ObsidianDeckCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("lobby_hippodrome_${hip.key}"),
                        cornerRadius = 18.dp,
                        borderColor = accent.copy(alpha = 0.34f),
                        onClick = { onSelectHippodromeDirect(hip) }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 13.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(accent.copy(alpha = 0.14f))
                                    .border(1.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(12.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Stadium,
                                    contentDescription = hip.name,
                                    tint = accent,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = hip.name,
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 14.5.sp
                                    ),
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${hip.city} • İlk Koşu: ${hip.firstRaceTime.ifBlank { "--:--" }} • ${if (hip.raceCount > 0) "${hip.raceCount} Koşu" else "Aktif"}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                                    color = Color(0xFF94A3B8),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            GlassPill(
                                text = if (hip.isNightRace) "Gece" else "Gündüz",
                                color = accent
                            )
                            Icon(
                                Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                contentDescription = "Seç",
                                tint = accent.copy(alpha = 0.9f),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }

            // 7) Last Race Summary Card
            profile.lastRaceSummary?.let { last ->
                item {
                    ObsidianDeckCard(
                        modifier = Modifier.fillMaxWidth(),
                        cornerRadius = 20.dp,
                        borderColor = GoldHairline.copy(alpha = 0.4f)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(9.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(7.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.EmojiEvents,
                                    contentDescription = null,
                                    tint = ArenaGold,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "SON KOŞU • ${last.raceName}",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Black),
                                    color = ArenaGold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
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
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                    color = Color(0xFF94A3B8),
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 2.dp, bottom = 14.dp)
                )
            }
        }
    }
}

@Composable
private fun ObsidianDeckCard(
    modifier: Modifier = Modifier,
    cornerRadius: androidx.compose.ui.unit.Dp = 22.dp,
    borderColor: Color = SubtleHairline,
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    val shape = RoundedCornerShape(cornerRadius)
    val base = modifier
        .shadow(elevation = 10.dp, shape = shape, ambientColor = Color(0x99000000), spotColor = Color(0xAA000000))
        .clip(shape)
        .background(Brush.verticalGradient(listOf(ObsidianCardTop, ObsidianCardBottom)))
        .border(1.dp, borderColor, shape)
    val finalModifier = if (onClick != null) {
        base.clickable(onClick = onClick)
    } else {
        base
    }
    Box(modifier = finalModifier) {
        content()
    }
}

private data class SegmentedChoice(
    val label: String,
    val icon: ImageVector,
    val active: Boolean,
    val onClick: () -> Unit
)

@Composable
private fun SegmentedOptionRow(
    options: List<SegmentedChoice>,
    activeStart: Color,
    activeEnd: Color,
    activeInk: Color
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(ObsidianTrackBg)
            .border(1.dp, SubtleHairline, RoundedCornerShape(14.dp))
            .padding(3.dp),
        horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        options.forEach { opt ->
            val mod = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(11.dp))
                .let { m ->
                    if (opt.active) {
                        m.background(Brush.verticalGradient(listOf(activeStart, activeEnd)))
                    } else {
                        m.background(Color.Transparent)
                    }
                }
                .clickable(onClick = opt.onClick)
                .padding(vertical = 10.dp, horizontal = 4.dp)
            Row(
                modifier = mod,
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = opt.icon,
                    contentDescription = null,
                    tint = if (opt.active) activeInk else Color(0xFF94A3B8),
                    modifier = Modifier.size(13.dp)
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    text = opt.label,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = if (opt.active) FontWeight.Black else FontWeight.SemiBold,
                        fontSize = 11.sp
                    ),
                    color = if (opt.active) activeInk else Color(0xFFCBD5E1),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun ChampionshipPlayButton(
    title: String,
    subtitle: String,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.98f else 1f,
        animationSpec = spring(dampingRatio = 0.5f, stiffness = 500f),
        label = "play_press"
    )
    val shape = RoundedCornerShape(18.dp)
    val bgBrush = if (enabled) {
        Brush.verticalGradient(listOf(Color(0xFFF9D976), Color(0xFFF1B836), Color(0xFFD68910)))
    } else {
        Brush.verticalGradient(listOf(Color(0xFF334155), Color(0xFF1E293B)))
    }
    Box(
        modifier = modifier
            .scale(scale)
            .shadow(
                elevation = if (enabled) 12.dp else 2.dp,
                shape = shape,
                ambientColor = if (enabled) ArenaGold else Color.Black,
                spotColor = if (enabled) Color(0xFFD97706) else Color.Black
            )
            .clip(shape)
            .background(bgBrush)
            .border(
                width = 1.2.dp,
                brush = Brush.verticalGradient(
                    listOf(Color.White.copy(alpha = if (enabled) 0.72f else 0.25f), Color.Black.copy(alpha = 0.22f))
                ),
                shape = shape
            )
            .clickable(
                interactionSource = interaction,
                indication = LocalIndication.current,
                enabled = enabled,
                onClick = onClick
            )
            .padding(horizontal = 16.dp, vertical = 14.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(if (enabled) EspressoInk.copy(alpha = 0.14f) else Color.White.copy(alpha = 0.08f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.SportsScore,
                    contentDescription = null,
                    tint = if (enabled) EspressoInk else Color(0xFF94A3B8),
                    modifier = Modifier.size(23.dp)
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(horizontalAlignment = Alignment.Start) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontWeight = FontWeight.Black,
                        letterSpacing = 1.0.sp,
                        fontSize = 20.sp
                    ),
                    color = if (enabled) EspressoInk else Color(0xFFCBD5E1),
                    maxLines = 1
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 11.sp
                    ),
                    color = if (enabled) EspressoInk.copy(alpha = 0.78f) else Color(0xFF94A3B8),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun MenuActionTile(
    label: String,
    icon: ImageVector,
    accent: Color,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier,
    badgeText: String? = null
) {
    val shape = RoundedCornerShape(16.dp)
    Box(
        modifier = modifier
            .testTag(testTag),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(ObsidianTileBg)
                .border(1.dp, accent.copy(alpha = 0.28f), shape)
                .clickable(onClick = onClick)
                .padding(vertical = 11.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(accent.copy(alpha = 0.16f))
                    .border(1.dp, accent.copy(alpha = 0.42f), RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = accent,
                    modifier = Modifier.size(21.dp)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.5.sp
                ),
                color = Color(0xFFE2E8F0),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (badgeText != null) {
            Surface(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = (-4).dp, y = 4.dp),
                shape = RoundedCornerShape(50),
                color = accent,
                shadowElevation = 3.dp
            ) {
                Text(
                    text = badgeText,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Black
                    ),
                    color = EspressoInk,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                )
            }
        }
    }
}
