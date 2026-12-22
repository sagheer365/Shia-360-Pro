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
        114 to listOf("nas", "naas", "alnas", "ناس", "الناس"),
        // Additional Roman-Urdu Surah spellings (additive only)
        5 to listOf("maidah", "maida", "almaidah", "مائدہ"),
        6 to listOf("anam", "alanam", "انعام"),
        7 to listOf("araf", "alaraf", "اعراف"),
        9 to listOf("tawbah", "toba", "tauba", "توبہ"),
        10 to listOf("yunus", "younus", "یونس"),
        11 to listOf("hud", "hood", "ہود"),
        14 to listOf("ibrahim", "ibraheem", "ابراہیم"),
        17 to listOf("isra", "baniisrail", "بنی اسرائیل", "اسراء"),
        20 to listOf("taha", "taahaa", "طہ"),
        21 to listOf("anbiya", "anbia", "انبیاء"),
        22 to listOf("hajj", "haj", "حج"),
        23 to listOf("muminun", "momineen", "مومنون"),
        24 to listOf("nur", "noor", "نور"),
        25 to listOf("furqan", "فرقان"),
        31 to listOf("luqman", "lukman", "لقمان"),
        32 to listOf("sajdah", "sajda", "سجدہ"),
        33 to listOf("ahzab", "ahzaab", "احزاب"),
        34 to listOf("saba", "sabaa", "سبا"),
        40 to listOf("ghafir", "momin", "غافر", "مومن"),
        48 to listOf("fath", "fatah", "فتح"),
        49 to listOf("hujurat", "hujrat", "حجرات"),
        50 to listOf("qaf", "qaaf", "ق"),
        53 to listOf("najm", "نجم"),
        54 to listOf("qamar", "قمر"),
        57 to listOf("hadid", "hadeed", "حدید"),
        59 to listOf("hashr", "حشر"),
        62 to listOf("jumuah", "juma", "jumma", "جمعہ"),
        71 to listOf("nuh", "nooh", "نوح"),
        72 to listOf("jinn", "jin", "جن"),
        73 to listOf("muzzammil", "muzammil", "مزمل"),
        74 to listOf("muddaththir", "mudassir", "مدثر"),
        75 to listOf("qiyamah", "qayamat", "قیامت"),
        76 to listOf("insan", "insaan", "dahr", "دہر", "انسان"),
        87 to listOf("ala", "aala", "اعلی"),
        89 to listOf("fajr", "فجر"),
        91 to listOf("shams", "شمس"),
        92 to listOf("layl", "lail", "لیل"),
        93 to listOf("duha", "zuha", "ضحی"),
        94 to listOf("sharh", "inshirah", "alamnashrah", "انشراح", "شرح"),
        95 to listOf("tin", "teen", "تین"),
        96 to listOf("alaq", "علق"),
        99 to listOf("zalzalah", "zilzal", "زلزال"),
        103 to listOf("asr", "عصر"),
        105 to listOf("fil", "feel", "فیل"),
        106 to listOf("quraysh", "quraish", "قریش"),
        107 to listOf("maun", "maoon", "ماعون"),
        110 to listOf("nasr", "نصر"),
        111 to listOf("masad", "lahab", "لہب", "مسد")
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

        // 4. Additive Roman-Urdu natural reference fallback (e.g., "surah baqarah ki ayat 255", "para 30", "sura yaseen ki pehli ayat")
        return RomanUrduSearchBridge.parseRomanUrduReference(rawQuery, surahs)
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
