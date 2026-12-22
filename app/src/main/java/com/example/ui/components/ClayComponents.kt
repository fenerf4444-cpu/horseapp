package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import android.graphics.Matrix
import android.graphics.SurfaceTexture
import android.media.MediaPlayer
import android.view.Surface
import android.view.TextureView
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.R
import com.example.ui.theme.ArenaGold
import com.example.ui.theme.ClayCobalt
import com.example.ui.theme.ClayCobaltDeep
import com.example.ui.theme.ClayInnerHighlight
import com.example.ui.theme.ClayInnerShade
import com.example.ui.theme.ClaySunnyGold
import com.example.ui.theme.ClaySunnyOrange
import com.example.ui.theme.ClaySurfaceBottom
import com.example.ui.theme.ClaySurfaceTop
import com.example.ui.theme.NightNavy
import kotlinx.coroutines.delay

/**
 * Tactile Claymorphism puffy 3D surface with outer soft drop shadow, inner specular highlight rim,
 * bottom cushion bevel, and optional bouncy spring press feedback.
 */
@Composable
fun ClayCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(24.dp),
    topColor: Color = ClaySurfaceTop.copy(alpha = 0.90f),
    bottomColor: Color = ClaySurfaceBottom.copy(alpha = 0.94f),
    rimColor: Color = ClayInnerHighlight,
    shadowElevation: Dp = 10.dp,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (isPressed) 0.955f else 1f,
        animationSpec = spring(dampingRatio = 0.42f, stiffness = 540f),
        label = "clay_card_scale"
    )

    val cardModifier = modifier
        .scale(pressScale)
        .shadow(
            elevation = shadowElevation,
            shape = shape,
            ambientColor = Color(0xFF020612),
            spotColor = Color(0xAA020612)
        )
        .clip(shape)
        .background(Brush.verticalGradient(listOf(topColor, bottomColor)))
        .drawBehind {
            // Top puffy specular gloss highlight + bottom inner clay lip
            val w = size.width
            val h = size.height
            drawRoundRect(
                brush = Brush.verticalGradient(
                    0f to Color.White.copy(alpha = 0.22f),
                    0.28f to Color.Transparent,
                    0.78f to Color.Transparent,
                    1f to ClayInnerShade
                ),
                cornerRadius = CornerRadius(24.dp.toPx(), 24.dp.toPx())
            )
            drawLine(
                color = Color.White.copy(alpha = 0.24f),
                start = Offset(w * 0.14f, 2.dp.toPx()),
                end = Offset(w * 0.86f, 2.dp.toPx()),
                strokeWidth = 2.dp.toPx()
            )
            drawLine(
                color = Color.Black.copy(alpha = 0.28f),
                start = Offset(w * 0.10f, h - 2.dp.toPx()),
                end = Offset(w * 0.90f, h - 2.dp.toPx()),
                strokeWidth = 3.dp.toPx()
            )
        }
        .border(1.3.dp, rimColor, shape)
        .let { base ->
            if (onClick != null) {
                base.clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    onClick = onClick
                )
            } else base
        }

    Box(modifier = cardModifier, content = content)
}

/**
 * Big cushion-style Claymorphism button ("KOŞ!", "YARIŞA GİR", etc.) with bouncy spring squash-and-stretch,
 * upper silicone highlight reflection, and chunky 3D bottom lip.
 */
