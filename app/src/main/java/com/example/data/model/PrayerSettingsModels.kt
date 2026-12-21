package com.example.data.model

enum class ThemeMode(val label: String) {
    AUTO("Auto (Subh–Maghrib)"),
    DARK("Dark Mode"),
    LIGHT("Light Mode"),
    SYSTEM("Follow System")
}

enum class PrayerKey(
    val displayName: String,
    val arabicName: String,
    val notificationId: Int
) {
    FAJR("Fajr", "فجر", 101),
    SUNRISE("Sunrise", "طلوع آفتاب", 106),
    DHUHR("Dhuhr", "ظهر", 102),
    ASR("Asr", "عصر", 103),
    MAGHRIB("Maghrib (Ja'fari)", "مغرب", 104),
    ISHA("Isha", "عشاء", 105)
}

enum class JafariCalculationMethod(
    val id: String,
    val displayName: String,
    val fajrAngle: Double,
    val maghribAngle: Double,
    val ishaAngle: Double,
    val description: String
) {
    LEVA_QUM(
        id = "LEVA_QUM",
        displayName = "Leva Research Institute, Qum (16° / 4° / 14°)",
        fajrAngle = 16.0,
        maghribAngle = 4.0,
        ishaAngle = 14.0,
        description = "Standard Shia Ithna Ashari (Ja'fari) parameters used in Qum"
    ),
    TEHRAN_GEOPHYSICS(
        id = "TEHRAN_GEOPHYSICS",
        displayName = "Institute of Geophysics, Tehran (17.7° / 4.5° / 14°)",
        fajrAngle = 17.7,
        maghribAngle = 4.5,
        ishaAngle = 14.0,
        description = "Tehran University astronomical convention"
    ),
    NAJAF_TRADITIONAL(
        id = "NAJAF_TRADITIONAL",
        displayName = "Najaf al-Ashraf Traditional (18° / 4° / 15°)",
        fajrAngle = 18.0,
        maghribAngle = 4.0,
        ishaAngle = 15.0,
        description = "Classical horizon parameters used in Iraq & Indo-Pak"
    );

    val title: String get() = displayName
    val fajrAngleDeg: Double get() = fajrAngle
    val maghribAngleDeg: Double get() = maghribAngle
    val ishaAngleDeg: Double get() = ishaAngle
}

enum class PrayerAlarmMode(val label: String) {
    ADHAN_ALARM("Full Adhan Alarm"),
    NOTIFICATION_ONLY("Notification Only"),
    SILENT("Silent Notification"),
    CUSTOM_SOUND("Custom Alarm Sound")
}

data class CityCoordinate(
    val id: String,
    val name: String,
    val country: String,
    val latitude: Double,
    val longitude: Double,
    val timeZoneId: String,
    val elevationMeters: Double = 0.0
)

data class CalculatedPrayerTime(
    val key: PrayerKey,
    val hour: Int,
    val minute: Int,
    val formattedTime: String,
    val isNext: Boolean = false
)

