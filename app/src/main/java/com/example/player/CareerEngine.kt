package com.example.player

import com.example.data.local.CareerSaveDao
import com.example.data.local.CareerSaveEntity
import com.example.domain.Race
import com.example.domain.Runner
import com.example.domain.SurfaceType
import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.sqrt
import kotlin.random.Random

enum class LicenseLevel(
    val level: Int,
    val titleTr: String,
    val requiredWins: Int,
    val requiredXp: Int,
    val minPercentile: Int, // 0..100 (higher = stronger horse)
    val maxPercentile: Int,
    val groupAccessTr: String
) {
    CIRAK(1, "Çırak", 0, 0, 35, 65, "Handikap / Maiden / Şartlı"),
    STAJYER(2, "Stajyer", 3, 600, 25, 75, "Açık Yarışlar"),
    JOKEY(3, "Jokey", 10, 2000, 15, 85, "Grup 3"),
    USTA(4, "Usta", 25, 6000, 10, 92, "Grup 2"),
    SAMPIYON(5, "Şampiyon", 50, 15000, 0, 100, "Grup 1 & Tüm Binekler")
}

data class BadgeDef(
    val id: String,
    val titleTr: String,
    val descriptionTr: String,
    val ptsReward: Int
)

data class DailyQuestState(
    val id: String,
    val titleTr: String,
    val progress: Int,
    val target: Int,
    val ptsReward: Int,
    val xpReward: Int,
    val claimed: Boolean
)

data class StoryChapter(
    val id: Int,
    val titleTr: String,
    val subtitleTr: String,
    val mentorQuoteTr: String,
    val requiredLevel: Int
)

data class CareerCosmetic(
    val id: String,
    val titleTr: String,
    val categoryTr: String,
    val costPts: Int,
    val accentHex: Long
)

data class RaceSummaryRecord(
    val raceName: String,
    val horseName: String,
    val finishPos: Int,
    val fieldSize: Int,
    val earnedXp: Int,
    val earnedPts: Int,
    val tempoScore: Int,
    val wasManual: Boolean
)

data class CareerProfile(
    val xp: Int = 0,
    val pts: Int = 150,
    val totalRaces: Int = 0,
    val totalWins: Int = 0,
    val currentStreak: Int = 0,
    val bestStreak: Int = 0,
    val shieldAvailable: Boolean = false,
    val unlockedBadgeIds: Set<String> = emptySet(),
    val wonHippodromes: Set<String> = emptySet(),
    val surfacesRacedToday: Set<String> = emptySet(),
    val unlockedCosmeticIds: Set<String> = setOf("classic_saddle"),
    val equippedCosmeticId: String = "classic_saddle",
    val scoutingUnlocked: Boolean = false,
    val extraRerolls: Int = 0,
    val completedStoryIds: Set<Int> = emptySet(),
    val dailyQuests: List<DailyQuestState> = defaultDailyQuests(),
    val lastRaceSummary: RaceSummaryRecord? = null
) {
    val license: LicenseLevel
        get() = LicenseLevel.entries.lastOrNull {
            totalWins >= it.requiredWins && xp >= it.requiredXp
        } ?: LicenseLevel.CIRAK

    val nextLicense: LicenseLevel?
        get() = LicenseLevel.entries.firstOrNull { it.level == license.level + 1 }
}

fun defaultDailyQuests(): List<DailyQuestState> = listOf(
    DailyQuestState("q_races_3", "3 yarış tamamla", 0, 3, ptsReward = 80, xpReward = 60, claimed = false),
    DailyQuestState("q_tempo_80", "Tempo skorunu 80+ yap", 0, 1, ptsReward = 100, xpReward = 80, claimed = false),
    DailyQuestState("q_start_perf", "Mükemmel start çıkışı yakala", 0, 1, ptsReward = 60, xpReward = 50, claimed = false),
    DailyQuestState("q_underdog_top3", "Sürpriz atla (%10 altı) ilk 3'e gir", 0, 1, ptsReward = 140, xpReward = 120, claimed = false),
    DailyQuestState("q_two_surfaces", "2 farklı pist türünde yarış", 0, 2, ptsReward = 90, xpReward = 70, claimed = false)
)

