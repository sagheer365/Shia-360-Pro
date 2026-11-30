package com.example.data.repository

import com.example.notifications.ShiaPrayerTimeCalculator
import java.util.Calendar
import java.util.TimeZone

enum class ShiaEventType(val labelEn: String, val labelUr: String, val labelAr: String) {
    WILADAT("Wiladat (Birth)", "ولادت باسعادت", "ولادة مباركة"),
    SHAHADAT("Shahadat / Wafat (Martyrdom)", "شہادت / یومِ عزا", "شهادة / وفاة"),
    EID("Eid & Auspicious Occasion", "عید و جشنِ اسلامی", "عيد ومناسبة مباركة"),
    OCCASION("Islamic Occasion", "اسلامی مناسبت", "مناسبة إسلامية")
}

enum class ShiaEventCategory(val labelEn: String, val labelUr: String) {
    MASUMEEN("14 Masumeen (ع)", "چودہ معصومینؑ"),
    SHUHADA_KARBALA("Shuhada-e-Karbala & Ahlul Bayt (ع)", "شہدائے کربلا و اہلِ بیتؑ"),
    ISLAMIC_OCCASION("Shia Islamic Occasions", "اہم شیعہ اسلامی مناسبات")
}

data class ShiaIslamicEvent(
    val id: String,
    val personalityNameEn: String,
    val personalityNameUr: String,
    val personalityNameAr: String,
    val eventType: ShiaEventType,
    val category: ShiaEventCategory,
    val occasionFilterTag: String = "ALL", // "WILADAT", "SHAHADAT", "EID", "AYYAM_E_AZA", "OCCASION"
    val hijriMonth: Int, // 1 = Muharram .. 12 = Dhul-Hijjah
    val hijriDay: Int,   // 1 .. 30
    val hijriYearText: String,
    val isDisputedDate: Boolean = false,
    val alternativeDateNote: String = "",
    val referenceSources: String = "Sheikh Abbas Qummi, Mafatih al-Jinan; Sheikh al-Mufid, Kitab al-Irshad; Allama Majlisi, Bihar al-Anwar",
    val shortBiographyEn: String,
    val shortBiographyUr: String,
    val historicalInfoEn: String,
    val historicalInfoUr: String,
    val relatedDuaZiaratId: String = "",
    val relatedDuaZiaratTitle: String = "",
    val customTitleUr: String = "",
    val customMessageUr: String = "",
    val customTitleAr: String = "",
    val customMessageAr: String = "",
    val customTitleEn: String = "",
    val customMessageEn: String = ""
) {
    fun hijriDateFormattedUr(): String {
        val monthName = ShiaPrayerTimeCalculator.urduHijriMonthName(hijriMonth)
        return "$hijriDay $monthName"
    }

    fun hijriDateFormattedEn(): String {
        val monthName = ShiaPrayerTimeCalculator.englishHijriMonthName(hijriMonth)
        return "$hijriDay $monthName"
    }

    fun matchesFilter(filterKey: String): Boolean = when (filterKey.uppercase()) {
        "ALL" -> true
        "WILADAT" -> eventType == ShiaEventType.WILADAT
        "SHAHADAT" -> eventType == ShiaEventType.SHAHADAT
        "EID" -> eventType == ShiaEventType.EID || occasionFilterTag == "EID"
        "AYYAM_E_AZA" -> occasionFilterTag == "AYYAM_E_AZA" || (eventType == ShiaEventType.SHAHADAT && hijriMonth in listOf(1, 2, 5, 6))
        "OCCASION" -> eventType == ShiaEventType.OCCASION || occasionFilterTag == "OCCASION"
        else -> true
    }

    fun matchesSearch(query: String): Boolean {
        val q = query.trim().lowercase()
        if (q.isEmpty()) return true
        return personalityNameEn.lowercase().contains(q) ||
            personalityNameUr.contains(q) ||
            personalityNameAr.contains(q) ||
            hijriDateFormattedEn().lowercase().contains(q) ||
            hijriDateFormattedUr().contains(q) ||
            shortBiographyEn.lowercase().contains(q) ||
            shortBiographyUr.contains(q) ||
            eventType.labelEn.lowercase().contains(q) ||
            eventType.labelUr.contains(q)
    }

    fun shortEnglishTagline(): String = when (id) {
        "prophet_muhammad_wiladat" -> "Happy Birthday Prophet Muhammad ﷺ"
        "prophet_muhammad_wafat" -> "Youm-e-Wafat Prophet Muhammad ﷺ"
        "imam_ali_wiladat" -> "Happy Birthday Mola Ali (ع)"
        "imam_ali_shahadat" -> "Youm-e-Shahadat Mola Ali (ع)"
        "fatima_zahra_wiladat" -> "Happy Birthday Bibi Fatima Zahra (س)"
        "fatima_zahra_shahadat_75", "fatima_zahra_shahadat_95" -> "Youm-e-Shahadat Bibi Fatima Zahra (س)"
        "imam_hasan_wiladat" -> "Happy Birthday Imam Hassan (ع)"
        "imam_hasan_shahadat" -> "Youm-e-Shahadat Imam Hassan (ع)"
        "imam_hussain_wiladat" -> "Happy Birthday Imam Hussain (ع)"
        "imam_hussain_shahadat" -> "Youm-e-Ashura — Imam Hussain (ع)"
        "imam_sajjad_wiladat" -> "Happy Birthday Imam Zain ul Abideen (ع)"
        "imam_sajjad_shahadat" -> "Youm-e-Shahadat Imam Zain ul Abideen (ع)"
        "imam_baqir_wiladat" -> "Happy Birthday Imam Muhammad Baqir (ع)"
        "imam_baqir_shahadat" -> "Youm-e-Shahadat Imam Muhammad Baqir (ع)"
        "imam_sadiq_wiladat" -> "Happy Birthday Imam Jafar Sadiq (ع)"
        "imam_sadiq_shahadat" -> "Youm-e-Shahadat Imam Jafar Sadiq (ع)"
        "imam_kazim_wiladat" -> "Happy Birthday Imam Musa Kazim (ع)"
        "imam_kazim_shahadat" -> "Youm-e-Shahadat Imam Musa Kazim (ع)"
        "imam_reza_wiladat" -> "Happy Birthday Imam Ali Raza (ع)"
        "imam_reza_shahadat" -> "Youm-e-Shahadat Imam Ali Raza (ع)"
        "imam_jawad_wiladat" -> "Happy Birthday Imam Muhammad Taqi (ع)"
        "imam_jawad_shahadat" -> "Youm-e-Shahadat Imam Muhammad Taqi (ع)"
        "imam_hadi_wiladat" -> "Happy Birthday Imam Ali Naqi (ع)"
        "imam_hadi_shahadat" -> "Youm-e-Shahadat Imam Ali Naqi (ع)"
        "imam_askari_wiladat" -> "Happy Birthday Imam Hassan Askari (ع)"
        "imam_askari_shahadat" -> "Youm-e-Shahadat Imam Hassan Askari (ع)"
        "imam_mahdi_wiladat" -> "Happy Birthday Imam Mahdi (عج)"
        "hazrat_abbas_wiladat" -> "Happy Birthday Hazrat Abbas Alamdar (ع)"
        "hazrat_abbas_shahadat" -> "Youm-e-Shahadat Hazrat Abbas Alamdar (ع)"
        "hazrat_ali_akbar_wiladat" -> "Happy Birthday Shahzada Ali Akbar (ع)"
        "hazrat_ali_asghar_wiladat" -> "Happy Birthday Shahzada Ali Asghar (ع)"
        "hazrat_qasim_wiladat" -> "Happy Birthday Shahzada Qasim (ع)"
        "muslim_ibn_aqeel_shahadat" -> "Youm-e-Shahadat Hazrat Muslim ibn Aqeel (ع)"
        "habib_hurr_ansar_karbala" -> "Shuhada-e-Karbala (ع)"
        "hazrat_zainab_wiladat" -> "Happy Birthday Bibi Zainab (س)"
        "hazrat_zainab_wafat" -> "Youm-e-Wafat Bibi Zainab (س)"
        "ummul_baneen_wafat" -> "Youm-e-Wafat Hazrat Ummul Baneen (س)"
        "hazrat_sakina_ruqayya_shahadat" -> "Youm-e-Shahadat Bibi Sakina (س)"
        "hazrat_rabab_wafat" -> "Youm-e-Wafat Bibi Rabab (س)"
        "first_muharram_aza_start" -> "Ayyam-e-Aza Muharram"
        "arbaeen_imam_hussain" -> "Arbaeen Imam Hussain (ع)"
        "khadija_kubra_wafat" -> "Youm-e-Wafat Bibi Khadija (س)"
        "laylatul_qadr_19" -> "Shab-e-Qadr & Zarbat Mola Ali (ع)"
        "laylatul_qadr_23" -> "Laylatul Qadr Mubarak"
        "eid_ul_fitr" -> "Eid ul-Fitr Mubarak"
        "fatima_masuma_wiladat" -> "Happy Birthday Bibi Fatima Masuma (س)"
        "fatima_masuma_wafat" -> "Youm-e-Wafat Bibi Fatima Masuma (س)"
        "eid_ul_adha" -> "Eid ul-Adha Mubarak"
        "eid_al_ghadir" -> "Eid-e-Ghadir Mubarak — Mola Ali (ع)"
        "eid_al_mubahila" -> "Eid-e-Mubahila Mubarak"
        else -> when (eventType) {
            ShiaEventType.WILADAT -> "Happy Birthday $personalityNameEn"
            ShiaEventType.EID -> "$personalityNameEn Mubarak"
            ShiaEventType.SHAHADAT -> "Youm-e-Shahadat $personalityNameEn"
            ShiaEventType.OCCASION -> personalityNameEn
        }
    }

    fun buildPolishedUrduHeading(daysBefore: Int = 0): String {
        val dayPrefix = when (daysBefore) {
            0 -> "آج"
            1 -> "کل"
            else -> "$daysBefore دن بعد"
        }
        return when (eventType) {
            ShiaEventType.WILADAT -> "🌙 $dayPrefix $personalityNameUr کی ولادت کا دن ہے، مبارک ہو!"
            ShiaEventType.EID -> "🌙 $dayPrefix $personalityNameUr کا بابرکت دن ہے، مبارک ہو!"
            ShiaEventType.SHAHADAT -> "🖤 $dayPrefix $personalityNameUr کی شہادت کا دن ہے"
            ShiaEventType.OCCASION -> "✨ $dayPrefix $personalityNameUr کا بابرکت دن ہے"
        }
    }

    fun buildNotificationTitle(language: String = "URDU", daysBefore: Int = 0): String {
        val lang = language.uppercase()
        if (lang == "ARABIC" || lang == "AR") {
            return if (daysBefore == 0) {
                customTitleAr.ifBlank {
                    when (eventType) {
                        ShiaEventType.WILADAT, ShiaEventType.EID -> "🌙 اليوم ذكرى ولادة $personalityNameAr مباركة • ${shortEnglishTagline()}"
                        ShiaEventType.SHAHADAT -> "🖤 اليوم ذكرى شهادة $personalityNameAr • ${shortEnglishTagline()}"
                        ShiaEventType.OCCASION -> "✨ اليوم مناسبة $personalityNameAr • ${shortEnglishTagline()}"
                    }
                }
            } else if (daysBefore == 1) {
                when (eventType) {
                    ShiaEventType.WILADAT, ShiaEventType.EID -> "🌙 غداً ذكرى ولادة $personalityNameAr مباركة • ${shortEnglishTagline()}"
                    ShiaEventType.SHAHADAT -> "🥀 غداً ذكرى شهادة $personalityNameAr • ${shortEnglishTagline()}"
                    ShiaEventType.OCCASION -> "✨ غداً مناسبة $personalityNameAr • ${shortEnglishTagline()}"
                }
            } else {
                "✨ بعد $daysBefore أيام: $personalityNameAr • ${shortEnglishTagline()}"
            }
        }
        return "${buildPolishedUrduHeading(daysBefore)} • ${shortEnglishTagline()}"
    }

    fun buildNotificationBody(language: String = "URDU", daysBefore: Int = 0): String {
        val lang = language.uppercase()
        val tagline = shortEnglishTagline()
        if (lang == "ARABIC" || lang == "AR") {
            return if (daysBefore == 0) {
                customMessageAr.ifBlank {
                    when (eventType) {
                        ShiaEventType.WILADAT, ShiaEventType.EID -> "💚 نبارك لجميع المؤمنين ذكرى $personalityNameAr (${hijriDateFormattedUr()}) — $tagline"
                        ShiaEventType.SHAHADAT -> "😭 نعزي صاحب العصر والزمان (عج) وجميع المؤمنين بذكرى شهادة $personalityNameAr (${hijriDateFormattedUr()}) — $tagline"
                        ShiaEventType.OCCASION -> "🌸 اليوم مناسبة $personalityNameAr (${hijriDateFormattedUr()}) — $tagline"
                    }
                }
            } else {
                when (eventType) {
                    ShiaEventType.WILADAT, ShiaEventType.EID -> "🌸 غداً (${hijriDateFormattedUr()}) ذكرى ولادة $personalityNameAr مباركة — $tagline"
                    ShiaEventType.SHAHADAT -> "💔 غداً (${hijriDateFormattedUr()}) ذكرى شهادة $personalityNameAr — $tagline"
                    ShiaEventType.OCCASION -> "🌸 غداً (${hijriDateFormattedUr()}) مناسبة $personalityNameAr — $tagline"
                }
            }
        }

        return when (daysBefore) {
            0 -> when (eventType) {
                ShiaEventType.WILADAT ->
                    "💚 آج (${hijriDateFormattedUr()}) کو $personalityNameUr کی ولادت باسعادت کا دن ہے، آپ کو اور تمام مومنین کو دل کی گہرائیوں سے مبارک ہو! — $tagline"
                ShiaEventType.EID ->
                    "💚 آج (${hijriDateFormattedUr()}) کو $personalityNameUr کا مبارک دن ہے، تمام مومنین کو دل کی گہرائیوں سے مبارک ہو! — $tagline"
                ShiaEventType.SHAHADAT ->
                    "😭 آج (${hijriDateFormattedUr()}) کو $personalityNameUr کی شہادت کا غمگین دن ہے۔ امامِ زمانہ (عج) اور تمام مومنین کو تعزیت پیش کرتے ہیں۔ — $tagline"
                ShiaEventType.OCCASION ->
                    "🌸 آج (${hijriDateFormattedUr()}) کو $personalityNameUr کا بابرکت دن ہے۔ اللہ تعالیٰ تمام مومنین کی عبادات قبول فرمائے۔ — $tagline"
            }
            1 -> when (eventType) {
                ShiaEventType.WILADAT ->
                    "💚 کل (${hijriDateFormattedUr()}) کو $personalityNameUr کی ولادت باسعادت کا دن ہے، آپ کو اور تمام مومنین کو بہت مبارک ہو! — $tagline"
                ShiaEventType.EID ->
                    "💚 کل (${hijriDateFormattedUr()}) کو $personalityNameUr کا بابرکت دن ہے، آپ کو اور تمام مومنین کو پیشگی مبارک ہو! — $tagline"
                ShiaEventType.SHAHADAT ->
                    "😭 کل (${hijriDateFormattedUr()}) کو $personalityNameUr کی شہادت کا دن ہے۔ امامِ زمانہ (عج) اور تمام مومنین کو تعزیت پیش کرتے ہیں۔ — $tagline"
                ShiaEventType.OCCASION ->
                    "🌸 کل (${hijriDateFormattedUr()}) کو $personalityNameUr کا بابرکت دن ہے۔ اللہ تعالیٰ تمام مومنین کی عبادات قبول فرمائے۔ — $tagline"
            }
            else -> when (eventType) {
                ShiaEventType.WILADAT, ShiaEventType.EID ->
                    "💚 $daysBefore دن بعد (${hijriDateFormattedUr()}) کو $personalityNameUr کی ولادت باسعادت کا دن ہے، مبارک ہو! — $tagline"
                ShiaEventType.SHAHADAT ->
                    "💔 $daysBefore دن بعد (${hijriDateFormattedUr()}) کو $personalityNameUr کی شہادت کا دن ہے۔ — $tagline"
                ShiaEventType.OCCASION ->
                    "🌸 $daysBefore دن بعد (${hijriDateFormattedUr()}) کو $personalityNameUr کا بابرکت دن ہے۔ — $tagline"
            }
        }
    }
}

object ShiaIslamicEventsRepository {

