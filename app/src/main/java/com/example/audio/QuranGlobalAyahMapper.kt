package com.example.audio

import java.util.Locale

/**
 * Canonical 114-Surah Verse-to-Global-Ayah mapper (6,236 Ayahs total) and verified
 * Sheikh Mishary Rashid Alafasy URL resolver.
 */
object QuranGlobalAyahMapper {

    /**
     * Exact Ayah counts for Surahs 1..114 (total = 6,236).
     */
    val SURAH_AYAH_COUNTS = intArrayOf(
        7, 286, 200, 176, 120, 165, 206, 75, 129, 109,
        123, 111, 43, 52, 99, 128, 111, 110, 98, 135,
        112, 78, 118, 64, 77, 227, 93, 88, 69, 60,
        34, 30, 73, 54, 45, 83, 182, 88, 75, 85,
        54, 53, 89, 59, 37, 35, 38, 29, 18, 45,
        60, 49, 62, 55, 78, 96, 29, 22, 24, 13,
        14, 11, 11, 18, 12, 12, 30, 52, 52, 44,
        28, 28, 20, 56, 40, 31, 50, 40, 46, 42,
        29, 19, 36, 25, 22, 17, 19, 26, 30, 20,
        15, 21, 11, 8, 8, 19, 5, 8, 8, 11,
        11, 8, 3, 9, 5, 4, 7, 3, 6, 3,
        5, 4, 5, 6
    )

    private val prefixOffsets: IntArray by lazy {
        val offsets = IntArray(SURAH_AYAH_COUNTS.size)
        var sum = 0
        for (i in SURAH_AYAH_COUNTS.indices) {
            offsets[i] = sum
            sum += SURAH_AYAH_COUNTS[i]
        }
        offsets
    }

    val totalAyahCount: Int by lazy { SURAH_AYAH_COUNTS.sum() }

    fun ayahKey(surahNumber: Int, ayahNumber: Int): String = "quran:$surahNumber:$ayahNumber"

    fun paddedSurahAyahCode(surahNumber: Int, ayahNumber: Int): String =
        String.format(Locale.US, "%03d%03d", surahNumber, ayahNumber)

    fun ayahCountInSurah(surahNumber: Int): Int {
        if (surahNumber !in 1..114) return 0
        return SURAH_AYAH_COUNTS[surahNumber - 1]
    }

    /**
     * Converts (1..114, 1..ayahCount) into global 1-based Ayah index (1..6236), or null if invalid.
     */
    fun toGlobalAyahNumber(surahNumber: Int, ayahNumber: Int): Int? {
        if (surahNumber !in 1..114) return null
        val maxAyah = SURAH_AYAH_COUNTS[surahNumber - 1]
        if (ayahNumber !in 1..maxAyah) return null
        return prefixOffsets[surahNumber - 1] + ayahNumber
    }

    /**
     * Prioritized HTTPS URLs for Sheikh Mishary Rashid Alafasy recitation of a single Ayah.
     * Primary: EveryAyah 128kbps (`Alafasy_128kbps/{sss}{aaa}.mp3`)
     * Backup 1: Islamic Network CDN 128kbps (`ar.alafasy/{globalNum}.mp3`)
     * Backup 2: Islamic Network CDN 64kbps (`ar.alafasy/{globalNum}.mp3`)
     */
    fun candidateUrlsForAyah(surahNumber: Int, ayahNumber: Int): List<String> {
        val globalNum = toGlobalAyahNumber(surahNumber, ayahNumber) ?: return emptyList()
        val padded = paddedSurahAyahCode(surahNumber, ayahNumber)
        return listOf(
            "https://everyayah.com/data/Alafasy_128kbps/$padded.mp3",
            "https://cdn.islamic.network/quran/audio/128/ar.alafasy/$globalNum.mp3",
            "https://cdn.islamic.network/quran/audio/64/ar.alafasy/$globalNum.mp3"
        )
    }
}