data class MountEligibility(
    val runner: Runner,
    val powerPercentile: Int,
    val isUnlocked: Boolean,
    val lockReasonTr: String?
)

data class MountSelectionState(
    val candidates: List<MountEligibility>,
    val allField: List<MountEligibility>,
    val rerollsRemaining: Int,
    val usedRandomMount: Boolean,
    val selectedMount: MountEligibility?
)

data class RewardBreakdown(
    val placementXp: Int,
    val riskMultiplier: Float,
    val tempoMultiplier: Float,
    val surpriseBonusPct: Int,
    val randomMountBonusPct: Int,
    val streakMultiplier: Float,
    val totalXp: Int,
    val totalPts: Int,
    val newlyUnlockedBadges: List<BadgeDef>,
    val leveledUpTo: LicenseLevel?
)

object CareerCatalog {
    val badges = listOf(
        BadgeDef("agir_top", "Ağır Top", "Kazanma olasılığı %5'in altında bir atla yarış kazan.", 250),
        BadgeDef("surpriz_avcisi", "Sürpriz Avcısı", "Kazanma olasılığı %8'in altında bir atla 1. ol.", 180),
        BadgeDef("metronom", "Metronom", "Yarışın %90'ını yeşil tempo bandında geçir.", 150),
        BadgeDef("fotofinis_ustasi", "Fotofiniş Ustası", "0.15 saniyeden az farkla yarış kazan.", 160),
        BadgeDef("kapali_koridor", "Kapalı Koridor", "İçeride kapandıktan (boxed-in) sonra çıkıp kazan.", 175),
        BadgeDef("hat_trick", "Hat-trick", "Üst üste 3 yarış galibiyeti al.", 220),
        BadgeDef("hipodrom_gezgini", "Hipodrom Gezgini", "En az 2 farklı hipodromda galibiyet al.", 140),
        BadgeDef("usta_finis", "Usta Finiş", "Tek yarışta en az 2 mükemmel kamçı zamanlaması yap.", 130),
        BadgeDef("ai_karsi_usta", "AI'ya Karşı Usta", "Manuel sürüşle yarış kazan.", 120)
    )

    val stories = listOf(
        StoryChapter(
            id = 1,
            titleTr = "1. Gün: İlk Eyer",
            subtitleTr = "Çırak Jokey Lisansı",
            mentorQuoteTr = "Kurgusal Mentor Selim: \"Hızlı koşmak kolaydır evlat, asıl hüner doğru yerde nefes aldırmaktır. İlk 3 adayından dengeli bir binek seç.\"",
            requiredLevel = 1
        ),
        StoryChapter(
            id = 2,
            titleTr = "2. Bölüm: Viraj Ustası",
            subtitleTr = "Stajyer Jokey Yükselişi",
            mentorQuoteTr = "Kurgusal Mentor Selim: \"İç kulvar kestirmedir ama kapanırsan tuzaktır. Dışarıda boşluk gördüğünde tereddüt etme.\"",
            requiredLevel = 2
        ),
        StoryChapter(
            id = 3,
            titleTr = "3. Bölüm: Sürprizlerin Gecesi",
            subtitleTr = "Jokey Lisansı & Grup 3",
            mentorQuoteTr = "Kurgusal Mentor Selim: \"Herkes favoriyi izlerken sen tempoyu tut. Düşük ihtimalli at doğru elde fırtına koparır.\"",
            requiredLevel = 3
        ),
        StoryChapter(
            id = 4,
            titleTr = "4. Bölüm: Büyük Derbi Yolu",
            subtitleTr = "Usta & Şampiyon Hedefi",
            mentorQuoteTr = "Kurgusal Mentor Selim: \"Son 400 metre kalbinin değil, ritminin konuştuğu yerdir. Şimdi pist senindir.\"",
            requiredLevel = 4
        )
    )

