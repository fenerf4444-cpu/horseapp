package com.example.audio

import android.util.Log
import com.example.domain.Race
import com.example.domain.Runner
import com.example.simulation.SimulationSnapshot
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.InlineDataPart
import com.google.firebase.ai.type.PublicPreviewAPI
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ResponseModality
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.SpeechConfig
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.Voice
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import java.util.concurrent.ConcurrentHashMap

private const val TAG = "AiRaceAudioService"
private const val PRIMARY_TIMEOUT_MS = 18_000L
private const val FALLBACK_TIMEOUT_MS = 25_000L
private const val TTS_AUDIO_TIMEOUT_MS = 28_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

data class AiGeneratedAudio(
    val scriptText: String,
    val audioBytes: ByteArray,
    val mimeType: String
)

sealed interface AiAudioUiState {
    data object Idle : AiAudioUiState
    data object Loading : AiAudioUiState
    data class Ready(val audio: AiGeneratedAudio) : AiAudioUiState
    data class Error(val message: String) : AiAudioUiState
}

/**
 * Generates dynamic Turkish starting-gate opening announcements, live final-stretch calls,
 * wire-crossing calls, and post-race TV tactical verdicts using Firebase AI Logic (`Firebase.ai`) and App Check.
 */
@OptIn(PublicPreviewAPI::class)
class AiRaceAudioService {

    private val gateAudioCache = ConcurrentHashMap<String, AiGeneratedAudio>()

    private fun createTextModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                // maxOutputTokens is shared with internal thinking tokens
                maxOutputTokens = 1024
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    private val primaryTextModel by lazy {
        // gemini-4-hydrogen requires ThinkingLevel.LOW (MINIMAL throws HTTP 400)
        createTextModel(modelName = "gemini-4-hydrogen", level = ThinkingLevel.LOW)
    }

    private val fallbackTextModel by lazy {
        createTextModel(modelName = "gemini-3.5-flash-lite", level = ThinkingLevel.MINIMAL)
    }

