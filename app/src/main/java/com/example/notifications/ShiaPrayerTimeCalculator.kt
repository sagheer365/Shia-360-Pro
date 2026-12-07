package com.example.notifications

import com.example.astronomy.AstronomicalCalculator
import com.example.astronomy.DailyAstronomicalData
import com.example.data.model.CalculatedPrayerTime
import com.example.data.model.CityCoordinate
import com.example.data.model.PrayerKey
import com.example.data.model.PrayerNotificationSettings
import java.time.Instant
import java.time.ZoneId
import java.util.Calendar
import java.util.TimeZone
import kotlin.math.PI
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.atan
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin
import kotlin.math.tan

/**
 * Offline Astronomical Shia Ithna Ashari (Ja'fari) Prayer Time, Solar Arc,
 * and Sun/Moon Ephemeris Coordinator.
 * Supports Leva Research Institute (Qum), Tehran Geophysics, and Traditional Najaf parameters,
 * integrating Room 7-day cached online data with verified local SunCalc/Meeus fallback.
 */
object ShiaPrayerTimeCalculator {

    val supportedCities = listOf(
        CityCoordinate("rahim_yar_khan", "Rahim Yar Khan", "Pakistan", 28.4212, 70.2989, "Asia/Karachi", 84.0),
        CityCoordinate("karbala", "Karbala", "Iraq", 32.6160, 44.0249, "Asia/Baghdad", 28.0),
        CityCoordinate("najaf", "Najaf al-Ashraf", "Iraq", 31.9985, 44.3125, "Asia/Baghdad", 53.0),
        CityCoordinate("mashhad", "Mashhad", "Iran", 36.2605, 59.6168, "Asia/Tehran", 985.0),
        CityCoordinate("qom", "Qom", "Iran", 34.6416, 50.8746, "Asia/Tehran", 928.0),
        CityCoordinate("karachi", "Karachi", "Pakistan", 24.8607, 67.0011, "Asia/Karachi", 8.0),
        CityCoordinate("lahore", "Lahore", "Pakistan", 31.5204, 74.3587, "Asia/Karachi", 217.0),
        CityCoordinate("islamabad", "Islamabad", "Pakistan", 33.6844, 73.0479, "Asia/Karachi", 540.0),
        CityCoordinate("multan", "Multan", "Pakistan", 30.1575, 71.5249, "Asia/Karachi", 122.0),
        CityCoordinate("bahawalpur", "Bahawalpur", "Pakistan", 29.3544, 71.6911, "Asia/Karachi", 117.0),
        CityCoordinate("faisalabad", "Faisalabad", "Pakistan", 31.4504, 73.1350, "Asia/Karachi", 184.0),
        CityCoordinate("peshawar", "Peshawar", "Pakistan", 34.0151, 71.5249, "Asia/Karachi", 331.0),
        CityCoordinate("quetta", "Quetta", "Pakistan", 30.1798, 66.9750, "Asia/Karachi", 1680.0),
        CityCoordinate("lucknow", "Lucknow", "India", 26.8467, 80.9462, "Asia/Kolkata", 123.0),
        CityCoordinate("mumbai", "Mumbai", "India", 19.0760, 72.8777, "Asia/Kolkata", 14.0),
        CityCoordinate("hyderabad", "Hyderabad", "India", 17.3850, 78.4867, "Asia/Kolkata", 542.0),
        CityCoordinate("dubai", "Dubai", "UAE", 25.2048, 55.2708, "Asia/Dubai", 5.0),
        CityCoordinate("london", "London", "UK", 51.5072, -0.1276, "Europe/London", 11.0),
        CityCoordinate("new_york", "New York", "USA", 40.7128, -74.0060, "America/New_York", 10.0),
        CityCoordinate("dearborn", "Dearborn", "USA", 42.3223, -83.1763, "America/Detroit", 180.0),
        CityCoordinate("toronto", "Toronto", "Canada", 43.6532, -79.3832, "America/Toronto", 76.0),
        CityCoordinate("sydney", "Sydney", "Australia", -33.8688, 151.2093, "Australia/Sydney", 3.0)
    )

    private val URDU_HIJRI_MONTHS = arrayOf(
        "محرم الحرام",
        "صفر المظفر",
        "ربیع الاول",
        "ربیع الثانی",
        "جمادی الاولی",
        "جمادی الثانی",
        "رجب المرجب",
        "شعبان المعظم",
        "رمضان المبارک",
        "شوال المکرم",
        "ذوالقعدہ",
        "ذوالحجہ"
    )

    private val ENGLISH_HIJRI_MONTHS = arrayOf(
        "Muharram",
        "Safar",
        "Rabi al-Awwal",
        "Rabi al-Thani",
        "Jumada al-Awwal",
        "Jumada al-Thani",
        "Rajab",
        "Shaban",
        "Ramadan",
        "Shawwal",
        "Dhul-Qadah",
        "Dhul-Hijjah"
    )