    val cosmetics = listOf(
        CareerCosmetic("classic_saddle", "Klasik Yarış Eyeri", "Eyer & Çizme", 0, 0xFFF5C451),
        CareerCosmetic("gold_crest", "Altın Arma Eyeri", "Eyer & Kask Aksanı", 220, 0xFFFFD700),
        CareerCosmetic("cyan_aero", "Turkuaz Aero Kask", "Kask & Gözlük", 340, 0xFF38BDF8),
        CareerCosmetic("royal_crimson", "Derbi Bordo Şerit", "Eyer Örtü Çerçevesi", 480, 0xFFDC2626)
    )
}

object CareerEngine {

    fun computeEligibility(race: Race, license: LicenseLevel): List<MountEligibility> {
        val active = race.activeRunners
        if (active.isEmpty()) return emptyList()
        val sortedByPower = active.sortedBy { it.scoring?.powerScore ?: 50 }
        val maxIdx = max(1, sortedByPower.size - 1)

        return active.map { runner ->
            val rankIdx = sortedByPower.indexOfFirst { it.compoundId == runner.compoundId }.coerceAtLeast(0)
            val pct = ((rankIdx.toFloat() / maxIdx) * 100f).roundToInt()

            // Group lock check
            val groupUpper = race.groupText.uppercase()
            val requiredGroupLevel = when {
                groupUpper.contains("GRUP 1") || groupUpper.contains("G1") -> 5
                groupUpper.contains("GRUP 2") || groupUpper.contains("G2") -> 4
                groupUpper.contains("GRUP 3") || groupUpper.contains("G3") -> 3
                else -> 1
            }

            val unlocked = when {
                license.level >= 5 -> true
                license.level < requiredGroupLevel -> pct in license.minPercentile..license.maxPercentile && false
                else -> pct in license.minPercentile..license.maxPercentile
            }

            val reason = when {
                unlocked -> null
                license.level < requiredGroupLevel -> "Seviye $requiredGroupLevel gerekli (${race.groupText})"
                pct > license.maxPercentile -> "Güçlü favori — daha yüksek lisans gerekli"
                else -> "Bu binek üst veya alt lisans aralığında"
            }

            MountEligibility(
                runner = runner,
                powerPercentile = pct,
                isUnlocked = unlocked,
                lockReasonTr = reason
            )
        }
    }

    fun initialMountCandidates(
        eligibilities: List<MountEligibility>,
        extraRerolls: Int,
        seed: Long
    ): MountSelectionState {
        val unlocked = eligibilities.filter { it.isUnlocked }.ifEmpty { eligibilities }
        val shuffled = unlocked.shuffled(Random(seed))
        val picks = shuffled.take(3)
        return MountSelectionState(
            candidates = picks,
            allField = eligibilities,
            rerollsRemaining = 3 + extraRerolls.coerceAtLeast(0),
            usedRandomMount = false,
            selectedMount = picks.firstOrNull()
        )
    }

    fun rerollCandidates(
        current: MountSelectionState,
        seed: Long
    ): MountSelectionState {
        if (current.rerollsRemaining <= 0) {
            // Auto suggest mid-percentile eligible horse when rerolls exhausted
            val unlocked = current.allField.filter { it.isUnlocked }.ifEmpty { current.allField }
            val mid = unlocked.sortedBy { it.powerPercentile }.getOrNull(unlocked.size / 2)
            return current.copy(
                candidates = listOfNotNull(mid),
                selectedMount = mid,
                rerollsRemaining = 0
            )
        }
        val currentIds = current.candidates.map { it.runner.compoundId }.toSet()
        val unlocked = current.allField.filter { it.isUnlocked }.ifEmpty { current.allField }
        val fresh = unlocked.filter { it.runner.compoundId !in currentIds }.shuffled(Random(seed))
        val nextPicks = if (fresh.size >= 3) {
            fresh.take(3)
        } else {
            (fresh + unlocked.shuffled(Random(seed + 7))).distinctBy { it.runner.compoundId }.take(3)
        }
        return current.copy(
            candidates = nextPicks,
            rerollsRemaining = current.rerollsRemaining - 1,
            usedRandomMount = false,
            selectedMount = nextPicks.firstOrNull()
        )
    }