data class PrayerNotificationSettings(
    val masterEnabled: Boolean = true,
    val selectedCityId: String = "rahim_yar_khan",
    val useGpsLocation: Boolean = true,
    val gpsLatitude: Double? = null,
    val gpsLongitude: Double? = null,
    val gpsCityName: String = "",
    val gpsCountryName: String = "",
    val gpsTimeZoneId: String = "",
    val gpsElevationMeters: Double = 0.0,
    val hijriDateAdjustmentDays: Int = 0, // -2 to +2 days
    val use24HourFormat: Boolean = false,

    // Shia Ja'fari Calculation & Solar Display
    val jafariMethod: JafariCalculationMethod = JafariCalculationMethod.LEVA_QUM,
    val asrShadowFactor: Int = 1, // 1 = Standard Ja'fari / 2 = Precautionary
    val solarArcAnimationEnabled: Boolean = true,
    val showSunriseSunset: Boolean = true,
    val showLiveSunPosition: Boolean = true,

    // Moon Display & 7-Day Offline Astronomical Sync
    val showMoonTracking: Boolean = true,
    val showMoonRiseSet: Boolean = true,
    val showMoonPhaseDetails: Boolean = true,
    val autoAstronomicalSyncEnabled: Boolean = true,
    val lastAstronomicalSyncMillis: Long = 0L,
    val lastAstronomicalSyncSource: String = "",
    val lastAstronomicalSyncLocationKey: String = "",

    // Alarm & Audio Preferences
    val reminderMinutesBefore: Int = 0, // 0, 5, 10, 15, 30
    val soundEnabled: Boolean = true,
    val vibrateEnabled: Boolean = true,
    val alarmMode: PrayerAlarmMode = PrayerAlarmMode.NOTIFICATION_ONLY,
    val customAdhanUri: String = "",
    val customAdhanTitle: String = "",

    // Individual Prayer Alarms
    val fajrEnabled: Boolean = true,
    val sunriseEnabled: Boolean = false,
    val dhuhrEnabled: Boolean = true,
    val asrEnabled: Boolean = false,
    val maghribEnabled: Boolean = true,
    val ishaEnabled: Boolean = false,

    // Minute Offsets
    val fajrOffsetMinutes: Int = 0,
    val sunriseOffsetMinutes: Int = 0,
    val dhuhrOffsetMinutes: Int = 0,
    val asrOffsetMinutes: Int = 0,
    val maghribOffsetMinutes: Int = 0,
    val ishaOffsetMinutes: Int = 0,

    // Daily Quran / Dua Reminders
    val dailyQuranReminderEnabled: Boolean = false,
    val dailyDuaReminderEnabled: Boolean = false,
    val customNotificationHour: Int = 20,
    val customNotificationMinute: Int = 0,

    // Shia Islamic Events Notification System
    val islamicEventsNotificationEnabled: Boolean = true,
    val wiladatNotificationsEnabled: Boolean = true,
    val shahadatNotificationsEnabled: Boolean = true,
    val shuhadaKarbalaNotificationsEnabled: Boolean = true,
    val eventNotifyOnDay: Boolean = true,
    val eventNotify1DayBefore: Boolean = true,
    val eventNotify3DaysBefore: Boolean = false,
    val eventNotify7DaysBefore: Boolean = false,
    val eventNotificationLanguage: String = "URDU", // "URDU", "ARABIC", "ENGLISH"
    val deliveredEventNotificationKeys: Set<String> = emptySet()
) {
    fun isPrayerEnabled(key: PrayerKey): Boolean = when (key) {
        PrayerKey.FAJR -> fajrEnabled
        PrayerKey.SUNRISE -> sunriseEnabled
        PrayerKey.DHUHR -> dhuhrEnabled
        PrayerKey.ASR -> asrEnabled
        PrayerKey.MAGHRIB -> maghribEnabled
        PrayerKey.ISHA -> ishaEnabled
    }

    fun offsetFor(key: PrayerKey): Int = when (key) {
        PrayerKey.FAJR -> fajrOffsetMinutes
        PrayerKey.SUNRISE -> sunriseOffsetMinutes
        PrayerKey.DHUHR -> dhuhrOffsetMinutes
        PrayerKey.ASR -> asrOffsetMinutes
        PrayerKey.MAGHRIB -> maghribOffsetMinutes
        PrayerKey.ISHA -> ishaOffsetMinutes
    }
}

enum class HomepageLayoutStyle(
    val displayName: String,
    val urduName: String,
    val description: String
) {
    SLIDING_PAPER(
        displayName = "Sliding Paper Layout",
        urduName = "سلائیڈنگ پیپر لے آؤٹ",
        description = "Vintage stacked parchment sheets with optional rolling page animation"
    ),
    CLASSIC_ISLAMIC(
        displayName = "Classic Islamic Layout",
        urduName = "کلاسک اسلامی لے آؤٹ",
        description = "Clean 3-column grid of 9 Islamic sections below the solar arc"
    );

    val titleEn: String get() = displayName
    val titleUr: String get() = urduName
}

enum class PageTransitionStyle(
    val displayName: String,
    val urduName: String,
    val description: String
) {
    NONE("Default / None", "کوئی نہیں / سادہ", "Instant switch with no rolling animation"),
    ROLLING_ROTATE("Rolling Page Animation", "ورق گردانی (Rolling Page)", "Realistic physical parchment page-turning animation");

    val titleEn: String get() = displayName
    val titleUr: String get() = urduName
}

