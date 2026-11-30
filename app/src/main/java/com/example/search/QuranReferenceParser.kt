package com.example.search

import com.example.data.model.Surah

/**
 * Parses direct Quran references across English, Arabic, Urdu, and numeric formats:
 * - "2 3", "2:3", "2-3", "2/3"
 * - "Surah 2 Ayat 3", "Surah Baqarah 3", "Al-Baqarah 2:3", "Baqarah verse 3"
 * - "البقرة 3", "سورة البقرة 3", "36 12", "1:5"
 * Validates Surah number (1..114) and Ayat number (1..surah.ayahCount).
 */
object QuranReferenceParser {

    private val PURE_NUMERIC_REF_REGEX = Regex("^(\\d{1,3})\\s*[:\\-/\\s]\\s*(\\d{1,3})$")
    private val VERBOSE_NUMERIC_REF_REGEX = Regex(
        "^(?:surah|sura|سورة|سورہ|سوره)?\\s*(\\d{1,3})\\s*(?:ayat|ayah|verse|verses|آية|آیت|ايت|[:\\-/\\s])\\s*(\\d{1,3})$",
        RegexOption.IGNORE_CASE
    )
    private val NAMED_SURAH_WITH_AYAT_REGEX = Regex(
        "^(?:surah|sura|سورة|سورہ|سوره)?\\s*([\\p{L}\\-'\\s]+?)\\s*(?:ayat|ayah|verse|آية|آیت|ايت|\\s)?\\s*(?:\\d{1,3}\\s*[:\\-/]\\s*)?(\\d{1,3})$",
        RegexOption.IGNORE_CASE
    )
    private val EXTRA_SURAH_ALIASES: Map<Int, List<String>> = mapOf(
        1 to listOf("fatiha", "fatihah", "alfatiha", "فاتحہ", "الفاتحه", "حمد"),
        2 to listOf("baqarah", "baqara", "albaqarah", "بقرہ", "بقره", "البقره"),
        3 to listOf("imran", "aleimran", "aalimran", "عمران", "آل عمران"),
        4 to listOf("nisa", "alnisa", "نساء", "النساء"),
        12 to listOf("yusuf", "yousuf", "يوسف"),
        18 to listOf("kahf", "alkahf", "کہف", "الكهف"),
        19 to listOf("maryam", "mariam", "مريم"),
        36 to listOf("yaseen", "yasin", "ys", "يس", "یٰسین", "یاسین"),
        55 to listOf("rahman", "rehman", "alrahman", "رحمن", "رحمٰن", "الرحمن"),
        56 to listOf("waqiah", "waqia", "alwaqiah", "واقعہ", "الواقعه"),
        67 to listOf("mulk", "almulk", "ملک", "الملك"),
        78 to listOf("naba", "alnaba", "نبأ", "النبأ"),
        97 to listOf("qadr", "alqadr", "قدر", "القدر"),
        108 to listOf("kauthar", "kausar", "kawthar", "کوثر", "الكوثر"),
        109 to listOf("kafirun", "kafiroon", "کافرون", "الكافرون"),
        112 to listOf("ikhlas", "alikhlas", "tawheed", "اخلاص", "الاخلاص"),
        113 to listOf("falaq", "alfalaq", "فلق", "الفلق"),
        114 to listOf("nas", "naas", "alnas", "ناس", "الناس")
    )

    fun parse(rawQuery: String, surahs: List<Surah>): ParsedQuranReference? {
        if (surahs.isEmpty()) return null
        val normalizedInput = SearchTextNormalizer.normalizeDigits(rawQuery)
            .replace('：', ':')
            .trim()
        if (normalizedInput.isBlank()) return null

        // 1. Numeric forms like "2 3", "2:3", "2-3", "2/3", "Surah 2 Ayat 3"
        val numericMatch = PURE_NUMERIC_REF_REGEX.matchEntire(normalizedInput)
            ?: VERBOSE_NUMERIC_REF_REGEX.matchEntire(normalizedInput)
        if (numericMatch != null) {
            val sNum = numericMatch.groupValues[1].toIntOrNull() ?: return null
            val aNum = numericMatch.groupValues[2].toIntOrNull() ?: return null
            return validateAndBuild(sNum, aNum, surahs)
        }

        // 2. Named Surah + Ayat forms like "Surah Baqarah 3", "Al-Baqarah 2:3", "البقرة 3", "سورة البقرة 3"
        val namedMatch = NAMED_SURAH_WITH_AYAT_REGEX.matchEntire(normalizedInput)
        if (namedMatch != null) {
            val rawName = namedMatch.groupValues[1].trim()
            val aNum = namedMatch.groupValues[2].toIntOrNull()
            if (rawName.isNotBlank() && aNum != null) {
                val matchedSurah = findMatchingSurah(rawName, surahs)
                if (matchedSurah != null) {
                    return validateAndBuild(matchedSurah.number, aNum, surahs)
                }
            }
        }

        // 3. Single Surah name lookup if explicitly matching a Surah title (opens Ayat 1 preview card)
        val cleaned = normalizedInput
            .replace(Regex("^(surah|sura|سورة|سورہ|سوره)\\s+", RegexOption.IGNORE_CASE), "")
            .trim()
        val exactSurah = findMatchingSurah(cleaned, surahs, strict = true)
        if (exactSurah != null) {
            return ParsedQuranReference(
                surah = exactSurah,
                requestedSurahNumber = exactSurah.number,
                ayahNumber = 1,
                isValid = true
            )
        }

        return null
    }

