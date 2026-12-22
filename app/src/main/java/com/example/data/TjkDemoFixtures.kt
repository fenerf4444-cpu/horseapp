package com.example.data

import com.example.domain.DataProvenance
import com.example.domain.DataSourceStatus
import com.example.domain.Hippodrome
import com.example.domain.HorseBreed
import com.example.domain.Race
import com.example.domain.Runner
import com.example.domain.SurfaceType
import com.example.domain.TrackCondition
import com.example.scoring.HorseScoringEngine

/**
 * Explicit DEMO MODE race data (never mixed with live TJK data).
 * Includes stablemates (eküri), tack codes, and surface conditions for full v4 physics testing.
 */
object TjkDemoFixtures {

    fun buildDemoProgram(programDate: String): List<Hippodrome> {
        val now = System.currentTimeMillis()
        val provenance = DataProvenance(
            source = DataSourceStatus.DEMO,
            retrievedAtMillis = now,
            programDate = programDate,
            isStale = false,
            confidence = 1.0f,
            note = "Yapay Demo Programı — Gerçek TJK verisi değildir"
        )

        val veliefendi = Hippodrome(
            key = "ISTANBUL_DEMO",
            name = "İstanbul Veliefendi (Demo)",
            city = "İstanbul",
            isNightRace = false,
            programDate = programDate,
            raceCount = 3,
            firstRaceTime = "14:30",
            surfacesSummary = listOf(SurfaceType.CIM, SurfaceType.SENTETIK),
            profile = RacecourseCatalog.resolveProfile("VELIEFENDI", "İstanbul Veliefendi"),
            races = emptyList(),
            provenance = provenance
        ).let { hip ->
            hip.copy(
                races = listOf(
                    createDemoRace(
                        hip = hip,
                        raceNo = 1,
                        timeText = "14:30",
                        distance = 1600,
                        surface = SurfaceType.CIM,
                        trackCondition = TrackCondition.IYI,
                        breed = HorseBreed.INGILIZ,
                        groupText = "Grup 1 (Demo)",
                        condText = "3 ve Yukarı İngilizler • Çim 1600m • İyi Pist",
                        provenance = provenance,
                        specs = listOf(
                            DemoRunnerSpec(1, "GÖKBEY", "4y d a", 1, "A. Çelik", "M. Kaya", "B. Akarsu", 1, listOf("KG", "SK"), 58f, 94, 21, "1-2-1-1-3-1", 28f, 2.4f, "Kırmızı beyaz şeritli, beyaz yaka, kırmızı kasket"),
                            DemoRunnerSpec(2, "YILDIRIM HAN", "5y d a", 2, "H. Karataş", "S. Demir", "S. Demirci", null, listOf("KG", "DB"), 59f, 90, 18, "2-1-3-2-1-2", 22f, 3.1f, "Mavi beyaz yaka, mavi kasket"),
                            DemoRunnerSpec(3, "RÜZGAR KIZI", "4y a k", 3, "G. Kocakaya", "E. Aksoy", "E. Aksoy", null, emptyList(), 56.5f, 82, 24, "3-4-2-1-4-3", 14f, 5.2f, "Sarı siyah çapraz, sarı kasket"),
                            DemoRunnerSpec(4, "ANADOLU ATEŞİ", "4y yağız a", 4, "M. Kaya", "T. Arslan", "B. Akarsu", 1, emptyList(), 58f, 78, 16, "4-2-5-3-2-4", 11f, 6.8f, "Yeşil beyaz düz, yeşil kasket"),
                            DemoRunnerSpec(5, "BOĞAZİÇİ ESİNTİSİ", "3y y a", 5, "Ö. Yıldırım", "K. Şahin", "K. Şahin", null, emptyList(), 55f, 74, 28, "5-3-1-4-6-2", 9f, 8.9f, "Siyah turuncu benekli, turuncu kol"),
                            DemoRunnerSpec(6, "KIZIL ELMA", "5y a a", 6, "V. Abiş", "N. Aydın", "N. Aydın", null, listOf("KG"), 57.5f, 71, 32, "6-5-3-2-5-4", 7f, 11.4f, "Bordo beyaz şeritli, bordo kasket"),
                            DemoRunnerSpec(7, "KARADENİZ FIRTINASI", "4y d a", 7, "F. Yardımcı", "B. Çetin", "B. Çetin", null, listOf("SKG"), 56f, 66, 14, "7-4-6-3-5-5", 5f, 16.5f, "Mor beyaz düz, mor kasket"),
                            DemoRunnerSpec(8, "ALTIN TOYNAK", "6y k a", 8, "E. Çankaya", "H. Yılmaz", "H. Yılmaz", null, emptyList(), 55.5f, 61, 45, "8-7-4-6-3-7", 4f, 22.0f, "Sarı siyah damalı, siyah kasket")
                        )
                    ),
                    createDemoRace(
                        hip = hip,
                        raceNo = 2,
                        timeText = "15:15",
                        distance = 1400,
                        surface = SurfaceType.SENTETIK,
                        trackCondition = TrackCondition.IYI,
                        breed = HorseBreed.ARAP,
                        groupText = "Şartlı 4 (Demo)",
                        condText = "4 Yaşlı Araplar • Sentetik 1400m",
                        provenance = provenance,
                        specs = listOf(
                            DemoRunnerSpec(1, "BİLGE KAĞAN", "4y k a", 2, "M. Çiçek", "A. Korkmaz", "A. Korkmaz", null, listOf("KG"), 58f, 76, 19, "1-3-2-1-2-1", 26f, 2.7f, "Beyaz kırmızı yıldızlı, kırmızı kasket"),
                            DemoRunnerSpec(2, "ŞAHİN TEPESİ", "4y a a", 5, "H. Karataş", "R. Yıldız", "R. Yıldız", null, listOf("DB"), 57f, 72, 22, "2-2-4-1-3-2", 21f, 3.6f, "Mavi sarı çizgili, mavi kasket"),
                            DemoRunnerSpec(3, "DİCLE GÜLÜ", "4y d k", 1, "A. Sözen", "İ. Polat", "İ. Polat", null, listOf("SK"), 55f, 68, 25, "3-1-5-2-4-3", 17f, 4.9f, "Pembe lacivert çapraz, lacivert kasket"),
                            DemoRunnerSpec(4, "ASİL TURAN", "4y d a", 3, "G. Kocakaya", "M. Taş", "M. Taş", null, emptyList(), 58f, 64, 15, "4-5-2-3-1-5", 13f, 7.1f, "Yeşil beyaz düz, yeşil kasket"),
                            DemoRunnerSpec(5, "KUTLU TAY", "4y a a", 4, "V. Abiş", "O. Güneş", "O. Güneş", null, listOf("KG"), 56f, 59, 30, "6-4-3-5-2-4", 10f, 10.5f, "Turuncu siyah şeritli, siyah kasket"),
                            DemoRunnerSpec(6, "YİĞİT EFE", "4y k a", 6, "Ö. Yıldırım", "Y. Kılıç", "Y. Kılıç", null, emptyList(), 56.5f, 55, 20, "5-6-6-4-3-6", 8f, 14.0f, "Kahverengi altın düz, altın kasket"),
                            DemoRunnerSpec(7, "ÇÖL RÜZGARI", "4y d a", 7, "C. Paso", "S. Bulut", "S. Bulut", null, emptyList(), 54f, 51, 41, "7-8-5-6-7-4", 5f, 21.0f, "", scratched = true)
                        )
                    ),
                    createDemoRace(
                        hip = hip,
                        raceNo = 3,
                        timeText = "16:00",
                        distance = 2000,
                        surface = SurfaceType.CIM,
                        trackCondition = TrackCondition.YUMUSAK,
                        breed = HorseBreed.INGILIZ,
                        groupText = "Handikap 16 (Demo)",
                        condText = "4 ve Yukarı İngilizler • Yumuşak Çim 2000m",
                        provenance = provenance,
                        specs = listOf(
                            DemoRunnerSpec(1, "MARMARA PRENSİ", "5y d a", 4, "A. Çelik", "M. Kaya", "M. Kaya", null, listOf("KG", "SK"), 60f, 84, 21, "2-1-1-3-2-1", 25f, 2.9f, "Altın lacivert yıldızlı, altın kasket"),
                            DemoRunnerSpec(2, "UZUN YOLCU", "6y y a", 1, "H. Karataş", "S. Demir", "S. Demir", null, listOf("DB"), 58.5f, 81, 27, "1-4-2-2-1-3", 20f, 3.8f, "Kırmızı siyah kareli, siyah kasket"),
                            DemoRunnerSpec(3, "SERİN VADİ", "4y d k", 3, "G. Kocakaya", "E. Aksoy", "E. Aksoy", null, emptyList(), 56f, 77, 17, "3-2-3-1-4-2", 18f, 4.4f, "Yeşil altın çapraz, yeşil kasket"),
                            DemoRunnerSpec(4, "GECE ŞAHİNİ", "5y y a", 6, "V. Abiş", "N. Aydın", "N. Aydın", null, listOf("KG"), 57f, 72, 23, "4-3-5-2-3-4", 13f, 6.9f, "Siyah turkuaz çizgili, turkuaz kasket"),
                            DemoRunnerSpec(5, "DENİZ FENERİ", "4y a a", 2, "M. Çiçek", "T. Arslan", "T. Arslan", null, emptyList(), 55f, 68, 34, "5-5-4-4-2-3", 11f, 9.2f, "Beyaz mavi benekli, mavi kasket"),
                            DemoRunnerSpec(6, "SABIR TAŞI", "5y k a", 5, "Ö. Yıldırım", "H. Yılmaz", "H. Yılmaz", null, listOf("SK"), 54f, 63, 29, "6-7-4-5-3-6", 8f, 13.5f, "Gri bordo şeritli, bordo kasket"),
                            DemoRunnerSpec(7, "SON NEFES", "6y d a", 7, "F. Yardımcı", "K. Şahin", "K. Şahin", null, emptyList(), 52.5f, 58, 48, "8-6-7-5-6-5", 5f, 24.0f, "Turuncu beyaz düz, turuncu kasket")
                        )
                    )
                )
            )
        }

        val adanaNight = Hippodrome(
            key = "ADANA_DEMO",
            name = "Adana Yeşiloba (Gece Demo)",
            city = "Adana",
            isNightRace = true,
            programDate = programDate,
            raceCount = 2,
            firstRaceTime = "19:30",
            surfacesSummary = listOf(SurfaceType.KUM, SurfaceType.CIM),
            profile = RacecourseCatalog.resolveProfile("ADANA", "Adana Yeşiloba"),
            races = emptyList(),
            provenance = provenance
        ).let { hip ->
            hip.copy(
                races = listOf(
                    createDemoRace(
                        hip = hip,
                        raceNo = 1,
                        timeText = "19:30",
                        distance = 1300,
                        surface = SurfaceType.KUM,
                        trackCondition = TrackCondition.NEMLI,
                        breed = HorseBreed.INGILIZ,
                        groupText = "Handikap 15 (Demo)",
                        condText = "3 Yaşlı İngilizler • Nemli Kum 1300m Gece",
                        provenance = provenance,
                        specs = listOf(
                            DemoRunnerSpec(1, "ÇUKUROVA RÜZGARI", "3y d a", 2, "M. Akyavuz", "C. Demir", "C. Demir", null, listOf("KG"), 58f, 75, 14, "1-2-3-1-2-1", 27f, 2.5f, "Sarı lacivert çizgili, sarı kasket"),
                            DemoRunnerSpec(2, "TOROS KARTALI", "3y y a", 4, "A. Çelik", "K. Kaya", "K. Kaya", null, listOf("DB"), 57.5f, 72, 20, "2-1-2-4-1-3", 22f, 3.4f, "Siyah kırmızı yıldızlı, kırmızı kasket"),
                            DemoRunnerSpec(3, "SEYHAN GÜNEŞİ", "3y a k", 1, "H. Çizik", "M. Polat", "M. Polat", null, emptyList(), 55f, 69, 18, "3-3-1-2-5-2", 18f, 4.7f, "Turuncu beyaz kareli, turuncu kasket"),
                            DemoRunnerSpec(4, "AKDENİZ İNCİSİ", "3y k k", 5, "M. Çiçek", "S. Arslan", "S. Arslan", null, listOf("SK"), 56f, 64, 26, "4-5-2-3-4-2", 14f, 6.8f, "Turkuaz beyaz çapraz, beyaz kasket"),
                            DemoRunnerSpec(5, "PAMUKOVA", "3y d a", 3, "V. Abiş", "E. Şahin", "E. Şahin", null, emptyList(), 55.5f, 60, 22, "5-4-4-2-6-3", 11f, 9.5f, "Yeşil beyaz şeritli, yeşil kasket"),
                            DemoRunnerSpec(6, "GECE YILDIZI", "3y y a", 6, "F. Yardımcı", "B. Güneş", "B. Güneş", null, emptyList(), 54f, 55, 35, "7-6-5-3-4-6", 8f, 15.0f, "Mor altın yıldızlı, mor kasket")
                        )
                    ),
                    createDemoRace(
                        hip = hip,
                        raceNo = 2,
                        timeText = "20:15",
                        distance = 1900,
                        surface = SurfaceType.KUM,
                        trackCondition = TrackCondition.IYI,
                        breed = HorseBreed.ARAP,
                        groupText = "Grup 3 (Demo)",
                        condText = "4 ve Yukarı Araplar • Kum 1900m Gece",
                        provenance = provenance,
                        specs = listOf(
                            DemoRunnerSpec(1, "DEMİR PENÇE", "5y k a", 1, "H. Karataş", "A. Kaya", "A. Kaya", null, listOf("KG", "DB"), 59f, 88, 21, "1-1-2-1-1-2", 31f, 2.2f, "Bordo altın yıldızlı, altın kasket"),
                            DemoRunnerSpec(2, "FIRATIN SUYU", "6y a a", 3, "M. Akyavuz", "N. Aydın", "N. Aydın", null, listOf("SK"), 58f, 83, 25, "2-3-1-2-3-1", 23f, 3.3f, "Mavi beyaz çizgili, mavi kasket"),
                            DemoRunnerSpec(3, "KAFKAS ŞAHİ", "5y d a", 4, "A. Çelik", "S. Demir", "S. Demir", null, emptyList(), 57f, 77, 17, "4-2-3-1-2-4", 16f, 5.1f, "Kırmızı siyah çapraz, siyah kasket"),
                            DemoRunnerSpec(4, "URFA ASLANI", "4y k a", 2, "M. Çiçek", "İ. Polat", "İ. Polat", null, listOf("KG"), 56f, 72, 29, "3-4-2-5-2-3", 13f, 7.4f, "Yeşil sarı kareli, sarı kasket"),
                            DemoRunnerSpec(5, "GÖKTEPE", "5y a a", 5, "V. Abiş", "T. Arslan", "T. Arslan", null, emptyList(), 55f, 67, 19, "5-5-3-4-4-2", 10f, 10.8f, "Gri siyah düz, gri kasket"),
                            DemoRunnerSpec(6, "ALPARSLAN BEY", "6y d a", 6, "F. Yardımcı", "K. Şahin", "K. Şahin", null, emptyList(), 54.5f, 61, 40, "6-7-5-4-6-5", 7f, 17.5f, "Lacivert beyaz benekli, lacivert kasket")
                        )
                    )
                )
            )
        }

        return listOf(veliefendi, adanaNight)
    }

