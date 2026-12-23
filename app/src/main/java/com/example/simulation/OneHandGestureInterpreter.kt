package com.example.simulation

import com.example.domain.RaceStyle
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.min

/** Tempo band of the one-hand pace gesture (vertical swipe on the riding surface). */
enum class PaceGestureBand {
    NEUTRAL,
    URGE,
    REINS
}

/** Discrete tap events produced by a short (<180 ms, <14 dp) touch. */
enum class TapEvent {
    REINS_RHYTHM,
    WHIP_TAP
}

enum class WhipTimingTier(val labelTr: String, val quality: Float) {
    MUKEMMEL("MÜKEMMEL!", 1.0f),
    IYI("İYİ!", 0.6f),
    KACTI("KAÇTI!", 0.15f)
}

data class WhipTapEvaluation(
    val tier: WhipTimingTier,
    val errorMs: Float
) {
    val quality: Float get() = tier.quality
    val labelTr: String get() = tier.labelTr
}

/**
 * Mutable per-frame output of [OneHandGestureInterpreter]. Re-used every frame (no allocation in the loop).
 * Lane sign convention matches the counter-clockwise track engine: screen-left = -1 (inner rail), screen-right = +1 (outer rail).
 */
data class ControlFrame(
    var steer: Float = 0f,
    var throttle: Float = 0.70f,
    var reinsHeld: Boolean = false,
    var tapEvent: TapEvent? = null,
    var isTouching: Boolean = false,
    var thumbX: Float = 0f,
    var thumbY: Float = 0f,
    var paceBand: PaceGestureBand = PaceGestureBand.NEUTRAL,
    /** True while actively pushing URGE / pulling REINS, and on the frame returning to NEUTRAL/released. */
    var isPaceGestureActive: Boolean = false,
    /** True on the frame the tempo band changes (haptic tick). */
    var paceBandChanged: Boolean = false,
    var dyUpDp: Float = 0f,
    var dyDownDp: Float = 0f
)

/**
 * Pure-Kotlin one-thumb riding gesture interpreter (Compose independent, unit-testable).
 *
 * - Hold left/right (>160 ms): steer, intensity from horizontal distance to the screen centre
 *   (±7 % dead zone, full at 38 %).
 * - Horizontal drag adds fine analog steer: dragX / 90 dp.
 * - Push up (>18 dp): URGE, throttle 0.86 → 1.0 (18 → 90 dp). Pull down: REINS, throttle 0.70 → 0.40.
 * - Neutral / released: natural style throttle.
 * - Short tap: reins rhythm mid-race, whip in the final 400 m.
 * - A second finger is ignored while the first is down and takes over seamlessly when it lifts.
 */
class OneHandGestureInterpreter {

    private class PointerTrack(
        var id: Long,
        var startX: Float,
        var startY: Float,
        var curX: Float,
        var curY: Float,
        var downTimeMs: Long,
        var maxTravelDp: Float = 0f,
        var maxHorizDp: Float = 0f
    )

    private var primary: PointerTrack? = null
    private val waitingSecondary = ArrayList<PointerTrack>(4)
    private var prevBand: PaceGestureBand = PaceGestureBand.NEUTRAL
    private var wasTouching: Boolean = false
    private var pendingTap: TapEvent? = null
    private var lastDensity: Float = 2f

    fun hasActivePointer(): Boolean = primary != null

    /** Clears every pointer and pending event (pause / dispose). */
    fun reset() {
        primary = null
        waitingSecondary.clear()
        prevBand = PaceGestureBand.NEUTRAL
        pendingTap = null
        wasTouching = false
    }

    fun onPointerDown(pointerId: Long, xPx: Float, yPx: Float, timeMs: Long) {
        if (primary == null) {
            primary = PointerTrack(pointerId, xPx, yPx, xPx, yPx, timeMs)
        } else if (primary?.id != pointerId && waitingSecondary.none { it.id == pointerId }) {
            waitingSecondary.add(PointerTrack(pointerId, xPx, yPx, xPx, yPx, timeMs))
        }
    }

    fun onPointerMove(pointerId: Long, xPx: Float, yPx: Float, density: Float) {
        val safeDensity = density.coerceAtLeast(0.5f)
        lastDensity = safeDensity
        val p = primary
        if (p != null && p.id == pointerId) {
            p.curX = xPx
            p.curY = yPx
            val dxDp = abs(xPx - p.startX) / safeDensity
            val travelDp = hypot(xPx - p.startX, yPx - p.startY) / safeDensity
            if (travelDp > p.maxTravelDp) p.maxTravelDp = travelDp
            if (dxDp > p.maxHorizDp) p.maxHorizDp = dxDp
            return
        }
        for (i in waitingSecondary.indices) {
            val sec = waitingSecondary[i]
            if (sec.id == pointerId) {
                sec.curX = xPx
                sec.curY = yPx
                return
            }
        }
    }

