package com.example.data.repository

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.HomepageLayoutStyle
import com.example.data.model.JafariCalculationMethod
import com.example.data.model.PageTransitionStyle
import com.example.data.model.PrayerAlarmMode
import com.example.data.model.PrayerKey
import com.example.data.model.PrayerNotificationSettings
import com.example.data.model.QuranTafsirSelection
import com.example.data.model.ThemeMode
import com.example.data.model.UserPreferences
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

private val Context.noorDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "noor_al_huda_prefs",
    corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() }
)

class UserPreferencesRepository(private val context: Context) {

    private object Keys {
        // A. Appearance, Homepage Layout & Rolling Page Animation
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val ACCENT_COLOR = stringPreferencesKey("accent_color_key")
        val INTERFACE_FONT_SCALE = floatPreferencesKey("interface_font_scale")
        val HOMEPAGE_LAYOUT_STYLE = stringPreferencesKey("homepage_layout_style")
        val PAGE_TRANSITION_STYLE = stringPreferencesKey("page_transition_style")
        val PAGE_TRANSITION_DURATION_MS = intPreferencesKey("page_transition_duration_ms")

        // B. Language & Typography
        val APP_LANGUAGE = stringPreferencesKey("app_language")
        val ARABIC_FONT_SELECTION = stringPreferencesKey("arabic_font_selection")
        val URDU_FONT_SELECTION = stringPreferencesKey("urdu_font_selection")
        val ARABIC_FONT_SIZE = floatPreferencesKey("arabic_font_size")
        val URDU_FONT_SIZE = floatPreferencesKey("urdu_font_size")
        val ENGLISH_FONT_SIZE = floatPreferencesKey("english_font_size")

        // C. Quran Preferences
        val SHOW_URDU = booleanPreferencesKey("show_urdu_v2")
        val SHOW_TRANSLITERATION = booleanPreferencesKey("show_english_translit_v2")
        val SHOW_TRANSLATION = booleanPreferencesKey("show_english_translation_v2")
        val SHOW_QURAN_TRANSLATION = booleanPreferencesKey("show_quran_translation")
        val DEFAULT_TRANSLATION_LANGUAGE = stringPreferencesKey("default_translation_language")
        val SELECTED_QURAN_TAFSIR = stringPreferencesKey("selected_quran_tafsir")
        val REMEMBER_LAST_READ_QURAN = booleanPreferencesKey("remember_last_read_quran")
        val LAST_READ_SURAH = intPreferencesKey("last_read_surah_number")
        val LAST_READ_AYAH = intPreferencesKey("last_read_ayah_number")
        val LAST_AUDIO_SURAH = intPreferencesKey("last_audio_surah_number")
        val LAST_AUDIO_POS_MS = longPreferencesKey("last_audio_position_ms")
        val QURAN_BOOKMARKS = stringSetPreferencesKey("quran_bookmarks")
        val SURAH_READ_PROGRESS = stringPreferencesKey("surah_read_progress_json")

        // D. Dua & Ziyarat Preferences
        val DEFAULT_DUA_LANGUAGE = stringPreferencesKey("default_dua_language")
        val LINE_SPACING_MULTIPLIER = floatPreferencesKey("line_spacing_multiplier")
        val TEXT_ALIGNMENT_PREF = stringPreferencesKey("text_alignment_pref")
        val REMEMBER_LAST_READ_DUA = booleanPreferencesKey("remember_last_read_dua")
        val LAST_READ_DUA_ID = stringPreferencesKey("last_read_dua_id")
        val LAST_READ_DUA_TITLE = stringPreferencesKey("last_read_dua_title")

        // Tasbih
        val TASBIH_COUNT = intPreferencesKey("tasbih_count")
        val TASBIH_PHASE = intPreferencesKey("tasbih_phase")

        // E & F. Location, Calendar, Solar Display & Notifications
        val MASTER_ALERTS = booleanPreferencesKey("master_alerts")
        val CITY_ID = stringPreferencesKey("city_id")
        val USE_GPS_LOCATION = booleanPreferencesKey("use_gps_location")
        val GPS_LATITUDE = floatPreferencesKey("gps_latitude")
        val GPS_LONGITUDE = floatPreferencesKey("gps_longitude")
        val GPS_CITY_NAME = stringPreferencesKey("gps_city_name")
        val GPS_COUNTRY_NAME = stringPreferencesKey("gps_country_name")
        val GPS_TIMEZONE_ID = stringPreferencesKey("gps_timezone_id")
        val GPS_ELEVATION_METERS = floatPreferencesKey("gps_elevation_meters")
        val HIJRI_ADJUSTMENT_DAYS = intPreferencesKey("hijri_adjustment_days")
        val USE_24_HOUR_FORMAT = booleanPreferencesKey("use_24_hour_format")

        val JAFARI_METHOD = stringPreferencesKey("jafari_method")
        val ASR_SHADOW_FACTOR = intPreferencesKey("asr_shadow_factor")
        val SOLAR_ARC_ANIMATION = booleanPreferencesKey("solar_arc_animation")
        val SHOW_SUNRISE_SUNSET = booleanPreferencesKey("show_sunrise_sunset")
        val SHOW_LIVE_SUN_POSITION = booleanPreferencesKey("show_live_sun_position")

        val SHOW_MOON_TRACKING = booleanPreferencesKey("show_moon_tracking")
        val SHOW_MOON_RISE_SET = booleanPreferencesKey("show_moon_rise_set")
        val SHOW_MOON_PHASE_DETAILS = booleanPreferencesKey("show_moon_phase_details")
        val AUTO_ASTRONOMICAL_SYNC = booleanPreferencesKey("auto_astronomical_sync")
        val LAST_ASTRONOMICAL_SYNC_MILLIS = longPreferencesKey("last_astronomical_sync_millis")
        val LAST_ASTRONOMICAL_SYNC_SOURCE = stringPreferencesKey("last_astronomical_sync_source")
        val LAST_ASTRONOMICAL_SYNC_LOC_KEY = stringPreferencesKey("last_astronomical_sync_loc_key")

        val REMINDER_MINUTES = intPreferencesKey("reminder_minutes")
        val SOUND_ENABLED = booleanPreferencesKey("sound_enabled")
        val VIBRATE_ENABLED = booleanPreferencesKey("vibrate_enabled")
        val ALARM_MODE = stringPreferencesKey("alarm_mode")
        val CUSTOM_ADHAN_URI = stringPreferencesKey("custom_adhan_uri")
        val CUSTOM_ADHAN_TITLE = stringPreferencesKey("custom_adhan_title")

        val FAJR_ENABLED = booleanPreferencesKey("fajr_enabled")
        val SUNRISE_ENABLED = booleanPreferencesKey("sunrise_enabled")
        val DHUHR_ENABLED = booleanPreferencesKey("dhuhr_enabled")
        val ASR_ENABLED = booleanPreferencesKey("asr_enabled")
        val MAGHRIB_ENABLED = booleanPreferencesKey("maghrib_enabled")
        val ISHA_ENABLED = booleanPreferencesKey("isha_enabled")

