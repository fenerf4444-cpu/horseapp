package com.example.ui.arena

import android.annotation.SuppressLint
import android.graphics.Color as AndroidColor
import android.view.View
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.viewinterop.AndroidView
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
    CHASE("Takip"),
    TV_BROADCAST("TV Kule"),
    JOCKEY_FPV("Kask"),
    HELICAM("Heli"),
    HERO_FINAL_200("Son 200m"),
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
    collisionPulseTick: Int,
    whipPulseTick: Int,
    modifier: Modifier = Modifier,
    previewRace: com.example.domain.Race? = null,
    previewPlayerId: String? = null,
    previewTrackProfile: com.example.domain.RacecourseProfile? = null
) {
    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    var pageLoaded by remember { mutableStateOf(false) }
    var lastDispatchedCollisionTick by remember { mutableStateOf(-1) }
    var lastDispatchedWhipTick by remember { mutableStateOf(-1) }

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
            listOf(Color(0xFF0E2954), Color(0xFF2E6CA4), Color(0xFF173D26))
        )
        LightingMode.SUNSET -> Brush.verticalGradient(
            listOf(Color(0xFF140E26), Color(0xFF4C2240), Color(0xFF1A161D))
        )
        LightingMode.NIGHT -> Brush.verticalGradient(
            listOf(Color(0xFF030611), Color(0xFF08142C), Color(0xFF050914))
        )
    }

    Box(modifier = modifier.background(backdropGradient)) {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { ctx ->
                WebView(ctx).apply {
                    setBackgroundColor(AndroidColor.TRANSPARENT)
                    setLayerType(View.LAYER_TYPE_HARDWARE, null)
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
                                            assetPath.endsWith(".css", true) -> "text/css"
                                            assetPath.endsWith(".wav", true) -> "audio/wav"
                                            assetPath.endsWith(".mp3", true) -> "audio/mpeg"
                                            assetPath.endsWith(".png", true) -> "image/png"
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

        DisposableEffect(Unit) {
            onDispose {
                webViewRef?.apply {
                    stopLoading()
                    destroy()
                }
                webViewRef = null
            }
        }

        // Push simulation or showcase state into Three.js scene
        LaunchedEffect(
            pageLoaded,
            snapshot?.tick,
            ambientPhase,
            surfaceType,
            trackCondition,
            lightingMode,
            cameraMode,
            lowQuality,
            reducedMotion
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
                emitCollision = emitCollision,
                emitWhip = emitWhip
            )
            wv.evaluateJavascript("if(window.updateArenaState)window.updateArenaState($payloadJson);", null)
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
    emitCollision: Boolean,
    emitWhip: Boolean
): String {
    val root = JSONObject()
    val effectiveCam = when {
        snapshot?.isPostFinishCooldown == true && !reducedMotion -> ArenaCameraMode.PODIUM
        (snapshot?.isFinal30mPhotoZone == true || snapshot?.isSlowMoPhotoFinish == true) && !reducedMotion -> ArenaCameraMode.PHOTO_FINISH
        cameraMode == ArenaCameraMode.CHASE && snapshot != null &&
            (snapshot.raceDistanceMeters - snapshot.playerHorse.distanceMeters) in 1f..220f &&
            !reducedMotion -> ArenaCameraMode.HERO_FINAL_200
        else -> cameraMode
    }
    root.put("cameraMode", effectiveCam.name)
    root.put("isCooldown", snapshot?.isPostFinishCooldown == true)
    root.put("isFinal30m", snapshot?.isFinal30mPhotoZone == true)
    root.put("lighting", lightingMode.name)
    root.put("quality", if (lowQuality) "LOW" else "HIGH")
    root.put("surface", surfaceType.name)
    root.put("cond", trackCondition.name)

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
        root.put("stallCount", snapshot.laneCount.coerceIn(6, 14))
        root.put("raceDist", snapshot.raceDistanceMeters)
        root.put("remainingM", (snapshot.raceDistanceMeters - snapshot.playerHorse.distanceMeters).coerceAtLeast(0f).toDouble())
        root.put("isFlow", snapshot.isFlowActive && !reducedMotion)
        root.put("playerSpeedKmh", snapshot.playerHorse.speedKmh.toDouble())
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
            obj.put("hasBandages", h.runner.tackCodes.any { it.equals("SK", true) || it.equals("DB", true) } || h.runner.tackCodes.size >= 2)
            obj.put("x", h.worldX.toDouble())
            obj.put("z", h.worldZ.toDouble())
            obj.put("s", h.trackS.toDouble())
            obj.put("yaw", h.yawRad.toDouble())
            obj.put("lean", h.leanRad.toDouble())
            obj.put("phase", h.stridePhase.toDouble())
            obj.put("speedMps", h.speedMps.toDouble())
            obj.put("staminaFrac", h.staminaFraction.toDouble())
            obj.put("whipTimer", h.whipTimer.toDouble())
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
            val obj = JSONObject()
            obj.put("id", r.compoundId)
            obj.put("no", r.no)
            obj.put("isPlayer", if (previewPlayerId != null) r.compoundId == previewPlayerId else idx == 0)
            obj.put("breed", previewRace.breed.name)
            obj.put("hasBlinkers", r.tackCodes.any { it.equals("KG", true) || it.equals("GKR", true) })
            obj.put("hasBandages", r.tackCodes.any { it.equals("SK", true) || it.equals("DB", true) } || r.tackCodes.size >= 2)
            obj.put("x", pose.x.toDouble())
            obj.put("z", pose.z.toDouble())
            obj.put("s", startS.toDouble())
            obj.put("yaw", pose.yawRad.toDouble())
            obj.put("lean", 0.0)
            obj.put("phase", ((ambientPhase * 0.35f + idx * 0.13f) % 1.0f).toDouble())
            obj.put("speedMps", 0.0)
            obj.put("staminaFrac", 1.0)
            obj.put("whipTimer", 0.0)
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
        root.put("stallCount", (previewRace?.activeRunners?.size ?: 10).coerceIn(6, 14))
        root.put("raceDist", raceDist)
        root.put("remainingM", 600)
        root.put("isFlow", false)
        root.put("playerSpeedKmh", 55.0)
        root.put("whipShake", false)

        val baseS = (ambientPhase * 15.2f) % showcaseTrack.perimeter
        activeShowcase.forEachIndexed { idx, r ->
            val s = showcaseTrack.wrap(baseS - idx * 2.4f + sin((ambientPhase + idx).toDouble()).toFloat() * 0.9f)
            val n = 2.0f + idx * 1.45f
            val pose = showcaseTrack.pose(s, n)
            val obj = JSONObject()
            obj.put("id", "ambient_${r.no}")
            obj.put("no", r.no)
            obj.put("isPlayer", if (previewPlayerId != null) r.compoundId == previewPlayerId else idx == 0)
            obj.put("breed", previewRace?.breed?.name ?: "INGILIZ")
            obj.put("hasBlinkers", r.tackCodes.any { it.equals("KG", true) || it.equals("GKR", true) })
            obj.put("hasBandages", r.tackCodes.any { it.equals("SK", true) || it.equals("DB", true) } || r.tackCodes.size >= 2)
            obj.put("x", pose.x.toDouble())
            obj.put("z", pose.z.toDouble())
            obj.put("s", s.toDouble())
            obj.put("yaw", pose.yawRad.toDouble())
            obj.put("lean", if (pose.curvature > 0f) 0.18 else 0.0)
            obj.put("phase", ((ambientPhase * 2.35f + idx * 0.21f) % 1.0f).toDouble())
            obj.put("speedMps", 15.2)
            obj.put("staminaFrac", 0.85)
            obj.put("whipTimer", 0.0)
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
