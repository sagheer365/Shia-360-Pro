package com.example.search

/**
 * Offline semantic & multilingual concept engine mapping Arabic, Urdu, English, and Roman-Urdu
 * Islamic terms into rich meaning-based concepts without network or LLM dependencies.
 * All concept triggers and signals are pre-normalized once at initialization for O(1) lookup.
 */
object SearchSemanticEngine {

    data class SemanticConcept(
        val id: String,
        val displayTitle: String,
        val queryTriggers: Set<String>,
        val contentSignals: Set<String>
    ) {
        val normalizedTriggers: Set<String> = queryTriggers
            .map { SearchTextNormalizer.normalizeForSearch(it) }
            .filter { it.isNotEmpty() }
            .toSet()

        val singleWordSignals: Set<String> = contentSignals
            .map { SearchTextNormalizer.normalizeForSearch(it) }
            .filter { it.isNotEmpty() && !it.contains(' ') }
            .toSet()

        val multiWordSignals: List<String> = contentSignals
            .map { SearchTextNormalizer.normalizeForSearch(it) }
            .filter { it.contains(' ') }
    }

    val concepts: List<SemanticConcept> = listOf(
        SemanticConcept(
            id = "GRIEF_SORROW_COMFORT",
            displayTitle = "Grief, Sorrow & Relief (غم و حزن)",
            queryTriggers = setOf(
                "gham", "gam", "ghum", "ghm", "grief", "sorrow", "sad", "sadness", "mourning",
                "bereavement", "depression", "cry", "weeping", "tears", "distress",
                "pareshani", "preshani", "museebat", "musibat", "dukh", "dard", "udasi",
                "غم", "حزن", "الحزن", "غمگین", "اداس", "اداسی", "پریشانی", "مصیبت", "رنج", "عزا", "نوحہ", "بكاء", "اشك"
            ),
            contentSignals = setOf(
                "grief", "grieve", "grieving", "sorrow", "sad", "sadness", "mourn", "mourning", "weeping", "tears", "distress",
                "hardship", "affliction", "calamity", "patience", "comfort", "solace", "relief",
                "misery", "anguish", "woe", "despair", "trouble", "help", "mercy",
                "غم", "حزن", "تحزن", "يحزنون", "اندوه", "پریشانی", "مصیبت", "صبر", "تسلی", "فریاد", "بكاء", "حزين", "هم", "كرب", "بلاء"
            )
        ),
        SemanticConcept(
            id = "PATIENCE_STEADFASTNESS",
            displayTitle = "Patience & Perseverance (صبر و استقامت)",
            queryTriggers = setOf(
                "sabr", "saber", "subr", "sabar", "sbr", "sabir", "patience", "patient", "steadfast", "perseverance",
                "endurance", "endure", "hardship", "trial", "trials", "difficulty", "mushkil",
                "صبر", "الصبر", "صبور", "صابر", "صابرين", "شکیبائی", "برداشت", "استقامت", "حوصلہ", "مشکل"
            ),
            contentSignals = setOf(
                "patience", "patient", "steadfast", "steadfastness", "persevere", "perseverance", "endure", "endurance",
                "trial", "trials", "hardship", "difficulty", "ease", "firm", "adversity",
                "صبر", "اصبر", "اصبروا", "صابر", "صابرين", "صبرك", "استقم", "آزمائش", "حوصلہ", "مشکل", "عسر"
            )
        ),
        SemanticConcept(
            id = "FORGIVENESS_REPENTANCE",
            displayTitle = "Forgiveness & Repentance (مغفرت و توبہ)",
            queryTriggers = setOf(
                "maghfirat", "magfirat", "maafi", "mafi", "gunah", "gunahon", "forgive",
                "forgiveness", "repent", "repentance", "tawbah", "tauba", "istighfar", "sin", "sins",
                "مغفرت", "المغفرة", "غفران", "استغفار", "توبہ", "معافی", "بخشش", "گناہ", "گناہوں", "ذنوب", "غفور"
            ),
            contentSignals = setOf(
                "forgive", "forgiveness", "pardoner", "pardon", "merciful", "repent", "repentance",
                "sin", "sins", "transgression", "iniquity", "cover", "mercy", "remission",
                "غفر", "اغفر", "مغفرت", "مغفره", "غفور", "توبه", "توب", "استغفر", "ذنب", "ذنوب", "خطا", "معافی", "بخش", "گناه"
            )
        ),
        SemanticConcept(
            id = "DIVINE_HELP_PROTECTION",
            displayTitle = "Help from Allah & Relief (مدد و پناہ)",
            queryTriggers = setOf(
                "madad", "help", "assistance", "relief", "ease", "protection", "hifazat", "refuge",
                "security", "rescue", "succor", "madadgar", "pareshani", "mushkil",
                "مدد", "نصرت", "پناہ", "حفاظت", "امان", "عافیت", "فریاد", "استعانة", "نصر"
            ),
            contentSignals = setOf(
                "help", "aid", "succor", "protect", "protection", "refuge", "shelter", "guardian",
                "defender", "relief", "ease", "deliver", "save", "rescuer", "trust",
                "نصر", "انصر", "عياذ", "اعوذ", "حفظ", "مدد", "پناه", "حفاظت", "عافيت", "غوث", "مستغاث", "فرج"
            )
        ),
        SemanticConcept(
            id = "RIZQ_PROVISION_BLESSING",
            displayTitle = "Sustenance & Provision (رزق و برکت)",
            queryTriggers = setOf(
                "rizq", "rizaq", "rzq", "sustenance", "provision", "provide", "wealth", "livelihood", "rozi",
                "izafa", "barakah", "barkat", "debt", "qarz",
                "رزق", "روزی", "معاش", "برکت", "کشادگی", "قرض", "وسعت"
            ),
            contentSignals = setOf(
                "sustenance", "provision", "provide", "bounty", "enrich", "abundance", "wealth",
                "blessing", "debt", "poverty", "sufficiency", "provider",
                "رزق", "ارزق", "يرزق", "رازق", "بركه", "بركت", "غني", "فضل", "روزی", "معیشت"
            )
        ),
        SemanticConcept(
            id = "HEALING_SHIFA_HEALTH",
            displayTitle = "Healing, Cure & Health (شفا و صحت)",
            queryTriggers = setOf(
                "shifa", "shafaa", "beemari", "bimari", "sehat", "health", "cure", "healing",
                "sick", "illness", "disease", "affliction",
                "شفا", "بیماری", "صحت", "عافیت", "مرض", "علاج", "تندرستی"
            ),
            contentSignals = setOf(
                "heal", "healing", "cure", "health", "wellness", "wellbeing", "sickness", "disease",
                "illness", "ailment", "afiyah", "recovery", "restoration",
                "شفا", "اشف", "شافي", "مرض", "سقم", "عافيه", "عافيت", "بیماری", "صحت"
            )
        ),
        SemanticConcept(
            id = "PARENTS_FAMILY",
            displayTitle = "Parents & Family (والدین و اہل و عیال)",
            queryTriggers = setOf(
                "walidain", "waliden", "parents", "mother", "father", "maa", "baap", "family",
                "children", "aulad",
                "والدین", "والدين", "ماں", "باپ", "اماں", "ابو", "اولاد", "اہل"
            ),
            contentSignals = setOf(
                "parent", "parents", "father", "mother", "offspring", "children", "kindness",
                "kindred", "family", "merciful unto them",
                "والدين", "والد", "والده", "ابوين", "ذريه", "اولاد", "اهل", "ماں باپ"
            )
        ),
        SemanticConcept(
            id = "SHAHADAT_KARBALA_ASHURA",
            displayTitle = "Martyrdom, Witness & Karbala (شہادت و کربلا)",
            queryTriggers = setOf(
                "shahadat", "shehadat", "shahaadat", "shahadt", "shadat", "martyrdom", "martyr", "martyrs",
                "shaheed", "shahid", "shuhada", "witness", "testimony", "gawahi",
                "karbala", "ashura", "muharram", "arbaeen", "aza", "azadari",
                "شہادت", "الشهادة", "شہید", "شہداء", "گواہ", "گواہی", "کربلا", "كربلاء", "عاشورا", "اربعین", "محرم", "مظلوم"
            ),
            contentSignals = setOf(
                "martyr", "martyrdom", "martyrs", "slain", "witness", "witnesses", "testify", "testimony",
                "karbala", "ashura", "muharram", "arbaeen", "sacrifice", "oppressed", "thirst", "euphrates", "husayn", "hussain",
                "شهاده", "شهادت", "شهيد", "شهداء", "شاهد", "گواه", "گواهي", "كربلاء", "كربلا", "عاشورا", "اربعين", "قتيل", "مظلوم", "محرم"
            )
        ),
        SemanticConcept(
            id = "DUA_SUPPLICATION",
            displayTitle = "Supplication & Calling Upon Allah (دعا و مناجات)",
            queryTriggers = setOf(
                "dua", "duaa", "supplication", "supplicate", "call", "munajat", "prayer",
                "دعا", "دعاء", "الدعاء", "مناجات", "توسل", "فریاد"
            ),
            contentSignals = setOf(
                "supplicate", "supplication", "beseech", "call upon", "invoke", "respond", "answer",
                "entreaty", "prayer", "lord",
                "دعا", "ادعو", "ادعوني", "اجيب", "اللهم", "الهي", "مولاي", "يا رب", "ربنا"
            )
        ),
        SemanticConcept(
            id = "NAMAZ_SALAT",
            displayTitle = "Prayer / Salat / Namaz (نماز و صلاة)",
            queryTriggers = setOf(
                "namaz", "salat", "salah", "prayer", "prayers", "rakat", "ruku", "sujood", "sajdah",
                "qunoot", "fajr", "dhuhr", "asr", "maghrib", "isha", "tahajjud", "shab", "ghufayla",
                "نماز", "صلاة", "صلوۃ", "رکت", "رکوع", "سجدہ", "قنوت", "فجر", "ظہر", "عصر", "مغرب", "عشاء", "تہجد"
            ),
            contentSignals = setOf(
                "prayer", "salat", "rakat", "rakats", "niyyat", "ruku", "sajdah", "tashahhud",
                "salam", "qunoot", "wajib", "mustahab", "qiyam", "bow", "prostrate",
                "صلاه", "اقيموا", "نماز", "ركعت", "ركوع", "سجده", "قنوت", "تشهد", "نيت", "تکبیر"
            )
        ),
        SemanticConcept(
            id = "KNOWLEDGE_GUIDANCE_QURAN",
            displayTitle = "Knowledge, Guidance & Light (علم و ہدایت)",
            queryTriggers = setOf(
                "ilm", "knowledge", "wisdom", "guidance", "hidayat", "light", "noor", "truth",
                "haq", "quran", "علم", "حکمت", "ہدایت", "نور", "حق"
            ),
            contentSignals = setOf(
                "knowledge", "wisdom", "guidance", "guide", "straight path", "light", "enlighten",
                "truth", "understanding", "sign",
                "علم", "حكمه", "هدي", "هدايت", "نور", "صراط المستقيم", "حق", "حکمت"
            )
        ),
        SemanticConcept(
            id = "MERCY_GRATITUDE_TRUST",
            displayTitle = "Mercy, Gratitude & Trust in Allah (رحمت، شکر و توکل)",
            queryTriggers = setOf(
                "rahmat", "mercy", "merciful", "shukr", "gratitude", "thankful", "tawakkul", "trust",
                "رحمت", "رحیم", "شکر", "توکل"
            ),
            contentSignals = setOf(
                "mercy", "merciful", "compassion", "compassionate", "grateful", "thankful", "thanks", "gratitude", "trust", "rely",
                "رحمت", "رحمه", "رحيم", "رحمن", "شكر", "شاكر", "توكل", "وكيل"
            )
        ),
        SemanticConcept(
            id = "FASTING_TRAVEL_MASAIL",
            displayTitle = "Traveler's Fast & Fasting Rulings (مسافر کے روزے کے احکام)",
            queryTriggers = setOf(
                "safar", "musafir", "roza", "rozay", "roze", "fast", "fasting", "travelling", "traveling", "travel",
                "سفر", "مسافر", "روزہ", "روزے", "روزوں", "حد ترخص"
            ),
            contentSignals = setOf(
                "safar", "musafir", "roza", "fast", "fasting", "travelling",
                "سفر", "مسافر", "روزہ", "روزے", "قصر", "وطن", "حد ترخص", "کفارہ", "ظہر سے پہلے", "ظہر کے بعد"
            )
        ),
        SemanticConcept(
            id = "TAQLID_FIQH_MASAIL",
            displayTitle = "Taqlid & Mujtahid Rulings (احکام تقلید)",
            queryTriggers = setOf(
                "taqlid", "taqleed", "mujtahid", "aalam", "fatwa", "ihtiyat", "sistani",
                "تقلید", "مجتہد", "اعلم", "فتوی", "احتیاط", "سیستانی"
            ),
            contentSignals = setOf(
                "taqlid", "taqleed", "mujtahid", "fatwa",
                "تقلید", "مجتہد", "اعلم", "فتوی", "احتیاط واجب", "احتیاط مستحب", "مقلد"
            )
        ),
        SemanticConcept(
            id = "TAHARAT_WATER_NAJASAT_MASAIL",
            displayTitle = "Taharat, Water & Najasat Rulings (احکام طہارت، پانی اور نجاسات)",
            queryTriggers = setOf(
                "taharat", "kur", "qalil", "qaleel", "muzaf", "mutlaq", "najasat", "najis", "istibra", "peshab", "pakhana",
                "طہارت", "پانی", "کُر", "قلیل", "مضاف", "مطلق", "جاری", "بارش", "کنویں", "نجاسات", "نجس", "استبراء", "بیت الخلاء"
            ),
            contentSignals = setOf(
                "taharat", "kur", "qalil", "najasat", "istibra",
                "طہارت", "کُر", "قلیل", "مضاف", "مطلق", "جاری", "بارش", "نجس", "پاک", "استبراء", "بیت الخلاء", "پیشاب", "پاخانہ"
            )
        )
    )