        val FAJR_OFFSET = intPreferencesKey("fajr_offset")
        val SUNRISE_OFFSET = intPreferencesKey("sunrise_offset")
        val DHUHR_OFFSET = intPreferencesKey("dhuhr_offset")
        val ASR_OFFSET = intPreferencesKey("asr_offset")
        val MAGHRIB_OFFSET = intPreferencesKey("maghrib_offset")
        val ISHA_OFFSET = intPreferencesKey("isha_offset")

        val DAILY_QURAN_REMINDER = booleanPreferencesKey("daily_quran_reminder")
        val DAILY_DUA_REMINDER = booleanPreferencesKey("daily_dua_reminder")
        val CUSTOM_NOTIFICATION_HOUR = intPreferencesKey("custom_notification_hour")
        val CUSTOM_NOTIFICATION_MINUTE = intPreferencesKey("custom_notification_minute")

        // Islamic Event Notification Preferences
        val ISLAMIC_EVENTS_NOTIFICATION = booleanPreferencesKey("islamic_events_notification")
        val WILADAT_NOTIFICATIONS = booleanPreferencesKey("wiladat_notifications")
        val SHAHADAT_NOTIFICATIONS = booleanPreferencesKey("shahadat_notifications")
        val SHUHADA_KARBALA_NOTIFICATIONS = booleanPreferencesKey("shuhada_karbala_notifications")
        val EVENT_NOTIFY_ON_DAY = booleanPreferencesKey("event_notify_on_day")
        val EVENT_NOTIFY_1_DAY = booleanPreferencesKey("event_notify_1_day")
        val EVENT_NOTIFY_3_DAYS = booleanPreferencesKey("event_notify_3_days")
        val EVENT_NOTIFY_7_DAYS = booleanPreferencesKey("event_notify_7_days")
        val EVENT_NOTIFICATION_LANG = stringPreferencesKey("event_notification_lang")
        val DELIVERED_EVENT_KEYS = stringSetPreferencesKey("delivered_event_keys")
        val MASUMEEN_EVENTS_AUTO_ON_V1 = booleanPreferencesKey("masumeen_events_auto_on_v1")
        val DEFAULT_AZAN_ALARM_V1 = booleanPreferencesKey("default_azan_alarm_v1")
    }

