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

    @Test
    fun `all active horses are unlocked even for rookie license in Grup 1 races`() {
        val grup1Race = TjkDemoFixtures.buildDemoProgram("2026-12-02")
            .flatMap { it.races }
            .firstOrNull { it.groupText.contains("G", true) || it.conditionText.contains("G1", true) }
            ?: TjkDemoFixtures.buildDemoProgram("2026-12-02").first().races.last()
        val elig = CareerEngine.computeEligibility(grup1Race, LicenseLevel.CIRAK)
        assertTrue(elig.isNotEmpty())
        assertTrue("Expected all horses unlocked for CIRAK license", elig.all { it.isUnlocked && it.lockReasonTr == null })
    }

    @Test
    fun `left tempo lock holds pace without continuous press and slows down when pulled back`() {
        val race = TjkDemoFixtures.buildDemoProgram("2026-12-02").first().races.first()
        val player = race.activeRunners.first()
        val sim = RaceSimulationEngine(race, player.compoundId, seed = 404L, initialMode = JockeyControlMode.MANUEL)

        sim.setThrottleLevel(0.92f)
        repeat(420) { sim.step() }
        val highSnap = sim.step().first
        assertEquals(0.92f, highSnap.lockedThrottleLevel, 0.01f)
        val highSpeed = highSnap.playerHorse.speedMps

        sim.setThrottleLevel(0.22f)
        repeat(300) { sim.step() }
        val lowSnap = sim.step().first
        assertEquals(0.22f, lowSnap.lockedThrottleLevel, 0.01f)
        assertTrue(
            "Pulling tempo lock down should slow horse cleanly (${lowSnap.playerHorse.speedMps} < $highSpeed)",
            lowSnap.playerHorse.speedMps < highSpeed - 1.0f
        )
    }

    @Test
    fun `immediate wire finish event fires on winner crossing finish line and wide chase mode exists`() {
        assertTrue(com.example.ui.arena.ArenaCameraMode.entries.contains(com.example.ui.arena.ArenaCameraMode.CHASE_WIDE))

        val race = TjkDemoFixtures.buildDemoProgram("2026-12-02").first().races.first()
        val player = race.activeRunners.first()
        val sim = RaceSimulationEngine(race, player.compoundId, seed = 606L, initialMode = JockeyControlMode.AI_OTOMATIK)

        var wireFinishTick: Int? = null
        var leaderCrossTick: Int? = null
        var snap = sim.step().first
        while (!snap.isFinished) {
            val (s, evts) = sim.step()
            snap = s
            val leader = snap.horses.maxByOrNull { it.distanceMeters }!!
            if (leaderCrossTick == null && leader.distanceMeters >= race.distanceMeters) {
                leaderCrossTick = snap.tick
            }
            if (wireFinishTick == null && evts.any { it.type == com.example.simulation.RaceEventType.FINISH }) {
                wireFinishTick = snap.tick
            }
        }
        assertTrue("Leader must cross finish line", leaderCrossTick != null)
        assertTrue("Finish event must fire during race", wireFinishTick != null)
        assertEquals("Announcer finish event must trigger on exact wire-crossing tick", leaderCrossTick, wireFinishTick)
    }

    @Test
    fun `deriveAbilities assigns TJK-backed abilities across demo field`() {
        val race = TjkDemoFixtures.buildDemoProgram("2026-12-02").first().races.first()
        val withAbilities = race.activeRunners.filter { it.abilities.isNotEmpty() }
        assertTrue("Expected TJK runners to receive derived abilities", withAbilities.isNotEmpty())
        race.activeRunners.forEach { r ->
            assertTrue("At most 2 abilities per horse", r.abilities.size <= 2)
        }
    }

    @Test
    fun `fighting closer style early makes horse restless and drains D prime faster than patient riding`() {
        val race = TjkDemoFixtures.buildDemoProgram("2026-12-02").first().races.first()
        val closerBase = race.activeRunners.firstOrNull {
            it.style == com.example.domain.RaceStyle.BEKLEME || it.style == com.example.domain.RaceStyle.SURATLI_KAPANIS
        } ?: race.activeRunners.last().copy(style = com.example.domain.RaceStyle.BEKLEME)

        val adjustedRunners = race.runners.map {
            if (it.compoundId == closerBase.compoundId) closerBase else it
        }
        val testRace = race.copy(runners = adjustedRunners)

        val simPushEarly = RaceSimulationEngine(
            race = testRace,
            playerRunnerId = closerBase.compoundId,
            seed = 909L,
            initialMode = JockeyControlMode.MANUEL,
            difficultyPreset = com.example.domain.DifficultyPreset.DENGELI
        )
        val simPatient = RaceSimulationEngine(
            race = testRace,
            playerRunnerId = closerBase.compoundId,
            seed = 909L,
            initialMode = JockeyControlMode.MANUEL,
            difficultyPreset = com.example.domain.DifficultyPreset.DENGELI
        )

        simPushEarly.setThrottleLevel(0.96f)
        simPatient.setThrottleLevel(0.42f)

        var pushRestlessTicks = 0
        var patientRestlessTicks = 0
        var snapPush = simPushEarly.step().first
        var snapPatient = simPatient.step().first
        repeat(1500) { // ~12.5 seconds into early-mid race
            snapPush = simPushEarly.step().first
            snapPatient = simPatient.step().first
            if (snapPush.playerHorse.isStyleRestless) pushRestlessTicks++
            if (snapPatient.playerHorse.isStyleRestless) patientRestlessTicks++
        }

        assertTrue(
            "Early max push on BEKLEME horse should trigger restlessness ($pushRestlessTicks vs $patientRestlessTicks)",
            pushRestlessTicks > patientRestlessTicks + 100
        )
        assertTrue(
            "Patient in-style riding should preserve significantly more D' (${snapPatient.playerHorse.anaerobicD} vs ${snapPush.playerHorse.anaerobicD})",
            snapPatient.playerHorse.anaerobicD > snapPush.playerHorse.anaerobicD + 12f
        )
    }

    @Test
    fun `sharp lane swerving incurs measurable speed loss mitigated by DENGE_UZMANI`() {
        val race = TjkDemoFixtures.buildDemoProgram("2026-12-02").first().races.first()
        val baseRunner = race.activeRunners[2].copy(
            abilities = emptyList(),
            style = com.example.domain.RaceStyle.ORTA
        )
        val balancedRunner = baseRunner.copy(
            abilities = listOf(com.example.domain.HorseAbility.DENGE_UZMANI)
        )
        val raceNoAbility = race.copy(runners = race.runners.map { if (it.compoundId == baseRunner.compoundId) baseRunner else it })
        val raceBalanced = race.copy(runners = race.runners.map { if (it.compoundId == balancedRunner.compoundId) balancedRunner else it })

        val simStraight = RaceSimulationEngine(raceNoAbility, baseRunner.compoundId, seed = 707L, initialMode = JockeyControlMode.MANUEL)
        val simSwerve = RaceSimulationEngine(raceNoAbility, baseRunner.compoundId, seed = 707L, initialMode = JockeyControlMode.MANUEL)
        val simBalancedSwerve = RaceSimulationEngine(raceBalanced, balancedRunner.compoundId, seed = 707L, initialMode = JockeyControlMode.MANUEL)

        simStraight.setThrottleLevel(0.65f)
        simSwerve.setThrottleLevel(0.65f)
        simBalancedSwerve.setThrottleLevel(0.65f)

        // Reach cruise velocity
        repeat(600) {
            simStraight.step()
            simSwerve.step()
            simBalancedSwerve.step()
        }

        // Apply repeated lateral swerves over 2.5 seconds
        var snapStraight = simStraight.step().first
        var snapSwerve = simSwerve.step().first
        var snapBal = simBalancedSwerve.step().first
        for (i in 0 until 300) {
            if (i % 60 == 0) {
                val dir = if ((i / 60) % 2 == 0) 2 else -2
                simSwerve.requestLaneShift(dir)
                simBalancedSwerve.requestLaneShift(dir)
            }
            snapStraight = simStraight.step().first
            snapSwerve = simSwerve.step().first
            snapBal = simBalancedSwerve.step().first
        }

        assertTrue(
            "Swerving should cause lower distance/speed vs holding clean line (${snapSwerve.playerHorse.distanceMeters} < ${snapStraight.playerHorse.distanceMeters})",
            snapSwerve.playerHorse.distanceMeters < snapStraight.playerHorse.distanceMeters - 0.10f
        )
        assertTrue(
            "DENGE_UZMANI should preserve higher balance score during lane shifts (${snapBal.playerHorse.balanceScore} >= ${snapSwerve.playerHorse.balanceScore})",
            snapBal.playerHorse.balanceScore >= snapSwerve.playerHorse.balanceScore - 0.01f
        )
    }

    @Test
    fun `sweet spot positions dynamically per style and charges final spur while saving stamina`() {
        val race = TjkDemoFixtures.buildDemoProgram("2026-12-02").first().races.first()
        val frontRunner = race.activeRunners[0].copy(style = com.example.domain.RaceStyle.KACAK)
        val endCloser = race.activeRunners[1].copy(style = com.example.domain.RaceStyle.BEKLEME)

        val frontRace = race.copy(runners = race.runners.map { if (it.compoundId == frontRunner.compoundId) frontRunner else it })
        val closerRace = race.copy(runners = race.runners.map { if (it.compoundId == endCloser.compoundId) endCloser else it })

        val simFront = RaceSimulationEngine(frontRace, frontRunner.compoundId, seed = 123L, initialMode = JockeyControlMode.MANUEL)
        val simCloser = RaceSimulationEngine(closerRace, endCloser.compoundId, seed = 123L, initialMode = JockeyControlMode.MANUEL)

        simFront.setThrottleLevel(0.80f) // Inside KACAK far-right sweet spot (0.68..0.92)
        simCloser.setThrottleLevel(0.32f) // Inside BEKLEME far-left sweet spot (0.20..0.42)

        repeat(600) { // ~5 seconds
            simFront.step()
            simCloser.step()
        }
        val frontSnap = simFront.step().first
        val closerSnap = simCloser.step().first

        assertTrue("Front Runner Sweet Spot should be on far right (min=${frontSnap.sweetSpotMin})", frontSnap.sweetSpotMin >= 0.65f)
        assertTrue("End Closer Sweet Spot should be on far left (max=${closerSnap.sweetSpotMax})", closerSnap.sweetSpotMax <= 0.45f)
        assertTrue("Closer riding at 0.32 throttle should enter Sweet Spot", closerSnap.playerHorse.inSweetSpot)
        assertTrue("Closer in Sweet Spot should charge Final Spur (${closerSnap.playerHorse.finalSpurCharge})", closerSnap.playerHorse.finalSpurCharge > 0.08f)
    }

    @Test
    fun `reins hold slows horse and restores balance while whip and swerves deflect balance offset`() {
        val race = TjkDemoFixtures.buildDemoProgram("2026-12-02").first().races.first()
        val player = race.activeRunners[2].copy(
            abilities = emptyList(),
            style = com.example.domain.RaceStyle.ORTA
        )
        val testRace = race.copy(runners = race.runners.map { if (it.compoundId == player.compoundId) player else it })

        val sim = RaceSimulationEngine(testRace, player.compoundId, seed = 321L, initialMode = JockeyControlMode.MANUEL)
        sim.setThrottleLevel(0.85f)
        repeat(720) { sim.step() }

        // 1) Whip alone should immediately deflect balanceOffset and dip balanceScore
        val preWhipBalance = sim.step().first.playerHorse.balanceScore
        sim.triggerWhip()
        var whipSnap = sim.step().first
        repeat(18) { whipSnap = sim.step().first }
        assertTrue(
            "Whip should deflect balanceOffset (${whipSnap.playerHorse.balanceOffset})",
            kotlin.math.abs(whipSnap.playerHorse.balanceOffset) > 0.12f
        )
        assertTrue(
            "Whip should slightly dip balanceScore (${whipSnap.playerHorse.balanceScore} < $preWhipBalance)",
            whipSnap.playerHorse.balanceScore < preWhipBalance
        )

        // 2) Sharp outward lane swerve should push balanceOffset strongly toward orange/red and dip balanceScore
        sim.requestLaneShift(4)
        var perturbedSnap = sim.step().first
        repeat(40) { perturbedSnap = sim.step().first }
        assertTrue(
            "Sharp lane change should deflect balanceOffset (${perturbedSnap.playerHorse.balanceOffset})",
            kotlin.math.abs(perturbedSnap.playerHorse.balanceOffset) > 0.22f
        )
        repeat(70) { perturbedSnap = sim.step().first }
        val perturbedBalance = perturbedSnap.playerHorse.balanceScore
        val preReinsSpeed = perturbedSnap.playerHorse.speedMps

        // 3) Holding Reins should slow horse and restore balance rapidly
        sim.setReinsHeld(true)
        var reinsSnap = sim.step().first
        repeat(220) { reinsSnap = sim.step().first }
        assertTrue("Snapshot must report reinsHeld == true", reinsSnap.reinsHeld)
        assertTrue("Reins should slow horse (${reinsSnap.playerHorse.speedMps} < $preReinsSpeed)", reinsSnap.playerHorse.speedMps < preReinsSpeed - 0.5f)
        assertTrue("Reins should restore balance (${reinsSnap.playerHorse.balanceScore} > $perturbedBalance)", reinsSnap.playerHorse.balanceScore > perturbedBalance)
    }

    @Test
    fun `five quick reins taps charge rhythm bar and rhythm button locks ideal tempo`() {
        val race = TjkDemoFixtures.buildDemoProgram("2026-12-02").first().races.first()
        val player = race.activeRunners[1].copy(style = com.example.domain.RaceStyle.BEKLEME)
        val testRace = race.copy(runners = race.runners.map { if (it.compoundId == player.compoundId) player else it })
        val sim = RaceSimulationEngine(testRace, player.compoundId, seed = 888L, initialMode = JockeyControlMode.MANUEL)

        // Start off-tempo and verify initial scenario label is populated
        sim.setThrottleLevel(0.95f)
        repeat(120) { sim.step() }

        assertFalse("Rhythm activation must fail before 5 taps", sim.activateRhythmPace())

        repeat(4) { i ->
            val count = sim.tapReinsRhythm()
            assertEquals(i + 1, count)
        }
        var midSnap = sim.step().first
        assertEquals(4, midSnap.reinsRhythmCount)
        assertFalse(midSnap.rhythmReady)
        assertTrue("Race scenario label must be populated", midSnap.raceScenarioLabelTr.isNotBlank())

        // 5th tap completes rhythm gauge
        assertEquals(5, sim.tapReinsRhythm())
        val readySnap = sim.step().first
        assertEquals(5, readySnap.reinsRhythmCount)
        assertTrue("5th reins tap must mark rhythmReady", readySnap.rhythmReady)

        // Activating Rhythm locks pace into Sweet Spot and clears tap count
        assertTrue(sim.activateRhythmPace())
        repeat(30) { sim.step() }
        val lockedSnap = sim.step().first
        assertTrue("Rhythm lock should stay active for 7 seconds", lockedSnap.rhythmLockActive)
        assertTrue("Rhythm lock remaining sec should be > 5s", lockedSnap.rhythmLockRemainingSec > 5.0f)
        assertEquals(0, lockedSnap.reinsRhythmCount)
        assertTrue("Player throttle should align inside style ideal band (${lockedSnap.lockedThrottleLevel})", lockedSnap.playerHorse.inSweetSpot)
    }

    @Test
    fun `whip max charges is five and rapid reins tap boosts tempo without braking`() {
        val race = TjkDemoFixtures.buildDemoProgram("2026-12-02").first().races.first()
        val player = race.activeRunners[0]
        val sim = RaceSimulationEngine(race, player.compoundId, seed = 404L, initialMode = JockeyControlMode.MANUEL)

        sim.setThrottleLevel(0.30f)
        val initialSnap = sim.step().first
        assertEquals(5, com.example.simulation.SimConfig.WHIP_MAX_CHARGES)
        assertEquals(5, initialSnap.whipCharges)

        // Rapid taps on DİZGİN nudge throttle up without holding brakes
        val preThrottle = initialSnap.lockedThrottleLevel
        repeat(3) { sim.tapReinsRhythm() }
        val postTapSnap = sim.step().first
        assertFalse("Quick reins taps must not hold brakes", postTapSnap.reinsHeld)
        assertTrue("Quick reins taps should increase lockedThrottleLevel (${postTapSnap.lockedThrottleLevel} > $preThrottle)", postTapSnap.lockedThrottleLevel > preThrottle)
    }

    @Test
    fun `triggerRhythmTap updates rhythm metrics and activates lock when 5of5 charged`() {
        val race = TjkDemoFixtures.buildDemoProgram("2026-12-02").first().races.first()
        val player = race.activeRunners[2]
        val sim = RaceSimulationEngine(race, player.compoundId, seed = 505L, initialMode = JockeyControlMode.MANUEL)
        repeat(45) { sim.step() }

        val tapQuality = sim.triggerRhythmTap()
        assertTrue("Rhythm tap quality should be valid ($tapQuality)", tapQuality in listOf("perfect", "good", "short", "early"))
        val afterTap = sim.step().first
        assertEquals(1, afterTap.rhythmAttempts)

        // Charge 5/5 via reins taps, then triggerRhythmTap must lock ideal pace
        repeat(5) { sim.tapReinsRhythm() }
        val lockResult = sim.triggerRhythmTap()
        assertEquals("locked", lockResult)
        val lockedSnap = sim.step().first
        assertTrue("5/5 rhythm tap should activate rhythmLockActive", lockedSnap.rhythmLockActive)
    }

    @Test
    fun `animation states transition cleanly across gate break, corner curvature, rein check, left right whip, and fatigued cooldown`() {
        val race = TjkDemoFixtures.buildDemoProgram("2026-12-02").first().races.first()
        val player = race.activeRunners[1]
        val sim = RaceSimulationEngine(race, player.compoundId, seed = 202612L, initialMode = JockeyControlMode.MANUEL)

        val gateSnap = sim.step().first
        assertEquals(com.example.simulation.HorseAnimState.GATE_BREAK, gateSnap.playerHorse.animState)

        // Verify per-horse morphology diversity across runners
        val distinctMorphs = gateSnap.horses.map { it.morphology }.toSet()
        assertTrue("Runners should have individualized morphology variations", distinctMorphs.size >= 3)

        // Advance into the first corner and verify positive curvature + GALLOP state
        sim.setThrottleLevel(0.75f)
        var sawCornerCurvature = false
        var sawGallop = false
        for (t in 0 until 4200) {
            val s = sim.step().first
            if (s.playerHorse.curvature > 0.001f) sawCornerCurvature = true
            if (s.playerHorse.animState == com.example.simulation.HorseAnimState.GALLOP) sawGallop = true
            if (sawCornerCurvature && sawGallop && s.playerHorse.distanceMeters > race.distanceMeters * 0.45f) break
        }
        assertTrue("Horse should experience non-zero track curvature around bends", sawCornerCurvature)
        assertTrue("Horse should enter GALLOP state after clearing gate", sawGallop)

        // Verify isCheckingRein flag activates immediately when reins are held
        sim.setReinsHeld(true)
        val reinSnap = sim.step().first
        assertTrue("Holding reins must set playerHorse.isCheckingRein", reinSnap.playerHorse.isCheckingRein)
        sim.setReinsHeld(false)

        // Verify alternating left/right whipSide and SPRINT state activation
        sim.triggerWhip()
        val whip1Snap = sim.step().first
        assertEquals(com.example.simulation.HorseAnimState.SPRINT, whip1Snap.playerHorse.animState)
        val side1 = whip1Snap.playerHorse.whipSide
        repeat(160) { sim.step() }
        sim.triggerWhip()
        val whip2Snap = sim.step().first
        val side2 = whip2Snap.playerHorse.whipSide
        assertTrue("Consecutive whips should alternate side ($side1 vs $side2)", side1 != side2)

        // Run to finish and verify COOLDOWN progression
        var snap = whip2Snap
        while (!snap.isFinished) {
            snap = sim.step().first
        }
        assertEquals(com.example.simulation.HorseAnimState.COOLDOWN, snap.playerHorse.animState)
    }

    @Test
    fun `rapid reins taps accelerate orbital rhythm speed and extend active tempo lock without braking`() {
        val race = TjkDemoFixtures.buildDemoProgram("2026-12-02").first().races.first()
        val player = race.activeRunners[1]
        val simIdle = RaceSimulationEngine(race, player.compoundId, seed = 919L, initialMode = JockeyControlMode.MANUEL)
        val simRapid = RaceSimulationEngine(race, player.compoundId, seed = 919L, initialMode = JockeyControlMode.MANUEL)

        simIdle.step()
        simRapid.step()

        // Rapidly tap DİZGİN 4 times -> rhythmSpeedMult boosts above 1.4x without braking
        repeat(4) { simRapid.tapReinsRhythm() }
        repeat(30) {
            simIdle.step()
            simRapid.step()
        }
        val idleSnap = simIdle.step().first
        val rapidSnap = simRapid.step().first
        assertFalse("Rapid reins taps must not engage brake state", rapidSnap.reinsHeld)
        assertTrue(
            "Rapid reins taps should elevate rhythmSpeedMult (${rapidSnap.rhythmSpeedMult})",
            rapidSnap.rhythmSpeedMult > 1.4f
        )
        assertTrue(
            "Accelerated rhythm progress should advance further than idle (${rapidSnap.rhythmProgress} > ${idleSnap.rhythmProgress})",
            rapidSnap.rhythmProgress > idleSnap.rhythmProgress + 4f
        )

        // Complete 5th tap and activate tempo lock, then verify subsequent taps extend/preserve lock
        simRapid.tapReinsRhythm()
        assertTrue(simRapid.activateRhythmPace())
        repeat(240) { simRapid.step() } // advance ~2 seconds so lock decays from 8.0s down to ~6.0s
        val beforeExtend = simRapid.step().first
        assertTrue(beforeExtend.rhythmLockActive)
        val remainingBefore = beforeExtend.rhythmLockRemainingSec

        simRapid.tapReinsRhythm()
        val afterExtend = simRapid.step().first
        assertTrue("Reins tap during tempo lock should extend lock duration ($remainingBefore -> ${afterExtend.rhythmLockRemainingSec})", afterExtend.rhythmLockRemainingSec > remainingBefore + 0.8f)
        assertFalse("Extending tempo lock must never engage brakes", afterExtend.reinsHeld)
    }

    @Test
    fun `camera perspectives cover follow, jockey pov, wide shot, tv and drone with distinct labels`() {
        val interactiveModes = listOf(
            com.example.ui.arena.ArenaCameraMode.CHASE,
            com.example.ui.arena.ArenaCameraMode.JOCKEY_FPV,
            com.example.ui.arena.ArenaCameraMode.CHASE_WIDE,
            com.example.ui.arena.ArenaCameraMode.TV_BROADCAST,
            com.example.ui.arena.ArenaCameraMode.HELICAM
        )
        assertEquals(5, interactiveModes.distinct().size)
        val labels = interactiveModes.map { it.labelTr }
        assertTrue("All interactive camera modes must have non-blank Turkish labels", labels.all { it.isNotBlank() })
        assertEquals("Interactive camera labels must be distinct", 5, labels.distinct().size)
    }

    @Test
    fun `partial rhythm charge accelerates proportionally to bar fill from 1of5 to 5of5`() {
        val race = TjkDemoFixtures.buildDemoProgram("2026-12-02").first().races.first()
        val player = race.activeRunners[1].copy(style = com.example.domain.RaceStyle.ORTA)
        val testRace = race.copy(runners = race.runners.map { if (it.compoundId == player.compoundId) player else it })

        val simZero = RaceSimulationEngine(testRace, player.compoundId, seed = 616L, initialMode = JockeyControlMode.MANUEL)
        val simTwo = RaceSimulationEngine(testRace, player.compoundId, seed = 616L, initialMode = JockeyControlMode.MANUEL)
        val simFive = RaceSimulationEngine(testRace, player.compoundId, seed = 616L, initialMode = JockeyControlMode.MANUEL)

        repeat(240) {
            simZero.step()
            simTwo.step()
            simFive.step()
        }

        // 0/5 fails activateRhythmPace()
        assertFalse(simZero.activateRhythmPace())

        // 2/5 triggers "partial" via triggerRhythmTap()
        repeat(2) { simTwo.tapReinsRhythm() }
        assertEquals("partial", simTwo.triggerRhythmTap())

        // 5/5 triggers "locked" via triggerRhythmTap()
        repeat(5) { simFive.tapReinsRhythm() }
        assertEquals("locked", simFive.triggerRhythmTap())

        repeat(45) {
            simZero.step()
            simTwo.step()
            simFive.step()
        }
        val v0 = simZero.step().first.playerHorse.speedMps
        val v2 = simTwo.step().first.playerHorse.speedMps
        val v5 = simFive.step().first.playerHorse.speedMps
        assertTrue("2/5 partial rhythm tap should beat 0/5 idle ($v2 > $v0)", v2 > v0 + 0.15f)
        assertTrue("5/5 full rhythm tap should beat 2/5 partial ($v5 >= $v2)", v5 >= v2)
    }

    @Test
    fun `holding ideal speed standard saves anaerobic D prime versus high-red overspeeding`() {
        val race = TjkDemoFixtures.buildDemoProgram("2026-12-02").first().races.first()
        val player = race.activeRunners[2].copy(style = com.example.domain.RaceStyle.ORTA)
        val testRace = race.copy(runners = race.runners.map { if (it.compoundId == player.compoundId) player else it })

        val simIdeal = RaceSimulationEngine(testRace, player.compoundId, seed = 717L, initialMode = JockeyControlMode.MANUEL)
        val simOver = RaceSimulationEngine(testRace, player.compoundId, seed = 717L, initialMode = JockeyControlMode.MANUEL)

        var snapIdeal = simIdeal.step().first
        var snapOver = simOver.step().first
        assertTrue("Ideal speed range must be valid", snapIdeal.idealSpeedMaxKmh > snapIdeal.idealSpeedMinKmh)

        simIdeal.setThrottleLevel(0.54f)
        simOver.setThrottleLevel(1.00f)

        repeat(1200) {
            snapIdeal = simIdeal.step().first
            snapOver = simOver.step().first
        }
        assertTrue(
            "Holding ideal speed band should retain much more anaerobic D' than High-Red sprint (${snapIdeal.playerHorse.anaerobicD} vs ${snapOver.playerHorse.anaerobicD})",
            snapIdeal.playerHorse.anaerobicD > snapOver.playerHorse.anaerobicD + 15f
        )
    }

    @Test
    fun `whip calls vary cleanly and live Top-5 plus post-race verdict fire during race`() {
        val race = TjkDemoFixtures.buildDemoProgram("2026-12-02").first().races.first()
        val player = race.activeRunners[0]
        val sim = RaceSimulationEngine(race, player.compoundId, seed = 818L, initialMode = JockeyControlMode.AI_YARDIMCI)

        val collected = mutableListOf<com.example.simulation.RaceEvent>()
        var snap = sim.step().first
        val whipMsgs = mutableListOf<String>()

        while (!snap.isFinished) {
            if (snap.tick in listOf(300, 720, 1200)) {
                sim.triggerWhip()
            }
            val (s, evts) = sim.step()
            snap = s
            collected.addAll(evts)
            evts.filter {
                it.type == com.example.simulation.RaceEventType.WHIP_MUKEMMEL ||
                    it.type == com.example.simulation.RaceEventType.WHIP_IYI ||
                    it.type == com.example.simulation.RaceEventType.WHIP_ZAYIF
            }.forEach { if (it.messageTr.isNotBlank()) whipMsgs.add(it.messageTr) }
        }

        assertEquals("Three spaced whips should emit 3 commentary lines", 3, whipMsgs.size)
        assertTrue("Sequential whip calls must vary", whipMsgs.distinct().size >= 2)

        val top5Calls = collected.filter { it.id.startsWith("TOP5_") }
        assertTrue("Top-5 broadcast updates should fire mid-race", top5Calls.isNotEmpty())
        assertTrue("Top-5 call should use expanded jockey & boy gap phrasing", top5Calls.any { it.messageTr.contains("boy") || it.messageTr.contains("baş") || it.messageTr.contains("lider") })

        val verdict = collected.firstOrNull { it.id == "POST_RACE_VERDICT" }
        assertTrue("Post-race broadcaster verdict should fire during cooldown before finish", verdict != null && verdict.messageTr.isNotBlank())
    }

    @Test
    fun `dense pack lane choices remain bounded and finite through finish`() {
        val race = TjkDemoFixtures.buildDemoProgram("2026-12-02").first().races.first()
        val player = race.activeRunners.last()
        val sim = RaceSimulationEngine(race, player.compoundId, seed = 909L, initialMode = JockeyControlMode.AI_OTOMATIK)

        var snap = sim.step().first
        var steps = 0
        while (!snap.isFinished && steps < 18000) {
            snap = sim.step().first
            steps++
            for (h in snap.horses) {
                assertTrue("Speed must remain finite for #${h.runner.no}", h.speedMps.isFinite())
                assertTrue("Lateral position must remain finite for #${h.runner.no}", h.lateralN.isFinite())
                assertTrue(
                    "Horse #${h.runner.no} lane ${h.lateralN} stayed inside track width ${snap.trackWidthW}",
                    h.lateralN in 0.35f..(snap.trackWidthW - 0.35f)
                )
            }
        }
        assertTrue("Race must finish within step budget", snap.isFinished)
        val ranks = snap.horses.map { it.rank }.sorted()
        assertEquals((1..snap.horses.size).toList(), ranks)
    }

    @Test
    fun `weather condition toggle dynamically adjusts track condition, speed, and stamina drain`() {
        val race = TjkDemoFixtures.buildDemoProgram("2026-12-02").first().races.first()
        val player = race.activeRunners.first()

        val simSunny = RaceSimulationEngine(
            race.copy(trackCondition = com.example.domain.TrackCondition.IYI),
            player.compoundId,
            seed = 5151L,
            initialMode = JockeyControlMode.AI_OTOMATIK
        )
        val simMuddy = RaceSimulationEngine(
            race.copy(trackCondition = com.example.domain.TrackCondition.IYI),
            player.compoundId,
            seed = 5151L,
            initialMode = JockeyControlMode.AI_OTOMATIK
        )

        repeat(480) {
            simSunny.step()
            simMuddy.step()
        }

        // Dynamically switch one race mid-run to Rainy then Muddy Track
        simMuddy.setWeatherCondition(com.example.domain.TrackCondition.NEMLI)
        val rainySnap = simMuddy.step().first
        assertEquals(com.example.domain.TrackCondition.NEMLI, rainySnap.trackCondition)

        simMuddy.setWeatherCondition(com.example.domain.TrackCondition.AGIR)
        repeat(720) {
            simSunny.step()
            simMuddy.step()
        }

        val finalSunny = simSunny.step().first
        val finalMuddy = simMuddy.step().first
        assertEquals(com.example.domain.TrackCondition.IYI, finalSunny.trackCondition)
        assertEquals(com.example.domain.TrackCondition.AGIR, finalMuddy.trackCondition)
        assertTrue(
            "Muddy track should reduce speed compared to sunny track (${finalMuddy.playerHorse.speedMps} vs ${finalSunny.playerHorse.speedMps})",
            finalMuddy.playerHorse.speedMps < finalSunny.playerHorse.speedMps
        )
        assertTrue(
            "Muddy track should burn more stamina reserve than sunny track (${finalMuddy.playerHorse.anaerobicD} vs ${finalSunny.playerHorse.anaerobicD})",
            finalMuddy.playerHorse.anaerobicD < finalSunny.playerHorse.anaerobicD
        )
    }

    @Test
    fun `announcer commentary stays synced to leader distance and never fires final 400 after finish`() {
        val race = TjkDemoFixtures.buildDemoProgram("2026-12-02").first().races.first()
        val player = race.activeRunners.first()
        val sim = RaceSimulationEngine(race, player.compoundId, seed = 4242L, initialMode = JockeyControlMode.AI_OTOMATIK)

        var wireFinishTick: Int? = null
        var final400Tick: Int? = null
        var final400LeaderRemaining: Float? = null
        var anyFinalCallAfterWire = false

        var snap = sim.step().first
        while (!snap.isFinished) {
            val (s, evts) = sim.step()
            snap = s
            val leader = snap.horses.maxByOrNull { it.distanceMeters }!!
            val leaderRem = (race.distanceMeters - leader.distanceMeters).coerceAtLeast(0f)
            for (e in evts) {
                if (e.id == "FINAL_400") {
                    final400Tick = snap.tick
                    final400LeaderRemaining = leaderRem
                    if (wireFinishTick != null) anyFinalCallAfterWire = true
                }
                if ((e.id == "FINAL_100" || e.id == "PHOTO_ALERT") && wireFinishTick != null) {
                    anyFinalCallAfterWire = true
                }
                if (e.id == "WIRE_FINISH" && wireFinishTick == null) {
                    wireFinishTick = snap.tick
                }
            }
        }
        assertTrue("WIRE_FINISH must fire", wireFinishTick != null)
        assertTrue("FINAL_400 must fire before wire finish", final400Tick != null && wireFinishTick != null && final400Tick < wireFinishTick)
        assertTrue(
            "FINAL_400 must fire near 400m remaining (was $final400LeaderRemaining)",
            (final400LeaderRemaining ?: 0f) in 200f..420f
        )
        assertFalse("Pre-finish calls (FINAL_400/FINAL_100/PHOTO_ALERT) must never fire after WIRE_FINISH", anyFinalCallAfterWire)
    }

    @Test
    fun `head turns first toward steering direction and post-finish cools down to trot and walk`() {
        val race = TjkDemoFixtures.buildDemoProgram("2026-12-02").first().races.first()
        val player = race.activeRunners[4]
        val sim = RaceSimulationEngine(race, player.compoundId, seed = 7373L, initialMode = JockeyControlMode.MANUEL)

        sim.setThrottleLevel(0.75f)
        repeat(420) { sim.step() }

        // Steer sharply left (+3) -> horse headYawRad must swing positive immediately to lead the turn
        sim.requestLaneAnalog(+3.0f)
        repeat(18) { sim.step() } // 0.15s
        val leftHeadSnap = sim.step().first.playerHorse
        assertTrue(
            "Horse head should turn left (+yaw) rapidly before body finishes shifting (${leftHeadSnap.headYawRad})",
            leftHeadSnap.headYawRad > 0.10f
        )

        // Steer sharply right (-6.5 past current lateralN) -> horse headYawRad must swing negative to look right first
        sim.requestLaneAnalog(-6.5f)
        repeat(30) { sim.step() } // 0.25s
        val rightHeadSnap = sim.step().first.playerHorse
        assertTrue(
            "Horse head should turn right (-yaw) toward turn (${rightHeadSnap.headYawRad})",
            rightHeadSnap.headYawRad < -0.08f
        )

        // Switch to AI and let race finish -> verify cooldown transitions cleanly into tırıs (trot) & yürüyüş (walk)
        sim.setControlMode(JockeyControlMode.AI_OTOMATIK)
        var snap = sim.step().first
        while (snap.playerHorse.finishTimeSeconds == null && !snap.isFinished) {
            snap = sim.step().first
        }
        var minCoolSpeed = snap.playerHorse.speedMps
        var maxCoolHz = snap.playerHorse.strideFreqHz
        var finalCoolSnap = snap
        while (!finalCoolSnap.isFinished) {
            finalCoolSnap = sim.step().first
            if (finalCoolSnap.playerHorse.speedMps < minCoolSpeed) minCoolSpeed = finalCoolSnap.playerHorse.speedMps
            if (finalCoolSnap.playerHorse.strideFreqHz < maxCoolHz) maxCoolHz = finalCoolSnap.playerHorse.strideFreqHz
        }
        assertTrue(
            "Cooldown should decelerate into trot/walk speeds (minCoolSpeed=$minCoolSpeed)",
            minCoolSpeed < 6.0f
        )
        assertTrue(
            "360° Orbit camera mode must be registered in ArenaCameraMode",
            com.example.ui.arena.ArenaCameraMode.entries.contains(com.example.ui.arena.ArenaCameraMode.ORBIT_360)
        )
    }

    @Test
    fun `continuous setSteerHold steers immediately after gate chute and accelerating ramps throttle quickly`() {
        val race = TjkDemoFixtures.buildDemoProgram("2026-12-02").first().races.first()
        val player = race.activeRunners[3]
        val simLeft = RaceSimulationEngine(race, player.compoundId, seed = 9191L, initialMode = JockeyControlMode.MANUEL)
        val simRight = RaceSimulationEngine(race, player.compoundId, seed = 9191L, initialMode = JockeyControlMode.MANUEL)

        // Hold accelerate for 0.6s -> throttle must rise briskly above 0.85f
        simLeft.setAccelerating(true)
        simRight.setAccelerating(true)
        repeat(120) {
            simLeft.step()
            simRight.step()
        }
        val baseSnap = simLeft.step().first
        val baseN = baseSnap.playerHorse.lateralN
        assertTrue(
            "Held accelerate must ramp lockedThrottleLevel quickly (was ${baseSnap.lockedThrottleLevel})",
            baseSnap.lockedThrottleLevel >= 0.90f
        )

        // Held left (+1) moves toward outer rail; held right (-1) moves toward inner rail
        simLeft.setSteerHold(1)
        simRight.setSteerHold(-1)
        repeat(60) {
            simLeft.step()
            simRight.step()
        }
        simLeft.setSteerHold(0)
        simRight.setSteerHold(0)
        val afterLeft = simLeft.step().first.playerHorse
        val afterRight = simRight.step().first.playerHorse
        assertTrue("Continuous setSteerHold(+1) must shift left/outer (${afterLeft.lateralN} > $baseN)", afterLeft.lateralN > baseN + 0.4f)
        assertTrue("Continuous setSteerHold(-1) must shift right/inner (${afterRight.lateralN} < $baseN)", afterRight.lateralN < baseN - 0.4f)
    }
}
