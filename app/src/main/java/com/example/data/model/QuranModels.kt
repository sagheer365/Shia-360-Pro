package com.example.data.model

import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class QuranCatalog(
    val surahs: List<Surah>
)

@JsonClass(generateAdapter = true)
data class Surah(
    val number: Int,
    val arabicName: String,
    val englishName: String,
    val englishMeaning: String,
    val revelationType: String,
    val ayahCount: Int,
    val juz: String,
    val category: String,
    val shiaVirtueNote: String,
    val ayahs: List<Ayah>
)

@JsonClass(generateAdapter = true)
data class Ayah(
    val number: Int,
    val arabic: String,
    val transliteration: String,
    val translation: String,
    val urduTranslation: String = ""
)