    val userPreferencesFlow: Flow<UserPreferences> = context.noorDataStore.data
        .catch { emit(emptyPreferences()) }
        .map { prefs ->
        val themeStr = prefs[Keys.THEME_MODE] ?: ThemeMode.AUTO.name
        val theme = runCatching { ThemeMode.valueOf(themeStr) }.getOrDefault(ThemeMode.AUTO)

        val layoutStr = prefs[Keys.HOMEPAGE_LAYOUT_STYLE] ?: HomepageLayoutStyle.CLASSIC_ISLAMIC.name
        val homepageLayoutStyle = runCatching { HomepageLayoutStyle.valueOf(layoutStr) }
            .getOrDefault(HomepageLayoutStyle.CLASSIC_ISLAMIC)

        val transitionStr = prefs[Keys.PAGE_TRANSITION_STYLE] ?: PageTransitionStyle.NONE.name
        val transitionStyle = runCatching { PageTransitionStyle.valueOf(transitionStr) }
            .getOrDefault(PageTransitionStyle.NONE)

        val jafariStr = prefs[Keys.JAFARI_METHOD] ?: JafariCalculationMethod.LEVA_QUM.name
        val jafariMethod = runCatching { JafariCalculationMethod.valueOf(jafariStr) }
            .getOrDefault(JafariCalculationMethod.LEVA_QUM)

        val alarmModeStr = prefs[Keys.ALARM_MODE] ?: PrayerAlarmMode.ADHAN_ALARM.name
        val alarmMode = runCatching { PrayerAlarmMode.valueOf(alarmModeStr) }
            .getOrDefault(PrayerAlarmMode.ADHAN_ALARM)

        val urduSize = (prefs[Keys.URDU_FONT_SIZE] ?: 16f).coerceIn(8f, 54f)
        val englishSize = (prefs[Keys.ENGLISH_FONT_SIZE] ?: urduSize).coerceIn(8f, 54f)
        val tafsirStr = prefs[Keys.SELECTED_QURAN_TAFSIR] ?: QuranTafsirSelection.AL_MIZAN.name
        val selectedQuranTafsir = runCatching { QuranTafsirSelection.valueOf(tafsirStr) }
            .getOrDefault(QuranTafsirSelection.AL_MIZAN)

        UserPreferences(
            themeMode = theme,
            accentColorKey = prefs[Keys.ACCENT_COLOR] ?: "auto",
            interfaceFontScale = (prefs[Keys.INTERFACE_FONT_SCALE] ?: 1.0f).coerceIn(0.85f, 1.25f),
            homepageLayoutStyle = homepageLayoutStyle,
            pageTransitionStyle = transitionStyle,
            pageTransitionDurationMs = (prefs[Keys.PAGE_TRANSITION_DURATION_MS] ?: 400).coerceIn(100, 1000),
            appLanguage = prefs[Keys.APP_LANGUAGE] ?: "en",
            arabicFontSelection = prefs[Keys.ARABIC_FONT_SELECTION] ?: "Scheherazade New",
            urduFontSelection = prefs[Keys.URDU_FONT_SELECTION] ?: "Jameel Noori Nastaliq",
            arabicFontSizeSp = (prefs[Keys.ARABIC_FONT_SIZE] ?: 24f).coerceIn(8f, 54f),
            urduFontSizeSp = urduSize,
            englishFontSizeSp = englishSize,
            showUrdu = true,
            showTransliteration = prefs[Keys.SHOW_TRANSLITERATION] ?: false,
            showTranslation = prefs[Keys.SHOW_TRANSLATION] ?: false,
            showQuranTranslation = true,
            defaultTranslationLanguage = prefs[Keys.DEFAULT_TRANSLATION_LANGUAGE] ?: "URDU",
            selectedQuranTafsir = selectedQuranTafsir,
            rememberLastReadQuran = prefs[Keys.REMEMBER_LAST_READ_QURAN] ?: true,
            lastReadSurahNumber = (prefs[Keys.LAST_READ_SURAH] ?: 1).coerceIn(1, 114),
            lastReadAyahNumber = (prefs[Keys.LAST_READ_AYAH] ?: 1).coerceAtLeast(1),
            lastAudioSurahNumber = (prefs[Keys.LAST_AUDIO_SURAH] ?: 78).coerceIn(78, 114),
            lastAudioPositionMs = (prefs[Keys.LAST_AUDIO_POS_MS] ?: 0L).coerceAtLeast(0L),
            quranBookmarks = prefs[Keys.QURAN_BOOKMARKS] ?: emptySet(),
            surahReadProgress = parseSurahReadProgressJson(prefs[Keys.SURAH_READ_PROGRESS]),
            defaultDuaLanguage = prefs[Keys.DEFAULT_DUA_LANGUAGE] ?: "ARABIC",
            lineSpacingMultiplier = (prefs[Keys.LINE_SPACING_MULTIPLIER] ?: 1.95f).coerceIn(1.4f, 2.4f),
            textAlignmentPref = prefs[Keys.TEXT_ALIGNMENT_PREF] ?: "RIGHT",
            rememberLastReadDua = prefs[Keys.REMEMBER_LAST_READ_DUA] ?: true,
            lastReadDuaId = prefs[Keys.LAST_READ_DUA_ID].orEmpty(),
            lastReadDuaTitle = prefs[Keys.LAST_READ_DUA_TITLE].orEmpty(),
            tasbihCount = prefs[Keys.TASBIH_COUNT] ?: 0,
            tasbihPhase = prefs[Keys.TASBIH_PHASE] ?: 0,
            prayerSettings = PrayerNotificationSettings(
                masterEnabled = prefs[Keys.MASTER_ALERTS] ?: true,
                selectedCityId = prefs[Keys.CITY_ID] ?: "rahim_yar_khan",
                useGpsLocation = prefs[Keys.USE_GPS_LOCATION] ?: true,
                gpsLatitude = prefs[Keys.GPS_LATITUDE]?.toDouble(),
                gpsLongitude = prefs[Keys.GPS_LONGITUDE]?.toDouble(),
                gpsCityName = prefs[Keys.GPS_CITY_NAME].orEmpty(),
                gpsCountryName = prefs[Keys.GPS_COUNTRY_NAME].orEmpty(),
                gpsTimeZoneId = prefs[Keys.GPS_TIMEZONE_ID].orEmpty(),
                gpsElevationMeters = (prefs[Keys.GPS_ELEVATION_METERS] ?: 0f).toDouble(),
                hijriDateAdjustmentDays = (prefs[Keys.HIJRI_ADJUSTMENT_DAYS] ?: 0).coerceIn(-2, 2),
                use24HourFormat = prefs[Keys.USE_24_HOUR_FORMAT] ?: false,
                jafariMethod = jafariMethod,
                asrShadowFactor = (prefs[Keys.ASR_SHADOW_FACTOR] ?: 1).coerceIn(1, 2),
                solarArcAnimationEnabled = prefs[Keys.SOLAR_ARC_ANIMATION] ?: true,
                showSunriseSunset = prefs[Keys.SHOW_SUNRISE_SUNSET] ?: true,
                showLiveSunPosition = prefs[Keys.SHOW_LIVE_SUN_POSITION] ?: true,
                showMoonTracking = prefs[Keys.SHOW_MOON_TRACKING] ?: true,
                showMoonRiseSet = prefs[Keys.SHOW_MOON_RISE_SET] ?: true,
                showMoonPhaseDetails = prefs[Keys.SHOW_MOON_PHASE_DETAILS] ?: true,
                autoAstronomicalSyncEnabled = prefs[Keys.AUTO_ASTRONOMICAL_SYNC] ?: true,
                lastAstronomicalSyncMillis = prefs[Keys.LAST_ASTRONOMICAL_SYNC_MILLIS] ?: 0L,
                lastAstronomicalSyncSource = prefs[Keys.LAST_ASTRONOMICAL_SYNC_SOURCE].orEmpty(),
                lastAstronomicalSyncLocationKey = prefs[Keys.LAST_ASTRONOMICAL_SYNC_LOC_KEY].orEmpty(),
                reminderMinutesBefore = prefs[Keys.REMINDER_MINUTES] ?: 0,
                soundEnabled = prefs[Keys.SOUND_ENABLED] ?: true,
                vibrateEnabled = prefs[Keys.VIBRATE_ENABLED] ?: true,
                alarmMode = alarmMode,
                customAdhanUri = prefs[Keys.CUSTOM_ADHAN_URI].orEmpty(),
                customAdhanTitle = prefs[Keys.CUSTOM_ADHAN_TITLE].orEmpty(),
                fajrEnabled = prefs[Keys.FAJR_ENABLED] ?: true,
                sunriseEnabled = prefs[Keys.SUNRISE_ENABLED] ?: false,
                dhuhrEnabled = prefs[Keys.DHUHR_ENABLED] ?: true,
                asrEnabled = prefs[Keys.ASR_ENABLED] ?: false,
                maghribEnabled = prefs[Keys.MAGHRIB_ENABLED] ?: true,
                ishaEnabled = prefs[Keys.ISHA_ENABLED] ?: false,
                fajrOffsetMinutes = prefs[Keys.FAJR_OFFSET] ?: 0,
                sunriseOffsetMinutes = prefs[Keys.SUNRISE_OFFSET] ?: 0,
                dhuhrOffsetMinutes = prefs[Keys.DHUHR_OFFSET] ?: 0,
                asrOffsetMinutes = prefs[Keys.ASR_OFFSET] ?: 0,
                maghribOffsetMinutes = prefs[Keys.MAGHRIB_OFFSET] ?: 0,
                ishaOffsetMinutes = prefs[Keys.ISHA_OFFSET] ?: 0,
                dailyQuranReminderEnabled = prefs[Keys.DAILY_QURAN_REMINDER] ?: false,
                dailyDuaReminderEnabled = prefs[Keys.DAILY_DUA_REMINDER] ?: false,
                customNotificationHour = (prefs[Keys.CUSTOM_NOTIFICATION_HOUR] ?: 20).coerceIn(0, 23),
                customNotificationMinute = (prefs[Keys.CUSTOM_NOTIFICATION_MINUTE] ?: 0).coerceIn(0, 59),
                islamicEventsNotificationEnabled = prefs[Keys.ISLAMIC_EVENTS_NOTIFICATION] ?: true,
                wiladatNotificationsEnabled = prefs[Keys.WILADAT_NOTIFICATIONS] ?: true,
                shahadatNotificationsEnabled = prefs[Keys.SHAHADAT_NOTIFICATIONS] ?: true,
                shuhadaKarbalaNotificationsEnabled = prefs[Keys.SHUHADA_KARBALA_NOTIFICATIONS] ?: true,
                eventNotifyOnDay = prefs[Keys.EVENT_NOTIFY_ON_DAY] ?: true,
                eventNotify1DayBefore = prefs[Keys.EVENT_NOTIFY_1_DAY] ?: true,
                eventNotify3DaysBefore = prefs[Keys.EVENT_NOTIFY_3_DAYS] ?: false,
                eventNotify7DaysBefore = prefs[Keys.EVENT_NOTIFY_7_DAYS] ?: false,
                eventNotificationLanguage = prefs[Keys.EVENT_NOTIFICATION_LANG] ?: "URDU",
                deliveredEventNotificationKeys = prefs[Keys.DELIVERED_EVENT_KEYS] ?: emptySet()
            )
        )
    }