@Composable
fun ClayButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    enabled: Boolean = true,
    topColor: Color = ClaySunnyGold,
    bottomColor: Color = ClaySunnyOrange,
    contentColor: Color = NightNavy,
    leadingIcon: (@Composable () -> Unit)? = null,
    testTag: String = ""
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.93f else 1f,
        animationSpec = spring(dampingRatio = 0.38f, stiffness = 560f),
        label = "clay_btn_bounce"
    )
    val shape = RoundedCornerShape(28.dp)
    val gradTop = if (enabled) topColor else Color(0xFF475569)
    val gradBot = if (enabled) bottomColor else Color(0xFF1E293B)

    Box(
        modifier = modifier
            .let { if (testTag.isNotEmpty()) it.testTag(testTag) else it }
            .scale(scale)
            .defaultMinSize(minHeight = 62.dp)
            .shadow(
                elevation = if (isPressed) 4.dp else 14.dp,
                shape = shape,
                ambientColor = gradBot,
                spotColor = gradBot
            )
            .clip(shape)
            .background(Brush.verticalGradient(listOf(gradTop, gradBot)))
            .drawBehind {
                // Glossy clay top bubble highlight + thick dark bottom cushion lip
                val w = size.width
                val h = size.height
                drawRoundRect(
                    color = Color.White.copy(alpha = if (enabled) 0.30f else 0.10f),
                    topLeft = Offset(w * 0.08f, 4.dp.toPx()),
                    size = Size(w * 0.84f, h * 0.34f),
                    cornerRadius = CornerRadius(20.dp.toPx(), 20.dp.toPx())
                )
                drawRoundRect(
                    color = Color.Black.copy(alpha = 0.24f),
                    topLeft = Offset(0f, h - 7.dp.toPx()),
                    size = Size(w, 7.dp.toPx()),
                    cornerRadius = CornerRadius(12.dp.toPx(), 12.dp.toPx())
                )
            }
            .border(1.6.dp, Color.White.copy(alpha = if (enabled) 0.55f else 0.18f), shape)
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
            .padding(horizontal = 22.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (leadingIcon != null) leadingIcon()
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = text,
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontWeight = FontWeight.Black,
                        letterSpacing = 0.9.sp
                    ),
                    color = if (enabled) contentColor else Color(0xFF94A3B8),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = if (enabled) contentColor.copy(alpha = 0.82f) else Color(0xFF94A3B8),
                        maxLines = 1
                    )
                }
            }
        }
    }
}

/**
 * Circular Claymorphism training / action bubble flanking the bottom thumb dock.
 */
@Composable
fun ClayCircleBubble(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    iconVector: ImageVector? = null,
    iconPainter: Painter? = null,
    topColor: Color = ClayCobalt,
    bottomColor: Color = ClayCobaltDeep,
    iconTint: Color = Color.White,
    badgeText: String? = null,
    size: Dp = 58.dp,
    testTag: String = ""
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.88f else 1f,
        animationSpec = spring(dampingRatio = 0.36f, stiffness = 560f),
        label = "clay_bubble_scale"
    )

    Column(
        modifier = modifier
            .let { if (testTag.isNotEmpty()) it.testTag(testTag) else it }
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            ),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(
            modifier = Modifier.scale(scale),
            contentAlignment = Alignment.TopEnd
        ) {
            Box(
                modifier = Modifier
                    .size(size)
                    .shadow(
                        elevation = if (isPressed) 3.dp else 10.dp,
                        shape = CircleShape,
                        ambientColor = bottomColor,
                        spotColor = bottomColor
                    )
                    .clip(CircleShape)
                    .background(Brush.verticalGradient(listOf(topColor, bottomColor)))
                    .drawBehind {
                        drawOval(
                            color = Color.White.copy(alpha = 0.36f),
                            topLeft = Offset(this.size.width * 0.20f, this.size.height * 0.08f),
                            size = Size(this.size.width * 0.60f, this.size.height * 0.28f)
                        )
                        drawArc(
                            color = Color.Black.copy(alpha = 0.26f),
                            startAngle = 20f,
                            sweepAngle = 140f,
                            useCenter = false,
                            style = Stroke(width = 4.dp.toPx())
                        )
                    }
                    .border(1.5.dp, Color.White.copy(alpha = 0.55f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                if (iconVector != null) {
                    Icon(
                        imageVector = iconVector,
                        contentDescription = label,
                        tint = iconTint,
                        modifier = Modifier.size(size * 0.46f)
                    )
                } else if (iconPainter != null) {
                    Icon(
                        painter = iconPainter,
                        contentDescription = label,
                        tint = iconTint,
                        modifier = Modifier.size(if (iconTint == Color.Unspecified) size * 0.58f else size * 0.48f)
                    )
                }
            }

            if (!badgeText.isNullOrBlank()) {
                Box(
                    modifier = Modifier
                        .offset(x = 2.dp, y = (-2).dp)
                        .clip(CircleShape)
                        .background(Brush.verticalGradient(listOf(ClaySunnyGold, ClaySunnyOrange)))
                        .border(1.2.dp, Color.White, CircleShape)
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = badgeText,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Black),
                        color = NightNavy
                    )
                }
            }
        }

        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp, fontWeight = FontWeight.ExtraBold),
            color = Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
    }
}

