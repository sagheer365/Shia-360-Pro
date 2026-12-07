package com.example.data.model

import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class AmalNamazCatalog(
    val namazGuides: List<NamazGuide>,
    val amalList: List<AmalEntry>,
    val masumeen: List<MasumInfo>,
    val occasions: List<IslamicOccasion>
)

@JsonClass(generateAdapter = true)
data class NamazGuide(
    val id: String,
    val category: String,
    val title: String,
    val arabicTitle: String,
    val urduTitle: String = "",
    val associatedMasoom: String = "",
    val rakats: String,
    val summary: String,
    val urduSummary: String = "Coming Soon",
    val niyyatArabic: String = "",
    val niyyatUrdu: String = "Coming Soon",
    val niyyatEnglish: String = "",
    val bestTime: String = "",
    val importance: String = "",
    val fiqhNotes: List<String> = emptyList(),
    val commonMistakes: List<String> = emptyList(),
    val sources: List<String> = listOf("Mafatih al-Jinan", "Tawdih al-Masa'il (Ja'fari Fiqh)"),
    val verificationStatus: String = "verified",
    val completionStatus: String = "complete",
    val steps: List<NamazStep>
)

@JsonClass(generateAdapter = true)
data class NamazStep(
    val stepNumber: Int,
    val title: String,
    val urduTitle: String = "",
    val rulingType: String = "Wajib", // "Wajib", "Rukn (Pillar)", "Mustahab", "Precaution (Ihtiyat)"
    val instruction: String,
    val urduInstruction: String = "Coming Soon",
    val arabic: String,
    val transliteration: String,
    val translation: String,
    val urduTranslation: String = "Coming Soon"
)

@JsonClass(generateAdapter = true)
data class AmalEntry(
    val id: String,
    val category: String,
    val title: String,
    val arabicTitle: String,
    val urduTitle: String = "",
    val timing: String,
    val urduTiming: String = "",
    val description: String,
    val urduDescription: String = "Coming Soon",
    val urduHowToPerform: String = "",
    val urduWhyPerform: String = "",
    val source: String = "Mafatih al-Jinan (Sheikh Abbas Qummi)",
    val completionStatus: String = "complete",
    val verificationStatus: String = "verified",
    val items: List<AmalItem>
)

@JsonClass(generateAdapter = true)
data class AmalItem(
    val heading: String,
    val urduHeading: String = "",
    val instruction: String,
    val urduInstruction: String = "Coming Soon",
    val urduWhyPerform: String = "",
    val arabic: String,
    val transliteration: String,
    val translation: String,
    val urduTranslation: String = "Coming Soon"
)

@JsonClass(generateAdapter = true)
data class MasumInfo(
    val order: Int,
    val id: String = "",
    val name: String,
    val arabicName: String = "",
    val urduName: String = "",
    val title: String,
    val restingPlace: String,
    val quote: String
)

@JsonClass(generateAdapter = true)
data class IslamicOccasion(
    val hijriDate: String,
    val title: String,
    val type: String,
    val summary: String
)