    // A. Appearance & Page Transition Animation
    suspend fun setThemeMode(mode: ThemeMode) {
        context.noorDataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setAccentColorKey(key: String) {
        context.noorDataStore.edit { it[Keys.ACCENT_COLOR] = key }
    }

    suspend fun setInterfaceFontScale(scale: Float) {
        context.noorDataStore.edit { it[Keys.INTERFACE_FONT_SCALE] = scale.coerceIn(0.85f, 1.25f) }
    }

    suspend fun setHomepageLayoutStyle(layout: HomepageLayoutStyle) {
        context.noorDataStore.edit { it[Keys.HOMEPAGE_LAYOUT_STYLE] = layout.name }
    }

    suspend fun setPageTransitionStyle(style: PageTransitionStyle) {
        context.noorDataStore.edit { it[Keys.PAGE_TRANSITION_STYLE] = style.name }
    }

    suspend fun setPageTransitionDurationMs(durationMs: Int) {
        context.noorDataStore.edit { it[Keys.PAGE_TRANSITION_DURATION_MS] = durationMs.coerceIn(100, 1000) }
    }

    // B. Language & Typography
    suspend fun setAppLanguage(lang: String) {
        context.noorDataStore.edit { it[Keys.APP_LANGUAGE] = lang }
    }

    suspend fun setArabicFontSize(sizeSp: Float) {
        context.noorDataStore.edit { it[Keys.ARABIC_FONT_SIZE] = sizeSp.coerceIn(8f, 54f) }
    }

    suspend fun setUrduFontSize(sizeSp: Float) {
        context.noorDataStore.edit { it[Keys.URDU_FONT_SIZE] = sizeSp.coerceIn(8f, 54f) }
    }

    suspend fun setEnglishFontSize(sizeSp: Float) {
        context.noorDataStore.edit { it[Keys.ENGLISH_FONT_SIZE] = sizeSp.coerceIn(8f, 54f) }
    }

    // C. Quran Preferences
    suspend fun setShowUrdu(show: Boolean) {
        context.noorDataStore.edit { it[Keys.SHOW_URDU] = show }
    }

    suspend fun setShowTransliteration(show: Boolean) {
        context.noorDataStore.edit { it[Keys.SHOW_TRANSLITERATION] = show }
    }

    suspend fun setShowTranslation(show: Boolean) {
        context.noorDataStore.edit { it[Keys.SHOW_TRANSLATION] = show }
    }

    suspend fun setShowQuranTranslation(show: Boolean) {
        context.noorDataStore.edit { it[Keys.SHOW_QURAN_TRANSLATION] = show }
    }

    suspend fun setDefaultTranslationLanguage(lang: String) {
        context.noorDataStore.edit {
            it[Keys.DEFAULT_TRANSLATION_LANGUAGE] = lang
            it[Keys.SHOW_QURAN_TRANSLATION] = true
            when (lang) {
                "URDU" -> {
                    it[Keys.SHOW_URDU] = true
                    it[Keys.SHOW_TRANSLATION] = false
                }
                "ENGLISH" -> {
                    it[Keys.SHOW_URDU] = true
                    it[Keys.SHOW_TRANSLATION] = true
                }
                "BOTH" -> {
                    it[Keys.SHOW_URDU] = true
                    it[Keys.SHOW_TRANSLATION] = true
                }
            }
        }
    }

    suspend fun setSelectedQuranTafsir(tafsir: QuranTafsirSelection) {
        context.noorDataStore.edit { it[Keys.SELECTED_QURAN_TAFSIR] = tafsir.name }
    }

    suspend fun setRememberLastReadQuran(remember: Boolean) {
        context.noorDataStore.edit { it[Keys.REMEMBER_LAST_READ_QURAN] = remember }
    }

    suspend fun saveLastReadQuran(surahNumber: Int, ayahNumber: Int) {
        context.noorDataStore.edit {
            if (it[Keys.REMEMBER_LAST_READ_QURAN] != false) {
                it[Keys.LAST_READ_SURAH] = surahNumber.coerceIn(1, 114)
                it[Keys.LAST_READ_AYAH] = ayahNumber.coerceAtLeast(1)
            }
        }
    }

    suspend fun saveLastAudioPlaybackPosition(surahNumber: Int, positionMs: Long) {
        context.noorDataStore.edit {
            it[Keys.LAST_AUDIO_SURAH] = surahNumber.coerceIn(78, 114)
            it[Keys.LAST_AUDIO_POS_MS] = positionMs.coerceAtLeast(0L)
        }
    }

    suspend fun toggleQuranBookmark(surahNumber: Int, ayahNumber: Int) {
        val key = "$surahNumber:$ayahNumber"
        context.noorDataStore.edit { prefs ->
            val current = prefs[Keys.QURAN_BOOKMARKS]?.toMutableSet() ?: mutableSetOf()
            if (current.contains(key)) {
                current.remove(key)
            } else {
                current.add(key)
            }
            prefs[Keys.QURAN_BOOKMARKS] = current
        }
    }

    suspend fun saveSurahReadProgress(surahNumber: Int, progress: Float) {
        if (surahNumber !in 1..114) return
        val clamped = progress.coerceIn(0f, 1f)
        if (clamped <= 0f) return
        context.noorDataStore.edit { prefs ->
            val currentMap = parseSurahReadProgressJson(prefs[Keys.SURAH_READ_PROGRESS]).toMutableMap()
            val prev = currentMap[surahNumber] ?: 0f
            if (clamped > prev + 0.005f || (prev == 0f && clamped > 0f)) {
                currentMap[surahNumber] = if (clamped >= 0.99f) 1f else clamped
                prefs[Keys.SURAH_READ_PROGRESS] = encodeSurahReadProgressJson(currentMap)
            }
        }
    }

    private fun parseSurahReadProgressJson(raw: String?): Map<Int, Float> {
        if (raw.isNullOrBlank()) return emptyMap()
        return runCatching {
            val obj = JSONObject(raw)
            val map = LinkedHashMap<Int, Float>(obj.length())
            val keys = obj.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                val sNum = k.toIntOrNull() ?: continue
                if (sNum !in 1..114) continue
                val v = obj.optDouble(k, 0.0).toFloat()
                if (v > 0f && v.isFinite()) {
                    map[sNum] = v.coerceIn(0f, 1f)
                }
            }
            map
        }.getOrDefault(emptyMap())
    }

    private fun encodeSurahReadProgressJson(map: Map<Int, Float>): String {
        val obj = JSONObject()
        map.forEach { (surahNum, frac) ->
            if (surahNum in 1..114 && frac > 0f && frac.isFinite()) {
                obj.put(surahNum.toString(), frac.coerceIn(0f, 1f).toDouble())
            }
        }
        return obj.toString()
    }