    /**
     * Pointer lift. A short tap queues [TapEvent.WHIP_TAP] in the final stretch, otherwise
     * [TapEvent.REINS_RHYTHM]; it is delivered by the next [evaluateInto]. Returns true for a tap.
     */
    fun onPointerUp(pointerId: Long, timeMs: Long, inFinalStretch: Boolean): Boolean {
        val p = primary
        if (p != null && p.id == pointerId) {
            val heldMs = (timeMs - p.downTimeMs).coerceAtLeast(0L)
            val isTap = heldMs < TAP_MAX_MS && p.maxTravelDp < MOVE_THRESHOLD_DP
            if (isTap) pendingTap = if (inFinalStretch) TapEvent.WHIP_TAP else TapEvent.REINS_RHYTHM
            if (waitingSecondary.isNotEmpty()) {
                val next = waitingSecondary.removeAt(0)
                next.startX = next.curX
                next.startY = next.curY
                next.downTimeMs = timeMs
                next.maxTravelDp = 0f
                next.maxHorizDp = 0f
                primary = next
            } else {
                primary = null
            }
            return isTap
        }
        for (i in waitingSecondary.indices) {
            if (waitingSecondary[i].id == pointerId) {
                waitingSecondary.removeAt(i)
                break
            }
        }
        return false
    }

    fun evaluateInto(
        nowMs: Long,
        screenWidthPx: Float,
        density: Float,
        style: RaceStyle,
        out: ControlFrame
    ) {
        val safeDensity = density.coerceAtLeast(0.5f)
        lastDensity = safeDensity
        val natural = naturalThrottle(style)
        out.tapEvent = pendingTap
        pendingTap = null

        val p = primary
        if (p == null) {
            out.steer = 0f
            out.throttle = natural
            out.reinsHeld = false
            out.isTouching = false
            out.dyUpDp = 0f
            out.dyDownDp = 0f
            val returnedFromPaceBand = prevBand != PaceGestureBand.NEUTRAL
            out.paceBandChanged = returnedFromPaceBand
            out.paceBand = PaceGestureBand.NEUTRAL
            out.isPaceGestureActive = returnedFromPaceBand
            prevBand = PaceGestureBand.NEUTRAL
            wasTouching = false
            return
        }

        val heldMs = (nowMs - p.downTimeMs).coerceAtLeast(0L)
        val sideHold = if (heldMs > HOLD_STEER_MIN_MS) computeSideHoldIntensity(p.startX, screenWidthPx) else 0f
        val rawDragDp = (p.curX - p.startX) / safeDensity
        val absDragDp = abs(rawDragDp)
        val dragSteer = when {
            heldMs > HOLD_STEER_MIN_MS || p.maxHorizDp >= MOVE_THRESHOLD_DP -> {
                val sign = if (rawDragDp >= 0f) 1f else -1f
                if (absDragDp <= 45f) {
                    val norm = (absDragDp / 45f).coerceIn(0f, 1f)
                    // Gentle quadratic blend keeps micro-adjustments calm while preserving linear authority past mid-pull
                    val shaped = norm * (0.65f + 0.35f * norm)
                    sign * (shaped * 0.50f)
                } else {
                    sign * (0.50f + ((absDragDp - 45f) / 30f) * 0.50f)
                }
            }
            p.maxHorizDp > DRAG_MICRO_DEADZONE_DP -> {
                val sign = if (rawDragDp >= 0f) 1f else -1f
                val leadFrac = ((absDragDp - DRAG_MICRO_DEADZONE_DP) / (MOVE_THRESHOLD_DP - DRAG_MICRO_DEADZONE_DP)).coerceIn(0f, 1f)
                sign * (absDragDp / DRAG_FULL_STEER_DP) * leadFrac
            }
            else -> 0f
        }
        val steer = (sideHold + dragSteer).coerceIn(-1f, 1f)

        val dyUpDp = ((p.startY - p.curY) / safeDensity).coerceAtLeast(0f)
        val dyDownDp = ((p.curY - p.startY) / safeDensity).coerceAtLeast(0f)
        val band: PaceGestureBand
        val throttle: Float
        when {
            dyUpDp > VERTICAL_DEADZONE_DP -> {
                val t = ((dyUpDp - VERTICAL_DEADZONE_DP) / (VERTICAL_FULL_DP - VERTICAL_DEADZONE_DP)).coerceIn(0f, 1f)
                throttle = 0.86f + (1.00f - 0.86f) * t
                band = PaceGestureBand.URGE
            }
            dyDownDp > VERTICAL_DEADZONE_DP -> {
                val t = ((dyDownDp - VERTICAL_DEADZONE_DP) / (VERTICAL_FULL_DP - VERTICAL_DEADZONE_DP)).coerceIn(0f, 1f)
                throttle = 0.70f + (0.40f - 0.70f) * t
                band = PaceGestureBand.REINS
            }
            else -> {
                throttle = natural
                band = PaceGestureBand.NEUTRAL
            }
        }

        out.steer = steer
        out.throttle = throttle
        out.reinsHeld = band == PaceGestureBand.REINS
        out.isTouching = true
        out.thumbX = p.curX
        out.thumbY = p.curY
        out.dyUpDp = dyUpDp
        out.dyDownDp = dyDownDp
        val bandChanged = band != prevBand
        out.paceBandChanged = bandChanged
        out.paceBand = band
        out.isPaceGestureActive = band != PaceGestureBand.NEUTRAL || (bandChanged && band == PaceGestureBand.NEUTRAL)
        prevBand = band
        wasTouching = true
    }