/**
 * Full-screen 9:16 launch animation video (R.raw.intro_derbi) with safe crest fallback,
 * auto-dismiss on completion, and a skippable Claymorphism CTA.
 */
@Composable
fun ClayLaunchSplashOverlay(
    visible: Boolean,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var crestPopped by remember { mutableStateOf(false) }
    var videoPlaying by remember { mutableStateOf(false) }
    var videoFailed by remember { mutableStateOf(false) }
    var playerRef by remember { mutableStateOf<MediaPlayer?>(null) }
    var dismissed by remember(visible) { mutableStateOf(false) }

    val triggerDismiss = {
        if (!dismissed) {
            dismissed = true
            runCatching { playerRef?.stop() }
            onDismiss()
        }
    }

    BackHandler(enabled = visible) {
        triggerDismiss()
    }

    LaunchedEffect(visible, videoFailed) {
        if (visible) {
            crestPopped = true
            delay(if (videoFailed) 1900L else 11200L)
            triggerDismiss()
        }
    }

    DisposableEffect(visible) {
        onDispose {
            runCatching {
                playerRef?.stop()
                playerRef?.release()
            }
            playerRef = null
        }
    }

    val emblemScale by animateFloatAsState(
        targetValue = if (crestPopped) 1f else 0.55f,
        animationSpec = spring(dampingRatio = 0.48f, stiffness = 260f),
        label = "splash_crest_pop"
    )
    val pulse by rememberInfiniteTransition(label = "splash_halo").animateFloat(
        initialValue = 0.92f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(750, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "halo_scale"
    )

    AnimatedVisibility(
        visible = visible,
        exit = fadeOut(animationSpec = tween(320))
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            Color(0xFF1A2D5C),
                            Color(0xFF0A142D),
                            Color(0xFF040814)
                        )
                    )
                )
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = triggerDismiss
                )
                .testTag("launch_splash_overlay"),
            contentAlignment = Alignment.Center
        ) {
            // 1) Hardware-accelerated portrait intro animation video (center-cropped edge-to-edge)
            if (!videoFailed) {
                AndroidView(
                    modifier = Modifier.fillMaxSize(),
                    factory = { ctx ->
                        TextureView(ctx).apply {
                            isOpaque = false
                            surfaceTextureListener = object : TextureView.SurfaceTextureListener {
                                var boundSurface: Surface? = null

                                override fun onSurfaceTextureAvailable(
                                    surfaceTex: SurfaceTexture,
                                    viewW: Int,
                                    viewH: Int
                                ) {
                                    runCatching {
                                        val afd = context.resources.openRawResourceFd(R.raw.intro_derbi)
                                        val surface = Surface(surfaceTex).also { boundSurface = it }
                                        val mp = MediaPlayer().apply {
                                            setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
                                            afd.close()
                                            setSurface(surface)
                                            isLooping = false
                                            setOnVideoSizeChangedListener { _, vw, vh ->
                                                if (vw > 0 && vh > 0 && viewW > 0 && viewH > 0) {
                                                    val viewRatio = viewW.toFloat() / viewH.toFloat()
                                                    val videoRatio = vw.toFloat() / vh.toFloat()
                                                    val scaleX: Float
                                                    val scaleY: Float
                                                    if (videoRatio > viewRatio) {
                                                        scaleX = videoRatio / viewRatio
                                                        scaleY = 1f
                                                    } else {
                                                        scaleX = 1f
                                                        scaleY = viewRatio / videoRatio
                                                    }
                                                    val matrix = Matrix()
                                                    matrix.setScale(scaleX, scaleY, viewW * 0.5f, viewH * 0.5f)
                                                    setTransform(matrix)
                                                }
                                            }
                                            setOnPreparedListener { readyMp ->
                                                videoPlaying = true
                                                readyMp.start()
                                            }
                                            setOnCompletionListener {
                                                triggerDismiss()
                                            }
                                            setOnErrorListener { _, _, _ ->
                                                videoFailed = true
                                                true
                                            }
                                            prepareAsync()
                                        }
                                        playerRef = mp
                                    }.onFailure {
                                        videoFailed = true
                                    }
                                }

                                override fun onSurfaceTextureSizeChanged(
                                    surfaceTex: SurfaceTexture,
                                    viewW: Int,
                                    viewH: Int
                                ) {
                                    val mp = playerRef ?: return
                                    val vw = mp.videoWidth
                                    val vh = mp.videoHeight
                                    if (vw > 0 && vh > 0 && viewW > 0 && viewH > 0) {
                                        val viewRatio = viewW.toFloat() / viewH.toFloat()
                                        val videoRatio = vw.toFloat() / vh.toFloat()
                                        val scaleX = if (videoRatio > viewRatio) videoRatio / viewRatio else 1f
                                        val scaleY = if (videoRatio > viewRatio) 1f else viewRatio / videoRatio
                                        val matrix = Matrix()
                                        matrix.setScale(scaleX, scaleY, viewW * 0.5f, viewH * 0.5f)
                                        setTransform(matrix)
                                    }
                                }

                                override fun onSurfaceTextureDestroyed(surfaceTex: SurfaceTexture): Boolean {
                                    runCatching {
                                        playerRef?.stop()
                                        playerRef?.release()
                                    }
                                    playerRef = null
                                    runCatching { boundSurface?.release() }
                                    boundSurface = null
                                    return true
                                }

                                override fun onSurfaceTextureUpdated(surfaceTex: SurfaceTexture) = Unit
                            }
                        }
                    }
                )
            }

            // 2) Fallback crest shown while decoder warms up or if device lacks hardware codec
            if (!videoPlaying || videoFailed) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(18.dp),
                    modifier = Modifier.padding(horizontal = 24.dp)
                ) {
                    Box(
                        modifier = Modifier.size(240.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize().scale(pulse)) {
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(
                                        ArenaGold.copy(alpha = 0.45f),
                                        Color.Transparent
                                    )
                                )
                            )
                        }
                        Image(
                            painter = painterResource(R.drawable.img_derbi_launch_logo_1796631273706),
                            contentDescription = "Derbi Arena Şampiyon Safkan Logosu",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .size(220.dp)
                                .scale(emblemScale)
                                .clip(CircleShape)
                                .border(2.5.dp, ArenaGold.copy(alpha = 0.72f), CircleShape)
                        )
                    }

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "DERBİ ARENA",
                            style = MaterialTheme.typography.displaySmall.copy(
                                fontWeight = FontWeight.Black,
                                letterSpacing = 2.sp
                            ),
                            color = ClaySunnyGold
                        )
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(Color(0x4434F5B1))
                                .border(1.2.dp, Color(0x8834F5B1), RoundedCornerShape(50))
                                .padding(horizontal = 16.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = "GERÇEKÇİ 3B AT YARIŞI & TJK VERİLERİ",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                                color = Color(0xFF34F5B1)
                            )
                        }
                    }
                }
            }

            // 3) Subtle bottom skip pill + top brand badge over intro video
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(horizontal = 18.dp, vertical = 14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .clip(RoundedCornerShape(50))
                        .background(Color(0x99060D1E))
                        .border(1.dp, ArenaGold.copy(alpha = 0.55f), RoundedCornerShape(50))
                        .padding(horizontal = 14.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = "DERBİ ARENA • SAFKAN ŞAMPİYONASI",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Black,
                            letterSpacing = 0.8.sp
                        ),
                        color = ClaySunnyGold
                    )
                }

                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .defaultMinSize(minWidth = 96.dp, minHeight = 48.dp)
                        .shadow(10.dp, RoundedCornerShape(50))
                        .clip(RoundedCornerShape(50))
                        .background(Brush.verticalGradient(listOf(ClaySunnyGold, ClaySunnyOrange)))
                        .border(1.5.dp, Color.White.copy(alpha = 0.65f), RoundedCornerShape(50))
                        .clickable(onClick = triggerDismiss)
                        .testTag("splash_skip_button")
                        .padding(horizontal = 18.dp, vertical = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "ATLA ▶",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Black),
                        color = NightNavy
                    )
                }
            }
        }
    }
}
