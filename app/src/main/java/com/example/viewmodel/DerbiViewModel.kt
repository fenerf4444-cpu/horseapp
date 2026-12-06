package com.example.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.SoundEngine
import com.example.data.TjkDemoFixtures
import com.example.data.TjkFetchResult
import com.example.data.TjkRepository
import com.example.data.local.DerbiDatabase
import com.example.data.local.GameSettings
import com.example.data.local.SettingsRepository
import com.example.domain.DataProvenance
import com.example.domain.DataSourceStatus
import com.example.domain.Hippodrome
import com.example.domain.LightingMode
import com.example.domain.OfficialRaceResult
import com.example.domain.Race
import com.example.domain.Runner
import com.example.domain.SurfaceType
import com.example.domain.TrackCondition
import com.example.player.CareerCatalog
import com.example.player.CareerEngine
import com.example.player.CareerProfile
import com.example.player.CareerRepository
import com.example.player.MountEligibility
import com.example.player.MountSelectionState
import com.example.player.RewardBreakdown
import com.example.simulation.JockeyControlMode
import com.example.simulation.OvalTrack
import com.example.simulation.PhysicsTestResult
import com.example.simulation.PhysicsVerificationSuite
import com.example.simulation.PlayerInputFrame
import com.example.simulation.RaceEvent
import com.example.simulation.RaceEventType
import com.example.simulation.RaceSimulationEngine
import com.example.simulation.SimConfig
import com.example.simulation.SimTuningConfig
import com.example.simulation.SimulationSnapshot
import com.example.simulation.WhipFeedback
import com.example.ui.arena.ArenaCameraMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class DerbiUiState(
    val programDateIso: String = TjkRepository.todayIstanbulIso(),
    val isLoadingProgram: Boolean = false,
    val programErrorTr: String? = null,
    val programProvenance: DataProvenance = DataProvenance(
        source = DataSourceStatus.VERI_BEKLENIYOR,
        retrievedAtMillis = System.currentTimeMillis(),
        programDate = TjkRepository.todayIstanbulIso()
    ),
    val hippodromes: List<Hippodrome> = emptyList(),
    val selectedHippodrome: Hippodrome? = null,
    val isLoadingRaces: Boolean = false,
    val racesErrorTr: String? = null,
    val selectedRace: Race? = null,
    val mountSelection: MountSelectionState? = null,
    val controlMode: JockeyControlMode = JockeyControlMode.MANUEL,
    val careerProfile: CareerProfile = CareerProfile(),
    val settings: GameSettings = GameSettings(),
    val liveSnapshot: SimulationSnapshot? = null,
    val isRacePaused: Boolean = false,
    val isReplayMode: Boolean = false,
    val isFinalStretchReplay: Boolean = false,
    val lastReplaySeed: Long = 0L,
    val lastReplayFrames: List<PlayerInputFrame> = emptyList(),
    val lastRewardBreakdown: RewardBreakdown? = null,
    val postRaceDiagnosisTr: String = "",
    val officialRaceResult: OfficialRaceResult? = null,
    val isLoadingOfficialResult: Boolean = false,
    val compareRunners: List<Runner> = emptyList(),
    val tutorialDismissed: Boolean = false,
    val tuningConfig: SimTuningConfig = SimTuningConfig(),
    val showTuneOverlay: Boolean = false,
    val physicsTestResults: List<PhysicsTestResult> = emptyList(),
    val isRunningPhysicsTests: Boolean = false,
    val telemetryFps: Int = 60,
    val telemetrySimMs: Float = 0f,
    val lastCollisionPulseTick: Int = -1,
    val lastWhipPulseTick: Int = -1,
    val lobbyShowcaseSurface: SurfaceType = SurfaceType.CIM,
    val lobbyShowcaseCond: TrackCondition = TrackCondition.IYI,
    val lobbyShowcaseLighting: LightingMode = LightingMode.NIGHT,
    val selectedCameraMode: ArenaCameraMode = ArenaCameraMode.CHASE
)

class DerbiViewModel(application: Application) : AndroidViewModel(application) {

    private val db = DerbiDatabase.getInstance(application)
    private val tjkRepo = TjkRepository(db.tjkCacheDao())
    private val careerRepo = CareerRepository(db.careerSaveDao())
    private val settingsRepo = SettingsRepository(application)
    val soundEngine = SoundEngine(application)

