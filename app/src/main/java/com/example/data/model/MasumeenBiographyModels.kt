package com.example.data.model

import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class MasumBiography(
    val id: String,
    val order: Int,
    val fileName: String,
    val name_ar: String,
    val name_ur: String,
    val name_en: String,
    val respectful_title: String,
    val father: ParentBioInfo,
    val mother: ParentBioInfo,
    val birth: LifeDatePlaceInfo,
    val death: DeathPlaceInfo,
    val burial_shrine: BilingualText,
    val titles: List<String>,
    val kunyat: List<String>,
    val famous_names: List<String> = emptyList(),
    val ancestry: BilingualText,
    val spouses: List<String>,
    val children: List<String>,
    val siblings: List<String>,
    val family_relationships: BilingualText,
    val biography: TrilingualText,
    val childhood: BilingualText,
    val education: BilingualText,
    val character: BilingualText,
    val historical_events: List<BilingualEventItem>,
    val family_life: BilingualText,
    val martyrdom: BilingualText,
    val legacy: BilingualText,
    val teachings: List<BilingualText>,
    val famous_hadith: List<HadithQuoteItem>,
    val sermons_duas_verses: List<BilingualEventItem> = emptyList(),
    val miracles_karamaat: List<BilingualEventItem> = emptyList(),
    val disputed_dates_note: String = "",
    val sources: List<String>,
    val verification_status: String = "verified"
)

@JsonClass(generateAdapter = true)
data class ParentBioInfo(
    val name_ar: String,
    val name_ur: String,
    val name_en: String,
    val note: String = ""
)

@JsonClass(generateAdapter = true)
data class LifeDatePlaceInfo(
    val date_hijri: String,
    val date_hijri_ur: String,
    val date_gregorian: String,
    val place_en: String,
    val place_ur: String,
    val date_status: String = "consensus",
    val alternative_reports: String = ""
)

@JsonClass(generateAdapter = true)
data class DeathPlaceInfo(
    val date_hijri: String,
    val date_hijri_ur: String,
    val date_gregorian: String,
    val place_en: String,
    val place_ur: String,
    val cause_en: String,
    val cause_ur: String,
    val age: String,
    val date_status: String = "consensus",
    val alternative_reports: String = ""
)

@JsonClass(generateAdapter = true)
data class BilingualText(
    val urdu: String,
    val english: String
)

@JsonClass(generateAdapter = true)
data class TrilingualText(
    val arabic: String,
    val urdu: String,
    val english: String
)

@JsonClass(generateAdapter = true)
data class BilingualEventItem(
    val title_en: String,
    val title_ur: String,
    val description_en: String,
    val description_ur: String
)

@JsonClass(generateAdapter = true)
data class HadithQuoteItem(
    val arabic: String,
    val urdu: String,
    val english: String,
    val reference: String
)

data class UrduMasumResearchBiography(
    val id: String,
    val name_ur: String,
    val name_ar: String,
    val title_ur: String,
    val kunya_ur: String,
    val order: Int,
    val father_ur: String,
    val mother_ur: String,
    val birth: UrduBioBirthInfo,
    val martyrdom: UrduBioMartyrdomInfo,
    val biography: List<UrduBioChapter>,
    val references: List<String>,
    val verification_status: String
)

data class UrduBioBirthInfo(
    val date_hijri_ur: String,
    val date_gregorian_ur: String,
    val location_ur: String,
    val disputed_notes_ur: String = ""
)

data class UrduBioMartyrdomInfo(
    val status_ur: String,
    val date_hijri_ur: String,
    val date_gregorian_ur: String,
    val age_ur: String,
    val location_ur: String,
    val cause_ur: String,
    val burial_place_ur: String
)

data class UrduBioChapter(
    val id: String,
    val title_ur: String,
    val content_ur: String
)

data class UrduResearchSourceEntry(
    val id: String,
    val title_en: String,
    val title_ur: String,
    val author_ur: String,
    val category_ur: String,
    val usage_notes_ur: String
)

data class UrduResearchProjectMetadata(
    val projectTitleUr: String,
    val methodologyUr: String,
    val sources: List<UrduResearchSourceEntry>,
    val totalPersonalitiesVerified: Int,
    val totalChaptersVerified: Int,
    val verificationStatus: String
)

