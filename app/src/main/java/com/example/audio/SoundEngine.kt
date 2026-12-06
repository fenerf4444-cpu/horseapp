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
import java.util.Locale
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
    private var currentSpeechPriority = -1

    @Volatile
    private var isAnnouncerSpeaking = false

    @Volatile
    private var duckGain = 1.0f

    private val _subtitleText = MutableStateFlow<String?>(null)
    val subtitleText: StateFlow<String?> = _subtitleText.asStateFlow()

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
    private var lastAnnounceMillis = 0L
    private var activeVoiceCount = 0

    private val soundPool: SoundPool = SoundPool.Builder()
        .setMaxStreams(20)
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
        )
        .build()

    private val loadedSoundIds = mutableMapOf<String, List<Int>>()

    private var gallopLoopPlayer: MediaPlayer? = null
    private var crowdLoopPlayer: MediaPlayer? = null

    private val multiFileKeys = setOf("hoof_hit", "hoof_turf", "hoof_dirt")

    private val manifest = mapOf(
        "gate_open" to listOf("starting_gate_open", "gate_open"),
        "bell" to listOf("race_bell", "bell"),
        "bugle" to listOf("bugle_call", "call_to_post"),
        "gallop_loop" to listOf("gallop_loop", "horse_gallop", "race_gallop", "hoof_turf_loop", "hoof_sand_loop"),
        "hoof_turf" to listOf("hoof_turf_1", "hoof_turf_2", "hoof_turf_3", "hoof_turf_4"),
        "hoof_dirt" to listOf("hoof_dirt_1", "hoof_dirt_2", "hoof_dirt_3", "hoof_dirt_4"),
        "hoof_hit" to listOf("hoof_hit_1", "hoof_hit_2", "hoof_hit_3", "hoof_hit_4"),
        "snort" to listOf("horse_snort", "snort"),
        "neigh" to listOf("horse_neigh", "neigh"),
        "whip" to listOf("whip_crack", "whip"),
        "crowd_loop" to listOf("crowd_loop", "crowd"),
        "crowd_cheer" to listOf("crowd_cheer", "cheer"),
        "shutter" to listOf("camera_shutter", "photo_finish"),
        "coin" to listOf("reward_coin", "coin"),
        "bump" to listOf("hoof_collision", "thud")
    )
    private val resolvedAssetPaths = mutableMapOf<String, List<String>>()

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
        runCatching { tts = TextToSpeech(context.applicationContext, this) }
        scanAndPreloadAudioAssets()
    }

    private fun scanAndPreloadAudioAssets() {
        val assetFiles = runCatching { context.assets.list("audio")?.toSet() }.getOrNull().orEmpty()
        var loadedCategories = 0
        for ((key, aliases) in manifest) {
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
                if (key != "gallop_loop" && key != "crowd_loop") {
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
                            isAnnouncerSpeaking = true
                        }

                        override fun onDone(utteranceId: String?) {
                            isAnnouncerSpeaking = false
                        }

                        @Deprecated("Deprecated in Java")
                        override fun onError(utteranceId: String?) {
                            isAnnouncerSpeaking = false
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
    }

    fun toggleMute() {
        _isMuted.value = !_isMuted.value
        if (_isMuted.value) {
            isAnnouncerSpeaking = false
            runCatching { tts?.stop() }
            stopRaceAudioLoops()
        }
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

    fun playUiClick() {
        val vol = effectiveMaster() * settings.effectsVolume * 0.22f
        if (vol <= 0.01f) return
        playTone(freqStart = 780f, freqEnd = 540f, durationMs = 24, volume = vol)
    }

    /**
     * Traditional Hippodrome "Call to Post" brass bugle fanfare when horses enter the Starting Gate.
     */
    fun playCallToPost() {
        val vol = (effectiveMaster() * settings.effectsVolume * 0.62f).coerceIn(0f, 0.90f)
        if (vol <= 0.01f) return
        if (!playSoundPool("bugle", vol)) {
            scope.launch {
                val notes = listOf(392f to 160L, 523.25f to 160L, 659.25f to 160L, 783.99f to 360L)
                for ((f, d) in notes) {
                    playTone(f, f, d.toInt(), vol * 0.65f)
                    delay(d + 20L)
                }
            }
        }
    }

    /**
     * Start Gate Opening: Pneumatic steel gate slam + mechanical bronze race bell + excited neigh & snort + loops.
     */
    fun playRaceStartSequence() {
        val vol = (effectiveMaster() * settings.effectsVolume * 0.80f).coerceIn(0f, 0.95f)
        if (vol > 0.01f) {
            if (!playSoundPool("gate_open", vol)) {
                playNoiseBurst(durationMs = 120, volume = vol * 0.55f)
            }
            scope.launch {
                delay(55L)
                if (!playSoundPool("bell", vol * 0.95f)) {
                    playDualTone(880f, 1320f, durationMs = 520, volume = vol * 0.85f)
                }
                delay(140L)
                playHorseNeigh(vol * 0.52f, pitchScale = 1.04f)
                delay(180L)
                playSoundPool("snort", vol * 0.45f, rate = 1.02f)
            }
        }
        startOrResumeLoopPlayers()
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
            scope.launch {
                playTone(1567.98f, 1567.98f, 110, vol * 0.7f)
                delay(70L)
                playTone(2093.0f, 2637.02f, 220, vol * 0.8f)
            }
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

        // Smooth broadcast ducking envelope: dip ambient beds while the announcer calls the stretch
        val targetDuck = if (isAnnouncerSpeaking && settings.announcerEnabled) 0.56f else 1.0f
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
        if (distanceToCam > 13f || now - lastHoofPlayedMs < 95L || activeVoiceCount >= 16) return
        lastHoofPlayedMs = now

        val atten = (1f / (1f + distanceToCam * 0.16f)).coerceIn(0.22f, 1f)
        val condGain = if (condition == TrackCondition.AGIR || condition == TrackCondition.YUMUSAK) 1.15f else 1.0f
        val vol = (effectiveMaster() * settings.effectsVolume * 0.30f * atten * condGain * duckGain).coerceIn(0f, 0.72f)
        if (vol <= 0.01f) return

        val pitchMod = when (surface) {
            SurfaceType.CIM, SurfaceType.UNKNOWN -> 0.95f
            SurfaceType.KUM -> 1.07f
            SurfaceType.SENTETIK -> 1.02f
        } * (0.94f + Random.nextFloat() * 0.12f)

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
        val condMult = if (condition == TrackCondition.AGIR || condition == TrackCondition.YUMUSAK) 0.82f else 1.0f
        playFilteredHoofPcm(cutoffHz = baseLp * condMult * (0.94f + Random.nextFloat() * 0.12f), volume = vol)
    }

    /**
     * Whip Crack + delayed horse snort/neigh response.
     */
    fun playWhipChain(isPerfect: Boolean) {
        val vol = (effectiveMaster() * settings.effectsVolume * 0.82f).coerceIn(0f, 0.95f)
        if (vol <= 0.01f) return

        if (!playSoundPool("whip", vol, rate = if (isPerfect) 1.05f else 0.96f)) {
            playNoiseBurst(durationMs = 80, volume = vol)
        }

        val now = System.currentTimeMillis()
        if (now - lastNeighMillis >= 5200L && Random.nextFloat() <= 0.45f) {
            lastNeighMillis = now
            scope.launch {
                delay(175L)
                if (Random.nextBoolean()) {
                    playSoundPool("snort", vol * 0.65f, rate = 1.05f)
                } else {
                    playHorseNeigh(vol * 0.64f, pitchScale = 1.0f)
                }
            }
        }
    }

    fun playHorseCollision() {
        val vol = (effectiveMaster() * settings.effectsVolume * 0.72f).coerceIn(0f, 0.92f)
        if (vol <= 0.01f) return
        if (!playSoundPool("bump", vol)) {
            playTone(freqStart = 115f, freqEnd = 42f, durationMs = 110, volume = vol)
            playNoiseBurst(durationMs = 85, volume = vol * 0.4f)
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

    fun announce(messageTr: String, priority: Int, excitement: Float = 0.5f) {
        if (messageTr.isBlank()) return
        val displayMsg = messageTr.trim()
        _subtitleText.value = displayMsg
        scope.launch {
            delay(if (priority >= 8) 4800L else 3400L)
            if (_subtitleText.value == displayMsg) {
                _subtitleText.value = null
            }
        }

        if (_isMuted.value || !settings.announcerEnabled || !ttsReady || effectiveMaster() <= 0.05f) return

        val now = System.currentTimeMillis()
        val isSpeaking = runCatching { tts?.isSpeaking == true }.getOrDefault(false)
        if (priority < 8) {
            if (isSpeaking && priority <= currentSpeechPriority) return
            if (now - lastAnnounceMillis < 3400L) return
        }
        lastAnnounceMillis = now
        currentSpeechPriority = priority

        val spokenText = normalizeForTurkishTts(displayMsg)
        runCatching {
            // Expressive Turkish broadcast announcer prosody: calm build-up -> thrilling stretch crescendo
            val rate = (1.03f + excitement * 0.18f).coerceIn(1.00f, 1.24f)
            val pitch = (0.96f + excitement * 0.13f).coerceIn(0.95f, 1.12f)
            tts?.setSpeechRate(rate)
            tts?.setPitch(pitch)
            isAnnouncerSpeaking = true
            val mode = if (priority >= 6) TextToSpeech.QUEUE_FLUSH else TextToSpeech.QUEUE_ADD
            tts?.speak(spokenText, mode, null, "race_evt_$now")
        }
        scope.launch {
            delay(3600L)
            if (runCatching { tts?.isSpeaking != true }.getOrDefault(true)) {
                isAnnouncerSpeaking = false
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
        isAnnouncerSpeaking = false
        runCatching { tts?.stop() }
        _subtitleText.value = null
        currentSpeechPriority = -1
    }

    fun release() {
        stopRaceAudioLoops()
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

    private fun playTone(freqStart: Float, freqEnd: Float, durationMs: Int, volume: Float) {
        scope.launch {
            runCatching {
                val sampleRate = 22050
                val count = (sampleRate * durationMs / 1000).coerceAtLeast(128)
                val samples = ShortArray(count)
                var phase = 0.0
                for (i in 0 until count) {
                    val t = i.toFloat() / count
                    val freq = freqStart + (freqEnd - freqStart) * t
                    val env = exp((-4.5f * t).toDouble()).toFloat()
                    phase += 2.0 * PI * freq / sampleRate
                    samples[i] = (sin(phase) * env * volume * Short.MAX_VALUE).toInt()
                        .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
                }
                writePcm(samples, sampleRate)
            }
        }
    }

    private fun playDualTone(f1: Float, f2: Float, durationMs: Int, volume: Float) {
        scope.launch {
            runCatching {
                val sampleRate = 22050
                val count = (sampleRate * durationMs / 1000).coerceAtLeast(256)
                val samples = ShortArray(count)
                for (i in 0 until count) {
                    val t = i.toFloat() / count
                    val env = exp((-3.8f * t).toDouble()).toFloat()
                    val v = (sin(2.0 * PI * f1 * i / sampleRate) * 0.55 +
                        sin(2.0 * PI * f2 * i / sampleRate) * 0.45) * env * volume
                    samples[i] = (v * Short.MAX_VALUE).toInt()
                        .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
                }
                writePcm(samples, sampleRate)
            }
        }
    }

    private fun playNoiseBurst(durationMs: Int, volume: Float) {
        scope.launch {
            runCatching {
                val sampleRate = 22050
                val count = (sampleRate * durationMs / 1000).coerceAtLeast(128)
                val samples = ShortArray(count)
                val r = Random.Default
                for (i in 0 until count) {
                    val t = i.toFloat() / count
                    val env = exp((-6.0f * t).toDouble()).toFloat()
                    val v = (r.nextFloat() * 2f - 1f) * env * volume
                    samples[i] = (v * Short.MAX_VALUE).toInt()
                        .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
                }
                writePcm(samples, sampleRate)
            }
        }
    }

    private fun writePcm(samples: ShortArray, sampleRate: Int) {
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
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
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