    val allEvents: List<ShiaIslamicEvent> = listOf(
        // =========================================================================
        // A. 14 MASUMEEN (ع) — WILADAT & SHAHADAT
        // =========================================================================

        // 1. Prophet Muhammad ﷺ
        ShiaIslamicEvent(
            id = "prophet_muhammad_wiladat",
            personalityNameEn = "Prophet Muhammad ﷺ (Eid-e-Milad-un-Nabi)",
            personalityNameUr = "خاتم النبیین حضرت محمد مصطفیٰ ﷺ (عید میلاد النبی)",
            personalityNameAr = "النبي الأكرم محمد المصطفى ﷺ (المولد النبوي الشريف)",
            eventType = ShiaEventType.WILADAT,
            category = ShiaEventCategory.MASUMEEN,
            occasionFilterTag = "EID",
            hijriMonth = 3,
            hijriDay = 17,
            hijriYearText = "Year of the Elephant (570 CE)",
            isDisputedDate = false,
            alternativeDateNote = "17 Rabi al-Awwal is the consensus date in Imami Shia sources (Al-Kulayni, Al-Kafi; Sheikh al-Mufid, Al-Irshad). Sunni tradition observes 12 Rabi al-Awwal.",
            referenceSources = "Al-Kulayni, Al-Kafi, Vol. 1; Sheikh al-Mufid, Kitab al-Irshad; Sheikh Abbas Qummi, Mafatih al-Jinan",
            shortBiographyEn = "The Seal of the Prophets and Messenger of Allah, sent as a mercy to all worlds (Rahmatul-lil-Alameen).",
            shortBiographyUr = "سید المرسلین، خاتم النبیین حضرت محمد مصطفیٰ ﷺ اللہ تعالیٰ کے آخری نبی اور تمام جہانوں کے لیے رحمت للعالمین ہیں۔",
            historicalInfoEn = "Born in Makkah on Friday at dawn, 17th Rabi al-Awwal in the Year of the Elephant, coinciding with the birth of his 6th successor Imam Jafar al-Sadiq (AS).",
            historicalInfoUr = "مکہ مکرمہ میں ١٧ ربیع الاول عام الفیل کو طلوعِ فجر کے وقت آپ ﷺ کی ولادت باسعادت ہوئی۔ اسی تاریخ کو امام جعفر صادقؑ کی بھی ولادت ہوئی۔",
            relatedDuaZiaratId = "ziarat_prophet_madinah",
            relatedDuaZiaratTitle = "Ziyarat of Prophet Muhammad ﷺ",
            customTitleUr = "🌙 جشنِ ولادتِ رسولِ اکرم ﷺ مبارک",
            customMessageUr = "💚 آج رحمت للعالمین حضرت محمد مصطفیٰ ﷺ اور امام جعفر صادقؑ کی ولادت باسعادت ہے۔ تمام مومنین کو دل کی گہرائیوں سے مبارکباد۔"
        ),
        ShiaIslamicEvent(
            id = "prophet_muhammad_wafat",
            personalityNameEn = "Prophet Muhammad ﷺ",
            personalityNameUr = "رسولِ اکرم حضرت محمد مصطفیٰ ﷺ",
            personalityNameAr = "رسول الله محمد المصطفى ﷺ",
            eventType = ShiaEventType.SHAHADAT,
            category = ShiaEventCategory.MASUMEEN,
            occasionFilterTag = "AYYAM_E_AZA",
            hijriMonth = 2,
            hijriDay = 28,
            hijriYearText = "11 AH (632 CE)",
            isDisputedDate = false,
            alternativeDateNote = "28 Safar 11 AH is the authoritative Shia date of the passing/martyrdom of the Holy Prophet ﷺ.",
            referenceSources = "Sheikh al-Mufid, Kitab al-Irshad; Allama Majlisi, Bihar al-Anwar, Vol. 22; Mafatih al-Jinan",
            shortBiographyEn = "After 23 years of prophetic mission establishing Tawhid and appointing Imam Ali (AS) at Ghadir Khumm, the Holy Prophet ﷺ departed this world in Madinah.",
            shortBiographyUr = "تیئیس سال تک دینِ اسلام کی تبلیغ اور غدیرِ خم میں ولایتِ امیرالمؤمنینؑ کے اعلان کے بعد آپ ﷺ نے مدینہ منورہ میں رحلت فرمائی۔",
            historicalInfoEn = "Passed away in Madinah on 28th Safar 11 AH. Imam Ali (AS) performed his sacred Ghusl, Kafan, and burial in his house (now Masjid al-Nabawi).",
            historicalInfoUr = "٢٨ صفر ١١ ہجری کو مدینہ منورہ میں آپ ﷺ کی رحلت/شہادت ہوئی۔ امیرالمؤمنین حضرت علیؑ نے آپ ﷺ کو غسل و کفن دیا۔",
            relatedDuaZiaratId = "ziarat_prophet_madinah",
            relatedDuaZiaratTitle = "Ziyarat of Prophet Muhammad ﷺ",
            customTitleUr = "🖤 آج یومِ رحلتِ رسولِ خدا ﷺ ہے",
            customMessageUr = "😭 آج خاتم النبیین حضرت محمد مصطفیٰ ﷺ کی رحلت کا غمگین دن ہے۔ امامِ زمانہ (عج) اور تمام مومنین کو تعزیت پیش کرتے ہیں۔"
        ),

        // 2. Imam Ali (ع)
        ShiaIslamicEvent(
            id = "imam_ali_wiladat",
            personalityNameEn = "Imam Ali ibn Abi Talib (ع)",
            personalityNameUr = "امیرالمؤمنین مولا علیؑ",
            personalityNameAr = "أمير المؤمنين الإمام علي بن أبي طالب (ع)",
            eventType = ShiaEventType.WILADAT,
            category = ShiaEventCategory.MASUMEEN,
            hijriMonth = 7,
            hijriDay = 13,
            hijriYearText = "30 Year of the Elephant (600 CE)",
            isDisputedDate = false,
            alternativeDateNote = "Universally recorded on 13 Rajab inside the Holy Ka'bah.",
            referenceSources = "Sheikh al-Mufid, Kitab al-Irshad; Ibn Shahrashub, Manaqib Aal Abi Talib; Mafatih al-Jinan",
            shortBiographyEn = "The First Infallible Imam, Commander of the Faithful (Amir al-Mu'minin), cousin and successor of Prophet Muhammad ﷺ.",
            shortBiographyUr = "پہلے معصوم امام، امیرالمؤمنین، وصیِ رسولِ خدا ﷺ اور مولودِ کعبہ حضرت مولا علی ابن ابی طالب علیہ السلام۔",
            historicalInfoEn = "Miraculously born inside the sacred Ka'bah in Makkah on Friday, 13th Rajab, an honor granted to no one before or after him.",
            historicalInfoUr = "١٣ رجب المرجب کو خانہ کعبہ کے اندر آپؑ کی معجزانہ ولادت ہوئی جو تاریخِ انسانیت میں صرف آپؑ ہی کا شرف ہے۔",
            relatedDuaZiaratId = "ziarat_aminullah",
            relatedDuaZiaratTitle = "Ziyarat Aminullah",
            customTitleUr = "🌙 آج مولا علیؑ کی ولادت کا دن ہے، مبارک ہو!",
            customMessageUr = "💚 آج مولودِ کعبہ امیرالمؤمنین حضرت مولا علیؑ کی ولادت باسعادت کا دن ہے۔ آپ کو اور تمام مومنین کو دل کی گہرائیوں سے مبارک ہو!"
        ),
        ShiaIslamicEvent(
            id = "imam_ali_shahadat",
            personalityNameEn = "Imam Ali ibn Abi Talib (ع)",
            personalityNameUr = "مولا علیؑ",
            personalityNameAr = "الإمام أمير المؤمنين علي (ع)",
            eventType = ShiaEventType.SHAHADAT,
            category = ShiaEventCategory.MASUMEEN,
            hijriMonth = 9,
            hijriDay = 21,
            hijriYearText = "40 AH (661 CE)",
            isDisputedDate = false,
            alternativeDateNote = "Struck on 19 Ramadan at dawn in Masjid al-Kufa; attained martyrdom on 21 Ramadan 40 AH.",
            referenceSources = "Sheikh al-Mufid, Kitab al-Irshad; Al-Kulayni, Al-Kafi; Mafatih al-Jinan",
            shortBiographyEn = "Amir al-Mu'minin (AS), the embodiment of divine justice, knowledge, and courage, martyred while in prostration during Fajr prayer.",
            shortBiographyUr = "امیرالمؤمنین حضرت امام علیؑ نے مسجدِ کوفہ میں حالتِ سجدہ میں ضربت کھائی اور فزت و رب الکعبہ کی صدا بلند کی۔",
            historicalInfoEn = "Struck with a poisoned sword by Ibn Muljam on the morning of 19th Ramadan and martyred on the night of 21st Ramadan 40 AH; buried in Najaf al-Ashraf.",
            historicalInfoUr = "١٩ رمضان کو مسجدِ کوفہ میں نمازِ فجر کے سجدے میں ضربت لگی اور ٢١ رمضان ٤٠ ہجری کو شہادت پائی۔ آپؑ کا روضہ نجفِ اشرف میں ہے۔",
            relatedDuaZiaratId = "ziarat_imam_ali_21_ramadan",
            relatedDuaZiaratTitle = "Ziyarat of Imam Ali (ع) on 21st Ramadan",
            customTitleUr = "🖤 آج یومِ شہادتِ مولا علیؑ ہے",
            customMessageUr = "😭 آج امیرالمؤمنین حضرت امام علیؑ کی شہادت کا غمگین دن ہے۔ تمام مومنین و مومنات کو تعزیت پیش کرتے ہیں۔ یا علیؑ!",
            customTitleAr = "🖤 اليوم ذكرى شهادة أمير المؤمنين الإمام علي (ع)",
            customMessageAr = "😭 نعزي صاحب العصر والزمان (عج) وجميع المؤمنين بذكرى استشهاد مولى الموحدين الإمام علي بن أبي طالب (ع). يا علي!",
            customTitleEn = "🖤 Today is the Shahadat of Imam Ali (ع)",
            customMessageEn = "😭 Today marks the sorrowful martyrdom anniversary of Amir al-Mu'minin Imam Ali (ع). Condolences to all believers. Ya Ali (ع)!"
        ),

        // 3. Bibi Fatima Zahra (س)
        ShiaIslamicEvent(
            id = "fatima_zahra_wiladat",
            personalityNameEn = "Bibi Fatima Zahra (س)",
            personalityNameUr = "سیدہ فاطمہ زہراؑ",
            personalityNameAr = "السيدة فاطمة الزهراء (س)",
            eventType = ShiaEventType.WILADAT,
            category = ShiaEventCategory.MASUMEEN,
            hijriMonth = 6,
            hijriDay = 20,
            hijriYearText = "5th Year after Bi'thah",
            isDisputedDate = false,
            alternativeDateNote = "20 Jumada al-Thani is the established Imami Shia date of her blessed birth.",
            referenceSources = "Al-Kulayni, Al-Kafi; Sheikh al-Tusi, Misbah al-Mutahajjid; Mafatih al-Jinan",
            shortBiographyEn = "Leader of the Women of the Worlds (Sayyidat Nisa' al-Alamin), beloved daughter of Prophet Muhammad ﷺ, wife of Imam Ali (AS), and mother of the Imams.",
            shortBiographyUr = "سیدۃ نساء العالمین، بضعۃ الرسول ﷺ، زوجہ امیرالمؤمنینؑ اور حسنینِ کریمینؑ کی والدہ ماجدہ حضرت فاطمہ زہرا سلام اللہ علیہا۔",
            historicalInfoEn = "Born in Makkah on 20th Jumada al-Thani. Surah al-Kawthar was revealed in honor of her blessed progeny.",
            historicalInfoUr = "٢٠ جمادی الثانی کو مکہ مکرمہ میں آپؑ کی ولادت باسعادت ہوئی۔ سورہ کوثر آپؑ ہی کی شان میں نازل ہوئی۔",
            relatedDuaZiaratId = "ziarat_fatima_zahra",
            relatedDuaZiaratTitle = "Ziyarat of Sayyida Fatima Zahra (س)",
            customTitleUr = "🌙 جشنِ ولادتِ سیدہ فاطمہ زہراؑ مبارک",
            customMessageUr = "💚 آج خاتونِ جنت سیدہ فاطمہ زہرا سلام اللہ علیہا کی ولادت باسعادت ہے۔ تمام مومنین و مومنات کو دلی مبارکباد۔"
        ),
        ShiaIslamicEvent(
            id = "fatima_zahra_shahadat_75",
            personalityNameEn = "Bibi Fatima Zahra (س) — Ayyam-e-Fatimiya (1st Narration)",
            personalityNameUr = "سیدہ فاطمہ زہراؑ (ایامِ فاطمیہ — روایتِ ۷۵ روز)",
            personalityNameAr = "السيدة فاطمة الزهراء (س) — الأيام الفاطمية (رواية ٧٥ يوماً)",
            eventType = ShiaEventType.SHAHADAT,
            category = ShiaEventCategory.MASUMEEN,
            occasionFilterTag = "AYYAM_E_AZA",
            hijriMonth = 5,
            hijriDay = 13,
            hijriYearText = "11 AH (632 CE)",
            isDisputedDate = true,
            alternativeDateNote = "Historical narration difference: Martyred either 75 days (13 Jumada al-Awwal) or 95 days (3 Jumada al-Thani) after 28 Safar (Ayyam-e-Fatimiyyah).",
            referenceSources = "Al-Kulayni, Al-Kafi, Vol. 1, p. 458; Allama Majlisi, Bihar al-Anwar, Vol. 43",
            shortBiographyEn = "Sayyida Fatima al-Zahra (SA) stood in defense of Imamate and delivered the historic Sermon of Fadak in Masjid al-Nabawi.",
            shortBiographyUr = "سیدہ کونین حضرت فاطمہ زہراؑ نے دفاعِ ولایت میں عظیم قربانی دی اور مسجدِ نبوی میں خطبہ فدکیہ ارشاد فرمایا۔",
            historicalInfoEn = "According to the narration of 75 days after 28 Safar, her martyrdom occurred on 13th Jumada al-Awwal 11 AH.",
            historicalInfoUr = "رحلتِ رسول ﷺ کے ٧٥ دن بعد والی روایت کے مطابق ١٣ جمادی الاولیٰ ١١ ہجری کو سیدہ زہراؑ کی شہادت واقع ہوئی۔",
            relatedDuaZiaratId = "ziarat_fatima_zahra",
            relatedDuaZiaratTitle = "Ziyarat of Sayyida Fatima Zahra (س)",
            customTitleUr = "🥀 آج یومِ شہادتِ سیدہ فاطمہ زہراؑ (ایامِ فاطمیہ) ہے",
            customMessageUr = "😭 آج بضعۃ الرسول سیدہ فاطمہ زہراؑ کا یومِ شہادت (ایامِ فاطمیہ) ہے۔ امامِ زمانہ (عج) اور تمام مومنین کو پرسہ پیش کرتے ہیں۔"
        ),
        ShiaIslamicEvent(
            id = "fatima_zahra_shahadat_95",
            personalityNameEn = "Bibi Fatima Zahra (س) — Ayyam-e-Fatimiya (2nd Narration)",
            personalityNameUr = "سیدہ فاطمہ زہراؑ (ایامِ فاطمیہ — روایتِ ۹۵ روز)",
            personalityNameAr = "السيدة فاطمة الزهراء (س) — الأيام الفاطمية (رواية ٩٥ يوماً)",
            eventType = ShiaEventType.SHAHADAT,
            category = ShiaEventCategory.MASUMEEN,
            occasionFilterTag = "AYYAM_E_AZA",
            hijriMonth = 6,
            hijriDay = 3,
            hijriYearText = "11 AH (632 CE)",
            isDisputedDate = true,
            alternativeDateNote = "Widely commemorated narration of 95 days after the Prophet's ﷺ passing (3 Jumada al-Thani 11 AH).",
            referenceSources = "Sheikh al-Tusi, Misbah al-Mutahajjid; Sheikh Abbas Qummi, Mafatih al-Jinan; Bihar al-Anwar, Vol. 43",
            shortBiographyEn = "Buried secretly at night by Amir al-Mu'minin Imam Ali (AS) in accordance with her final will.",
            shortBiographyUr = "آپؑ کی وصیت کے مطابق امیرالمؤمنینؑ نے شب کی تاریکی میں آپؑ کو غسل و کفن دیا اور سپردِ خاک کیا۔",
            historicalInfoEn = "According to the prominent narration of 95 days after 28 Safar, Sayyida Fatima Zahra (SA) was martyred on 3rd Jumada al-Thani 11 AH at age 18.",
            historicalInfoUr = "مشہور ترین روایت (٩٥ روز بعد از رحلتِ پیامبر ﷺ) کے مطابق ٣ جمادی الثانی ١١ ہجری کو سیدہ فاطمہ زہراؑ کی شہادت ہوئی۔",
            relatedDuaZiaratId = "ziarat_fatima_zahra",
            relatedDuaZiaratTitle = "Ziyarat of Sayyida Fatima Zahra (س)",
            customTitleUr = "🖤 آج یومِ شہادتِ سیدہ فاطمہ زہراؑ ہے",
            customMessageUr = "😭 آج خاتونِ محشر سیدہ فاطمہ زہرا سلام اللہ علیہا کی شہادت کا غمگین دن ہے۔ تمام اہلِ ایمان کو تعزیت پیش کرتے ہیں۔"
        ),

        // 4. Imam Hasan (ع)
        ShiaIslamicEvent(
            id = "imam_hasan_wiladat",
            personalityNameEn = "Imam Hasan al-Mujtaba (ع)",
            personalityNameUr = "امام حسنؑ",
            personalityNameAr = "الإمام الحسن المجتبى (ع)",
            eventType = ShiaEventType.WILADAT,
            category = ShiaEventCategory.MASUMEEN,
            hijriMonth = 9,
            hijriDay = 15,
            hijriYearText = "3 AH (625 CE)",
            isDisputedDate = false,
            alternativeDateNote = "Consensus date: 15 Ramadan 3 AH in Madinah.",
            referenceSources = "Sheikh al-Mufid, Kitab al-Irshad; Al-Kulayni, Al-Kafi; Mafatih al-Jinan",
            shortBiographyEn = "The Second Infallible Imam, Karim Ahlul Bayt, and first grandson of the Holy Prophet ﷺ, renowned for his unmatched generosity and forbearance.",
            shortBiographyUr = "دوسرے معصوم امام، کریمِ اہلِ بیت، سبطِ اکبرِ رسول ﷺ حضرت امام حسن مجتبیٰ علیہ السلام۔",
            historicalInfoEn = "Born on the 15th night of Ramadan 3 AH in Madinah. The Holy Prophet ﷺ named him al-Hasan as inspired by Jibra'il.",
            historicalInfoUr = "١٥ رمضان المبارک ٣ ہجری کو مدینہ منورہ میں آپؑ کی ولادت باسعادت ہوئی اور رسولِ خدا ﷺ نے وحیِ الٰہی سے آپؑ کا نام حسن رکھا۔",
            relatedDuaZiaratId = "ziarat_monday_hasan",
            relatedDuaZiaratTitle = "Ziyarat of Imam Hasan (ع)",
            customTitleUr = "🌙 جشنِ ولادتِ امام حسنؑ مبارک",
            customMessageUr = "💚 آج کریمِ اہلِ بیت حضرت امام حسن مجتبیٰؑ کی ولادت باسعادت ہے۔ تمام مومنین کو دل کی گہرائیوں سے مبارکباد۔",
            customTitleAr = "🌙 ذكرى ولادة الإمام الحسن المجتبى (ع) مباركة",
            customMessageAr = "💚 اليوم ذكرى ولادة كريم أهل البيت الإمام الحسن المجتبى (ع). نبارك لجميع المؤمنين والمؤمنات هذه الذكرى العطرة.",
            customTitleEn = "🌙 Blessed Wiladat of Imam Hasan (ع)",
            customMessageEn = "💚 Today is the auspicious birth anniversary of Karim Ahlul Bayt, Imam Hasan al-Mujtaba (ع). Heartfelt congratulations to all believers."
        ),
        ShiaIslamicEvent(
            id = "imam_hasan_shahadat",
            personalityNameEn = "Imam Hasan al-Mujtaba (ع)",
            personalityNameUr = "امام حسن مجتبیٰؑ",
            personalityNameAr = "الإمام الحسن المجتبى (ع)",
            eventType = ShiaEventType.SHAHADAT,
            category = ShiaEventCategory.MASUMEEN,
            occasionFilterTag = "AYYAM_E_AZA",
            hijriMonth = 2,
            hijriDay = 7,
            hijriYearText = "50 AH (670 CE)",
            isDisputedDate = true,
            alternativeDateNote = "Historical difference: 7 Safar (popularly observed in Iran/Iraq) or 28 Safar (recorded in Sheikh al-Mufid's Kitab al-Irshad and widely observed in Indo-Pak).",
            referenceSources = "Sheikh al-Mufid, Kitab al-Irshad; Sheikh Abbas Qummi, Mafatih al-Jinan; Bihar al-Anwar, Vol. 44",
            shortBiographyEn = "Martyred by poison in Madinah and buried in Jannat al-Baqi beside his grandmother Fatima bint Asad (SA).",
            shortBiographyUr = "زہرِ جفا سے شہید ہونے کے بعد مدینہ منورہ کے قبرستان جنت البقیع میں دفن ہوئے۔",
            historicalInfoEn = "Martyred in 50 AH at the age of 47. Both 7th Safar and 28th Safar are recorded across classical Shia sources.",
            historicalInfoUr = "٥٠ ہجری میں ٤٧ برس کی عمر میں آپؑ کی شہادت ہوئی۔ کتبِ تاریخ میں ٧ صفر اور ٢٨ صفر دونوں روایات موجود ہیں۔",
            relatedDuaZiaratId = "ziarat_tuesday",
            relatedDuaZiaratTitle = "Ziyarat of Aimmah of Baqi (ع)",
            customTitleUr = "🖤 آج یومِ شہادتِ امام حسن مجتبیٰؑ ہے",
            customMessageUr = "😭 آج کریمِ اہلِ بیت حضرت امام حسن مجتبیٰؑ کا یومِ شہادت ہے۔ تمام مومنین کو تعزیت پیش کرتے ہیں۔"
        ),

        // 5. Imam Hussain (ع)
        ShiaIslamicEvent(
            id = "imam_hussain_wiladat",
            personalityNameEn = "Imam Hussain Sayyid al-Shuhada (ع)",
            personalityNameUr = "امام حسینؑ",
            personalityNameAr = "الإمام الحسين سيد الشهداء (ع)",
            eventType = ShiaEventType.WILADAT,
            category = ShiaEventCategory.MASUMEEN,
            hijriMonth = 8,
            hijriDay = 3,
            hijriYearText = "4 AH (626 CE)",
            isDisputedDate = false,
            alternativeDateNote = "3 Shaban 4 AH in Madinah.",
            referenceSources = "Sheikh al-Tusi, Misbah al-Mutahajjid; Sheikh al-Mufid, Kitab al-Irshad; Mafatih al-Jinan",
            shortBiographyEn = "The Third Infallible Imam, Master of the Martyrs (Sayyid al-Shuhada), about whom the Prophet ﷺ said: 'Hussain is from me and I am from Hussain.'",
            shortBiographyUr = "تیسرے معصوم امام، سید الشہداء، نواسۂ رسول ﷺ حضرت امام حسین علیہ السلام۔",
            historicalInfoEn = "Born on 3rd Shaban 4 AH in Madinah.",
            historicalInfoUr = "٣ شعبان المعظم ٤ ہجری کو مدینہ منورہ میں سید الشہداءؑ کی ولادت باسعادت ہوئی۔",
            relatedDuaZiaratId = "ziarat_waritha",
            relatedDuaZiaratTitle = "Ziyarat Waritha",
            customTitleUr = "🌙 جشنِ ولادتِ امام حسینؑ مبارک",
            customMessageUr = "💚 آج سید الشہداء حضرت امام حسینؑ کی ولادت باسعادت ہے۔ تمام مومنین کو دل کی گہرائیوں سے مبارکباد۔"
        ),
        ShiaIslamicEvent(
            id = "imam_hussain_shahadat",
            personalityNameEn = "Imam Hussain Sayyid al-Shuhada (ع) — Day of Ashura",
            personalityNameUr = "امام حسینؑ (یومِ عاشورا)",
            personalityNameAr = "الإمام الحسين سيد الشهداء (ع) — يوم عاشوراء",
            eventType = ShiaEventType.SHAHADAT,
            category = ShiaEventCategory.MASUMEEN,
            occasionFilterTag = "AYYAM_E_AZA",
            hijriMonth = 1,
            hijriDay = 10,
            hijriYearText = "61 AH (680 CE)",
            isDisputedDate = false,
            alternativeDateNote = "10 Muharram 61 AH (Day of Ashura) — universal consensus.",
            referenceSources = "Sheikh al-Mufid, Kitab al-Irshad; Sayyid Ibn Tawus, Al-Luhuf; Mafatih al-Jinan; Bihar al-Anwar, Vol. 45",
            shortBiographyEn = "Stood against tyranny on the plains of Karbala with 72 loyal companions and family members to revive the religion of his grandfather Prophet Muhammad ﷺ.",
            shortBiographyUr = "دس محرم الحرام (یومِ عاشورا) کو سرزمینِ کربلا پر دینِ اسلام کی بقا کے لیے اپنے خاندان اور باوفا اصحاب کے ہمراہ عظیم قربانی پیش کی۔",
            historicalInfoEn = "Martyred on Friday, 10th Muharram 61 AH (Ashura) in Karbala, Iraq.",
            historicalInfoUr = "١٠ محرم الحرام ٦١ ہجری (یومِ عاشورا) کو میدانِ کربلا میں شہادتِ عظمیٰ کے درجے پر فائز ہوئے۔",
            relatedDuaZiaratId = "ziarat_ashura",
            relatedDuaZiaratTitle = "Ziyarat Ashura",
            customTitleUr = "🥀 آج یومِ شہادتِ امام حسینؑ ہے",
            customMessageUr = "😭 آج نواسۂ رسول حضرت امام حسینؑ کی شہادت کا دن ہے۔ کربلا کے شہیدوں کو سلام اور تمام اہلِ عزا کو پرسہ۔",
            customTitleAr = "🥀 اليوم عاشوراء — ذكرى شهادة الإمام الحسين (ع)",
            customMessageAr = "😭 اليوم ذكرى استشهاد سبط رسول الله الإمام الحسين (ع) وأهل بيته وأصحابه في كربلاء. السلام على الحسين وعلى أولاد الحسين وعلى أصحاب الحسين.",
            customTitleEn = "🥀 Ashura: Martyrdom of Imam Hussain (ع)",
            customMessageEn = "😭 Today is the Day of Ashura, marking the supreme sacrifice of Imam Hussain (ع) and his companions in Karbala. Peace be upon the martyrs of Karbala."
        ),

        // 6. Imam Zain ul Abideen (ع)
        ShiaIslamicEvent(
            id = "imam_sajjad_wiladat",
            personalityNameEn = "Imam Ali Zain ul Abideen al-Sajjad (ع)",
            personalityNameUr = "امام زین العابدینؑ",
            personalityNameAr = "الإمام علي بن الحسين زين العابدين (ع)",
            eventType = ShiaEventType.WILADAT,
            category = ShiaEventCategory.MASUMEEN,
            hijriMonth = 8,
            hijriDay = 5,
            hijriYearText = "38 AH (658 CE)",
            isDisputedDate = true,
            alternativeDateNote = "5 Shaban 38 AH (some historical reports also mention 15 Jumada al-Awwal).",
            referenceSources = "Sheikh al-Mufid, Kitab al-Irshad; Sheikh Abbas Qummi, Mafatih al-Jinan",
            shortBiographyEn = "The Fourth Infallible Imam, author of Al-Sahifa al-Sajjadiyya (Psalms of the Family of Muhammad ﷺ) and Risalat al-Huquq.",
            shortBiographyUr = "چوتھے معصوم امام، سید الساجدین، صاحبِ صحیفہ سجادیہ حضرت امام علی زین العابدین علیہ السلام۔",
            historicalInfoEn = "Born on 5th Shaban 38 AH in Madinah; preserved the message of Karbala through his sermons in Kufa and Damascus.",
            historicalInfoUr = "٥ شعبان المعظم ٣٨ ہجری کو مدینہ منورہ میں ولادت ہوئی۔ آپؑ نے کوفہ و شام کے درباروں میں خطبات کے ذریعے پیغامِ کربلا کو زندہ رکھا۔",
            relatedDuaZiaratId = "dua_abu_hamza_thumali",
            relatedDuaZiaratTitle = "Dua Abu Hamza Thumali",
            customTitleUr = "🌙 جشنِ ولادتِ امام زین العابدینؑ مبارک",
            customMessageUr = "💚 آج سید الساجدین حضرت امام زین العابدینؑ کی ولادت باسعادت ہے۔ تمام مومنین کو دلی مبارکباد۔"
        ),
        ShiaIslamicEvent(
            id = "imam_sajjad_shahadat",
            personalityNameEn = "Imam Ali Zain ul Abideen al-Sajjad (ع)",
            personalityNameUr = "امام زین العابدینؑ",
            personalityNameAr = "الإمام زين العابدين (ع)",
            eventType = ShiaEventType.SHAHADAT,
            category = ShiaEventCategory.MASUMEEN,
            occasionFilterTag = "AYYAM_E_AZA",
            hijriMonth = 1,
            hijriDay = 25,
            hijriYearText = "95 AH (713 CE)",
            isDisputedDate = true,
            alternativeDateNote = "25 Muharram 95 AH (another narration records 12 Muharram).",
            referenceSources = "Sheikh al-Tusi, Misbah al-Mutahajjid; Mafatih al-Jinan; Bihar al-Anwar, Vol. 46",
            shortBiographyEn = "Martyred by poison on the orders of Walid ibn Abd al-Malik and buried in Jannat al-Baqi beside his uncle Imam Hasan (AS).",
            shortBiographyUr = "ولید بن عبدالملک کے زہر سے شہید ہوئے اور جنت البقیع میں اپنے چچا امام حسن مجتبیٰؑ کے پہلو میں دفن ہوئے۔",
            historicalInfoEn = "Martyred on 25th Muharram 95 AH in Madinah at the age of 57.",
            historicalInfoUr = "٢٥ محرم الحرام ٩٥ ہجری کو مدینہ منورہ میں آپؑ کی شہادت ہوئی۔",
            relatedDuaZiaratId = "ziarat_tuesday",
            relatedDuaZiaratTitle = "Ziyarat of Aimmah of Baqi (ع)",
            customTitleUr = "🖤 آج یومِ شہادتِ امام زین العابدینؑ ہے",
            customMessageUr = "😭 آج سید الساجدین حضرت امام علی زین العابدینؑ کا یومِ شہادت ہے۔ تمام عزاداروں کو پرسہ پیش کرتے ہیں۔"
        ),

        // 7. Imam Muhammad Baqir (ع)
        ShiaIslamicEvent(
            id = "imam_baqir_wiladat",
            personalityNameEn = "Imam Muhammad al-Baqir (ع)",
            personalityNameUr = "امام محمد باقرؑ",
            personalityNameAr = "الإمام محمد الباقر (ع)",
            eventType = ShiaEventType.WILADAT,
            category = ShiaEventCategory.MASUMEEN,
            hijriMonth = 7,
            hijriDay = 1,
            hijriYearText = "57 AH (676 CE)",
            isDisputedDate = true,
            alternativeDateNote = "1 Rajab 57 AH (Al-Kafi / Misbah al-Mutahajjid); 3 Safar is mentioned in an alternative report.",
            referenceSources = "Al-Kulayni, Al-Kafi, Vol. 1; Sheikh al-Tusi, Misbah al-Mutahajjid; Mafatih al-Jinan",
            shortBiographyEn = "The Fifth Infallible Imam, Baqir al-'Ulum (The Splitter/Revealer of Knowledge), who laid the grand foundation of the Islamic seminary in Madinah.",
            shortBiographyUr = "پانچویں معصوم امام، باقر العلوم حضرت امام محمد باقر علیہ السلام جنہوں نے اسلامی علوم کے خزانے وا کیے۔",
            historicalInfoEn = "Born on 1st Rajab 57 AH in Madinah; present as a young child of four years at the Battle of Karbala.",
            historicalInfoUr = "یکم رجب المرجب ٥٧ ہجری کو مدینہ منورہ میں آپؑ کی ولادت ہوئی۔ واقعہ کربلا کے وقت آپؑ کمسن تھے۔",
            relatedDuaZiaratId = "ziarat_tuesday",
            relatedDuaZiaratTitle = "Ziyarat of Aimmah of Baqi (ع)",
            customTitleUr = "🌙 جشنِ ولادتِ امام محمد باقرؑ مبارک",
            customMessageUr = "💚 آج باقر العلوم حضرت امام محمد باقرؑ کی ولادت باسعادت ہے۔ تمام مومنین کو دل کی گہرائیوں سے مبارکباد۔"
        ),
        ShiaIslamicEvent(
            id = "imam_baqir_shahadat",
            personalityNameEn = "Imam Muhammad al-Baqir (ع)",
            personalityNameUr = "امام محمد باقرؑ",
            personalityNameAr = "الإمام محمد الباقر (ع)",
            eventType = ShiaEventType.SHAHADAT,
            category = ShiaEventCategory.MASUMEEN,
            hijriMonth = 12,
            hijriDay = 7,
            hijriYearText = "114 AH (733 CE)",
            isDisputedDate = false,
            alternativeDateNote = "7 Dhul-Hijjah 114 AH in Madinah.",
            referenceSources = "Sheikh al-Mufid, Kitab al-Irshad; Mafatih al-Jinan; Bihar al-Anwar, Vol. 46",
            shortBiographyEn = "Martyred by poison during the rule of Hisham ibn Abd al-Malik and buried in Jannat al-Baqi.",
            shortBiographyUr = "ہشام بن عبدالملک کے عہد میں زہر سے شہید ہوئے اور جنت البقیع میں مدفون ہوئے۔",
            historicalInfoEn = "Martyred on 7th Dhul-Hijjah 114 AH at the age of 57.",
            historicalInfoUr = "٧ ذوالحجہ ١١٤ ہجری کو مدینہ منورہ میں آپؑ کی شہادت واقع ہوئی۔",
            relatedDuaZiaratId = "ziarat_tuesday",
            relatedDuaZiaratTitle = "Ziyarat of Aimmah of Baqi (ع)",
            customTitleUr = "🖤 آج یومِ شہادتِ امام محمد باقرؑ ہے",
            customMessageUr = "😭 آج باقر العلوم حضرت امام محمد باقرؑ کا یومِ شہادت ہے۔ تمام مومنین کو تعزیت پیش کرتے ہیں۔"
        ),

        // 8. Imam Jafar Sadiq (ع)
        ShiaIslamicEvent(
            id = "imam_sadiq_wiladat",
            personalityNameEn = "Imam Jafar al-Sadiq (ع)",
            personalityNameUr = "امام جعفر صادقؑ",
            personalityNameAr = "الإمام جعفر الصادق (ع)",
            eventType = ShiaEventType.WILADAT,
            category = ShiaEventCategory.MASUMEEN,
            hijriMonth = 3,
            hijriDay = 17,
            hijriYearText = "83 AH (702 CE)",
            isDisputedDate = false,
            alternativeDateNote = "17 Rabi al-Awwal 83 AH in Madinah.",
            referenceSources = "Sheikh al-Mufid, Kitab al-Irshad; Al-Kulayni, Al-Kafi; Mafatih al-Jinan",
            shortBiographyEn = "The Sixth Infallible Imam and head of the Ja'fari School of Jurisprudence, who trained over 4,000 scholars in Fiqh, Hadith, Theology, and Sciences.",
            shortBiographyUr = "چھٹے معصوم امام اور فقہِ جعفریہ کے بانی حضرت امام جعفر صادق علیہ السلام جن کے مکتب سے چار ہزار سے زائد علماء و محدثین فیضیاب ہوئے۔",
            historicalInfoEn = "Born on 17th Rabi al-Awwal 83 AH in Madinah, sharing the auspicious birth date of Prophet Muhammad ﷺ.",
            historicalInfoUr = "١٧ ربیع الاول ٨٣ ہجری کو مدینہ منورہ میں رسولِ خدا ﷺ کے یومِ ولادت ہی کے دن آپؑ کی ولادت باسعادت ہوئی۔",
            relatedDuaZiaratId = "ziarat_imam_sadiq",
            relatedDuaZiaratTitle = "Ziyarat of Imam Jafar al-Sadiq (ع)",
            customTitleUr = "🌙 جشنِ ولادتِ امام جعفر صادقؑ مبارک",
            customMessageUr = "💚 آج رئیسِ مذہبِ جعفریہ حضرت امام جعفر صادقؑ کی ولادت باسعادت ہے۔ تمام مومنین کو دلی مبارکباد۔"
        ),
        ShiaIslamicEvent(
            id = "imam_sadiq_shahadat",
            personalityNameEn = "Imam Jafar al-Sadiq (ع)",
            personalityNameUr = "امام جعفر صادقؑ",
            personalityNameAr = "الإمام جعفر الصادق (ع)",
            eventType = ShiaEventType.SHAHADAT,
            category = ShiaEventCategory.MASUMEEN,
            hijriMonth = 10,
            hijriDay = 25,
            hijriYearText = "148 AH (765 CE)",
            isDisputedDate = false,
            alternativeDateNote = "25 Shawwal 148 AH in Madinah.",
            referenceSources = "Sheikh al-Mufid, Kitab al-Irshad; Mafatih al-Jinan; Bihar al-Anwar, Vol. 47",
            shortBiographyEn = "Martyred by poison on the orders of the Abbasid ruler al-Mansur and buried in Jannat al-Baqi beside his father, grandfather, and Imam Hasan (AS).",
            shortBiographyUr = "عباسی خلیفہ منصور دوانیقی کے زہر سے شہید ہوئے اور جنت البقیع میں اپنے والد و جد کے پہلو میں دفن ہوئے۔",
            historicalInfoEn = "Martyred on 25th Shawwal 148 AH at the age of 65 in Madinah.",
            historicalInfoUr = "٢٥ شوال المکرم ١٤٨ ہجری کو ٦٥ برس کی عمر میں مدینہ منورہ میں شہادت پائی۔",
            relatedDuaZiaratId = "ziarat_imam_sadiq",
            relatedDuaZiaratTitle = "Ziyarat of Imam Jafar al-Sadiq (ع)",
            customTitleUr = "🖤 آج یومِ شہادتِ امام جعفر صادقؑ ہے",
            customMessageUr = "😭 آج رئیسِ مذہبِ جعفریہ حضرت امام جعفر صادقؑ کا یومِ شہادت ہے۔ تمام مومنین کو تعزیت پیش کرتے ہیں۔"
        ),

        // 9. Imam Musa Kazim (ع)
        ShiaIslamicEvent(
            id = "imam_kazim_wiladat",
            personalityNameEn = "Imam Musa al-Kazim (ع)",
            personalityNameUr = "امام موسیٰ کاظمؑ",
            personalityNameAr = "الإمام موسى الكاظم (ع)",
            eventType = ShiaEventType.WILADAT,
            category = ShiaEventCategory.MASUMEEN,
            hijriMonth = 2,
            hijriDay = 7,
            hijriYearText = "128 AH (745 CE)",
            isDisputedDate = true,
            alternativeDateNote = "7 Safar 128 AH at al-Abwa (Al-Kafi / Al-Irshad); 7 Dhul-Hijjah is also commemorated in some regions.",
            referenceSources = "Al-Kulayni, Al-Kafi, Vol. 1; Sheikh al-Mufid, Kitab al-Irshad; Mafatih al-Jinan",
            shortBiographyEn = "The Seventh Infallible Imam, Bab al-Hawa'ij (Gate of Needs) and al-'Abd al-Salih, known for his extraordinary patience and night prayers.",
            shortBiographyUr = "ساتویں معصوم امام، باب الحوائج اور العبد الصالح حضرت امام موسیٰ کاظم علیہ السلام۔",
            historicalInfoEn = "Born at al-Abwa on 7th Safar 128 AH to Imam Jafar al-Sadiq (AS) and Sayyida Hamidah (SA).",
            historicalInfoUr = "٧ صفر المظفر ١٢٨ ہجری کو ابواء کے مقام پر آپؑ کی ولادت باسعادت ہوئی۔",
            relatedDuaZiaratId = "ziarat_imam_musa_kadhim",
            relatedDuaZiaratTitle = "Ziyarat of Imam Musa al-Kazim (ع)",
            customTitleUr = "🌙 جشنِ ولادتِ امام موسیٰ کاظمؑ مبارک",
            customMessageUr = "💚 آج باب الحوائج حضرت امام موسیٰ کاظمؑ کی ولادت باسعادت ہے۔ تمام مومنین کو دلی مبارکباد۔"
        ),
        ShiaIslamicEvent(
            id = "imam_kazim_shahadat",
            personalityNameEn = "Imam Musa al-Kazim (ع)",
            personalityNameUr = "امام موسیٰ کاظمؑ",
            personalityNameAr = "الإمام موسى الكاظم (ع)",
            eventType = ShiaEventType.SHAHADAT,
            category = ShiaEventCategory.MASUMEEN,
            hijriMonth = 7,
            hijriDay = 25,
            hijriYearText = "183 AH (799 CE)",
            isDisputedDate = false,
            alternativeDateNote = "25 Rajab 183 AH in the prison of Sindi ibn Shahak in Baghdad.",
            referenceSources = "Sheikh al-Mufid, Kitab al-Irshad; Mafatih al-Jinan; Bihar al-Anwar, Vol. 48",
            shortBiographyEn = "Endured years of harsh imprisonment under Harun al-Rashid before being martyred by poison in Baghdad; buried in Kadhimiya.",
            shortBiographyUr = "ہارون الرشید کے قید خانوں میں طویل اسیری کے بعد بغداد میں زہر سے شہید ہوئے۔ آپؑ کا روضہ کاظمین میں مرجعِ خلائق ہے۔",
            historicalInfoEn = "Martyred on Friday, 25th Rajab 183 AH in Baghdad.",
            historicalInfoUr = "٢٥ رجب المرجب ١٨٣ ہجری کو بغداد میں زندانِ سندی بن شاہک میں شہادت پائی۔",
            relatedDuaZiaratId = "ziarat_imam_musa_kadhim",
            relatedDuaZiaratTitle = "Ziyarat of Imam Musa al-Kazim (ع)",
            customTitleUr = "🖤 آج یومِ شہادتِ امام موسیٰ کاظمؑ ہے",
            customMessageUr = "😭 آج اسیرِ بغداد، باب الحوائج حضرت امام موسیٰ کاظمؑ کی شہادت کا غمگین دن ہے۔ تمام مومنین کو تعزیت پیش کرتے ہیں۔"
        ),

        // 10. Imam Ali Raza (ع)
        ShiaIslamicEvent(
            id = "imam_reza_wiladat",
            personalityNameEn = "Imam Ali al-Raza (ع)",
            personalityNameUr = "امام علی رضاؑ",
            personalityNameAr = "الإمام علي بن موسى الرضا (ع)",
            eventType = ShiaEventType.WILADAT,
            category = ShiaEventCategory.MASUMEEN,
            hijriMonth = 11,
            hijriDay = 11,
            hijriYearText = "148 AH (765 CE)",
            isDisputedDate = false,
            alternativeDateNote = "11 Dhul-Qadah 148 AH in Madinah.",
            referenceSources = "Sheikh al-Saduq, 'Uyun Akhbar al-Rida; Sheikh al-Mufid, Kitab al-Irshad; Mafatih al-Jinan",
            shortBiographyEn = "The Eighth Infallible Imam, Zamin-e-Ahoo, and 'Alim Aal-e-Muhammad ﷺ, whose scholarly debates in Marv illuminated Islamic theology.",
            shortBiographyUr = "آٹھویں معصوم امام، ضامنِ آہو، عالمِ آلِ محمد ﷺ حضرت امام علی بن موسیٰ الرضا علیہ السلام۔",
            historicalInfoEn = "Born on 11th Dhul-Qadah 148 AH in Madinah.",
            historicalInfoUr = "١١ ذوالقعدہ ١٤٨ ہجری کو مدینہ منورہ میں آپؑ کی ولادت باسعادت ہوئی۔",
            relatedDuaZiaratId = "ziarat_imam_reza",
            relatedDuaZiaratTitle = "Ziyarat of Imam Ali al-Raza (ع)",
            customTitleUr = "🌙 جشنِ ولادتِ امام علی رضاؑ مبارک",
            customMessageUr = "💚 آج ضامنِ آہو حضرت امام علی بن موسیٰ الرضاؑ کی ولادت باسعادت ہے۔ تمام مومنین کو تہہِ دل سے مبارکباد۔"
        ),
        ShiaIslamicEvent(
            id = "imam_reza_shahadat",
            personalityNameEn = "Imam Ali al-Raza (ع)",
            personalityNameUr = "امام علی رضاؑ",
            personalityNameAr = "الإمام علي بن موسى الرضا (ع)",
            eventType = ShiaEventType.SHAHADAT,
            category = ShiaEventCategory.MASUMEEN,
            occasionFilterTag = "AYYAM_E_AZA",
            hijriMonth = 2,
            hijriDay = 30,
            hijriYearText = "203 AH (818 CE)",
            isDisputedDate = true,
            alternativeDateNote = "Last day of Safar (29/30 Safar) 203 AH is most widely observed; 17 Safar and 23 Dhul-Qadah are also recorded in historical texts.",
            referenceSources = "Sheikh al-Saduq, 'Uyun Akhbar al-Rida; Mafatih al-Jinan; Bihar al-Anwar, Vol. 49",
            shortBiographyEn = "Martyred by poison in Tus (Mashhad, Iran) by al-Ma'mun and buried in the sacred sanctuary of Mashhad al-Muqaddas.",
            shortBiographyUr = "مامون الرشید کے زہر سے طوس (مشہدِ مقدس) میں شہید ہوئے جہاں آج آپؑ کا پرشکوہ روضہ واقع ہے۔",
            historicalInfoEn = "Martyred in 203 AH in Khorasan at the age of 55.",
            historicalInfoUr = "٢٠٣ ہجری میں خراسان (مشہدِ مقدس) میں آپؑ کی شہادت واقع ہوئی۔",
            relatedDuaZiaratId = "ziarat_imam_reza",
            relatedDuaZiaratTitle = "Ziyarat of Imam Ali al-Raza (ع)",
            customTitleUr = "🖤 آج یومِ شہادتِ امام علی رضاؑ ہے",
            customMessageUr = "😭 آج غریب الغرباء حضرت امام علی رضاؑ کا یومِ شہادت ہے۔ تمام مومنین و مومنات کو تعزیت پیش کرتے ہیں۔"
        ),

        // 11. Imam Muhammad Taqi al-Jawad (ع)
        ShiaIslamicEvent(
            id = "imam_jawad_wiladat",
            personalityNameEn = "Imam Muhammad al-Taqi al-Jawad (ع)",
            personalityNameUr = "امام محمد تقی الجوادؑ",
            personalityNameAr = "الإمام محمد التقي الجواد (ع)",
            eventType = ShiaEventType.WILADAT,
            category = ShiaEventCategory.MASUMEEN,
            hijriMonth = 7,
            hijriDay = 10,
            hijriYearText = "195 AH (811 CE)",
            isDisputedDate = false,
            alternativeDateNote = "10 Rajab 195 AH in Madinah.",
            referenceSources = "Sheikh al-Mufid, Kitab al-Irshad; Al-Kulayni, Al-Kafi; Mafatih al-Jinan",
            shortBiographyEn = "The Ninth Infallible Imam, Bab al-Murad, who assumed the divine Imamate at a young age and confounded the scholars of the Abbasid court.",
            shortBiographyUr = "نویں معصوم امام، باب المراد حضرت امام محمد تقی الجواد علیہ السلام۔",
            historicalInfoEn = "Born on 10th Rajab 195 AH in Madinah.",
            historicalInfoUr = "١٠ رجب المرجب ١٩٥ ہجری کو مدینہ منورہ میں آپؑ کی ولادت باسعادت ہوئی۔",
            relatedDuaZiaratId = "ziarat_imam_jawad",
            relatedDuaZiaratTitle = "Ziyarat of Imam Muhammad al-Jawad (ع)",
            customTitleUr = "🌙 جشنِ ولادتِ امام محمد تقی الجوادؑ مبارک",
            customMessageUr = "💚 آج باب المراد حضرت امام محمد تقی الجوادؑ کی ولادت باسعادت ہے۔ تمام مومنین کو مبارکباد۔"
        ),
        ShiaIslamicEvent(
            id = "imam_jawad_shahadat",
            personalityNameEn = "Imam Muhammad al-Taqi al-Jawad (ع)",
            personalityNameUr = "امام محمد تقی الجوادؑ",
            personalityNameAr = "الإمام محمد الجواد (ع)",
            eventType = ShiaEventType.SHAHADAT,
            category = ShiaEventCategory.MASUMEEN,
            hijriMonth = 11,
            hijriDay = 29,
            hijriYearText = "220 AH (835 CE)",
            isDisputedDate = false,
            alternativeDateNote = "Last day of Dhul-Qadah (29/30 Dhul-Qadah) 220 AH in Baghdad.",
            referenceSources = "Sheikh al-Mufid, Kitab al-Irshad; Mafatih al-Jinan; Bihar al-Anwar, Vol. 50",
            shortBiographyEn = "Martyred at age 25 in Baghdad during the reign of al-Mu'tasim and buried beside his grandfather Imam Musa al-Kazim (AS) in Kadhimiya.",
            shortBiographyUr = "صرف ٢٥ برس کی عمر میں معتصم عباسی کی سازش اور زہر سے شہید ہوئے اور کاظمین میں اپنے جد امام موسیٰ کاظمؑ کے پہلو میں دفن ہوئے۔",
            historicalInfoEn = "Martyred at the end of Dhul-Qadah 220 AH in Baghdad, making him the youngest of the Imams at the time of martyrdom.",
            historicalInfoUr = "آخرِ ذوالقعدہ ٢٢٠ ہجری کو بغداد میں آپؑ نے جامِ شہادت نوش فرمایا۔",
            relatedDuaZiaratId = "ziarat_imam_jawad",
            relatedDuaZiaratTitle = "Ziyarat of Imam Muhammad al-Jawad (ع)",
            customTitleUr = "🖤 آج یومِ شہادتِ امام محمد تقی الجوادؑ ہے",
            customMessageUr = "😭 آج باب المراد حضرت امام محمد تقی الجوادؑ کی شہادت کا غمگین دن ہے۔ تمام مومنین کو تعزیت پیش کرتے ہیں۔"
        ),

        // 12. Imam Ali Naqi al-Hadi (ع)
        ShiaIslamicEvent(
            id = "imam_hadi_wiladat",
            personalityNameEn = "Imam Ali al-Naqi al-Hadi (ع)",
            personalityNameUr = "امام علی نقی الہادیؑ",
            personalityNameAr = "الإمام علي النقي الهادي (ع)",
            eventType = ShiaEventType.WILADAT,
            category = ShiaEventCategory.MASUMEEN,
            hijriMonth = 12,
            hijriDay = 15,
            hijriYearText = "212 AH (828 CE)",
            isDisputedDate = true,
            alternativeDateNote = "Historical difference: 15 Dhul-Hijjah 212 AH or 2 / 5 Rajab 212 AH.",
            referenceSources = "Sheikh al-Mufid, Kitab al-Irshad; Al-Kulayni, Al-Kafi; Mafatih al-Jinan",
            shortBiographyEn = "The Tenth Infallible Imam, narrator of the profound Ziyarat al-Jami'ah al-Kabirah, who guided the Ummah under severe surveillance in Samarra.",
            shortBiographyUr = "دسویں معصوم امام، حضرت امام علی نقی الہادی علیہ السلام جنہوں نے زیارتِ جامعہ کبیرہ جیسا عظیم علمی و عرفانی ورثہ عطا فرمایا۔",
            historicalInfoEn = "Born in Surreyya near Madinah in 212 AH.",
            historicalInfoUr = "٢١٢ ہجری میں مدینہ منورہ کے قریب صریا کے مقام پر آپؑ کی ولادت ہوئی۔",
            relatedDuaZiaratId = "ziarat_jamia_kabeera",
            relatedDuaZiaratTitle = "Ziyarat Jamia Kabeera",
            customTitleUr = "🌙 جشنِ ولادتِ امام علی نقی الہادیؑ مبارک",
            customMessageUr = "💚 آج حضرت امام علی نقی الہادیؑ کی ولادت باسعادت ہے۔ تمام مومنین کو دلی مبارکباد۔"
        ),
        ShiaIslamicEvent(
            id = "imam_hadi_shahadat",
            personalityNameEn = "Imam Ali al-Naqi al-Hadi (ع)",
            personalityNameUr = "امام علی نقی الہادیؑ",
            personalityNameAr = "الإمام علي الهادي (ع)",
            eventType = ShiaEventType.SHAHADAT,
            category = ShiaEventCategory.MASUMEEN,
            hijriMonth = 7,
            hijriDay = 3,
            hijriYearText = "254 AH (868 CE)",
            isDisputedDate = true,
            alternativeDateNote = "3 Rajab 254 AH in Samarra (26 Jumada al-Thani is also recorded in some sources).",
            referenceSources = "Sheikh al-Mufid, Kitab al-Irshad; Mafatih al-Jinan; Bihar al-Anwar, Vol. 50",
            shortBiographyEn = "Martyred by poison in Samarra during the rule of al-Mu'tazz and buried in the holy Askariyya shrine in Samarra, Iraq.",
            shortBiographyUr = "سامراء میں عباسی خلیفہ معتز کے زہر سے شہید ہوئے اور حرمِ عسکریین (سامراء) میں دفن ہوئے۔",
            historicalInfoEn = "Martyred on 3rd Rajab 254 AH in Samarra at the age of 42.",
            historicalInfoUr = "٣ رجب المرجب ٢٥٤ ہجری کو سامراء میں آپؑ کی شہادت واقع ہوئی۔",
            relatedDuaZiaratId = "ziarat_jamia_kabeera",
            relatedDuaZiaratTitle = "Ziyarat Jamia Kabeera",
            customTitleUr = "🖤 آج یومِ شہادتِ امام علی نقی الہادیؑ ہے",
            customMessageUr = "😭 آج حضرت امام علی نقی الہادیؑ کا یومِ شہادت ہے۔ تمام مومنین و مومنات کو تعزیت پیش کرتے ہیں۔"
        ),

        // 13. Imam Hasan Askari (ع)
        ShiaIslamicEvent(
            id = "imam_askari_wiladat",
            personalityNameEn = "Imam Hasan al-Askari (ع)",
            personalityNameUr = "امام حسن عسکریؑ",
            personalityNameAr = "الإمام الحسن العسكري (ع)",
            eventType = ShiaEventType.WILADAT,
            category = ShiaEventCategory.MASUMEEN,
            hijriMonth = 4,
            hijriDay = 8,
            hijriYearText = "232 AH (846 CE)",
            isDisputedDate = true,
            alternativeDateNote = "8 Rabi al-Thani 232 AH in Madinah (10 Rabi al-Thani also reported).",
            referenceSources = "Sheikh al-Mufid, Kitab al-Irshad; Al-Kulayni, Al-Kafi; Mafatih al-Jinan",
            shortBiographyEn = "The Eleventh Infallible Imam and honoured father of the Awaited Savior Imam al-Mahdi (AJ), who prepared the believers for the era of Occultation.",
            shortBiographyUr = "گیارہویں معصوم امام اور حضرت بقیۃ اللہ امام مہدی (عج) کے والدِ بزرگوار حضرت امام حسن عسکری علیہ السلام۔",
            historicalInfoEn = "Born on 8th Rabi al-Thani 232 AH in Madinah.",
            historicalInfoUr = "٨ ربیع الثانی ٢٣٢ ہجری کو مدینہ منورہ میں آپؑ کی ولادت باسعادت ہوئی۔",
            relatedDuaZiaratId = "ziarat_thursday",
            relatedDuaZiaratTitle = "Ziyarat of Imam Hasan al-Askari (ع)",
            customTitleUr = "🌙 جشنِ ولادتِ امام حسن عسکریؑ مبارک",
            customMessageUr = "💚 آج حضرت امام حسن عسکریؑ کی ولادت باسعادت ہے۔ تمام مومنین کو دل کی گہرائیوں سے مبارکباد۔"
        ),
        ShiaIslamicEvent(
            id = "imam_askari_shahadat",
            personalityNameEn = "Imam Hasan al-Askari (ع)",
            personalityNameUr = "امام حسن عسکریؑ",
            personalityNameAr = "الإمام الحسن العسكري (ع)",
            eventType = ShiaEventType.SHAHADAT,
            category = ShiaEventCategory.MASUMEEN,
            occasionFilterTag = "AYYAM_E_AZA",
            hijriMonth = 3,
            hijriDay = 8,
            hijriYearText = "260 AH (874 CE)",
            isDisputedDate = false,
            alternativeDateNote = "8 Rabi al-Awwal 260 AH in Samarra — consensus date.",
            referenceSources = "Sheikh al-Mufid, Kitab al-Irshad; Sheikh al-Tusi, Kitab al-Ghaybah; Mafatih al-Jinan",
            shortBiographyEn = "Martyred by poison at the young age of 28 in Samarra and buried beside his father Imam Ali al-Hadi (AS).",
            shortBiographyUr = "٢٨ برس کی عمر میں معتمد عباسی کے زہر سے سامراء میں شہید ہوئے اور اپنے والد امام علی نقیؑ کے پہلو میں دفن ہوئے۔",
            historicalInfoEn = "Martyred on Friday, 8th Rabi al-Awwal 260 AH in Samarra; his 5-year-old son Imam al-Mahdi (AJ) led his funeral prayer.",
            historicalInfoUr = "٨ ربیع الاول ٢٦٠ ہجری کو سامراء میں آپؑ کی شہادت ہوئی اور امامِ زمانہ (عج) نے آپؑ کی نمازِ جنازہ پڑھائی۔",
            relatedDuaZiaratId = "ziarat_thursday",
            relatedDuaZiaratTitle = "Ziyarat of Imam Hasan al-Askari (ع)",
            customTitleUr = "🖤 آج یومِ شہادتِ امام حسن عسکریؑ ہے",
            customMessageUr = "😭 آج حضرت امام حسن عسکریؑ کا یومِ شہادت ہے۔ فرزندِ رسول امامِ زمانہ (عج) اور تمام مومنین کو تعزیت پیش کرتے ہیں۔"
        ),

        // 14. Imam Muhammad Mahdi (عج)
        ShiaIslamicEvent(
            id = "imam_mahdi_wiladat",
            personalityNameEn = "Imam Muhammad al-Mahdi Sahib al-Zaman (عج) — 15 Shaban",
            personalityNameUr = "امام زمانہؑ (۱۵ شعبان — شبِ برات)",
            personalityNameAr = "الإمام الحجة المنتظر المهدي (عج) — النصف من شعبان",
            eventType = ShiaEventType.WILADAT,
            category = ShiaEventCategory.MASUMEEN,
            occasionFilterTag = "EID",
            hijriMonth = 8,
            hijriDay = 15,
            hijriYearText = "255 AH (869 CE)",
            isDisputedDate = false,
            alternativeDateNote = "15 Shaban 255 AH at dawn in Samarra — universal Imami consensus.",
            referenceSources = "Sheikh al-Saduq, Kamal al-Din; Sheikh al-Tusi, Kitab al-Ghaybah; Mafatih al-Jinan",
            shortBiographyEn = "The Twelfth Infallible Imam, Baqiyyatullah (The Remnant of Allah) and Living Proof of God on Earth, who will fill the earth with justice and equity.",
            shortBiographyUr = "بارہویں معصوم امام، قطبِ عالمِ امکان، بقیۃ اللہ الاعظم حضرت امام مہدی صاحب الزمان عجل اللہ تعالیٰ فرجہ الشریف۔",
            historicalInfoEn = "Born at dawn on Friday, 15th Shaban 255 AH in Samarra to Imam Hasan al-Askari (AS) and Sayyida Narjis Khatun (SA). The night of 15th Shaban (Shab-e-Barat) is the most blessed night after Laylatul Qadr.",
            historicalInfoUr = "١٥ شعبان المعظم ٢٥٥ ہجری کو بوقتِ سحر سامراء میں حضرت نرجس خاتونؑ کے بطنِ اطہر سے آپ (عج) کی ولادت باسعادت ہوئی۔ شبِ نیمہ شعبان شبِ قدر کے بعد افضل ترین رات ہے۔",
            relatedDuaZiaratId = "dua_nudba",
            relatedDuaZiaratTitle = "Dua al-Nudba",
            customTitleUr = "✨ جشنِ ولادتِ امام زمانہؑ مبارک",
            customMessageUr = "🌸 آج حضرت امام مہدیؑ کی ولادت باسعادت ہے۔ اللہ تعالیٰ ہمیں آپؑ کے ظہور اور نصرت کے لیے تیار رہنے کی توفیق عطا فرمائے۔",
            customTitleAr = "✨ ذكرى ولادة الإمام المهدي المنتظر (عج) مباركة",
            customMessageAr = "🌸 اليوم ذكرى ولادة بقية الله الأعظم الإمام المهدي (عج). اللهم عجل لوليك الفرج واجعلنا من أنصاره وأعوانه.",
            customTitleEn = "✨ Blessed Wiladat of Imam al-Mahdi (عج)",
            customMessageEn = "🌸 Today is the auspicious birth anniversary of Imam Muhammad al-Mahdi (عج). May Allah hasten his reappearance and count us among his helpers."
        ),

        // =========================================================================
        // B. SHUHADA-E-KARBALA & AHLUL BAYT (ع)
        // =========================================================================

        ShiaIslamicEvent(
            id = "hazrat_abbas_wiladat",
            personalityNameEn = "Hazrat Abbas ibn Ali Alamdar (ع)",
            personalityNameUr = "حضرت غازی عباس علمدارؑ",
            personalityNameAr = "أبو الفضل العباس بن علي (ع)",
            eventType = ShiaEventType.WILADAT,
            category = ShiaEventCategory.SHUHADA_KARBALA,
            hijriMonth = 8,
            hijriDay = 4,
            hijriYearText = "26 AH (647 CE)",
            isDisputedDate = false,
            alternativeDateNote = "4 Shaban 26 AH in Madinah.",
            referenceSources = "Allama Muqarram, Al-Abbas; Sheikh Abbas Qummi, Nafas al-Mahmum; Mafatih al-Jinan",
            shortBiographyEn = "Qamar Bani Hashim (Moon of Bani Hashim), son of Amir al-Mu'minin (AS) and Ummul Baneen (SA), and standard-bearer of Imam Hussain (AS) in Karbala.",
            shortBiographyUr = "قمرِ بنی ہاشم، سقائے سکینہؑ، علمدارِ کربلا حضرت ابوالفضل العباس ابن امیرالمؤمنین علیہ السلام۔",
            historicalInfoEn = "Born on 4th Shaban 26 AH in Madinah.",
            historicalInfoUr = "٤ شعبان المعظم ٢٦ ہجری کو مدینہ منورہ میں آپؑ کی ولادت باسعادت ہوئی۔",
            relatedDuaZiaratId = "ziarat_hazrat_abbas",
            relatedDuaZiaratTitle = "Ziyarat of Hazrat Abbas (ع)",
            customTitleUr = "🌙 جشنِ ولادتِ غازی عباس علمدارؑ مبارک",
            customMessageUr = "💚 آج قمرِ بنی ہاشم حضرت ابوالفضل العباسؑ کی ولادت باسعادت ہے۔ تمام مومنین کو دل کی گہرائیوں سے مبارکباد۔"
        ),
        ShiaIslamicEvent(
            id = "hazrat_abbas_shahadat",
            personalityNameEn = "Tasua & Hazrat Abbas ibn Ali Alamdar (ع)",
            personalityNameUr = "یومِ تاسوعا و شہادتِ حضرت غازی عباس علمدارؑ",
            personalityNameAr = "تاسوعاء الحسين وذكرى أبي الفضل العباس (ع)",
            eventType = ShiaEventType.SHAHADAT,
            category = ShiaEventCategory.SHUHADA_KARBALA,
            occasionFilterTag = "AYYAM_E_AZA",
            hijriMonth = 1,
            hijriDay = 9,
            hijriYearText = "61 AH (680 CE)",
            isDisputedDate = false,
            alternativeDateNote = "Martyred on 10 Muharram (Ashura) 61 AH by the Euphrates; specifically commemorated across the Shia world on 9th Muharram (Tasu'a) and Ashura.",
            referenceSources = "Sheikh al-Mufid, Kitab al-Irshad; Sayyid Ibn Tawus, Al-Luhuf; Mafatih al-Jinan",
            shortBiographyEn = "Refused to drink water from the Euphrates while Imam Hussain's (AS) children were thirsty, sacrificing both arms in loyalty to his Imam.",
            shortBiographyUr = "نہرِ فرات پر قبضہ کرنے کے باوجود امام حسینؑ اور اطفالِ حسینی کی پیاس کی خاطر پانی نہ پیا اور وفا کی معراج رقم کی۔",
            historicalInfoEn = "Martyred on Ashura 61 AH beside the Alqamah river in Karbala; Tasu'a (9 Muharram) is dedicated to his remembrance.",
            historicalInfoUr = "یومِ عاشورا ٦١ ہجری کو نہرِ علقمہ کے کنارے شہادت پائی۔ ٩ محرم (تاسوعا) حضرت عباسؑ کے نام سے مخصوص ہے۔",
            relatedDuaZiaratId = "ziarat_hazrat_abbas",
            relatedDuaZiaratTitle = "Ziyarat of Hazrat Abbas (ع)",
            customTitleUr = "🥀 آج یومِ تاسوعا — یادِ غازی عباس علمدارؑ ہے",
            customMessageUr = "😭 علمدارِ وفا حضرت ابوالفضل العباسؑ کی عظیم وفاداری اور شہادت پر تمام عزاداروں کو پرسہ پیش کرتے ہیں۔"
        ),

        ShiaIslamicEvent(
            id = "hazrat_ali_akbar_wiladat",
            personalityNameEn = "Hazrat Ali Akbar ibn Hussain (ع)",
            personalityNameUr = "حضرت علی اکبرؑ",
            personalityNameAr = "السيد علي الأكبر بن الحسين (ع)",
            eventType = ShiaEventType.WILADAT,
            category = ShiaEventCategory.SHUHADA_KARBALA,
            hijriMonth = 8,
            hijriDay = 11,
            hijriYearText = "33 AH (654 CE)",
            isDisputedDate = false,
            alternativeDateNote = "11 Shaban in Madinah.",
            referenceSources = "Sheikh Abbas Qummi, Muntaha al-Amal; Mafatih al-Jinan",
            shortBiographyEn = "Eldest son of Imam Hussain (AS) at Karbala, described by his father as the person most resembling Prophet Muhammad ﷺ in appearance, character, and speech.",
            shortBiographyUr = "شبیہِ پیغمبر ﷺ، فرزندِ سید الشہداء حضرت علی اکبر علیہ السلام جو صورت، سیرت اور گفتار میں رسولِ خدا ﷺ کے ہمشکل تھے۔",
            historicalInfoEn = "Born on 11th Shaban in Madinah; the first martyr from Bani Hashim on the Day of Ashura.",
            historicalInfoUr = "١١ شعبان المعظم کو مدینہ منورہ میں ولادت ہوئی اور یومِ عاشورا بنی ہاشم کے پہلے شہید قرار پائے۔",
            relatedDuaZiaratId = "ziarat_ashura",
            relatedDuaZiaratTitle = "Ziyarat Ashura",
            customTitleUr = "🌙 جشنِ ولادتِ شہزادہ علی اکبرؑ مبارک",
            customMessageUr = "💚 آج شبیہِ مصطفیٰ ﷺ حضرت شہزادہ علی اکبرؑ کی ولادت باسعادت ہے۔ تمام مومنین کو دلی مبارکباد۔"
        ),

        ShiaIslamicEvent(
            id = "hazrat_ali_asghar_wiladat",
            personalityNameEn = "Hazrat Ali Asghar / Abdullah al-Radhi' (ع)",
            personalityNameUr = "شہزادہ علی اصغرؑ",
            personalityNameAr = "الطفل الرضيع عبد الله (علي الأصغر) (ع)",
            eventType = ShiaEventType.WILADAT,
            category = ShiaEventCategory.SHUHADA_KARBALA,
            hijriMonth = 7,
            hijriDay = 10,
            hijriYearText = "60 AH (680 CE)",
            isDisputedDate = true,
            alternativeDateNote = "Commemorated on 10 Rajab 60 AH in Madinah (6 months before Ashura).",
            referenceSources = "Sheikh Abbas Qummi, Nafas al-Mahmum; Bihar al-Anwar, Vol. 45",
            shortBiographyEn = "The six-month-old infant son of Imam Hussain (AS) and Sayyida Rabab (SA), martyred in his father's arms on the Day of Ashura by the three-pronged arrow of Harmala.",
            shortBiographyUr = "امام حسینؑ اور سیدہ ربابؑ کے چھ ماہ کے کمسن شہزادے جنہوں نے میدانِ کربلا میں بابا کی آغوش میں تیرِ سہ شعبہ سے شہادت پائی۔",
            historicalInfoEn = "Born in Rajab 60 AH in Madinah and martyred on 10th Muharram 61 AH in Karbala.",
            historicalInfoUr = "١٠ رجب ٦٠ ہجری کو مدینہ میں ولادت اور ١٠ محرم ٦١ ہجری کو کربلا میں شہادت پائی۔",
            relatedDuaZiaratId = "ziarat_ashura",
            relatedDuaZiaratTitle = "Ziyarat Ashura",
            customTitleUr = "🌙 یومِ ولادتِ شہزادہ علی اصغرؑ",
            customMessageUr = "💚 آج باب الحوائج حضرت شہزادہ علی اصغرؑ کا یومِ ولادت ہے۔ تمام مومنین کو مبارکباد۔"
        ),

        ShiaIslamicEvent(
            id = "hazrat_qasim_wiladat",
            personalityNameEn = "Hazrat Qasim ibn Hasan (ع)",
            personalityNameUr = "شہزادہ قاسم ابنِ حسنؑ",
            personalityNameAr = "القاسم بن الحسن المجتبى (ع)",
            eventType = ShiaEventType.WILADAT,
            category = ShiaEventCategory.SHUHADA_KARBALA,
            hijriMonth = 8,
            hijriDay = 7,
            hijriYearText = "47 AH (667 CE)",
            isDisputedDate = false,
            alternativeDateNote = "7 Shaban 47 AH in Madinah.",
            referenceSources = "Sheikh Abbas Qummi, Nafas al-Mahmum; Bihar al-Anwar, Vol. 45",
            shortBiographyEn = "Young son of Imam Hasan al-Mujtaba (AS) who declared on the Night of Ashura that martyrdom with his uncle Imam Hussain (AS) was 'sweeter than honey' (Ahla min al-'Asal).",
            shortBiographyUr = "کریمِ کربلا امام حسن مجتبیٰؑ کے کمسن فرزند جنہوں نے شبِ عاشور شہادت کو شہد سے زیادہ شیریں قرار دیا۔",
            historicalInfoEn = "Born in 47 AH in Madinah and martyred on 10th Muharram 61 AH in Karbala.",
            historicalInfoUr = "٧ شعبان ٤٧ ہجری کو مدینہ میں ولادت اور عاشورا ٦١ ہجری کو کربلا میں شہادت پائی۔",
            relatedDuaZiaratId = "ziarat_ashura",
            relatedDuaZiaratTitle = "Ziyarat Ashura"
        ),

        ShiaIslamicEvent(
            id = "muslim_ibn_aqeel_shahadat",
            personalityNameEn = "Hazrat Muslim ibn Aqeel (ع) & Day of Arafah",
            personalityNameUr = "یومِ عرفہ و شہادتِ سفیرِ حسینؑ حضرت مسلم بن عقیلؑ",
            personalityNameAr = "يوم عرفة وشهادة سفير الحسين مسلم بن عقيل (ع)",
            eventType = ShiaEventType.SHAHADAT,
            category = ShiaEventCategory.SHUHADA_KARBALA,
            occasionFilterTag = "OCCASION",
            hijriMonth = 12,
            hijriDay = 9,
            hijriYearText = "60 AH (680 CE)",
            isDisputedDate = false,
            alternativeDateNote = "9 Dhul-Hijjah 60 AH (Day of Arafah) in Kufa — consensus date.",
            referenceSources = "Sheikh al-Mufid, Kitab al-Irshad; Mafatih al-Jinan",
            shortBiographyEn = "Cousin and Special Ambassador (Safir) of Imam Hussain (AS) to the people of Kufa, and the first martyr of the uprising of Karbala alongside Hani ibn Urwa (RA).",
            shortBiographyUr = "سید الشہداء امام حسینؑ کے چچا زاد بھائی اور سفیرِ باوفا جنہوں نے کوفہ میں تنہا مقابلہ کرتے ہوئے ہانی بن عروہؓ کے ہمراہ جامِ شہادت نوش کیا۔",
            historicalInfoEn = "Martyred atop Dar al-Imarah in Kufa on 9th Dhul-Hijjah 60 AH (Day of Arafah).",
            historicalInfoUr = "٩ ذوالحجہ ٦٠ ہجری (یومِ عرفہ) کو کوفہ میں شہادت پائی۔ اسی دن دعائے امام حسینؑ در روزِ عرفہ کی تلاوت مسنون ہے۔",
            relatedDuaZiaratId = "dua_arafah",
            relatedDuaZiaratTitle = "Dua Arafah of Imam Hussain (ع)",
            customTitleUr = "🥀 آج یومِ عرفہ و شہادتِ سفیرِ حسینؑ حضرت مسلم بن عقیلؑ ہے",
            customMessageUr = "😭 آج کوفہ میں سفیرِ سید الشہداء حضرت مسلم بن عقیلؑ اور حضرت ہانی بن عروہؓ کا یومِ شہادت ہے۔ تمام عزاداروں کو پرسہ پیش کرتے ہیں۔"
        ),

        ShiaIslamicEvent(
            id = "habib_hurr_ansar_karbala",
            personalityNameEn = "Hazrat Habib ibn Mazahir & Hazrat Hurr Riyahi (ع)",
            personalityNameUr = "حضرت حبیب بن مظاہرؓ، حضرت حر بن یزید ریاحیؓ اور اصحابِ امام حسینؑ",
            personalityNameAr = "حبيب بن مظاهر والحر بن يزيد الرياحي وأصحاب الحسين (ع)",
            eventType = ShiaEventType.SHAHADAT,
            category = ShiaEventCategory.SHUHADA_KARBALA,
            occasionFilterTag = "AYYAM_E_AZA",
            hijriMonth = 1,
            hijriDay = 6,
            hijriYearText = "61 AH (680 CE)",
            isDisputedDate = true,
            alternativeDateNote = "Martyred on 10 Muharram (Ashura) 61 AH; 6th Muharram is traditionally dedicated to Habib ibn Mazahir and the loyal Ansar of Karbala. Exact birth dates are not preserved in early biographical sources.",
            referenceSources = "Sayyid Ibn Tawus, Al-Luhuf; Sheikh Abbas Qummi, Nafas al-Mahmum; Bihar al-Anwar, Vol. 45",
            shortBiographyEn = "Habib ibn Mazahir al-Asadi (the venerable companion of Ali, Hasan, and Hussain AS) and Hurr ibn Yazid al-Riyahi (the exemplar of sincere repentance on the morning of Ashura).",
            shortBiographyUr = "شیخ الانصار حضرت حبیب بن مظاہر اسدیؓ اور صبحِ عاشور توبہ کر کے جنت خریدنے والے جری سردار حضرت حر بن یزید ریاحیؓ اور تمام باوفا اصحابِ حسینی۔",
            historicalInfoEn = "Martyred defending Imam Hussain (AS) on 10th Muharram 61 AH in Karbala.",
            historicalInfoUr = "میدانِ کربلا میں ١٠ محرم ٦١ ہجری کو امام حسینؑ پر اپنی جانیں قربان کیں۔",
            relatedDuaZiaratId = "ziarat_ashura",
            relatedDuaZiaratTitle = "Ziyarat Ashura",
            customTitleUr = "🥀 یادِ حضرت حبیب بن مظاہرؓ، حضرت حرؓ اور اصحابِ کربلا",
            customMessageUr = "😭 سید الشہداء امام حسینؑ کے باوفا اصحاب حضرت حبیب بن مظاہرؓ اور حضرت حر بن یزید ریاحیؓ کی عظیم قربانی کو سلام۔"
        ),

        ShiaIslamicEvent(
            id = "hazrat_zainab_wiladat",
            personalityNameEn = "Sayyida Zainab bint Ali (س)",
            personalityNameUr = "سیدہ زینبِ کبریٰؑ",
            personalityNameAr = "السيدة زينب الكبرى بنت علي (س)",
            eventType = ShiaEventType.WILADAT,
            category = ShiaEventCategory.SHUHADA_KARBALA,
            hijriMonth = 5,
            hijriDay = 5,
            hijriYearText = "5 AH (626 CE)",
            isDisputedDate = false,
            alternativeDateNote = "5 Jumada al-Awwal 5 AH in Madinah.",
            referenceSources = "Sheikh Ja'far al-Naqdi, Zainab al-Kubra; Mafatih al-Jinan",
            shortBiographyEn = "Aqila Bani Hashim and Sharikat al-Hussain (Partner in Imam Hussain's mission), whose historic sermons in Kufa and Yazid's court in Damascus shook the Umayyad throne.",
            shortBiographyUr = "عقیلۂ بنی ہاشم، شریکۃ الحسین حضرت سیدہ زینبِ کبریٰ سلام اللہ علیہا جن کے خطبات نے کوفہ و شام میں یزیدیت کو رسوا کیا۔",
            historicalInfoEn = "Born on 5th Jumada al-Awwal 5 AH in Madinah to Imam Ali (AS) and Sayyida Fatima Zahra (SA).",
            historicalInfoUr = "٥ جمادی الاولیٰ ٥ ہجری کو مدینہ منورہ میں ولادت باسعادت ہوئی۔",
            relatedDuaZiaratId = "ziarat_nahiya",
            relatedDuaZiaratTitle = "Ziyarat Nahiya Muqaddasa",
            customTitleUr = "🌙 جشنِ ولادتِ سیدہ زینبِ کبریٰؑ مبارک",
            customMessageUr = "💚 آج عقیلۂ بنی ہاشم سیدہ زینبِ کبریٰ سلام اللہ علیہا کی ولادت باسعادت ہے۔ تمام مومنین کو دلی مبارکباد۔"
        ),
        ShiaIslamicEvent(
            id = "hazrat_zainab_wafat",
            personalityNameEn = "Sayyida Zainab bint Ali (س)",
            personalityNameUr = "سیدہ زینبِ کبریٰؑ",
            personalityNameAr = "السيدة زينب الكبرى (س)",
            eventType = ShiaEventType.SHAHADAT,
            category = ShiaEventCategory.SHUHADA_KARBALA,
            hijriMonth = 7,
            hijriDay = 15,
            hijriYearText = "62 AH (682 CE)",
            isDisputedDate = false,
            alternativeDateNote = "15 Rajab 62 AH is the widely observed date of her passing/martyrdom.",
            referenceSources = "Sheikh Ja'far al-Naqdi, Zainab al-Kubra; Mafatih al-Jinan",
            shortBiographyEn = "After carrying the banner of Karbala's message and protecting Imam Zain ul Abideen (AS), she departed this world in 62 AH.",
            shortBiographyUr = "واقعہ کربلا کے بعد پیغامِ حسینی کی پاسبانی کرتے ہوئے ١٥ رجب ٦٢ ہجری کو وفات/شہادت پائی۔ آپؑ کا روضہ دمشق (شام) میں ہے۔",
            historicalInfoEn = "Passed away on 15th Rajab 62 AH; her sacred shrine in Zainabiyyah, Damascus is visited by millions.",
            historicalInfoUr = "١٥ رجب المرجب ٦٢ ہجری کو آپؑ کی وفات ہوئی۔",
            relatedDuaZiaratId = "ziarat_nahiya",
            relatedDuaZiaratTitle = "Ziyarat Nahiya Muqaddasa",
            customTitleUr = "🖤 آج یومِ وفاتِ سیدہ زینبِ کبریٰؑ ہے",
            customMessageUr = "😭 آج شریکۃ الحسین حضرت سیدہ زینبِ کبریٰ سلام اللہ علیہا کا یومِ وفات ہے۔ تمام عزاداروں کو تعزیت پیش کرتے ہیں۔"
        ),

        ShiaIslamicEvent(
            id = "ummul_baneen_wafat",
            personalityNameEn = "Hazrat Ummul Baneen Fatima bint Hizam (س)",
            personalityNameUr = "حضرت ام البنینؑ",
            personalityNameAr = "السيدة أم البنين فاطمة بنت حزام (س)",
            eventType = ShiaEventType.SHAHADAT,
            category = ShiaEventCategory.SHUHADA_KARBALA,
            hijriMonth = 6,
            hijriDay = 13,
            hijriYearText = "64 AH (684 CE)",
            isDisputedDate = false,
            alternativeDateNote = "13 Jumada al-Thani 64 AH in Madinah. Exact birth day/month is not recorded in classical sources.",
            referenceSources = "Sheikh Abbas Qummi, Muntaha al-Amal; Mafatih al-Jinan",
            shortBiographyEn = "Noble wife of Amir al-Mu'minin Imam Ali (AS) and mother of Hazrat Abbas (AS) and his three brothers (Abdullah, Jafar, Uthman), all four martyred defending Imam Hussain (AS) at Karbala.",
            shortBiographyUr = "زوجہ امیرالمؤمنینؑ اور مادرِ حضرت عباس علمدارؑ جن کے چاروں بیٹے کربلا میں امام حسینؑ پر قربان ہوئے؛ آپؑ کو باب الحوائج کے لقب سے یاد کیا جاتا ہے۔",
            historicalInfoEn = "Passed away on 13th Jumada al-Thani 64 AH in Madinah and was buried in Jannat al-Baqi.",
            historicalInfoUr = "١٣ جمادی الثانی ٦٤ ہجری کو مدینہ منورہ میں وفات پائی اور جنت البقیع میں مدفون ہوئیں۔",
            relatedDuaZiaratId = "ziarat_umm_ul_baneen",
            relatedDuaZiaratTitle = "Ziyarat of Hazrat Ummul Baneen (س)",
            customTitleUr = "🖤 آج یومِ وفاتِ مادرِ عباسؑ حضرت ام البنینؑ ہے",
            customMessageUr = "😭 آج باب الحوائج حضرت ام البنین سلام اللہ علیہا کا یومِ وفات ہے۔ تمام مومنین و مومنات کو تعزیت پیش کرتے ہیں۔"
        ),

        ShiaIslamicEvent(
            id = "hazrat_sakina_ruqayya_shahadat",
            personalityNameEn = "Hazrat Sakina / Ruqayya bint al-Hussain (س)",
            personalityNameUr = "شہزادی سکینہ (رقیہ) بنت الحسینؑ",
            personalityNameAr = "السيدة رقية (سكينة) بنت الإمام الحسين (س)",
            eventType = ShiaEventType.SHAHADAT,
            category = ShiaEventCategory.SHUHADA_KARBALA,
            occasionFilterTag = "AYYAM_E_AZA",
            hijriMonth = 2,
            hijriDay = 5,
            hijriYearText = "61 AH (680 CE)",
            isDisputedDate = false,
            alternativeDateNote = "5 Safar 61 AH in the ruins (Kharaba) of Damascus.",
            referenceSources = "Ibn Funduq, Lubab al-Ansab; Sheikh Abbas Qummi, Nafas al-Mahmum; Mafatih al-Jinan",
            shortBiographyEn = "Beloved young daughter of Imam Hussain (AS) who passed away in grief in the ruins of Damascus upon seeing her father's sacred head.",
            shortBiographyUr = "امام حسینؑ کی کمسن لاڈلی شہزادی جنہوں نے زندانِ شام میں بابا کے سرِ اطہر سے لپٹ کر شہادت پائی۔",
            historicalInfoEn = "Martyred on 5th Safar 61 AH in Damascus, where her illuminated shrine stands today.",
            historicalInfoUr = "٥ صفر المظفر ٦١ ہجری کو خراباتِ شام (دمشق) میں شہادت پائی۔",
            relatedDuaZiaratId = "ziarat_nahiya",
            relatedDuaZiaratTitle = "Ziyarat Nahiya Muqaddasa",
            customTitleUr = "🥀 آج یومِ شہادتِ شہزادی سکینہ (رقیہ) بنت الحسینؑ ہے",
            customMessageUr = "😭 آج زندانِ شام کی کمسن شہزادی حضرت سکینہ (رقیہ) بنت الحسینؑ کا یومِ شہادت ہے۔ تمام اہلِ عزا کو پرسہ۔"
        ),

        ShiaIslamicEvent(
            id = "hazrat_rabab_wafat",
            personalityNameEn = "Sayyida Rabab bint Imra' al-Qais (س)",
            personalityNameUr = "سیدہ رباب بنت امرؤ القیسؑ",
            personalityNameAr = "السيدة الرباب بنت امرئ القيس (س)",
            eventType = ShiaEventType.SHAHADAT,
            category = ShiaEventCategory.SHUHADA_KARBALA,
            occasionFilterTag = "AYYAM_E_AZA",
            hijriMonth = 1,
            hijriDay = 12,
            hijriYearText = "62 AH (681 CE)",
            isDisputedDate = true,
            alternativeDateNote = "Historical sources (Ibn al-Athir, Al-Kamil; Sheikh Abbas Qummi) state she lived one year after Ashura weeping for Imam Hussain (AS) and never sat under shade, passing away in 62 AH.",
            referenceSources = "Ibn al-Athir, Al-Kamil fi al-Tarikh; Sheikh Abbas Qummi, Muntaha al-Amal",
            shortBiographyEn = "Loyal wife of Imam Hussain (AS) and mother of Hazrat Ali Asghar (AS) and Sayyida Sakina (SA), who refused to sit under any roof or shade after the tragedy of Karbala.",
            shortBiographyUr = "زوجہ سید الشہداء امام حسینؑ اور مادرِ علی اصغرؑ جنہوں نے کربلا کے بعد غمِ حسینؑ میں کبھی سائے کے نیچے بیٹھنا گوارا نہ کیا۔",
            historicalInfoEn = "Returned to Madinah with the caravan of Ahlul Bayt and passed away in deep grief one year after Ashura in 62 AH.",
            historicalInfoUr = "اسیریِ شام کے بعد مدینہ واپس تشریف لائیں اور واقعہ کربلا کے ایک سال بعد ٦٢ ہجری میں وفات پائیں۔",
            relatedDuaZiaratId = "ziarat_ashura",
            relatedDuaZiaratTitle = "Ziyarat Ashura"
        ),

        // =========================================================================
        // C. IMPORTANT SHIA ISLAMIC OCCASIONS (EIDS, AYYAM-E-AZA, NIGHTS OF WORSHIP)
        // =========================================================================

        ShiaIslamicEvent(
            id = "first_muharram_aza_start",
            personalityNameEn = "1st Muharram — Start of Ayyam-e-Aza & Hijri New Year",
            personalityNameUr = "یکم محرم الحرام — آغازِ ایامِ عزا و اسلامی نیا سال",
            personalityNameAr = "غرة محرم الحرام — بداية أيام العزاء الحسيني",
            eventType = ShiaEventType.SHAHADAT,
            category = ShiaEventCategory.ISLAMIC_OCCASION,
            occasionFilterTag = "AYYAM_E_AZA",
            hijriMonth = 1,
            hijriDay = 1,
            hijriYearText = "Annual Hijri Calendar",
            isDisputedDate = false,
            alternativeDateNote = "1st Muharram marks the commencement of the mourning period of Sayyid al-Shuhada Imam Hussain (AS).",
            referenceSources = "Sheikh Abbas Qummi, Mafatih al-Jinan; Wasail al-Shia",
            shortBiographyEn = "The month of Muharram is the month in which justice rose against oppression through the sacrifice of Imam Hussain (AS).",
            shortBiographyUr = "ماہِ محرم الحرام کا آغاز جس کے بارے میں امام رضاؑ نے فرمایا کہ جب محرم کا چاندطلوع ہوتا تو میرے والدِ گرامی لبوں پر مسکراہٹ نہ لاتے تھے۔",
            historicalInfoEn = "On the 2nd of Muharram 61 AH, the caravan of Imam Hussain (AS) arrived at the land of Karbala.",
            historicalInfoUr = "یکم محرم سے تمام امام بارگاہوں اور گھروں میں فرشِ عزا بچھایا جاتا ہے اور ٢ محرم ٦١ ہجری کو قافلہ حسینی کربلا پہنچا۔",
            relatedDuaZiaratId = "ziarat_ashura",
            relatedDuaZiaratTitle = "Ziyarat Ashura",
            customTitleUr = "🖤 آغازِ ماہِ محرم الحرام و ایامِ عزا",
            customMessageUr = "😭 ماہِ عزا محرم الحرام کا آغاز ہو چکا ہے۔ امامِ زمانہ (عج) اور تمام عزاداروں کو سید الشہداء امام حسینؑ کا پرسہ پیش کرتے ہیں۔"
        ),

        ShiaIslamicEvent(
            id = "arbaeen_imam_hussain",
            personalityNameEn = "Arbaeen of Imam Hussain & Martyrs of Karbala (ع)",
            personalityNameUr = "چہلم (اربعین) سید الشہداء امام حسینؑ",
            personalityNameAr = "أربعينية الإمام الحسين وشهداء كربلاء (ع)",
            eventType = ShiaEventType.SHAHADAT,
            category = ShiaEventCategory.ISLAMIC_OCCASION,
            occasionFilterTag = "AYYAM_E_AZA",
            hijriMonth = 2,
            hijriDay = 20,
            hijriYearText = "61 AH (680 CE)",
            isDisputedDate = false,
            alternativeDateNote = "20 Safar — 40th day after the martyrdom of Imam Hussain (AS).",
            referenceSources = "Sheikh al-Tusi, Misbah al-Mutahajjid; Imam Hasan al-Askari (AS) Hadith on Five Signs of a Believer; Mafatih al-Jinan",
            shortBiographyEn = "Marks the 40th day after Ashura when the companion Jabir ibn Abdullah al-Ansari (RA) and the Ahlul Bayt (AS) visited the sacred graves of Karbala.",
            shortBiographyUr = "شہادتِ امام حسینؑ کے چالیسویں روز صحابیِ رسول حضرت جابر بن عبداللہ انصاریؓ اور اسیرانِ اہلِ بیتؑ نے کربلا میں حاضری دی۔",
            historicalInfoEn = "Observed on 20th Safar as one of the five signs of a believer (reciting Ziyarat Arbaeen).",
            historicalInfoUr = "٢٠ صفر المظفر کو اربعینِ حسینی منایا جاتا ہے اور زیارتِ اربعین کی تلاوت مومن کی علامات میں سے ہے۔",
            relatedDuaZiaratId = "ziarat_arbaeen",
            relatedDuaZiaratTitle = "Ziyarat Arbaeen",
            customTitleUr = "🖤 آج اربعین (چہلم) سید الشہداء امام حسینؑ ہے",
            customMessageUr = "😭 آج سید الشہداء حضرت امام حسینؑ اور شہدائے کربلا کا یومِ اربعین ہے۔ تمام عزاداروں کو تعزیت پیش کرتے ہیں۔"
        ),

        ShiaIslamicEvent(
            id = "khadija_kubra_wafat",
            personalityNameEn = "Sayyida Khadija al-Kubra Ummul Mu'minin (س)",
            personalityNameUr = "ام المؤمنین حضرت خدیجۃ الکبریٰؑ",
            personalityNameAr = "أم المؤمنين السيدة خديجة الكبرى (س)",
            eventType = ShiaEventType.SHAHADAT,
            category = ShiaEventCategory.SHUHADA_KARBALA,
            hijriMonth = 9,
            hijriDay = 10,
            hijriYearText = "10th Year of Bi'thah ('Aam al-Huzn)",
            isDisputedDate = false,
            alternativeDateNote = "10 Ramadan, 3 years before Hijrah in Makkah.",
            referenceSources = "Sheikh al-Mufid, Al-Muqni'ah; Allama Majlisi, Bihar al-Anwar, Vol. 19; Mafatih al-Jinan",
            shortBiographyEn = "First wife of Prophet Muhammad ﷺ, mother of Sayyida Fatima Zahra (SA), and the first woman to embrace Islam and dedicate all her wealth to the defense of the Prophet ﷺ.",
            shortBiographyUr = "مادرِ سیدہ فاطمہ زہراؑ، زوجہ رسولِ خدا ﷺ اور اسلام کی پہلی خاتون جنہوں نے اپنا تمام مال دینِ اسلام کی نصرت میں وقف کیا۔",
            historicalInfoEn = "Passed away on 10th Ramadan in Makkah and was buried in Jannat al-Mu'alla.",
            historicalInfoUr = "١٠ رمضان المبارک کو مکہ مکرمہ میں وفات پائی اور جنت المعلیٰ میں مدفون ہوئیں۔",
            relatedDuaZiaratId = "ziarat_lady_khadija",
            relatedDuaZiaratTitle = "Ziyarat of Sayyida Khadija (س)",
            customTitleUr = "🖤 آج یومِ وفاتِ ام المؤمنین حضرت خدیجۃ الکبریٰؑ ہے",
            customMessageUr = "😭 آج محسنۂ اسلام حضرت خدیجۃ الکبریٰ سلام اللہ علیہا کا یومِ وفات ہے۔ تمام مومنین کو تعزیت پیش کرتے ہیں۔"
        ),

        ShiaIslamicEvent(
            id = "laylatul_qadr_19",
            personalityNameEn = "1st Laylatul Qadr & Strike Night of Imam Ali (ع)",
            personalityNameUr = "پہلی شبِ قدر و شبِ ضربتِ امیرالمؤمنین مولا علیؑ",
            personalityNameAr = "ليلة القدر الأولى وليلة ضربة أمير المؤمنين (ع)",
            eventType = ShiaEventType.SHAHADAT,
            category = ShiaEventCategory.ISLAMIC_OCCASION,
            occasionFilterTag = "OCCASION",
            hijriMonth = 9,
            hijriDay = 19,
            hijriYearText = "40 AH (661 CE)",
            isDisputedDate = false,
            alternativeDateNote = "19th, 21st, and 23rd nights of Ramadan are the three nights of Laylatul Qadr in Imami Hadith.",
            referenceSources = "Al-Kulayni, Al-Kafi, Vol. 4; Sheikh Abbas Qummi, Mafatih al-Jinan",
            shortBiographyEn = "The first of the blessed Nights of Decree (Laylatul Qadr) and the dawn on which Amir al-Mu'minin Imam Ali (AS) was struck in the Mihrab of Masjid al-Kufa.",
            shortBiographyUr = "رمضان المبارک کی انیسویں شب پہلی شبِ قدر ہے اور اسی صبح مسجدِ کوفہ کے محراب میں مولا علیؑ کے سرِ اقدس پر ضربت لگی۔",
            historicalInfoEn = "Believers spend the night in A'mal of Laylatul Qadr, Quran on head supplications, and reciting Dua Jawshan Kabeer.",
            historicalInfoUr = "اس رات اعمالِ شبِ قدر، قرآن بسر اور دعائے جوشن کبیر کی تلاوت کی جاتی ہے۔",
            relatedDuaZiaratId = "dua_jawshan_kabeer",
            relatedDuaZiaratTitle = "Dua Jawshan Kabeer"
        ),

        ShiaIslamicEvent(
            id = "laylatul_qadr_23",
            personalityNameEn = "Laylatul Qadr al-Kubra (23rd Night of Ramadan)",
            personalityNameUr = "شبِ قدرِ کبریٰ (۲۳ رمضان المبارک)",
            personalityNameAr = "ليلة القدر الكبرى (ليلة ٢٣ رمضان)",
            eventType = ShiaEventType.OCCASION,
            category = ShiaEventCategory.ISLAMIC_OCCASION,
            occasionFilterTag = "OCCASION",
            hijriMonth = 9,
            hijriDay = 23,
            hijriYearText = "Annual Ramadan",
            isDisputedDate = false,
            alternativeDateNote = "According to numerous narrations from Imam al-Baqir (AS) and Imam al-Sadiq (AS), the 23rd night is the most likely night of Laylatul Qadr.",
            referenceSources = "Al-Kulayni, Al-Kafi, Vol. 4, p. 156; Sheikh Abbas Qummi, Mafatih al-Jinan",
            shortBiographyEn = "The Night of Decree, which is better than a thousand months (Surah al-Qadr 97:3), in which the Holy Quran was revealed and annual decrees are presented to the Living Imam (AJ).",
            shortBiographyUr = "لیلة القدر خیر من الف شہر — وہ عظیم رات جو ہزار مہینوں سے افضل ہے اور جس میں پورے سال کے امور امامِ زمانہ (عج) کی خدمت میں پیش ہوتے ہیں۔",
            historicalInfoEn = "Recommended deeds include Ghusl, reciting Surah al-Ankabut, Surah al-Rum, and Surah al-Dukhan, Ziyarat of Imam Hussain (AS), and Dua Jawshan Kabeer.",
            historicalInfoUr = "اس شب کے اعمال میں غسل، زیارتِ امام حسینؑ، دعائے جوشن کبیر، قرآن بسر اور سورہ عنکبوت، روم اور دخان کی تلاوت شامل ہے۔",
            relatedDuaZiaratId = "dua_jawshan_kabeer",
            relatedDuaZiaratTitle = "Dua Jawshan Kabeer",
            customTitleUr = "✨ آج عظیم الشان شبِ قدر (۲۳ رمضان) ہے",
            customMessageUr = "🌸 آج کی شب ہزار مہینوں سے افضل ہے۔ اعمالِ شبِ قدر اور ظہورِ امامِ زمانہ (عج) کے لیے خصوصی دعا کیجیے۔"
        ),

        ShiaIslamicEvent(
            id = "eid_ul_fitr",
            personalityNameEn = "Eid ul-Fitr",
            personalityNameUr = "عید الفطر المبارک",
            personalityNameAr = "عيد الفطر المبارك",
            eventType = ShiaEventType.EID,
            category = ShiaEventCategory.ISLAMIC_OCCASION,
            occasionFilterTag = "EID",
            hijriMonth = 10,
            hijriDay = 1,
            hijriYearText = "1 Shawwal",
            isDisputedDate = false,
            alternativeDateNote = "1st Shawwal according to verified crescent moon sighting.",
            referenceSources = "Sheikh al-Tusi, Misbah al-Mutahajjid; Sheikh Abbas Qummi, Mafatih al-Jinan",
            shortBiographyEn = "The blessed Day of Reward marking the completion of the fasts of Ramadan, celebrated with Zakat al-Fitr, Salatul Eid, Ziyarat of Imam Hussain (AS), and Dua Nudba.",
            shortBiographyUr = "ماہِ صیام کے اختتام پر اللہ تعالیٰ کی جانب سے مومنین کے لیے انعام و بخشش کا عظیم دن۔",
            historicalInfoEn = "In Shia jurisprudence, Zakat al-Fitr becomes obligatory at sunset on the eve of Eid ul-Fitr.",
            historicalInfoUr = "یکم شوال کو فطرہ ادا کرنا، نمازِ عید پڑھنا اور دعائے ندبہ و زیارتِ امام حسینؑ پڑھنا مسنون ہے۔",
            relatedDuaZiaratId = "dua_nudba",
            relatedDuaZiaratTitle = "Dua al-Nudba",
            customTitleUr = "🌙 عید الفطر مبارک!",
            customMessageUr = "💚 تمام مومنین و مومنات کو عید الفطر کی خوشیاں مبارک ہوں۔ اللہ تعالیٰ آپ کے روزے اور عبادات قبول فرمائے۔"
        ),

        ShiaIslamicEvent(
            id = "fatima_masuma_wiladat",
            personalityNameEn = "Sayyida Fatima al-Masuma of Qom (س)",
            personalityNameUr = "حضرت فاطمہ معصومہ قمؑ",
            personalityNameAr = "السيدة فاطمة المعصومة بنت الإمام الكاظم (س)",
            eventType = ShiaEventType.WILADAT,
            category = ShiaEventCategory.SHUHADA_KARBALA,
            hijriMonth = 11,
            hijriDay = 1,
            hijriYearText = "173 AH (790 CE)",
            isDisputedDate = false,
            alternativeDateNote = "1 Dhul-Qadah 173 AH in Madinah.",
            referenceSources = "Allama Majlisi, Bihar al-Anwar, Vol. 48; Mafatih al-Jinan",
            shortBiographyEn = "Daughter of Imam Musa al-Kazim (AS) and full sister of Imam Ali al-Raza (AS), revered as Karimat Ahlul Bayt; her shrine in Qom is the heart of the Shia scholarly world.",
            shortBiographyUr = "دخترِ امام موسیٰ کاظمؑ، ہمشیرہ امام علی رضاؑ اور کریمہ اہلِ بیت حضرت فاطمہ معصومہ سلام اللہ علیہا۔",
            historicalInfoEn = "Born on 1st Dhul-Qadah 173 AH in Madinah.",
            historicalInfoUr = "یکم ذوالقعدہ ١٧٣ ہجری کو مدینہ منورہ میں آپؑ کی ولادت باسعادت ہوئی۔",
            relatedDuaZiaratId = "ziarat_masuma_qom",
            relatedDuaZiaratTitle = "Ziyarat of Sayyida Fatima Masuma (س)"
        ),
        ShiaIslamicEvent(
            id = "fatima_masuma_wafat",
            personalityNameEn = "Sayyida Fatima al-Masuma of Qom (س)",
            personalityNameUr = "حضرت فاطمہ معصومہ قمؑ",
            personalityNameAr = "السيدة فاطمة المعصومة (س)",
            eventType = ShiaEventType.SHAHADAT,
            category = ShiaEventCategory.SHUHADA_KARBALA,
            hijriMonth = 4,
            hijriDay = 10,
            hijriYearText = "201 AH (816 CE)",
            isDisputedDate = true,
            alternativeDateNote = "10 Rabi al-Thani 201 AH in Qom (12 Rabi al-Thani also reported).",
            referenceSources = "Allama Majlisi, Bihar al-Anwar, Vol. 48; Mafatih al-Jinan",
            shortBiographyEn = "Fell ill in Saveh while traveling to Khorasan to reunite with her brother Imam Ali al-Raza (AS) and passed away in Qom.",
            shortBiographyUr = "اپنے بھائی امام علی رضاؑ کی زیارت کے سفر کے دوران قمِ مقدسہ میں ١٠ ربیع الثانی ٢٠١ ہجری کو وفات/شہادت پائی۔",
            historicalInfoEn = "Imam al-Raza (AS), Imam al-Jawad (AS), and Imam al-Sadiq (AS) guaranteed Paradise for whoever visits her shrine in Qom with recognition of her right.",
            historicalInfoUr = "ائمہ معصومینؑ نے آپؑ کی زیارت کی عظیم فضیلت بیان فرمائی ہے کہ آپؑ کی زیارت کرنے والے پر جنت واجب ہے۔",
            relatedDuaZiaratId = "ziarat_masuma_qom",
            relatedDuaZiaratTitle = "Ziyarat of Sayyida Fatima Masuma (س)"
        ),

        ShiaIslamicEvent(
            id = "eid_ul_adha",
            personalityNameEn = "Eid ul-Adha (Day of Sacrifice)",
            personalityNameUr = "عید الاضحیٰ المبارک",
            personalityNameAr = "عيد الأضحى المبارك",
            eventType = ShiaEventType.EID,
            category = ShiaEventCategory.ISLAMIC_OCCASION,
            occasionFilterTag = "EID",
            hijriMonth = 12,
            hijriDay = 10,
            hijriYearText = "10 Dhul-Hijjah",
            isDisputedDate = false,
            alternativeDateNote = "10th Dhul-Hijjah.",
            referenceSources = "Sheikh al-Tusi, Misbah al-Mutahajjid; Sheikh Abbas Qummi, Mafatih al-Jinan",
            shortBiographyEn = "The Great Festival of Sacrifice commemorating the devotion of Prophet Ibrahim (AS) and Prophet Isma'il (AS), observed during the Hajj rites in Mina.",
            shortBiographyUr = "حضرت ابراہیم خلیل اللہؑ اور حضرت اسماعیل ذبیح اللہؑ کی عظیم قربانی اور تسلیم و رضا کی یادگار عید۔",
            historicalInfoEn = "Recommended acts include Ghusl, Eid prayer, sacrifice (Qurbani), Dua Nudba, and Ziyarat of Imam Hussain (AS).",
            historicalInfoUr = "١٠ ذوالحجہ کو غسل، نمازِ عید، قربانی، زیارتِ امام حسینؑ اور دعائے ندبہ کی تلاوت مسنون ہے۔",
            relatedDuaZiaratId = "dua_nudba",
            relatedDuaZiaratTitle = "Dua al-Nudba",
            customTitleUr = "🌙 عید الاضحیٰ مبارک!",
            customMessageUr = "💚 تمام مومنین و مومنات کو عید الاضحیٰ کی دلی مبارکباد۔ اللہ تعالیٰ آپ کی قربانیاں اور عبادات قبول فرمائے۔"
        ),

        ShiaIslamicEvent(
            id = "eid_al_ghadir",
            personalityNameEn = "Eid al-Ghadir (Wilayat of Imam Ali ع)",
            personalityNameUr = "عیدِ غدیرِ خم (اعلانِ ولایتِ مولا علیؑ)",
            personalityNameAr = "عيد الغدير الأغر (تنصيب الإمام علي ع)",
            eventType = ShiaEventType.EID,
            category = ShiaEventCategory.ISLAMIC_OCCASION,
            occasionFilterTag = "EID",
            hijriMonth = 12,
            hijriDay = 18,
            hijriYearText = "10 AH (632 CE)",
            isDisputedDate = false,
            alternativeDateNote = "18 Dhul-Hijjah 10 AH at Ghadir Khumm — Eidullah al-Akbar.",
            referenceSources = "Allama Amini, Al-Ghadir; Al-Kulayni, Al-Kafi; Sheikh Abbas Qummi, Mafatih al-Jinan",
            shortBiographyEn = "The Greatest Eid of Allah (Eidullah al-Akbar), when Prophet Muhammad ﷺ proclaimed at Ghadir Khumm: 'Of whomsoever I am Mawla, this Ali is his Mawla.'",
            shortBiographyUr = "عید اللہ الاکبر — ١٨ ذوالحجہ ١٠ ہجری کو غدیرِ خم کے میدان میں رسولِ خدا ﷺ نے ’من کنت مولاہ فہٰذا علی مولاہ‘ کا اعلان فرمایا۔",
            historicalInfoEn = "On this day verse 5:67 (Balligh ma unzila ilayk) and verse 5:3 (Al-yawma akmaltu lakum dinakum) were revealed.",
            historicalInfoUr = "اسی عظیم دن آیتِ تبلیغ اور آیتِ اکمالِ دین نازل ہوئیں اور نعمتِ ولایت تمام ہوئی۔",
            relatedDuaZiaratId = "ziarat_aminullah",
            relatedDuaZiaratTitle = "Ziyarat Aminullah",
            customTitleUr = "🌙 جشنِ عیدِ غدیرِ خم مبارک",
            customMessageUr = "💚 آج عید اللہ الاکبر (عیدِ غدیر) اور اعلانِ ولایتِ امیرالمؤمنین حضرت علیؑ کا عظیم دن ہے۔ تمام مومنین کو عیدِ غدیر مبارک۔"
        ),

        ShiaIslamicEvent(
            id = "eid_al_mubahila",
            personalityNameEn = "Eid al-Mubahila & Day of Khatam (Ring of Imam Ali ع)",
            personalityNameUr = "عیدِ مباہلہ و یومِ تصدقِ خاتم",
            personalityNameAr = "عيد المباهلة ويوم التصدق بالخاتم",
            eventType = ShiaEventType.EID,
            category = ShiaEventCategory.ISLAMIC_OCCASION,
            occasionFilterTag = "EID",
            hijriMonth = 12,
            hijriDay = 24,
            hijriYearText = "9 AH (631 CE)",
            isDisputedDate = false,
            alternativeDateNote = "24 Dhul-Hijjah 9 AH in Madinah.",
            referenceSources = "Sheikh al-Tusi, Misbah al-Mutahajjid; Allama Majlisi, Bihar al-Anwar, Vol. 21; Mafatih al-Jinan",
            shortBiographyEn = "Commemorates the historic event of Mubahila (Surah Aal-e-Imran 3:61) when the Holy Prophet ﷺ brought only Imam Ali, Sayyida Fatima, Imam Hasan, and Imam Hussain (AS), as well as the revelation of Verse of Wilayah (5:55).",
            shortBiographyUr = "آیتِ مباہلہ (سورہ آلِ عمران ٦١) کی عظیم مناسبت جب رسولِ خدا ﷺ پنجتنِ پاکؑ کو لے کر میدانِ مباہلہ میں تشریف لے گئے، اور اسی روز حالتِ رکوع میں زکوٰۃ دینے پر آیتِ ولایت (سورہ مائدہ ٥٥) نازل ہوئی۔",
            historicalInfoEn = "Reciting Dua al-Mubahila, Ghusl, fasting, and Ziyarat of Amir al-Mu'minin (AS) are highly recommended on 24th Dhul-Hijjah.",
            historicalInfoUr = "٢٤ ذوالحجہ کو غسل، روزہ، دعائے مباہلہ اور زیارتِ امیرالمؤمنینؑ پڑھنے کی بے حد تاکید وارد ہوئی ہے۔",
            relatedDuaZiaratId = "hadith_e_kisa",
            relatedDuaZiaratTitle = "Hadith-e-Kisa (Panjtan Pak ع)",
            customTitleUr = "🌙 جشنِ عیدِ مباہلہ مبارک",
            customMessageUr = "💚 آج پنجتنِ پاکؑ کی حقانیت کے اعلان کا عظیم دن (عیدِ مباہلہ) اور یومِ نزولِ آیتِ ولایت ہے۔ تمام مومنین کو مبارکباد۔"
        )
    )