    private data class DemoRunnerSpec(
        val no: Int,
        val name: String,
        val ageText: String,
        val gate: Int,
        val jockey: String,
        val trainer: String,
        val ownerRaw: String,
        val ekuriGroup: Int?,
        val tackCodes: List<String>,
        val kilo: Float,
        val hp: Int,
        val kgs: Int,
        val son6: String,
        val agf: Float,
        val ganyan: Float,
        val forma: String,
        val scratched: Boolean = false
    )

    private fun createDemoRace(
        hip: Hippodrome,
        raceNo: Int,
        timeText: String,
        distance: Int,
        surface: SurfaceType,
        trackCondition: TrackCondition,
        breed: HorseBreed,
        groupText: String,
        condText: String,
        provenance: DataProvenance,
        specs: List<DemoRunnerSpec>
    ): Race {
        val runners = specs.map { s ->
            val ageNum = Regex("""\d+""").find(s.ageText)?.value?.toIntOrNull()
            val base = Runner(
                compoundId = "${hip.programDate}_${hip.key}_R${raceNo}_N${s.no}_${s.name.replace(" ", "_")}",
                no = s.no,
                name = s.name,
                ageText = s.ageText,
                ageYears = ageNum,
                coat = SilkParser.parseCoat(s.ageText, s.no, s.name),
                startBox = s.gate,
                jockeyName = s.jockey,
                trainerName = s.trainer,
                ownerRaw = s.ownerRaw,
                ekuriGroup = s.ekuriGroup,
                tackCodes = s.tackCodes,
                weightKg = s.kilo,
                handicapPoints = s.hp,
                kgsDays = s.kgs,
                last6Text = s.son6,
                last20Text = "",
                agfPercent = s.agf,
                agfOrder = null,
                ganyanOdds = s.ganyan,
                officialRating = null,
                formaText = s.forma,
                silk = SilkParser.parseSilk(s.forma, s.no, s.ownerRaw, s.ekuriGroup),
                isScratched = s.scratched,
                scratchReason = if (s.scratched) "Koşmuyor / Çıkarıldı (Demo)" else null,
                style = com.example.domain.RaceStyle.ORTA
            )
            val inferredStyle = HorseScoringEngine.inferRaceStyle(
                runner = base,
                distanceMeters = distance,
                surface = surface,
                fieldSize = specs.size.coerceAtLeast(4)
            )
            base.copy(
                style = inferredStyle,
                abilities = HorseScoringEngine.deriveAbilities(
                    runner = base,
                    style = inferredStyle,
                    distanceMeters = distance,
                    surface = surface
                )
            )
        }

        return HorseScoringEngine.scoreRace(
            Race(
                id = "${hip.programDate}_${hip.key}_R$raceNo",
                raceNo = raceNo,
                timeText = timeText,
                distanceMeters = distance,
                surface = surface,
                trackCondition = trackCondition,
                breed = breed,
                groupText = groupText,
                conditionText = condText,
                statusText = "Demo Programda",
                prizeText = "Demo İkramiye (Gerçek Para Yok)",
                trackConditionText = trackCondition.labelTr,
                runners = runners,
                provenance = provenance
            )
        )
    }
}