enum class QuranTafsirSelection(
    val id: String,
    val urduTitle: String,
    val urduAuthor: String,
    val englishTitle: String,
    val englishAuthor: String
) {
    AL_MIZAN(
        id = "AL_MIZAN",
        urduTitle = "تفسیر المیزان",
        urduAuthor = "مصنف: علامہ سید محمد حسین",
        englishTitle = "Tafsir al-Mizan",
        englishAuthor = "Allama Sayyid Muhammad Husayn Tabataba'i"
    ),
    NOOR_AL_THAQALAYN(
        id = "NOOR_AL_THAQALAYN",
        urduTitle = "نور الثقلین",
        urduAuthor = "مؤلف: عبد علی بن جمعہ عروسی حویزی",
        englishTitle = "Tafsir Noor al-Thaqalayn",
        englishAuthor = "Abd Ali ibn Jum'ah al-Arusi al-Huwayzi"
    ),
    AL_KAWTHAR(
        id = "AL_KAWTHAR",
        urduTitle = "تفسیر الکوثر",
        urduAuthor = "مفسر: علامہ محسن علی نجفی",
        englishTitle = "Tafsir al-Kawthar",
        englishAuthor = "Allama Mohsin Ali Najafi"
    )
}

data class UserPreferences(
    // A. Appearance, Homepage Layout & Rolling Page Animation
    val themeMode: ThemeMode = ThemeMode.AUTO,
    val accentColorKey: String = "auto", // "auto", "crimson", "emerald", "cobalt", "teal", "violet", "gold", "orange", "maroon", "sky_light", "mint_light", "lavender_light", "rose_light"
    val interfaceFontScale: Float = 1.0f, // 0.85f .. 1.25f
    val homepageLayoutStyle: HomepageLayoutStyle = HomepageLayoutStyle.CLASSIC_ISLAMIC,
    val pageTransitionStyle: PageTransitionStyle = PageTransitionStyle.NONE,
    val pageTransitionDurationMs: Int = 400, // 100 .. 1000 ms (Slow=700, Normal=400, Fast=200)

    // B. Language & Typography
    val appLanguage: String = "en", // "en" or "ur"
    val arabicFontSelection: String = "Scheherazade New",
    val urduFontSelection: String = "Jameel Noori Nastaliq",
    val arabicFontSizeSp: Float = 24f,
    val urduFontSizeSp: Float = 16f,
    val englishFontSizeSp: Float = 16f,

    // C. Quran Preferences
    val showUrdu: Boolean = true,
    val showTransliteration: Boolean = false,
    val showTranslation: Boolean = false,
    val showQuranTranslation: Boolean = true,
    val defaultTranslationLanguage: String = "URDU", // "URDU", "ENGLISH", "BOTH"
    val selectedQuranTafsir: QuranTafsirSelection = QuranTafsirSelection.AL_MIZAN,
    val rememberLastReadQuran: Boolean = true,
    val lastReadSurahNumber: Int = 1,
    val lastReadAyahNumber: Int = 1,
    val lastAudioSurahNumber: Int = 78,
    val lastAudioPositionMs: Long = 0L,
    val quranBookmarks: Set<String> = emptySet(), // e.g., "1:1", "2:255"
    val surahReadProgress: Map<Int, Float> = emptyMap(), // surahNumber (1..114) -> furthest read fraction (0f..1f)

    // D. Dua & Ziyarat Preferences
    val defaultDuaLanguage: String = "ARABIC", // "ARABIC", "URDU", "ENGLISH"
    val lineSpacingMultiplier: Float = 1.95f, // 1.4f .. 2.4f
    val textAlignmentPref: String = "RIGHT", // "RIGHT", "CENTER"
    val rememberLastReadDua: Boolean = true,
    val lastReadDuaId: String = "",
    val lastReadDuaTitle: String = "",

    // Tasbih & Prayer Settings
    val tasbihCount: Int = 0,
    val tasbihPhase: Int = 0, // 0: Allahu Akbar (34), 1: Alhamdulillah (33), 2: Subhanallah (33)
    val prayerSettings: PrayerNotificationSettings = PrayerNotificationSettings()
)

