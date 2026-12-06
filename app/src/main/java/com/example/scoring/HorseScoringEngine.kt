package com.example.scoring

import com.example.domain.HorseBreed
import com.example.domain.HorsePowerBreakdown
import com.example.domain.ModelConfidence
import com.example.domain.Race
import com.example.domain.RaceStyle
import com.example.domain.RiskTier
import com.example.domain.Runner
import com.example.domain.SurfaceType
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.sqrt

/**
 * 14-factor horse power scoring and calibrated probability engine.
 */
object HorseScoringEngine {

    val PRIOR_WEIGHTS = mapOf(
        "hp" to 0.30f,
        "form" to 0.45f,
        "win6" to 0.20f,
        "top3_6" to 0.15f,
        "trend" to 0.10f,
        "kilo" to -0.10f,
        "kgs" to -0.15f,
        "gate" to -0.05f,
        "age" to -0.05f,
        "s20" to 0.00f, // Per v4 C-4: Son 20 weight 0 until empirically verified
        "surf" to 0.10f,
        "rating" to 0.40f,
        "jock" to 0.15f,
        "trn" to 0.10f
    )

    private data class RawFeatures(
        val hp: Float?,
        val form: Float?,
        val win6: Float?,
        val top3_6: Float?,
        val trend: Float?,
        val kilo: Float?,
        val kgsPenalty: Float?,
        val gatePenalty: Float?,
        val agePenalty: Float?,
        val s20: Float?,
        val surf: Float?,
        val rating: Float?,
        val jock: Float?,
        val trn: Float?,
        val knownCount: Int,
        val missingReasons: List<String>
    )