    fun getEventById(id: String): ShiaIslamicEvent? =
        allEvents.firstOrNull { it.id == id }

    fun getEventsForHijriDate(hijriMonth: Int, hijriDay: Int): List<ShiaIslamicEvent> =
        allEvents.filter { it.hijriMonth == hijriMonth && it.hijriDay == hijriDay }

    fun getEventsForHijriMonth(hijriMonth: Int): List<ShiaIslamicEvent> =
        allEvents.filter { it.hijriMonth == hijriMonth }.sortedBy { it.hijriDay }

    data class UpcomingShiaEventItem(
        val event: ShiaIslamicEvent,
        val daysUntil: Int,
        val estimatedGregorianFormatted: String
    )

    /**
     * Computes the number of days from today's Hijri date (adjusted by [hijriAdjustmentDays])
     * until each event in the calendar year, returning events sorted by [daysUntil] ascending.
     */
    fun getUpcomingEvents(
        hijriAdjustmentDays: Int = 0,
        timeZoneId: String = TimeZone.getDefault().id
    ): List<UpcomingShiaEventItem> {
        val tz = TimeZone.getTimeZone(timeZoneId)
        val baseCal = Calendar.getInstance(tz)

        val monthNames = arrayOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")
        val dayLookup = HashMap<Pair<Int, Int>, Pair<Int, String>>()

        val scanCal = baseCal.clone() as Calendar
        for (offset in 0..370) {
            val y = scanCal.get(Calendar.YEAR)
            val m = scanCal.get(Calendar.MONTH) + 1
            val d = scanCal.get(Calendar.DAY_OF_MONTH)
            val (_, hM, hD) = ShiaPrayerTimeCalculator.computeHijriTriple(y, m, d, hijriAdjustmentDays)
            val key = hM to hD
            if (!dayLookup.containsKey(key)) {
                val gregStr = "${monthNames[(m - 1).coerceIn(0, 11)]} $d, $y"
                dayLookup[key] = offset to gregStr
            }
            scanCal.add(Calendar.DAY_OF_MONTH, 1)
        }

        return allEvents.map { ev ->
            val match = dayLookup[ev.hijriMonth to ev.hijriDay]
                ?: dayLookup[ev.hijriMonth to (ev.hijriDay - 1).coerceAtLeast(1)]
                ?: (180 to "")
            UpcomingShiaEventItem(
                event = ev,
                daysUntil = match.first,
                estimatedGregorianFormatted = match.second
            )
        }.sortedWith(compareBy({ it.daysUntil }, { it.event.hijriMonth }, { it.event.hijriDay }))
    }