    suspend fun removeQuranBookmark(bookmarkKey: String) {
        context.noorDataStore.edit { prefs ->
            val current = prefs[Keys.QURAN_BOOKMARKS]?.toMutableSet() ?: mutableSetOf()
            current.remove(bookmarkKey)
            prefs[Keys.QURAN_BOOKMARKS] = current
        }
    }

    suspend fun clearAllQuranBookmarks() {
        context.noorDataStore.edit { it[Keys.QURAN_BOOKMARKS] = emptySet() }
    }

    // D. Dua & Ziyarat Preferences
    suspend fun setDefaultDuaLanguage(lang: String) {
        context.noorDataStore.edit { it[Keys.DEFAULT_DUA_LANGUAGE] = lang }
    }

    suspend fun setLineSpacingMultiplier(multiplier: Float) {
        context.noorDataStore.edit { it[Keys.LINE_SPACING_MULTIPLIER] = multiplier.coerceIn(1.4f, 2.4f) }
    }

    suspend fun setTextAlignmentPref(alignment: String) {
        context.noorDataStore.edit { it[Keys.TEXT_ALIGNMENT_PREF] = alignment }
    }

    suspend fun setRememberLastReadDua(remember: Boolean) {
        context.noorDataStore.edit { it[Keys.REMEMBER_LAST_READ_DUA] = remember }
    }

    suspend fun saveLastReadDua(entryId: String, entryTitle: String) {
        context.noorDataStore.edit {
            if (it[Keys.REMEMBER_LAST_READ_DUA] != false) {
                it[Keys.LAST_READ_DUA_ID] = entryId
                it[Keys.LAST_READ_DUA_TITLE] = entryTitle
            }
        }
    }

    // Tasbih
    suspend fun saveTasbihState(count: Int, phase: Int) {
        context.noorDataStore.edit {
            it[Keys.TASBIH_COUNT] = count
            it[Keys.TASBIH_PHASE] = phase
        }
    }

    // E & F. Location, Calendar, Solar Display & Notifications
    suspend fun setMasterAlertsEnabled(enabled: Boolean) {
        context.noorDataStore.edit { it[Keys.MASTER_ALERTS] = enabled }
    }

    suspend fun setSelectedCity(cityId: String) {
        context.noorDataStore.edit {
            it[Keys.CITY_ID] = cityId
            it[Keys.USE_GPS_LOCATION] = false
        }
    }

    suspend fun setUseGpsLocation(enabled: Boolean) {
        context.noorDataStore.edit { it[Keys.USE_GPS_LOCATION] = enabled }
    }

    suspend fun setGpsLocation(
        latitude: Double,
        longitude: Double,
        cityName: String,
        countryName: String,
        timeZoneId: String,
        elevationMeters: Double = 0.0
    ) {
        context.noorDataStore.edit {
            it[Keys.USE_GPS_LOCATION] = true
            it[Keys.GPS_LATITUDE] = latitude.toFloat()
            it[Keys.GPS_LONGITUDE] = longitude.toFloat()
            it[Keys.GPS_CITY_NAME] = cityName
            it[Keys.GPS_COUNTRY_NAME] = countryName
            it[Keys.GPS_TIMEZONE_ID] = timeZoneId
            it[Keys.GPS_ELEVATION_METERS] = elevationMeters.toFloat()
        }
    }

    suspend fun setGpsElevationMeters(elevationMeters: Double) {
        context.noorDataStore.edit {
            it[Keys.GPS_ELEVATION_METERS] = elevationMeters.toFloat()
        }
    }

    suspend fun setHijriDateAdjustmentDays(days: Int) {
        context.noorDataStore.edit { it[Keys.HIJRI_ADJUSTMENT_DAYS] = days.coerceIn(-2, 2) }
    }

    suspend fun setUse24HourFormat(use24Hour: Boolean) {
        context.noorDataStore.edit { it[Keys.USE_24_HOUR_FORMAT] = use24Hour }
    }

    suspend fun setJafariMethod(method: JafariCalculationMethod) {
        context.noorDataStore.edit { it[Keys.JAFARI_METHOD] = method.name }
    }

    suspend fun setAsrShadowFactor(factor: Int) {
        context.noorDataStore.edit { it[Keys.ASR_SHADOW_FACTOR] = factor.coerceIn(1, 2) }
    }

    suspend fun setSolarArcAnimationEnabled(enabled: Boolean) {
        context.noorDataStore.edit { it[Keys.SOLAR_ARC_ANIMATION] = enabled }
    }

    suspend fun setShowSunriseSunset(show: Boolean) {
        context.noorDataStore.edit { it[Keys.SHOW_SUNRISE_SUNSET] = show }
    }

    suspend fun setShowLiveSunPosition(show: Boolean) {
        context.noorDataStore.edit { it[Keys.SHOW_LIVE_SUN_POSITION] = show }
    }

    suspend fun setShowMoonTracking(show: Boolean) {
        context.noorDataStore.edit { it[Keys.SHOW_MOON_TRACKING] = show }
    }

    suspend fun setShowMoonRiseSet(show: Boolean) {
        context.noorDataStore.edit { it[Keys.SHOW_MOON_RISE_SET] = show }
    }

    suspend fun setShowMoonPhaseDetails(show: Boolean) {
        context.noorDataStore.edit { it[Keys.SHOW_MOON_PHASE_DETAILS] = show }
    }

    suspend fun setAutoAstronomicalSyncEnabled(enabled: Boolean) {
        context.noorDataStore.edit { it[Keys.AUTO_ASTRONOMICAL_SYNC] = enabled }
    }

    suspend fun setLastAstronomicalSyncMetadata(
        timestampMillis: Long,
        source: String,
        locationKey: String
    ) {
        context.noorDataStore.edit {
            it[Keys.LAST_ASTRONOMICAL_SYNC_MILLIS] = timestampMillis
            it[Keys.LAST_ASTRONOMICAL_SYNC_SOURCE] = source
            it[Keys.LAST_ASTRONOMICAL_SYNC_LOC_KEY] = locationKey
        }
    }

    suspend fun setReminderMinutesBefore(minutes: Int) {
        context.noorDataStore.edit { it[Keys.REMINDER_MINUTES] = minutes }
    }

    suspend fun setSoundEnabled(enabled: Boolean) {
        context.noorDataStore.edit { it[Keys.SOUND_ENABLED] = enabled }
    }

    suspend fun setVibrateEnabled(enabled: Boolean) {
        context.noorDataStore.edit { it[Keys.VIBRATE_ENABLED] = enabled }
    }

    suspend fun setAlarmMode(mode: PrayerAlarmMode) {
        context.noorDataStore.edit { it[Keys.ALARM_MODE] = mode.name }
    }

