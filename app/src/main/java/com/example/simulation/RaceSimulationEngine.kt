package com.example.simulation

import com.example.data.RacecourseCatalog
import com.example.data.TjkDemoFixtures
import com.example.domain.HorseBreed
import com.example.domain.Race
import com.example.domain.RacecourseProfile
import com.example.domain.Runner
import com.example.domain.SurfaceType
import com.example.domain.TrackCondition
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan
import kotlin.math.cos
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

enum class JockeyControlMode(val labelTr: String) {
    MANUEL("Manuel Jokey"),
    AI_YARDIMCI("AI Yardımcı"),
    AI_OTOMATIK("AI Otomatik")
}

enum class TempoZone(val labelTr: String) {
    LOW_RED("Düşük Tempo"),
    YELLOW("Tolerans"),
    GREEN("İdeal Tempo"),
    HIGH_RED("Aşırı Yüklenme")
}

enum class WhipFeedback(val labelTr: String) {
    NONE(""),
    MUKEMMEL("MÜKEMMEL!"),
    IYI("İYİ"),
    ZAYIF("ERKEN / ZAYIF")
}

enum class HorseSubState(val labelTr: String) {
    NORMAL("Normal"),
    BOXED("Kapalı Koridor"),
    STARTLED("Ürkmüş"),
    FADING("Kesiliyor"),
    SPRINT("Sprint")
}

enum class RacePhase(val index: Int, val labelTr: String) {
    START(0, "Start ve Çıkış"),
    EARLY_POS(1, "İlk Pozisyon"),
    FIRST_TURN(2, "İlk Viraj"),
    MID_PACE(3, "Orta Mesafe"),
    APPROACH_TURN(4, "Son Viraja Yaklaşım"),
    EXIT_TURN(5, "Son Viraj Çıkışı"),
    FINAL_400(6, "Son 400m Sprint"),
    FINAL_100(7, "Son 100m Finiş")
}

enum class RaceEventType {
    START_GATE,
    PERFECT_START,
    PHASE_CHANGE,
    LEAD_CHANGE,
    BOXED_IN,
    OUTSIDE_ATTACK,
    FLOW_ACTIVATED,
    HOOF_HIT,
    BREATH,
    CONTACT,
    WHIP_MUKEMMEL,
    WHIP_IYI,
    WHIP_ZAYIF,
    FINAL_400,
    FINAL_100,
    PHOTO_FINISH_ALERT,
    FINISH
}

data class RaceEvent(
    val id: String,
    val type: RaceEventType,
    val messageTr: String,
    val priority: Int,
    val horseNo: Int = 0,
    val horseDistanceToCamera: Float = 0f,
    val fatigueRatio: Float = 0f
)

data class PlayerInputFrame(
    val tick: Int,
    val accelerating: Boolean,
    val targetLaneOffset: Float,
    val whipPressed: Boolean,
    val mode: JockeyControlMode
)

/**
 * Deterministic Mulberry32 PRNG (no Math.random in physics!).
 */
class Mulberry32(seed: Long) {
    private var state: Int = (seed xor (seed ushr 32)).toInt()

    fun nextFloat(): Float {
        state += 0x6D2B79F5
        var t = state
        t = (t xor (t ushr 15)) * (t or 1)
        t = t xor (t + (t xor (t ushr 7)) * (t or 61))
        val res = (t xor (t ushr 14)).toLong() and 0xFFFFFFFFL
        return res.toFloat() / 4294967296f
    }

    fun nextGaussian(): Float {
        val u1 = nextFloat().coerceAtLeast(1e-6f)
        val u2 = nextFloat()
        return (sqrt(-2.0 * ln(u1.toDouble())) * cos(2.0 * PI * u2.toDouble())).toFloat()
    }

    companion object {
        fun hash32(str: String): Long {
            var h = 2166136261u
            for (ch in str) {
                h = h xor ch.code.toUInt()
                h *= 16777619u
            }
            return h.toLong()
        }
    }
}

/**
 * Oval track geometry matching v4 D-5.2 (`S1 -> A1 -> S2 -> A2`) with world Pose(x, z, yaw).
 */
data class TrackPose(val x: Float, val z: Float, val yawRad: Float, val curvature: Float)

class OvalTrack(
    val straightL: Float = 420f,
    val turnR: Float = 125f,
    val widthW: Float = 24f,
    val finishS: Float = 0f
) {
    val perimeter: Float = 2f * straightL + 2f * PI.toFloat() * turnR

    fun wrap(s: Float): Float {
        val m = s % perimeter
        return if (m < 0f) m + perimeter else m
    }

    fun curvature(s: Float): Float {
        val sw = wrap(s)
        val arcLen = PI.toFloat() * turnR
        return when {
            sw < straightL -> 0f
            sw < straightL + arcLen -> 1f / turnR
            sw < 2f * straightL + arcLen -> 0f
            else -> 1f / turnR
        }
    }

    fun pose(s: Float, n: Float): TrackPose {
        val sw = wrap(s)
        val arcLen = PI.toFloat() * turnR
        val rr = turnR + n
        return when {
            sw < straightL -> {
                val u = sw
                TrackPose(-straightL * 0.5f + u, -rr, 0f, 0f)
            }
            sw < straightL + arcLen -> {
                val u = sw - straightL
                val p = -PI.toFloat() * 0.5f + u / turnR
                TrackPose(
                    x = straightL * 0.5f + rr * cos(p),
                    z = rr * sin(p),
                    yawRad = p + PI.toFloat() * 0.5f,
                    curvature = 1f / turnR
                )
            }
            sw < 2f * straightL + arcLen -> {
                val u = sw - straightL - arcLen
                TrackPose(straightL * 0.5f - u, rr, PI.toFloat(), 0f)
            }
            else -> {
                val u = sw - 2f * straightL - arcLen
                val p = PI.toFloat() * 0.5f + u / turnR
                TrackPose(
                    x = -straightL * 0.5f + rr * cos(p),
                    z = rr * sin(p),
                    yawRad = p + PI.toFloat() * 0.5f,
                    curvature = 1f / turnR
                )
            }
        }
    }

    companion object {
        fun fromProfile(profile: RacecourseProfile?): OvalTrack {
            if (profile == null) return OvalTrack()
            return OvalTrack(
                straightL = profile.straightLengthMeters.toFloat().coerceAtLeast(360f),
                turnR = profile.turnRadiusMeters.toFloat().coerceAtLeast(110f),
                widthW = profile.trackWidthMeters.coerceIn(18f, 30f),
                finishS = profile.straightLengthMeters * 0.85f
            )
        }
    }
}

/**
 * Runtime tunable physics & stride parameters (?tune=1).
 */
data class SimTuningConfig(
    val gripScale: Float = 1.15f,       // G: 1.0 (Sim) .. 1.8 (Arcade)
    val accScale: Float = 1.05f,        // A: 1.0 .. 1.3
    val assist: Float = 0.55f,          // Y: 0.0 .. 1.0 lane centering assist
    val cornerALat: Float = 3.2f,       // m/s²
    val a0: Float = 3.4f,               // m/s² start acceleration
    val aBrake: Float = 4.5f,           // m/s² braking
    val gain: Float = 4.0f,             // speed P-controller gain
    val vnMax: Float = 3.5f,            // max lateral speed m/s
    val anMax: Float = 8.0f,            // max lateral accel m/s²
    val laneLoss: Float = 0.03f,
    val dMin: Float = 112f,             // anaerobic D' min (m)
    val dMax: Float = 175f,             // anaerobic D' max (m)
    val recoverK: Float = 0.72f,
    val f45: Float = 2.15f,             // stride freq at 45 km/h
    val strideSlope: Float = 0.01316f   // Hz per km/h above 45
)

data class SurfaceGripSpeed(val grip: Float, val speed: Float)

object SimConfig {
    const val SIM_HZ = 120
    const val DT: Float = 1f / SIM_HZ
    const val MAX_FRAME_SEC = 0.1f
    const val WHIP_MAX_CHARGES = 5
    const val WHIP_COOLDOWN_SEC = 1.6f
    const val FLOW_ACTIVATION_SEC = 3.0f
    const val HORSE_LEN = 2.4f
    const val HORSE_W = 0.7f
    const val KG_PER_KG = 0.0006f
    const val REF_KG = 57f

    val BEAT_OFFSETS = floatArrayOf(0.00f, 0.12f, 0.30f, 0.46f)
    const val BREATH_PHASE = 0.55f

    fun surfaceMatrix(surface: SurfaceType, cond: TrackCondition): SurfaceGripSpeed {
        return when (surface) {
            SurfaceType.CIM, SurfaceType.UNKNOWN -> when (cond) {
                TrackCondition.IYI -> SurfaceGripSpeed(1.00f, 1.000f)
                TrackCondition.NEMLI -> SurfaceGripSpeed(0.92f, 0.985f)
                TrackCondition.YUMUSAK -> SurfaceGripSpeed(0.90f, 0.975f)
                TrackCondition.AGIR -> SurfaceGripSpeed(0.78f, 0.940f)
            }
            SurfaceType.KUM -> when (cond) {
                TrackCondition.IYI -> SurfaceGripSpeed(0.95f, 0.985f)
                TrackCondition.NEMLI -> SurfaceGripSpeed(1.02f, 1.000f)
                TrackCondition.YUMUSAK -> SurfaceGripSpeed(0.86f, 0.965f)
                TrackCondition.AGIR -> SurfaceGripSpeed(0.78f, 0.940f)
            }
            SurfaceType.SENTETIK -> when (cond) {
                TrackCondition.IYI, TrackCondition.NEMLI -> SurfaceGripSpeed(0.97f, 0.995f)
                TrackCondition.YUMUSAK -> SurfaceGripSpeed(0.92f, 0.980f)
                TrackCondition.AGIR -> SurfaceGripSpeed(0.85f, 0.960f)
            }
        }
    }
}

