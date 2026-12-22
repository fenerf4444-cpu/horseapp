package com.example.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.R

val OutfitFamily = FontFamily(
    Font(R.font.outfit, FontWeight.Normal),
    Font(R.font.outfit, FontWeight.Medium),
    Font(R.font.outfit, FontWeight.SemiBold),
    Font(R.font.outfit, FontWeight.Bold),
    Font(R.font.outfit, FontWeight.Black)
)

val PlusJakartaSansFamily = FontFamily(
    Font(R.font.plus_jakarta_sans, FontWeight.Normal),
    Font(R.font.plus_jakarta_sans, FontWeight.Medium),
    Font(R.font.plus_jakarta_sans, FontWeight.SemiBold),
    Font(R.font.plus_jakarta_sans, FontWeight.Bold)
)

val JetBrainsMonoFamily = FontFamily(
    Font(R.font.jetbrains_mono, FontWeight.Medium),
    Font(R.font.jetbrains_mono, FontWeight.Bold),
    Font(R.font.jetbrains_mono, FontWeight.ExtraBold)
)

val BarlowCondensedFamily = OutfitFamily
val InterFamily = PlusJakartaSansFamily

fun buildDerbiTypography(scale: Float = 1.0f): Typography {
    fun s(v: Float) = (v * scale).sp
    return Typography(
        displayLarge = TextStyle(
            fontFamily = OutfitFamily,
            fontWeight = FontWeight.Black,
            fontSize = s(36f),
            lineHeight = s(40f),
            letterSpacing = 0.4.sp
        ),
        displayMedium = TextStyle(
            fontFamily = OutfitFamily,
            fontWeight = FontWeight.Black,
            fontSize = s(30f),
            lineHeight = s(34f),
            letterSpacing = 0.2.sp
        ),
        headlineLarge = TextStyle(
            fontFamily = OutfitFamily,
            fontWeight = FontWeight.Bold,
            fontSize = s(28f),
            lineHeight = s(32f),
            letterSpacing = 0.2.sp
        ),
        headlineMedium = TextStyle(
            fontFamily = OutfitFamily,
            fontWeight = FontWeight.Bold,
            fontSize = s(24f),
            lineHeight = s(28f),
            letterSpacing = 0.2.sp
        ),
        headlineSmall = TextStyle(
            fontFamily = OutfitFamily,
            fontWeight = FontWeight.Bold,
            fontSize = s(21f),
            lineHeight = s(26f)
        ),
        titleLarge = TextStyle(
            fontFamily = OutfitFamily,
            fontWeight = FontWeight.Bold,
            fontSize = s(20f),
            lineHeight = s(25f)
        ),
        titleMedium = TextStyle(
            fontFamily = PlusJakartaSansFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = s(16f),
            lineHeight = s(22f)
        ),
        titleSmall = TextStyle(
            fontFamily = PlusJakartaSansFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = s(14f),
            lineHeight = s(19f)
        ),
        bodyLarge = TextStyle(
            fontFamily = PlusJakartaSansFamily,
            fontWeight = FontWeight.Normal,
            fontSize = s(15f),
            lineHeight = s(22f)
        ),
        bodyMedium = TextStyle(
            fontFamily = PlusJakartaSansFamily,
            fontWeight = FontWeight.Normal,
            fontSize = s(13.5f),
            lineHeight = s(19f)
        ),
        bodySmall = TextStyle(
            fontFamily = PlusJakartaSansFamily,
            fontWeight = FontWeight.Normal,
            fontSize = s(12f),
            lineHeight = s(16f)
        ),
        labelLarge = TextStyle(
            fontFamily = OutfitFamily,
            fontWeight = FontWeight.Bold,
            fontSize = s(14f),
            letterSpacing = 0.6.sp
        ),
        labelMedium = TextStyle(
            fontFamily = PlusJakartaSansFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = s(12f),
            lineHeight = s(16f)
        ),
        labelSmall = TextStyle(
            fontFamily = PlusJakartaSansFamily,
            fontWeight = FontWeight.Medium,
            fontSize = s(11f),
            lineHeight = s(14f)
        )
    )
}
