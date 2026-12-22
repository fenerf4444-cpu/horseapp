package com.example.data

import com.example.domain.DataProvenance
import com.example.domain.Hippodrome
import com.example.domain.HorseBreed
import com.example.domain.OfficialRaceResult
import com.example.domain.OfficialResultEntry
import com.example.domain.Race
import com.example.domain.Runner
import com.example.domain.SurfaceType
import com.example.domain.TrackCondition
import com.example.scoring.HorseScoringEngine
import org.json.JSONArray
import org.json.JSONObject

object TjkSchemaNormalizer {

    fun parseDailyHippodromes(
        jsonString: String,
        programDate: String,
        provenance: DataProvenance
    ): List<Hippodrome> {
        val trimmed = jsonString.trim()
        if (trimmed.isEmpty()) return emptyList()

        val rootArray: JSONArray = when {
            trimmed.startsWith("[") -> JSONArray(trimmed)
            trimmed.startsWith("{") -> {
                val obj = JSONObject(trimmed)
                obj.optJSONArray("yarislar")
                    ?: obj.optJSONArray("YARISLAR")
                    ?: obj.optJSONArray("hipodromlar")
                    ?: obj.optJSONArray("data")
                    ?: JSONArray()
            }
            else -> return emptyList()
        }

        val list = mutableListOf<Hippodrome>()
        for (i in 0 until rootArray.length()) {
            val obj = rootArray.optJSONObject(i) ?: continue
            val key = firstNonBlank(obj, "KEY", "KOD", "HIPODROM_KOD", "key", "kod") ?: continue
            val ad = firstNonBlank(obj, "AD", "YER", "HIPODROM", "ad", "yer") ?: key
            val city = firstNonBlank(obj, "SEHIR", "IL", "YER", "sehir") ?: ad
            val isNight = obj.optBoolean("GECE", false) ||
                obj.optString("GECE", "").equals("1", true) ||
                obj.optString("GECE", "").equals("true", true) ||
                ad.contains("Gece", ignoreCase = true)

            val profile = RacecourseCatalog.resolveProfile(key, ad)
            val raceCount = obj.optInt("KOSU_SAYISI", 0)
            val firstTime = firstNonBlank(obj, "ILK_KOSU_SAATI", "SAAT", "saat") ?: "--:--"

            list.add(
                Hippodrome(
                    key = key,
                    name = ad,
                    city = city,
                    isNightRace = isNight,
                    programDate = programDate,
                    raceCount = raceCount,
                    firstRaceTime = firstTime,
                    surfacesSummary = emptyList(),
                    profile = profile,
                    races = emptyList(),
                    provenance = provenance
                )
            )
        }
        return list.distinctBy { it.key }
    }