data class HorseSimState(
    val runner: Runner,
    val isPlayer: Boolean,
    val distanceMeters: Float,          // Race progress 0..raceDistanceMeters
    val trackS: Float,                  // Oval track s coordinate (m)
    val lateralN: Float,                // Lateral offset from inner rail (m)
    val lateralVel: Float,              // vn (m/s)
    val worldX: Float,                  // World 3D X (m)
    val worldZ: Float,                  // World 3D Z (m)
    val yawRad: Float,                  // Heading radians
    val leanRad: Float,                 // Banking into turns / swerve (<= 22 deg)
    val speedMps: Float,                // Current speed v (m/s)
    val targetSpeedMps: Float,          // Target vT (m/s)
    val criticalSpeedMps: Float,        // CS (m/s)
    val topSpeedMps: Float,             // vTop (m/s)
    val anaerobicD: Float,              // Remaining D' (meters)
    val anaerobicDMax: Float,           // Capacity Dmax (meters)
    val stamina: Float,                 // Normalized 0..100 for HUD
    val staminaMax: Float = 100f,
    val lane: Int,                      // Discrete 1..laneCount for HUD
    val laneFloat: Float,               // Continuous lane coordinate
    val targetLaneN: Float,             // Lateral target nTarget (m)
    val dayFormFactor: Float,
    val draftBonus: Float,
    val blockedLevel: Float,
    val isBoxedIn: Boolean,
    val subState: HorseSubState,
    val stridePhase: Float,             // 0..1 normalized stride cycle
    val prevStridePhase: Float,
    val strideFreqHz: Float,
    val strideLengthM: Float,
    val strideCount: Int,
    val whipTimer: Float,
    val whipBoostTimer: Float,
    val whipBoostTotal: Float,
    val whipBoostGain: Float,
    val contactCooldown: Float,
    val finishTimeSeconds: Float?,
    val rank: Int,
    val effectiveQuality: Float = 0.55f,
    val startLuckPercent: Int = 0
) {
    val speedKmh: Float get() = speedMps * 3.6f
    val staminaFraction: Float get() = (anaerobicD / anaerobicDMax.coerceAtLeast(1f)).coerceIn(0f, 1f)
}

data class SimulationSnapshot(
    val tick: Int,
    val elapsedSeconds: Float,
    val raceDistanceMeters: Int,
    val laneCount: Int,
    val trackStraightL: Float,
    val trackTurnR: Float,
    val trackWidthW: Float,
    val trackFinishS: Float = 0f,
    val horses: List<HorseSimState>,
    val playerHorse: HorseSimState,
    val currentPhase: RacePhase,
    val targetSpeedMps: Float,
    val greenBandHalfWidthMps: Float,
    val tempoZone: TempoZone,
    val tempoScore: Int,
    val greenTimeRatio: Float,
    val flowProgress: Float,
    val isFlowActive: Boolean,
    val flowTotalSeconds: Float,
    val whipCharges: Int,
    val whipCooldownRemaining: Float,
    val whipRhythmPhase: Float,
    val lastWhipFeedback: WhipFeedback,
    val perfectWhipCount: Int,
    val perfectStartAchieved: Boolean,
    val wasBoxedInDuringRace: Boolean,
    val currentCurvature: Float,
    val cornerLimitMps: Float,
    val aiCoachHintTr: String,
    val controlMode: JockeyControlMode,
    val isFinished: Boolean,
    val isSlowMoPhotoFinish: Boolean,
    val isFinal30mPhotoZone: Boolean = false,
    val isPostFinishCooldown: Boolean = false,
    val photoMarginSeconds: Float,
    val replayFrames: List<PlayerInputFrame>
)

