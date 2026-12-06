package com.example.data

import androidx.compose.ui.graphics.Color
import com.example.domain.HorseCoat
import com.example.domain.SilkDesign
import com.example.domain.SilkPattern
import kotlin.math.abs

object SilkParser {

    private val colorTokens: List<Pair<String, Color>> = listOf(
        "kırmızı" to Color(0xFFDC2626),
        "kirmizi" to Color(0xFFDC2626),
        "lacivert" to Color(0xFF1E3A8A),
        "mavi" to Color(0xFF1D4ED8),
        "turkuaz" to Color(0xFF06B6D4),
        "camgöbeği" to Color(0xFF06B6D4),
        "yeşil" to Color(0xFF16A34A),
        "yesil" to Color(0xFF16A34A),
        "sarı" to Color(0xFFEAB308),
        "sari" to Color(0xFFEAB308),
        "altın" to Color(0xFFF5C451),
        "altin" to Color(0xFFF5C451),
        "turuncu" to Color(0xFFF97316),
        "beyaz" to Color(0xFFF8FAFC),
        "siyah" to Color(0xFF18181B),
        "eflatun" to Color(0xFF7E22CE),
        "mor" to Color(0xFF7E22CE),
        "pembe" to Color(0xFFEC4899),
        "bordo" to Color(0xFF881337),
        "kahverengi" to Color(0xFF78350F),
        "gri" to Color(0xFF64748B),
        "al" to Color(0xFFDC2626)
    )

    private val ownerPalette: List<Color> = listOf(
        Color(0xFFEF4444),
        Color(0xFF3B82F6),
        Color(0xFF22C55E),
        Color(0xFFEAB308),
        Color(0xFFA855F7),
        Color(0xFFF97316),
        Color(0xFF14B8A6),
        Color(0xFFEC4899),
        Color(0xFFE5E7EB),
        Color(0xFF1E293B)
    )

    fun parseSilk(formaStr: String?, horseNo: Int, ownerRaw: String = "", ekuriGroup: Int? = null): SilkDesign {
        val raw = formaStr?.trim().orEmpty()
        if (raw.isEmpty() || raw.equals("yok", ignoreCase = true) || raw == "-") {
            return silksFromOwner(ownerRaw.ifBlank { ekuriGroup?.let { "EKURI_$it" } ?: "AT_$horseNo" }, horseNo)
        }

        val lower = raw.lowercase()
        val foundColors = mutableListOf<Pair<Int, Color>>()
        for ((token, color) in colorTokens) {
            val idx = lower.indexOf(token)
            if (idx >= 0) {
                if (token == "al") {
                    val match = Regex("""\bal\b""").find(lower)
                    if (match != null) foundColors.add(match.range.first to color)
                } else {
                    foundColors.add(idx to color)
                }
            }
        }
        val orderedColors = foundColors.sortedBy { it.first }.map { it.second }.distinct()

        val primary = orderedColors.getOrElse(0) { ownerPalette[abs(horseNo) % ownerPalette.size] }
        val secondary = orderedColors.getOrElse(1) {
            if (primary == Color(0xFFF8FAFC)) Color(0xFF1E3A8A) else Color(0xFFF8FAFC)
        }

        val sleeveColor = when {
            lower.contains("kol") && orderedColors.size >= 2 -> orderedColors[1]
            lower.contains("kol") -> secondary
            else -> primary
        }

        val capColor = when {
            (lower.contains("kasket") || lower.contains("bone")) && orderedColors.size >= 3 -> orderedColors[2]
            (lower.contains("kasket") || lower.contains("bone")) -> secondary
            else -> primary
        }

        val pattern = when {
            lower.contains("yıldız") || lower.contains("yildiz") -> SilkPattern.YILDIZLI
            lower.contains("kare") || lower.contains("dama") -> SilkPattern.KARELI
            lower.contains("çapraz") || lower.contains("capraz") || lower.contains("kuşak") || lower.contains("kusak") -> SilkPattern.CAPRAZ
            lower.contains("benek") || lower.contains("puantiye") || lower.contains("nokta") -> SilkPattern.BENEKLI
            lower.contains("çizgi") || lower.contains("cizgi") || lower.contains("şerit") || lower.contains("serit") -> SilkPattern.CIZGILI
            else -> SilkPattern.DUZ
        }

        return SilkDesign(
            primaryColor = primary,
            secondaryColor = secondary,
            sleeveColor = sleeveColor,
            capColor = capColor,
            pattern = pattern,
            rawText = raw,
            hasOfficialForma = true
        )
    }

    /**
     * Deterministic owner/eküri silks per v4 D-3.6 (same owner / eküri shares identical silks).
     */
    fun silksFromOwner(ownerKey: String, horseNo: Int): SilkDesign {
        var h = 2166136261u
        val norm = ownerKey.uppercase().trim().ifEmpty { "AT_$horseNo" }
        for (ch in norm) {
            h = h xor ch.code.toUInt()
            h *= 16777619u
        }
        val idxA = (h % ownerPalette.size.toUInt()).toInt()
        val idxB = ((h / 13u + 3u) % ownerPalette.size.toUInt()).toInt().let {
            if (it == idxA) (idxA + 3) % ownerPalette.size else it
        }
        val patIdx = ((h / 31u) % SilkPattern.entries.size.toUInt()).toInt()
        val primary = ownerPalette[idxA]
        val secondary = ownerPalette[idxB]
        return SilkDesign(
            primaryColor = primary,
            secondaryColor = secondary,
            sleeveColor = primary,
            capColor = secondary,
            pattern = SilkPattern.entries[patIdx],
            rawText = "FORMA: kaynakta yok (sahip/eküri deterministik)",
            hasOfficialForma = false
        )
    }

    fun parseCoat(ageOrCoatText: String?, horseNo: Int, horseName: String = ""): HorseCoat {
        val lower = ageOrCoatText?.lowercase().orEmpty()
        return when {
            lower.contains("yağız") || lower.contains("yagiz") -> HorseCoat.YAGIZ
            lower.contains("kır") || lower.contains("kir") -> HorseCoat.KIR
            lower.contains("kula") -> HorseCoat.KULA
            lower.contains("boz") -> HorseCoat.BOZ
            lower.contains(" d ") || lower.contains("doru") || lower.endsWith(" d") -> HorseCoat.DORU
            lower.contains(" a ") || lower.contains(" al") || lower.endsWith(" a") -> HorseCoat.AL
            else -> {
                val seed = (horseName.hashCode() xor (horseNo * 31))
                val coats = listOf(HorseCoat.DORU, HorseCoat.AL, HorseCoat.YAGIZ, HorseCoat.KIR, HorseCoat.KULA)
                coats[abs(seed) % coats.size]
            }
        }
    }
}
