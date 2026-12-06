package com.example.domain

import androidx.compose.ui.graphics.Color

enum class DataSourceStatus(val labelTr: String, val isTrustedLive: Boolean) {
    CANLI_TJK("CANLI TJK", true),
    DOGRULANDI("DOĞRULANDI", true),
    ONBELLEK("ÖNBELLEK", false),
    DEMO("DEMO MODU", false),
    VERI_BEKLENIYOR("VERİ BEKLENİYOR", false),
    VERI_HATASI("VERİ HATASI", false)
}

data class DataProvenance(
    val source: DataSourceStatus,
    val retrievedAtMillis: Long,
    val programDate: String, // Europe/Istanbul YYYY-MM-DD
    val schemaVersion: Int = 2,
    val isStale: Boolean = false,
    val confidence: Float = 1.0f,
    val note: String = ""
)

enum class HorseBreed(val labelTr: String) {
    ARAP("Arap"),
    INGILIZ("İngiliz"),
    UNKNOWN("Belirsiz")
}

enum class SurfaceType(val labelTr: String, val frictionFactor: Float, val speedFactor: Float) {
    CIM("Çim", 1.00f, 1.00f),
    KUM("Kum", 1.06f, 0.985f),
    SENTETIK("Sentetik", 1.02f, 0.995f),
    UNKNOWN("Belirsiz", 1.02f, 0.985f)
}

enum class TrackCondition(val labelTr: String) {
    IYI("İyi / Normal"),
    NEMLI("Nemli"),
    YUMUSAK("Yumuşak"),
    AGIR("Ağır / Çamur")
}

enum class HorseCoat(
    val labelTr: String,
    val primaryColor: Color,
    val secondaryColor: Color,
    val maneColor: Color,
    val muzzleColor: Color,
    val hexInt: Int
) {
    DORU("Doru", Color(0xFF7C3A1D), Color(0xFF5A2510), Color(0xFF141110), Color(0xFF281C18), 0x7C3A1D),
    YAGIZ("Yağız", Color(0xFF1F2229), Color(0xFF101217), Color(0xFF0A0B0E), Color(0xFF181A20), 0x1E2128),
    KIR("Kır", Color(0xFFD5DCE4), Color(0xFFA7B2BF), Color(0xFFE9EEF3), Color(0xFF6B7280), 0xCBD5E1),
    AL("Al", Color(0xFFB44C24), Color(0xFF8C3515), Color(0xFFA84722), Color(0xFF7D3418), 0xB44C24),
    KULA("Kula", Color(0xFFC59B5F), Color(0xFF9E7740), Color(0xFF1C1712), Color(0xFF3E2F23), 0xC59B5F),
    BOZ("Boz", Color(0xFF8F96A0), Color(0xFF69707A), Color(0xFF3F454F), Color(0xFF474D57), 0x8A929D)
}

enum class SilkPattern(val labelTr: String, val jsKey: String) {
    DUZ("Düz", "duz"),
    CIZGILI("Çizgili", "cizgili"),
    KARELI("Kareli", "kareli"),
    CAPRAZ("Çapraz Kuşaklı", "capraz"),
    YILDIZLI("Yıldızlı", "yildizli"),
    BENEKLI("Benekli", "benekli")
}

data class SilkDesign(
    val primaryColor: Color,
    val secondaryColor: Color,
    val sleeveColor: Color,
    val capColor: Color,
    val pattern: SilkPattern,
    val rawText: String,
    val hasOfficialForma: Boolean
)

enum class RaceStyle(
    val labelTr: String,
    val descriptionTr: String,
    val earlyPaceBias: Float,
    val midPaceBias: Float,
    val latePaceBias: Float
) {
    KACAK("Kaçak", "Starttan itibaren liderliği zorlar", 1.045f, 1.008f, 0.965f),
    ON_GRUP("Ön Grup", "Liderin hemen arkasında konumlanır", 1.022f, 1.006f, 0.985f),
    ORTA("Orta Grup", "Dengeli tempo ile viraja kadar korur", 0.995f, 1.000f, 1.012f),
    BEKLEME("Bekleme", "Enerjisini saklar, son 400m'de açılır", 0.965f, 0.988f, 1.040f),
    SURATLI_KAPANIS("Süratli Kapanış", "Son düzlükte keskin sprint üretir", 0.950f, 0.980f, 1.055f)
}