    companion object {
        const val TAP_MAX_MS = 180L
        const val HOLD_STEER_MIN_MS = 160L
        const val MOVE_THRESHOLD_DP = 14f
        const val DRAG_MICRO_DEADZONE_DP = 4f
        const val DEADZONE_FRAC = 0.07f
        const val FULL_STEER_FRAC = 0.38f
        const val DRAG_FULL_STEER_DP = 90f
        const val VERTICAL_DEADZONE_DP = 18f
        const val VERTICAL_FULL_DP = 90f

        /** Natural (untouched) throttle per running style. */
        fun naturalThrottle(style: RaceStyle): Float = when (style) {
            RaceStyle.KACAK -> 0.82f
            RaceStyle.ON_GRUP -> 0.76f
            RaceStyle.ORTA -> 0.70f
            RaceStyle.BEKLEME, RaceStyle.SURATLI_KAPANIS -> 0.64f
        }

        fun styleNeutralThrottle(style: RaceStyle): Float = naturalThrottle(style)

        /** Side-hold steer: -1 at 38 % left of centre, +1 at 38 % right, 0 inside the ±7 % dead zone. */
        fun computeSideHoldIntensity(xPx: Float, screenWidthPx: Float): Float {
            val w = screenWidthPx.coerceAtLeast(1f)
            val offset = (xPx - (w * 0.5f)) / w
            val absOff = abs(offset)
            if (absOff <= DEADZONE_FRAC) return 0f
            val mag = ((absOff - DEADZONE_FRAC) / (FULL_STEER_FRAC - DEADZONE_FRAC)).coerceIn(0f, 1f)
            return if (offset >= 0f) mag else -mag
        }

        fun evaluateWhipStrideTiming(stridePhase: Float, strideFreqHz: Float): WhipTapEvaluation {
            val wrapped = ((stridePhase % 1f) + 1f) % 1f
            val cycleDist = min(wrapped, 1f - wrapped)
            val safeHz = strideFreqHz.coerceIn(0.8f, 3.2f)
            val errorMs = (cycleDist / safeHz) * 1000f
            val tier = when {
                errorMs <= 70f -> WhipTimingTier.MUKEMMEL
                errorMs <= 140f -> WhipTimingTier.IYI
                else -> WhipTimingTier.KACTI
            }
            return WhipTapEvaluation(tier = tier, errorMs = errorMs)
        }
    }
}

/** Top-level alias so the engine can read the natural pace without the interpreter instance. */
fun naturalThrottle(style: RaceStyle): Float = OneHandGestureInterpreter.naturalThrottle(style)

enum class GateFlickTier(val labelTr: String, val reactionScore: Float) {
    MUKEMMEL("MÜKEMMEL ÇIKIŞ!", 1.00f),
    IYI("İYİ ÇIKIŞ!", 0.82f),
    GEC("GEÇ ÇIKIŞ!", 0.62f),
    HUYSUZLANMA("HUYSUZLANMA! (+0.5s)", 0.38f)
}

data class GateFlickResult(
    val tier: GateFlickTier,
    val triggeredRelease: Boolean,
    val deltaMs: Long
) {
    val labelTr: String get() = tier.labelTr
    val reactionScore: Float get() = tier.reactionScore
}

/**
 * Start-gate thumb interpreter: hold the thumb down (tension ring fills), then flick up when the gates open.
 * Perfect ±90 ms (only after a proper pre-hold), Good ±200 ms, later = Late; earlier than -200 ms = rearing
 * (0.5 s spook, no release). A flick without pre-hold is capped at Good.
 */