    fun scoreRace(race: Race): Race {
        val active = race.activeRunners
        if (active.isEmpty()) return race

        val rawMap = active.associate { runner ->
            runner.compoundId to extractRawFeatures(runner, race)
        }

        val keys = PRIOR_WEIGHTS.keys.toList()
        val zScoresByRunner = active.associate { it.compoundId to mutableMapOf<String, Float>() }

        for (key in keys) {
            val values = active.mapNotNull { r -> getFeatureVal(rawMap.getValue(r.compoundId), key) }
            val median = computeMedian(values)
            val scale = computeRobustScale(values, median)
            for (r in active) {
                val rawVal = getFeatureVal(rawMap.getValue(r.compoundId), key)
                val z = if (rawVal == null || scale <= 1e-4f) {
                    0f
                } else {
                    ((rawVal - median) / scale).coerceIn(-2.5f, 2.5f)
                }
                zScoresByRunner.getValue(r.compoundId)[key] = z
            }
        }

        val linearScores = mutableMapOf<String, Float>()
        for (r in active) {
            val zs = zScoresByRunner.getValue(r.compoundId)
            var sum = 0f
            for ((k, w) in PRIOR_WEIGHTS) {
                sum += w * (zs[k] ?: 0f)
            }
            linearScores[r.compoundId] = sum
        }

        val temperature = (0.75f + active.size * 0.02f).coerceIn(0.80f, 1.15f)
        val maxLogit = linearScores.values.maxOrNull() ?: 0f
        val expMap = active.associate { r ->
            r.compoundId to exp(((linearScores.getValue(r.compoundId) - maxLogit) / temperature).toDouble()).toFloat()
        }
        val expSum = expMap.values.sum().coerceAtLeast(1e-6f)
        val pModelMap = active.associate { r ->
            r.compoundId to (expMap.getValue(r.compoundId) / expSum)
        }

        val pMarketMap = computeMarketProbabilities(active)

        val rawBlended = active.associate { r ->
            val rawFeat = rawMap.getValue(r.compoundId)
            val dataConf = (rawFeat.knownCount / 14f).coerceIn(0.25f, 1.0f)
            val pM = pModelMap.getValue(r.compoundId)
            val pMkt = pMarketMap[r.compoundId]
            val blended = if (pMkt != null) {
                val marketWeight = (0.30f * (1.15f - 0.30f * dataConf)).coerceIn(0.20f, 0.38f)
                (1f - marketWeight) * pM + marketWeight * pMkt
            } else {
                pM
            }
            r.compoundId to max(blended, 0.004f)
        }
        val blendSum = rawBlended.values.sum().coerceAtLeast(1e-6f)
        val pFinalMap = rawBlended.mapValues { it.value / blendSum }

        val sortedProbs = pFinalMap.values.sortedDescending()
        val favThreshold = sortedProbs.getOrElse(1) { sortedProbs.firstOrNull() ?: 0.2f }
        val favoriteRanks = active.sortedWith(
            compareByDescending<Runner> { pFinalMap.getValue(it.compoundId) }
                .thenByDescending { linearScores.getValue(it.compoundId) }
                .thenBy { it.agfOrder ?: Int.MAX_VALUE }
                .thenBy { it.no }
        ).mapIndexed { index, r -> r.compoundId to (index + 1) }.toMap()

        val updatedRunners = race.runners.map { runner ->
            if (runner.isScratched) {
                runner.copy(scoring = null)
            } else {
                val lin = linearScores.getValue(runner.compoundId)
                val powerScore = (100f / (1f + exp((-1.05f * lin).toDouble()).toFloat()))
                    .roundToInt()
                    .coerceIn(18, 97)
                val pModel = pModelMap.getValue(runner.compoundId)
                val pMarket = pMarketMap[runner.compoundId]
                val pFinal = pFinalMap.getValue(runner.compoundId)
                val favRank = favoriteRanks.getValue(runner.compoundId)
                val rawFeat = rawMap.getValue(runner.compoundId)
                val zs = zScoresByRunner.getValue(runner.compoundId)

                val confidence = when {
                    rawFeat.knownCount >= 10 -> ModelConfidence.YUKSEK
                    rawFeat.knownCount >= 6 -> ModelConfidence.ORTA
                    else -> ModelConfidence.DUSUK
                }

                // Volatility higher when data sparse or recent form erratic
                val ranks = parseLast6Ranks(runner.last6Text)
                val rankSpread = if (ranks.size >= 2) {
                    (ranks.max() - ranks.min()) / 10f
                } else 0.55f
                val volatility = ((1f - (rawFeat.knownCount / 14f)) * 0.55f + rankSpread * 0.45f)
                    .coerceIn(0.15f, 0.95f)

                val riskTier = when {
                    favRank == 1 || (pFinal >= favThreshold && pFinal >= 0.16f) -> RiskTier.FAVORI
                    pFinal < 0.085f -> RiskTier.SURPRIZ
                    else -> RiskTier.DENGELI
                }

                val contribs = PRIOR_WEIGHTS.mapValues { (k, w) -> w * (zs[k] ?: 0f) }
                val explanation = buildExplanation(runner, race, contribs, rawFeat.missingReasons)

                runner.copy(
                    scoring = HorsePowerBreakdown(
                        powerScore = powerScore,
                        modelProbability = pModel,
                        marketProbability = pMarket,
                        finalProbability = pFinal,
                        favoriteRank = favRank,
                        volatility = volatility,
                        confidence = confidence,
                        riskTier = riskTier,
                        featureContributions = contribs,
                        topStrengthsTr = explanation.first,
                        mainRiskTr = explanation.second,
                        coachAdviceTr = explanation.third
                    )
                )
            }
        }

        return race.copy(runners = updatedRunners)
    }

    fun parseLast6Ranks(son6: String): List<Int> {
        val ranks = mutableListOf<Int>()
        for (ch in son6.trim()) {
            when {
                ch in '1'..'9' -> ranks.add(ch - '0')
                ch == '0' -> ranks.add(11)
                ch.equals('D', true) || ch.equals('T', true) -> ranks.add(12)
            }
        }
        return ranks.takeLast(6)
    }

    fun inferRaceStyle(runner: Runner): RaceStyle {
        val ranks = parseLast6Ranks(runner.last6Text)
        val avgRank = if (ranks.isNotEmpty()) ranks.average().toFloat() else 5.5f
        return when {
            runner.startBox <= 2 && avgRank <= 3.5f -> RaceStyle.KACAK
            runner.startBox <= 4 && avgRank <= 4.5f -> RaceStyle.ON_GRUP
            avgRank >= 6.5f -> RaceStyle.SURATLI_KAPANIS
            runner.startBox >= 7 -> RaceStyle.BEKLEME
            else -> RaceStyle.ORTA
        }
    }

