package com.example.audio

import android.content.Context
import android.content.res.AssetFileDescriptor
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.media.MediaPlayer
import android.media.PlaybackParams
import android.media.SoundPool
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice
import com.example.data.local.GameSettings
import com.example.domain.SurfaceType
import com.example.domain.TrackCondition
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

/**
 * Hybrid Broadcast-Grade HorseRaceAudioManager:
 * 1) Loads multi-layer 44.1kHz stereo WAV/MP3/OGG race SFX from `assets/audio/` into SoundPool + MediaPlayer loops:
 *    starting_gate_open, race_bell, bugle_call, gallop_loop, hoof_turf_1..4, hoof_dirt_1..4,
 *    horse_snort, horse_neigh, whip_crack, crowd_loop, crowd_cheer, camera_shutter, reward_coin, hoof_collision.
 * 2) Falls back per-sound to filtered PCM synthesis if any external file is missing.
 * 3) Provides dynamic broadcast ducking (automatically ducks crowd/gallop when the announcer speaks),
 *    surface-specific hoof audio, speed-coupled gallop tempo, and expressive Turkish play-by-play TTS.
 */
class SoundEngine(private val context: Context) : TextToSpeech.OnInitListener {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var settings = GameSettings()

    private var tts: TextToSpeech? = null
    private var ttsReady = false
    private var currentSpeakingId: String? = null
    private var currentSpeakingPriority: Int = 0
    private val speechLock = Any()
    private val speechQueue = ArrayDeque<QueuedSpeech>()

    private data class QueuedSpeech(
        val text: String,
        val priority: Int,
        val excitement: Float,
        val enqueuedAtMs: Long
    )

    @Volatile
    private var isAnnouncerSpeaking = false

    @Volatile
    private var isAiAudioPlaying = false

    @Volatile
    private var duckGain = 1.0f

    private val _subtitleText = MutableStateFlow<String?>(null)
    val subtitleText: StateFlow<String?> = _subtitleText.asStateFlow()

    private val _isAnnouncerBusy = MutableStateFlow(false)
    val isAnnouncerBusy: StateFlow<Boolean> = _isAnnouncerBusy.asStateFlow()

    private val _isAiVoicePlayingFlow = MutableStateFlow(false)
    val isAiVoicePlayingFlow: StateFlow<Boolean> = _isAiVoicePlayingFlow.asStateFlow()

    private val _ttsTurkishAvailable = MutableStateFlow(false)
    val ttsTurkishAvailable: StateFlow<Boolean> = _ttsTurkishAvailable.asStateFlow()

    private val _isMuted = MutableStateFlow(false)
    val isMuted: StateFlow<Boolean> = _isMuted.asStateFlow()

    private val _loadedAssetSummary = MutableStateFlow("0/14 ses kategorisi • PCM sentez")
    val loadedAssetSummary: StateFlow<String> = _loadedAssetSummary.asStateFlow()

    private var lastNeighMillis = 0L
    private var lastSnortMillis = 0L
    private var lastCrowdCheerMillis = 0L
    private var lastHoofPlayedMs = 0L
    private var lastPrimaryHoofPlayedMs = 0L
    private var lastAnnounceMillis = 0L
    private var activeVoiceCount = 0

    @Volatile
    private var isReleased = false