    private fun validateAndBuild(
        surahNumber: Int,
        ayahNumber: Int,
        surahs: List<Surah>
    ): ParsedQuranReference {
        if (surahNumber !in 1..114) {
            return ParsedQuranReference(
                surah = null,
                requestedSurahNumber = surahNumber,
                ayahNumber = ayahNumber,
                isValid = false,
                validationMessage = "Invalid Surah number $surahNumber. Please choose a Surah between 1 and 114."
            )
        }
        val surah = surahs.firstOrNull { it.number == surahNumber }
            ?: return ParsedQuranReference(
                surah = null,
                requestedSurahNumber = surahNumber,
                ayahNumber = ayahNumber,
                isValid = false,
                validationMessage = "Surah $surahNumber was not found in local database."
            )

        if (ayahNumber !in 1..surah.ayahCount) {
            return ParsedQuranReference(
                surah = surah,
                requestedSurahNumber = surahNumber,
                ayahNumber = ayahNumber,
                isValid = false,
                validationMessage = "Surah ${surah.englishName} (${surah.number}) has ${surah.ayahCount} Ayahs — Ayat $ayahNumber is out of range."
            )
        }

        return ParsedQuranReference(
            surah = surah,
            requestedSurahNumber = surah.number,
            ayahNumber = ayahNumber,
            isValid = true
        )
    }

    fun findMatchingSurah(rawName: String, surahs: List<Surah>, strict: Boolean = false): Surah? {
        val normInput = normalizeSurahKey(rawName)
        if (normInput.length < 2) return null

        for (surah in surahs) {
            val aliases = buildAliasesForSurah(surah)
            if (aliases.any { it == normInput }) return surah
        }
        if (strict) return null

        var bestSurah: Surah? = null
        var bestScore = 0f
        for (surah in surahs) {
            val aliases = buildAliasesForSurah(surah)
            for (alias in aliases) {
                val sim = SearchTextNormalizer.fuzzyTokenSimilarity(normInput, alias)
                if (sim >= 0.80f && sim > bestScore) {
                    bestScore = sim
                    bestSurah = surah
                }
            }
        }
        return bestSurah
    }

    private fun buildAliasesForSurah(surah: Surah): List<String> {
        val list = ArrayList<String>(6)
        val en = normalizeSurahKey(surah.englishName)
        val tr = normalizeSurahKey(surah.englishMeaning)
        val ar = SearchTextNormalizer.normalizeArabicAndUrdu(surah.arabicName)
            .replace("سوره", "")
            .replace("ال", "")
            .replace(" ", "")
        val arFull = SearchTextNormalizer.normalizeArabicAndUrdu(surah.arabicName).replace(" ", "")
        list.add(en)
        list.add(tr)
        if (ar.isNotBlank()) list.add(ar)
        if (arFull.isNotBlank()) list.add(arFull)
        EXTRA_SURAH_ALIASES[surah.number]?.forEach { list.add(normalizeSurahKey(it)) }
        return list.filter { it.isNotBlank() }.distinct()
    }

    private fun normalizeSurahKey(raw: String): String {
        val arNorm = SearchTextNormalizer.normalizeArabicAndUrdu(raw)
        return arNorm
            .replace("-", "")
            .replace(" ", "")
            .removePrefix("al")
            .removePrefix("an")
            .removePrefix("ar")
            .removePrefix("as")
            .removePrefix("ash")
            .removePrefix("at")
            .removePrefix("az")
            .removePrefix("ال")
            .trim()
    }
}