enum class ModelConfidence(val labelTr: String) {
    YUKSEK("Yüksek"),
    ORTA("Orta"),
    DUSUK("Düşük")
}

enum class RiskTier(val labelTr: String) {
    FAVORI("Favori"),
    DENGELI("Dengeli"),
    SURPRIZ("Sürpriz")
}

data class HorsePowerBreakdown(
    val powerScore: Int, // 0..100 relative strength
    val modelProbability: Float, // 0..1 pure model softmax
    val marketProbability: Float?, // 0..1 from AGF / Ganyan if valid
    val finalProbability: Float, // 0..1 calibrated blend summing to 1.0 across active field
    val favoriteRank: Int = 1, // 1 = top pre-race favorite in this race, 2 = 2nd favorite, etc.
    val volatility: Float, // 0..1 form variance used by v4 HorseDynamics
    val confidence: ModelConfidence,
    val riskTier: RiskTier,
    val featureContributions: Map<String, Float>, // 14 factors
    val topStrengthsTr: List<String>,
    val mainRiskTr: String,
    val coachAdviceTr: String
)

data class Runner(
    val compoundId: String, // date_hipKey_raceNo_horseNo_normalizedName
    val no: Int,
    val name: String,
    val ageText: String,
    val ageYears: Int?,
    val coat: HorseCoat,
    val startBox: Int,
    val jockeyName: String,
    val trainerName: String,
    val ownerRaw: String = "",
    val ekuriGroup: Int? = null,
    val tackCodes: List<String> = emptyList(),
    val weightKg: Float?,
    val handicapPoints: Int?,
    val kgsDays: Int?,
    val last6Text: String,
    val last20Text: String,
    val agfPercent: Float?,
    val agfOrder: Int?,
    val ganyanOdds: Float?,
    val officialRating: Float?,
    val formaText: String,
    val silk: SilkDesign,
    val isScratched: Boolean, // KOSMAZ = true / Çıkarıldı
    val scratchReason: String?,
    val style: RaceStyle,
    val scoring: HorsePowerBreakdown? = null
)

data class Race(
    val id: String,
    val raceNo: Int,
    val timeText: String,
    val distanceMeters: Int,
    val surface: SurfaceType,
    val trackCondition: TrackCondition = TrackCondition.IYI,
    val breed: HorseBreed,
    val groupText: String,
    val conditionText: String,
    val statusText: String,
    val prizeText: String?,
    val trackConditionText: String?,
    val eidSeconds: Float? = null,
    val runners: List<Runner>,
    val provenance: DataProvenance
) {
    val activeRunners: List<Runner> get() = runners.filter { !it.isScratched }
}

enum class LightingMode(val labelTr: String) {
    DAY("Gündüz"),
    SUNSET("Gün Batımı"),
    NIGHT("Gece")
}

data class RacecourseProfile(
    val key: String,
    val officialName: String,
    val city: String,
    val circumferenceMeters: Int,
    val straightLengthMeters: Int,
    val homestretchMeters: Int,
    val turnRadiusMeters: Int,
    val trackWidthMeters: Float,
    val clockwise: Boolean,
    val primaryTurfColor: Color,
    val sandColor: Color,
    val grandstandTint: Color,
    val notesTr: String
)

data class Hippodrome(
    val key: String,
    val name: String,
    val city: String,
    val isNightRace: Boolean,
    val programDate: String,
    val raceCount: Int,
    val firstRaceTime: String,
    val surfacesSummary: List<SurfaceType>,
    val profile: RacecourseProfile,
    val races: List<Race>,
    val provenance: DataProvenance
)

data class OfficialResultEntry(
    val position: Int,
    val horseNo: Int,
    val horseName: String,
    val jockeyName: String,
    val finishTimeText: String,
    val marginText: String,
    val ganyanText: String?
)

data class OfficialRaceResult(
    val raceNo: Int,
    val entries: List<OfficialResultEntry>,
    val provenance: DataProvenance
)