    suspend fun setCustomAdhanUri(uri: String, title: String = "") {
        context.noorDataStore.edit {
            it[Keys.CUSTOM_ADHAN_URI] = uri
            it[Keys.CUSTOM_ADHAN_TITLE] = title
        }
    }

    suspend fun setPrayerEnabled(key: PrayerKey, enabled: Boolean) {
        context.noorDataStore.edit { prefs ->
            when (key) {
                PrayerKey.FAJR -> prefs[Keys.FAJR_ENABLED] = enabled
                PrayerKey.SUNRISE -> prefs[Keys.SUNRISE_ENABLED] = enabled
                PrayerKey.DHUHR -> prefs[Keys.DHUHR_ENABLED] = enabled
                PrayerKey.ASR -> prefs[Keys.ASR_ENABLED] = enabled
                PrayerKey.MAGHRIB -> prefs[Keys.MAGHRIB_ENABLED] = enabled
                PrayerKey.ISHA -> prefs[Keys.ISHA_ENABLED] = enabled
            }
        }
    }

    suspend fun setPrayerOffset(key: PrayerKey, offsetMinutes: Int) {
        val clamped = offsetMinutes.coerceIn(-30, 30)
        context.noorDataStore.edit { prefs ->
            when (key) {
                PrayerKey.FAJR -> prefs[Keys.FAJR_OFFSET] = clamped
                PrayerKey.SUNRISE -> prefs[Keys.SUNRISE_OFFSET] = clamped
                PrayerKey.DHUHR -> prefs[Keys.DHUHR_OFFSET] = clamped
                PrayerKey.ASR -> prefs[Keys.ASR_OFFSET] = clamped
                PrayerKey.MAGHRIB -> prefs[Keys.MAGHRIB_OFFSET] = clamped
                PrayerKey.ISHA -> prefs[Keys.ISHA_OFFSET] = clamped
            }
        }
    }

    suspend fun setDailyQuranReminderEnabled(enabled: Boolean) {
        context.noorDataStore.edit { it[Keys.DAILY_QURAN_REMINDER] = enabled }
    }

    suspend fun setDailyDuaReminderEnabled(enabled: Boolean) {
        context.noorDataStore.edit { it[Keys.DAILY_DUA_REMINDER] = enabled }
    }

    suspend fun setCustomNotificationTime(hour: Int, minute: Int) {
        context.noorDataStore.edit {
            it[Keys.CUSTOM_NOTIFICATION_HOUR] = hour.coerceIn(0, 23)
            it[Keys.CUSTOM_NOTIFICATION_MINUTE] = minute.coerceIn(0, 59)
        }
    }

    // Islamic Events Notification Settings
    suspend fun setIslamicEventsNotificationEnabled(enabled: Boolean) {
        context.noorDataStore.edit { it[Keys.ISLAMIC_EVENTS_NOTIFICATION] = enabled }
    }

    suspend fun setWiladatNotificationsEnabled(enabled: Boolean) {
        context.noorDataStore.edit { it[Keys.WILADAT_NOTIFICATIONS] = enabled }
    }

    suspend fun setShahadatNotificationsEnabled(enabled: Boolean) {
        context.noorDataStore.edit { it[Keys.SHAHADAT_NOTIFICATIONS] = enabled }
    }

    suspend fun ensureMasumeenEventsAutoEnabled() {
        context.noorDataStore.edit { prefs ->
            if (prefs[Keys.MASUMEEN_EVENTS_AUTO_ON_V1] != true) {
                prefs[Keys.ISLAMIC_EVENTS_NOTIFICATION] = true
                prefs[Keys.WILADAT_NOTIFICATIONS] = true
                prefs[Keys.SHAHADAT_NOTIFICATIONS] = true
                prefs[Keys.MASUMEEN_EVENTS_AUTO_ON_V1] = true
            }
        }
    }

    suspend fun ensureDefaultAzanAlarmEnabled() {
        context.noorDataStore.edit { prefs ->
            if (prefs[Keys.DEFAULT_AZAN_ALARM_V1] != true) {
                val currentMode = prefs[Keys.ALARM_MODE]
                if (currentMode.isNullOrBlank() || currentMode == PrayerAlarmMode.NOTIFICATION_ONLY.name) {
                    prefs[Keys.ALARM_MODE] = PrayerAlarmMode.ADHAN_ALARM.name
                }
                prefs[Keys.DEFAULT_AZAN_ALARM_V1] = true
            }
        }
    }

    suspend fun setShuhadaKarbalaNotificationsEnabled(enabled: Boolean) {
        context.noorDataStore.edit { it[Keys.SHUHADA_KARBALA_NOTIFICATIONS] = enabled }
    }

    suspend fun setEventNotifyOnDay(enabled: Boolean) {
        context.noorDataStore.edit { it[Keys.EVENT_NOTIFY_ON_DAY] = enabled }
    }

    suspend fun setEventNotify1DayBefore(enabled: Boolean) {
        context.noorDataStore.edit { it[Keys.EVENT_NOTIFY_1_DAY] = enabled }
    }

    suspend fun setEventNotify3DaysBefore(enabled: Boolean) {
        context.noorDataStore.edit { it[Keys.EVENT_NOTIFY_3_DAYS] = enabled }
    }

    suspend fun setEventNotify7DaysBefore(enabled: Boolean) {
        context.noorDataStore.edit { it[Keys.EVENT_NOTIFY_7_DAYS] = enabled }
    }

    suspend fun setEventNotificationLanguage(language: String) {
        context.noorDataStore.edit { it[Keys.EVENT_NOTIFICATION_LANG] = language }
    }

    suspend fun markEventNotificationDelivered(uniqueDeliveryKey: String) {
        context.noorDataStore.edit { prefs ->
            val current = prefs[Keys.DELIVERED_EVENT_KEYS]?.toMutableSet() ?: mutableSetOf()
            current.add(uniqueDeliveryKey)
            val trimmed = if (current.size > 120) {
                current.toList().takeLast(120).toSet()
            } else {
                current
            }
            prefs[Keys.DELIVERED_EVENT_KEYS] = trimmed
        }
    }