    fun urduHijriMonthName(month1Based: Int): String =
        URDU_HIJRI_MONTHS[(month1Based - 1).coerceIn(0, 11)]

    fun englishHijriMonthName(month1Based: Int): String =
        ENGLISH_HIJRI_MONTHS[(month1Based - 1).coerceIn(0, 11)]

    fun getCity(cityId: String): CityCoordinate =
        supportedCities.firstOrNull { it.id == cityId } ?: supportedCities.first()

    fun resolveActiveCity(settings: PrayerNotificationSettings): CityCoordinate {
        val gpsLat = settings.gpsLatitude
        val gpsLon = settings.gpsLongitude
        if (settings.useGpsLocation && gpsLat != null && gpsLon != null) {
            val tzId = settings.gpsTimeZoneId.ifBlank { TimeZone.getDefault().id }
            val name = settings.gpsCityName.ifBlank { "Current Location" }
            val country = settings.gpsCountryName.ifBlank { "" }
            return CityCoordinate(
                id = "gps",
                name = name,
                country = country,
                latitude = gpsLat,
                longitude = gpsLon,
                timeZoneId = tzId,
                elevationMeters = settings.gpsElevationMeters
            )
        }
        return getCity(settings.selectedCityId)
    }

    data class DailyPrayerSummary(
        val city: CityCoordinate,
        val prayers: List<CalculatedPrayerTime>,
        val allScheduleItems: List<CalculatedPrayerTime> = emptyList(),
        val currentLocalTimeFormatted: String = "",
        val sunriseFormatted: String,
        val sunsetFormatted: String = "",
        val sunriseTimeOnly: String = "",
        val sunriseAmPm: String = "",
        val sunsetTimeOnly: String = "",
        val sunsetAmPm: String = "",
        val arcLeftTimeOnly: String = "",
        val arcLeftAmPm: String = "",
        val arcRightTimeOnly: String = "",
        val arcRightAmPm: String = "",
        val arcLeftFormatted: String = "",
        val arcRightFormatted: String = "",
        val arcLeftRole: String = "Sunrise",
        val arcRightRole: String = "Sunset",
        val arcLeftEpochMillis: Long = 0L,
        val arcRightEpochMillis: Long = 0L,
        val nextSunriseFormatted: String = "",
        val solarNoonFormatted: String = "",
        val dayLengthFormatted: String = "",
        val civilTwilightBeginFormatted: String = "",
        val civilTwilightEndFormatted: String = "",
        val sunArcProgress: Float = 0.0f,
        val isDaytime: Boolean = true,
        val isBeforeSunrise: Boolean = false,
        val isAfterSunset: Boolean = false,
        val isAutoDarkPeriod: Boolean = false,
        val fajrEpochMillis: Long = 0L,
        val maghribEpochMillis: Long = 0L,
        val sunriseEpochMillis: Long = 0L,
        val sunsetEpochMillis: Long = 0L,
        val solarNoonEpochMillis: Long = 0L,
        val gregorianDateFormatted: String = "",
        val hijriDateUrdu: String = "",
        val hijriYear: Int = 1448,
        val hijriMonth: Int = 6,
        val hijriDay: Int = 17,
        val midnightFormatted: String,
        val nextPrayer: CalculatedPrayerTime,
        val countdownLabel: String,
        // Moon tracking & astronomical provenance
        val astronomicalData: DailyAstronomicalData? = null,
        val moonriseFormatted: String = "None today",
        val moonsetFormatted: String = "None today",
        val nextFullMoonFormatted: String = "",
        val nextNewMoonFormatted: String = ""
    ) {
        val hijriDate: String
            get() = "$hijriDay ${englishHijriMonthName(hijriMonth)} $hijriYear AH"
    }

    private data class SummaryCacheKey(
        val selectedCityId: String,
        val useGpsLocation: Boolean,
        val gpsLat: Double?,
        val gpsLon: Double?,
        val gpsCityName: String,
        val gpsCountryName: String,
        val gpsTimeZoneId: String,
        val gpsElevationMeters: Double,
        val hijriDateAdjustmentDays: Int,
        val use24HourFormat: Boolean,
        val jafariMethodName: String,
        val asrShadowFactor: Int,
        val fajrOffset: Int,
        val sunriseOffset: Int,
        val dhuhrOffset: Int,
        val asrOffset: Int,
        val maghribOffset: Int,
        val ishaOffset: Int,
        val timeZoneOverride: String?,
        val epochSecondBucket: Long,
        val cachedTodaySunriseMs: Long?,
        val cachedTodaySunsetMs: Long?,
        val cachedTomorrowSunriseMs: Long?
    )