    private val _uiState = MutableStateFlow(DerbiUiState())
    val uiState: StateFlow<DerbiUiState> = _uiState.asStateFlow()

    private var simEngine: RaceSimulationEngine? = null
    private var simJob: Job? = null
    private var lastSeed: Long = System.currentTimeMillis()
    private var lastStartReaction: Float = 0.75f
    private var photoShutterFired: Boolean = false

    init {
        viewModelScope.launch {
            val loadedCareer = careerRepo.loadProfile()
            _uiState.update { it.copy(careerProfile = loadedCareer) }
        }
        viewModelScope.launch {
            settingsRepo.settingsFlow.collect { s ->
                soundEngine.updateSettings(s)
                _uiState.update { it.copy(settings = s) }
            }
        }
        loadDailyProgram(_uiState.value.programDateIso)
    }

    fun shiftProgramDate(deltaDays: Int) {
        val nextDate = TjkRepository.shiftIstanbulIso(_uiState.value.programDateIso, deltaDays)
        _uiState.update { it.copy(programDateIso = nextDate) }
        loadDailyProgram(nextDate, forceRefresh = false)
    }

    fun loadDailyProgram(dateIso: String = _uiState.value.programDateIso, forceRefresh: Boolean = false) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingProgram = true, programErrorTr = null) }
            when (val res = tjkRepo.loadDailyHippodromes(dateIso, forceRefresh)) {
                is TjkFetchResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isLoadingProgram = false,
                            hippodromes = res.data,
                            programProvenance = res.provenance,
                            programErrorTr = null
                        )
                    }
                }
                is TjkFetchResult.Error -> {
                    _uiState.update {
                        it.copy(
                            isLoadingProgram = false,
                            hippodromes = emptyList(),
                            programProvenance = res.provenance,
                            programErrorTr = res.messageTr
                        )
                    }
                }
            }
        }
    }

    fun activateDemoMode() {
        soundEngine.playUiClick()
        val demoHips = TjkDemoFixtures.buildDemoProgram(_uiState.value.programDateIso)
        _uiState.update {
            it.copy(
                isLoadingProgram = false,
                hippodromes = demoHips,
                programProvenance = demoHips.first().provenance,
                programErrorTr = null
            )
        }
    }

    fun selectHippodrome(hip: Hippodrome) {
        soundEngine.playUiClick()
        _uiState.update { it.copy(selectedHippodrome = hip, isLoadingRaces = true, racesErrorTr = null) }
        viewModelScope.launch {
            when (val res = tjkRepo.loadHippodromeRaces(hip)) {
                is TjkFetchResult.Success -> {
                    _uiState.update {
                        it.copy(
                            selectedHippodrome = res.data,
                            isLoadingRaces = false,
                            racesErrorTr = null
                        )
                    }
                }
                is TjkFetchResult.Error -> {
                    _uiState.update {
                        it.copy(
                            isLoadingRaces = false,
                            racesErrorTr = res.messageTr
                        )
                    }
                }
            }
        }
    }

    fun selectRace(race: Race) {
        soundEngine.playUiClick()
        val profile = _uiState.value.careerProfile
        val eligibilities = CareerEngine.computeEligibility(race, profile.license)
        val mountState = CareerEngine.initialMountCandidates(
            eligibilities = eligibilities,
            extraRerolls = profile.extraRerolls,
            seed = System.currentTimeMillis()
        )
        _uiState.update {
            it.copy(
                selectedRace = race,
                mountSelection = mountState,
                compareRunners = emptyList(),
                lastRewardBreakdown = null,
                officialRaceResult = null
            )
        }
    }

    fun rerollMountCandidates() {
        soundEngine.playUiClick()
        val current = _uiState.value.mountSelection ?: return
        val next = CareerEngine.rerollCandidates(current, System.currentTimeMillis())
        _uiState.update { it.copy(mountSelection = next) }
    }

    fun pickRandomMount() {
        soundEngine.playUiClick()
        val current = _uiState.value.mountSelection ?: return
        val next = CareerEngine.pickRandomMount(current, System.currentTimeMillis())
        _uiState.update { it.copy(mountSelection = next) }
    }

    fun selectMount(mount: MountEligibility) {
        if (!mount.isUnlocked) return
        soundEngine.playUiClick()
        _uiState.update {
            it.copy(mountSelection = it.mountSelection?.copy(selectedMount = mount, usedRandomMount = false))
        }
    }

    fun toggleCompareRunner(runner: Runner) {
        soundEngine.playUiClick()
        _uiState.update { state ->
            val exists = state.compareRunners.any { it.compoundId == runner.compoundId }
            val next = if (exists) {
                state.compareRunners.filterNot { it.compoundId == runner.compoundId }
            } else if (state.compareRunners.size < 3) {
                state.compareRunners + runner
            } else {
                state.compareRunners.drop(1) + runner
            }
            state.copy(compareRunners = next)
        }
    }

    fun setControlMode(mode: JockeyControlMode) {
        soundEngine.playUiClick()
        simEngine?.setControlMode(mode)
        _uiState.update { it.copy(controlMode = mode) }
    }

    fun startSimulation(
        startReactionScore: Float,
        replayMode: Boolean = false,
        finalStretchOnly: Boolean = false
    ) {
        val race = _uiState.value.selectedRace ?: return
        val mount = _uiState.value.mountSelection?.selectedMount?.runner ?: return
        val seed = if (replayMode) _uiState.value.lastReplaySeed else System.currentTimeMillis()
        lastSeed = seed
        lastStartReaction = startReactionScore
        photoShutterFired = false

        val track = OvalTrack.fromProfile(_uiState.value.selectedHippodrome?.profile)
        val engine = RaceSimulationEngine(
            race = race,
            playerRunnerId = mount.compoundId,
            seed = seed,
            initialMode = _uiState.value.controlMode,
            track = track,
            tuning = _uiState.value.tuningConfig,
            simplifiedDifficulty = _uiState.value.settings.simplifiedControls,
            startReactionScore = startReactionScore
        )
        if (replayMode) {
            engine.enableReplay(_uiState.value.lastReplayFrames)
        }
        simEngine = engine

        if (replayMode && finalStretchOnly) {
            val stretchStartM = (race.distanceMeters - 400f).coerceAtLeast(0f)
            var snap = engine.step().first
            while (!snap.isFinished && snap.playerHorse.distanceMeters < stretchStartM) {
                snap = engine.step().first
            }
            val progress = (snap.playerHorse.distanceMeters / snap.raceDistanceMeters.coerceAtLeast(1)).coerceIn(0f, 1f)
            soundEngine.updateRaceAudioLoops(
                playerSpeedMps = snap.playerHorse.speedMps,
                progressRatio = progress,
                isPaused = false,
                isCooldown = snap.isPostFinishCooldown
            )
            soundEngine.announce("Son 400 metre tekrarı! Safkanlar son düzlükte!", priority = 8, excitement = 0.85f)
            _uiState.update {
                it.copy(
                    isRacePaused = false,
                    isReplayMode = true,
                    isFinalStretchReplay = true,
                    lastCollisionPulseTick = -1,
                    lastWhipPulseTick = -1,
                    liveSnapshot = snap
                )
            }
            runSimulationLoop()
            return
        }

        soundEngine.playRaceStartSequence()
        soundEngine.vibrateMs(25L)

        _uiState.update {
            it.copy(
                isRacePaused = false,
                isReplayMode = replayMode,
                isFinalStretchReplay = false,
                lastCollisionPulseTick = -1,
                lastWhipPulseTick = -1,
                liveSnapshot = engine.step().first
            )
        }
        runSimulationLoop()
    }

    private fun runSimulationLoop() {
        simJob?.cancel()
        simJob = viewModelScope.launch {
            var lastNs = System.nanoTime()
            var accum = 0f
            var fpsFrames = 0
            var fpsTimer = 0f
            var currentFps = 60
            var smoothedTimeScale = 1.0f

            while (isActive) {
                val nowNs = System.nanoTime()
                val rawFrameSec = ((nowNs - lastNs) / 1_000_000_000f).coerceIn(0f, SimConfig.MAX_FRAME_SEC)
                lastNs = nowNs

                if (!_uiState.value.isRacePaused) {
                    val engine = simEngine ?: break
                    val preSnap = _uiState.value.liveSnapshot
                    val targetScale = when {
                        preSnap?.isFinal30mPhotoZone == true -> 0.40f
                        preSnap?.isSlowMoPhotoFinish == true -> 0.48f
                        else -> 1.0f
                    }
                    smoothedTimeScale += (targetScale - smoothedTimeScale) * (rawFrameSec * 6.5f).coerceIn(0f, 1f)
                    accum += rawFrameSec * smoothedTimeScale

                    val simStartNs = System.nanoTime()
                    var latestSnap: SimulationSnapshot? = null
                    val frameEvents = mutableListOf<RaceEvent>()
                    var stepsThisFrame = 0
                    while (accum >= SimConfig.DT && stepsThisFrame < 12) {
                        val (s, evts) = engine.step()
                        latestSnap = s
                        frameEvents.addAll(evts)
                        accum -= SimConfig.DT
                        stepsThisFrame++
                        if (s.isFinished) break
                    }
                    val simMs = (System.nanoTime() - simStartNs) / 1_000_000f

                    fpsFrames++
                    fpsTimer += rawFrameSec
                    if (fpsTimer >= 0.5f) {
                        currentFps = (fpsFrames / fpsTimer).toInt().coerceIn(1, 120)
                        fpsFrames = 0
                        fpsTimer = 0f
                    }

                    if (latestSnap != null) {
                        val race = _uiState.value.selectedRace
                        val surface = race?.surface ?: SurfaceType.CIM
                        val cond = race?.trackCondition ?: TrackCondition.IYI
                        val progress = (latestSnap.playerHorse.distanceMeters / latestSnap.raceDistanceMeters.coerceAtLeast(1)).coerceIn(0f, 1f)
                        soundEngine.updateCrowdFinishSurge(progress)
                        soundEngine.updateRaceAudioLoops(
                            playerSpeedMps = latestSnap.playerHorse.speedMps,
                            progressRatio = progress,
                            isPaused = false,
                            isCooldown = latestSnap.isPostFinishCooldown
                        )
                        if (!photoShutterFired && (latestSnap.isFinal30mPhotoZone || latestSnap.horses.firstOrNull()?.finishTimeSeconds != null)) {
                            photoShutterFired = true
                            soundEngine.playPhotoFinishShutter()
                        }

                        var collisionTick = _uiState.value.lastCollisionPulseTick
                        var whipTick = _uiState.value.lastWhipPulseTick
                        for (evt in frameEvents) {
                            when (evt.type) {
                                RaceEventType.HOOF_HIT -> {
                                    soundEngine.playHoofHit(surface, cond, evt.horseDistanceToCamera)
                                }
                                RaceEventType.BREATH -> {
                                    soundEngine.playBreath(evt.fatigueRatio)
                                }
                                RaceEventType.CONTACT -> {
                                    soundEngine.playHorseCollision()
                                    soundEngine.vibrateMs(12L)
                                    collisionTick = latestSnap.tick
                                }
                                RaceEventType.WHIP_MUKEMMEL -> {
                                    soundEngine.playWhipChain(isPerfect = true)
                                    soundEngine.vibrateMs(25L)
                                    whipTick = latestSnap.tick
                                }
                                RaceEventType.WHIP_IYI, RaceEventType.WHIP_ZAYIF -> {
                                    soundEngine.playWhipChain(isPerfect = false)
                                    soundEngine.vibrateMs(15L)
                                    whipTick = latestSnap.tick
                                }
                                RaceEventType.FLOW_ACTIVATED -> {
                                    soundEngine.vibrateMs(12L)
                                    soundEngine.announce(evt.messageTr, evt.priority, 0.55f)
                                }
                                RaceEventType.FINISH -> {
                                    soundEngine.vibrateMs(60L)
                                    soundEngine.announce(evt.messageTr, evt.priority, 0.95f)
                                }
                                else -> {
                                    if (evt.messageTr.isNotBlank()) {
                                        val exc = if (evt.priority >= 8) 0.9f else 0.45f
                                        soundEngine.announce(evt.messageTr, evt.priority, exc)
                                    }
                                }
                            }
                        }

                        _uiState.update {
                            it.copy(
                                liveSnapshot = latestSnap,
                                telemetryFps = currentFps,
                                telemetrySimMs = simMs,
                                lastCollisionPulseTick = collisionTick,
                                lastWhipPulseTick = whipTick
                            )
                        }

                        if (latestSnap.isFinished) {
                            soundEngine.stopRaceAudioLoops()
                            onSimulationFinished(latestSnap)
                            break
                        }
                    }
                } else {
                    soundEngine.updateRaceAudioLoops(0f, 0f, isPaused = true, isCooldown = false)
                }
                delay(16L)
            }
        }
    }

    private fun onSimulationFinished(snap: SimulationSnapshot) {
        val state = _uiState.value
        val race = state.selectedRace ?: return
        val hip = state.selectedHippodrome ?: return
        val mount = state.mountSelection ?: return
        val playerRunner = snap.playerHorse.runner

        if (!state.isReplayMode) {
            val (updatedProfile, breakdown) = CareerEngine.calculateRewards(
                profile = state.careerProfile,
                race = race,
                hipKey = hip.key,
                selectedRunner = playerRunner,
                finishPosition = snap.playerHorse.rank,
                tempoScore = snap.tempoScore,
                greenBandRatio = snap.greenTimeRatio,
                photoMarginSeconds = snap.photoMarginSeconds,
                wasBoxedInAndWon = snap.wasBoxedInDuringRace && snap.playerHorse.rank == 1,
                perfectWhipCount = snap.perfectWhipCount,
                perfectStart = snap.perfectStartAchieved,
                usedRandomMount = mount.usedRandomMount,
                wasManualMode = state.controlMode != JockeyControlMode.AI_OTOMATIK
            )
            viewModelScope.launch { careerRepo.saveProfile(updatedProfile) }
            if (snap.playerHorse.rank <= 3) soundEngine.playVictoryJingle()

            _uiState.update {
                it.copy(
                    careerProfile = updatedProfile,
                    lastRewardBreakdown = breakdown,
                    postRaceDiagnosisTr = RaceSimulationEngine.buildPostRaceAnalysis(snap),
                    lastReplaySeed = lastSeed,
                    lastReplayFrames = snap.replayFrames
                )
            }

            fetchOfficialResult(hip, race)
        }
    }

    private fun fetchOfficialResult(hip: Hippodrome, race: Race) {
        if (hip.provenance.source == DataSourceStatus.DEMO) return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingOfficialResult = true) }
            val res = tjkRepo.loadOfficialRaceResult(hip.programDate, hip.key, race.raceNo)
            _uiState.update { it.copy(isLoadingOfficialResult = false, officialRaceResult = res) }
        }
    }

    fun setAccelerating(pressed: Boolean) {
        simEngine?.setAccelerating(pressed)
    }

    fun shiftLane(delta: Int) {
        simEngine?.requestLaneShift(delta)
        soundEngine.vibrateMs(8L)
    }

    fun shiftLaneAnalog(deltaMeters: Float) {
        simEngine?.requestLaneAnalog(deltaMeters)
    }

    fun triggerWhip() {
        val fb = simEngine?.triggerWhip() ?: return
        val tickNow = _uiState.value.liveSnapshot?.tick ?: 0
        when (fb) {
            WhipFeedback.MUKEMMEL -> {
                soundEngine.playWhipChain(isPerfect = true)
                soundEngine.vibrateMs(25L)
                _uiState.update { it.copy(lastWhipPulseTick = tickNow) }
            }
            WhipFeedback.IYI -> {
                soundEngine.playWhipChain(isPerfect = false)
                soundEngine.vibrateMs(18L)
                _uiState.update { it.copy(lastWhipPulseTick = tickNow) }
            }
            WhipFeedback.ZAYIF -> {
                soundEngine.playWhipChain(isPerfect = false)
                soundEngine.vibrateMs(10L)
                _uiState.update { it.copy(lastWhipPulseTick = tickNow) }
            }
            WhipFeedback.NONE -> Unit
        }
    }

    fun setRacePaused(paused: Boolean) {
        if (paused) {
            simEngine?.setAccelerating(false)
            soundEngine.updateRaceAudioLoops(0f, 0f, isPaused = true, isCooldown = false)
        }
        _uiState.update { it.copy(isRacePaused = paused) }
    }

    fun stopRace() {
        simJob?.cancel()
        simEngine = null
        soundEngine.stopSpeech()
        soundEngine.stopRaceAudioLoops()
    }

    fun toggleMute() {
        soundEngine.toggleMute()
    }

    fun updateTuning(next: SimTuningConfig) {
        simEngine?.updateTuning(next)
        _uiState.update { it.copy(tuningConfig = next) }
    }

    fun toggleTuneOverlay() {
        soundEngine.playUiClick()
        _uiState.update { it.copy(showTuneOverlay = !it.showTuneOverlay) }
    }

    fun setLobbyPreview(surface: SurfaceType, cond: TrackCondition, lighting: LightingMode) {
        soundEngine.playUiClick()
        _uiState.update {
            it.copy(
                lobbyShowcaseSurface = surface,
                lobbyShowcaseCond = cond,
                lobbyShowcaseLighting = lighting
            )
        }
    }

    fun cycleCameraMode() {
        soundEngine.playUiClick()
        val order = listOf(
            ArenaCameraMode.CHASE,
            ArenaCameraMode.TV_BROADCAST,
            ArenaCameraMode.JOCKEY_FPV,
            ArenaCameraMode.HELICAM
        )
        _uiState.update { state ->
            val idx = order.indexOf(state.selectedCameraMode)
            val next = order[(idx + 1) % order.size]
            state.copy(selectedCameraMode = next)
        }
    }

    fun runHeadlessPhysicsTests() {
        if (_uiState.value.isRunningPhysicsTests) return
        soundEngine.playUiClick()
        viewModelScope.launch(Dispatchers.Default) {
            _uiState.update { it.copy(isRunningPhysicsTests = true) }
            val results = PhysicsVerificationSuite.runAllTests(_uiState.value.tuningConfig)
            _uiState.update { it.copy(isRunningPhysicsTests = false, physicsTestResults = results) }
        }
    }

    fun claimQuest(questId: String) {
        var claimedNow = false
        _uiState.update { state ->
            val q = state.careerProfile.dailyQuests.find { it.id == questId } ?: return@update state
            if (q.claimed || q.progress < q.target) return@update state
            claimedNow = true
            val updatedQuests = state.careerProfile.dailyQuests.map {
                if (it.id == questId) it.copy(claimed = true) else it
            }
            val nextProfile = state.careerProfile.copy(
                xp = state.careerProfile.xp + q.xpReward,
                pts = state.careerProfile.pts + q.ptsReward,
                dailyQuests = updatedQuests
            )
            viewModelScope.launch { careerRepo.saveProfile(nextProfile) }
            state.copy(careerProfile = nextProfile)
        }
        if (claimedNow) {
            soundEngine.playRewardCoin()
        }
    }

    fun buyOrEquipCosmetic(cosmeticId: String) {
        soundEngine.playUiClick()
        val item = CareerCatalog.cosmetics.find { it.id == cosmeticId } ?: return
        _uiState.update { state ->
            val p = state.careerProfile
            val nextProfile = if (cosmeticId in p.unlockedCosmeticIds) {
                p.copy(equippedCosmeticId = cosmeticId)
            } else if (p.pts >= item.costPts) {
                p.copy(
                    pts = p.pts - item.costPts,
                    unlockedCosmeticIds = p.unlockedCosmeticIds + cosmeticId,
                    equippedCosmeticId = cosmeticId
                )
            } else {
                return@update state
            }
            viewModelScope.launch { careerRepo.saveProfile(nextProfile) }
            state.copy(careerProfile = nextProfile)
        }
    }

    fun buyScoutingReport() {
        soundEngine.playUiClick()
        _uiState.update { state ->
            val p = state.careerProfile
            if (p.scoutingUnlocked || p.pts < 120) return@update state
            val next = p.copy(pts = p.pts - 120, scoutingUnlocked = true)
            viewModelScope.launch { careerRepo.saveProfile(next) }
            state.copy(careerProfile = next)
        }
    }

    fun buyExtraRerollPass() {
        soundEngine.playUiClick()
        _uiState.update { state ->
            val p = state.careerProfile
            if (p.extraRerolls >= 2 || p.pts < 180) return@update state
            val next = p.copy(pts = p.pts - 180, extraRerolls = p.extraRerolls + 1)
            viewModelScope.launch { careerRepo.saveProfile(next) }
            state.copy(careerProfile = next)
        }
    }

    fun updateSettings(transform: (GameSettings) -> GameSettings) {
        viewModelScope.launch { settingsRepo.updateSettings(transform) }
    }

    fun dismissTutorial() {
        _uiState.update { it.copy(tutorialDismissed = true) }
    }

    fun resolveLightingMode(): LightingMode {
        val hip = _uiState.value.selectedHippodrome
        val race = _uiState.value.selectedRace
        if (hip?.isNightRace == true) return LightingMode.NIGHT
        val hour = race?.timeText?.substringBefore(":")?.toIntOrNull()
        return when {
            hour != null && hour >= 19 -> LightingMode.NIGHT
            hour != null && hour in 17..18 -> LightingMode.SUNSET
            else -> LightingMode.DAY
        }
    }

    override fun onCleared() {
        super.onCleared()
        simJob?.cancel()
        soundEngine.release()
    }
}