    data class HijriCalendarCell(
        val hijriYear: Int,
        val hijriMonth: Int,
        val hijriDay: Int,
        val gregorianLabel: String, // e.g. "Nov 17"
        val fullGregorianFormatted: String, // e.g. "Nov 17, 2026"
        val dayOfWeekIndex: Int, // 0 = Sun .. 6 = Sat
        val isToday: Boolean,
        val events: List<ShiaIslamicEvent>
    )

    /**
     * Generates a complete 29 or 30-day Hijri Month Calendar grid for [targetHijriYear] and [targetHijriMonth]
     * using astronomical/tabular Hijri mapping + the user's [hijriAdjustmentDays].
     */
    fun buildMonthlyCalendarGrid(
        targetHijriYear: Int,
        targetHijriMonth: Int,
        hijriAdjustmentDays: Int = 0,
        timeZoneId: String = TimeZone.getDefault().id
    ): List<HijriCalendarCell> {
        val tz = TimeZone.getTimeZone(timeZoneId)
        val todayCal = Calendar.getInstance(tz)
        val todayY = todayCal.get(Calendar.YEAR)
        val todayM = todayCal.get(Calendar.MONTH) + 1
        val todayD = todayCal.get(Calendar.DAY_OF_MONTH)
        val (curHY, curHM, curHD) = ShiaPrayerTimeCalculator.computeHijriTriple(
            todayY,
            todayM,
            todayD,
            hijriAdjustmentDays
        )

        // Estimate days offset from current Hijri date to 1st of targetHijriMonth
        val approxMonthDiff = (targetHijriYear - curHY) * 12 + (targetHijriMonth - curHM)
        val approxDaysStart = (approxMonthDiff * 29.53).toInt() - curHD - 5

        val scanCal = (todayCal.clone() as Calendar).apply {
            add(Calendar.DAY_OF_MONTH, approxDaysStart)
        }

        val monthNames = arrayOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")
        val cellsByDay = LinkedHashMap<Int, HijriCalendarCell>()

        for (step in 0..45) {
            val y = scanCal.get(Calendar.YEAR)
            val m = scanCal.get(Calendar.MONTH) + 1
            val d = scanCal.get(Calendar.DAY_OF_MONTH)
            val dow = (scanCal.get(Calendar.DAY_OF_WEEK) - 1).coerceIn(0, 6) // 0=Sun..6=Sat
            val (hY, hM, hD) = ShiaPrayerTimeCalculator.computeHijriTriple(y, m, d, hijriAdjustmentDays)

            if (hY == targetHijriYear && hM == targetHijriMonth && !cellsByDay.containsKey(hD)) {
                val mShort = monthNames[(m - 1).coerceIn(0, 11)]
                val eventsForDay = getEventsForHijriDate(targetHijriMonth, hD) +
                    if (hD == 29) {
                        // Also surface 30th day events if the lunar month has 29 days
                        emptyList()
                    } else emptyList()

                cellsByDay[hD] = HijriCalendarCell(
                    hijriYear = hY,
                    hijriMonth = hM,
                    hijriDay = hD,
                    gregorianLabel = "$mShort $d",
                    fullGregorianFormatted = "$mShort $d, $y",
                    dayOfWeekIndex = dow,
                    isToday = (y == todayY && m == todayM && d == todayD),
                    events = eventsForDay
                )
            }
            scanCal.add(Calendar.DAY_OF_MONTH, 1)
        }

        // If 30th day events exist in a 29-day month, attach them to day 29 so no Shahadat/Wiladat is missed
        if (!cellsByDay.containsKey(30) && cellsByDay.containsKey(29)) {
            val day30Events = getEventsForHijriDate(targetHijriMonth, 30)
            if (day30Events.isNotEmpty()) {
                val cell29 = cellsByDay[29]!!
                cellsByDay[29] = cell29.copy(events = (cell29.events + day30Events).distinctBy { it.id })
            }
        }

        return cellsByDay.values.sortedBy { it.hijriDay }
    }
}