    @Volatile
    private var lastSummaryKey: SummaryCacheKey? = null

    @Volatile
    private var lastSummaryValue: DailyPrayerSummary? = null

    fun calculateForToday(
        settings: PrayerNotificationSettings,
        nowMillis: Long = System.currentTimeMillis(),
        cachedToday: DailyAstronomicalData? = null,
        timeZoneOverride: String? = null,
        cachedYesterday: DailyAstronomicalData? = null,
        cachedTomorrow: DailyAstronomicalData? = null
    ): DailyPrayerSummary {
        val cacheKey = SummaryCacheKey(
            selectedCityId = settings.selectedCityId,
            useGpsLocation = settings.useGpsLocation,
            gpsLat = settings.gpsLatitude,
            gpsLon = settings.gpsLongitude,
            gpsCityName = settings.gpsCityName,
            gpsCountryName = settings.gpsCountryName,
            gpsTimeZoneId = settings.gpsTimeZoneId,
            gpsElevationMeters = settings.gpsElevationMeters,
            hijriDateAdjustmentDays = settings.hijriDateAdjustmentDays,
            use24HourFormat = settings.use24HourFormat,
            jafariMethodName = settings.jafariMethod.name,
            asrShadowFactor = settings.asrShadowFactor,
            fajrOffset = settings.fajrOffsetMinutes,
            sunriseOffset = settings.sunriseOffsetMinutes,
            dhuhrOffset = settings.dhuhrOffsetMinutes,
            asrOffset = settings.asrOffsetMinutes,
            maghribOffset = settings.maghribOffsetMinutes,
            ishaOffset = settings.ishaOffsetMinutes,
            timeZoneOverride = timeZoneOverride,
            epochSecondBucket = nowMillis / 60_000L,
            cachedTodaySunriseMs = cachedToday?.sunriseEpochMillis,
            cachedTodaySunsetMs = cachedToday?.sunsetEpochMillis,
            cachedTomorrowSunriseMs = cachedTomorrow?.sunriseEpochMillis
        )
        if (cacheKey == lastSummaryKey) {
            lastSummaryValue?.let { return it }
        }

        val baseCity = resolveActiveCity(settings)

        val effectiveTzId = timeZoneOverride?.takeIf { it.isNotBlank() } ?: baseCity.timeZoneId
        val city = if (effectiveTzId == baseCity.timeZoneId) baseCity else baseCity.copy(timeZoneId = effectiveTzId)

        val zone = AstronomicalCalculator.zoneIdOrDefault(city.timeZoneId)
        val zdtNow = Instant.ofEpochMilli(nowMillis).atZone(zone)
        val localDate = zdtNow.toLocalDate()
        val year = localDate.year
        val month = localDate.monthValue
        val day = localDate.dayOfMonth

        val tz = TimeZone.getTimeZone(city.timeZoneId)
        val cal = Calendar.getInstance(tz).apply {
            timeInMillis = nowMillis
        }
        val tzHours = tz.getOffset(nowMillis) / 3_600_000.0

        // Calculate or reuse cached astronomical data matching exact date & location
        val expectedLocKey = AstronomicalCalculator.buildLocationKey(city)
        val matchingCache = cachedToday?.takeIf {
            it.dateIso == localDate.toString() && it.locationKey == expectedLocKey
        }
        val astroData = if (matchingCache != null) {
            // Recompute live instant Sun/Moon sky coordinates so altitude/azimuth stay current,
            // while preserving authoritative synced rise/set/phase/illumination data from Room.
            val instantAstro = AstronomicalCalculator.calculateDay(
                city = city,
                date = localDate,
                referenceMillis = nowMillis,
                hijriAdjustmentDays = settings.hijriDateAdjustmentDays
            )
            matchingCache.copy(
                currentSunAltitudeDeg = instantAstro.currentSunAltitudeDeg,
                currentSunAzimuthDeg = instantAstro.currentSunAzimuthDeg,
                moonAltitudeDeg = instantAstro.moonAltitudeDeg,
                moonAzimuthDeg = instantAstro.moonAzimuthDeg,
                moonDistanceKm = instantAstro.moonDistanceKm,
                hijriYear = instantAstro.hijriYear,
                hijriMonth = instantAstro.hijriMonth,
                hijriDay = instantAstro.hijriDay,
                hijriDateUrdu = instantAstro.hijriDateUrdu,
                hijriDateEnglish = instantAstro.hijriDateEnglish,
                isFromOfflineCache = true
            )
        } else {
            AstronomicalCalculator.calculateDay(
                city = city,
                date = localDate,
                referenceMillis = nowMillis,
                hijriAdjustmentDays = settings.hijriDateAdjustmentDays
            )
        }

        // Ja'fari prayer twilight angles + sunrise/sunset/solar noon aligned with AstronomicalData
        val jd = julianDate(year, month, day) - city.longitude / (15.0 * 24.0)
        val (declination, eqTime) = sunPosition(jd + 0.5)
        val dhuhrDecimal = fixHour(12.0 + tzHours - city.longitude / 15.0 - eqTime)

        val sunriseZdt = Instant.ofEpochMilli(astroData.sunriseEpochMillis).atZone(zone)
        val sunsetZdt = Instant.ofEpochMilli(astroData.sunsetEpochMillis).atZone(zone)
        val sunriseDecimal = sunriseZdt.hour + sunriseZdt.minute / 60.0 + sunriseZdt.second / 3600.0
        val sunsetDecimal = sunsetZdt.hour + sunsetZdt.minute / 60.0 + sunsetZdt.second / 3600.0

        val method = settings.jafariMethod
        val shadowFactor = settings.asrShadowFactor.coerceIn(1, 2).toDouble()

        val fajrDecimal = dhuhrDecimal - hourAngle(city.latitude, declination, method.fajrAngle) / 15.0
        val asrDecimal = dhuhrDecimal + asrHourAngle(city.latitude, declination, shadowFactor) / 15.0
        val maghribDecimal = dhuhrDecimal + hourAngle(city.latitude, declination, method.maghribAngle) / 15.0
        val ishaDecimal = dhuhrDecimal + hourAngle(city.latitude, declination, method.ishaAngle) / 15.0

        // Shia Islamic Midnight: midpoint between Sunset and Fajr
        val nightDuration = fixHour(fajrDecimal - sunsetDecimal)
        val midnightDecimal = fixHour(sunsetDecimal + nightDuration / 2.0)

        val rawFivePrayers = listOf(
            PrayerKey.FAJR to addOffset(fajrDecimal, settings.fajrOffsetMinutes),
            PrayerKey.DHUHR to addOffset(dhuhrDecimal + 2.0 / 60.0, settings.dhuhrOffsetMinutes),
            PrayerKey.ASR to addOffset(asrDecimal, settings.asrOffsetMinutes),
            PrayerKey.MAGHRIB to addOffset(maghribDecimal, settings.maghribOffsetMinutes),
            PrayerKey.ISHA to addOffset(ishaDecimal, settings.ishaOffsetMinutes)
        )

        val rawAllSix = listOf(
            PrayerKey.FAJR to addOffset(fajrDecimal, settings.fajrOffsetMinutes),
            PrayerKey.SUNRISE to addOffset(sunriseDecimal, settings.sunriseOffsetMinutes),
            PrayerKey.DHUHR to addOffset(dhuhrDecimal + 2.0 / 60.0, settings.dhuhrOffsetMinutes),
            PrayerKey.ASR to addOffset(asrDecimal, settings.asrOffsetMinutes),
            PrayerKey.MAGHRIB to addOffset(maghribDecimal, settings.maghribOffsetMinutes),
            PrayerKey.ISHA to addOffset(ishaDecimal, settings.ishaOffsetMinutes)
        )

        val nowMinutes = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
        var nextIdx = rawFivePrayers.indexOfFirst { (_, dec) ->
            val (h, m) = decimalToHourMinute(dec)
            h * 60 + m > nowMinutes
        }
        val tomorrowFajr = nextIdx == -1
        if (tomorrowFajr) nextIdx = 0

        val prayerTimes = rawFivePrayers.mapIndexed { index, (key, dec) ->
            val (h, m) = decimalToHourMinute(dec)
            CalculatedPrayerTime(
                key = key,
                hour = h,
                minute = m,
                formattedTime = AstronomicalCalculator.formatHourMinute(h, m, settings.use24HourFormat),
                isNext = index == nextIdx
            )
        }

        val nextPrayer = prayerTimes[nextIdx]

        val allSixList = rawAllSix.map { (key, dec) ->
            val (h, m) = decimalToHourMinute(dec)
            CalculatedPrayerTime(
                key = key,
                hour = h,
                minute = m,
                formattedTime = AstronomicalCalculator.formatHourMinute(h, m, settings.use24HourFormat),
                isNext = key == nextPrayer.key
            )
        }

        val targetMinutes = nextPrayer.hour * 60 + nextPrayer.minute + if (tomorrowFajr) 24 * 60 else 0
        val diff = (targetMinutes - nowMinutes).coerceAtLeast(0)
        val diffH = diff / 60
        val diffM = diff % 60
        val countdown = if (diffH > 0) "in ${diffH}h ${diffM}m" else "in ${diffM}m"

        // Adjusted Sunrise/Sunset epochs honoring user minute offset while defaulting to authentic ephemeris
        val sunriseOffsetMs = settings.sunriseOffsetMinutes * 60_000L
        val effectiveSunriseMs = astroData.sunriseEpochMillis + sunriseOffsetMs
        val effectiveSunsetMs = astroData.sunsetEpochMillis
        val effectiveNoonMs = astroData.solarNoonEpochMillis

        val tomorrowDate = localDate.plusDays(1)
        val matchingTomorrow = cachedTomorrow?.takeIf {
            it.dateIso == tomorrowDate.toString() && it.locationKey == expectedLocKey
        }
        val tomorrowSunriseMs = (matchingTomorrow?.sunriseEpochMillis
            ?: AstronomicalCalculator.calculateDay(
                city = city,
                date = tomorrowDate,
                referenceMillis = tomorrowDate.atTime(6, 0).atZone(zone).toInstant().toEpochMilli(),
                hijriAdjustmentDays = settings.hijriDateAdjustmentDays
            ).sunriseEpochMillis) + sunriseOffsetMs

        val fajrPrayer = prayerTimes.first { it.key == PrayerKey.FAJR }
        val maghribPrayer = prayerTimes.first { it.key == PrayerKey.MAGHRIB }
        val fajrMinutes = fajrPrayer.hour * 60 + fajrPrayer.minute
        val maghribMinutes = maghribPrayer.hour * 60 + maghribPrayer.minute
        // Subh (Fajr) to Maghrib = White/Light mode; Maghrib through night until Fajr = Dark mode
        val isAutoDarkPeriod = nowMinutes < fajrMinutes || nowMinutes >= maghribMinutes
        val fajrEpochMs = localDate.atTime(fajrPrayer.hour, fajrPrayer.minute).atZone(zone).toInstant().toEpochMilli()
        val maghribEpochMs = localDate.atTime(maghribPrayer.hour, maghribPrayer.minute).atZone(zone).toInstant().toEpochMilli()

        // Exact Day vs Night rule:
        // Day Mode iff current time >= today's Sunrise AND current time < today's Sunset
        // Otherwise Night Mode (Moon Arc: Left = Active Sunset, Right = Next Sunrise)
        val isDaytimeNow = nowMillis >= effectiveSunriseMs && nowMillis < effectiveSunsetMs
        val isBeforeSunrise = nowMillis < effectiveSunriseMs
        val isAfterSunset = nowMillis >= effectiveSunsetMs

        val activeArcStartMs: Long
        val activeArcEndMs: Long
        val activeArcProgress: Float
        val arcLeftRole: String
        val arcRightRole: String

        if (isDaytimeNow) {
            activeArcStartMs = effectiveSunriseMs
            activeArcEndMs = effectiveSunsetMs
            activeArcProgress = AstronomicalCalculator.computeDayArcProgress(
                nowMillis = nowMillis,
                sunriseMillis = effectiveSunriseMs,
                sunsetMillis = effectiveSunsetMs
            )
            arcLeftRole = "Sunrise"
            arcRightRole = "Sunset"
        } else {
            val yesterdayDate = localDate.minusDays(1)
            val matchingYesterday = cachedYesterday?.takeIf {
                it.dateIso == yesterdayDate.toString() && it.locationKey == expectedLocKey
            }
            if (isBeforeSunrise) {
                val yesterdaySunsetMs = matchingYesterday?.sunsetEpochMillis
                    ?: AstronomicalCalculator.calculateDay(
                        city = city,
                        date = yesterdayDate,
                        referenceMillis = yesterdayDate.atTime(18, 0).atZone(zone).toInstant().toEpochMilli(),
                        hijriAdjustmentDays = settings.hijriDateAdjustmentDays
                    ).sunsetEpochMillis
                activeArcStartMs = yesterdaySunsetMs
                activeArcEndMs = effectiveSunriseMs
            } else {
                activeArcStartMs = effectiveSunsetMs
                activeArcEndMs = tomorrowSunriseMs
            }
            activeArcProgress = AstronomicalCalculator.computeNightArcProgress(
                nowMillis = nowMillis,
                sunsetMillis = activeArcStartMs,
                nextSunriseMillis = activeArcEndMs
            )
            arcLeftRole = "Sunset"
            arcRightRole = "Sunrise"
        }

        val (srTimeOnly, srAmPm) = AstronomicalCalculator.splitClockTimeParts(
            epochMillis = effectiveSunriseMs,
            timeZoneId = city.timeZoneId,
            use24Hour = settings.use24HourFormat
        )
        val (ssTimeOnly, ssAmPm) = AstronomicalCalculator.splitClockTimeParts(
            epochMillis = effectiveSunsetMs,
            timeZoneId = city.timeZoneId,
            use24Hour = settings.use24HourFormat
        )
        val (arcLeftOnly, arcLeftPeriod) = AstronomicalCalculator.splitClockTimeParts(
            epochMillis = activeArcStartMs,
            timeZoneId = city.timeZoneId,
            use24Hour = settings.use24HourFormat
        )
        val (arcRightOnly, arcRightPeriod) = AstronomicalCalculator.splitClockTimeParts(
            epochMillis = activeArcEndMs,
            timeZoneId = city.timeZoneId,
            use24Hour = settings.use24HourFormat
        )
        val (mnH, mnM) = decimalToHourMinute(midnightDecimal)

        val civilBeginFormatted = astroData.civilTwilightBeginEpochMillis?.let {
            AstronomicalCalculator.formatClockTime(it, city.timeZoneId, settings.use24HourFormat)
        } ?: "--"
        val civilEndFormatted = astroData.civilTwilightEndEpochMillis?.let {
            AstronomicalCalculator.formatClockTime(it, city.timeZoneId, settings.use24HourFormat)
        } ?: "--"

        val moonriseFormatted = astroData.moonriseEpochMillis?.let {
            AstronomicalCalculator.formatClockTime(it, city.timeZoneId, settings.use24HourFormat)
        } ?: "None today"
        val moonsetFormatted = astroData.moonsetEpochMillis?.let {
            AstronomicalCalculator.formatClockTime(it, city.timeZoneId, settings.use24HourFormat)
        } ?: "None today"

        val nextFullFormatted = AstronomicalCalculator.formatDateTimeShort(
            astroData.nextFullMoonEpochMillis,
            city.timeZoneId,
            settings.use24HourFormat
        )
        val nextNewFormatted = AstronomicalCalculator.formatDateTimeShort(
            astroData.nextNewMoonEpochMillis,
            city.timeZoneId,
            settings.use24HourFormat
        )

        return DailyPrayerSummary(
            city = city,
            prayers = prayerTimes,
            allScheduleItems = allSixList,
            currentLocalTimeFormatted = AstronomicalCalculator.formatClockTime(
                nowMillis,
                city.timeZoneId,
                settings.use24HourFormat
            ),
            sunriseFormatted = AstronomicalCalculator.formatClockTime(
                effectiveSunriseMs,
                city.timeZoneId,
                settings.use24HourFormat
            ),
            sunsetFormatted = AstronomicalCalculator.formatClockTime(
                effectiveSunsetMs,
                city.timeZoneId,
                settings.use24HourFormat
            ),
            sunriseTimeOnly = srTimeOnly,
            sunriseAmPm = srAmPm,
            sunsetTimeOnly = ssTimeOnly,
            sunsetAmPm = ssAmPm,
            arcLeftTimeOnly = arcLeftOnly,
            arcLeftAmPm = arcLeftPeriod,
            arcRightTimeOnly = arcRightOnly,
            arcRightAmPm = arcRightPeriod,
            arcLeftFormatted = AstronomicalCalculator.formatClockTime(
                activeArcStartMs,
                city.timeZoneId,
                settings.use24HourFormat
            ),
            arcRightFormatted = AstronomicalCalculator.formatClockTime(
                activeArcEndMs,
                city.timeZoneId,
                settings.use24HourFormat
            ),
            arcLeftRole = arcLeftRole,
            arcRightRole = arcRightRole,
            arcLeftEpochMillis = activeArcStartMs,
            arcRightEpochMillis = activeArcEndMs,
            nextSunriseFormatted = AstronomicalCalculator.formatClockTime(
                tomorrowSunriseMs,
                city.timeZoneId,
                settings.use24HourFormat
            ),
            solarNoonFormatted = AstronomicalCalculator.formatClockTime(
                effectiveNoonMs,
                city.timeZoneId,
                settings.use24HourFormat
            ),
            dayLengthFormatted = AstronomicalCalculator.formatDurationSeconds(astroData.dayLengthSeconds),
            civilTwilightBeginFormatted = civilBeginFormatted,
            civilTwilightEndFormatted = civilEndFormatted,
            sunArcProgress = activeArcProgress,
            isDaytime = isDaytimeNow,
            isBeforeSunrise = isBeforeSunrise,
            isAfterSunset = isAfterSunset,
            isAutoDarkPeriod = isAutoDarkPeriod,
            fajrEpochMillis = fajrEpochMs,
            maghribEpochMillis = maghribEpochMs,
            sunriseEpochMillis = effectiveSunriseMs,
            sunsetEpochMillis = effectiveSunsetMs,
            solarNoonEpochMillis = effectiveNoonMs,
            gregorianDateFormatted = astroData.gregorianDateDisplay,
            hijriDateUrdu = astroData.hijriDateUrdu,
            hijriYear = astroData.hijriYear,
            hijriMonth = astroData.hijriMonth,
            hijriDay = astroData.hijriDay,
            midnightFormatted = AstronomicalCalculator.formatHourMinute(mnH, mnM, settings.use24HourFormat),
            nextPrayer = nextPrayer,
            countdownLabel = countdown,
            astronomicalData = astroData,
            moonriseFormatted = moonriseFormatted,
            moonsetFormatted = moonsetFormatted,
            nextFullMoonFormatted = nextFullFormatted,
            nextNewMoonFormatted = nextNewFormatted
        ).also { computed ->
            lastSummaryKey = cacheKey
            lastSummaryValue = computed
        }
    }


