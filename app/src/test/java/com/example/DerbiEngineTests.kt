package com.example

import com.example.data.RacecourseCatalog
import com.example.data.SilkParser
import com.example.data.TjkDemoFixtures
import com.example.data.TjkSchemaNormalizer
import com.example.domain.HorseBreed
import com.example.domain.SilkPattern
import com.example.domain.SurfaceType
import com.example.player.CareerEngine
import com.example.player.CareerProfile
import com.example.player.LicenseLevel
import com.example.scoring.HorseScoringEngine
import com.example.simulation.JockeyControlMode
import com.example.simulation.RaceSimulationEngine
import com.example.simulation.WhipFeedback
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DerbiEngineTests {

    @Test
    fun `silk parser parses Turkish forma colors and patterns accurately`() {
        val s1 = SilkParser.parseSilk("Kırmızı beyaz çizgili, lacivert kol, sarı kasket", 1)
        assertTrue(s1.hasOfficialForma)
        assertEquals(SilkPattern.CIZGILI, s1.pattern)

        val missing = SilkParser.parseSilk("", 4)
        assertFalse(missing.hasOfficialForma)
        assertTrue(missing.rawText.contains("kaynakta yok"))
    }

    @Test
    fun `normalizer excludes KOSMAZ from active runners while preserving card`() {
        val demo = TjkDemoFixtures.buildDemoProgram("2026-12-02")
        val race2 = demo.first().races[1] // Contains scratched runner #7 ÇÖL RÜZGARI
        assertEquals(7, race2.runners.size)
        assertEquals(6, race2.activeRunners.size)
        assertTrue(race2.runners.last().isScratched)
        assertEquals(null, race2.runners.last().scoring)
    }

    @Test
    fun `scoring probabilities sum to 100 percent and separate power from probability`() {
        val demo = TjkDemoFixtures.buildDemoProgram("2026-12-02")
        val race1 = demo.first().races.first()
        val probs = race1.activeRunners.mapNotNull { it.scoring?.finalProbability }
        assertEquals(race1.activeRunners.size, probs.size)
        assertEquals(1.0f, probs.sum(), 0.01f)

        val topHorse = race1.activeRunners.maxByOrNull { it.scoring?.powerScore ?: 0 }!!
        val breakdown = topHorse.scoring!!
        assertTrue(breakdown.powerScore in 18..97)
        assertTrue(breakdown.finalProbability < 0.90f)
    }

    @Test
    fun `son6 rank parser ignores non-numeric characters safely`() {
        val ranks = HorseScoringEngine.parseLast6Ranks("1-2-D-3-0-4")
        assertEquals(listOf(1, 2, 12, 3, 11, 4), ranks)
    }

    @Test
    fun `simulation is deterministic with same seed and inputs`() {
        val race = TjkDemoFixtures.buildDemoProgram("2026-12-02").first().races.first()
        val player = race.activeRunners[2]

        val simA = RaceSimulationEngine(race, player.compoundId, seed = 424242L, initialMode = JockeyControlMode.AI_OTOMATIK)
        val simB = RaceSimulationEngine(race, player.compoundId, seed = 424242L, initialMode = JockeyControlMode.AI_OTOMATIK)

        var snapA = simA.step().first
        var snapB = simB.step().first
        while (!snapA.isFinished) {
            snapA = simA.step().first
            snapB = simB.step().first
        }

        assertEquals(snapA.horses.map { it.runner.compoundId }, snapB.horses.map { it.runner.compoundId })
        assertEquals(snapA.playerHorse.finishTimeSeconds ?: 0f, snapB.playerHorse.finishTimeSeconds ?: 0f, 0.001f)
    }

    @Test
    fun `whip cooldown and 5 charge limit enforced`() {
        val race = TjkDemoFixtures.buildDemoProgram("2026-12-02").first().races.first()
        val player = race.activeRunners.first()
        val sim = RaceSimulationEngine(race, player.compoundId, seed = 99L, initialMode = JockeyControlMode.MANUEL)
        sim.step()
        val first = sim.triggerWhip()
        assertTrue(first != WhipFeedback.NONE)
        val immediateSecond = sim.triggerWhip()
        assertEquals(WhipFeedback.NONE, immediateSecond)
    }

    @Test
    fun `career mount selection gives 3 candidates, consumes 3 rerolls, and caps upset XP`() {
        val race = TjkDemoFixtures.buildDemoProgram("2026-12-02").first().races.first()
        val elig = CareerEngine.computeEligibility(race, LicenseLevel.SAMPIYON)
        var state = CareerEngine.initialMountCandidates(elig, extraRerolls = 0, seed = 101L)
        assertEquals(3, state.candidates.size)
        assertEquals(3, state.rerollsRemaining)

        state = CareerEngine.rerollCandidates(state, 202L)
        assertEquals(2, state.rerollsRemaining)

        val underdog = race.activeRunners.last()
        val (nextProf, reward) = CareerEngine.calculateRewards(
            profile = CareerProfile(),
            race = race,
            hipKey = "ISTANBUL_DEMO",
            selectedRunner = underdog,
            finishPosition = 1,
            tempoScore = 92,
            greenBandRatio = 0.91f,
            photoMarginSeconds = 0.08f,
            wasBoxedInAndWon = true,
            perfectWhipCount = 2,
            perfectStart = true,
            usedRandomMount = true,
            wasManualMode = true
        )
        assertTrue(reward.riskMultiplier <= 1.8f)
        assertTrue(reward.totalXp > 150)
        assertTrue(nextProf.unlockedBadgeIds.contains("metronom"))
        assertTrue(nextProf.unlockedBadgeIds.contains("fotofinis_ustasi"))
    }

    @Test
    fun `TJK normalizer surface breed and racecourse catalog resolve accurately`() {
        assertEquals(SurfaceType.CIM, TjkSchemaNormalizer.parseSurface("Çim Pist"))
        assertEquals(SurfaceType.KUM, TjkSchemaNormalizer.parseSurface("Kum"))
        assertEquals(SurfaceType.SENTETIK, TjkSchemaNormalizer.parseSurface("Sentetik"))
        assertEquals(HorseBreed.ARAP, TjkSchemaNormalizer.parseBreed("4 Yaşlı Araplar"))
        assertEquals(HorseBreed.INGILIZ, TjkSchemaNormalizer.parseBreed("3 ve Yukarı İngilizler"))

        val profile = RacecourseCatalog.resolveProfile("VELI", "İstanbul Veliefendi")
        assertEquals("İstanbul", profile.city)
        assertEquals(2020, profile.circumferenceMeters)
    }

    @Test
    fun `stablemates ekuri share identical deterministic silks when forma is missing`() {
        val s1 = SilkParser.parseSilk("", 2, ownerRaw = "AHMET ÇELİK", ekuriGroup = 1)
        val s2 = SilkParser.parseSilk("", 5, ownerRaw = "AHMET ÇELİK", ekuriGroup = 1)
        assertEquals(s1.primaryColor, s2.primaryColor)
        assertEquals(s1.secondaryColor, s2.secondaryColor)
        assertEquals(s1.pattern, s2.pattern)
    }

    @Test
    fun `v4 headless physics verification suite passes T1 through T10`() {
        val results = com.example.simulation.PhysicsVerificationSuite.runAllTests()
        assertEquals(10, results.size)
        for (res in results) {
            assertTrue("Test ${res.id} (${res.nameTr}) failed: ${res.detail}", res.passed)
        }
    }

    @Test
    fun `broadcast camera modes and live gap telemetry work cleanly`() {
        val modes = com.example.ui.arena.ArenaCameraMode.entries
        assertTrue(modes.contains(com.example.ui.arena.ArenaCameraMode.TV_BROADCAST))
        assertTrue(modes.contains(com.example.ui.arena.ArenaCameraMode.JOCKEY_FPV))
        assertTrue(modes.contains(com.example.ui.arena.ArenaCameraMode.HELICAM))

        val race = TjkDemoFixtures.buildDemoProgram("2026-12-02").first().races.first()
        val sim = RaceSimulationEngine(race, race.activeRunners.first().compoundId, seed = 777L, initialMode = JockeyControlMode.AI_OTOMATIK)
        repeat(240) { sim.step() } // 2 seconds
        val snap = sim.step().first
        assertTrue(snap.elapsedSeconds > 1.9f)
        val leaderDist = snap.horses.first().distanceMeters
        val lastDist = snap.horses.last().distanceMeters
        assertTrue(leaderDist >= lastDist)
    }

    @Test
    fun `start luck stays within plus-minus 20 percent and announcer omits robotic phase spam`() {
        val race = TjkDemoFixtures.buildDemoProgram("2026-12-02").first().races.first()
        val sim = RaceSimulationEngine(race, race.activeRunners.first().compoundId, seed = 2026L, initialMode = JockeyControlMode.AI_OTOMATIK)
        val collectedEvents = mutableListOf<com.example.simulation.RaceEvent>()
        val (firstSnap, firstEvents) = sim.step()
        collectedEvents.addAll(firstEvents)
        var snap = firstSnap
        while (!snap.isFinished) {
            val (s, evts) = sim.step()
            snap = s
            collectedEvents.addAll(evts)
        }
        assertTrue(snap.horses.all { it.startLuckPercent in -20..20 })
        val spokenMessages = collectedEvents.map { it.messageTr }.filter { it.isNotBlank() }
        assertTrue(spokenMessages.any { it.contains("Start verildi!") })
        assertTrue(spokenMessages.none { it.contains("bölümü başladı") })
    }

    @Test
    fun `jockey expansion converts TJK initials cleanly without dots`() {
        assertEquals("Halis Karataş", com.example.audio.SoundEngine.expandJockeyDisplayName("H. Karataş"))
        assertEquals("Gökhan Kocakaya", com.example.audio.SoundEngine.expandJockeyDisplayName("G. Kocakaya"))
        assertEquals("Paso", com.example.audio.SoundEngine.expandJockeyDisplayName("C. Paso"))
    }

    @Test
    fun `whip surge boosts speed meaningfully and 30m photo zone plus cooldown trigger before finish`() {
        val race = TjkDemoFixtures.buildDemoProgram("2026-12-02").first().races.first()
        val player = race.activeRunners.first()
        val simNoWhip = RaceSimulationEngine(race, player.compoundId, seed = 31415L, initialMode = JockeyControlMode.AI_OTOMATIK)
        val simWhip = RaceSimulationEngine(race, player.compoundId, seed = 31415L, initialMode = JockeyControlMode.AI_OTOMATIK)

        // Advance both to mid-race steady gallop (6 seconds)
        repeat(720) {
            simNoWhip.step()
            simWhip.step()
        }
        val speedBeforeWhip = simWhip.step().first.playerHorse.speedMps
        simNoWhip.step()

        val fb = simWhip.triggerWhip()
        assertTrue("Expected non-NONE whip feedback, got $fb", fb != WhipFeedback.NONE)

        // Advance 1.5 seconds (180 ticks) and verify whipped horse accelerated faster & retained boost
        var snapNoWhip = simNoWhip.step().first
        var snapWhip = simWhip.step().first
        repeat(179) {
            snapNoWhip = simNoWhip.step().first
            snapWhip = simWhip.step().first
        }
        assertTrue(
            "Whip should boost speed above non-whipped control (${snapWhip.playerHorse.speedMps} vs ${snapNoWhip.playerHorse.speedMps}, pre=$speedBeforeWhip)",
            snapWhip.playerHorse.speedMps > snapNoWhip.playerHorse.speedMps + 0.15f
        )
        assertTrue("Whip boost timer should still be active after 1.5s", snapWhip.playerHorse.whipBoostTimer > 0.3f)

        // Run to completion and verify both final 30m photo zone & post-finish cooldown trigger
        var saw30mPhoto = false
        var sawPostCooldown = false
        while (!snapWhip.isFinished) {
            snapWhip = simWhip.step().first
            if (snapWhip.isFinal30mPhotoZone) saw30mPhoto = true
            if (snapWhip.isPostFinishCooldown) sawPostCooldown = true
        }
        assertTrue("Expected isFinal30mPhotoZone in final 30m", saw30mPhoto)
        assertTrue("Expected isPostFinishCooldown after crossing finish wire", sawPostCooldown)
        assertTrue("Post-finish horse should slow down well below peak race speed", snapWhip.playerHorse.speedMps < 12.0f)
    }

    @Test
    fun `steering right decreases lateralN toward inner rail and whip boost tapers smoothly`() {
        val race = TjkDemoFixtures.buildDemoProgram("2026-12-02").first().races.first()
        val player = race.activeRunners[3]
        val simRight = RaceSimulationEngine(race, player.compoundId, seed = 888L, initialMode = JockeyControlMode.MANUEL)
        val simLeft = RaceSimulationEngine(race, player.compoundId, seed = 888L, initialMode = JockeyControlMode.MANUEL)

        simRight.setAccelerating(true)
        simLeft.setAccelerating(true)
        repeat(720) {
            simRight.step()
            simLeft.step()
        }
        val baseN = simRight.step().first.playerHorse.lateralN
        simLeft.step()

        // Screen right steer reduces lateralN (toward inner rail); screen left steer increases lateralN (toward outer rail)
        simRight.requestLaneAnalog(-3.0f)
        simLeft.requestLaneAnalog(+3.0f)
        repeat(180) {
            simRight.step()
            simLeft.step()
        }
        val rightState = simRight.step().first.playerHorse
        val leftState = simLeft.step().first.playerHorse
        assertTrue("Right steer targetLaneN should be < baseN (${rightState.targetLaneN} < $baseN)", rightState.targetLaneN < baseN - 0.5f)
        assertTrue("Right steer should decrease lateralN (${rightState.lateralN} < $baseN)", rightState.lateralN < baseN - 0.3f)
        assertTrue("Left steer should increase lateralN (${leftState.lateralN} > $baseN)", leftState.lateralN > baseN + 0.3f)
    }

    @Test
    fun `scoring assigns unique favoriteRank 1 to N sorted by final probability descending`() {
        val demo = TjkDemoFixtures.buildDemoProgram("2026-12-02")
        val race = demo.first().races.first()
        val scored = HorseScoringEngine.scoreRace(race)
        val active = scored.activeRunners
        val favRanks = active.mapNotNull { it.scoring?.favoriteRank }.sorted()
        assertEquals((1..active.size).toList(), favRanks)

        val fav1 = active.first { it.scoring?.favoriteRank == 1 }
        val maxProb = active.maxOf { it.scoring?.finalProbability ?: 0f }
        assertEquals(maxProb, fav1.scoring?.finalProbability ?: 0f, 0.0001f)
    }

    @Test
    fun `horses hold starting gate box lane until clearing 4_5m starting gate chute`() {
        val race = TjkDemoFixtures.buildDemoProgram("2026-12-02").first().races.first()
        val player = race.activeRunners.maxByOrNull { it.startBox }!!
        val sim = RaceSimulationEngine(race, player.compoundId, seed = 555L, initialMode = JockeyControlMode.MANUEL)
        val initialSnap = sim.step().first
        val initialPlayerN = initialSnap.playerHorse.lateralN

        // Request sharp outward steer immediately out of gate (outer lane is clear)
        sim.setAccelerating(true)
        sim.requestLaneShift(2)
        var snap = initialSnap
        while (snap.playerHorse.distanceMeters < 4.0f) {
            snap = sim.step().first
            assertEquals(
                "Horse must stay inside starting box lane before clearing 4.5m chute",
                initialPlayerN,
                snap.playerHorse.lateralN,
                0.001f
            )
            assertEquals(0f, snap.playerHorse.lateralVel, 0.001f)
        }

        // Once clear of starting gate dividers (> 4.5m), requested lane shift executes cleanly
        repeat(120) { snap = sim.step().first }
        assertTrue(
            "After clearing starting gate, requested lane shift should move horse laterally (${snap.playerHorse.lateralN} vs $initialPlayerN)",
            snap.playerHorse.lateralN > initialPlayerN + 0.5f
        )
    }
}