    fun pickRandomMount(current: MountSelectionState, seed: Long): MountSelectionState {
        val unlocked = current.allField.filter { it.isUnlocked }.ifEmpty { current.allField }
        val chosen = unlocked.randomOrNull(Random(seed)) ?: return current
        return current.copy(
            selectedMount = chosen,
            usedRandomMount = true
        )
    }

    /**
     * Exact XP & PTS calculation locked to pre-race win probability so mid-race actions cannot inflate odds.
     */
    fun calculateRewards(
        profile: CareerProfile,
        race: Race,
        hipKey: String,
        selectedRunner: Runner,
        finishPosition: Int,
        tempoScore: Int,
        greenBandRatio: Float,
        photoMarginSeconds: Float,
        wasBoxedInAndWon: Boolean,
        perfectWhipCount: Int,
        perfectStart: Boolean,
        usedRandomMount: Boolean,
        wasManualMode: Boolean
    ): Pair<CareerProfile, RewardBreakdown> {
        val placementXp = when (finishPosition) {
            1 -> 100
            2 -> 60
            3 -> 40
            4 -> 25
            5 -> 15
            else -> 5
        }
        val activeProbs = race.activeRunners.mapNotNull { it.scoring?.finalProbability }.sorted()
        val medianProb = if (activeProbs.isNotEmpty()) activeProbs[activeProbs.size / 2] else 0.12f
        val horseProb = (selectedRunner.scoring?.finalProbability ?: 0.12f).coerceIn(0.015f, 0.90f)

        val riskMult = (1f + 0.75f * sqrt(max(0f, medianProb - horseProb) / max(medianProb, 0.015f)))
            .coerceIn(1.0f, 1.8f)
        val tempoMult = 1.0f + ((tempoScore / 100f) * 0.25f).coerceIn(0f, 0.25f)
        val surpriseBonus = if (horseProb < 0.08f && finishPosition == 1) 0.50f else 0f
        val randomBonus = if (usedRandomMount) 0.15f else 0f
        val newStreak = when {
            finishPosition == 1 -> profile.currentStreak + 1
            profile.shieldAvailable && finishPosition <= 3 -> profile.currentStreak
            else -> 0
        }
        val streakMult = (1.0f + profile.currentStreak * 0.05f).coerceIn(1.0f, 1.5f)
        val modeFactor = if (wasManualMode) 1.0f else 0.75f

        val totalXp = (placementXp * riskMult * tempoMult * (1f + surpriseBonus + randomBonus) * streakMult * modeFactor)
            .roundToInt()
            .coerceAtLeast(5)

        val basePts = when (finishPosition) {
            1 -> 90
            2 -> 50
            3 -> 35
            else -> 15
        }
        var totalPts = (basePts * riskMult * (1f + surpriseBonus) * modeFactor).roundToInt() +
            (tempoScore / 5)

        val newBadges = mutableListOf<BadgeDef>()
        val unlockedIds = profile.unlockedBadgeIds.toMutableSet()

        fun checkBadge(id: String, condition: Boolean) {
            if (condition && unlockedIds.add(id)) {
                CareerCatalog.badges.find { it.id == id }?.let {
                    newBadges.add(it)
                    totalPts += it.ptsReward
                }
            }
        }

        val won = finishPosition == 1
        val newWonHips = if (won) profile.wonHippodromes + hipKey else profile.wonHippodromes
        checkBadge("agir_top", won && horseProb < 0.05f)
        checkBadge("surpriz_avcisi", won && horseProb < 0.08f)
        checkBadge("metronom", greenBandRatio >= 0.90f)
        checkBadge("fotofinis_ustasi", won && photoMarginSeconds in 0.001f..0.15f)
        checkBadge("kapali_koridor", won && wasBoxedInAndWon)
        checkBadge("hat_trick", newStreak >= 3)
        checkBadge("hipodrom_gezgini", newWonHips.size >= 2)
        checkBadge("usta_finis", perfectWhipCount >= 2)
        checkBadge("ai_karsi_usta", won && wasManualMode)

        val newSurfaces = profile.surfacesRacedToday + race.surface.name
        val updatedQuests = profile.dailyQuests.map { q ->
            val nextProg = when (q.id) {
                "q_races_3" -> (q.progress + 1).coerceAtMost(q.target)
                "q_tempo_80" -> if (tempoScore >= 80) 1 else q.progress
                "q_start_perf" -> if (perfectStart) 1 else q.progress
                "q_underdog_top3" -> if (horseProb < 0.10f && finishPosition <= 3) 1 else q.progress
                "q_two_surfaces" -> newSurfaces.size.coerceAtMost(q.target)
                else -> q.progress
            }
            q.copy(progress = nextProg)
        }

        val oldLicense = profile.license
        val nextProfile = profile.copy(
            xp = profile.xp + totalXp,
            pts = profile.pts + totalPts,
            totalRaces = profile.totalRaces + 1,
            totalWins = profile.totalWins + if (won) 1 else 0,
            currentStreak = newStreak,
            bestStreak = max(profile.bestStreak, newStreak),
            shieldAvailable = if (!won && profile.shieldAvailable && finishPosition <= 3) false else profile.shieldAvailable,
            unlockedBadgeIds = unlockedIds,
            wonHippodromes = newWonHips,
            surfacesRacedToday = newSurfaces,
            dailyQuests = updatedQuests,
            lastRaceSummary = RaceSummaryRecord(
                raceName = "${race.raceNo}. Koşu (${race.distanceMeters}m)",
                horseName = selectedRunner.name,
                finishPos = finishPosition,
                fieldSize = race.activeRunners.size,
                earnedXp = totalXp,
                earnedPts = totalPts,
                tempoScore = tempoScore,
                wasManual = wasManualMode
            )
        )
        val newLicense = nextProfile.license
        val leveledUp = if (newLicense.level > oldLicense.level) newLicense else null

        return nextProfile to RewardBreakdown(
            placementXp = placementXp,
            riskMultiplier = riskMult,
            tempoMultiplier = tempoMult,
            surpriseBonusPct = (surpriseBonus * 100).roundToInt(),
            randomMountBonusPct = (randomBonus * 100).roundToInt(),
            streakMultiplier = streakMult,
            totalXp = totalXp,
            totalPts = totalPts,
            newlyUnlockedBadges = newBadges,
            leveledUpTo = leveledUp
        )
    }
}