    private fun extractRawFeatures(runner: Runner, race: Race): RawFeatures {
        val missing = mutableListOf<String>()
        var known = 0

        val hpVal = runner.handicapPoints?.toFloat()?.also { known++ }
            ?: run { missing.add("HP verisi yok"); null }

        val ranks = parseLast6Ranks(runner.last6Text)
        val formVal: Float?
        val win6Val: Float?
        val top3Val: Float?
        val trendVal: Float?

        if (ranks.isNotEmpty()) {
            known += 4
            var weightedSum = 0f
            var weightTotal = 0f
            ranks.forEachIndexed { idx, rank ->
                val recencyW = 0.65f + (idx.toFloat() / max(1, ranks.size - 1)) * 0.70f
                val perf = ((12f - rank.coerceIn(1, 12)) / 11f)
                weightedSum += perf * recencyW
                weightTotal += recencyW
            }
            formVal = weightedSum / max(0.01f, weightTotal)
            win6Val = ranks.count { it == 1 }.toFloat() / ranks.size
            top3Val = ranks.count { it in 1..3 }.toFloat() / ranks.size
            trendVal = if (ranks.size >= 3) {
                val earlyAvg = ranks.take(ranks.size / 2).average().toFloat()
                val recentAvg = ranks.takeLast((ranks.size + 1) / 2).average().toFloat()
                ((earlyAvg - recentAvg) / 5f).coerceIn(-1f, 1f)
            } else 0f
        } else {
            missing.add("Son 6 koşu geçmişi yok")
            formVal = null; win6Val = null; top3Val = null; trendVal = null
        }

        val kiloVal = runner.weightKg?.also { known++ }
            ?: run { missing.add("Sıklet bilgisi yok"); null }

        val kgsPen = runner.kgsDays?.let { days ->
            known++
            when {
                days < 7 -> 1.4f
                days in 14..35 -> 0.1f
                days > 90 -> 1.6f
                days > 55 -> 0.8f
                else -> 0.35f
            }
        } ?: run { missing.add("KGS ara gün bilgisi yok"); null }

        val fieldSize = max(4, race.activeRunners.size)
        val gatePen = if (runner.startBox > 0) {
            known++
            val ratio = (runner.startBox - 1).toFloat() / max(1, fieldSize - 1)
            val distFactor = if (race.distanceMeters <= 1400) 1.25f else 0.85f
            ratio * distFactor
        } else {
            missing.add("Start kulvarı yok"); null
        }

        val agePen = runner.ageYears?.let { age ->
            known++
            when (race.breed) {
                HorseBreed.ARAP -> when (age) {
                    in 4..6 -> 0.0f
                    3 -> 0.6f
                    else -> 0.7f
                }
                HorseBreed.INGILIZ, HorseBreed.UNKNOWN -> when (age) {
                    in 3..5 -> 0.0f
                    2 -> 0.8f
                    else -> 0.65f
                }
            }
        } ?: run { missing.add("Yaş bilgisi yok"); null }

        val s20Val = runner.last20Text.trim().toFloatOrNull()?.also { known++ }

        val surfVal = if (race.surface != SurfaceType.UNKNOWN && ranks.isNotEmpty()) {
            known++
            (formVal ?: 0.5f) * (if (race.surface == SurfaceType.CIM) 1.02f else 0.98f)
        } else null

        val ratingVal = runner.officialRating?.also { known++ }

        val jockVal = if (runner.jockeyName.isNotBlank() && !runner.jockeyName.equals("Bilinmiyor", true)) {
            null
        } else {
            missing.add("Jokey bilgisi eksik")
            null
        }

        return RawFeatures(
            hp = hpVal,
            form = formVal,
            win6 = win6Val,
            top3_6 = top3Val,
            trend = trendVal,
            kilo = kiloVal,
            kgsPenalty = kgsPen,
            gatePenalty = gatePen,
            agePenalty = agePen,
            s20 = s20Val,
            surf = surfVal,
            rating = ratingVal,
            jock = jockVal,
            trn = null,
            knownCount = known,
            missingReasons = missing
        )
    }

    private fun getFeatureVal(f: RawFeatures, key: String): Float? = when (key) {
        "hp" -> f.hp
        "form" -> f.form
        "win6" -> f.win6
        "top3_6" -> f.top3_6
        "trend" -> f.trend
        "kilo" -> f.kilo
        "kgs" -> f.kgsPenalty
        "gate" -> f.gatePenalty
        "age" -> f.agePenalty
        "s20" -> f.s20
        "surf" -> f.surf
        "rating" -> f.rating
        "jock" -> f.jock
        "trn" -> f.trn
        else -> null
    }