    fun parseHippodromeProgram(
        jsonString: String,
        hippodrome: Hippodrome,
        agfJson: String?,
        provenance: DataProvenance
    ): Hippodrome {
        val root = JSONObject(jsonString)
        val agfLookup = parseAgfLookup(agfJson)
        val raceArray = root.optJSONArray("kosular")
            ?: root.optJSONArray("KOSULAR")
            ?: root.optJSONArray("races")
            ?: JSONArray()

        val races = mutableListOf<Race>()
        for (i in 0 until raceArray.length()) {
            val rObj = raceArray.optJSONObject(i) ?: continue
            val raceNo = rObj.optInt("NO", rObj.optInt("KOSU_NO", i + 1))
            val timeText = firstNonBlank(rObj, "SAAT", "saat") ?: "--:--"
            val distance = parseIntLoose(firstNonBlank(rObj, "MESAFE", "mesafe")) ?: 1400
            val pistStr = firstNonBlank(rObj, "PISTADI_TR", "PIST", "PISTADI", "pist") ?: ""
            val surface = parseSurface(pistStr)
            val cinsStr = firstNonBlank(rObj, "CINSDETAY_TR", "CINS", "IRK", "cins") ?: ""
            val groupStr = firstNonBlank(rObj, "GRUP_TR", "GRUPKISA", "GRUP", "grup") ?: "Koşu"
            val condStr = firstNonBlank(rObj, "BILGI_TR", "SART", "KOSU_ADI", "ACIKLAMA", "aciklama") ?: cinsStr
            val breed = parseBreed("$cinsStr $condStr $groupStr")
            val statusStr = firstNonBlank(rObj, "DURUM", "STATUS", "durum") ?: "Programda"
            val prizeStr = firstNonBlank(rObj, "IKRAMIYE", "TOPLAM_IKRAMIYE", "ikramiye")
            val trackCondStr = firstNonBlank(rObj, "PIST_DURUMU", "HAVA", "pistDurumu")
            val trackCond = parseTrackCondition(trackCondStr)
            val eidSec = parseEidToSeconds(firstNonBlank(rObj, "EID", "E_I_D", "EN_IYI_DERECE"))

            val runnersArr = rObj.optJSONArray("atlar")
                ?: rObj.optJSONArray("ATLAR")
                ?: rObj.optJSONArray("runners")
                ?: JSONArray()

            val seenIds = mutableSetOf<String>()
            val runners = mutableListOf<Runner>()
            for (j in 0 until runnersArr.length()) {
                val aObj = runnersArr.optJSONObject(j) ?: continue
                val no = aObj.optInt("NO", aObj.optInt("START_NO", j + 1))
                val name = firstNonBlank(aObj, "AD", "ATADI", "ad") ?: continue
                val normalizedName = name.uppercase().replace(Regex("\\s+"), "_")
                val compoundId = "${hippodrome.programDate}_${hippodrome.key}_R${raceNo}_N${no}_$normalizedName"
                if (!seenIds.add(compoundId)) continue

                val ageText = firstNonBlank(aObj, "YAS", "yas") ?: ""
                val ageYears = Regex("""\d+""").find(ageText)?.value?.toIntOrNull()
                val startBox = aObj.optInt("START", aObj.optInt("KULVAR", no))
                val jockeyName = firstNonBlank(aObj, "JOKEYADI", "JOKEY", "jokey") ?: "Bilinmiyor"
                val trainerName = firstNonBlank(aObj, "ANTRENORADI", "ANTRENOR", "antrenor") ?: "Bilinmiyor"
                val ownerRaw = firstNonBlank(aObj, "SAHIPADI", "SAHIP", "sahip") ?: trainerName
                val ekuriGroup = parseIntLoose(firstNonBlank(aObj, "EKURI", "EKURI_NO", "ekuri"))
                val tackRaw = firstNonBlank(aObj, "TAKI", "TAKILAR", "APARAT") ?: ""
                val tackCodes = tackRaw.split(Regex("[\\s,]+")).filter { it.isNotBlank() }

                val weightKg = parseFloatLoose(firstNonBlank(aObj, "KILO", "KG", "kilo"))
                val hp = parseIntLoose(firstNonBlank(aObj, "HANDIKAP", "HP", "hp"))
                val kgs = parseIntLoose(firstNonBlank(aObj, "KGS", "ARA", "GUN", "kgs"))
                val son6 = firstNonBlank(aObj, "SON6", "son6") ?: ""
                val son20 = firstNonBlank(aObj, "SON20", "son20") ?: ""

                val agfInfo = agfLookup[raceNo to no]
                val agfPct = parseFloatLoose(firstNonBlank(aObj, "AGF1", "AGF", "agf")) ?: agfInfo?.first
                val agfOrder = parseIntLoose(firstNonBlank(aObj, "AGFSIRA1", "AGF_SIRA")) ?: agfInfo?.second
                val ganyan = parseFloatLoose(firstNonBlank(aObj, "GANYAN", "ORAN", "ganyan"))
                val officialRating = parseFloatLoose(firstNonBlank(aObj, "PUAN", "RATING", "PERFORMANS"))
                val forma = firstNonBlank(aObj, "FORMA", "forma") ?: ""

                val kosmazFlag = aObj.optBoolean("KOSMAZ", false) ||
                    aObj.optString("KOSMAZ", "").equals("1", true) ||
                    aObj.optString("KOSMAZ", "").equals("true", true) ||
                    aObj.optString("DURUM", "").contains("Çıkarıldı", true) ||
                    aObj.optString("DURUM", "").contains("Koşmaz", true)

                val scratchReason = if (kosmazFlag) {
                    firstNonBlank(aObj, "DURUM", "KOSMAZ_NEDEN") ?: "Koşmuyor / Çıkarıldı"
                } else null

                val tempRunner = Runner(
                    compoundId = compoundId,
                    no = no,
                    name = name,
                    ageText = ageText,
                    ageYears = ageYears,
                    coat = SilkParser.parseCoat(ageText, no, name),
                    startBox = startBox,
                    jockeyName = jockeyName,
                    trainerName = trainerName,
                    ownerRaw = ownerRaw,
                    ekuriGroup = ekuriGroup,
                    tackCodes = tackCodes,
                    weightKg = weightKg,
                    handicapPoints = hp,
                    kgsDays = kgs,
                    last6Text = son6,
                    last20Text = son20,
                    agfPercent = agfPct,
                    agfOrder = agfOrder,
                    ganyanOdds = ganyan,
                    officialRating = officialRating,
                    formaText = forma,
                    silk = SilkParser.parseSilk(forma, no, ownerRaw, ekuriGroup),
                    isScratched = kosmazFlag,
                    scratchReason = scratchReason,
                    style = com.example.domain.RaceStyle.ORTA
                )
                val inferredStyle = HorseScoringEngine.inferRaceStyle(
                    runner = tempRunner,
                    distanceMeters = distance,
                    surface = surface,
                    fieldSize = runnersArr.length().coerceAtLeast(4)
                )
                runners.add(
                    tempRunner.copy(
                        style = inferredStyle,
                        abilities = HorseScoringEngine.deriveAbilities(
                            runner = tempRunner,
                            style = inferredStyle,
                            distanceMeters = distance,
                            surface = surface
                        )
                    )
                )
            }

            val rawRace = Race(
                id = "${hippodrome.programDate}_${hippodrome.key}_R$raceNo",
                raceNo = raceNo,
                timeText = timeText,
                distanceMeters = distance,
                surface = surface,
                trackCondition = trackCond,
                breed = breed,
                groupText = groupStr,
                conditionText = condStr,
                statusText = statusStr,
                prizeText = prizeStr,
                trackConditionText = trackCondStr,
                eidSeconds = eidSec,
                runners = runners,
                provenance = provenance
            )
            races.add(HorseScoringEngine.scoreRace(rawRace))
        }

        val surfaces = races.map { it.surface }.filter { it != SurfaceType.UNKNOWN }.distinct()
        val firstTime = races.firstOrNull()?.timeText ?: hippodrome.firstRaceTime

        return hippodrome.copy(
            raceCount = if (races.isNotEmpty()) races.size else hippodrome.raceCount,
            firstRaceTime = firstTime,
            surfacesSummary = surfaces,
            races = races,
            provenance = provenance
        )
    }