class CareerRepository(private val dao: CareerSaveDao) {

    suspend fun loadProfile(): CareerProfile {
        val row = dao.getSaveOnce() ?: return CareerProfile()
        return deserialize(row.jsonBlob) ?: CareerProfile()
    }

    suspend fun saveProfile(profile: CareerProfile) {
        dao.upsert(
            CareerSaveEntity(
                id = 1,
                schemaVersion = 1,
                jsonBlob = serialize(profile),
                updatedAtMillis = System.currentTimeMillis()
            )
        )
    }

    private fun serialize(p: CareerProfile): String {
        val obj = JSONObject()
        obj.put("xp", p.xp)
        obj.put("pts", p.pts)
        obj.put("totalRaces", p.totalRaces)
        obj.put("totalWins", p.totalWins)
        obj.put("currentStreak", p.currentStreak)
        obj.put("bestStreak", p.bestStreak)
        obj.put("shield", p.shieldAvailable)
        obj.put("badges", JSONArray(p.unlockedBadgeIds.toList()))
        obj.put("wonHips", JSONArray(p.wonHippodromes.toList()))
        obj.put("surfaces", JSONArray(p.surfacesRacedToday.toList()))
        obj.put("cosmetics", JSONArray(p.unlockedCosmeticIds.toList()))
        obj.put("equippedCosmetic", p.equippedCosmeticId)
        obj.put("scouting", p.scoutingUnlocked)
        obj.put("extraRerolls", p.extraRerolls)
        obj.put("stories", JSONArray(p.completedStoryIds.toList()))

        val qArr = JSONArray()
        for (q in p.dailyQuests) {
            qArr.put(
                JSONObject().apply {
                    put("id", q.id)
                    put("progress", q.progress)
                    put("claimed", q.claimed)
                }
            )
        }
        obj.put("quests", qArr)

        p.lastRaceSummary?.let { s ->
            obj.put("lastRace", JSONObject().apply {
                put("raceName", s.raceName)
                put("horseName", s.horseName)
                put("finishPos", s.finishPos)
                put("fieldSize", s.fieldSize)
                put("earnedXp", s.earnedXp)
                put("earnedPts", s.earnedPts)
                put("tempoScore", s.tempoScore)
                put("wasManual", s.wasManual)
            })
        }
        return obj.toString()
    }