    data class DailySevenDayNamazSchedule(
        val dateIso: String,
        val gregorianDateDisplay: String,
        val hijriDateUrdu: String,
        val hijriDateEnglish: String,
        val isToday: Boolean,
        val fajrFormatted: String,
        val sunriseFormatted: String,
        val dhuhrFormatted: String,
        val asrFormatted: String,
        val sunsetFormatted: String,
        val maghribFormatted: String,
        val ishaFormatted: String,
        val midnightFormatted: String,
        val dayLengthFormatted: String,
        val dataSource: String,
        val isFromOfflineCache: Boolean
    )

    /**
     * Computes a complete 7-day Shia Ja'fari Namaz & Solar timetable directly from the
     * 7-day offline Room-stored astronomical forecast (with zero internet dependency).
     */
    fun calculateSevenDaySchedule(
        settings: PrayerNotificationSettings,
        sevenDayForecast: List<DailyAstronomicalData>
    ): List<DailySevenDayNamazSchedule> {
        val city = resolveActiveCity(settings)
        val zone = AstronomicalCalculator.zoneIdOrDefault(city.timeZoneId)
        val today = java.time.LocalDate.now(zone)
        val tz = TimeZone.getTimeZone(city.timeZoneId)
        val method = settings.jafariMethod
        val shadowFactor = settings.asrShadowFactor.coerceIn(1, 2).toDouble()
        val byDate = sevenDayForecast.associateBy { it.dateIso }

        return (0 until 7).map { offset ->
            val targetDate = today.plusDays(offset.toLong())
            val dateIso = targetDate.toString()
            val refMs = targetDate.atTime(12, 0).atZone(zone).toInstant().toEpochMilli()
            val astro = byDate[dateIso] ?: AstronomicalCalculator.calculateDay(
                city = city,
                date = targetDate,
                referenceMillis = refMs,
                hijriAdjustmentDays = settings.hijriDateAdjustmentDays
            )
            val tzHours = tz.getOffset(refMs) / 3_600_000.0
            val jd = julianDate(targetDate.year, targetDate.monthValue, targetDate.dayOfMonth) - city.longitude / (15.0 * 24.0)
            val (declination, eqTime) = sunPosition(jd + 0.5)
            val dhuhrDecimal = fixHour(12.0 + tzHours - city.longitude / 15.0 - eqTime)

            val sunriseZdt = Instant.ofEpochMilli(astro.sunriseEpochMillis).atZone(zone)
            val sunsetZdt = Instant.ofEpochMilli(astro.sunsetEpochMillis).atZone(zone)
            val sunriseDecimal = sunriseZdt.hour + sunriseZdt.minute / 60.0 + sunriseZdt.second / 3600.0
            val sunsetDecimal = sunsetZdt.hour + sunsetZdt.minute / 60.0 + sunsetZdt.second / 3600.0

            val fajrDecimal = addOffset(
                dhuhrDecimal - hourAngle(city.latitude, declination, method.fajrAngle) / 15.0,
                settings.fajrOffsetMinutes
            )
            val sunriseAdjDecimal = addOffset(sunriseDecimal, settings.sunriseOffsetMinutes)
            val dhuhrAdjDecimal = addOffset(dhuhrDecimal + 2.0 / 60.0, settings.dhuhrOffsetMinutes)
            val asrAdjDecimal = addOffset(
                dhuhrDecimal + asrHourAngle(city.latitude, declination, shadowFactor) / 15.0,
                settings.asrOffsetMinutes
            )
            val maghribAdjDecimal = addOffset(
                dhuhrDecimal + hourAngle(city.latitude, declination, method.maghribAngle) / 15.0,
                settings.maghribOffsetMinutes
            )
            val ishaAdjDecimal = addOffset(
                dhuhrDecimal + hourAngle(city.latitude, declination, method.ishaAngle) / 15.0,
                settings.ishaOffsetMinutes
            )
            val nightDuration = fixHour(fajrDecimal - sunsetDecimal)
            val midnightDecimal = fixHour(sunsetDecimal + nightDuration / 2.0)

            fun fmtDec(dec: Double): String {
                val (h, m) = decimalToHourMinute(dec)
                return AstronomicalCalculator.formatHourMinute(h, m, settings.use24HourFormat)
            }

            DailySevenDayNamazSchedule(
                dateIso = dateIso,
                gregorianDateDisplay = astro.gregorianDateDisplay,
                hijriDateUrdu = astro.hijriDateUrdu,
                hijriDateEnglish = astro.hijriDateEnglish,
                isToday = offset == 0,
                fajrFormatted = fmtDec(fajrDecimal),
                sunriseFormatted = fmtDec(sunriseAdjDecimal),
                dhuhrFormatted = fmtDec(dhuhrAdjDecimal),
                asrFormatted = fmtDec(asrAdjDecimal),
                sunsetFormatted = AstronomicalCalculator.formatClockTime(
                    astro.sunsetEpochMillis,
                    city.timeZoneId,
                    settings.use24HourFormat
                ),
                maghribFormatted = fmtDec(maghribAdjDecimal),
                ishaFormatted = fmtDec(ishaAdjDecimal),
                midnightFormatted = fmtDec(midnightDecimal),
                dayLengthFormatted = AstronomicalCalculator.formatDurationSeconds(astro.dayLengthSeconds),
                dataSource = astro.dataSource,
                isFromOfflineCache = astro.isFromOfflineCache
            )
        }
    }

