package com.example

import com.example.data.TjkDemoFixtures
import com.example.domain.RaceStyle
import com.example.simulation.ControlFrame
import com.example.simulation.GateFlickTier
import com.example.simulation.JockeyControlMode
import com.example.simulation.OneHandGestureInterpreter
import com.example.simulation.PaceGestureBand
import com.example.simulation.RaceSimulationEngine
import com.example.simulation.StartGateGestureInterpreter
import com.example.simulation.TapEvent
import com.example.simulation.WhipFeedback
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class OneHandGestureInterpreterTest {

    @Test
    fun `short tap emits REINS_RHYTHM mid-race and WHIP_TAP in final 400m while hold emits steer without tap`() {
        val interp = OneHandGestureInterpreter()
        val frame = ControlFrame()

        // Mid-race short tap (<180ms, <14dp)
        interp.onPointerDown(1L, 540f, 1200f, 1000L)
        interp.onPointerUp(1L, 1110L, inFinalStretch = false)
        interp.evaluateInto(1110L, 1080f, 2f, RaceStyle.ORTA, frame)
        assertEquals(TapEvent.REINS_RHYTHM, frame.tapEvent)

        // Final 400m short tap -> WHIP_TAP
        interp.onPointerDown(2L, 540f, 1200f, 2000L)
        interp.onPointerUp(2L, 2120L, inFinalStretch = true)
        interp.evaluateInto(2120L, 1080f, 2f, RaceStyle.ORTA, frame)
        assertEquals(TapEvent.WHIP_TAP, frame.tapEvent)

        // Hold > 160ms on left side -> steer < 0 (inner rail / left), no tap event on lift
        interp.onPointerDown(3L, 120f, 1200f, 3000L)
        interp.evaluateInto(3200L, 1080f, 2f, RaceStyle.ORTA, frame)
        assertTrue("Expected negative left steer while holding left side, got ${frame.steer}", frame.steer < -0.8f)
        interp.onPointerUp(3L, 3300L, inFinalStretch = true)
        interp.evaluateInto(3300L, 1080f, 2f, RaceStyle.ORTA, frame)
        assertNull("Hold must not emit tap event", frame.tapEvent)
        assertEquals("Release must straighten steer back to 0", 0f, frame.steer, 0.001f)
    }

    @Test
    fun `side hold deadzone, full steer width, and horizontal drag combine cleanly`() {
        // Center ±7% deadzone -> 0
        assertEquals(0f, OneHandGestureInterpreter.computeSideHoldIntensity(540f, 1080f), 0.001f)
        assertEquals(0f, OneHandGestureInterpreter.computeSideHoldIntensity(540f - 1080f * 0.06f, 1080f), 0.001f)

        // Full intensity at 38% offset from center (screen left = -1, screen right = +1)
        assertEquals(-1f, OneHandGestureInterpreter.computeSideHoldIntensity(540f - 1080f * 0.38f, 1080f), 0.01f)
        assertEquals(1f, OneHandGestureInterpreter.computeSideHoldIntensity(540f + 1080f * 0.38f, 1080f), 0.01f)

        // Horizontal drag adds fine analog steer (dragX / 90dp)
        val interp = OneHandGestureInterpreter()
        val frame = ControlFrame()
        val density = 2f
        interp.onPointerDown(1L, 540f, 1200f, 0L)
        // Drag right 45dp (= 90px) -> positive right steer (+0.5)
        interp.onPointerMove(1L, 540f + 90f, 1200f, density)
        interp.evaluateInto(50L, 1080f, density, RaceStyle.ORTA, frame)
        assertEquals(0.5f, frame.steer, 0.02f)
    }

    @Test
    fun `vertical swipe controls urge and reins throttle bands while neutral matches style`() {
        val interp = OneHandGestureInterpreter()
        val frame = ControlFrame()
        val density = 2f

        // Neutral defaults per style
        interp.evaluateInto(100L, 1080f, density, RaceStyle.KACAK, frame)
        assertEquals(0.82f, frame.throttle, 0.001f)
        interp.evaluateInto(100L, 1080f, density, RaceStyle.ON_GRUP, frame)
        assertEquals(0.76f, frame.throttle, 0.001f)
        interp.evaluateInto(100L, 1080f, density, RaceStyle.ORTA, frame)
        assertEquals(0.70f, frame.throttle, 0.001f)
        interp.evaluateInto(100L, 1080f, density, RaceStyle.BEKLEME, frame)
        assertEquals(0.64f, frame.throttle, 0.001f)

        // Push up 90dp -> 1.0 URGE
        interp.onPointerDown(1L, 540f, 1200f, 200L)
        interp.onPointerMove(1L, 540f, 1200f - 90f * density, density)
        interp.evaluateInto(250L, 1080f, density, RaceStyle.ORTA, frame)
        assertEquals(PaceGestureBand.URGE, frame.paceBand)
        assertFalse(frame.reinsHeld)
        assertEquals(1.0f, frame.throttle, 0.01f)

        // Pull down 90dp -> 0.40 REINS
        interp.onPointerMove(1L, 540f, 1200f + 90f * density, density)
        interp.evaluateInto(300L, 1080f, density, RaceStyle.ORTA, frame)
        assertEquals(PaceGestureBand.REINS, frame.paceBand)
        assertTrue(frame.reinsHeld)
        assertEquals(0.40f, frame.throttle, 0.01f)
    }

    @Test
    fun `second finger is ignored while primary active and takes over seamlessly on lift`() {
        val interp = OneHandGestureInterpreter()
        val frame = ControlFrame()
        val density = 2f

        interp.onPointerDown(10L, 540f, 1200f, 0L)
        // Second finger touches at x=100 while first finger is still down
        interp.onPointerDown(20L, 100f, 1200f, 50L)
        interp.evaluateInto(80L, 1080f, density, RaceStyle.ORTA, frame)
        assertEquals(540f, frame.thumbX, 0.5f)
        assertEquals(0f, frame.steer, 0.01f)

        // Lift first finger -> second finger seamlessly becomes primary
        interp.onPointerUp(10L, 200L, inFinalStretch = false)
        interp.evaluateInto(210L, 1080f, density, RaceStyle.ORTA, frame)
        assertTrue(frame.isTouching)
        assertEquals(100f, frame.thumbX, 0.5f)
    }

    @Test
    fun `whip stride evaluation windows, spam spook penalty, and 3x perfect SON SPURT work in engine`() {
        // Timing windows at 2.0 Hz (1 cycle = 500ms)
        val perf = OneHandGestureInterpreter.evaluateWhipStrideTiming(0.06f, 2.0f) // 30ms
        assertEquals(1.0f, perf.quality, 0.001f)
        val good = OneHandGestureInterpreter.evaluateWhipStrideTiming(0.20f, 2.0f) // 100ms
        assertEquals(0.6f, good.quality, 0.001f)
        val miss = OneHandGestureInterpreter.evaluateWhipStrideTiming(0.45f, 2.0f) // 225ms
        assertEquals(0.15f, miss.quality, 0.001f)

        // Engine 3 consecutive Perfects -> SON SPURT
        val race = TjkDemoFixtures.buildDemoProgram("2026-12-02").first().races.first()
        val player = race.activeRunners.first()
        val simSpurt = RaceSimulationEngine(race, player.compoundId, seed = 42L, initialMode = JockeyControlMode.MANUEL)
        repeat(240) { simSpurt.step() }
        repeat(3) {
            assertEquals(WhipFeedback.MUKEMMEL, simSpurt.triggerWhip(1.0f))
            repeat(156) { simSpurt.step() } // >1.25s cooldown
        }
        val spurtSnap = simSpurt.step().first
        assertTrue("3 consecutive perfect whips must activate SON SPURT", spurtSnap.isSuperSpurtActive)

        // Engine >=3 misses within 0.6s -> spooked penalty
        val simSpam = RaceSimulationEngine(race, player.compoundId, seed = 42L, initialMode = JockeyControlMode.MANUEL)
        repeat(600) { simSpam.step() }
        val preSpeed = simSpam.step().first.playerHorse.speedMps
        simSpam.triggerWhip(0.15f)
        repeat(10) { simSpam.step() }
        simSpam.triggerWhip(0.15f)
        repeat(10) { simSpam.step() }
        simSpam.triggerWhip(0.15f)
        val spookSnap = simSpam.step().first
        assertTrue("3 rapid misses must spook horse", spookSnap.isWhipSpooked)
        repeat(60) { simSpam.step() }
        val afterSpookSnap = simSpam.step().first
        assertTrue("Spook must slow horse (${afterSpookSnap.playerHorse.speedMps} < $preSpeed)", afterSpookSnap.playerHorse.speedMps < preSpeed)
    }

    @Test
    fun `continuous 120Hz steer responds smoothly via spring and BEKLEME neutral stays calm`() {
        val race = TjkDemoFixtures.buildDemoProgram("2026-12-02").first().races.first()
        val closer = race.activeRunners.last().copy(style = RaceStyle.BEKLEME)
        val testRace = race.copy(runners = race.runners.map { if (it.compoundId == closer.compoundId) closer else it })
        val sim = RaceSimulationEngine(testRace, closer.compoundId, seed = 111L, initialMode = JockeyControlMode.MANUEL)

        repeat(600) { sim.step() }
        val neutralSnap = sim.step().first
        assertFalse("BEKLEME horse must stay calm at default untouched neutral pace", neutralSnap.playerHorse.isStyleRestless)

        val baseN = neutralSnap.playerHorse.lateralN
        sim.setSteerInput(1.0f) // Full right (outer rail) steer
        repeat(45) { sim.step() } // ~0.375s spring settle
        val steeredSnap = sim.step().first
        assertTrue("Horse should glide right smoothly (${steeredSnap.playerHorse.lateralN} > $baseN)", steeredSnap.playerHorse.lateralN > baseN + 0.15f)
        assertTrue("Head should turn right into steering direction", steeredSnap.playerHorse.headYawRad > 0.05f)

        // Release steer -> vLat damps back toward 0 within ~0.25s
        sim.setSteerInput(0f)
        repeat(48) { sim.step() }
        val releasedSnap = sim.step().first
        assertTrue("Lateral velocity should damp near 0 on release (${releasedSnap.playerHorse.lateralVel})", kotlin.math.abs(releasedSnap.playerHorse.lateralVel) < 0.12f)
    }

    @Test
    fun `start gate flick evaluates MUKEMMEL held, caps unheld at IYI, and triggers HUYSUZLANMA when early`() {
        val gateOpenAtMs = 3000L
        val density = 2f

        // 1) Early flick -> HUYSUZLANMA (0.5s delay, no release)
        val earlyGate = StartGateGestureInterpreter()
        earlyGate.onPointerDown(1L, 1000f, 1000L)
        val earlyRes = earlyGate.onPointerMove(1L, 860f, 1030L, density, gateOpenAtMs)
        assertNotNull(earlyRes)
        assertEquals(GateFlickTier.HUYSUZLANMA, earlyRes!!.tier)
        assertFalse(earlyRes.triggeredRelease)
        assertTrue(earlyGate.spookedUntilMs > 1400L)

        // 2) Held properly + flick within ±90ms of gate open -> MUKEMMEL
        val perfGate = StartGateGestureInterpreter()
        perfGate.onPointerDown(2L, 1000f, 2500L)
        perfGate.updateHold(2950L)
        val perfRes = perfGate.onPointerMove(2L, 860f, 3030L, density, gateOpenAtMs)
        assertNotNull(perfRes)
        assertEquals(GateFlickTier.MUKEMMEL, perfRes!!.tier)
        assertTrue(perfRes.triggeredRelease)
        assertEquals(1.0f, perfRes.reactionScore, 0.001f)

        // 3) Flick without pre-hold within ±90ms -> capped at IYI
        val unheldGate = StartGateGestureInterpreter()
        unheldGate.onPointerDown(3L, 1000f, 2990L)
        val unheldRes = unheldGate.onPointerMove(3L, 860f, 3030L, density, gateOpenAtMs)
        assertNotNull(unheldRes)
        assertEquals(GateFlickTier.IYI, unheldRes!!.tier)
        assertTrue(unheldRes.triggeredRelease)
    }
}
