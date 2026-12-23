package com.example.ui.arena

import android.annotation.SuppressLint
import android.graphics.Color as AndroidColor
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import java.io.IOException
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.viewinterop.AndroidView
import kotlinx.coroutines.delay
import com.example.data.TjkDemoFixtures
import com.example.domain.LightingMode
import com.example.domain.SurfaceType
import com.example.domain.TrackCondition
import com.example.simulation.OvalTrack
import com.example.simulation.SimulationSnapshot
import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.sin

enum class ArenaCameraMode(val labelTr: String) {
    LOBBY_AMBIENT("Vitrin"),
    START_GATE("Start Kapısı"),
    CHASE("Yakın Takip"),
    CHASE_WIDE("Üst Geniş"),
    TV_BROADCAST("TV Geniş"),
    JOCKEY_FPV("Kask"),
    HELICAM("Geniş Dron"),
    ORBIT_360("360°"),
    HERO_FINAL_200("Son 100m"),
    PHOTO_FINISH("Fotofiniş"),
    PODIUM("Podyum")
}

/**
 * Hardware-accelerated Three.js r160.0 WebGL2 3D Arena Bridge.
 * Hosts `assets/arena3d.html` inside a Compose AndroidView, wrapped by Haze `hazeSource`
 * so the live 3D hippodrome, horses, floodlights, and dust particles blur cleanly behind Glassmorphism HUD cards.
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun Arena3DWebView(
    snapshot: SimulationSnapshot?,
    surfaceType: SurfaceType,
    trackCondition: TrackCondition,
    lightingMode: LightingMode,
    cameraMode: ArenaCameraMode,
    ambientPhase: Float,
    lowQuality: Boolean,
    reducedMotion: Boolean,
    cinematicFinishCam: Boolean = true,
    collisionPulseTick: Int,
    whipPulseTick: Int,
    showcaseHopTick: Int = 0,
    modifier: Modifier = Modifier,
    previewRace: com.example.domain.Race? = null,
    previewPlayerId: String? = null,
    previewTrackProfile: com.example.domain.RacecourseProfile? = null,
    customCoatHex: String = "",
    customSilkHex: String = "",
    orbitYawRad: Float = 0.68f,
    orbitPitchRad: Float = 0.30f,
    orbitDistanceM: Float = 5.4f,
    orbitAutoRotate: Boolean = false,
    autoTvDirectorEnabled: Boolean = false
) {
    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    var mountWebView by remember { mutableStateOf(false) }
    var pageLoaded by remember { mutableStateOf(false) }
    var lastDispatchedCollisionTick by remember { mutableStateOf(-1) }
    var lastDispatchedWhipTick by remember { mutableStateOf(-1) }
    var lastDispatchedHopTick by remember { mutableStateOf(0) }

    // Allow MainActivity's initial WindowManager SurfaceSyncGroup transaction to commit cleanly
    // before initializing the Chromium WebView process and WebGL2 surface.
    LaunchedEffect(Unit) {
        withFrameNanos {}
        withFrameNanos {}
        delay(90L)
        mountWebView = true
    }

    val demoShowcaseRunners = remember {
        TjkDemoFixtures.buildDemoProgram("2026-12-03").first().races.first().activeRunners.take(6)
    }
    val showcaseTrack = remember(previewTrackProfile) {
        if (previewTrackProfile != null) {
            OvalTrack.fromProfile(previewTrackProfile)
        } else {
            OvalTrack(straightL = 420f, turnR = 125f, widthW = 24f, finishS = 357f)
        }
    }

    val backdropGradient = when (lightingMode) {
        LightingMode.DAY -> Brush.verticalGradient(
            listOf(Color(0xFF1D4ED8), Color(0xFF60A5FA), Color(0xFF2E6F40))
        )
        LightingMode.SUNSET -> Brush.verticalGradient(
            listOf(Color(0xFF2E1065), Color(0xFF9A3412), Color(0xFF2E2228))
        )
        LightingMode.NIGHT -> Brush.verticalGradient(
            listOf(Color(0xFF0A1936), Color(0xFF142D5C), Color(0xFF133626))
        )
    }

    Box(modifier = modifier.background(backdropGradient)) {
        if (mountWebView) {
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { ctx ->
                    WebView(ctx).apply {
                        setBackgroundColor(AndroidColor.TRANSPARENT)
                        settings.javaScriptEnabled = true
                        settings.domStorageEnabled = true
                        settings.cacheMode = WebSettings.LOAD_DEFAULT
                        settings.allowFileAccess = true
                        @Suppress("DEPRECATION")
                        settings.allowFileAccessFromFileURLs = true
                        @Suppress("DEPRECATION")
                        settings.allowUniversalAccessFromFileURLs = true
                        settings.mediaPlaybackRequiresUserGesture = false
                        isHorizontalScrollBarEnabled = false
                        isVerticalScrollBarEnabled = false
                        isClickable = false
                        isFocusable = false
                        isFocusableInTouchMode = false
                        setOnTouchListener { _, _ -> false }

                        webChromeClient = WebChromeClient()
                        webViewClient = object : WebViewClient() {
                            override fun shouldInterceptRequest(
                                view: WebView?,
                                request: WebResourceRequest?
                            ): WebResourceResponse? {
                                val uri = request?.url ?: return null
                                if (uri.host == "arena.local") {
                                    val path = uri.path ?: return null
                                    if (path.startsWith("/assets/")) {
                                        val assetPath = path.removePrefix("/assets/").trimStart('/')
                                        return try {
                                            val stream = ctx.assets.open(assetPath)
                                            val mime = when {
                                                assetPath.endsWith(".html", true) -> "text/html"
                                                assetPath.endsWith(".js", true) || assetPath.endsWith(".mjs", true) -> "application/javascript"
                                                assetPath.endsWith(".json", true) -> "application/json"
                                                assetPath.endsWith(".css", true) -> "text/css"
                                                assetPath.endsWith(".wav", true) -> "audio/wav"
                                                assetPath.endsWith(".mp3", true) -> "audio/mpeg"
                                                assetPath.endsWith(".png", true) -> "image/png"
                                                assetPath.endsWith(".webp", true) -> "image/webp"
                                                assetPath.endsWith(".jpg", true) || assetPath.endsWith(".jpeg", true) -> "image/jpeg"
                                                assetPath.endsWith(".wasm", true) -> "application/wasm"
                                                assetPath.endsWith(".glb", true) -> "model/gltf-binary"
                                                else -> "application/octet-stream"
                                            }
                                            WebResourceResponse(mime, "UTF-8", stream)
                                        } catch (_: IOException) {
                                            null
                                        }
                                    }
                                }
                                return super.shouldInterceptRequest(view, request)
                            }

                            override fun shouldOverrideUrlLoading(
                                view: WebView?,
                                request: WebResourceRequest?
                            ): Boolean = true

                            override fun onPageFinished(view: WebView?, url: String?) {
                                pageLoaded = true
                            }
                        }
                        loadUrl("https://arena.local/assets/arena3d.html")
                        webViewRef = this
                    }
                },
                update = { view ->
                    webViewRef = view
                }
            )
        }

        DisposableEffect(Unit) {
            onDispose {
                webViewRef?.apply {
                    stopLoading()
                    destroy()
                }
                webViewRef = null
            }
        }

        // Push simulation or showcase state into Three.js scene (skip ambient ticks while live snapshot drives updates)
        val effectiveAmbientKey = if (snapshot == null) ambientPhase else 0f
        LaunchedEffect(
            pageLoaded,
            snapshot?.tick,
            effectiveAmbientKey,
            surfaceType,
            trackCondition,
            lightingMode,
            cameraMode,
            lowQuality,
            reducedMotion,
            cinematicFinishCam,
            showcaseHopTick,
            customCoatHex,
            customSilkHex,
            autoTvDirectorEnabled
        ) {
            val wv = webViewRef ?: return@LaunchedEffect
            if (!pageLoaded) return@LaunchedEffect

            val emitCollision = snapshot != null &&
                collisionPulseTick > 0 &&
                collisionPulseTick != lastDispatchedCollisionTick
            if (emitCollision) lastDispatchedCollisionTick = collisionPulseTick

            val emitWhip = snapshot != null &&
                whipPulseTick > 0 &&
                whipPulseTick != lastDispatchedWhipTick
            if (emitWhip) lastDispatchedWhipTick = whipPulseTick

            val emitHop = showcaseHopTick > 0 && showcaseHopTick != lastDispatchedHopTick
            if (emitHop) lastDispatchedHopTick = showcaseHopTick

            val payloadJson = buildArenaJsonPayload(
                snapshot = snapshot,
                showcaseRunners = demoShowcaseRunners,
                showcaseTrack = showcaseTrack,
                previewRace = previewRace,
                previewPlayerId = previewPlayerId,
                surfaceType = surfaceType,
                trackCondition = trackCondition,
                lightingMode = lightingMode,
                cameraMode = cameraMode,
                ambientPhase = ambientPhase,
                lowQuality = lowQuality,
                reducedMotion = reducedMotion,
                cinematicFinishCam = cinematicFinishCam,
                emitCollision = emitCollision,
                emitWhip = emitWhip,
                emitHop = emitHop,
                customCoatHex = customCoatHex,
                customSilkHex = customSilkHex,
                autoTvDirectorEnabled = autoTvDirectorEnabled
            )
            wv.evaluateJavascript("if(window.updateArenaState)window.updateArenaState($payloadJson);", null)
        }

        LaunchedEffect(pageLoaded, customCoatHex, customSilkHex) {
            val wv = webViewRef ?: return@LaunchedEffect
            if (!pageLoaded) return@LaunchedEffect
            val coatJs = if (customCoatHex.isNotBlank()) "'$customCoatHex'" else "null"
            val silkJs = if (customSilkHex.isNotBlank()) "'$customSilkHex'" else "null"
            wv.evaluateJavascript(
                "if(window.horse){window.horse.setHorseColor($coatJs);window.horse.setSilkColor($silkJs);}",
                null
            )
        }

        LaunchedEffect(pageLoaded, orbitYawRad, orbitPitchRad, orbitDistanceM, orbitAutoRotate) {
            val wv = webViewRef ?: return@LaunchedEffect
            if (!pageLoaded) return@LaunchedEffect
            wv.evaluateJavascript(
                "if(window.__setOrbit360)window.__setOrbit360($orbitYawRad,$orbitPitchRad,$orbitDistanceM,$orbitAutoRotate);",
                null
            )
        }
    }
}

private fun buildArenaJsonPayload(
    snapshot: SimulationSnapshot?,
    showcaseRunners: List<com.example.domain.Runner>,
    showcaseTrack: OvalTrack,
    previewRace: com.example.domain.Race?,
    previewPlayerId: String?,
    surfaceType: SurfaceType,
    trackCondition: TrackCondition,
    lightingMode: LightingMode,
    cameraMode: ArenaCameraMode,
    ambientPhase: Float,
    lowQuality: Boolean,
    reducedMotion: Boolean,
    cinematicFinishCam: Boolean,
    emitCollision: Boolean,
    emitWhip: Boolean,
    emitHop: Boolean,
    customCoatHex: String,
    customSilkHex: String,
    autoTvDirectorEnabled: Boolean = false
): String {
    val root = JSONObject()
    val allowCinematic = cinematicFinishCam && !reducedMotion
    val effectiveCam = when {
        snapshot?.isPhotoFreezeFrame == true -> ArenaCameraMode.PHOTO_FINISH
        cameraMode == ArenaCameraMode.ORBIT_360 -> ArenaCameraMode.ORBIT_360
        snapshot?.isPostFinishCooldown == true && !reducedMotion -> ArenaCameraMode.PODIUM
        (snapshot?.isFinal30mPhotoZone == true || snapshot?.isSlowMoPhotoFinish == true) && allowCinematic -> ArenaCameraMode.PHOTO_FINISH
        autoTvDirectorEnabled && snapshot != null && !reducedMotion -> {
            val rem = (snapshot.raceDistanceMeters - snapshot.playerHorse.distanceMeters).coerceAtLeast(0f)
            val sec = snapshot.elapsedSeconds
            val pl = snapshot.playerHorse
            when {
                sec < 4.5f -> ArenaCameraMode.CHASE
                rem <= 35f -> ArenaCameraMode.PHOTO_FINISH
                rem <= 150f -> ArenaCameraMode.HERO_FINAL_200
                kotlin.math.abs(pl.curvature) > 0.002f -> ArenaCameraMode.TV_BROADCAST
                (pl.isDrafting || pl.duelIntensity > 0.45f) && ((sec / 6.0f).toInt() % 2 == 0) -> ArenaCameraMode.JOCKEY_FPV
                else -> when ((sec / 7.5f).toInt() % 3) {
                    0 -> ArenaCameraMode.TV_BROADCAST
                    1 -> ArenaCameraMode.CHASE_WIDE
                    else -> ArenaCameraMode.HELICAM
                }
            }
        }
        (cameraMode == ArenaCameraMode.CHASE || cameraMode == ArenaCameraMode.CHASE_WIDE) && snapshot != null &&
            (snapshot.raceDistanceMeters - snapshot.playerHorse.distanceMeters) in 26f..112f &&
            allowCinematic -> ArenaCameraMode.HERO_FINAL_200
        else -> cameraMode
    }
    root.put("cameraMode", effectiveCam.name)
    root.put("isCooldown", snapshot?.isPostFinishCooldown == true)
    root.put("isFinal30m", snapshot?.isFinal30mPhotoZone == true)
    root.put("isPhotoFreeze", snapshot?.isPhotoFreezeFrame == true)
    root.put("lighting", lightingMode.name)
    root.put("quality", if (lowQuality) "LOW" else "HIGH")
    root.put("surface", surfaceType.name)
    root.put("cond", trackCondition.name)
    root.put("hopPulse", emitHop && !reducedMotion)
    root.put("customCoatHex", customCoatHex)
    root.put("customSilkHex", customSilkHex)

    val horsesArr = JSONArray()

    if (snapshot != null) {
        val leader = snapshot.horses.firstOrNull()
        val secTotal = snapshot.elapsedSeconds.coerceAtLeast(0f)
        val mins = (secTotal / 60f).toInt()
        val secs = secTotal - mins * 60f
        val clockStr = String.format(java.util.Locale.US, "%02d:%04.1f", mins, secs)
        root.put("clockFormatted", clockStr)
        root.put("elapsedSec", snapshot.elapsedSeconds.toDouble())
        root.put(
            "leaderLabel",
            if (leader != null) "LİDER #${leader.runner.no} ${leader.runner.name.take(14)}" else "YARIŞ"
        )
        root.put("L", snapshot.trackStraightL.toDouble())
        root.put("R", snapshot.trackTurnR.toDouble())
        root.put("W", snapshot.trackWidthW.toDouble())
        root.put("finishS", snapshot.trackFinishS.toDouble())
        root.put("simPerim", (2.0 * snapshot.trackStraightL + 2.0 * kotlin.math.PI * snapshot.trackTurnR))
        root.put("stallCount", snapshot.laneCount.coerceIn(6, 14))
        root.put("raceDist", snapshot.raceDistanceMeters)
        root.put("remainingM", (snapshot.raceDistanceMeters - snapshot.playerHorse.distanceMeters).coerceAtLeast(0f).toDouble())
        root.put("isFlow", snapshot.isFlowActive && !reducedMotion)
        root.put("playerSpeedKmh", snapshot.playerHorse.speedKmh.toDouble())
        root.put("windSpeedMps", snapshot.windSpeedMps.toDouble())
        root.put("windDirectionDeg", snapshot.windDirectionDeg.toDouble())
        root.put("whipShake", emitWhip && !reducedMotion)

        if (emitCollision && !reducedMotion) {
            val cb = JSONObject()
            cb.put("x", snapshot.playerHorse.worldX.toDouble())
            cb.put("z", snapshot.playerHorse.worldZ.toDouble())
            root.put("collisionBurst", cb)
        }

        val raceBreedName = previewRace?.breed?.name ?: "INGILIZ"
        for (h in snapshot.horses) {
            val obj = JSONObject()
            obj.put("id", h.runner.compoundId)
            obj.put("no", h.runner.no)
            obj.put("isPlayer", h.isPlayer)
            obj.put("breed", raceBreedName)
            obj.put("hasBlinkers", h.runner.tackCodes.any { it.equals("KG", true) || it.equals("GKR", true) })
            obj.put("hasSheepskin", h.runner.tackCodes.any { it.equals("KG", true) || it.equals("SK", true) || it.equals("GKR", true) })
            obj.put("hasBandages", h.runner.tackCodes.any { it.equals("SK", true) || it.equals("DB", true) } || h.runner.tackCodes.size >= 2)
            obj.put("hoodColor", if (h.runner.no <= 2) "#DC2626" else colorToHex(h.runner.silk.primaryColor))
            obj.put("x", h.worldX.toDouble())
            obj.put("z", h.worldZ.toDouble())
            obj.put("s", h.trackS.toDouble())
            obj.put("lateralN", h.lateralN.toDouble())
            obj.put("yaw", h.yawRad.toDouble())
            obj.put("lean", h.leanRad.toDouble())
            obj.put("phase", h.stridePhase.toDouble())
            obj.put("strideHz", h.strideFreqHz.toDouble())
            obj.put("speedMps", h.speedMps.toDouble())
            obj.put("staminaFrac", h.staminaFraction.toDouble())
            obj.put("whipTimer", h.whipTimer.toDouble())
            obj.put("whipSide", h.whipSide)
            obj.put("animState", h.animState.jsKey)
            obj.put("curvature", h.curvature.toDouble())
            obj.put("headYaw", h.headYawRad.toDouble())
            obj.put("steer", h.steerInput.toDouble())
            obj.put("vLat", h.lateralVel.toDouble())
            obj.put("isCheckingRein", h.isCheckingRein)
            val isPushHorse = h.animState == com.example.simulation.HorseAnimState.SPRINT ||
                (h.isPlayer && snapshot.lockedThrottleLevel >= 0.82f && !h.isCheckingRein && h.speedMps > 9.5f)
            val isTiredHorse = h.animState == com.example.simulation.HorseAnimState.FATIGUED ||
                h.animState == com.example.simulation.HorseAnimState.COOLDOWN
            obj.put("isPushing", isPushHorse)
            obj.put("isTired", isTiredHorse)
            obj.put("duelIntensity", h.duelIntensity.toDouble())
            obj.put("morphLen", h.morphology.bodyLengthScale.toDouble())
            obj.put("morphHgt", h.morphology.withersHeightScale.toDouble())
            obj.put("morphMusc", h.morphology.shoulderMuscleScale.toDouble())
            obj.put("coatHex", h.runner.coat.hexInt)
            obj.put("silkPrimary", colorToHex(h.runner.silk.primaryColor))
            obj.put("silkSecondary", colorToHex(h.runner.silk.secondaryColor))
            obj.put("silkSleeve", colorToHex(h.runner.silk.sleeveColor))
            obj.put("silkCap", colorToHex(h.runner.silk.capColor))
            obj.put("silkPattern", h.runner.silk.pattern.jsKey)
            horsesArr.put(obj)
        }
    } else if (cameraMode == ArenaCameraMode.START_GATE && previewRace != null) {
        // Real selected race lined up in the 3D mechanical starting gate!
        val active = previewRace.activeRunners
        val startS = showcaseTrack.wrap(showcaseTrack.finishS - previewRace.distanceMeters.toFloat())
        root.put("clockFormatted", "00:00.0")
        root.put("elapsedSec", 0.0)
        root.put("leaderLabel", "START KAPISI • ${previewRace.distanceMeters}m")
        root.put("L", showcaseTrack.straightL.toDouble())
        root.put("R", showcaseTrack.turnR.toDouble())
        root.put("W", showcaseTrack.widthW.toDouble())
        root.put("finishS", showcaseTrack.finishS.toDouble())
        root.put("simPerim", showcaseTrack.perimeter.toDouble())
        root.put("raceDist", previewRace.distanceMeters)
        root.put("remainingM", previewRace.distanceMeters)
        root.put("isFlow", false)
        root.put("isCooldown", false)
        root.put("isFinal30m", false)
        root.put("playerSpeedKmh", 0.0)
        root.put("whipShake", false)

        val laneCount = active.size.coerceIn(4, 14)
        root.put("stallCount", laneCount.coerceIn(6, 14))
        active.forEachIndexed { idx, r ->
            val gate = r.startBox.coerceIn(1, laneCount)
            val n0 = (0.6f + (gate - 1) * 1.15f).coerceIn(0.6f, showcaseTrack.widthW - 0.6f)
            val pose = showcaseTrack.pose(startS, n0)
            val isArab = previewRace.breed == com.example.domain.HorseBreed.ARAP
            val morphJitter = ((r.no * 37) % 11 - 5) * 0.008
            val obj = JSONObject()
            obj.put("id", r.compoundId)
            obj.put("no", r.no)
            obj.put("isPlayer", if (previewPlayerId != null) r.compoundId == previewPlayerId else idx == 0)
            obj.put("breed", previewRace.breed.name)
            obj.put("hasBlinkers", r.tackCodes.any { it.equals("KG", true) || it.equals("GKR", true) })
            obj.put("hasSheepskin", r.tackCodes.any { it.equals("KG", true) || it.equals("SK", true) || it.equals("GKR", true) })
            obj.put("hasBandages", r.tackCodes.any { it.equals("SK", true) || it.equals("DB", true) } || r.tackCodes.size >= 2)
            obj.put("hoodColor", if (r.no <= 2) "#DC2626" else colorToHex(r.silk.primaryColor))
            obj.put("x", pose.x.toDouble())
            obj.put("z", pose.z.toDouble())
            obj.put("s", startS.toDouble())
            obj.put("lateralN", n0.toDouble())
            obj.put("yaw", pose.yawRad.toDouble())
            obj.put("lean", 0.0)
            obj.put("phase", ((ambientPhase * 0.35f + idx * 0.13f) % 1.0f).toDouble())
            obj.put("strideHz", 0.0)
            obj.put("speedMps", 0.0)
            obj.put("staminaFrac", 1.0)
            obj.put("whipTimer", 0.0)
            obj.put("whipSide", "right")
            obj.put("animState", "gate_break")
            obj.put("curvature", pose.curvature.toDouble())
            obj.put("isCheckingRein", true)
            obj.put("isPushing", false)
            obj.put("isTired", false)
            obj.put("duelIntensity", 0.0)
            obj.put("morphLen", (if (isArab) 0.96 else 1.04) + morphJitter)
            obj.put("morphHgt", (if (isArab) 0.98 else 1.02) + morphJitter * 0.7)
            obj.put("morphMusc", (if (isArab) 0.97 else 1.01) + morphJitter)
            obj.put("coatHex", r.coat.hexInt)
            obj.put("silkPrimary", colorToHex(r.silk.primaryColor))
            obj.put("silkSecondary", colorToHex(r.silk.secondaryColor))
            obj.put("silkSleeve", colorToHex(r.silk.sleeveColor))
            obj.put("silkCap", colorToHex(r.silk.capColor))
            obj.put("silkPattern", r.silk.pattern.jsKey)
            horsesArr.put(obj)
        }
    } else {
        // Ambient live-galloping showcase pack in Lobby/Menus around the 3D oval track
        val activeShowcase = previewRace?.activeRunners?.take(8) ?: showcaseRunners
        val raceDist = previewRace?.distanceMeters ?: 1600
        root.put("clockFormatted", "00:00.0")
        root.put("elapsedSec", 5.0)
        root.put("leaderLabel", "TJK DERBİ ARENA")
        root.put("L", showcaseTrack.straightL.toDouble())
        root.put("R", showcaseTrack.turnR.toDouble())
        root.put("W", showcaseTrack.widthW.toDouble())
        root.put("finishS", showcaseTrack.finishS.toDouble())
        root.put("simPerim", showcaseTrack.perimeter.toDouble())
        root.put("stallCount", (previewRace?.activeRunners?.size ?: 10).coerceIn(6, 14))
        root.put("raceDist", raceDist)
        root.put("remainingM", 600)
        root.put("isFlow", false)
        root.put("playerSpeedKmh", 55.0)
        root.put("whipShake", false)

        val baseS = (ambientPhase * 15.2f) % showcaseTrack.perimeter
        val isArab = previewRace?.breed == com.example.domain.HorseBreed.ARAP
        activeShowcase.forEachIndexed { idx, r ->
            val s = showcaseTrack.wrap(baseS - idx * 2.4f + sin((ambientPhase + idx).toDouble()).toFloat() * 0.9f)
            val n = 2.0f + idx * 1.45f
            val pose = showcaseTrack.pose(s, n)
            val morphJitter = ((r.no * 37) % 11 - 5) * 0.008
            val obj = JSONObject()
            obj.put("id", "ambient_${r.no}")
            obj.put("no", r.no)
            obj.put("isPlayer", if (previewPlayerId != null) r.compoundId == previewPlayerId else idx == 0)
            obj.put("breed", previewRace?.breed?.name ?: "INGILIZ")
            obj.put("hasBlinkers", r.tackCodes.any { it.equals("KG", true) || it.equals("GKR", true) })
            obj.put("hasSheepskin", r.tackCodes.any { it.equals("KG", true) || it.equals("SK", true) || it.equals("GKR", true) })
            obj.put("hasBandages", r.tackCodes.any { it.equals("SK", true) || it.equals("DB", true) } || r.tackCodes.size >= 2)
            obj.put("hoodColor", if (r.no <= 2) "#DC2626" else colorToHex(r.silk.primaryColor))
            obj.put("x", pose.x.toDouble())
            obj.put("z", pose.z.toDouble())
            obj.put("s", s.toDouble())
            obj.put("lateralN", n.toDouble())
            obj.put("yaw", pose.yawRad.toDouble())
            obj.put("lean", if (pose.curvature > 0f) 0.18 else 0.0)
            obj.put("phase", ((ambientPhase * 2.35f + idx * 0.21f) % 1.0f).toDouble())
            obj.put("strideHz", 2.25)
            obj.put("speedMps", 15.2)
            obj.put("staminaFrac", 0.85)
            obj.put("whipTimer", 0.0)
            obj.put("whipSide", "right")
            obj.put("animState", "gallop")
            obj.put("curvature", pose.curvature.toDouble())
            obj.put("isCheckingRein", false)
            obj.put("isPushing", false)
            obj.put("isTired", false)
            obj.put("duelIntensity", if (idx < 3) 0.55 else 0.0)
            obj.put("morphLen", (if (isArab) 0.96 else 1.04) + morphJitter)
            obj.put("morphHgt", (if (isArab) 0.98 else 1.02) + morphJitter * 0.7)
            obj.put("morphMusc", (if (isArab) 0.97 else 1.01) + morphJitter)
            obj.put("coatHex", r.coat.hexInt)
            obj.put("silkPrimary", colorToHex(r.silk.primaryColor))
            obj.put("silkSecondary", colorToHex(r.silk.secondaryColor))
            obj.put("silkSleeve", colorToHex(r.silk.sleeveColor))
            obj.put("silkCap", colorToHex(r.silk.capColor))
            obj.put("silkPattern", r.silk.pattern.jsKey)
            horsesArr.put(obj)
        }
    }

    root.put("horses", horsesArr)
    return root.toString()
}

private fun colorToHex(c: Color): String {
    val rgb = c.toArgb() and 0xFFFFFF
    return String.format("#%06X", rgb)
}