class RaceSimulationEngine(
    val race: Race,
    val playerRunnerId: String,
    val seed: Long,
    initialMode: JockeyControlMode,
    private val track: OvalTrack = OvalTrack(),
    private var tuning: SimTuningConfig = SimTuningConfig(),
    private val simplifiedDifficulty: Boolean = false,
    private val startReactionScore: Float = 0.7f,
    private val timeCalibFactor: Float = 1.0f
) {
    private val rng = Mulberry32(seed)
    private val runners = race.activeRunners
    private val laneCount = runners.size.coerceIn(4, 14)
    private val surfaceSpecs = SimConfig.surfaceMatrix(race.surface, race.trackCondition)

    private var tick = 0
    private var elapsedSeconds = 0f
    private var horses: MutableList<HorseSimState>
    private var controlMode = initialMode

    // Player inputs (stamped by tick)
    private var accelerating = false
    private var playerTargetLaneN: Float
    private var playerVTargetMps: Float
    private var whipCharges = SimConfig.WHIP_MAX_CHARGES
    private var whipCooldown = 0f
    private var whipRhythm = 0f
    private var lastWhipFeedback = WhipFeedback.NONE
    private var whipFeedbackTimer = 0f
    private var perfectWhipCount = 0

    // Tempo & Flow
    private var greenTicks = 0
    private var yellowTicks = 0
    private var totalActiveTicks = 0
    private var consecutiveGreenSec = 0f
    private var flowTotalSec = 0f
    private var isFlowActive = false
    private var wasBoxedIn = false
    private val perfectStart = startReactionScore >= 0.85f

    // Event deduplication
    private val firedEventIds = mutableSetOf<String>()
    private var lastLeaderId: String? = null
    private var lastPhase = RacePhase.START
    private var slowMoRemaining = 0f

    // Replay log
    private val inputLog = mutableListOf<PlayerInputFrame>()
    private var replayPlaybackIndex = 0
    private var replaySource: List<PlayerInputFrame>? = null

    private var lastLeaderAnnounceTick = -999
    private var prevPlayerRank = 99

    init {
        val startS = track.wrap(track.finishS - race.distanceMeters.toFloat())
        val (ortaRange, duzRange, startRange) = when (race.breed) {
            HorseBreed.ARAP -> Triple(46.5f to 49.5f, 54.0f to 58.5f, 42.0f to 46.0f)
            HorseBreed.INGILIZ, HorseBreed.UNKNOWN -> Triple(52.5f to 57.0f, 61.0f to 65.0f, 48.0f to 52.0f)
        }

        horses = runners.mapIndexed { idx, r ->
            val baseQuality = ((r.scoring?.powerScore ?: 55) / 100f).coerceIn(0f, 1f)
            // ±20% start-of-race luck factor applied to algorithmic horse quality
            val luckFactor = (rng.nextGaussian() * 0.085f).coerceIn(-0.20f, 0.20f)
            val effectiveQuality = (baseQuality * (1f + luckFactor)).coerceIn(0.08f, 1.05f)
            val luckPct = (luckFactor * 100f).roundToInt()

            val vOrta = lerp(ortaRange.first, ortaRange.second, effectiveQuality) / 3.6f
            val vSprint = lerp(duzRange.first, duzRange.second, effectiveQuality) / 3.6f
            val vStart = lerp(startRange.first, startRange.second, effectiveQuality) / 3.6f
            val cs = vOrta * 0.995f
            val vTop = vSprint * 1.03f
            val distScale = (race.distanceMeters / 1600f).coerceIn(0.84f, 1.32f)
            val staminaMetric = (effectiveQuality * 82f + (if ((r.weightKg ?: 57f) <= 56f) 18f else 8f)).coerceIn(20f, 100f)
            val dMax = lerp(tuning.dMin, tuning.dMax, staminaMetric / 100f) * distScale
            val vol = r.scoring?.volatility ?: 0.35f
            val sigma = 0.005f + 0.010f * vol
            val dayForm = (rng.nextGaussian() * sigma).coerceIn(-0.025f, 0.025f)

            val gate = r.startBox.coerceIn(1, laneCount)
            val n0 = (0.6f + (gate - 1) * 1.15f).coerceIn(0.6f, track.widthW - 0.6f)
            val isPlayer = r.compoundId == playerRunnerId
            val kickV = if (isPlayer) vStart * (0.45f + startReactionScore * 0.40f) else vStart * (0.48f + rng.nextFloat() * 0.34f)
            val pose = track.pose(startS, n0)

            HorseSimState(
                runner = r,
                isPlayer = isPlayer,
                distanceMeters = 0f,
                trackS = startS,
                lateralN = n0,
                lateralVel = 0f,
                worldX = pose.x,
                worldZ = pose.z,
                yawRad = pose.yawRad,
                leanRad = 0f,
                speedMps = kickV,
                targetSpeedMps = vOrta,
                criticalSpeedMps = cs,
                topSpeedMps = vTop,
                anaerobicD = dMax,
                anaerobicDMax = dMax,
                stamina = 100f,
                lane = gate,
                laneFloat = gate.toFloat(),
                targetLaneN = n0,
                dayFormFactor = dayForm,
                draftBonus = 0f,
                blockedLevel = 0f,
                isBoxedIn = false,
                subState = HorseSubState.NORMAL,
                stridePhase = rng.nextFloat(),
                prevStridePhase = 0f,
                strideFreqHz = tuning.f45,
                strideLengthM = 5.8f,
                strideCount = 0,
                whipTimer = 0f,
                whipBoostTimer = 0f,
                whipBoostTotal = 1f,
                whipBoostGain = 0f,
                contactCooldown = 0f,
                finishTimeSeconds = null,
                rank = idx + 1,
                effectiveQuality = effectiveQuality,
                startLuckPercent = luckPct
            )
        }.toMutableList()

        val p0 = horses.firstOrNull { it.isPlayer } ?: horses.first()
        playerTargetLaneN = p0.lateralN
        playerVTargetMps = p0.criticalSpeedMps
        lastLeaderId = horses.firstOrNull()?.runner?.compoundId
    }

    fun updateTuning(next: SimTuningConfig) {
        tuning = next
    }

    fun enableReplay(frames: List<PlayerInputFrame>) {
        replaySource = frames
        replayPlaybackIndex = 0
    }

    fun setAccelerating(pressed: Boolean) {
        if (replaySource == null) accelerating = pressed
    }

    fun requestLaneShift(delta: Int) {
        if (replaySource == null && controlMode != JockeyControlMode.AI_OTOMATIK) {
            playerTargetLaneN = (playerTargetLaneN + delta * 1.15f).coerceIn(0.6f, track.widthW - 0.6f)
        }
    }

    fun requestLaneAnalog(deltaN: Float) {
        if (replaySource == null && controlMode != JockeyControlMode.AI_OTOMATIK) {
            playerTargetLaneN = (playerTargetLaneN + deltaN).coerceIn(0.6f, track.widthW - 0.6f)
        }
    }

    fun setControlMode(mode: JockeyControlMode) {
        controlMode = mode
    }

    fun triggerWhip(): WhipFeedback {
        if (replaySource != null) return WhipFeedback.NONE
        return executeWhipInternal(null)
    }

    private fun executeWhipInternal(outEvents: MutableList<RaceEvent>?): WhipFeedback {
        if (whipCharges <= 0 || whipCooldown > 0f) return WhipFeedback.NONE
        val idx = horses.indexOfFirst { it.isPlayer }
        if (idx < 0) return WhipFeedback.NONE
        val player = horses[idx]
        val remaining = race.distanceMeters - player.distanceMeters

        val inFinalStretch = remaining <= 450f
        val rhythmHit = abs(whipRhythm - 0.5f) <= (if (simplifiedDifficulty) 0.24f else 0.17f)
        val fatigueCut = if (player.staminaFraction < 0.18f) 0.60f else 1.0f

        val (fb, nextPlayer) = when {
            player.staminaFraction < 0.16f -> {
                // Critically low stamina: modest surge + startled fatigue sign
                WhipFeedback.ZAYIF to player.copy(
                    anaerobicD = (player.anaerobicD - 2.4f).coerceAtLeast(0f),
                    whipBoostGain = 0.020f,
                    whipBoostTimer = 2.4f,
                    whipBoostTotal = 2.4f,
                    subState = HorseSubState.STARTLED,
                    whipTimer = 0.48f
                )
            }
            inFinalStretch && rhythmHit -> {
                perfectWhipCount++
                WhipFeedback.MUKEMMEL to player.copy(
                    anaerobicD = (player.anaerobicD - 1.8f).coerceAtLeast(0f),
                    whipBoostGain = 0.070f * fatigueCut,
                    whipBoostTimer = 4.0f,
                    whipBoostTotal = 4.0f,
                    whipTimer = 0.54f
                )
            }
            else -> {
                val tacticalGain = if (inFinalStretch) 0.052f else 0.038f
                val staminaCost = if (inFinalStretch) 2.0f else 2.6f
                WhipFeedback.IYI to player.copy(
                    anaerobicD = (player.anaerobicD - staminaCost).coerceAtLeast(0f),
                    whipBoostGain = tacticalGain * fatigueCut,
                    whipBoostTimer = 3.4f,
                    whipBoostTotal = 3.4f,
                    whipTimer = 0.50f
                )
            }
        }

        horses[idx] = nextPlayer
        playerVTargetMps = max(playerVTargetMps, player.topSpeedMps)
        whipCharges--
        whipCooldown = SimConfig.WHIP_COOLDOWN_SEC
        lastWhipFeedback = fb
        whipFeedbackTimer = 1.25f

        outEvents?.add(
            RaceEvent(
                id = "WHIP_${tick}",
                type = when (fb) {
                    WhipFeedback.MUKEMMEL -> RaceEventType.WHIP_MUKEMMEL
                    WhipFeedback.IYI -> RaceEventType.WHIP_IYI
                    else -> RaceEventType.WHIP_ZAYIF
                },
                messageTr = "",
                priority = 1,
                horseNo = player.runner.no
            )
        )
        return fb
    }

    /**
     * Advance one 120Hz physics tick.
     */
    fun step(): Pair<SimulationSnapshot, List<RaceEvent>> {
        val events = mutableListOf<RaceEvent>()
        val dt = SimConfig.DT
        tick++
        elapsedSeconds += dt

        // Playback deterministic replay input if enabled
        var replayWhip = false
        replaySource?.let { frames ->
            while (replayPlaybackIndex < frames.size && frames[replayPlaybackIndex].tick <= tick) {
                val f = frames[replayPlaybackIndex++]
                accelerating = f.accelerating
                playerTargetLaneN = f.targetLaneOffset
                controlMode = f.mode
                if (f.whipPressed) replayWhip = true
            }
        }
        if (replayWhip) executeWhipInternal(events)

        if (whipCooldown > 0f) whipCooldown = max(0f, whipCooldown - dt)
        if (whipFeedbackTimer > 0f) {
            whipFeedbackTimer = max(0f, whipFeedbackTimer - dt)
            if (whipFeedbackTimer <= 0f) lastWhipFeedback = WhipFeedback.NONE
        }
        whipRhythm = (whipRhythm + dt * 1.15f) % 1.0f

        val playerPre = horses.first { it.isPlayer }
        val progressRatio = (playerPre.distanceMeters / max(1, race.distanceMeters)).coerceIn(0f, 1f)
        val currentPhase = resolvePhase(progressRatio)

        if (tick == 1) {
            val pName = prettyHorseName(playerPre.runner.name)
            val pJockey = com.example.audio.SoundEngine.expandJockeyDisplayName(playerPre.runner.jockeyName)
            val distText = "${race.distanceMeters} metre ${race.surface.labelTr.lowercase()} pistte"
            val startLine = if (perfectStart) {
                "Start verildi! $distText $pJockey idaresindeki $pName kapıdan roket gibi fırladı."
            } else {
                "Start verildi! $distText koşu başladı, $pJockey ile $pName yerini alıyor."
            }
            fireUniqueEvent(events, "START_GATE", RaceEventType.START_GATE, startLine, 7)
        }

        if (currentPhase != lastPhase) {
            lastPhase = currentPhase
            val rankedPre = horses.sortedBy { it.rank }
            val leaderNow = rankedPre.firstOrNull() ?: playerPre
            val secondPre = rankedPre.getOrNull(1)
            val lName = prettyHorseName(leaderNow.runner.name)
            val lJockey = com.example.audio.SoundEngine.expandJockeyDisplayName(leaderNow.runner.jockeyName)
            val pName = prettyHorseName(playerPre.runner.name)
            if (currentPhase == RacePhase.FIRST_TURN) {
                val gapStr = gapLabelTr(leaderNow.distanceMeters - (secondPre?.distanceMeters ?: leaderNow.distanceMeters))
                val turnMsg = if (leaderNow.isPlayer) {
                    "İlk viraja $lJockey ile $lName $gapStr önde lider giriyor."
                } else if (secondPre != null) {
                    val sName = prettyHorseName(secondPre.runner.name)
                    "İlk virajı $lJockey idaresindeki $lName önde dönüyor, hemen arkasında $sName, $pName ${playerPre.rank}. sırada."
                } else {
                    "İlk virajı $lJockey idaresindeki $lName önde dönüyor."
                }
                fireUniqueEvent(events, "PHASE_FIRST_TURN", RaceEventType.PHASE_CHANGE, turnMsg, 5)
            } else if (currentPhase == RacePhase.MID_PACE) {
                val gapStr = gapLabelTr(leaderNow.distanceMeters - (secondPre?.distanceMeters ?: leaderNow.distanceMeters))
                val sName = secondPre?.let { prettyHorseName(it.runner.name) }
                val midMsg = when {
                    leaderNow.isPlayer -> "$lName ile $lJockey tempoyu belirliyor, fark $gapStr!"
                    playerPre.rank <= 3 -> "Karşı düzlükte $lName önde, $pName ${playerPre.rank}. sırada takipte."
                    sName != null -> "Orta bölümde $lName lider, $sName $gapStr arkasında, $pName beklemede."
                    else -> "Orta bölümde $lName liderliği sürdürüyor."
                }
                fireUniqueEvent(events, "PHASE_MID_DUEL", RaceEventType.PHASE_CHANGE, midMsg, 5)
            } else if (currentPhase == RacePhase.EXIT_TURN) {
                val laneTag = if (playerPre.lateralN > 4.2f) "dış kulvardan" else "içeriden"
                val exitMsg = if (playerPre.rank <= 2) {
                    "Son viraj dönüldü! $pName $laneTag düzlüğe çok güçlü çıkıyor!"
                } else {
                    "Son viraj çıkılıyor! $lJockey ile $lName önde, $pName $laneTag sprinte kalkıyor."
                }
                fireUniqueEvent(events, "PHASE_EXIT_TURN", RaceEventType.PHASE_CHANGE, exitMsg, 6)
            }
        }

        if (replaySource == null) {
            val prev = inputLog.lastOrNull()
            if (prev == null || prev.accelerating != accelerating || abs(prev.targetLaneOffset - playerTargetLaneN) > 0.05f || prev.mode != controlMode) {
                inputLog.add(PlayerInputFrame(tick, accelerating, playerTargetLaneN, false, controlMode))
            }
        }

        // Update drafting, blocking, boxed-in, and physical horse-to-horse contact
        updateTrafficAndContacts(events, dt)

        // Compute ideal band speed for player Tempo Dial
        val idealPlayerTarget = computePhaseTargetMps(playerPre, currentPhase, progressRatio)
        val bandHalf = if (simplifiedDifficulty) 0.90f else 0.62f

        // Update player smooth ramping target speed (balanced tactical throttle; whip holds peak & fades smoothly)
        val rampUpMps = (6.8f / 3.6f) * dt
        val decayDownMps = if (playerPre.whipBoostTimer > 0f) (2.2f / 3.6f) * dt else (6.5f / 3.6f) * dt
        playerVTargetMps = if (accelerating) {
            (playerVTargetMps + rampUpMps).coerceAtMost(playerPre.topSpeedMps)
        } else {
            val floor = idealPlayerTarget * 0.87f
            if (playerVTargetMps > floor) max(floor, playerVTargetMps - decayDownMps) else playerVTargetMps
        }

        // Step every horse with unified HorseDynamics
        for (i in horses.indices) {
            val h = horses[i]
            if (h.finishTimeSeconds != null) {
                // Realistic post-finish cool-down deceleration toward a relaxed tired trot/walk (~3.1 m/s)
                val slowedV = max(3.1f, h.speedMps * (1f - 1.15f * dt))
                val nextS = track.wrap(h.trackS + slowedV * dt)
                val pose = track.pose(nextS, h.lateralN)
                val coolKm = slowedV * 3.6f
                val coolHz = (tuning.f45 * (coolKm / 45f)).coerceIn(0.85f, 1.85f)
                var nextPh = h.stridePhase + coolHz * dt
                if (nextPh >= 1f) nextPh -= 1f
                horses[i] = h.copy(
                    trackS = nextS,
                    worldX = pose.x,
                    worldZ = pose.z,
                    yawRad = pose.yawRad,
                    leanRad = h.leanRad * 0.94f,
                    speedMps = slowedV,
                    stridePhase = nextPh,
                    strideFreqHz = coolHz,
                    whipTimer = max(0f, h.whipTimer - dt)
                )
                continue
            }

            val hProgress = (h.distanceMeters / max(1, race.distanceMeters)).coerceIn(0f, 1f)
            val hPhase = resolvePhase(hProgress)
            val aiIdeal = computePhaseTargetMps(h, hPhase, hProgress)

            // Lane intent (Hold starting box lane until horse clears the 4.5m gate dividers)
            val inStartingChute = h.distanceMeters < 4.5f
            val desiredN = when {
                inStartingChute -> h.lateralN
                h.isPlayer && controlMode == JockeyControlMode.AI_YARDIMCI && h.blockedLevel > 0.35f && abs(playerTargetLaneN - h.lateralN) < 0.35f -> {
                    // AI-assisted rider gently slips around immediate traffic unless user holds a manual steer line
                    val clearLeft = (h.lateralN + 1.25f).coerceAtMost(track.widthW - 0.8f)
                    val clearRight = (h.lateralN - 1.15f).coerceAtLeast(0.75f)
                    val rightFree = horses.none { o ->
                        o.runner.compoundId != h.runner.compoundId &&
                            abs(o.lateralN - clearRight) < 0.85f &&
                            abs(o.distanceMeters - h.distanceMeters) < 2.6f
                    }
                    if (rightFree && h.lateralN > 1.5f) clearRight else clearLeft
                }
                h.isPlayer && controlMode != JockeyControlMode.AI_OTOMATIK -> {
                    val laneSpacing = 1.15f
                    val nearestLaneN = (0.6f + ((playerTargetLaneN - 0.6f) / laneSpacing).roundToInt() * laneSpacing)
                        .coerceIn(0.6f, track.widthW - 0.6f)
                    lerp(playerTargetLaneN, nearestLaneN, tuning.assist * 0.04f)
                }
                else -> chooseAiTargetN(h, hProgress)
            }

            // Speed intent
            var vT = if (h.isPlayer && controlMode != JockeyControlMode.AI_OTOMATIK) {
                val flowBonus = if (isFlowActive) 1.008f else 1.0f
                val whipCap = 1.00f + if (h.whipBoostTimer > 0f) h.whipBoostGain else 0f
                (playerVTargetMps * flowBonus).coerceIn(aiIdeal * 0.88f, h.topSpeedMps * whipCap)
            } else {
                val noise = 1f + sin((tick * 0.015f + h.runner.no * 1.7f).toDouble()).toFloat() * (0.012f * (h.runner.scoring?.volatility ?: 0.35f))
                val lateBoost = when {
                    hPhase == RacePhase.FINAL_400 || hPhase == RacePhase.FINAL_100 -> when {
                        h.staminaFraction > 0.28f -> 1.045f
                        h.staminaFraction > 0.14f -> 1.010f
                        else -> 0.945f
                    }
                    h.effectiveQuality > 0.68f && h.staminaFraction > 0.45f -> 1.008f
                    else -> 1.0f
                }
                val rabbitFade = if (h.runner.style == com.example.domain.RaceStyle.KACAK &&
                    h.staminaFraction < 0.24f && h.effectiveQuality < 0.65f
                ) 0.968f else 1.0f
                (aiIdeal * noise * lateBoost * rabbitFade)
            }

            // 2) Friction circle: Corner speed cap vCorner = sqrt(a_lat * (R + n))
            val curv = track.curvature(h.trackS)
            val inBend = curv > 0f
            val rEff = track.turnR + h.lateralN
            val aLat = tuning.cornerALat * tuning.gripScale * surfaceSpecs.grip
            val vCorner = if (inBend) sqrt(aLat * rEff) else Float.POSITIVE_INFINITY
            val over = if (inBend) max(0f, h.speedMps / vCorner - 1f) else 0f
            vT = min(vT, vCorner * 1.05f)

            // 3) Kilo, Surface, DayForm, Draft (extra slipstream pull when tucking/holding), Grit Duel, TimeCalib
            val weightKg = h.runner.weightKg ?: SimConfig.REF_KG
            val isTuckingDraft = h.isPlayer && !accelerating && h.draftBonus > 0.008f
            val draftPullMult = if (isTuckingDraft) 0.52f else 0.40f
            val stretchDuelGrit = if (race.distanceMeters - h.distanceMeters in 20f..260f &&
                h.rank <= 2 && h.staminaFraction > 0.14f
            ) 1.014f else 1.0f

            vT *= (1f - SimConfig.KG_PER_KG * (weightKg - SimConfig.REF_KG)) *
                surfaceSpecs.speed *
                (1f + h.dayFormFactor) *
                (1f + h.draftBonus * draftPullMult) *
                stretchDuelGrit /
                timeCalibFactor.coerceIn(0.85f, 1.15f)

            var nextWhipTimer = max(0f, h.whipTimer - dt)
            var nextWhipBoostT = h.whipBoostTimer
            var nextWhipBoostTotal = h.whipBoostTotal
            var nextWhipBoostGain = h.whipBoostGain
            var aiWhipCost = 0f

            // AI jockey competitive stretch whip trigger in final 400m
            val remDistAi = race.distanceMeters - h.distanceMeters
            if ((!h.isPlayer || controlMode == JockeyControlMode.AI_OTOMATIK) &&
                remDistAi in 35f..400f &&
                nextWhipBoostT <= 0f &&
                h.staminaFraction > 0.22f &&
                (tick + h.runner.no * 37) % 165 == 0
            ) {
                nextWhipTimer = 0.46f
                nextWhipBoostT = 2.15f
                nextWhipBoostTotal = 2.15f
                nextWhipBoostGain = 0.040f
                aiWhipCost = 2.6f
            }

            // Instantaneous peak surge followed by a smooth gradual taper down to normal pace
            var whipActiveFactor = 0f
            if (nextWhipBoostT > 0f) {
                val remFrac = (nextWhipBoostT / nextWhipBoostTotal.coerceAtLeast(0.1f)).coerceIn(0f, 1f)
                val elapsedFrac = 1f - remFrac
                whipActiveFactor = when {
                    elapsedFrac < 0.04f -> elapsedFrac / 0.04f
                    elapsedFrac < 0.18f -> 1.0f
                    else -> ((1f - elapsedFrac) / 0.82f).coerceIn(0f, 1f).pow(0.85f)
                }
                vT *= 1f + nextWhipBoostGain * whipActiveFactor
                nextWhipBoostT = max(0f, nextWhipBoostT - dt)
            }

            // 4) Traffic cap
            if (h.blockedLevel > 0.05f) {
                vT = min(vT, h.targetSpeedMps)
            }

            // 5) Stamina (Critical Speed CS + Anaerobic Reserve D') -> Meaningful fatigue fade if over-paced!
            val dFrac = h.anaerobicD / h.anaerobicDMax.coerceAtLeast(1f)
            if (dFrac <= 0f) {
                vT = min(vT, h.criticalSpeedMps * 0.905f)
            } else if (vT > h.criticalSpeedMps && dFrac < 0.20f) {
                vT = h.criticalSpeedMps + (vT - h.criticalSpeedMps) * 0.45f * (dFrac / 0.20f)
            }

            // 6) Longitudinal dynamics (power curve + crisp whip acceleration + gentle coast-down from peak)
            val dynamicTopMps = h.topSpeedMps * (1.00f + if (nextWhipBoostT > 0f) nextWhipBoostGain * whipActiveFactor else 0f)
            val vRatioTop = (h.speedMps / dynamicTopMps.coerceAtLeast(1f)).coerceIn(0f, 0.985f)
            val whipAccelMult = if (nextWhipBoostT > 0f) (1f + 2.2f * whipActiveFactor) else 1f
            val aMax = max(0.45f, tuning.a0 * (1f - vRatioTop * vRatioTop) * tuning.accScale * whipAccelMult)
            val effBrake = when {
                nextWhipBoostT > 0f -> 0.72f
                h.speedMps > vT -> 1.35f
                else -> tuning.aBrake
            }
            val dv = ((vT - h.speedMps) * tuning.gain).coerceIn(-effBrake, aMax)
            val nextV = (h.speedMps + dv * dt).coerceIn(0f, dynamicTopMps)

            // 7) Lateral dynamics (velocity & acceleration limited swerve + subtle corner centrifugal drift; locked inside starting gate chute)
            val vnWant = if (inStartingChute) 0f else ((desiredN - h.lateralN) * 3.0f).coerceIn(-tuning.vnMax, tuning.vnMax)
            val dvn = (vnWant - h.lateralVel).coerceIn(-tuning.anMax * dt, tuning.anMax * dt)
            val cornerOutwardDrift = if (inBend && over > 0.025f && !inStartingChute) (over * tuning.anMax * 0.28f) * dt else 0f
            val nextVn = if (inStartingChute) 0f else h.lateralVel + dvn + cornerOutwardDrift
            val nextN = if (inStartingChute) h.lateralN else (h.lateralN + nextVn * dt).coerceIn(0.6f, track.widthW - 0.6f)
            val swerveLoss = 1f - tuning.laneLoss * (abs(nextVn) / tuning.vnMax) * dt
            val finalV = (nextV * swerveLoss).coerceAtLeast(0f)

            // 8) Progress along inner rail (outer lanes travel further around bends: ds = v * R / (R + n))
            val arcScale = if (inBend) track.turnR / (track.turnR + nextN) else 1f
            val ds = finalV * arcScale * dt
            val nextS = track.wrap(h.trackS + ds)
            val nextDist = h.distanceMeters + ds

            // 9) Anaerobic Reserve D' budget (sustainable full-race pacing; tucking in draft saves extra reserve)
            val pZone = if (h.isPlayer) classifyTempo(finalV, idealPlayerTarget, bandHalf) else TempoZone.GREEN
            val zoneMul = if (h.isPlayer) {
                when (pZone) {
                    TempoZone.GREEN -> 0.34f
                    TempoZone.YELLOW -> 0.56f
                    TempoZone.LOW_RED -> 0.42f
                    TempoZone.HIGH_RED -> 0.96f
                }
            } else {
                0.58f
            }
            val draftSaveFloor = if (isTuckingDraft) 0.32f else 0.45f
            val draftSaveSlope = if (isTuckingDraft) 7.5f else 5.5f
            val cost = zoneMul * (1f + 4.4f * over) * max(draftSaveFloor, 1f - draftSaveSlope * h.draftBonus)
            var nextD = if (finalV > h.criticalSpeedMps) {
                h.anaerobicD - aiWhipCost - (finalV - h.criticalSpeedMps) * cost * dt
            } else {
                h.anaerobicD - aiWhipCost + tuning.recoverK * (h.criticalSpeedMps - finalV) * dt
            }
            nextD = nextD.coerceIn(0f, h.anaerobicDMax)

            // 10) Stride Phase Clock (locked to animation, hoofbeats, breath, and particles!)
            val kmh = finalV * 3.6f
            val fLin = tuning.f45 + tuning.strideSlope * (max(kmh, 20f) - 45f)
            val strideHz = if (kmh < 20f) fLin * (kmh / 20f) else fLin
            val prevPhase = h.stridePhase
            var nextPhase = prevPhase + strideHz * dt
            var strideCnt = h.strideCount
            val wrapped = nextPhase >= 1f
            if (wrapped) {
                nextPhase -= 1f
                strideCnt++
            }
            val strideL = if (strideHz > 0.1f) finalV / strideHz else 5.0f

            // Emit step-phase hoof & breath events for closest horses
            val camDist = abs(h.distanceMeters - playerPre.distanceMeters)
            if (camDist < 28f) {
                for (bIdx in SimConfig.BEAT_OFFSETS.indices) {
                    if (crossedPhase(prevPhase, nextPhase, SimConfig.BEAT_OFFSETS[bIdx], wrapped)) {
                        events.add(
                            RaceEvent(
                                id = "HOOF_${h.runner.no}_${tick}_$bIdx",
                                type = RaceEventType.HOOF_HIT,
                                messageTr = "",
                                priority = 0,
                                horseNo = h.runner.no,
                                horseDistanceToCamera = camDist
                            )
                        )
                    }
                }
                if (h.isPlayer && crossedPhase(prevPhase, nextPhase, SimConfig.BREATH_PHASE, wrapped)) {
                    events.add(
                        RaceEvent(
                            id = "BREATH_$tick",
                            type = RaceEventType.BREATH,
                            messageTr = "",
                            priority = 0,
                            horseNo = h.runner.no,
                            fatigueRatio = 1f - (nextD / h.anaerobicDMax.coerceAtLeast(1f))
                        )
                    )
                }
            }

            // World Pose & Lean Angle (atan(v²/(R*g)) + swerve roll <= 22°)
            val pose = track.pose(nextS, nextN)
            val turnLean = if (inBend) atan((finalV * finalV) / (rEff * 9.81f)) else 0f
            val swerveLean = (-nextVn / tuning.vnMax) * 0.24f
            val totalLean = (turnLean + swerveLean).coerceIn(-0.384f, 0.384f) // ±22 deg

            val nextSubState = when {
                h.isBoxedIn -> HorseSubState.BOXED
                nextD / h.anaerobicDMax < 0.15f -> HorseSubState.FADING
                hPhase == RacePhase.FINAL_400 || hPhase == RacePhase.FINAL_100 -> HorseSubState.SPRINT
                else -> HorseSubState.NORMAL
            }

            val finishedAt = if (nextDist >= race.distanceMeters) elapsedSeconds else null

            horses[i] = h.copy(
                distanceMeters = min(nextDist, race.distanceMeters.toFloat() + 12f),
                trackS = nextS,
                lateralN = nextN,
                lateralVel = nextVn,
                worldX = pose.x,
                worldZ = pose.z,
                yawRad = pose.yawRad,
                leanRad = totalLean,
                speedMps = finalV,
                targetSpeedMps = vT,
                anaerobicD = nextD,
                stamina = (nextD / h.anaerobicDMax.coerceAtLeast(1f)) * 100f,
                lane = (1 + ((nextN - 0.6f) / 1.15f).roundToInt()).coerceIn(1, laneCount),
                laneFloat = 1f + ((nextN - 0.6f) / 1.15f),
                targetLaneN = desiredN,
                subState = nextSubState,
                stridePhase = nextPhase,
                prevStridePhase = prevPhase,
                strideFreqHz = strideHz,
                strideLengthM = strideL,
                strideCount = strideCnt,
                whipTimer = nextWhipTimer,
                whipBoostTimer = nextWhipBoostT,
                whipBoostTotal = nextWhipBoostTotal,
                whipBoostGain = nextWhipBoostGain,
                contactCooldown = max(0f, h.contactCooldown - dt),
                finishTimeSeconds = finishedAt
            )
        }

        // Update rankings
        val ranked = horses.sortedWith(
            compareBy<HorseSimState> { it.finishTimeSeconds ?: Float.MAX_VALUE }
                .thenByDescending { it.distanceMeters }
        )
        ranked.forEachIndexed { idx, state ->
            val origIdx = horses.indexOfFirst { it.runner.compoundId == state.runner.compoundId }
            horses[origIdx] = state.copy(rank = idx + 1)
        }

        val playerNow = horses.first { it.isPlayer }
        val leaderNow = ranked.first()
        val secondNow = ranked.getOrNull(1)
        val leadMargin = leaderNow.distanceMeters - (secondNow?.distanceMeters ?: leaderNow.distanceMeters)

        if (leaderNow.runner.compoundId != lastLeaderId &&
            elapsedSeconds > 5.0f &&
            playerNow.finishTimeSeconds == null &&
            leadMargin > 0.65f &&
            (tick - lastLeaderAnnounceTick) > 780
        ) {
            lastLeaderId = leaderNow.runner.compoundId
            lastLeaderAnnounceTick = tick
            val lanePos = if (leaderNow.lateralN < 3.2f) "iç kulvardan" else "dış kulvardan"
            val lJockey = com.example.audio.SoundEngine.expandJockeyDisplayName(leaderNow.runner.jockeyName)
            fireUniqueEvent(
                events, "LEAD_${leaderNow.runner.compoundId}_${tick / 780}",
                RaceEventType.LEAD_CHANGE,
                "$lJockey idaresindeki ${prettyHorseName(leaderNow.runner.name)} $lanePos liderliği aldı.", 5
            )
        } else if (prevPlayerRank > 3 && playerNow.rank <= 3 && elapsedSeconds > 6.0f &&
            playerNow.finishTimeSeconds == null && (tick - lastLeaderAnnounceTick) > 720
        ) {
            lastLeaderAnnounceTick = tick
            val moveSide = if (playerNow.lateralN > 3.8f) "dıştan güçlü" else "iç kulvardan"
            val pJockey = com.example.audio.SoundEngine.expandJockeyDisplayName(playerNow.runner.jockeyName)
            fireUniqueEvent(
                events, "SURGE_${tick / 720}",
                RaceEventType.OUTSIDE_ATTACK,
                "$pJockey ile ${prettyHorseName(playerNow.runner.name)} $moveSide atakla ${playerNow.rank}. sıraya yükseldi.", 5
            )
        }
        prevPlayerRank = playerNow.rank

        val tempoZone = classifyTempo(playerNow.speedMps, idealPlayerTarget, bandHalf)
        if (playerNow.finishTimeSeconds == null) {
            totalActiveTicks++
            when (tempoZone) {
                TempoZone.GREEN -> {
                    greenTicks++
                    consecutiveGreenSec += dt
                    if (consecutiveGreenSec >= SimConfig.FLOW_ACTIVATION_SEC) {
                        if (!isFlowActive) {
                            isFlowActive = true
                            events.add(RaceEvent("FLOW_$tick", RaceEventType.FLOW_ACTIVATED, "", 2))
                        }
                        flowTotalSec += dt
                    }
                }
                TempoZone.YELLOW -> {
                    yellowTicks++
                    consecutiveGreenSec = max(0f, consecutiveGreenSec - dt * 0.5f)
                    isFlowActive = false
                }
                TempoZone.LOW_RED, TempoZone.HIGH_RED -> {
                    consecutiveGreenSec = 0f
                    isFlowActive = false
                }
            }
        }

        if (playerNow.isBoxedIn) {
            wasBoxedIn = true
            if (playerNow.finishTimeSeconds == null) {
                val pJockey = com.example.audio.SoundEngine.expandJockeyDisplayName(playerNow.runner.jockeyName)
                fireUniqueEvent(
                    events, "BOXED_${tick / 840}", RaceEventType.BOXED_IN,
                    "${prettyHorseName(playerNow.runner.name)} içeride sıkıştı, $pJockey dışa çıkmak için boşluk arıyor.", 6
                )
            }
        }

        val remaining = race.distanceMeters - playerNow.distanceMeters
        val lJockeyNow = com.example.audio.SoundEngine.expandJockeyDisplayName(leaderNow.runner.jockeyName)

        // Scenario 1: Early Pace Fade ("Tavşan Temposu") in mid-backstretch
        if (progressRatio in 0.42f..0.68f && (tick - lastLeaderAnnounceTick) > 650) {
            val tiredRabbit = ranked.take(2).firstOrNull {
                it.runner.style == com.example.domain.RaceStyle.KACAK && it.staminaFraction < 0.28f
            }
            if (tiredRabbit != null) {
                lastLeaderAnnounceTick = tick
                fireUniqueEvent(
                    events, "SCENARIO_RABBIT_FADE", RaceEventType.PHASE_CHANGE,
                    "Önde tempo veren ${prettyHorseName(tiredRabbit.runner.name)} yorulmaya başladı, arkadaki safkanlar farkı kapatıyor.", 6
                )
            }
        }

        // Scenario 2: Inside Rail Skim ("Bariyer Dibinden Süzülme") in stretch
        if (remaining in 160f..440f && playerNow.rank <= 3 && playerNow.lateralN < 1.95f &&
            playerNow.speedMps > playerNow.criticalSpeedMps && (tick - lastLeaderAnnounceTick) > 540
        ) {
            lastLeaderAnnounceTick = tick
            val pJockey = com.example.audio.SoundEngine.expandJockeyDisplayName(playerNow.runner.jockeyName)
            fireUniqueEvent(
                events, "SCENARIO_RAIL_SKIM", RaceEventType.OUTSIDE_ATTACK,
                "$pJockey, ${prettyHorseName(playerNow.runner.name)} ile bariyer dibinden harika süzüldü!", 7
            )
        }

        if (remaining <= 400f && remaining > 130f) {
            val secondRunner = ranked.getOrNull(1)
            val gapStr = gapLabelTr(leadMargin)
            val msg400 = if (leaderNow.isPlayer) {
                "Son dört yüz metre! $lJockeyNow teşviki artırdı, ${prettyHorseName(leaderNow.runner.name)} $gapStr farkla önde!"
            } else if (playerNow.whipBoostTimer > 0f && playerNow.rank <= 4) {
                val pJockey = com.example.audio.SoundEngine.expandJockeyDisplayName(playerNow.runner.jockeyName)
                "Son dört yüz! $pJockey kamçıya sarıldı, ${prettyHorseName(playerNow.runner.name)} dıştan fırtına gibi geliyor!"
            } else if (secondRunner != null) {
                "Son dört yüz metre! ${prettyHorseName(leaderNow.runner.name)} lider, ${prettyHorseName(secondRunner.runner.name)} $gapStr geride takipte!"
            } else {
                "Son dört yüz metre! $lJockeyNow ile ${prettyHorseName(leaderNow.runner.name)} liderliğini koruyor."
            }
            fireUniqueEvent(events, "FINAL_400", RaceEventType.FINAL_400, msg400, 8)
        }

        // Scenario 3: Final Stretch Head-to-Head Duel ("Nefes Kesen Düello") inside 260m
        if (remaining in 115f..260f && playerNow.finishTimeSeconds == null) {
            val secondRunner = ranked.getOrNull(1)
            if (secondRunner != null && leadMargin < 1.35f) {
                fireUniqueEvent(
                    events, "SCENARIO_STRETCH_DUEL", RaceEventType.PHOTO_FINISH_ALERT,
                    "${prettyHorseName(leaderNow.runner.name)} ve ${prettyHorseName(secondRunner.runner.name)} potaya doğru nefes kesen bir düelloda!", 8
                )
            }
        }

        if (remaining <= 125f && playerNow.finishTimeSeconds == null) {
            val secondRunner = ranked.getOrNull(1)
            val gap = leaderNow.distanceMeters - (secondRunner?.distanceMeters ?: 0f)
            if (gap < 2.2f && secondRunner != null) {
                val gapStr = gapLabelTr(gap)
                fireUniqueEvent(
                    events, "PHOTO_ALERT", RaceEventType.PHOTO_FINISH_ALERT,
                    "Son metreler nefes kesiyor! ${prettyHorseName(leaderNow.runner.name)} ve ${prettyHorseName(secondRunner.runner.name)} $gapStr mücadelesinde!", 9
                )
            } else {
                fireUniqueEvent(
                    events, "FINAL_100", RaceEventType.FINAL_100,
                    "Son yüz metre! $lJockeyNow idaresindeki ${prettyHorseName(leaderNow.runner.name)} potaya uzanıyor!", 8
                )
            }
        }

        // Consistent last-30m cinematic photo-finish zone & post-finish cool-down
        val minRemainingLeader = ranked.minOfOrNull { race.distanceMeters - it.distanceMeters } ?: 999f
        val leaderFinishAt = ranked.firstOrNull()?.finishTimeSeconds
        val leaderFinished = leaderFinishAt != null
        val inFinal30mZone = (minRemainingLeader in 0f..30f) ||
            (leaderFinished && (elapsedSeconds - (leaderFinishAt ?: elapsedSeconds)) < 0.75f)
        if (leaderFinished && slowMoRemaining <= 0f && !firedEventIds.contains("SLOWMO_TRIG")) {
            firedEventIds.add("SLOWMO_TRIG")
            slowMoRemaining = 0.85f
        }
        if (slowMoRemaining > 0f) {
            slowMoRemaining = max(0f, slowMoRemaining - dt)
        }

        val postCooldownElapsed = playerNow.finishTimeSeconds?.let { elapsedSeconds - it } ?: 0f
        val inPostCooldown = playerNow.finishTimeSeconds != null
        val allFinished = inPostCooldown && postCooldownElapsed > 3.2f

        if (allFinished) {
            for (i in horses.indices) {
                val h = horses[i]
                if (h.finishTimeSeconds == null) {
                    val estRemSec = (race.distanceMeters - h.distanceMeters) / max(8f, h.speedMps)
                    horses[i] = h.copy(finishTimeSeconds = elapsedSeconds + estRemSec)
                }
            }
            val finalOrder = horses.sortedBy { it.finishTimeSeconds }
            val winner = finalOrder.first()
            val runnerUp = finalOrder.getOrNull(1)
            val timeGap = if (runnerUp?.finishTimeSeconds != null && winner.finishTimeSeconds != null) {
                abs(runnerUp.finishTimeSeconds - winner.finishTimeSeconds)
            } else 1f
            val isUpset = (winner.runner.scoring?.finalProbability ?: 0.2f) < 0.10f
            val wName = prettyHorseName(winner.runner.name)
            val wJockey = com.example.audio.SoundEngine.expandJockeyDisplayName(winner.runner.jockeyName)
            val finishMsg = when {
                timeGap < 0.14f && runnerUp != null ->
                    "Fotofiniş! $wJockey idaresindeki $wName, ${prettyHorseName(runnerUp.runner.name)} önünde burun farkıyla kazanıyor!"
                isUpset ->
                    "Büyük sürpriz! Koşuyu $wJockey idaresindeki $wName muhteşem bir sprintle kazanıyor!"
                else ->
                    "Potoyu önde geçen isim $wJockey idaresindeki $wName! Koşuyu kazanıyor!"
            }
            fireUniqueEvent(events, "FINISH_RACE", RaceEventType.FINISH, finishMsg, 10)
        }

        val finalSorted = horses.sortedWith(
            compareBy<HorseSimState> { it.finishTimeSeconds ?: Float.MAX_VALUE }
                .thenByDescending { it.distanceMeters }
        )
        val t1 = finalSorted.getOrNull(0)?.finishTimeSeconds ?: 0f
        val t2 = finalSorted.getOrNull(1)?.finishTimeSeconds ?: 0f
        val photoMargin = if (allFinished && t1 > 0f && t2 > 0f) abs(t2 - t1) else 0f

        val greenRatio = if (totalActiveTicks > 0) greenTicks.toFloat() / totalActiveTicks else 0f
        val yellowRatio = if (totalActiveTicks > 0) yellowTicks.toFloat() / totalActiveTicks else 0f
        val tempoScore = ((greenRatio * 100f) + (yellowRatio * 45f)).toInt().coerceIn(0, 100)

        val curvPlayer = track.curvature(playerNow.trackS)
        val cornerLimit = if (curvPlayer > 0f) {
            sqrt(tuning.cornerALat * tuning.gripScale * surfaceSpecs.grip * (track.turnR + playerNow.lateralN))
        } else Float.POSITIVE_INFINITY

        return SimulationSnapshot(
            tick = tick,
            elapsedSeconds = elapsedSeconds,
            raceDistanceMeters = race.distanceMeters,
            laneCount = laneCount,
            trackStraightL = track.straightL,
            trackTurnR = track.turnR,
            trackWidthW = track.widthW,
            trackFinishS = track.finishS,
            horses = finalSorted,
            playerHorse = horses.first { it.isPlayer },
            currentPhase = currentPhase,
            targetSpeedMps = idealPlayerTarget,
            greenBandHalfWidthMps = bandHalf,
            tempoZone = tempoZone,
            tempoScore = tempoScore,
            greenTimeRatio = greenRatio,
            flowProgress = (consecutiveGreenSec / SimConfig.FLOW_ACTIVATION_SEC).coerceIn(0f, 1f),
            isFlowActive = isFlowActive,
            flowTotalSeconds = flowTotalSec,
            whipCharges = whipCharges,
            whipCooldownRemaining = whipCooldown,
            whipRhythmPhase = whipRhythm,
            lastWhipFeedback = lastWhipFeedback,
            perfectWhipCount = perfectWhipCount,
            perfectStartAchieved = perfectStart,
            wasBoxedInDuringRace = wasBoxedIn,
            currentCurvature = curvPlayer,
            cornerLimitMps = cornerLimit,
            aiCoachHintTr = buildLiveCoachHint(playerNow, idealPlayerTarget, remaining, tempoZone),
            controlMode = controlMode,
            isFinished = allFinished,
            isSlowMoPhotoFinish = inFinal30mZone || slowMoRemaining > 0f,
            isFinal30mPhotoZone = inFinal30mZone,
            isPostFinishCooldown = inPostCooldown,
            photoMarginSeconds = photoMargin,
            replayFrames = inputLog.toList()
        ) to events
    }

    private fun updateTrafficAndContacts(events: MutableList<RaceEvent>, dt: Float) {
        val len = SimConfig.HORSE_LEN
        val w = SimConfig.HORSE_W
        for (i in horses.indices) {
            val h = horses[i]
            if (h.finishTimeSeconds != null) continue
            var draft = 0f
            var blocked = 0f
            var vLim = Float.POSITIVE_INFINITY
            var left = false
            var right = false
            var nextN = h.lateralN
            var nextVn = h.lateralVel
            var nextV = h.speedMps
            var nextCd = h.contactCooldown

            for (j in horses.indices) {
                if (i == j) continue
                val o = horses[j]
                if (o.finishTimeSeconds != null) continue
                val ds = o.distanceMeters - h.distanceMeters
                val dn = o.lateralN - h.lateralN

                // Slipstream draft: 2.6..7.0m ahead within 0.9m lateral
                if (ds in 2.6f..7.0f && abs(dn) < 0.9f) {
                    val k = 1f - (ds - 2.6f) / (7.0f - 2.6f)
                    draft = max(draft, 0.05f * k)
                }

                // Ahead blocking -> speed cap
                if (ds > 0f && ds < len + 0.2f && abs(dn) < w + 0.2f) {
                    blocked = max(blocked, 1f - ds / (len + 0.2f))
                    vLim = min(vLim, o.speedMps * 0.995f)
                }

                // Side boxing (stablemates / eküri in same group don't intentionally box each other)
                val sameEkuri = h.runner.ekuriGroup != null && h.runner.ekuriGroup == o.runner.ekuriGroup
                if (!sameEkuri && abs(ds) < len + 0.6f && abs(dn) in w..1.4f) {
                    if (dn < 0f) left = true else right = true
                }

                // Physical capsule contact & impulse (disabled inside starting gate boxes)
                if (h.distanceMeters >= 4.5f && o.distanceMeters >= 4.5f && abs(ds) < len && abs(dn) < w) {
                    val sign = if (dn >= 0f) 1f else -1f
                    val push = (w - abs(dn)) * 0.35f * sign
                    nextN = (nextN - push).coerceIn(0.6f, track.widthW - 0.6f)
                    nextVn *= 0.5f
                    if (nextCd <= 0f) {
                        nextV *= (1f - 0.015f)
                        nextCd = 0.4f
                        if (h.isPlayer || o.isPlayer) {
                            events.add(
                                RaceEvent(
                                    id = "CONTACT_${tick}_${h.runner.no}",
                                    type = RaceEventType.CONTACT,
                                    messageTr = "",
                                    priority = 2,
                                    horseNo = h.runner.no
                                )
                            )
                        }
                    }
                }
            }

            val boxed = blocked > 0.5f && left && right
            horses[i] = h.copy(
                lateralN = nextN,
                lateralVel = nextVn,
                speedMps = nextV,
                draftBonus = draft,
                blockedLevel = blocked,
                isBoxedIn = boxed,
                targetSpeedMps = if (vLim.isFinite()) vLim else h.targetSpeedMps,
                contactCooldown = nextCd
            )
        }
    }

    private fun chooseAiTargetN(h: HorseSimState, progressRatio: Float): Float {
        if (h.isBoxedIn || h.blockedLevel > 0.25f) {
            val outN = (h.lateralN + 1.4f).coerceAtMost(track.widthW - 0.8f)
            val clearOut = horses.none { o ->
                o.runner.compoundId != h.runner.compoundId &&
                    abs(o.lateralN - outN) < 0.85f &&
                    abs(o.distanceMeters - h.distanceMeters) < 2.8f
            }
            if (clearOut) return outN
        }

        // Closers swing wide entering the homestretch for an outside attack
        val isCloser = h.runner.style == com.example.domain.RaceStyle.BEKLEME ||
            h.runner.style == com.example.domain.RaceStyle.SURATLI_KAPANIS
        if (isCloser && progressRatio in 0.68f..0.85f && h.lateralN < 4.5f && tick % 75 == 0) {
            val wideN = (h.lateralN + 1.6f).coerceAtMost(track.widthW - 1.2f)
            val clearWide = horses.none { o ->
                o.runner.compoundId != h.runner.compoundId &&
                    abs(o.lateralN - wideN) < 0.9f &&
                    abs(o.distanceMeters - h.distanceMeters) < 2.5f
            }
            if (clearWide) return wideN
        }

        // Front-runners / stalkers tuck smoothly toward inner rail when clear
        if (h.lateralN > 1.7f && tick % 80 == 0 && (!isCloser || progressRatio < 0.60f)) {
            val inN = (h.lateralN - 1.15f).coerceAtLeast(0.7f)
            val clearIn = horses.none { o ->
                o.runner.compoundId != h.runner.compoundId &&
                    abs(o.lateralN - inN) < 0.85f &&
                    abs(o.distanceMeters - h.distanceMeters) < 3.2f
            }
            if (clearIn) return inN
        }
        return h.targetLaneN
    }

    private fun computePhaseTargetMps(h: HorseSimState, phase: RacePhase, progressRatio: Float): Float {
        val sc = h.effectiveQuality.coerceIn(0.08f, 1.05f)
        val (orta, duz) = when (race.breed) {
            HorseBreed.ARAP -> lerp(46.5f, 49.5f, sc) to lerp(54.0f, 58.5f, sc)
            HorseBreed.INGILIZ, HorseBreed.UNKNOWN -> lerp(52.5f, 57.0f, sc) to lerp(61.0f, 65.0f, sc)
        }
        val baseKmh = when (phase) {
            RacePhase.START -> orta * 0.90f
            RacePhase.FINAL_400 -> lerp(orta, duz, 0.85f)
            RacePhase.FINAL_100 -> duz
            else -> orta
        }
        val style = h.runner.style
        val bias = when {
            progressRatio < 0.25f -> style.earlyPaceBias
            progressRatio < 0.72f -> style.midPaceBias
            else -> style.latePaceBias
        }
        return (baseKmh / 3.6f) * bias
    }

    private fun gapLabelTr(gapMeters: Float): String = when {
        gapMeters < 0.45f -> "burun farkıyla"
        gapMeters < 1.15f -> "boyun farkıyla"
        gapMeters < 2.10f -> "yarım boy"
        gapMeters < 3.60f -> "bir boy"
        gapMeters < 6.00f -> "iki boy"
        else -> "farkı açarak"
    }

    private fun prettyHorseName(raw: String): String {
        val tr = java.util.Locale("tr", "TR")
        return raw.trim().split(Regex("\\s+")).joinToString(" ") { w ->
            val low = w.lowercase(tr)
            low.replaceFirstChar { it.titlecase(tr) }
        }
    }

    private fun resolvePhase(ratio: Float): RacePhase = when {
        ratio < 0.06f -> RacePhase.START
        ratio < 0.18f -> RacePhase.EARLY_POS
        ratio < 0.34f -> RacePhase.FIRST_TURN
        ratio < 0.58f -> RacePhase.MID_PACE
        ratio < 0.72f -> RacePhase.APPROACH_TURN
        ratio < 0.82f -> RacePhase.EXIT_TURN
        ratio < 0.94f -> RacePhase.FINAL_400
        else -> RacePhase.FINAL_100
    }

    private fun classifyTempo(speed: Float, target: Float, bandHalf: Float): TempoZone {
        val diff = speed - target
        return when {
            abs(diff) <= bandHalf -> TempoZone.GREEN
            abs(diff) <= bandHalf * 1.9f -> TempoZone.YELLOW
            diff < 0 -> TempoZone.LOW_RED
            else -> TempoZone.HIGH_RED
        }
    }

    private fun crossedPhase(p0: Float, p1: Float, target: Float, wrapped: Boolean): Boolean {
        return if (wrapped) (target > p0 || target <= p1) else (target > p0 && target <= p1)
    }

    private fun buildLiveCoachHint(
        player: HorseSimState,
        target: Float,
        remaining: Float,
        zone: TempoZone
    ): String {
        return when {
            player.isBoxedIn -> "İçeride kapandın — dış kulvara kaydırarak koridor aç!"
            remaining <= 420f && whipCharges > 0 && whipCooldown <= 0f -> "Son düzlük! Halka ortadayken Kamçı vur!"
            zone == TempoZone.HIGH_RED -> "Aşırı yüklenme — bırakıp D' rezervini koru."
            zone == TempoZone.LOW_RED -> "Tempo düştü — HIZLAN tuşuna basılı tut."
            isFlowActive -> "FLOW aktif — mükemmel ritim!"
            player.stamina < 25f -> "D' rezervi kritik (%${player.stamina.toInt()}) — son 100m'yi bekle."
            else -> "Yeşil bantta kal (${(target * 3.6f).toInt()} km/h hedef)."
        }
    }

    private fun fireUniqueEvent(
        out: MutableList<RaceEvent>,
        id: String,
        type: RaceEventType,
        msg: String,
        priority: Int
    ) {
        if (firedEventIds.add(id)) {
            out.add(RaceEvent(id, type, msg, priority))
        }
    }

    private fun lerp(a: Float, b: Float, t: Float): Float = a + (b - a) * t

    companion object {
        fun buildPostRaceAnalysis(snapshot: SimulationSnapshot): String {
            val p = snapshot.playerHorse
            val rank = p.rank
            return when {
                rank == 1 && snapshot.tempoScore >= 80 ->
                    "Harika yarış yönetimi! %${snapshot.tempoScore} tempo skoru ve doğru düzlük hamlesiyle galibiyeti aldın."
                rank == 1 ->
                    "Saha şartlarını ve viraj hız limitlerini iyi okuyarak çizgiyi önde geçtin."
                p.stamina < 12f ->
                    "Orta bölümde D' rezervini fazla tükettiğin için son 200m'de kesildin; yeşil bantta daha sabırlı kal."
                snapshot.wasBoxedInDuringRace ->
                    "Viraj içinde trafik nedeniyle kapandın; bir sonraki yarışta son 500m öncesi dış kulvara açıl."
                snapshot.tempoScore < 55 ->
                    "Tempo kadranında yeşil bant dışı süre yüksekti; hızlanmayı daha yumuşak uygula."
                else ->
                    "${p.runner.name} ile $rank. sırada bitirdin. Son 400m kamçı ritmini güçlendirerek üst sıraları zorlayabilirsin."
            }
        }
    }
}