    private fun addOffset(decimalHour: Double, offsetMinutes: Int): Double =
        fixHour(decimalHour + offsetMinutes / 60.0)

    private fun decimalToHourMinute(decimal: Double): Pair<Int, Int> {
        val totalMinutes = ((fixHour(decimal) * 60.0) + 0.5).toInt()
        val hour = (totalMinutes / 60) % 24
        val minute = totalMinutes % 60
        return hour to minute
    }

    /**
     * Returns `Triple(hijriYear, hijriMonth1Based, hijriDay)` for the given Gregorian date and adjustment.
     */
    fun computeHijriTriple(
        year: Int,
        month: Int,
        day: Int,
        adjustmentDays: Int = 0
    ): Triple<Int, Int, Int> {
        val jdInt = floor(julianDate(year, month, day) + 0.5).toInt() + adjustmentDays.coerceIn(-2, 2)
        var l = jdInt - 1948440 + 10632
        val n = (l - 1) / 10631
        l = l - 10631 * n + 354
        val j = ((10985 - l) / 5316) * ((50 * l) / 17719) + (l / 5670) * ((43 * l) / 15238)
        l = l - ((30 - j) / 15) * ((17719 * j) / 50) - (j / 16) * ((15238 * j) / 43) + 29
        val hMonth = ((24 * l) / 709).coerceIn(1, 12)
        val hDay = (l - (709 * hMonth) / 24).coerceIn(1, 30)
        val hYear = 30 * n + j - 30
        return Triple(hYear, hMonth, hDay)
    }