    private fun deserialize(json: String): CareerProfile? = runCatching {
        val obj = JSONObject(json)
        fun strSet(key: String): Set<String> {
            val arr = obj.optJSONArray(key) ?: return emptySet()
            return (0 until arr.length()).mapNotNull { arr.optString(it) }.toSet()
        }
        fun intSet(key: String): Set<Int> {
            val arr = obj.optJSONArray(key) ?: return emptySet()
            return (0 until arr.length()).map { arr.optInt(it) }.toSet()
        }

        val questOverrides = mutableMapOf<String, Pair<Int, Boolean>>()
        val qArr = obj.optJSONArray("quests")
        if (qArr != null) {
            for (i in 0 until qArr.length()) {
                val q = qArr.optJSONObject(i) ?: continue
                questOverrides[q.optString("id")] = q.optInt("progress") to q.optBoolean("claimed")
            }
        }
        val quests = defaultDailyQuests().map { base ->
            val ov = questOverrides[base.id]
            if (ov != null) base.copy(progress = ov.first, claimed = ov.second) else base
        }

        val lastRace = obj.optJSONObject("lastRace")?.let { lr ->
            RaceSummaryRecord(
                raceName = lr.optString("raceName"),
                horseName = lr.optString("horseName"),
                finishPos = lr.optInt("finishPos"),
                fieldSize = lr.optInt("fieldSize"),
                earnedXp = lr.optInt("earnedXp"),
                earnedPts = lr.optInt("earnedPts"),
                tempoScore = lr.optInt("tempoScore"),
                wasManual = lr.optBoolean("wasManual", true)
            )
        }

        CareerProfile(
            xp = obj.optInt("xp", 0),
            pts = obj.optInt("pts", 150),
            totalRaces = obj.optInt("totalRaces", 0),
            totalWins = obj.optInt("totalWins", 0),
            currentStreak = obj.optInt("currentStreak", 0),
            bestStreak = obj.optInt("bestStreak", 0),
            shieldAvailable = obj.optBoolean("shield", false),
            unlockedBadgeIds = strSet("badges"),
            wonHippodromes = strSet("wonHips"),
            surfacesRacedToday = strSet("surfaces"),
            unlockedCosmeticIds = strSet("cosmetics").ifEmpty { setOf("classic_saddle") },
            equippedCosmeticId = obj.optString("equippedCosmetic", "classic_saddle"),
            scoutingUnlocked = obj.optBoolean("scouting", false),
            extraRerolls = obj.optInt("extraRerolls", 0),
            completedStoryIds = intSet("stories"),
            dailyQuests = quests,
            lastRaceSummary = lastRace
        )
    }.getOrNull()
}