    private val ttsAudioModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.1-flash-tts-preview",
            generationConfig = generationConfig {
                responseModalities = listOf(ResponseModality.AUDIO)
                speechConfig = SpeechConfig(Voice("Fenrir"))
            }
        )
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryTextModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackTextModel) }
    }

    private suspend fun generateScript(prompt: String, emptyError: String): String {
        val script = runWithFallback { model ->
            val sb = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) sb.append(delta)
            }
            sb.toString().trim()
        }
        if (script.isBlank()) {
            throw IllegalStateException(emptyError)
        }
        return script
    }

    private suspend fun synthesizeTurkishBroadcast(
        directorCue: String,
        script: String,
        emptyError: String
    ): AiGeneratedAudio {
        val audioPrompt = "$directorCue: $script"
        val audioResponse = withTimeout(TTS_AUDIO_TIMEOUT_MS) {
            ttsAudioModel.generateContent(audioPrompt)
        }
        val audioPart = audioResponse.candidates.firstOrNull()
            ?.content?.parts?.filterIsInstance<InlineDataPart>()
            ?.firstOrNull { it.mimeType.startsWith("audio/", ignoreCase = true) }
            ?: throw IllegalStateException(emptyError)

        if (audioPart.inlineData.isEmpty()) {
            throw IllegalStateException("Gemini TTS boş ses akışı döndürmedi.")
        }
        return AiGeneratedAudio(
            scriptText = script,
            audioBytes = audioPart.inlineData,
            mimeType = audioPart.mimeType
        )
    }

    fun getCachedStartGateAudio(raceNo: Int, compoundId: String): AiGeneratedAudio? =
        gateAudioCache["${raceNo}_$compoundId"]

    suspend fun generateStartGateAudio(
        hippodromeName: String,
        race: Race,
        playerMount: Runner
    ): AiGeneratedAudio {
        val cacheKey = "${race.raceNo}_${playerMount.compoundId}"
        gateAudioCache[cacheKey]?.let { return it }

        val expandedJockey = SoundEngine.expandJockeyDisplayName(playerMount.jockeyName)
        val favRankText = playerMount.scoring?.favoriteRank?.let { "bültende $it. sırada" } ?: ""
        val scriptPrompt = """
            Sen Türkiye'nin en heyecanlı profesyonel hipodrom start anonsörü ve yarış spikerisin.
            Start kapakları açılır açılmaz söylenecek çok dinamik, vurucu ve kısa (tek veya iki kısa cümle, 12-18 kelime)
            gerçek hipodrom TV yayını tadında Türkçe bir start anonsu yaz.
            Sadece spikerin okuyacağı metni döndür; tırnak, emoji veya başlık ekleme.
            Hipodrom: $hippodromeName | Koşu: ${race.raceNo}. Koşu, ${race.distanceMeters} metre ${race.surface.labelTr}
            Oyuncu Atı: ${playerMount.name} (Kulvar ${playerMount.startBox}, Jokey $expandedJockey, $favRankText)
        """.trimIndent()

        val script = generateScript(scriptPrompt, "AI start anonsu metni boş döndü.")
        val generated = synthesizeTurkishBroadcast(
            directorCue = "Speak excitedly and crisply in Turkish like a live horse-race starting gate announcer right as the gates slam open",
            script = script,
            emptyError = "Gemini TTS start ses verisi döndürmedi."
        )
        gateAudioCache[cacheKey] = generated
        return generated
    }

    suspend fun generateMidRaceCallAudio(
        race: Race,
        snapshot: SimulationSnapshot
    ): AiGeneratedAudio {
        val leader = snapshot.horses.first()
        val p = snapshot.playerHorse
        val lJockey = SoundEngine.expandJockeyDisplayName(leader.runner.jockeyName)
        val windNote = if (snapshot.windSpeedMps >= 3.0f) {
            "Rüzgar ${snapshot.windSpeedMps.toInt()} m/s esiyor."
        } else ""
        val playerNote = if (p.runner.compoundId == leader.runner.compoundId) {
            "${p.runner.name} önde tempoyu belirliyor"
        } else {
            "${p.runner.name} ${p.rank}. sırada ${if (p.isDrafting) "rüzgar tünelinde" else "takipte"}"
        }
        val prompt = """
            Sen canlı TV at yarışı spikerisin. Yarışın orta bölümündeyiz, atlar karşı düzlükte ve taktik savaşı sürüyor!
            1 kısa, doğal Türkçe cümle (11-16 kelime) yaz. Sadece spikerin okuyacağı metni döndür, tırnak veya emoji ekleme.
            Koşu: ${race.distanceMeters}m ${race.surface.labelTr} (${snapshot.trackCondition.name})
            Lider: ${leader.runner.name} (Jokey $lJockey). $playerNote. $windNote
        """.trimIndent()

        val script = generateScript(prompt, "AI orta bölüm anonsu boş döndü.")
        return synthesizeTurkishBroadcast(
            directorCue = "Speak smoothly and dynamically in Turkish like a live horse-race commentator narrating the middle tactical pack",
            script = script,
            emptyError = "Gemini TTS orta bölüm sesi döndürmedi."
        )
    }

    suspend fun generateStretchCallAudio(
        race: Race,
        snapshot: SimulationSnapshot
    ): AiGeneratedAudio {
        val leader = snapshot.horses.first()
        val second = snapshot.horses.getOrNull(1)
        val p = snapshot.playerHorse
        val lJockey = SoundEngine.expandJockeyDisplayName(leader.runner.jockeyName)
        val gapM = second?.let { (leader.distanceMeters - it.distanceMeters).coerceAtLeast(0f) } ?: 0f
        val gapText = if (gapM < 1.2f) "burun buruna" else "${String.format(java.util.Locale.US, "%.1f", gapM / 2.4f)} boy farkla"
        val playerNote = if (p.runner.compoundId == leader.runner.compoundId) {
            "${p.runner.name} liderliği koruyor"
        } else {
            "${p.runner.name} ${p.rank}. sıradan hücumda"
        }

        val prompt = """
            Sen canlı TV at yarışı spikerisin. Atlar son 400 metre düzlüğüne girmek üzere ve heyecan zirvede!
            1 kısa, nefes kesici cümlelik (12-18 kelime) Türkçe son düzlük spiker çağrısı yaz.
            Sadece spikerin okuyacağı metni ver, emoji veya tırnak koyma.
            Koşu: ${race.distanceMeters}m ${race.surface.labelTr}
            Lider: ${leader.runner.name} (Jokey $lJockey), ikinciyle $gapText.
            Takip: $playerNote.
        """.trimIndent()

        val script = generateScript(prompt, "AI son düzlük anonsu boş döndü.")
        return synthesizeTurkishBroadcast(
            directorCue = "Speak with soaring excitement and authentic Turkish sports-broadcast cadence as horses enter the final home stretch",
            script = script,
            emptyError = "Gemini TTS son düzlük sesi döndürmedi."
        )
    }

    suspend fun generateFinishWireAudio(
        race: Race,
        snapshot: SimulationSnapshot
    ): AiGeneratedAudio {
        val winner = snapshot.horses.first()
        val second = snapshot.horses.getOrNull(1)
        val wJockey = SoundEngine.expandJockeyDisplayName(winner.runner.jockeyName)
        val marginSec = snapshot.photoMarginSeconds
        val closeNote = when {
            marginSec <= 0.08f -> "fotofinişte burun farkıyla"
            marginSec <= 0.25f -> "nefes kesen mücadelede baş farkıyla"
            else -> "net bir farkla"
        }
        val prompt = """
            Sen canlı TV at yarışı spikerisin. Ayna hattı geçiliyor!
            1 kısa, coşkulu cümlelik (10-16 kelime) Türkçe fotofiniş/bitiş anonsu yaz.
            Sadece spikerin okuyacağı metni ver, tırnak veya emoji ekleme.
            Önde bitiren: ${winner.runner.name} (Jokey $wJockey), ikinci ${second?.runner?.name ?: "rakibi"} önünde $closeNote.
        """.trimIndent()

        val script = generateScript(prompt, "AI bitiş anonsu boş döndü.")
        return synthesizeTurkishBroadcast(
            directorCue = "Deliver a thrilling, high-energy Turkish photo-finish race call as the winner crosses the wire",
            script = script,
            emptyError = "Gemini TTS bitiş sesi döndürmedi."
        )
    }

    suspend fun generatePostRaceVerdictAudio(
        race: Race,
        snapshot: SimulationSnapshot
    ): AiGeneratedAudio {
        val winner = snapshot.horses.first()
        val second = snapshot.horses.getOrNull(1)
        val p = snapshot.playerHorse
        val wJockey = SoundEngine.expandJockeyDisplayName(winner.runner.jockeyName)
        val pJockey = SoundEngine.expandJockeyDisplayName(p.runner.jockeyName)
        val marginStr = String.format(java.util.Locale.US, "%.2f", snapshot.photoMarginSeconds)
        val prompt = """
            Sen canlı TV at yarışı spikerisin. Koşu az önce bitti ve atlar yavaşlayıp soğuyor.
            Yarışın seyrini ve bitirişini özetleyen, 2 kısa cümlelik (18-26 kelime) profesyonel Türkçe değerlendirme yaz.
            Sadece spikerin okuyacağı metni ver, emoji veya madde işareti ekleme.
            Mesafe/Pist: ${race.distanceMeters}m ${race.surface.labelTr}
            Kazanan: ${winner.runner.name} (Jokey $wJockey)
            İkinci: ${second?.runner?.name ?: "-"} (Fark: $marginStr saniye)
            Oyuncu Atı: ${p.runner.name} ($pJockey) ${p.rank}. sırada bitirdi, tempo skoru %${snapshot.tempoScore}.
        """.trimIndent()

        val script = generateScript(prompt, "AI yarış sonu yorumu boş döndü.")
        return synthesizeTurkishBroadcast(
            directorCue = "Read smoothly and warmly in Turkish like a sports TV commentator wrapping up a horse race",
            script = script,
            emptyError = "Gemini TTS yarış sonu sesi döndürmedi."
        )
    }
}