    fun parseOfficialResults(
        jsonString: String,
        raceNo: Int,
        provenance: DataProvenance
    ): OfficialRaceResult? {
        val root = JSONObject(jsonString)
        val racesArr = root.optJSONArray("kosular") ?: root.optJSONArray("KOSULAR") ?: return null
        for (i in 0 until racesArr.length()) {
            val rObj = racesArr.optJSONObject(i) ?: continue
            val rNo = rObj.optInt("NO", rObj.optInt("KOSU_NO", -1))
            if (rNo != raceNo) continue
            val atlar = rObj.optJSONArray("atlar") ?: rObj.optJSONArray("ATLAR") ?: continue
            val entries = mutableListOf<OfficialResultEntry>()
            for (j in 0 until atlar.length()) {
                val aObj = atlar.optJSONObject(j) ?: continue
                val pos = parseIntLoose(firstNonBlank(aObj, "SONUC", "DERECE_SIRA", "SIRA")) ?: continue
                if (pos <= 0) continue
                entries.add(
                    OfficialResultEntry(
                        position = pos,
                        horseNo = aObj.optInt("NO", j + 1),
                        horseName = firstNonBlank(aObj, "AD", "ATADI") ?: "At #${j + 1}",
                        jockeyName = firstNonBlank(aObj, "JOKEYADI", "JOKEY") ?: "-",
                        finishTimeText = firstNonBlank(aObj, "DERECE", "SURE") ?: "-",
                        marginText = firstNonBlank(aObj, "FARK", "GECIS_FARK") ?: "-",
                        ganyanText = firstNonBlank(aObj, "GANYAN")
                    )
                )
            }
            if (entries.isNotEmpty()) {
                return OfficialRaceResult(
                    raceNo = raceNo,
                    entries = entries.sortedBy { it.position },
                    provenance = provenance
                )
            }
        }
        return null
    }

