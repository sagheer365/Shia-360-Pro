package com.example.data.model

import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class DuaZiaratCatalog(
    val entries: List<DuaZiaratEntry>
)

@JsonClass(generateAdapter = true)
data class DuaZiaratEntry(
    val id: String,
    val type: String, // "DUA" or "ZIARAT"
    val category: String,
    val title: String,
    val arabicTitle: String,
    val urduTitle: String = "",
    val occasion: String,
    val urduOccasion: String = "",
    val description: String,
    val urduDescription: String = "",
    val source: String = "Mafatih al-Jinan (Sheikh Abbas Qummi)",
    val urduSource: String = "",
    val completionStatus: String = "complete",
    val verificationStatus: String = "verified",
    val verses: List<DuaZiaratVerse>
)

@JsonClass(generateAdapter = true)
data class DuaZiaratVerse(
    val sectionTitle: String? = null,
    val arabic: String,
    val transliteration: String,
    val translation: String,
    val urduTranslation: String = "Coming Soon",
    val urduReference: String? = null
)

@JsonClass(generateAdapter = true)
data class StructuredLibraryRecord(
    val id: String,
    val title_ar: String,
    val title_ur: String,
    val title_en: String,
    val category: String,
    val arabic_text: String,
    val urdu_translation: String,
    val english_translation: String,
    val source: String,
    val completion_status: String,
    val verification_status: String
)

@JsonClass(generateAdapter = true)
data class LibraryCompletenessReport(
    val totalDuas: Int,
    val totalZiyarat: Int,
    val totalAmaal: Int,
    val totalNamaz: Int,
    val completeArabicCount: Int,
    val withUrduTranslationCount: Int,
    val withEnglishTranslationCount: Int,
    val comingSoonCount: Int,
    val extractionFailedCount: Int,
    val verificationRequiredCount: Int
)