    private fun computeMarketProbabilities(active: List<Runner>): Map<String, Float> {
        val agfRunners = active.mapNotNull { r -> r.agfPercent?.takeIf { it > 0f }?.let { r.compoundId to it } }
        if (agfRunners.size >= active.size / 2 && agfRunners.isNotEmpty()) {
            val sum = agfRunners.sumOf { it.second.toDouble() }.toFloat().coerceAtLeast(1f)
            return agfRunners.associate { it.first to (it.second / sum) }
        }
        val oddsRunners = active.mapNotNull { r -> r.ganyanOdds?.takeIf { it > 1.0f }?.let { r.compoundId to (1f / it) } }
        if (oddsRunners.size >= active.size / 2 && oddsRunners.isNotEmpty()) {
            val sum = oddsRunners.sumOf { it.second.toDouble() }.toFloat().coerceAtLeast(0.01f)
            return oddsRunners.associate { it.first to (it.second / sum) }
        }
        return emptyMap()
    }

    private fun computeMedian(values: List<Float>): Float {
        if (values.isEmpty()) return 0f
        val sorted = values.sorted()
        val mid = sorted.size / 2
        return if (sorted.size % 2 == 0) (sorted[mid - 1] + sorted[mid]) / 2f else sorted[mid]
    }

    private fun computeRobustScale(values: List<Float>, median: Float): Float {
        if (values.size < 2) return 0f
        val mean = values.average().toFloat()
        val variance = values.map { (it - mean) * (it - mean) }.average().toFloat()
        val std = sqrt(variance)
        val mad = computeMedian(values.map { kotlin.math.abs(it - median) }) * 1.4826f
        return max(mad, std * 0.85f)
    }

    private fun buildExplanation(
        runner: Runner,
        race: Race,
        contribs: Map<String, Float>,
        missingReasons: List<String>
    ): Triple<List<String>, String, String> {
        val labels = mapOf(
            "form" to "Son koşu formu",
            "hp" to "Handikap puanı (HP)",
            "win6" to "Son 6 galibiyet oranı",
            "top3_6" to "Tabela istikrarı",
            "trend" to "Yükselen form eğrisi",
            "rating" to "Resmi performans puanı",
            "surf" to "${race.surface.labelTr} pist uyumu",
            "kilo" to "Sıklet avantajı",
            "kgs" to "İdeal yarış arası (KGS)",
            "gate" to "İç start kulvarı",
            "age" to "Yaş olgunluğu"
        )

        val positive = contribs.entries
            .filter { it.value > 0.05f && labels.containsKey(it.key) }
            .sortedByDescending { it.value }
            .take(3)
            .map { labels.getValue(it.key) }
            .ifEmpty { listOf("Dengeli saha profili") }

        val worst = contribs.entries
            .filter { it.value < -0.05f && labels.containsKey(it.key) }
            .minByOrNull { it.value }

        val riskText = when {
            worst != null -> when (worst.key) {
                "kilo" -> "Yüksek sıklet (${runner.weightKg ?: "-"} kg) son düzlükte yorgunluk riski yaratabilir."
                "gate" -> "Dış kulvar (${runner.startBox}) ilk virajda ekstra mesafe ve enerji kaybı doğurabilir."
                "kgs" -> "Yarış arası (${runner.kgsDays ?: "-"} gün) ritim ve kondisyon belirsizliği taşıyor."
                "form" -> "Son koşu dereceleri dalgalı; istikrar beklenenin altında kalabilir."
                else -> "Bu mesafede rakiplere göre sınırlı tempo avantajı bulunuyor."
            }
            missingReasons.isNotEmpty() -> "${missingReasons.first()}; tahmin güveni sınırlı."
            else -> "Belirgin ek risk faktörü tespit edilmedi; trafik yönetimi belirleyici olacak."
        }

        val phaseHint = when (runner.style) {
            RaceStyle.KACAK -> "Startta iyi çıkıp ilk 400m'de iç kulvara yerleşerek tempoyu dikte et."
            RaceStyle.ON_GRUP -> "Liderin 1-2 boy arkasında yeşil bantta kalarak son viraja enerjik gir."
            RaceStyle.ORTA -> "Orta bölümde sıkışmamaya dikkat et; son 500m'de dış kulvara açıl."
            RaceStyle.BEKLEME -> "İlk yarıda staminayı koru, son 400m'de kamçı zamanlamasını bekle."
            RaceStyle.SURATLI_KAPANIS -> "İlk 800m'de acele etme; son viraj çıkışında açık koridor bulup sprint at."
        }

        return Triple(positive, riskText, phaseHint)
    }
}
