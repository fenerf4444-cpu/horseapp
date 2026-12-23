package com.example.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.AiAudioUiState
import com.example.audio.AiGeneratedAudio
import com.example.audio.AiRaceAudioService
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
import com.example.domain.LightingPreference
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
import com.example.simulation.ReplayFrame
import com.example.simulation.ReplayHorsePose
import com.example.simulation.SimConfig
import com.example.simulation.SimTuningConfig
import com.example.simulation.SimulationSnapshot
import com.example.simulation.WhipFeedback
import com.example.ui.arena.ArenaCameraMode
import kotlinx.coroutines.CancellationException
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
    val lobbyShowcaseLighting: LightingMode = LightingMode.DAY,
    val selectedCameraMode: ArenaCameraMode = ArenaCameraMode.CHASE,
    val autoTvDirectorEnabled: Boolean = false,
    val orbitYawRad: Float = 0.68f,
    val orbitPitchRad: Float = 0.28f,
    val orbitDistanceM: Float = 5.4f,
    val orbitAutoRotate: Boolean = false,
    val lobbyShowcaseHopTick: Int = 0,
    val aiGateAudioState: AiAudioUiState = AiAudioUiState.Idle,
    val aiVerdictAudioState: AiAudioUiState = AiAudioUiState.Idle,
    val replayRecordedFrames: List<ReplayFrame> = emptyList(),
    val replayTimelineIndex: Int = 0,
    val replayScrubPaused: Boolean = false,
    val replayPlaybackSpeed: Float = 1f,
    val isLiveAiVoiceActive: Boolean = false
)

class DerbiViewModel(application: Application) : AndroidViewModel(application) {

    private val db = DerbiDatabase.getInstance(application)
    private val tjkRepo = TjkRepository(db.tjkCacheDao())
    private val careerRepo = CareerRepository(db.careerSaveDao())
    private val settingsRepo = SettingsRepository(application)
    val soundEngine = SoundEngine(application)

    private val _uiState = MutableStateFlow(DerbiUiState())
    val uiState: StateFlow<DerbiUiState> = _uiState.asStateFlow()

    private val aiAudioService = AiRaceAudioService()
    private var gateAudioJob: Job? = null
    private var midRaceAudioJob: Job? = null
    private var stretchAudioJob: Job? = null
    private var wireAudioJob: Job? = null
    private var verdictAudioJob: Job? = null
    private var preparedGateKey: String? = null
    private var raceStartedWallMs: Long = 0L
    private var gateAiDelivered: Boolean = false
    private var midRaceAiRequested: Boolean = false
    private var midRaceAiPlayed: Boolean = false
    private var stretchAiRequested: Boolean = false
    private var stretchAiAudio: AiGeneratedAudio? = null
    private var stretchAiPlayed: Boolean = false
    private var stretchWaitingSinceMs: Long = 0L
    private var wireAiRequested: Boolean = false
    private var wireAiAudio: AiGeneratedAudio? = null
    private var wireAiPlayed: Boolean = false
    private var wireWaitingSinceMs: Long = 0L
    private var simEngine: RaceSimulationEngine? = null
    private var simJob: Job? = null
    private var replayScrubJob: Job? = null
    private val recordingFrames = ArrayList<ReplayFrame>(900)
    private var lastRecordedSnapshotTemplate: SimulationSnapshot? = null
    private var lastSeed: Long = System.currentTimeMillis()
    private var lastStartReaction: Float = 0.75f
    private var photoShutterFired: Boolean = false
    private var lastSyncedControlDefault: String? = null
    private var lastSyncedCameraDefault: String? = null
    private var currentRouteIsRaceActive: Boolean = false