    private fun parseAgfLookup(agfJson: String?): Map<Pair<Int, Int>, Pair<Float, Int?>> {
        if (agfJson.isNullOrBlank()) return emptyMap()
        return try {
            val map = mutableMapOf<Pair<Int, Int>, Pair<Float, Int?>>()
            val root = JSONObject(agfJson)
            val arr = root.optJSONArray("kosular") ?: root.optJSONArray("agf") ?: JSONArray()
            for (i in 0 until arr.length()) {
                val kObj = arr.optJSONObject(i) ?: continue
                val rNo = kObj.optInt("NO", kObj.optInt("KOSU_NO", i + 1))
                val runners = kObj.optJSONArray("atlar") ?: kObj.optJSONArray("AGF") ?: continue
                for (j in 0 until runners.length()) {
                    val aObj = runners.optJSONObject(j) ?: continue
                    val hNo = aObj.optInt("NO", aObj.optInt("AT_NO", -1))
                    val pct = parseFloatLoose(firstNonBlank(aObj, "AGF1", "ORAN", "YUZDE"))
                    val order = parseIntLoose(firstNonBlank(aObj, "SIRA", "AGFSIRA1"))
                    if (hNo > 0 && pct != null) {
                        map[rNo to hNo] = pct to order
                    }
                }
            }
            map
        } catch (_: Exception) {
            emptyMap()
        }
    }

    fun parseSurface(text: String): SurfaceType {
        val lower = text.lowercase()
        return when {
            lower.contains("çim") || lower.contains("cim") -> SurfaceType.CIM
            lower.contains("sentetik") -> SurfaceType.SENTETIK
            lower.contains("kum") -> SurfaceType.KUM
            else -> SurfaceType.UNKNOWN
        }
    }

    fun parseTrackCondition(text: String?): TrackCondition {
        val lower = text?.lowercase().orEmpty()
        return when {
            lower.contains("ağır") || lower.contains("agir") || lower.contains("çamur") -> TrackCondition.AGIR
            lower.contains("yumuşak") || lower.contains("yumusak") -> TrackCondition.YUMUSAK
            lower.contains("nemli") || lower.contains("ıslak") || lower.contains("islak") || lower.contains("yağmur") -> TrackCondition.NEMLI
            else -> TrackCondition.IYI
        }
    }

    fun parseBreed(text: String): HorseBreed {
        val lower = text.lowercase()
        return when {
            lower.contains("arap") -> HorseBreed.ARAP
            lower.contains("ingiliz") || lower.contains("i̇ngiliz") || lower.contains("thoroughbred") -> HorseBreed.INGILIZ
            else -> HorseBreed.UNKNOWN
        }
    }

    private fun parseEidToSeconds(text: String?): Float? {
        if (text.isNullOrBlank()) return null
        val m = Regex("""(\d+)\.(\d{2})\.(\d{2})""").find(text) ?: return null
        val min = m.groupValues[1].toIntOrNull() ?: return null
        val sec = m.groupValues[2].toIntOrNull() ?: return null
        val cs = m.groupValues[3].toIntOrNull() ?: return null
        return min * 60f + sec + cs / 100f
    }

    private fun firstNonBlank(obj: JSONObject, vararg keys: String): String? {
        for (k in keys) {
            if (obj.has(k) && !obj.isNull(k)) {
                val v = obj.optString(k, "").trim()
                if (v.isNotEmpty() && !v.equals("null", true)) return v
            }
        }
        return null
    }

    private fun parseIntLoose(str: String?): Int? {
        if (str.isNullOrBlank()) return null
        return Regex("""-?\d+""").find(str.replace(".", ""))?.value?.toIntOrNull()
    }

    private fun parseFloatLoose(str: String?): Float? {
        if (str.isNullOrBlank()) return null
        val cleaned = str.replace(",", ".").replace("%", "").trim()
        return Regex("""-?\d+(\.\d+)?""").find(cleaned)?.value?.toFloatOrNull()
    }
}