    private fun julianDate(year: Int, month: Int, day: Int): Double {
        var y = year
        var m = month
        if (m <= 2) {
            y -= 1
            m += 12
        }
        val a = floor(y / 100.0)
        val b = 2 - a + floor(a / 4.0)
        return floor(365.25 * (y + 4716)) + floor(30.6001 * (m + 1)) + day + b - 1524.5
    }

    private fun sunPosition(jd: Double): Pair<Double, Double> {
        val d = jd - 2451545.0
        val g = fixAngle(357.529 + 0.98560028 * d)
        val q = fixAngle(280.459 + 0.98564736 * d)
        val l = fixAngle(q + 1.915 * sinDeg(g) + 0.020 * sinDeg(2 * g))
        val e = 23.439 - 0.00000036 * d
        val ra = radToDeg(atan2(cosDeg(e) * sinDeg(l), cosDeg(l))) / 15.0
        val eqTime = q / 15.0 - fixHour(ra)
        val decl = radToDeg(asin(sinDeg(e) * sinDeg(l)))
        return decl to eqTime
    }

    private fun hourAngle(lat: Double, decl: Double, angle: Double): Double {
        val cosVal = (-sinDeg(angle) - sinDeg(lat) * sinDeg(decl)) / (cosDeg(lat) * cosDeg(decl))
        val clamped = cosVal.coerceIn(-0.999, 0.999)
        return radToDeg(acos(clamped))
    }

    private fun asrHourAngle(lat: Double, decl: Double, shadowFactor: Double): Double {
        val angle = -radToDeg(atan(1.0 / (shadowFactor + tan(degToRad(kotlin.math.abs(lat - decl))))))
        return hourAngle(lat, decl, angle)
    }

    private fun fixAngle(a: Double): Double {
        val res = a - 360.0 * floor(a / 360.0)
        return if (res < 0) res + 360.0 else res
    }

    private fun fixHour(a: Double): Double {
        val res = a - 24.0 * floor(a / 24.0)
        return if (res < 0) res + 24.0 else res
    }

    private fun degToRad(d: Double): Double = d * PI / 180.0
    private fun radToDeg(r: Double): Double = r * 180.0 / PI
    private fun sinDeg(d: Double): Double = sin(degToRad(d))
    private fun cosDeg(d: Double): Double = cos(degToRad(d))
}