    init {
        viewModelScope.launch {
            val loadedCareer = careerRepo.loadProfile()
            val rolledCup = CareerEngine.rollWeeklyCupIfNeeded(loadedCareer.weeklyCup)
            val normalizedCareer = if (rolledCup != loadedCareer.weeklyCup) {
                loadedCareer.copy(weeklyCup = rolledCup).also { careerRepo.saveProfile(it) }
            } else {
                loadedCareer
            }
            _uiState.update { it.copy(careerProfile = normalizedCareer) }
        }
        viewModelScope.launch {
            soundEngine.isAiVoicePlayingFlow.collect { active ->
                _uiState.update { it.copy(isLiveAiVoiceActive = active) }
            }
        }
        viewModelScope.launch {
            settingsRepo.settingsFlow.collect { s ->
                soundEngine.updateSettings(s)
                _uiState.update { state ->
                    val nextControl = if (lastSyncedControlDefault != s.defaultControlMode && simEngine == null) {
                        JockeyControlMode.entries.firstOrNull { it.name == s.defaultControlMode } ?: state.controlMode
                    } else state.controlMode
                    val nextCam = if (lastSyncedCameraDefault != s.defaultCameraMode && simEngine == null) {
                        ArenaCameraMode.entries.firstOrNull { it.name == s.defaultCameraMode } ?: state.selectedCameraMode
                    } else state.selectedCameraMode
                    lastSyncedControlDefault = s.defaultControlMode
                    lastSyncedCameraDefault = s.defaultCameraMode
                    state.copy(
                        settings = s,
                        controlMode = nextControl,
                        selectedCameraMode = nextCam
                    )
                }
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
                    val firstHip = res.data.firstOrNull()
                    val firstRace = firstHip?.races?.firstOrNull()
                    _uiState.update {
                        it.copy(
                            isLoadingProgram = false,
                            hippodromes = res.data,
                            programProvenance = res.provenance,
                            programErrorTr = null,
                            lobbyShowcaseSurface = firstRace?.surface ?: it.lobbyShowcaseSurface,
                            lobbyShowcaseCond = firstRace?.trackCondition ?: TrackCondition.IYI,
                            lobbyShowcaseLighting = if (firstHip?.isNightRace == true) LightingMode.NIGHT else LightingMode.DAY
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
        val firstHip = demoHips.firstOrNull()
        val firstRace = firstHip?.races?.firstOrNull()
        _uiState.update {
            it.copy(
                isLoadingProgram = false,
                hippodromes = demoHips,
                programProvenance = demoHips.first().provenance,
                programErrorTr = null,
                lobbyShowcaseSurface = firstRace?.surface ?: it.lobbyShowcaseSurface,
                lobbyShowcaseCond = firstRace?.trackCondition ?: TrackCondition.IYI,
                lobbyShowcaseLighting = if (firstHip?.isNightRace == true) LightingMode.NIGHT else LightingMode.DAY
            )
        }
    }

    fun selectHippodrome(hip: Hippodrome) {
        soundEngine.playUiClick()
        _uiState.update { it.copy(selectedHippodrome = hip, isLoadingRaces = true, racesErrorTr = null) }
        viewModelScope.launch {
            when (val res = tjkRepo.loadHippodromeRaces(hip)) {
                is TjkFetchResult.Success -> {
                    val featuredRace = res.data.races.firstOrNull()
                    _uiState.update {
                        it.copy(
                            selectedHippodrome = res.data,
                            isLoadingRaces = false,
                            racesErrorTr = null,
                            lobbyShowcaseSurface = featuredRace?.surface ?: it.lobbyShowcaseSurface,
                            lobbyShowcaseCond = featuredRace?.trackCondition ?: it.lobbyShowcaseCond,
                            lobbyShowcaseLighting = if (res.data.isNightRace) LightingMode.NIGHT else LightingMode.DAY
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
                officialRaceResult = null,
                aiGateAudioState = AiAudioUiState.Idle
            )
        }
        prepareStartGateAiAudio()
    }

    fun rerollMountCandidates() {
        soundEngine.playUiClick()
        val current = _uiState.value.mountSelection ?: return
        val next = CareerEngine.rerollCandidates(current, System.currentTimeMillis())
        _uiState.update { it.copy(mountSelection = next) }
        prepareStartGateAiAudio()
    }

    fun pickRandomMount() {
        soundEngine.playUiClick()
        val current = _uiState.value.mountSelection ?: return
        val next = CareerEngine.pickRandomMount(current, System.currentTimeMillis())
        _uiState.update { it.copy(mountSelection = next) }
        prepareStartGateAiAudio()
    }

    fun selectMount(mount: MountEligibility) {
        if (!mount.isUnlocked) return
        soundEngine.playUiClick()
        _uiState.update {
            it.copy(mountSelection = it.mountSelection?.copy(selectedMount = mount, usedRandomMount = false))
        }
        prepareStartGateAiAudio()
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

    fun prepareStartGateAiAudio() {
        val hipName = _uiState.value.selectedHippodrome?.name ?: "Hipodrom"
        val race = _uiState.value.selectedRace ?: return
        val mount = _uiState.value.mountSelection?.selectedMount?.runner ?: return
        val key = "${race.raceNo}_${mount.compoundId}"

        aiAudioService.getCachedStartGateAudio(race.raceNo, mount.compoundId)?.let { cached ->
            preparedGateKey = key
            _uiState.update { it.copy(aiGateAudioState = AiAudioUiState.Ready(cached)) }
            return
        }

        // Keep an active or already-completed request for this exact race & mount intact
        val currentUiState = _uiState.value.aiGateAudioState
        if (preparedGateKey == key && (gateAudioJob?.isActive == true || currentUiState is AiAudioUiState.Ready)) {
            return
        }

        preparedGateKey = key
        gateAudioJob?.cancel()
        gateAudioJob = viewModelScope.launch {
            _uiState.update { it.copy(aiGateAudioState = AiAudioUiState.Loading) }
            try {
                val audio = aiAudioService.generateStartGateAudio(
                    hippodromeName = hipName,
                    race = race,
                    playerMount = mount
                )
                _uiState.update { it.copy(aiGateAudioState = AiAudioUiState.Ready(audio)) }
                // If the race just broke out of the gate while Gemini was finishing synthesis, deliver it live
                val withinOpeningWindow = System.currentTimeMillis() - raceStartedWallMs <= 6_500L
                if (simEngine != null && !_uiState.value.isRacePaused && !gateAiDelivered && withinOpeningWindow) {
                    gateAiDelivered = true
                    soundEngine.playAiAudioClip(audio, showSubtitle = true, interruptTts = true)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        aiGateAudioState = AiAudioUiState.Error(
                            e.localizedMessage ?: "AI start anonsu oluşturulamadı."
                        )
                    )
                }
            }
        }
    }

    fun cancelStartGate() {
        gateAudioJob?.cancel()
        gateAudioJob = null
        preparedGateKey = null
        soundEngine.stopSpeech()
        soundEngine.stopRaceAudioLoops()
        _uiState.update { it.copy(aiGateAudioState = AiAudioUiState.Idle) }
    }

    fun playAiVerdictClip(audio: AiGeneratedAudio) {
        soundEngine.playAiAudioClip(audio, showSubtitle = true)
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
        simJob?.cancel()
        simJob = null
        replayScrubJob?.cancel()
        replayScrubJob = null
        midRaceAudioJob?.cancel()
        midRaceAudioJob = null
        stretchAudioJob?.cancel()
        stretchAudioJob = null
        wireAudioJob?.cancel()
        wireAudioJob = null
        verdictAudioJob?.cancel()
        midRaceAiRequested = false
        midRaceAiPlayed = false
        stretchAiRequested = false
        stretchAiAudio = null
        stretchAiPlayed = false
        stretchWaitingSinceMs = 0L
        wireAiRequested = false
        wireAiAudio = null
        wireAiPlayed = false
        wireWaitingSinceMs = 0L
        if (!replayMode) {
            recordingFrames.clear()
            lastRecordedSnapshotTemplate = null
            _uiState.update {
                it.copy(
                    aiVerdictAudioState = AiAudioUiState.Idle,
                    replayRecordedFrames = emptyList(),
                    replayTimelineIndex = 0,
                    replayScrubPaused = false,
                    replayPlaybackSpeed = 1f
                )
            }
        } else if (_uiState.value.replayRecordedFrames.isNotEmpty() && lastRecordedSnapshotTemplate != null) {
            startReplayWithScrubber(startAtPhotoFinish = finalStretchOnly)
            return
        }

        val track = OvalTrack.fromProfile(_uiState.value.selectedHippodrome?.profile)
        val engine = RaceSimulationEngine(
            race = race,
            playerRunnerId = mount.compoundId,
            seed = seed,
            initialMode = _uiState.value.controlMode,
            track = track,
            tuning = _uiState.value.tuningConfig,
            simplifiedDifficulty = _uiState.value.settings.simplifiedControls,
            difficultyPreset = _uiState.value.settings.difficultyPreset,
            startReactionScore = startReactionScore,
            playerStablePerks = _uiState.value.careerProfile.toStablePerks()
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

        val readyGateAudio = (_uiState.value.aiGateAudioState as? AiAudioUiState.Ready)?.audio
            ?: aiAudioService.getCachedStartGateAudio(race.raceNo, mount.compoundId)
        raceStartedWallMs = System.currentTimeMillis()
        gateAiDelivered = (readyGateAudio != null)
        soundEngine.playRaceStartSequence(
            aiGateAudio = readyGateAudio,
            surface = race.surface,
            condition = race.trackCondition
        )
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
            var photoFreezeDone = false
            var photoFreezeActive = false
            var photoFreezeElapsed = 0f

            while (isActive) {
                val nowNs = System.nanoTime()
                val rawFrameSec = ((nowNs - lastNs) / 1_000_000_000f).coerceIn(0f, SimConfig.MAX_FRAME_SEC)
                lastNs = nowNs

                if (!_uiState.value.isRacePaused) {
                    val engine = simEngine ?: break
                    val preSnap = _uiState.value.liveSnapshot
                    if (photoFreezeActive) {
                        photoFreezeElapsed += rawFrameSec
                        if (photoFreezeElapsed >= 0.68f) {
                            photoFreezeActive = false
                            photoFreezeDone = true
                            accum = 0f
                            preSnap?.let { s ->
                                _uiState.update { it.copy(liveSnapshot = s.copy(isPhotoFreezeFrame = false)) }
                            }
                        } else {
                            delay(16L)
                            continue
                        }
                    }

                    val targetScale = when {
                        preSnap?.isFinal30mPhotoZone == true -> 0.42f
                        preSnap?.isSlowMoPhotoFinish == true -> 0.50f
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
                        if (!photoFreezeDone && s.horses.firstOrNull()?.finishTimeSeconds != null) {
                            break
                        }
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
                        val cond = latestSnap.trackCondition
                        val progress = (latestSnap.playerHorse.distanceMeters / latestSnap.raceDistanceMeters.coerceAtLeast(1)).coerceIn(0f, 1f)
                        val leadProgress = ((latestSnap.horses.firstOrNull()?.distanceMeters ?: latestSnap.playerHorse.distanceMeters) /
                            latestSnap.raceDistanceMeters.coerceAtLeast(1)).coerceIn(0f, 1f)

                        // Record 20Hz replay poses (every 6 ticks of 120Hz) for instant slow-motion scrubbing
                        if (!_uiState.value.isReplayMode && (latestSnap.tick % 6 == 0 || latestSnap.isFinished)) {
                            recordingFrames.add(captureReplayFrame(latestSnap))
                            lastRecordedSnapshotTemplate = latestSnap
                        }

                        // Pre-generate real Gemini AI live mid-race, stretch & finish wire broadcast calls cleanly
                        if (!_uiState.value.isReplayMode && race != null) {
                            if (!midRaceAiRequested && leadProgress >= 0.30f && leadProgress < 0.62f && !latestSnap.isPostFinishCooldown) {
                                midRaceAiRequested = true
                                val snapForMid = latestSnap
                                midRaceAudioJob = viewModelScope.launch {
                                    runCatching {
                                        aiAudioService.generateMidRaceCallAudio(race, snapForMid)
                                    }.onSuccess { audio ->
                                        val nowLead = ((_uiState.value.liveSnapshot?.horses?.firstOrNull()?.distanceMeters ?: 0f) /
                                            (snapForMid.raceDistanceMeters.coerceAtLeast(1))).coerceIn(0f, 1f)
                                        if (!midRaceAiPlayed && !stretchAiPlayed && !wireAiPlayed &&
                                            nowLead < 0.72f && simEngine != null && !_uiState.value.isRacePaused &&
                                            !soundEngine.isAiVoiceActive()
                                        ) {
                                            midRaceAiPlayed = true
                                            soundEngine.playAiAudioClip(audio, showSubtitle = true, interruptTts = true)
                                        }
                                    }
                                }
                            }
                            if (!stretchAiRequested && leadProgress >= 0.54f && !latestSnap.isPostFinishCooldown) {
                                stretchAiRequested = true
                                val snapForStretch = latestSnap
                                stretchAudioJob = viewModelScope.launch {
                                    runCatching {
                                        aiAudioService.generateStretchCallAudio(race, snapForStretch)
                                    }.onSuccess { audio ->
                                        stretchAiAudio = audio
                                        val waited = System.currentTimeMillis() - stretchWaitingSinceMs
                                        if (stretchWaitingSinceMs > 0L && waited <= 4500L && !stretchAiPlayed &&
                                            simEngine != null && !_uiState.value.isRacePaused && !wireAiPlayed
                                        ) {
                                            stretchAiPlayed = true
                                            soundEngine.playAiAudioClip(audio, showSubtitle = true, interruptTts = true)
                                        }
                                    }
                                }
                            }
                            if (!wireAiRequested && leadProgress >= 0.91f) {
                                wireAiRequested = true
                                val snapForWire = latestSnap
                                wireAudioJob = viewModelScope.launch {
                                    runCatching {
                                        aiAudioService.generateFinishWireAudio(race, snapForWire)
                                    }.onSuccess { audio ->
                                        wireAiAudio = audio
                                        val waited = System.currentTimeMillis() - wireWaitingSinceMs
                                        if (wireWaitingSinceMs > 0L && waited <= 4000L && !wireAiPlayed &&
                                            simEngine != null && !_uiState.value.isRacePaused
                                        ) {
                                            wireAiPlayed = true
                                            soundEngine.playAiAudioClip(audio, showSubtitle = true, interruptTts = true)
                                        }
                                    }
                                }
                            }
                        }

                        soundEngine.updateCrowdFinishSurge(progress)
                        soundEngine.updateRaceAudioLoops(
                            playerSpeedMps = latestSnap.playerHorse.speedMps,
                            progressRatio = progress,
                            isPaused = false,
                            isCooldown = latestSnap.isPostFinishCooldown
                        )
                        val leaderFinishedNow = latestSnap.horses.firstOrNull()?.finishTimeSeconds != null
                        if (!photoShutterFired && leaderFinishedNow) {
                            photoShutterFired = true
                            soundEngine.playPhotoFinishShutter()
                        }
                        if (!photoFreezeDone && leaderFinishedNow) {
                            photoFreezeActive = true
                            photoFreezeElapsed = 0f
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
                                    if (_uiState.value.isReplayMode) {
                                        soundEngine.playWhipChain(isPerfect = true)
                                        soundEngine.vibrateMs(25L)
                                    }
                                    whipTick = latestSnap.tick
                                    if (evt.messageTr.isNotBlank()) {
                                        if (soundEngine.isAiVoiceActive()) {
                                            soundEngine.showSubtitleOnly(evt.messageTr, evt.priority)
                                        } else {
                                            soundEngine.announce(evt.messageTr, evt.priority, 0.86f)
                                        }
                                    }
                                }
                                RaceEventType.WHIP_IYI, RaceEventType.WHIP_ZAYIF -> {
                                    if (evt.id.startsWith("WHIP_SPAM_")) {
                                        soundEngine.playHapticWhipSpamPenalty()
                                    } else if (_uiState.value.isReplayMode) {
                                        soundEngine.playWhipChain(isPerfect = false)
                                        soundEngine.vibrateMs(15L)
                                    }
                                    whipTick = latestSnap.tick
                                    if (evt.messageTr.isNotBlank()) {
                                        if (soundEngine.isAiVoiceActive()) {
                                            soundEngine.showSubtitleOnly(evt.messageTr, evt.priority)
                                        } else {
                                            soundEngine.announce(evt.messageTr, evt.priority, 0.65f)
                                        }
                                    }
                                }
                                RaceEventType.FLOW_ACTIVATED -> {
                                    soundEngine.vibrateMs(12L)
                                    if (soundEngine.isAiVoiceActive()) {
                                        soundEngine.showSubtitleOnly(evt.messageTr, evt.priority)
                                    } else {
                                        soundEngine.announce(evt.messageTr, evt.priority, 0.55f)
                                    }
                                }
                                RaceEventType.FINAL_400 -> {
                                    val aiStretch = stretchAiAudio
                                    if (aiStretch != null && !stretchAiPlayed) {
                                        stretchAiPlayed = true
                                        soundEngine.playAiAudioClip(aiStretch, showSubtitle = true, interruptTts = true)
                                    } else if (stretchAudioJob?.isActive == true) {
                                        stretchWaitingSinceMs = System.currentTimeMillis()
                                        soundEngine.showSubtitleOnly(evt.messageTr, evt.priority)
                                    } else if (evt.messageTr.isNotBlank()) {
                                        soundEngine.announce(evt.messageTr, evt.priority, 0.90f, interruptLowerPriority = true)
                                    }
                                }
                                RaceEventType.FINISH -> {
                                    soundEngine.vibrateMs(60L)
                                    val aiWire = wireAiAudio
                                    if (aiWire != null && !wireAiPlayed) {
                                        wireAiPlayed = true
                                        soundEngine.playAiAudioClip(aiWire, showSubtitle = true, interruptTts = true)
                                    } else if (wireAudioJob?.isActive == true) {
                                        wireWaitingSinceMs = System.currentTimeMillis()
                                        soundEngine.showSubtitleOnly(evt.messageTr, evt.priority)
                                    } else if (evt.messageTr.isNotBlank()) {
                                        soundEngine.announce(evt.messageTr, evt.priority, 0.95f, interruptLowerPriority = true)
                                    }
                                }
                                else -> {
                                    if (evt.messageTr.isNotBlank()) {
                                        val isGateCallCoveredByAi = evt.id == "START_GATE" &&
                                            (gateAiDelivered || gateAudioJob?.isActive == true)
                                        val isVerdictCoveredByAi = evt.id == "POST_RACE_VERDICT" &&
                                            (wireAiPlayed || wireAudioJob?.isActive == true || soundEngine.isAiVoiceActive())
                                        if (isGateCallCoveredByAi || isVerdictCoveredByAi || soundEngine.isAiVoiceActive()) {
                                            soundEngine.showSubtitleOnly(evt.messageTr, evt.priority)
                                        } else {
                                            val exc = when {
                                                evt.id == "POST_RACE_VERDICT" -> 0.60f
                                                evt.priority >= 8 -> 0.90f
                                                else -> 0.50f
                                            }
                                            val shouldInterrupt = evt.type == RaceEventType.FINAL_100 ||
                                                evt.type == RaceEventType.PHOTO_FINISH_ALERT
                                            soundEngine.announce(evt.messageTr, evt.priority, exc, interruptLowerPriority = shouldInterrupt)
                                        }
                                    }
                                }
                            }
                        }

                        val emittedSnap = if (photoFreezeActive) {
                            latestSnap.copy(isPhotoFreezeFrame = true)
                        } else {
                            latestSnap
                        }

                        _uiState.update {
                            it.copy(
                                liveSnapshot = emittedSnap,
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
                wasManualMode = state.controlMode != JockeyControlMode.AI_OTOMATIK,
                playerFinishTimeSeconds = snap.playerHorse.finishTimeSeconds
            )
            viewModelScope.launch { careerRepo.saveProfile(updatedProfile) }
            if (snap.playerHorse.rank <= 3) soundEngine.playVictoryJingle()

            val frozenFrames = recordingFrames.toList()
            _uiState.update {
                it.copy(
                    careerProfile = updatedProfile,
                    lastRewardBreakdown = breakdown,
                    postRaceDiagnosisTr = RaceSimulationEngine.buildPostRaceAnalysis(snap),
                    lastReplaySeed = lastSeed,
                    lastReplayFrames = snap.replayFrames,
                    replayRecordedFrames = frozenFrames
                )
            }

            fetchOfficialResult(hip, race)
            verdictAudioJob?.cancel()
            verdictAudioJob = viewModelScope.launch {
                _uiState.update { it.copy(aiVerdictAudioState = AiAudioUiState.Loading) }
                try {
                    val audio = aiAudioService.generatePostRaceVerdictAudio(race, snap)
                    _uiState.update { it.copy(aiVerdictAudioState = AiAudioUiState.Ready(audio)) }
                    if (!soundEngine.isAiVoiceActive() && simEngine != null) {
                        soundEngine.playAiAudioClip(audio, showSubtitle = true, interruptTts = true)
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    _uiState.update {
                        it.copy(
                            aiVerdictAudioState = AiAudioUiState.Error(
                                e.localizedMessage ?: "AI yarış sonu yorumu oluşturulamadı."
                            )
                        )
                    }
                }
            }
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

    fun setReinsHeld(held: Boolean) {
        simEngine?.setReinsHeld(held)
    }

    fun setSteerHold(dir: Int) {
        simEngine?.setSteerHold(dir)
    }

    fun setSteerInput(steer: Float) {
        simEngine?.setSteerInput(steer)
    }

    fun setRideThrottle(throttle: Float, reinsHeld: Boolean) {
        simEngine?.setRideThrottle(throttle, reinsHeld)
    }

    fun resetRaceInputs() {
        simEngine?.resetManualInputs()
    }

    fun onTempoThresholdHaptic() {
        soundEngine.playHapticTempoThreshold()
    }

    fun tapReinsRhythm() {
        val engine = simEngine ?: return
        if (engine.isRhythmReadyToLock()) {
            activateRhythmPace()
            return
        }
        val count = engine.tapReinsRhythm()
        soundEngine.playRhythmTick(count)
        soundEngine.vibrateMs(if (count >= 5) 22L else 10L)
    }

    fun activateRhythmPace() {
        val prevPips = _uiState.value.liveSnapshot?.reinsRhythmCount ?: 5
        val activated = simEngine?.activateRhythmPace() ?: false
        if (activated) {
            if (prevPips >= 5) {
                soundEngine.playRhythmLockChime()
                soundEngine.vibrateMs(28L)
                soundEngine.announce(
                    "Tam güç ritim kilitlendi! Safkan ideal tempoda ivmelendi!",
                    priority = 6,
                    excitement = 0.78f
                )
            } else {
                soundEngine.playRhythmTick(prevPips.coerceIn(1, 5))
                soundEngine.vibrateMs(16L)
            }
        }
    }

    fun triggerRhythmTap() {
        val prevPips = _uiState.value.liveSnapshot?.reinsRhythmCount ?: 0
        val quality = simEngine?.triggerRhythmTap() ?: return
        when (quality) {
            "locked" -> {
                soundEngine.playRhythmLockChime()
                soundEngine.vibrateMs(28L)
                soundEngine.announce(
                    "Ritim kilitlendi! Safkan tam istediğin ideal tempoya oturdu!",
                    priority = 6,
                    excitement = 0.78f
                )
            }
            "partial" -> {
                if (prevPips >= 3) {
                    soundEngine.playRhythmLockChime()
                    soundEngine.vibrateMs(20L)
                } else {
                    soundEngine.playRhythmTick(prevPips.coerceIn(1, 5))
                    soundEngine.vibrateMs(14L)
                }
            }
            "perfect" -> {
                soundEngine.playRhythmLockChime()
                soundEngine.vibrateMs(22L)
            }
            "good" -> {
                soundEngine.playRhythmTick(4)
                soundEngine.vibrateMs(14L)
            }
            "short" -> {
                soundEngine.playRhythmTick(2)
                soundEngine.vibrateMs(10L)
            }
            else -> {
                soundEngine.playRhythmTick(1)
                soundEngine.vibrateMs(8L)
            }
        }
    }

    fun triggerLobbyHop() {
        soundEngine.playLobbyHopChime()
        soundEngine.vibrateMs(14L)
        _uiState.update { it.copy(lobbyShowcaseHopTick = it.lobbyShowcaseHopTick + 1) }
    }

    fun setThrottleLevel(level: Float) {
        simEngine?.setThrottleLevel(level)
    }

    fun shiftLane(delta: Int) {
        simEngine?.requestLaneShift(delta)
        soundEngine.vibrateMs(8L)
    }

    fun shiftLaneAnalog(deltaMeters: Float) {
        simEngine?.requestLaneAnalog(deltaMeters)
    }

    fun triggerWhip(quality: Float = 1.0f) {
        val fb = simEngine?.triggerWhip(quality) ?: return
        val tickNow = _uiState.value.liveSnapshot?.tick ?: 0
        when (fb) {
            WhipFeedback.MUKEMMEL -> {
                soundEngine.playWhipChain(isPerfect = true)
                soundEngine.playHapticPerfectWhip()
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
            simEngine?.resetManualInputs()
            soundEngine.updateRaceAudioLoops(0f, 0f, isPaused = true, isCooldown = false)
        }
        _uiState.update { it.copy(isRacePaused = paused) }
    }

    fun stopRace() {
        simJob?.cancel()
        simJob = null
        replayScrubJob?.cancel()
        replayScrubJob = null
        gateAudioJob?.cancel()
        gateAudioJob = null
        midRaceAudioJob?.cancel()
        midRaceAudioJob = null
        stretchAudioJob?.cancel()
        stretchAudioJob = null
        wireAudioJob?.cancel()
        wireAudioJob = null
        verdictAudioJob?.cancel()
        verdictAudioJob = null
        preparedGateKey = null
        simEngine?.resetManualInputs()
        simEngine = null
        soundEngine.stopSpeech()
        soundEngine.stopRaceAudioLoops()
        _uiState.update {
            it.copy(
                liveSnapshot = null,
                isRacePaused = false,
                isReplayMode = false,
                isFinalStretchReplay = false,
                replayScrubPaused = false,
                showTuneOverlay = false,
                autoTvDirectorEnabled = false,
                aiGateAudioState = AiAudioUiState.Idle,
                aiVerdictAudioState = AiAudioUiState.Idle
            )
        }
    }

    private fun captureReplayFrame(snap: SimulationSnapshot): ReplayFrame {
        return ReplayFrame(
            tick = snap.tick,
            elapsedSeconds = snap.elapsedSeconds,
            isFinal30mPhotoZone = snap.isFinal30mPhotoZone,
            isSlowMoPhotoFinish = snap.isSlowMoPhotoFinish,
            poses = snap.horses.map { h ->
                ReplayHorsePose(
                    compoundId = h.runner.compoundId,
                    rank = h.rank,
                    distanceMeters = h.distanceMeters,
                    trackS = h.trackS,
                    lateralN = h.lateralN,
                    worldX = h.worldX,
                    worldZ = h.worldZ,
                    yawRad = h.yawRad,
                    leanRad = h.leanRad,
                    headYawRad = h.headYawRad,
                    speedMps = h.speedMps,
                    stamina = h.stamina,
                    stridePhase = h.stridePhase,
                    strideFreqHz = h.strideFreqHz,
                    animState = h.animState,
                    whipTimer = h.whipTimer,
                    draftBonus = h.draftBonus,
                    isBoxedIn = h.isBoxedIn,
                    finishTimeSeconds = h.finishTimeSeconds
                )
            }
        )
    }

    private fun buildSnapshotFromReplayFrame(frame: ReplayFrame): SimulationSnapshot? {
        val tmpl = lastRecordedSnapshotTemplate ?: return null
        val poseById = frame.poses.associateBy { it.compoundId }
        val rebuiltHorses = tmpl.horses.map { h ->
            val p = poseById[h.runner.compoundId] ?: return@map h
            h.copy(
                rank = p.rank,
                distanceMeters = p.distanceMeters,
                trackS = p.trackS,
                lateralN = p.lateralN,
                worldX = p.worldX,
                worldZ = p.worldZ,
                yawRad = p.yawRad,
                leanRad = p.leanRad,
                headYawRad = p.headYawRad,
                speedMps = p.speedMps,
                stamina = p.stamina,
                stridePhase = p.stridePhase,
                strideFreqHz = p.strideFreqHz,
                animState = p.animState,
                whipTimer = p.whipTimer,
                draftBonus = p.draftBonus,
                isBoxedIn = p.isBoxedIn,
                finishTimeSeconds = p.finishTimeSeconds
            )
        }.sortedBy { it.rank }
        val rebuiltPlayer = rebuiltHorses.firstOrNull { it.isPlayer } ?: tmpl.playerHorse
        return tmpl.copy(
            tick = frame.tick,
            elapsedSeconds = frame.elapsedSeconds,
            horses = rebuiltHorses,
            playerHorse = rebuiltPlayer,
            isFinal30mPhotoZone = frame.isFinal30mPhotoZone,
            isSlowMoPhotoFinish = frame.isSlowMoPhotoFinish,
            isPhotoFreezeFrame = false,
            isPostFinishCooldown = false,
            isFinished = false
        )
    }

    fun startReplayWithScrubber(startAtPhotoFinish: Boolean = false) {
        val frames = _uiState.value.replayRecordedFrames
        if (frames.isEmpty() || lastRecordedSnapshotTemplate == null) return
        simJob?.cancel()
        simJob = null
        replayScrubJob?.cancel()
        simEngine = null
        soundEngine.stopSpeech()
        soundEngine.stopRaceAudioLoops()

        val startIdx = if (startAtPhotoFinish) {
            val photoIdx = frames.indexOfFirst { it.isFinal30mPhotoZone || it.isSlowMoPhotoFinish }
            if (photoIdx >= 0) photoIdx else (frames.size - 1 - 65).coerceAtLeast(0)
        } else {
            0
        }
        val initialSpeed = if (startAtPhotoFinish) 0.5f else 1f
        val snap = buildSnapshotFromReplayFrame(frames[startIdx]) ?: return

        _uiState.update {
            it.copy(
                isRacePaused = false,
                isReplayMode = true,
                isFinalStretchReplay = startAtPhotoFinish,
                replayTimelineIndex = startIdx,
                replayScrubPaused = false,
                replayPlaybackSpeed = initialSpeed,
                liveSnapshot = snap
            )
        }

        replayScrubJob = viewModelScope.launch {
            var floatIdx = startIdx.toFloat()
            var lastNs = System.nanoTime()
            while (isActive) {
                val nowNs = System.nanoTime()
                val dt = ((nowNs - lastNs) / 1_000_000_000f).coerceIn(0f, 0.08f)
                lastNs = nowNs
                val st = _uiState.value
                if (!st.isReplayMode || st.replayRecordedFrames.isEmpty()) break
                if (!st.replayScrubPaused && !st.isRacePaused) {
                    // Frames recorded at 20Hz -> advance floatIdx at 20 * speed frames/sec
                    floatIdx = (floatIdx + dt * 20f * st.replayPlaybackSpeed).coerceIn(0f, st.replayRecordedFrames.lastIndex.toFloat())
                    val targetIdx = floatIdx.toInt()
                    if (targetIdx != st.replayTimelineIndex) {
                        val nextSnap = buildSnapshotFromReplayFrame(st.replayRecordedFrames[targetIdx])
                        if (nextSnap != null) {
                            _uiState.update {
                                it.copy(
                                    replayTimelineIndex = targetIdx,
                                    liveSnapshot = nextSnap
                                )
                            }
                        }
                    }
                    if (targetIdx >= st.replayRecordedFrames.lastIndex) {
                        _uiState.update { it.copy(replayScrubPaused = true) }
                    }
                } else {
                    floatIdx = st.replayTimelineIndex.toFloat()
                }
                delay(16L)
            }
        }
    }

    fun toggleReplayScrubPause() {
        soundEngine.playUiClick()
        _uiState.update { state ->
            val atEnd = state.replayRecordedFrames.isNotEmpty() && state.replayTimelineIndex >= state.replayRecordedFrames.lastIndex
            if (atEnd && state.replayScrubPaused) {
                val snap = buildSnapshotFromReplayFrame(state.replayRecordedFrames.first())
                state.copy(replayTimelineIndex = 0, replayScrubPaused = false, liveSnapshot = snap ?: state.liveSnapshot)
            } else {
                state.copy(replayScrubPaused = !state.replayScrubPaused)
            }
        }
    }

    fun setReplayPlaybackSpeed(speed: Float) {
        soundEngine.playUiClick()
        val clamped = speed.coerceIn(0.25f, 2f)
        _uiState.update { it.copy(replayPlaybackSpeed = clamped, replayScrubPaused = false) }
    }

    fun seekReplayFraction(fraction: Float) {
        val frames = _uiState.value.replayRecordedFrames
        if (frames.isEmpty()) return
        val idx = (fraction.coerceIn(0f, 1f) * frames.lastIndex).toInt().coerceIn(0, frames.lastIndex)
        val snap = buildSnapshotFromReplayFrame(frames[idx]) ?: return
        _uiState.update {
            it.copy(
                replayTimelineIndex = idx,
                liveSnapshot = snap
            )
        }
    }

    fun jumpReplayToPhotoFinish() {
        val frames = _uiState.value.replayRecordedFrames
        if (frames.isEmpty()) return
        soundEngine.playUiClick()
        val photoIdx = frames.indexOfFirst { it.isFinal30mPhotoZone || it.isSlowMoPhotoFinish }
        val targetIdx = if (photoIdx >= 0) photoIdx else (frames.size - 1 - 65).coerceAtLeast(0)
        val snap = buildSnapshotFromReplayFrame(frames[targetIdx]) ?: return
        _uiState.update {
            it.copy(
                replayTimelineIndex = targetIdx,
                replayPlaybackSpeed = 0.5f,
                replayScrubPaused = false,
                selectedCameraMode = ArenaCameraMode.PHOTO_FINISH,
                liveSnapshot = snap
            )
        }
    }

    fun finishReplayAndRestoreResults() {
        replayScrubJob?.cancel()
        replayScrubJob = null
        soundEngine.stopRaceAudioLoops()
        val finalSnap = lastRecordedSnapshotTemplate ?: _uiState.value.liveSnapshot
        _uiState.update {
            it.copy(
                isReplayMode = false,
                isFinalStretchReplay = false,
                replayScrubPaused = false,
                liveSnapshot = finalSnap
            )
        }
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
            ArenaCameraMode.CHASE_WIDE,
            ArenaCameraMode.TV_BROADCAST,
            ArenaCameraMode.JOCKEY_FPV,
            ArenaCameraMode.HELICAM,
            ArenaCameraMode.ORBIT_360
        )
        _uiState.update { state ->
            val idx = order.indexOf(state.selectedCameraMode)
            val next = order[(idx + 1) % order.size]
            state.copy(selectedCameraMode = next, autoTvDirectorEnabled = false)
        }
    }

    fun setCameraMode(mode: ArenaCameraMode) {
        soundEngine.playUiClick()
        _uiState.update { it.copy(selectedCameraMode = mode, autoTvDirectorEnabled = false) }
    }

    fun toggleAutoTvDirector() {
        soundEngine.playUiClick()
        _uiState.update { state ->
            val enable = !state.autoTvDirectorEnabled
            val nextCam = if (enable && state.selectedCameraMode == ArenaCameraMode.ORBIT_360) {
                ArenaCameraMode.TV_BROADCAST
            } else {
                state.selectedCameraMode
            }
            state.copy(autoTvDirectorEnabled = enable, selectedCameraMode = nextCam)
        }
    }

    fun adjustOrbit360(deltaYawRad: Float, deltaPitchRad: Float) {
        _uiState.update { state ->
            val nextPitch = (state.orbitPitchRad + deltaPitchRad).coerceIn(0.08f, 1.18f)
            val twoPi = (Math.PI * 2.0).toFloat()
            val rawYaw = (state.orbitYawRad + deltaYawRad) % twoPi
            val nextYaw = if (rawYaw < 0f) rawYaw + twoPi else rawYaw
            state.copy(
                orbitYawRad = nextYaw,
                orbitPitchRad = nextPitch,
                orbitAutoRotate = false
            )
        }
    }

    fun adjustOrbitZoom(deltaMeters: Float) {
        _uiState.update { state ->
            state.copy(orbitDistanceM = (state.orbitDistanceM + deltaMeters).coerceIn(3.0f, 13.5f))
        }
    }

    fun setOrbitPreset(yawRad: Float, pitchRad: Float, distMeters: Float) {
        soundEngine.playUiClick()
        _uiState.update {
            it.copy(
                selectedCameraMode = ArenaCameraMode.ORBIT_360,
                autoTvDirectorEnabled = false,
                orbitYawRad = yawRad,
                orbitPitchRad = pitchRad.coerceIn(0.08f, 1.18f),
                orbitDistanceM = distMeters.coerceIn(3.0f, 13.5f),
                orbitAutoRotate = false
            )
        }
    }

    fun toggleOrbitAutoRotate() {
        soundEngine.playUiClick()
        _uiState.update {
            it.copy(
                selectedCameraMode = ArenaCameraMode.ORBIT_360,
                autoTvDirectorEnabled = false,
                orbitAutoRotate = !it.orbitAutoRotate
            )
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

    fun buyStableUpgrade(upgradeId: String) {
        val def = CareerCatalog.stableUpgrades.find { it.id == upgradeId } ?: return
        var purchased = false
        _uiState.update { state ->
            val p = state.careerProfile
            val curLvl = (p.stableUpgradeLevels[upgradeId] ?: 0).coerceIn(0, def.maxLevel)
            if (curLvl >= def.maxLevel) return@update state
            val cost = def.costForNextLevel(curLvl)
            if (p.pts < cost) return@update state
            purchased = true
            val nextLevels = p.stableUpgradeLevels.toMutableMap().apply { put(upgradeId, curLvl + 1) }
            val next = p.copy(pts = p.pts - cost, stableUpgradeLevels = nextLevels)
            viewModelScope.launch { careerRepo.saveProfile(next) }
            state.copy(careerProfile = next)
        }
        if (purchased) {
            soundEngine.playRewardCoin()
        } else {
            soundEngine.playUiClick()
        }
    }

    fun claimWeeklyCupGoal(goalId: String) {
        var claimedNow = false
        _uiState.update { state ->
            val p = state.careerProfile
            val cup = p.weeklyCup
            val goal = cup.goals.find { it.id == goalId } ?: return@update state
            if (goal.claimed || goal.progress < goal.target) return@update state
            claimedNow = true
            val updatedGoals = cup.goals.map { if (it.id == goalId) it.copy(claimed = true) else it }
            val next = p.copy(
                xp = p.xp + goal.xpReward,
                pts = p.pts + goal.ptsReward,
                weeklyCup = cup.copy(goals = updatedGoals)
            )
            viewModelScope.launch { careerRepo.saveProfile(next) }
            state.copy(careerProfile = next)
        }
        if (claimedNow) {
            soundEngine.playRewardCoin()
        }
    }

    fun updateSettings(transform: (GameSettings) -> GameSettings) {
        viewModelScope.launch { settingsRepo.updateSettings(transform) }
    }

    fun resetSettingsToDefaults() {
        soundEngine.playUiClick()
        viewModelScope.launch {
            settingsRepo.updateSettings { GameSettings() }
        }
        if (simEngine == null) {
            _uiState.update {
                it.copy(
                    controlMode = JockeyControlMode.MANUEL,
                    selectedCameraMode = ArenaCameraMode.CHASE
                )
            }
        }
    }

    fun onRouteChanged(isRaceRouteActive: Boolean) {
        currentRouteIsRaceActive = isRaceRouteActive
        soundEngine.updateMenuMusic(!isRaceRouteActive)
    }

    fun refreshMenuMusicOnResume() {
        soundEngine.updateMenuMusic(!currentRouteIsRaceActive)
    }

    fun dismissTutorial() {
        _uiState.update { it.copy(tutorialDismissed = true) }
    }

    fun resolveLightingMode(): LightingMode {
        when (_uiState.value.settings.lightingPreference) {
            LightingPreference.DAY -> return LightingMode.DAY
            LightingPreference.SUNSET -> return LightingMode.SUNSET
            LightingPreference.NIGHT -> return LightingMode.NIGHT
            LightingPreference.OTOMATIK -> Unit
        }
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
        replayScrubJob?.cancel()
        gateAudioJob?.cancel()
        midRaceAudioJob?.cancel()
        stretchAudioJob?.cancel()
        wireAudioJob?.cancel()
        verdictAudioJob?.cancel()
        soundEngine.release()
    }
}
