package com.example.data

import androidx.compose.ui.graphics.Color
import com.example.domain.RacecourseProfile

object RacecourseCatalog {

    private val profiles: Map<String, RacecourseProfile> = listOf(
        RacecourseProfile(
            key = "VELIEFENDI",
            officialName = "İstanbul Veliefendi Hipodromu",
            city = "İstanbul",
            circumferenceMeters = 2020,
            straightLengthMeters = 460,
            homestretchMeters = 450,
            turnRadiusMeters = 175,
            trackWidthMeters = 24f,
            clockwise = true,
            primaryTurfColor = Color(0xFF1F5D32),
            sandColor = Color(0xFFC89D66),
            grandstandTint = Color(0xFF1A2947),
            notesTr = "Yaklaşık görsel 3D rekonstrüksiyon; geniş son düzlük ve çift çim/sentetik pist düzeni."
        ),
        RacecourseProfile(
            key = "ANKARA",
            officialName = "Ankara 75. Yıl Hipodromu",
            city = "Ankara",
            circumferenceMeters = 2200,
            straightLengthMeters = 520,
            homestretchMeters = 520,
            turnRadiusMeters = 185,
            trackWidthMeters = 24f,
            clockwise = true,
            primaryTurfColor = Color(0xFF236436),
            sandColor = Color(0xFFC69B63),
            grandstandTint = Color(0xFF1F3052),
            notesTr = "Yaklaşık görsel 3D rekonstrüksiyon; uzun düzlük ve yüksek tempolu viraj yapısıyla tanınır."
        ),
        RacecourseProfile(
            key = "IZMIR",
            officialName = "İzmir Şirinyer Hipodromu",
            city = "İzmir",
            circumferenceMeters = 1750,
            straightLengthMeters = 410,
            homestretchMeters = 390,
            turnRadiusMeters = 148,
            trackWidthMeters = 22f,
            clockwise = false,
            primaryTurfColor = Color(0xFF256838),
            sandColor = Color(0xFFCCA36D),
            grandstandTint = Color(0xFF23324D),
            notesTr = "Yaklaşık görsel 3D rekonstrüksiyon; kompakt virajları nedeniyle iç kulvar taktiği önemlidir."
        ),
        RacecourseProfile(
            key = "ADANA",
            officialName = "Adana Yeşiloba Hipodromu",
            city = "Adana",
            circumferenceMeters = 1850,
            straightLengthMeters = 420,
            homestretchMeters = 410,
            turnRadiusMeters = 160,
            trackWidthMeters = 23f,
            clockwise = true,
            primaryTurfColor = Color(0xFF226134),
            sandColor = Color(0xFFC99D63),
            grandstandTint = Color(0xFF1B2B45),
            notesTr = "Yaklaşık görsel 3D rekonstrüksiyon; sıcak iklim ve akşam yarış atmosferi."
        ),
        RacecourseProfile(
            key = "BURSA",
            officialName = "Bursa Osmangazi Hipodromu",
            city = "Bursa",
            circumferenceMeters = 1920,
            straightLengthMeters = 435,
            homestretchMeters = 430,
            turnRadiusMeters = 167,
            trackWidthMeters = 23f,
            clockwise = true,
            primaryTurfColor = Color(0xFF1D5B30),
            sandColor = Color(0xFFC2975D),
            grandstandTint = Color(0xFF1A2844),
            notesTr = "Yaklaşık görsel 3D rekonstrüksiyon; çim ve kum pist kombinasyonu."
        ),
        RacecourseProfile(
            key = "KOCAELI",
            officialName = "Kocaeli Kartepe Hipodromu",
            city = "Kocaeli",
            circumferenceMeters = 1700,
            straightLengthMeters = 400,
            homestretchMeters = 380,
            turnRadiusMeters = 143,
            trackWidthMeters = 22f,
            clockwise = true,
            primaryTurfColor = Color(0xFF215E34),
            sandColor = Color(0xFFB88E58),
            grandstandTint = Color(0xFF18253F),
            notesTr = "Yaklaşık görsel 3D rekonstrüksiyon; kum pist ağırlıklı gece yarış merkezi."
        ),
        RacecourseProfile(
            key = "SANLIURFA",
            officialName = "Şanlıurfa Hipodromu",
            city = "Şanlıurfa",
            circumferenceMeters = 1650,
            straightLengthMeters = 400,
            homestretchMeters = 370,
            turnRadiusMeters = 135,
            trackWidthMeters = 22f,
            clockwise = true,
            primaryTurfColor = Color(0xFF2B683B),
            sandColor = Color(0xFFD0A46C),
            grandstandTint = Color(0xFF26314A),
            notesTr = "Yaklaşık görsel 3D rekonstrüksiyon; akşam kum pist yarışları."
        ),
        RacecourseProfile(
            key = "ELAZIG",
            officialName = "Elazığ Hipodromu",
            city = "Elazığ",
            circumferenceMeters = 1600,
            straightLengthMeters = 400,
            homestretchMeters = 360,
            turnRadiusMeters = 128,
            trackWidthMeters = 22f,
            clockwise = true,
            primaryTurfColor = Color(0xFF276338),
            sandColor = Color(0xFFCBA068),
            grandstandTint = Color(0xFF1D2942),
            notesTr = "Yaklaşık görsel 3D rekonstrüksiyon; hızlı kum pist profili."
        ),
        RacecourseProfile(
            key = "DIYARBAKIR",
            officialName = "Diyarbakır Hipodromu",
            city = "Diyarbakır",
            circumferenceMeters = 1620,
            straightLengthMeters = 400,
            homestretchMeters = 365,
            turnRadiusMeters = 130,
            trackWidthMeters = 22f,
            clockwise = true,
            primaryTurfColor = Color(0xFF286439),
            sandColor = Color(0xFFCDA26A),
            grandstandTint = Color(0xFF202B44),
            notesTr = "Yaklaşık görsel 3D rekonstrüksiyon; kum pist profili."
        )
    ).associateBy { it.key }