    suspend fun resetNotificationSettings() {
        context.noorDataStore.edit { prefs ->
            prefs[Keys.MASTER_ALERTS] = true
            prefs[Keys.REMINDER_MINUTES] = 0
            prefs[Keys.SOUND_ENABLED] = true
            prefs[Keys.VIBRATE_ENABLED] = true
            prefs[Keys.ALARM_MODE] = PrayerAlarmMode.NOTIFICATION_ONLY.name
            prefs[Keys.CUSTOM_ADHAN_URI] = ""
            prefs[Keys.FAJR_ENABLED] = true
            prefs[Keys.SUNRISE_ENABLED] = false
            prefs[Keys.DHUHR_ENABLED] = true
            prefs[Keys.ASR_ENABLED] = false
            prefs[Keys.MAGHRIB_ENABLED] = true
            prefs[Keys.ISHA_ENABLED] = false
            prefs[Keys.FAJR_OFFSET] = 0
            prefs[Keys.SUNRISE_OFFSET] = 0
            prefs[Keys.DHUHR_OFFSET] = 0
            prefs[Keys.ASR_OFFSET] = 0
            prefs[Keys.MAGHRIB_OFFSET] = 0
            prefs[Keys.ISHA_OFFSET] = 0
            prefs[Keys.DAILY_QURAN_REMINDER] = false
            prefs[Keys.DAILY_DUA_REMINDER] = false
            prefs[Keys.ISLAMIC_EVENTS_NOTIFICATION] = true
            prefs[Keys.WILADAT_NOTIFICATIONS] = true
            prefs[Keys.SHAHADAT_NOTIFICATIONS] = true
            prefs[Keys.SHUHADA_KARBALA_NOTIFICATIONS] = true
            prefs[Keys.EVENT_NOTIFY_ON_DAY] = true
            prefs[Keys.EVENT_NOTIFY_1_DAY] = true
            prefs[Keys.EVENT_NOTIFY_3_DAYS] = false
            prefs[Keys.EVENT_NOTIFY_7_DAYS] = false
            prefs[Keys.EVENT_NOTIFICATION_LANG] = "URDU"
            prefs[Keys.DELIVERED_EVENT_KEYS] = emptySet()
        }
    }

    // G. Backup Export & Import
    suspend fun exportBackupJson(): String {
        val current = userPreferencesFlow.first()
        val ps = current.prayerSettings
        val root = JSONObject().apply {
            put("themeMode", current.themeMode.name)
            put("accentColorKey", current.accentColorKey)
            put("interfaceFontScale", current.interfaceFontScale.toDouble())
            put("homepageLayoutStyle", current.homepageLayoutStyle.name)
            put("pageTransitionStyle", current.pageTransitionStyle.name)
            put("pageTransitionDurationMs", current.pageTransitionDurationMs)
            put("appLanguage", current.appLanguage)
            put("arabicFontSizeSp", current.arabicFontSizeSp.toDouble())
            put("urduFontSizeSp", current.urduFontSizeSp.toDouble())
            put("englishFontSizeSp", current.englishFontSizeSp.toDouble())
            put("showUrdu", current.showUrdu)
            put("showTransliteration", current.showTransliteration)
            put("showTranslation", current.showTranslation)
            put("showQuranTranslation", current.showQuranTranslation)
            put("defaultTranslationLanguage", current.defaultTranslationLanguage)
            put("selectedQuranTafsir", current.selectedQuranTafsir.name)
            put("rememberLastReadQuran", current.rememberLastReadQuran)
            put("lastReadSurahNumber", current.lastReadSurahNumber)
            put("lastReadAyahNumber", current.lastReadAyahNumber)
            put("quranBookmarks", JSONArray(current.quranBookmarks.toList()))
            put("surahReadProgress", JSONObject(encodeSurahReadProgressJson(current.surahReadProgress)))
            put("defaultDuaLanguage", current.defaultDuaLanguage)
            put("lineSpacingMultiplier", current.lineSpacingMultiplier.toDouble())
            put("textAlignmentPref", current.textAlignmentPref)
            put("rememberLastReadDua", current.rememberLastReadDua)
            put("lastReadDuaId", current.lastReadDuaId)
            put("lastReadDuaTitle", current.lastReadDuaTitle)
            put("selectedCityId", ps.selectedCityId)
            put("hijriDateAdjustmentDays", ps.hijriDateAdjustmentDays)
            put("use24HourFormat", ps.use24HourFormat)
            put("jafariMethod", ps.jafariMethod.name)
            put("solarArcAnimationEnabled", ps.solarArcAnimationEnabled)
            put("showSunriseSunset", ps.showSunriseSunset)
            put("showLiveSunPosition", ps.showLiveSunPosition)
            put("showMoonTracking", ps.showMoonTracking)
            put("showMoonRiseSet", ps.showMoonRiseSet)
            put("showMoonPhaseDetails", ps.showMoonPhaseDetails)
            put("autoAstronomicalSyncEnabled", ps.autoAstronomicalSyncEnabled)
            put("masterEnabled", ps.masterEnabled)
            put("dailyQuranReminderEnabled", ps.dailyQuranReminderEnabled)
            put("dailyDuaReminderEnabled", ps.dailyDuaReminderEnabled)
            put("islamicEventsNotificationEnabled", ps.islamicEventsNotificationEnabled)
            put("wiladatNotificationsEnabled", ps.wiladatNotificationsEnabled)
            put("shahadatNotificationsEnabled", ps.shahadatNotificationsEnabled)
            put("shuhadaKarbalaNotificationsEnabled", ps.shuhadaKarbalaNotificationsEnabled)
            put("eventNotificationLanguage", ps.eventNotificationLanguage)
            put("customNotificationHour", ps.customNotificationHour)
            put("customNotificationMinute", ps.customNotificationMinute)
        }
        return root.toString(2)
    }

