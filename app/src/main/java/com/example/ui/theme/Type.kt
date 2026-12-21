package com.example.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontLoadingStrategy
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.R

val ScheherazadeNewFontFamily = FontFamily(
    Font(R.font.scheherazade_new, FontWeight.Normal, loadingStrategy = FontLoadingStrategy.Blocking)
)

// Symbol retained for call-site compatibility; backed by lightweight static Noto Nastaliq Urdu.
// Map weights to the same Regular typeface so Android never applies heavy synthetic fake-bolding.
val JameelNooriNastaliqFontFamily = FontFamily(
    Font(R.font.noto_nastaliq_urdu, FontWeight.Thin, loadingStrategy = FontLoadingStrategy.Blocking),
    Font(R.font.noto_nastaliq_urdu, FontWeight.ExtraLight, loadingStrategy = FontLoadingStrategy.Blocking),
    Font(R.font.noto_nastaliq_urdu, FontWeight.Light, loadingStrategy = FontLoadingStrategy.Blocking),
    Font(R.font.noto_nastaliq_urdu, FontWeight.Normal, loadingStrategy = FontLoadingStrategy.Blocking),
    Font(R.font.noto_nastaliq_urdu, FontWeight.Medium, loadingStrategy = FontLoadingStrategy.Blocking),
    Font(R.font.noto_nastaliq_urdu, FontWeight.SemiBold, loadingStrategy = FontLoadingStrategy.Blocking),
    Font(R.font.noto_nastaliq_urdu, FontWeight.Bold, loadingStrategy = FontLoadingStrategy.Blocking),
    Font(R.font.noto_nastaliq_urdu, FontWeight.ExtraBold, loadingStrategy = FontLoadingStrategy.Blocking),
    Font(R.font.noto_nastaliq_urdu, FontWeight.Black, loadingStrategy = FontLoadingStrategy.Blocking)
)

private val UrduSpecificChars = setOf(
    '\u0679', // ٹ
    '\u067E', // پ
    '\u0686', // چ
    '\u0688', // ڈ
    '\u0691', // ڑ
    '\u0698', // ژ
    '\u06A9', // ک
    '\u06AF', // گ
    '\u06BA', // ں
    '\u06BE', // ھ
    '\u06C1', // ہ
    '\u06C3', // ۃ
    '\u06CC', // ی
    '\u06D2', // ے
    '\u06D3'  // ۓ
)

fun containsUrduScript(text: String): Boolean = text.any { it in UrduSpecificChars }

fun sacredScriptFontFamily(text: String): FontFamily =
    if (containsUrduScript(text)) JameelNooriNastaliqFontFamily else ScheherazadeNewFontFamily

val Typography = Typography(
    displaySmall = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Bold,
        fontSize = 30.sp,
        lineHeight = 36.sp
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.SemiBold,
        fontSize = 24.sp,
        lineHeight = 32.sp
    ),
    headlineSmall = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp,
        lineHeight = 28.sp
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.SemiBold,
        fontSize = 18.sp,
        lineHeight = 24.sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp
    ),
    titleSmall = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Medium,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 23.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    bodySmall = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 18.sp
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.SemiBold,
        fontSize = 13.sp,
        lineHeight = 18.sp
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 16.sp
    )
)