    private val soundPool: SoundPool by lazy {
        SoundPool.Builder()
            .setMaxStreams(20)
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_GAME)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
            )
            .build()
    }

    private val loadedSoundIds = ConcurrentHashMap<String, List<Int>>()

    private var gallopLoopPlayer: MediaPlayer? = null
    private var crowdLoopPlayer: MediaPlayer? = null
    private var menuMusicPlayer: MediaPlayer? = null
    private var menuMusicWanted = false

    private val multiFileKeys = setOf("hoof_hit", "hoof_turf", "hoof_dirt", "neigh")

    private val manifest = mapOf(
        "gate_open" to listOf("starting_gate_open", "gate_open"),
        "bell" to listOf("race_bell", "bell"),
        "bugle" to listOf("bugle_call", "call_to_post"),
        "gallop_loop" to listOf("gallop_loop", "horse_gallop", "race_gallop", "hoof_turf_loop", "hoof_sand_loop"),
        "hoof_turf" to listOf("hoof_turf_1", "hoof_turf_2", "hoof_turf_3", "hoof_turf_4"),
        "hoof_dirt" to listOf("hoof_dirt_1", "hoof_dirt_2", "hoof_dirt_3", "hoof_dirt_4"),
        "hoof_hit" to listOf("hoof_hit_1", "hoof_hit_2", "hoof_hit_3", "hoof_hit_4"),
        "snort" to listOf("horse_snort", "snort"),
        "neigh" to listOf("horse_neigh_1", "horse_neigh_2", "horse_neigh", "neigh"),
        "whip" to listOf("whip_crack", "whip"),
        "crowd_loop" to listOf("crowd_loop", "crowd"),
        "crowd_cheer" to listOf("crowd_cheer", "cheer"),
        "shutter" to listOf("camera_shutter", "photo_finish"),
        "coin" to listOf("reward_coin", "coin"),
        "bump" to listOf("hoof_collision", "thud"),
        "menu_music" to listOf("menu_music")
    )
    private val resolvedAssetPaths = ConcurrentHashMap<String, List<String>>()

    private val vibrator: Vibrator? by lazy {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            vm?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    }

    init {
        scope.launch(Dispatchers.IO) {
            scanAndPreloadAudioAssets()
        }
        scope.launch(Dispatchers.Main) {
            // Defer TTS binder setup past initial WindowManager SurfaceSyncGroup window
            delay(260L)
            if (!isReleased) {
                runCatching { tts = TextToSpeech(context.applicationContext, this@SoundEngine) }
            }
        }
    }

    private suspend fun scanAndPreloadAudioAssets() {
        if (isReleased) return
        val assetFiles = runCatching { context.assets.list("audio")?.toSet() }.getOrNull().orEmpty()
        var loadedCategories = 0
        for ((key, aliases) in manifest) {
            if (isReleased) return
            val pathsForKey = mutableListOf<String>()
            for (name in aliases) {
                for (ext in listOf("mp3", "ogg", "wav")) {
                    val fileName = "$name.$ext"
                    if (assetFiles.contains(fileName)) {
                        pathsForKey.add("audio/$fileName")
                        break
                    }
                }
                if (pathsForKey.isNotEmpty() && key !in multiFileKeys) break
            }
            if (pathsForKey.isNotEmpty()) {
                resolvedAssetPaths[key] = pathsForKey
                loadedCategories++
                if (key != "gallop_loop" && key != "crowd_loop" && key != "menu_music") {
                    val ids = pathsForKey.mapNotNull { path ->
                        runCatching {
                            val afd = context.assets.openFd(path)
                            val id = soundPool.load(afd, 1)
                            afd.close()
                            id
                        }.getOrNull()
                    }
                    if (ids.isNotEmpty()) loadedSoundIds[key] = ids
                }
            }
        }
        val loopSuffix = if (resolvedAssetPaths.containsKey("gallop_loop")) "44.1kHz Stereo HD" else "PCM sentez"
        _loadedAssetSummary.value = "$loadedCategories/${manifest.size} ses kategorisi yüklü ($loopSuffix)"
        withContext(Dispatchers.Main) {
            if (!isReleased && menuMusicWanted && menuMusicPlayer == null) {
                updateMenuMusic(true)
            }
        }
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            val trLocale = Locale("tr", "TR")
            val res = tts?.setLanguage(trLocale) ?: TextToSpeech.LANG_NOT_SUPPORTED
            ttsReady = res != TextToSpeech.LANG_MISSING_DATA && res != TextToSpeech.LANG_NOT_SUPPORTED
            if (ttsReady) {
                runCatching {
                    val bestVoice = tts?.voices
                        ?.filter { it.locale.language.equals("tr", ignoreCase = true) }
                        ?.maxWithOrNull(
                            compareBy<Voice> { scoreTurkishVoice(it) }
                                .thenBy { it.quality }
                        )
                    if (bestVoice != null) {
                        tts?.voice = bestVoice
                    }
                    tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                        override fun onStart(utteranceId: String?) {
                            synchronized(speechLock) {
                                isAnnouncerSpeaking = true
                                _isAnnouncerBusy.value = true
                            }
                        }

                        override fun onDone(utteranceId: String?) {
                            handleUtteranceComplete(utteranceId)
                        }

                        @Deprecated("Deprecated in Java")
                        override fun onError(utteranceId: String?) {
                            handleUtteranceComplete(utteranceId)
                        }
                    })
                }
            }
            _ttsTurkishAvailable.value = ttsReady
        }
    }

    private fun scoreTurkishVoice(v: Voice): Int {
        var score = v.quality
        val n = v.name.lowercase(Locale.US)
        if ("neural" in n || "wavenet" in n || "studio" in n || "natural" in n) score += 250
        if ("tmk" in n || "efg" in n || "tr-tr-x" in n) score += 120
        if (!v.isNetworkConnectionRequired) score += 80 // Prefer reliable local neural voice over laggy network round-trips
        if (v.features?.contains(TextToSpeech.Engine.KEY_FEATURE_NOT_INSTALLED) == true) score -= 500
        return score
    }

    fun updateSettings(newSettings: GameSettings) {
        settings = newSettings
        updateMenuMusic(menuMusicWanted)
    }

    fun toggleMute() {
        _isMuted.value = !_isMuted.value
        if (_isMuted.value) {
            stopSpeech()
            stopRaceAudioLoops()
            pauseMenuMusic()
        } else {
            updateMenuMusic(menuMusicWanted)
        }
    }

    fun updateMenuMusic(inMenu: Boolean) {
        menuMusicWanted = inMenu
        val vol = (effectiveMaster() * settings.menuMusicVolume * 0.62f).coerceIn(0f, 0.85f)
        if (!inMenu || !settings.menuMusicEnabled || _isMuted.value || vol <= 0.01f) {
            pauseMenuMusic()
            return
        }
        val path = resolvedAssetPaths["menu_music"]?.firstOrNull() ?: return
        if (menuMusicPlayer == null) {
            menuMusicPlayer = runCatching {
                val afd = context.assets.openFd(path)
                MediaPlayer().apply {
                    setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_GAME)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build()
                    )
                    setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
                    afd.close()
                    isLooping = true
                    prepare()
                    setVolume(vol, vol)
                    start()
                }
            }.getOrNull()
        } else {
            runCatching {
                menuMusicPlayer?.setVolume(vol, vol)
                if (menuMusicPlayer?.isPlaying == false) {
                    menuMusicPlayer?.start()
                }
            }
        }
    }

    fun pauseMenuMusic() {
        runCatching {
            menuMusicPlayer?.takeIf { it.isPlaying }?.pause()
        }
    }

    private fun stopMenuMusic() {
        runCatching {
            menuMusicPlayer?.stop()
            menuMusicPlayer?.release()
        }
        menuMusicPlayer = null
    }

    private fun effectiveMaster(): Float = if (_isMuted.value) 0f else settings.masterVolume

    fun vibrateMs(durationMs: Long) {
        if (!settings.hapticsEnabled) return
        val v = vibrator ?: return
        if (!v.hasVibrator()) return
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                v.vibrate(VibrationEffect.createOneShot(durationMs, VibrationEffect.DEFAULT_AMPLITUDE))
            } else {
                @Suppress("DEPRECATION")
                v.vibrate(durationMs)
            }
        }
    }

    fun playHapticTempoThreshold() {
        if (!settings.hapticsEnabled) return
        val v = vibrator ?: return
        if (!v.hasVibrator()) return
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                v.vibrate(VibrationEffect.createPredefined(VibrationEffect.EFFECT_TICK))
            } else {
                vibrateMs(9L)
            }
        }
    }

    fun playHapticPerfectWhip() {
        if (!settings.hapticsEnabled) return
        val v = vibrator ?: return
        if (!v.hasVibrator()) return
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                v.vibrate(VibrationEffect.createPredefined(VibrationEffect.EFFECT_HEAVY_CLICK))
            } else {
                vibrateMs(25L)
            }
        }
    }

    fun playHapticWhipSpamPenalty() {
        if (!settings.hapticsEnabled) return
        val v = vibrator ?: return
        if (!v.hasVibrator()) return
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val timings = longArrayOf(0L, 38L, 55L, 48L)
                val amps = intArrayOf(0, 210, 0, 235)
                v.vibrate(VibrationEffect.createWaveform(timings, amps, -1))
            } else {
                vibrateMs(65L)
            }
        }
    }

    fun playUiClick() {
        val vol = effectiveMaster() * settings.effectsVolume * 0.22f
        if (vol <= 0.01f) return
        playOrganicWoodClickPcm(baseHz = 590f, durationMs = 18, volume = vol)
    }

    fun playLobbyHopChime() {
        val vol = (effectiveMaster() * settings.effectsVolume * 0.42f).coerceIn(0f, 0.72f)
        if (vol <= 0.01f) return
        if (!playSoundPool("hoof_turf", vol * 0.55f, rate = 1.08f)) {
            playOrganicWoodClickPcm(baseHz = 700f, durationMs = 26, volume = vol * 0.8f)
        }
        if (Random.nextFloat() < 0.45f) {
            playSoundPool("snort", vol * 0.55f, rate = 1.08f)
        }
    }

    fun playRhythmTick(pip: Int) {
        val vol = (effectiveMaster() * settings.effectsVolume * 0.42f).coerceIn(0f, 0.72f)
        if (vol <= 0.01f) return
        val baseFreq = 440f + pip.coerceIn(1, 5) * 85f
        playOrganicWoodClickPcm(baseHz = baseFreq, durationMs = 30, volume = vol)
    }

    fun playRhythmLockChime() {
        val vol = (effectiveMaster() * settings.effectsVolume * 0.58f).coerceIn(0f, 0.85f)
        if (vol <= 0.01f) return
        playWarmBrassChordPcm(volume = vol)
    }

    /**
     * Traditional Hippodrome "Call to Post" brass bugle fanfare when horses enter the Starting Gate.
     */
    fun playCallToPost() {
        val vol = (effectiveMaster() * settings.effectsVolume * 0.62f).coerceIn(0f, 0.90f)
        if (vol <= 0.01f) return
        if (!playSoundPool("bugle", vol)) {
            scope.launch {
                val notes = listOf(392f to 150L, 523.25f to 150L, 659.25f to 150L, 783.99f to 360L)
                for ((f, d) in notes) {
                    playWarmBrassNotePcm(f, d.toInt(), vol * 0.62f)
                    delay(d + 18L)
                }
            }
        }
    }

    /**
     * Start Gate Opening: Pneumatic steel stall latches + double-clang bronze hippodrome bell
     * + staggered multi-horse breakaway hoof surge + crowd cheer + AI start voice.
     */
    fun playRaceStartSequence(
        aiGateAudio: AiGeneratedAudio? = null,
        surface: SurfaceType = SurfaceType.CIM,
        condition: TrackCondition = TrackCondition.IYI
    ) {
        val vol = (effectiveMaster() * settings.effectsVolume * 0.84f).coerceIn(0f, 0.96f)
        if (vol > 0.01f) {
            // 1) Heavy hydraulic gate latch release + mechanical bar snap
            playSoundPool("gate_open", vol * 0.88f, rate = 1.02f)
            playGateMechanicalLatchPcm(volume = vol * 0.82f)

            scope.launch {
                // 2) Authentic double-clapper bronze hippodrome bell (replaces alarm dual-tone)
                delay(48L)
                playBronzeHippodromeBellPcm(volume = vol * 0.90f)
                playSoundPool("bell", vol * 0.42f, rate = 0.96f)

                // 3) Pack explosive turf/dirt breakaway hooves + crowd surge
                delay(75L)
                playHoofHit(surface, condition, distanceToCam = 1.4f)
                playSoundPool("crowd_cheer", (effectiveMaster() * settings.crowdVolume * 0.56f).coerceIn(0f, 0.85f), rate = 1.0f)
                delay(65L)
                playHoofHit(surface, condition, distanceToCam = 2.1f)
                playSoundPool("snort", vol * 0.52f, rate = 1.04f)
                delay(65L)
                playHoofHit(surface, condition, distanceToCam = 2.8f)

                playHorseNeigh(vol * (if (aiGateAudio != null) 0.34f else 0.52f), pitchScale = 1.04f)
                if (aiGateAudio != null) {
                    delay(120L)
                    playAiAudioClip(aiGateAudio, showSubtitle = true, interruptTts = true)
                }
            }
        }
        startOrResumeLoopPlayers()
    }

    fun isAiVoiceActive(): Boolean = isAiAudioPlaying

    fun showSubtitleOnly(messageTr: String, priority: Int = 6) {
        if (messageTr.isBlank()) return
        showSubtitleTransient(messageTr.trim(), if (priority >= 8) 5200L else 3800L)
    }

    fun playAiAudioClip(
        audio: AiGeneratedAudio,
        showSubtitle: Boolean = true,
        interruptTts: Boolean = true
    ) {
        if (audio.audioBytes.isEmpty()) return
        if (showSubtitle && audio.scriptText.isNotBlank()) {
            showSubtitleTransient(audio.scriptText.trim(), 5600L)
        }
        if (_isMuted.value || !settings.announcerEnabled || effectiveMaster() <= 0.05f) return

        if (interruptTts) {
            synchronized(speechLock) {
                speechQueue.clear()
                currentSpeakingId = null
                currentSpeakingPriority = 0
            }
            runCatching { tts?.stop() }
        }

        scope.launch(Dispatchers.IO) {
            val mime = audio.mimeType.lowercase(Locale.US)
            synchronized(speechLock) {
                isAiAudioPlaying = true
                isAnnouncerSpeaking = true
                _isAiVoicePlayingFlow.value = true
                _isAnnouncerBusy.value = true
            }
            try {
                if ("pcm" in mime || "l16" in mime) {
                    val rateMatch = Regex("rate=(\\d+)").find(mime)
                    val sampleRate = rateMatch?.groupValues?.getOrNull(1)?.toIntOrNull()?.coerceIn(8000, 48000) ?: 24000
                    val sampleCount = audio.audioBytes.size / 2
                    if (sampleCount > 0) {
                        val samples = ShortArray(sampleCount)
                        val bb = java.nio.ByteBuffer.wrap(audio.audioBytes).order(java.nio.ByteOrder.LITTLE_ENDIAN)
                        bb.asShortBuffer().get(samples)
                        val gain = (effectiveMaster() * maxOf(0.88f, settings.effectsVolume)).coerceIn(0.25f, 1.0f)
                        if (gain < 0.99f) {
                            for (i in samples.indices) {
                                samples[i] = (samples[i] * gain).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
                            }
                        }
                        writePcm(samples, sampleRate, AudioAttributes.CONTENT_TYPE_SPEECH)
                    }
                } else {
                    val ext = when {
                        "wav" in mime -> "wav"
                        "ogg" in mime -> "ogg"
                        "aac" in mime -> "aac"
                        else -> "mp3"
                    }
                    val tmpFile = java.io.File.createTempFile("ai_voice_", ".$ext", context.cacheDir)
                    try {
                        tmpFile.writeBytes(audio.audioBytes)
                        val mp = MediaPlayer().apply {
                            setAudioAttributes(
                                AudioAttributes.Builder()
                                    .setUsage(AudioAttributes.USAGE_GAME)
                                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                                    .build()
                            )
                            setDataSource(tmpFile.absolutePath)
                            prepare()
                            val v = effectiveMaster().coerceIn(0.2f, 1.0f)
                            setVolume(v, v)
                            start()
                        }
                        while (runCatching { mp.isPlaying }.getOrDefault(false)) {
                            delay(50L)
                        }
                        runCatching { mp.release() }
                    } finally {
                        runCatching { tmpFile.delete() }
                    }
                }
            } catch (_: Throwable) {
                // Keep simulation smooth if device audio output is busy
            } finally {
                synchronized(speechLock) {
                    isAiAudioPlaying = false
                    _isAiVoicePlayingFlow.value = false
                    if (currentSpeakingId == null) {
                        isAnnouncerSpeaking = false
                        val next = popNextSpeechLocked()
                        if (next != null) {
                            speakItemLocked(next)
                        } else {
                            _isAnnouncerBusy.value = false
                        }
                    }
                }
            }
        }
    }

    fun playPhotoFinishShutter() {
        val vol = (effectiveMaster() * settings.effectsVolume * 0.78f).coerceIn(0f, 0.95f)
        if (vol <= 0.01f) return
        playSoundPool("shutter", vol)
    }

    fun playRewardCoin() {
        val vol = (effectiveMaster() * settings.effectsVolume * 0.72f).coerceIn(0f, 0.92f)
        if (vol <= 0.01f) return
        if (!playSoundPool("coin", vol)) {
            playBronzeChimePcm(baseHz = 1174.66f, volume = vol * 0.72f)
        }
    }

    private fun startOrResumeLoopPlayers() {
        if (_isMuted.value || effectiveMaster() <= 0.01f) return

        val gallopPath = resolvedAssetPaths["gallop_loop"]?.firstOrNull()
        if (gallopPath != null && gallopLoopPlayer == null) {
            gallopLoopPlayer = createLoopingPlayer(gallopPath, initialVol = 0.25f)
        }
        val crowdPath = resolvedAssetPaths["crowd_loop"]?.firstOrNull()
        if (crowdPath != null && crowdLoopPlayer == null) {
            crowdLoopPlayer = createLoopingPlayer(crowdPath, initialVol = 0.16f)
        }
    }

    private fun createLoopingPlayer(assetPath: String, initialVol: Float): MediaPlayer? {
        return runCatching {
            val afd: AssetFileDescriptor = context.assets.openFd(assetPath)
            MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_GAME)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
                afd.close()
                isLooping = true
                prepare()
                setVolume(initialVol, initialVol)
                start()
            }
        }.getOrNull()
    }

    /**
     * Dynamically scales continuous 4-beat gallop tempo, stadium crowd excitement, and announcer broadcast ducking.
     */
    fun updateRaceAudioLoops(
        playerSpeedMps: Float,
        progressRatio: Float,
        isPaused: Boolean,
        isCooldown: Boolean
    ) {
        val master = effectiveMaster()
        if (isPaused || master <= 0.01f) {
            runCatching {
                gallopLoopPlayer?.takeIf { it.isPlaying }?.pause()
                crowdLoopPlayer?.takeIf { it.isPlaying }?.pause()
            }
            return
        }

        if (gallopLoopPlayer == null || crowdLoopPlayer == null) {
            startOrResumeLoopPlayers()
        }

        // Smooth broadcast ducking envelope: dip ambient beds while the announcer or AI gate voice speaks
        val targetDuck = if ((isAnnouncerSpeaking || isAiAudioPlaying) && settings.announcerEnabled) 0.52f else 1.0f
        duckGain += (targetDuck - duckGain) * 0.24f

        // 1) Real multi-horse gallop loop tempo & volume coupled to horse speed
        gallopLoopPlayer?.let { gp ->
            runCatching {
                val speedFactor = (playerSpeedMps / 15.2f).coerceIn(0.66f, 1.36f)
                val baseVol = if (isCooldown) {
                    (master * settings.effectsVolume * 0.34f * (playerSpeedMps / 10f).coerceIn(0.18f, 0.85f)).coerceIn(0f, 0.52f)
                } else {
                    (master * settings.effectsVolume * 0.78f * (0.50f + 0.50f * (playerSpeedMps / 16.5f).coerceIn(0f, 1f))).coerceIn(0f, 0.94f)
                }
                val targetVol = (baseVol * duckGain).coerceIn(0f, 0.94f)
                gp.setVolume(targetVol, targetVol)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                    val params = gp.playbackParams
                    if (kotlin.math.abs(params.speed - speedFactor) > 0.03f) {
                        gp.playbackParams = PlaybackParams().setSpeed(speedFactor).setPitch(0.97f + (speedFactor - 1f) * 0.08f)
                    }
                }
                if (!gp.isPlaying) gp.start()
            }
        }

        // 2) Stadium crowd bed swells steadily from start murmur to stretch roar
        crowdLoopPlayer?.let { cp ->
            runCatching {
                val excitementCurve = when {
                    isCooldown -> 0.68f
                    progressRatio < 0.55f -> 0.28f + progressRatio * 0.30f
                    else -> 0.45f + ((progressRatio - 0.55f) / 0.45f) * 0.55f
                }.coerceIn(0.24f, 1.0f)
                val targetVol = (master * settings.crowdVolume * 0.52f * excitementCurve * duckGain).coerceIn(0f, 0.82f)
                cp.setVolume(targetVol, targetVol)
                if (!cp.isPlaying) cp.start()
            }
        }
    }

    fun stopRaceAudioLoops() {
        runCatching {
            gallopLoopPlayer?.stop()
            gallopLoopPlayer?.release()
        }
        gallopLoopPlayer = null
        runCatching {
            crowdLoopPlayer?.stop()
            crowdLoopPlayer?.release()
        }
        crowdLoopPlayer = null
    }

    /**
     * Stride-phase-locked single hoof impact with distinct Turf (sod thud) vs Dirt/Synthetic (sand/grit scatter).
     */
    fun playHoofHit(
        surface: SurfaceType,
        condition: TrackCondition,
        distanceToCam: Float
    ) {
        val now = System.currentTimeMillis()
        val isPrimary = distanceToCam < 3.5f
        if (distanceToCam > 13f || activeVoiceCount >= 18) return
        if (isPrimary) {
            if (now - lastPrimaryHoofPlayedMs < 38L) return
            lastPrimaryHoofPlayedMs = now
        } else {
            if (now - lastHoofPlayedMs < 95L) return
            lastHoofPlayedMs = now
        }

        val atten = (1f / (1f + distanceToCam * 0.16f)).coerceIn(0.22f, 1f)
        val condGain = when (condition) {
            TrackCondition.AGIR, TrackCondition.YUMUSAK -> 1.18f
            TrackCondition.NEMLI -> 1.08f
            TrackCondition.IYI -> 1.0f
        }
        val vol = (effectiveMaster() * settings.effectsVolume * 0.30f * atten * condGain * duckGain).coerceIn(0f, 0.72f)
        if (vol <= 0.01f) return

        val pitchMod = when (surface) {
            SurfaceType.CIM, SurfaceType.UNKNOWN -> 0.95f
            SurfaceType.KUM -> 1.07f
            SurfaceType.SENTETIK -> 1.02f
        } * (if (condition == TrackCondition.AGIR) 0.88f else if (condition == TrackCondition.NEMLI) 1.05f else 1.0f) *
            (0.94f + Random.nextFloat() * 0.12f)

        val surfaceKey = when (surface) {
            SurfaceType.CIM, SurfaceType.UNKNOWN -> "hoof_turf"
            SurfaceType.KUM, SurfaceType.SENTETIK -> "hoof_dirt"
        }
        if (playSoundPool(surfaceKey, vol, rate = pitchMod)) return
        if (playSoundPool("hoof_hit", vol, rate = pitchMod)) return

        val baseLp = when (surface) {
            SurfaceType.CIM, SurfaceType.UNKNOWN -> 320f
            SurfaceType.KUM -> 1300f
            SurfaceType.SENTETIK -> 780f
        }
        val condMult = when (condition) {
            TrackCondition.AGIR, TrackCondition.YUMUSAK -> 0.78f
            TrackCondition.NEMLI -> 1.14f
            TrackCondition.IYI -> 1.0f
        }
        playFilteredHoofPcm(cutoffHz = baseLp * condMult * (0.94f + Random.nextFloat() * 0.12f), volume = vol)
    }

    /**
     * Whip Crack + immediate realistic horse neigh (plus snort accent) when urging the mount.
     */
    fun playWhipChain(isPerfect: Boolean) {
        val vol = (effectiveMaster() * settings.effectsVolume * 0.86f).coerceIn(0f, 0.96f)
        if (vol <= 0.01f) return

        if (!playSoundPool("whip", vol, rate = if (isPerfect) 1.06f else 0.96f)) {
            playAcousticWhipSnapPcm(volume = vol * 0.92f)
        }

        val now = System.currentTimeMillis()
        if (now - lastNeighMillis >= 950L) {
            lastNeighMillis = now
            scope.launch {
                delay(110L)
                val pitch = if (isPerfect) 1.04f + Random.nextFloat() * 0.05f else 0.95f + Random.nextFloat() * 0.06f
                playHorseNeigh((vol * (if (isPerfect) 0.90f else 0.78f)).coerceIn(0f, 0.94f), pitchScale = pitch)
                if (!isPerfect && Random.nextFloat() < 0.35f) {
                    delay(140L)
                    playSoundPool("snort", vol * 0.45f, rate = 1.02f)
                }
            }
        }
    }

    fun playHorseCollision() {
        val vol = (effectiveMaster() * settings.effectsVolume * 0.72f).coerceIn(0f, 0.92f)
        if (vol <= 0.01f) return
        if (!playSoundPool("bump", vol)) {
            playFilteredHoofPcm(cutoffHz = 250f, volume = vol * 0.95f)
        }
    }

    /**
     * Rhythmic horse nostril snort / heavy exhale when exerting or tired.
     */
    fun playBreath(fatigueRatio: Float) {
        val now = System.currentTimeMillis()
        if (now - lastSnortMillis < 950L) return
        lastSnortMillis = now

        val vol = (effectiveMaster() * settings.effectsVolume * (0.14f + fatigueRatio * 0.28f) * duckGain).coerceIn(0f, 0.55f)
        if (vol <= 0.01f || activeVoiceCount >= 18) return
        if (!playSoundPool("snort", vol, rate = 0.92f + (1f - fatigueRatio) * 0.16f)) {
            playFilteredHoofPcm(cutoffHz = 540f, volume = vol * 0.6f)
        }
    }

    fun updateCrowdFinishSurge(progressRatio: Float) {
        if (progressRatio < 0.76f) return
        val now = System.currentTimeMillis()
        if (now - lastCrowdCheerMillis < 2000L) return
        lastCrowdCheerMillis = now

        val surge = ((progressRatio - 0.76f) / 0.24f).coerceIn(0.24f, 1.0f)
        val vol = (effectiveMaster() * settings.crowdVolume * 0.62f * surge * duckGain).coerceIn(0f, 0.92f)
        if (vol <= 0.01f) return
        if (!playSoundPool("crowd_cheer", vol)) {
            playCrowdSwirlPcm(durationMs = 750, volume = vol)
        }
    }

    fun playVictoryJingle() {
        val crowdVol = (effectiveMaster() * settings.crowdVolume * 0.78f).coerceIn(0f, 0.94f)
        if (crowdVol > 0.01f) playSoundPool("crowd_cheer", crowdVol)
        scope.launch {
            delay(280L)
            playRewardCoin()
        }
    }

    private fun showSubtitleTransient(displayMsg: String, durationMs: Long) {
        _subtitleText.value = displayMsg
        scope.launch {
            delay(durationMs)
            if (_subtitleText.value == displayMsg) {
                _subtitleText.value = null
            }
        }
    }

    fun announce(
        messageTr: String,
        priority: Int,
        excitement: Float = 0.5f,
        interruptLowerPriority: Boolean = false
    ) {
        if (messageTr.isBlank()) return
        val displayMsg = messageTr.trim()
        showSubtitleTransient(displayMsg, if (priority >= 8) 5200L else 3800L)

        if (_isMuted.value || !settings.announcerEnabled || !ttsReady || effectiveMaster() <= 0.05f) return

        val now = System.currentTimeMillis()
        synchronized(speechLock) {
            val activeBusy = isAiAudioPlaying || currentSpeakingId != null || runCatching { tts?.isSpeaking == true }.getOrDefault(false)
            val shouldInterrupt = !isAiAudioPlaying && (
                priority >= 10 ||
                    (priority >= 9 && priority > currentSpeakingPriority) ||
                    (interruptLowerPriority && priority > currentSpeakingPriority)
                )
            if (shouldInterrupt && activeBusy) {
                speechQueue.removeAll { it.priority < priority }
                currentSpeakingId = null
                currentSpeakingPriority = 0
                lastAnnounceMillis = now
                speakItemLocked(
                    QueuedSpeech(displayMsg, priority, excitement, now),
                    queueMode = TextToSpeech.QUEUE_FLUSH
                )
                return
            }

            if (!activeBusy && speechQueue.isEmpty()) {
                if (priority < 7 && now - lastAnnounceMillis < 2200L) return
                lastAnnounceMillis = now
                speakItemLocked(QueuedSpeech(displayMsg, priority, excitement, now))
                return
            }

            if (speechQueue.any { it.text == displayMsg }) return
            if (priority >= 8) {
                // Critical calls clear lower-priority queued chatter immediately
                speechQueue.removeAll { it.priority < priority }
            } else if (speechQueue.size >= 1) {
                // Keep queue short (max 1 item) so pre-400m banter never delays into the final stretch
                val lowest = speechQueue.minByOrNull { it.priority }
                if (lowest != null && priority > lowest.priority) {
                    speechQueue.remove(lowest)
                } else {
                    return
                }
            }
            speechQueue.addLast(QueuedSpeech(displayMsg, priority, excitement, now))
            _isAnnouncerBusy.value = true
        }
    }

    private fun popNextSpeechLocked(): QueuedSpeech? {
        if (speechQueue.isEmpty()) return null
        val bestHigh = speechQueue.filter { it.priority >= 8 }.maxByOrNull { it.priority }
        val chosen = bestHigh ?: speechQueue.first()
        speechQueue.remove(chosen)
        return chosen
    }

    private fun speakItemLocked(item: QueuedSpeech, queueMode: Int = TextToSpeech.QUEUE_ADD) {
        val now = System.currentTimeMillis()
        val uttId = "race_evt_${now}_${item.priority}"
        currentSpeakingId = uttId
        currentSpeakingPriority = item.priority
        isAnnouncerSpeaking = true
        _isAnnouncerBusy.value = true
        lastAnnounceMillis = now
        showSubtitleTransient(item.text, if (item.priority >= 8) 5400L else 4000L)

        val spokenText = normalizeForTurkishTts(item.text)
        val ok = runCatching {
            val boostedExcitement = if (item.priority >= 9) maxOf(item.excitement, 0.96f) else item.excitement
            val paceBias = settings.announcerPace.rateOffset
            val rate = (1.03f + boostedExcitement * 0.20f + paceBias).coerceIn(0.92f, 1.32f)
            val pitch = (0.98f + boostedExcitement * 0.16f).coerceIn(0.94f, 1.16f)
            tts?.setSpeechRate(rate)
            tts?.setPitch(pitch)
            tts?.speak(spokenText, queueMode, null, uttId) == TextToSpeech.SUCCESS
        }.getOrDefault(false)

        if (!ok) {
            currentSpeakingId = null
            currentSpeakingPriority = 0
            isAnnouncerSpeaking = isAiAudioPlaying
            _isAnnouncerBusy.value = isAiAudioPlaying || speechQueue.isNotEmpty()
            return
        }

        // Watchdog in case a specific Android TTS engine omits onDone callback
        scope.launch {
            delay(5600L)
            handleUtteranceComplete(uttId)
        }
    }

    private fun handleUtteranceComplete(utteranceId: String?) {
        synchronized(speechLock) {
            if (currentSpeakingId == null) return
            if (utteranceId != null && utteranceId != currentSpeakingId) return
            currentSpeakingId = null
            currentSpeakingPriority = 0
            if (!isAiAudioPlaying) {
                val next = popNextSpeechLocked()
                if (next != null) {
                    speakItemLocked(next)
                    return
                }
                isAnnouncerSpeaking = false
                _isAnnouncerBusy.value = false
            }
        }
    }

    /**
     * Normalizes ALL-CAPS Turkish horse & jockey names, expands TJK initial abbreviations
     * (e.g. "H. Karataş" -> "Halis Karataş"), strips stray single-letter dots, and converts symbols
     * so Turkish TTS reads naturally as a human broadcaster.
     */
    internal fun normalizeForTurkishTts(raw: String): String {
        val tr = Locale("tr", "TR")
        var text = raw
            .replace("#", "")
            .replace("D'", "dayanıklılık")
            .replace("FLOW", "Akış")
            .replace("TJK", "hipodrom")
            .replace(Regex("(\\d+)m\\b"), "$1 metre")
            .replace(Regex("%(\\d+)"), "yüzde $1")

        for ((pattern, full) in JOCKEY_EXPANSIONS) {
            text = pattern.replace(text, full)
        }
        text = Regex("(?<!\\p{L})\\p{L}\\.\\s*").replace(text, "")

        text = text.split(Regex("\\s+")).joinToString(" ") { token ->
            val lettersOnly = token.filter { it.isLetter() }
            if (lettersOnly.length >= 2 && lettersOnly.all { it.isUpperCase() }) {
                val lower = token.lowercase(tr)
                lower.replaceFirstChar { ch -> ch.titlecase(tr) }
            } else {
                token
            }
        }
        return text.trim()
    }

    fun stopSpeech() {
        synchronized(speechLock) {
            speechQueue.clear()
            currentSpeakingId = null
            currentSpeakingPriority = 0
            isAnnouncerSpeaking = false
            isAiAudioPlaying = false
            _isAiVoicePlayingFlow.value = false
            _isAnnouncerBusy.value = false
        }
        runCatching { tts?.stop() }
        _subtitleText.value = null
    }

    fun release() {
        isReleased = true
        stopRaceAudioLoops()
        stopMenuMusic()
        runCatching { soundPool.release() }
        runCatching {
            tts?.stop()
            tts?.shutdown()
        }
    }

    private fun playSoundPool(key: String, volume: Float, rate: Float = 1.0f): Boolean {
        val ids = loadedSoundIds[key] ?: return false
        if (ids.isEmpty()) return false
        val id = if (ids.size == 1) ids.first() else ids[Random.nextInt(ids.size)]
        val v = volume.coerceIn(0f, 1f)
        val r = rate.coerceIn(0.6f, 1.6f)
        val stream = soundPool.play(id, v, v, 1, 0, r)
        return stream != 0
    }

    private fun playHorseNeigh(volume: Float, pitchScale: Float) {
        if (playSoundPool("neigh", volume, rate = pitchScale)) return
        scope.launch {
            runCatching {
                val sampleRate = 22050
                val count = (sampleRate * 0.42f).toInt()
                val samples = ShortArray(count)
                var phase = 0.0
                for (i in 0 until count) {
                    val t = i.toFloat() / count
                    val vibrato = sin(2.0 * PI * 18.0 * t).toFloat() * 45f
                    val freq = (680f - t * 340f + vibrato) * pitchScale
                    val env = sin(PI * t).toFloat() * exp((-1.8f * t).toDouble()).toFloat()
                    phase += 2.0 * PI * freq / sampleRate
                    val wave = (sin(phase) * 0.6 + sin(phase * 2.0) * 0.3 + (Random.nextFloat() * 2f - 1f) * 0.1)
                    samples[i] = (wave * env * volume * Short.MAX_VALUE).toInt()
                        .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
                }
                writePcm(samples, sampleRate)
            }
        }
    }

    private fun playFilteredHoofPcm(cutoffHz: Float, volume: Float) {
        scope.launch {
            runCatching {
                val sampleRate = 22050
                val count = (sampleRate * 0.085f).toInt()
                val samples = ShortArray(count)
                val rc = 1.0f / (2.0f * PI.toFloat() * cutoffHz)
                val dt = 1.0f / sampleRate
                val alpha = dt / (rc + dt)
                var lpPrev = 0f
                var phase = 0.0
                for (i in 0 until count) {
                    val t = i.toFloat() / count
                    val noise = (Random.nextFloat() * 2f - 1f) * exp((-14f * t).toDouble()).toFloat()
                    lpPrev += alpha * (noise - lpPrev)
                    val thumpFreq = 82f - 42f * t
                    phase += 2.0 * PI * thumpFreq / sampleRate
                    val thump = sin(phase).toFloat() * exp((-18f * t).toDouble()).toFloat() * 0.75f
                    val out = (lpPrev * 0.7f + thump) * volume
                    samples[i] = (out * Short.MAX_VALUE).toInt()
                        .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
                }
                writePcm(samples, sampleRate)
            }
        }
    }

    private fun playCrowdSwirlPcm(durationMs: Int, volume: Float) {
        scope.launch {
            runCatching {
                val sampleRate = 22050
                val count = (sampleRate * durationMs / 1000).coerceAtLeast(512)
                val samples = ShortArray(count)
                var lp = 0f
                for (i in 0 until count) {
                    val t = i.toFloat() / count
                    val env = sin(PI * t).toFloat()
                    val n = Random.nextFloat() * 2f - 1f
                    lp += 0.09f * (n - lp)
                    samples[i] = (lp * env * volume * Short.MAX_VALUE).toInt()
                        .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
                }
                writePcm(samples, sampleRate)
            }
        }
    }

    /**
     * Pneumatic hydraulic steel latch & spring-door slam for authentic starting-gate break.
     */
    private fun playGateMechanicalLatchPcm(volume: Float) {
        scope.launch {
            runCatching {
                val sampleRate = 22050
                val count = (sampleRate * 0.24f).toInt()
                val samples = ShortArray(count)
                var lp = 0f
                var bp = 0f
                val modes = floatArrayOf(148f, 392f, 835f, 1620f)
                val decays = floatArrayOf(16f, 22f, 34f, 48f)
                val weights = floatArrayOf(0.50f, 0.34f, 0.22f, 0.14f)
                for (i in 0 until count) {
                    val tSec = i.toFloat() / sampleRate
                    // Air release whoosh + steel bar transient
                    val airEnv = exp((-12f * tSec).toDouble()).toFloat() * (1f - exp((-160f * tSec).toDouble()).toFloat())
                    val n = (Random.nextFloat() * 2f - 1f) * airEnv
                    lp += 0.24f * (n - lp)
                    bp += 0.08f * (lp - bp)
                    val pneumatic = (lp - bp) * 0.55f

                    var metal = 0f
                    for (m in modes.indices) {
                        val env = exp((-decays[m] * tSec).toDouble()).toFloat()
                        metal += sin(2.0 * PI * modes[m] * tSec).toFloat() * env * weights[m]
                    }
                    // Secondary gate door rebound clack at 42ms
                    val rebound = if (tSec > 0.042f) {
                        val tr = tSec - 0.042f
                        sin(2.0 * PI * 270.0 * tr).toFloat() * exp((-36f * tr).toDouble()).toFloat() * 0.40f
                    } else 0f

                    val out = (pneumatic + metal * 0.65f + rebound) * volume
                    samples[i] = (out * Short.MAX_VALUE).toInt()
                        .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
                }
                writePcm(samples, sampleRate)
            }
        }
    }

    /**
     * Multi-partial bronze hippodrome starting bell with rapid double clapper strike (no synthetic alarm beeps).
     */
    private fun playBronzeHippodromeBellPcm(volume: Float) {
        scope.launch {
            runCatching {
                val sampleRate = 22050
                val count = (sampleRate * 0.92f).toInt()
                val samples = ShortArray(count)
                val base = 615.0
                val partialRatios = doubleArrayOf(1.0, 1.98, 2.41, 3.04, 3.89, 4.92)
                val partialAmps = doubleArrayOf(0.46, 0.30, 0.26, 0.16, 0.11, 0.06)
                val partialDecays = doubleArrayOf(3.1, 4.2, 5.4, 7.2, 9.8, 13.0)
                val strikesSec = doubleArrayOf(0.0, 0.105)
                val strikeWeights = doubleArrayOf(1.0, 0.78)

                for (i in 0 until count) {
                    val tSec = i.toFloat() / sampleRate
                    var v = 0.0
                    for (sIdx in strikesSec.indices) {
                        val dt = tSec - strikesSec[sIdx]
                        if (dt < 0.0) continue
                        val attack = 1.0 - exp(-240.0 * dt)
                        var sum = 0.0
                        for (p in partialRatios.indices) {
                            sum += sin(2.0 * PI * (base * partialRatios[p]) * dt) *
                                exp(-partialDecays[p] * dt) * partialAmps[p]
                        }
                        // Crisp brass clapper strike transient
                        val clack = (Random.nextFloat() * 2f - 1f) * exp(-180.0 * dt) * 0.14
                        v += (sum * attack + clack) * strikeWeights[sIdx]
                    }
                    val out = (v * 0.62 * volume).toFloat()
                    samples[i] = (out * Short.MAX_VALUE).toInt()
                        .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
                }
                writePcm(samples, sampleRate)
            }
        }
    }

    private fun playOrganicWoodClickPcm(baseHz: Float, durationMs: Int, volume: Float) {
        scope.launch {
            runCatching {
                val sampleRate = 22050
                val count = (sampleRate * durationMs / 1000).coerceAtLeast(160)
                val samples = ShortArray(count)
                var lp = 0f
                for (i in 0 until count) {
                    val tSec = i.toFloat() / sampleRate
                    val tapEnv = exp((-95f * tSec).toDouble()).toFloat()
                    val body = sin(2.0 * PI * baseHz * tSec).toFloat() * 0.55f +
                        sin(2.0 * PI * (baseHz * 1.62f) * tSec).toFloat() * 0.25f
                    val grain = (Random.nextFloat() * 2f - 1f) * exp((-210f * tSec).toDouble()).toFloat() * 0.35f
                    lp += 0.32f * ((body * tapEnv + grain) - lp)
                    samples[i] = (lp * volume * Short.MAX_VALUE).toInt()
                        .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
                }
                writePcm(samples, sampleRate)
            }
        }
    }

    private fun playWarmBrassNotePcm(freqHz: Float, durationMs: Int, volume: Float) {
        val sampleRate = 22050
        val count = (sampleRate * durationMs / 1000).coerceAtLeast(256)
        val samples = ShortArray(count)
        for (i in 0 until count) {
            val tSec = i.toFloat() / sampleRate
            val norm = i.toFloat() / count
            val env = (1f - exp((-32f * tSec).toDouble()).toFloat()) * exp((-2.6f * norm).toDouble()).toFloat()
            val vib = sin(2.0 * PI * 5.2 * tSec) * 0.004
            val f = freqHz * (1.0 + vib)
            val horn = sin(2.0 * PI * f * tSec) * 0.55 +
                sin(2.0 * PI * f * 2.0 * tSec) * 0.28 +
                sin(2.0 * PI * f * 3.0 * tSec) * 0.14
            samples[i] = (horn * env * volume * Short.MAX_VALUE).toInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        writePcm(samples, sampleRate)
    }

    private fun playWarmBrassChordPcm(volume: Float) {
        scope.launch {
            runCatching {
                val sampleRate = 22050
                val count = (sampleRate * 0.28f).toInt()
                val samples = ShortArray(count)
                val freqs = doubleArrayOf(392.0, 587.33, 783.99)
                for (i in 0 until count) {
                    val tSec = i.toFloat() / sampleRate
                    val env = (1f - exp((-28f * tSec).toDouble()).toFloat()) * exp((-7.5f * tSec).toDouble()).toFloat()
                    var mix = 0.0
                    for (idx in freqs.indices) {
                        val f = freqs[idx]
                        mix += (sin(2.0 * PI * f * tSec) * 0.65 + sin(2.0 * PI * f * 2.0 * tSec) * 0.25) / (idx + 1.0)
                    }
                    samples[i] = (mix * 0.52 * env * volume * Short.MAX_VALUE).toInt()
                        .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
                }
                writePcm(samples, sampleRate)
            }
        }
    }

    private fun playBronzeChimePcm(baseHz: Float, volume: Float) {
        scope.launch {
            runCatching {
                val sampleRate = 22050
                val count = (sampleRate * 0.32f).toInt()
                val samples = ShortArray(count)
                for (i in 0 until count) {
                    val tSec = i.toFloat() / sampleRate
                    val env = exp((-8.5f * tSec).toDouble()).toFloat()
                    val v = (sin(2.0 * PI * baseHz * tSec) * 0.6 +
                        sin(2.0 * PI * baseHz * 1.5 * tSec) * 0.35 +
                        sin(2.0 * PI * baseHz * 2.4 * tSec) * 0.15) * env * volume
                    samples[i] = (v * Short.MAX_VALUE).toInt()
                        .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
                }
                writePcm(samples, sampleRate)
            }
        }
    }

    private fun playAcousticWhipSnapPcm(volume: Float) {
        scope.launch {
            runCatching {
                val sampleRate = 22050
                val count = (sampleRate * 0.095f).toInt()
                val samples = ShortArray(count)
                var prev = 0f
                for (i in 0 until count) {
                    val tSec = i.toFloat() / sampleRate
                    val whoosh = (Random.nextFloat() * 2f - 1f) *
                        exp((-55f * (tSec - 0.015f).coerceAtLeast(0f)).toDouble()).toFloat()
                    val crack = if (tSec in 0.016f..0.036f) {
                        val dc = tSec - 0.016f
                        (Random.nextFloat() * 2f - 1f) * exp((-220f * dc).toDouble()).toFloat() * 1.4f
                    } else 0f
                    val hp = (whoosh + crack) - prev * 0.65f
                    prev = whoosh
                    samples[i] = (hp.coerceIn(-1f, 1f) * volume * Short.MAX_VALUE).toInt()
                        .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
                }
                writePcm(samples, sampleRate)
            }
        }
    }

    private fun writePcm(
        samples: ShortArray,
        sampleRate: Int,
        contentType: Int = AudioAttributes.CONTENT_TYPE_SONIFICATION
    ) {
        activeVoiceCount++
        try {
            val minBuf = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            )
            val bufBytes = maxOf(minBuf, samples.size * 2)
            val track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_GAME)
                        .setContentType(contentType)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(sampleRate)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes(bufBytes)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()
            track.write(samples, 0, samples.size)
            track.play()
            Thread.sleep((samples.size * 1000L / sampleRate) + 30L)
            track.release()
        } finally {
            activeVoiceCount = (activeVoiceCount - 1).coerceAtLeast(0)
        }
    }

    companion object {
        private val JOCKEY_EXPANSIONS = listOf(
            Regex("(?iu)(?<!\\p{L})h\\.\\s*karataş(?!\\p{L})") to "Halis Karataş",
            Regex("(?iu)(?<!\\p{L})g\\.\\s*kocakaya(?!\\p{L})") to "Gökhan Kocakaya",
            Regex("(?iu)(?<!\\p{L})a\\.\\s*çelik(?!\\p{L})") to "Ahmet Çelik",
            Regex("(?iu)(?<!\\p{L})m\\.\\s*kaya(?!\\p{L})") to "Mehmet Kaya",
            Regex("(?iu)(?<!\\p{L})ö\\.\\s*yıldırım(?!\\p{L})") to "Özcan Yıldırım",
            Regex("(?iu)(?<!\\p{L})v\\.\\s*abiş(?!\\p{L})") to "Vedat Abiş",
            Regex("(?iu)(?<!\\p{L})a\\.\\s*sözen(?!\\p{L})") to "Akın Sözen",
            Regex("(?iu)(?<!\\p{L})m\\.\\s*çiçek(?!\\p{L})") to "Mustafa Çiçek",
            Regex("(?iu)(?<!\\p{L})f\\.\\s*yardımcı(?!\\p{L})") to "Ferit Yardımcı",
            Regex("(?iu)(?<!\\p{L})e\\.\\s*çankaya(?!\\p{L})") to "Emrah Çankaya",
            Regex("(?iu)(?<!\\p{L})m\\.\\s*akyavuz(?!\\p{L})") to "Müslüm Akyavuz",
            Regex("(?iu)(?<!\\p{L})h\\.\\s*çizik(?!\\p{L})") to "Hışman Çizik",
            Regex("(?iu)(?<!\\p{L})s\\.\\s*kaya(?!\\p{L})") to "Selim Kaya",
            Regex("(?iu)(?<!\\p{L})n\\.\\s*şen(?!\\p{L})") to "Nurettin Şen",
            Regex("(?iu)(?<!\\p{L})a\\.\\s*kurşun(?!\\p{L})") to "Ayhan Kurşun",
            Regex("(?iu)(?<!\\p{L})k\\.\\s*tokaçoğlu(?!\\p{L})") to "Kadir Tokaçoğlu",
            Regex("(?iu)(?<!\\p{L})t\\.\\s*yıldız(?!\\p{L})") to "Tolga Yıldız",
            Regex("(?iu)(?<!\\p{L})s\\.\\s*boyraz(?!\\p{L})") to "Sadettin Boyraz"
        )

        fun expandJockeyDisplayName(raw: String): String {
            val tr = Locale("tr", "TR")
            var out = raw.trim().lowercase(tr)
            if (out.isBlank()) return "Jokey"
            for ((pat, full) in JOCKEY_EXPANSIONS) {
                out = pat.replace(out, full)
            }
            out = Regex("(?<!\\p{L})\\p{L}\\.\\s*").replace(out, "")
            return out.split(Regex("\\s+")).joinToString(" ") { w ->
                val low = w.lowercase(tr)
                low.replaceFirstChar { it.titlecase(tr) }
            }.trim().ifBlank { "Jokey" }
        }
    }
}