    suspend fun importBackupJson(jsonString: String): Boolean {
        return runCatching {
            val obj = JSONObject(jsonString)
            context.noorDataStore.edit { prefs ->
                if (obj.has("themeMode")) prefs[Keys.THEME_MODE] = obj.getString("themeMode")
                if (obj.has("accentColorKey")) prefs[Keys.ACCENT_COLOR] = obj.getString("accentColorKey")
                if (obj.has("interfaceFontScale")) prefs[Keys.INTERFACE_FONT_SCALE] = obj.getDouble("interfaceFontScale").toFloat().coerceIn(0.85f, 1.25f)
                if (obj.has("homepageLayoutStyle")) prefs[Keys.HOMEPAGE_LAYOUT_STYLE] = obj.getString("homepageLayoutStyle")
                if (obj.has("pageTransitionStyle")) prefs[Keys.PAGE_TRANSITION_STYLE] = obj.getString("pageTransitionStyle")
                if (obj.has("pageTransitionDurationMs")) prefs[Keys.PAGE_TRANSITION_DURATION_MS] = obj.getInt("pageTransitionDurationMs").coerceIn(100, 1000)
                if (obj.has("appLanguage")) prefs[Keys.APP_LANGUAGE] = obj.getString("appLanguage")
                if (obj.has("arabicFontSizeSp")) prefs[Keys.ARABIC_FONT_SIZE] = obj.getDouble("arabicFontSizeSp").toFloat().coerceIn(8f, 54f)
                if (obj.has("urduFontSizeSp")) prefs[Keys.URDU_FONT_SIZE] = obj.getDouble("urduFontSizeSp").toFloat().coerceIn(8f, 54f)
                if (obj.has("englishFontSizeSp")) prefs[Keys.ENGLISH_FONT_SIZE] = obj.getDouble("englishFontSizeSp").toFloat().coerceIn(8f, 54f)
                if (obj.has("showUrdu")) prefs[Keys.SHOW_URDU] = obj.getBoolean("showUrdu")
                if (obj.has("showTransliteration")) prefs[Keys.SHOW_TRANSLITERATION] = obj.getBoolean("showTransliteration")
                if (obj.has("showTranslation")) prefs[Keys.SHOW_TRANSLATION] = obj.getBoolean("showTranslation")
                if (obj.has("showQuranTranslation")) prefs[Keys.SHOW_QURAN_TRANSLATION] = obj.getBoolean("showQuranTranslation")
                if (obj.has("defaultTranslationLanguage")) prefs[Keys.DEFAULT_TRANSLATION_LANGUAGE] = obj.getString("defaultTranslationLanguage")
                if (obj.has("selectedQuranTafsir")) prefs[Keys.SELECTED_QURAN_TAFSIR] = obj.getString("selectedQuranTafsir")
                if (obj.has("rememberLastReadQuran")) prefs[Keys.REMEMBER_LAST_READ_QURAN] = obj.getBoolean("rememberLastReadQuran")
                if (obj.has("lastReadSurahNumber")) prefs[Keys.LAST_READ_SURAH] = obj.getInt("lastReadSurahNumber").coerceIn(1, 114)
                if (obj.has("lastReadAyahNumber")) prefs[Keys.LAST_READ_AYAH] = obj.getInt("lastReadAyahNumber").coerceAtLeast(1)
                if (obj.has("quranBookmarks")) {
                    val arr = obj.getJSONArray("quranBookmarks")
                    val set = mutableSetOf<String>()
                    for (i in 0 until arr.length()) {
                        set.add(arr.getString(i))
                    }
                    prefs[Keys.QURAN_BOOKMARKS] = set
                }
                if (obj.has("surahReadProgress")) {
                    val progRaw = obj.optJSONObject("surahReadProgress")?.toString()
                        ?: obj.optString("surahReadProgress", "")
                    val parsed = parseSurahReadProgressJson(progRaw)
                    if (parsed.isNotEmpty()) {
                        prefs[Keys.SURAH_READ_PROGRESS] = encodeSurahReadProgressJson(parsed)
                    }
                }
                if (obj.has("defaultDuaLanguage")) prefs[Keys.DEFAULT_DUA_LANGUAGE] = obj.getString("defaultDuaLanguage")
                if (obj.has("lineSpacingMultiplier")) prefs[Keys.LINE_SPACING_MULTIPLIER] = obj.getDouble("lineSpacingMultiplier").toFloat().coerceIn(1.4f, 2.4f)
                if (obj.has("textAlignmentPref")) prefs[Keys.TEXT_ALIGNMENT_PREF] = obj.getString("textAlignmentPref")
                if (obj.has("rememberLastReadDua")) prefs[Keys.REMEMBER_LAST_READ_DUA] = obj.getBoolean("rememberLastReadDua")
                if (obj.has("lastReadDuaId")) prefs[Keys.LAST_READ_DUA_ID] = obj.getString("lastReadDuaId")
                if (obj.has("lastReadDuaTitle")) prefs[Keys.LAST_READ_DUA_TITLE] = obj.getString("lastReadDuaTitle")
                if (obj.has("selectedCityId")) prefs[Keys.CITY_ID] = obj.getString("selectedCityId")
                if (obj.has("hijriDateAdjustmentDays")) prefs[Keys.HIJRI_ADJUSTMENT_DAYS] = obj.getInt("hijriDateAdjustmentDays").coerceIn(-2, 2)
                if (obj.has("use24HourFormat")) prefs[Keys.USE_24_HOUR_FORMAT] = obj.getBoolean("use24HourFormat")
                if (obj.has("jafariMethod")) prefs[Keys.JAFARI_METHOD] = obj.getString("jafariMethod")
                if (obj.has("solarArcAnimationEnabled")) prefs[Keys.SOLAR_ARC_ANIMATION] = obj.getBoolean("solarArcAnimationEnabled")
                if (obj.has("showSunriseSunset")) prefs[Keys.SHOW_SUNRISE_SUNSET] = obj.getBoolean("showSunriseSunset")
                if (obj.has("showLiveSunPosition")) prefs[Keys.SHOW_LIVE_SUN_POSITION] = obj.getBoolean("showLiveSunPosition")
                if (obj.has("showMoonTracking")) prefs[Keys.SHOW_MOON_TRACKING] = obj.getBoolean("showMoonTracking")
                if (obj.has("showMoonRiseSet")) prefs[Keys.SHOW_MOON_RISE_SET] = obj.getBoolean("showMoonRiseSet")
                if (obj.has("showMoonPhaseDetails")) prefs[Keys.SHOW_MOON_PHASE_DETAILS] = obj.getBoolean("showMoonPhaseDetails")
                if (obj.has("autoAstronomicalSyncEnabled")) prefs[Keys.AUTO_ASTRONOMICAL_SYNC] = obj.getBoolean("autoAstronomicalSyncEnabled")
                if (obj.has("masterEnabled")) prefs[Keys.MASTER_ALERTS] = obj.getBoolean("masterEnabled")
                if (obj.has("dailyQuranReminderEnabled")) prefs[Keys.DAILY_QURAN_REMINDER] = obj.getBoolean("dailyQuranReminderEnabled")
                if (obj.has("dailyDuaReminderEnabled")) prefs[Keys.DAILY_DUA_REMINDER] = obj.getBoolean("dailyDuaReminderEnabled")
                if (obj.has("islamicEventsNotificationEnabled")) prefs[Keys.ISLAMIC_EVENTS_NOTIFICATION] = obj.getBoolean("islamicEventsNotificationEnabled")
                if (obj.has("wiladatNotificationsEnabled")) prefs[Keys.WILADAT_NOTIFICATIONS] = obj.getBoolean("wiladatNotificationsEnabled")
                if (obj.has("shahadatNotificationsEnabled")) prefs[Keys.SHAHADAT_NOTIFICATIONS] = obj.getBoolean("shahadatNotificationsEnabled")
                if (obj.has("shuhadaKarbalaNotificationsEnabled")) prefs[Keys.SHUHADA_KARBALA_NOTIFICATIONS] = obj.getBoolean("shuhadaKarbalaNotificationsEnabled")
                if (obj.has("eventNotificationLanguage")) prefs[Keys.EVENT_NOTIFICATION_LANG] = obj.getString("eventNotificationLanguage")
                if (obj.has("customNotificationHour")) prefs[Keys.CUSTOM_NOTIFICATION_HOUR] = obj.getInt("customNotificationHour").coerceIn(0, 23)
                if (obj.has("customNotificationMinute")) prefs[Keys.CUSTOM_NOTIFICATION_MINUTE] = obj.getInt("customNotificationMinute").coerceIn(0, 59)
            }
            true
        }.getOrDefault(false)
    }
}