class StartGateGestureInterpreter {
    private var activeId: Long? = null
    private var downAtMs: Long = 0L
    private var startY: Float = 0f
    private var lastY: Float = 0f
    private var lastTimeMs: Long = 0L
    private var peakVyUpDpPerSec: Float = 0f
    private var gestureConsumed: Boolean = false

    var holdTension: Float = 0f
        private set
    var spookedUntilMs: Long = 0L
        private set
    val isHolding: Boolean get() = activeId != null

    fun reset() {
        activeId = null
        peakVyUpDpPerSec = 0f
        gestureConsumed = false
        holdTension = 0f
        spookedUntilMs = 0L
    }

    fun onPointerDown(pointerId: Long, yPx: Float, timeMs: Long) {
        if (activeId != null) return
        activeId = pointerId
        downAtMs = timeMs
        startY = yPx
        lastY = yPx
        lastTimeMs = timeMs
        peakVyUpDpPerSec = 0f
        gestureConsumed = false
    }

    /** Called every frame: fills the tension ring while the thumb is held (full after 1.2 s). */
    fun updateHold(nowMs: Long) {
        holdTension = if (activeId != null) ((nowMs - downAtMs).coerceAtLeast(0L) / 1200f).coerceIn(0f, 1f) else 0f
    }

    fun onPointerMove(pointerId: Long, yPx: Float, timeMs: Long, density: Float, gateOpenAtMs: Long): GateFlickResult? {
        if (activeId != pointerId) return null
        sample(yPx, timeMs, density)
        return detectFlick(yPx, timeMs, density, gateOpenAtMs)
    }

    fun onPointerUp(pointerId: Long, yPx: Float, timeMs: Long, density: Float, gateOpenAtMs: Long): GateFlickResult? {
        if (activeId != pointerId) return null
        sample(yPx, timeMs, density)
        val res = detectFlick(yPx, timeMs, density, gateOpenAtMs)
        activeId = null
        holdTension = 0f
        return res
    }

    private fun sample(yPx: Float, timeMs: Long, density: Float) {
        val safeDensity = density.coerceAtLeast(0.5f)
        // Touch moves arrive every ~8-16 ms; a longer gap means the thumb rested until the latest frame,
        // so the travel is attributed to at most MAX_SAMPLE_GAP_MS.
        val dtMs = (timeMs - lastTimeMs).coerceIn(1L, MAX_SAMPLE_GAP_MS)
        val vy = ((lastY - yPx) / safeDensity) / (dtMs / 1000f)
        if (vy > peakVyUpDpPerSec) peakVyUpDpPerSec = vy
        lastY = yPx
        lastTimeMs = timeMs
    }

    private fun detectFlick(yPx: Float, timeMs: Long, density: Float, gateOpenAtMs: Long): GateFlickResult? {
        if (gestureConsumed || timeMs < spookedUntilMs) return null
        val dyUpDp = (startY - yPx) / density.coerceAtLeast(0.5f)
        if (dyUpDp <= FLICK_MIN_DY_DP || peakVyUpDpPerSec <= FLICK_MIN_VY_DP_PER_SEC) return null
        gestureConsumed = true
        val heldBeforeOpen = (min(timeMs, gateOpenAtMs) - downAtMs) >= MIN_PRE_HOLD_MS
        val res = evaluateFlick(timeMs, gateOpenAtMs, heldBeforeOpen)
        if (res.tier == GateFlickTier.HUYSUZLANMA) spookedUntilMs = timeMs + SPOOK_MS
        return res
    }

    fun evaluateFlick(flickTimeMs: Long, gateOpenAtMs: Long, heldBeforeOpen: Boolean): GateFlickResult {
        val delta = flickTimeMs - gateOpenAtMs
        val tier = when {
            delta < -GOOD_WINDOW_MS -> GateFlickTier.HUYSUZLANMA
            abs(delta) <= PERFECT_WINDOW_MS -> if (heldBeforeOpen) GateFlickTier.MUKEMMEL else GateFlickTier.IYI
            abs(delta) <= GOOD_WINDOW_MS -> GateFlickTier.IYI
            else -> GateFlickTier.GEC
        }
        return GateFlickResult(tier = tier, triggeredRelease = tier != GateFlickTier.HUYSUZLANMA, deltaMs = delta)
    }

    companion object {
        const val FLICK_MIN_VY_DP_PER_SEC = 1400f
        const val FLICK_MIN_DY_DP = 40f
        const val PERFECT_WINDOW_MS = 90L
        const val GOOD_WINDOW_MS = 200L
        const val MIN_PRE_HOLD_MS = 220L
        const val SPOOK_MS = 500L
        const val MAX_SAMPLE_GAP_MS = 40L
    }
}