    val allProfiles: List<RacecourseProfile> get() = profiles.values.toList()

    fun resolveProfile(key: String, name: String): RacecourseProfile {
        val upper = "$key $name".uppercase()
        return when {
            upper.contains("ISTANBUL") || upper.contains("İSTANBUL") || upper.contains("VELI") -> profiles.getValue("VELIEFENDI")
            upper.contains("ANKARA") -> profiles.getValue("ANKARA")
            upper.contains("IZMIR") || upper.contains("İZMİR") || upper.contains("SIRIN") -> profiles.getValue("IZMIR")
            upper.contains("ADANA") -> profiles.getValue("ADANA")
            upper.contains("BURSA") -> profiles.getValue("BURSA")
            upper.contains("KOCAELI") || upper.contains("KARTEPE") -> profiles.getValue("KOCAELI")
            upper.contains("URFA") -> profiles.getValue("SANLIURFA")
            upper.contains("ELAZIG") || upper.contains("ELAZIĞ") -> profiles.getValue("ELAZIG")
            upper.contains("DIYARBAKIR") || upper.contains("DİYARBAKIR") -> profiles.getValue("DIYARBAKIR")
            else -> RacecourseProfile(
                key = key,
                officialName = name,
                city = name,
                circumferenceMeters = 1800,
                straightLengthMeters = 420,
                homestretchMeters = 400,
                turnRadiusMeters = 152,
                trackWidthMeters = 24f,
                clockwise = true,
                primaryTurfColor = Color(0xFF216035),
                sandColor = Color(0xFFC59B62),
                grandstandTint = Color(0xFF1A2947),
                notesTr = "Yaklaşık görsel 3D rekonstrüksiyon; kesin resmi pist ölçüsü yerine görsel simülasyon ölçeği."
            )
        }
    }
}