    /**
     * Fast O(1) token set check + pre-normalized multi-word check without per-document regex allocations.
     */
    fun extractDocumentConceptTags(
        normalizedText: String,
        rawTokens: Set<String>,
        stemTokens: Set<String> = emptySet()
    ): String {
        if (normalizedText.isBlank()) return ""
        val matched = ArrayList<String>(4)
        for (concept in concepts) {
            var found = false
            for (sig in concept.singleWordSignals) {
                if (rawTokens.contains(sig) || (stemTokens.isNotEmpty() && stemTokens.contains(sig))) {
                    found = true
                    break
                }
            }
            if (!found) {
                for (multiSig in concept.multiWordSignals) {
                    if (normalizedText.contains(multiSig)) {
                        found = true
                        break
                    }
                }
            }
            if (found) {
                matched.add(concept.id)
            }
        }
        return matched.joinToString(" ")
    }

    /**
     * Identifies concepts triggered by the user's query (including fuzzy token checks on pre-normalized triggers).
     */
    fun resolveQueryConcepts(queryTokens: List<String>, normalizedQuery: String): List<SemanticConcept> {
        if (queryTokens.isEmpty()) return emptyList()
        return concepts.filter { concept ->
            concept.normalizedTriggers.any { normTrig ->
                normalizedQuery.contains(normTrig) ||
                    queryTokens.any { qt ->
                        qt == normTrig ||
                            SearchTextNormalizer.fuzzyTokenSimilarity(qt, normTrig) >= 0.82f
                    }
            }
        }
    }

    /**
     * Expanded query keywords (only added for scoring documents that match literal/stem signals).
     */
    fun buildExpandedSignalTokens(matchedConcepts: List<SemanticConcept>): Set<String> {
        val result = LinkedHashSet<String>()
        for (concept in matchedConcepts) {
            for (sig in concept.singleWordSignals) {
                if (sig.length >= 3) result.add(sig)
            }
            for (sig in concept.multiWordSignals) {
                if (sig.length >= 3) result.add(sig)
            }
        }
        return result
    }
}