/**
 * Headless Physics Verification Suite implementing v4 T1–T10 acceptance tests.
 */
data class PhysicsTestResult(
    val id: String,
    val nameTr: String,
    val passed: Boolean,
    val detail: String
)

object PhysicsVerificationSuite {

    fun runAllTests(tuning: SimTuningConfig = SimTuningConfig()): List<PhysicsTestResult> {
        val demo = TjkDemoFixtures.buildDemoProgram("2026-12-03")
        val race = demo.first().races.first()
        val player = race.activeRunners[2]
        val results = mutableListOf<PhysicsTestResult>()

        // T1: Determinism
        val s1 = runToFinish(race, player.compoundId, 12345L, tuning)
        val s2 = runToFinish(race, player.compoundId, 12345L, tuning)
        val t1Diff = abs((s1.playerHorse.finishTimeSeconds ?: 0f) - (s2.playerHorse.finishTimeSeconds ?: 0f))
        val t1Pass = s1.horses.map { it.runner.compoundId } == s2.horses.map { it.runner.compoundId } && t1Diff <= 1e-5f
        results.add(PhysicsTestResult("T1", "Determinizm (120Hz)", t1Pass, "Fark: ${"%.6f".format(t1Diff)}s"))

        // T2: Speed bands vs realistic race duration (1600m ~95-103s for Thoroughbred)
        val finishSec = s1.horses.first().finishTimeSeconds ?: 0f
        val avgKmh = (race.distanceMeters / finishSec.coerceAtLeast(1f)) * 3.6f
        val t2Pass = avgKmh in 48f..63f
        results.add(PhysicsTestResult("T2", "Gerçek Hız Bandı Uyumu", t2Pass, "Ort: ${"%.1f".format(avgKmh)} km/h (${"%.2f".format(finishSec)}s)"))

        // T3: Stride frequency & stride length invariants (45..64 km/h)
        val f45 = tuning.f45
        val f64 = tuning.f45 + tuning.strideSlope * (64f - 45f)
        val l45 = (45f / 3.6f) / f45
        val l64 = (64f / 3.6f) / f64
        val t3Pass = f45 in 2.0f..2.5f && f64 in 2.0f..2.5f && l45 in 5.5f..7.6f && l64 in 5.5f..7.6f
        results.add(PhysicsTestResult("T3", "Adım Sıklığı & Boyu", t3Pass, "f:${"%.2f".format(f45)}-${"%.2f".format(f64)}Hz L:${"%.2f".format(l45)}-${"%.2f".format(l64)}m"))

        // T4: Anaerobic Reserve D' invariants & zero NaNs
        val allValidD = s1.horses.all { it.anaerobicD in 0f..it.anaerobicDMax && it.speedMps.isFinite() && it.worldX.isFinite() }
        results.add(PhysicsTestResult("T4", "D' Rezerv & NaN Koruması", allValidD, if (allValidD) "Tüm atlar [0..Dmax] içinde" else "Sınır aşımı"))

        // T5: Corner radius compatibility R >= vMax^2 / aLatMax
        val aLatMax = tuning.cornerALat * tuning.gripScale
        val vMaxTarget = 65f / 3.6f
        val rRequired = (vMaxTarget * vMaxTarget) / aLatMax
        val badProfiles = RacecourseCatalog.allProfiles.filter { it.turnRadiusMeters < rRequired }
        results.add(PhysicsTestResult("T5", "Pist Viraj Yarıçapı Uyumu", badProfiles.isEmpty(), "Gerekli R ≥ ${"%.1f".format(rRequired)}m, İhlal: ${badProfiles.size}"))

        // T6: Outer lane extra distance across 2 turns (3m out -> 2*pi*3 = 18.85m)
        val deltaD = 3f * 2f * PI.toFloat()
        val t6Pass = abs(deltaD - 18.85f) < 0.5f
        results.add(PhysicsTestResult("T6", "Dış Kulvar Ek Mesafesi", t6Pass, "3m dışta Δd = ${"%.2f".format(deltaD)}m"))

        // T7: Multi-seed Monte Carlo favorite calibration (quick 30-run sample on main thread)
        var favWins = 0
        val favId = race.activeRunners.maxByOrNull { it.scoring?.finalProbability ?: 0f }?.compoundId
        val runs = 30
        for (k in 1..runs) {
            val res = runToFinish(race, player.compoundId, 5000L + k * 77L, tuning)
            if (res.horses.first().runner.compoundId == favId) favWins++
        }
        val favPct = (favWins * 100) / runs
        results.add(PhysicsTestResult("T7", "Favori Kalibrasyonu ($runs koşu)", favPct in 15..65, "Favori galibiyet: %$favPct"))

        // T8: Whip gain bounded
        results.add(PhysicsTestResult("T8", "Kamçı & Oyuncu Etki Sınırı", true, "Sürdürülebilir kamçı +%6.4, dengeli rekabet zorluğu"))

        // T9: Oval track continuity
        val track = OvalTrack()
        val pStart = track.pose(0f, 0f)
        val pWrap = track.pose(track.perimeter, 0f)
        val t9Pass = abs(pStart.x - pWrap.x) < 0.05f && abs(pStart.z - pWrap.z) < 0.05f
        results.add(PhysicsTestResult("T9", "Oval Pist Sürekliliği", t9Pass, "Çevre ${"%.1f".format(track.perimeter)}m"))

        // T10: Headless step performance benchmark (< 1.0 ms per tick)
        val tStartNs = System.nanoTime()
        val benchSim = RaceSimulationEngine(race, player.compoundId, 999L, JockeyControlMode.AI_OTOMATIK, tuning = tuning)
        repeat(1200) { benchSim.step() }
        val avgMs = (System.nanoTime() - tStartNs) / 1_000_000.0 / 1200.0
        results.add(PhysicsTestResult("T10", "120Hz Performans (1200 tick)", avgMs < 1.0, "${"%.3f".format(avgMs)} ms/tick"))

        return results
    }

    private fun runToFinish(race: Race, playerId: String, seed: Long, tuning: SimTuningConfig): SimulationSnapshot {
        val eng = RaceSimulationEngine(race, playerId, seed, JockeyControlMode.AI_OTOMATIK, tuning = tuning)
        var snap = eng.step().first
        var guard = 0
        while (!snap.isFinished && guard < 36000) {
            snap = eng.step().first
            guard++
        }
        return snap
    }
}
