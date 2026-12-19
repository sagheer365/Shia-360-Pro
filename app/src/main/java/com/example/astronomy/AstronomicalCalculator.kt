package com.example.astronomy

import com.example.data.model.CityCoordinate
import com.example.notifications.ShiaPrayerTimeCalculator
import org.shredzone.commons.suncalc.MoonIllumination
import org.shredzone.commons.suncalc.MoonPhase
import org.shredzone.commons.suncalc.MoonPosition
import org.shredzone.commons.suncalc.MoonTimes
import org.shredzone.commons.suncalc.SunPosition
import org.shredzone.commons.suncalc.SunTimes
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.abs

/**
 * Verified Jean Meeus astronomical calculation engine backed by org.shredzone.commons:commons-suncalc.
 * Computes exact Solar & Lunar rise/set, civil twilight, solar noon, sun/moon altitude & azimuth,
 * illumination percentage, moon age, waxing/waning phase, and upcoming Full/New Moon timestamps.
 */
object AstronomicalCalculator {

    const val SOURCE_LOCAL_SUNCALC = "Local Astronomical Calculation (SunCalc / Meeus)"
    private const val CACHE_TTL_MS = 7L * 24L * 60L * 60L * 1000L
    private val SHORT_DATE_FORMATTER: DateTimeFormatter = DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.US)

    private data class StaticDayEphemeris(
        val sunriseMs: Long,
        val sunsetMs: Long,
        val solarNoonMs: Long,
        val civilBeginMs: Long?,
        val civilEndMs: Long?,
        val dayLengthSec: Long,
        val solarNoonAltitudeDeg: Double,
        val sunriseAzimuthDeg: Double,
        val sunsetAzimuthDeg: Double,
        val moonriseMs: Long?,
        val moonsetMs: Long?,
        val gregorianDisplay: String,
        val prevNewMoonZdt: ZonedDateTime,
        val nextNewMoonZdt: ZonedDateTime,
        val nextFullMoonZdt: ZonedDateTime
    )


    private val staticDayCache = ConcurrentHashMap<String, StaticDayEphemeris>(32)
    private val secondResolutionDayCache = ConcurrentHashMap<String, DailyAstronomicalData>(32)

    fun clearCaches() {
        staticDayCache.clear()
        secondResolutionDayCache.clear()
    }

    fun buildLocationKey(city: CityCoordinate): String {
        val lat = String.format(Locale.US, "%.3f", city.latitude)
        val lon = String.format(Locale.US, "%.3f", city.longitude)
        return "${city.id}_${lat}_${lon}_${city.timeZoneId}"
    }

    fun zoneIdOrDefault(timeZoneId: String): ZoneId =
        runCatching { ZoneId.of(timeZoneId) }.getOrElse { ZoneId.systemDefault() }


    fun localDateIso(epochMillis: Long, timeZoneId: String): String {
        val zone = zoneIdOrDefault(timeZoneId)
        return Instant.ofEpochMilli(epochMillis).atZone(zone).toLocalDate().toString()
    }

    /**
     * Format a timestamp in the requested timezone and 12h/24h preference.
     * Never hardcodes AM/PM — derives AM/PM strictly from local hour.
     */
    fun formatClockTime(
        epochMillis: Long,
        timeZoneId: String,
        use24Hour: Boolean
    ): String {
        val zdt = Instant.ofEpochMilli(epochMillis).atZone(zoneIdOrDefault(timeZoneId))
        return formatHourMinute(zdt.hour, zdt.minute, use24Hour)
    }

    fun splitClockTimeParts(
        epochMillis: Long,
        timeZoneId: String,
        use24Hour: Boolean
    ): Pair<String, String> {
        val zdt = Instant.ofEpochMilli(epochMillis).atZone(zoneIdOrDefault(timeZoneId))
        return splitHourMinuteParts(zdt.hour, zdt.minute, use24Hour)
    }

    fun formatHourMinute(hour24: Int, minute: Int, use24Hour: Boolean): String {
        val normalizedHour = ((hour24 % 24) + 24) % 24
        val normalizedMin = ((minute % 60) + 60) % 60
        return if (use24Hour) {
            String.format(Locale.US, "%02d:%02d", normalizedHour, normalizedMin)
        } else {
            val period = if (normalizedHour >= 12) "PM" else "AM"
            val hour12 = when {
                normalizedHour == 0 -> 12
                normalizedHour > 12 -> normalizedHour - 12
                else -> normalizedHour
            }
            String.format(Locale.US, "%d:%02d %s", hour12, normalizedMin, period)
        }
    }

    fun splitHourMinuteParts(hour24: Int, minute: Int, use24Hour: Boolean): Pair<String, String> {
        val normalizedHour = ((hour24 % 24) + 24) % 24
        val normalizedMin = ((minute % 60) + 60) % 60
        return if (use24Hour) {
            String.format(Locale.US, "%02d:%02d", normalizedHour, normalizedMin) to ""
        } else {
            val period = if (normalizedHour >= 12) "PM" else "AM"
            val hour12 = when {
                normalizedHour == 0 -> 12
                normalizedHour > 12 -> normalizedHour - 12
                else -> normalizedHour
            }
            String.format(Locale.US, "%d:%02d", hour12, normalizedMin) to period
        }
    }

    fun formatDateTimeShort(
        epochMillis: Long,
        timeZoneId: String,
        use24Hour: Boolean
    ): String {
        val zdt = Instant.ofEpochMilli(epochMillis).atZone(zoneIdOrDefault(timeZoneId))
        val dateStr = zdt.toLocalDate().format(SHORT_DATE_FORMATTER)
        val timeStr = formatHourMinute(zdt.hour, zdt.minute, use24Hour)
        return "$dateStr • $timeStr"
    }

    fun formatDurationSeconds(seconds: Long): String {
        val safe = seconds.coerceAtLeast(0L)
        val hrs = safe / 3600L
        val mins = (safe % 3600L) / 60L
        return "${hrs}h ${mins}m"
    }

    fun computeDayArcProgress(
        nowMillis: Long,
        sunriseMillis: Long,
        sunsetMillis: Long
    ): Float {
        if (nowMillis <= sunriseMillis) return 0.0f
        if (nowMillis >= sunsetMillis) return 1.0f
        val span = (sunsetMillis - sunriseMillis).coerceAtLeast(1L).toDouble()
        return ((nowMillis - sunriseMillis).toDouble() / span)
            .toFloat()
            .coerceIn(0.0f, 1.0f)
    }

    fun computeNightArcProgress(
        nowMillis: Long,
        sunsetMillis: Long,
        nextSunriseMillis: Long
    ): Float {
        if (nowMillis <= sunsetMillis) return 0.0f
        if (nowMillis >= nextSunriseMillis) return 1.0f
        val span = (nextSunriseMillis - sunsetMillis).coerceAtLeast(1L).toDouble()
        return ((nowMillis - sunsetMillis).toDouble() / span)
            .toFloat()
            .coerceIn(0.0f, 1.0f)
    }

    /**
     * Piecewise solar arc progress mapped cleanly to the semicircle:
     * - Before sunrise: 0.0f (nighttime before dawn)
     * - Sunrise: 0.0f (left endpoint)
     * - Solar Noon: 0.5f (top center)
     * - Sunset: 1.0f (right endpoint)
     * - After sunset: 1.0f (nighttime after dusk)
     */
    fun computeSolarArcProgress(
        nowMillis: Long,
        sunriseMillis: Long,
        solarNoonMillis: Long,
        sunsetMillis: Long
    ): Float {
        if (nowMillis <= sunriseMillis) return 0.0f
        if (nowMillis >= sunsetMillis) return 1.0f
        val validNoon = if (solarNoonMillis in (sunriseMillis + 1) until sunsetMillis) {
            solarNoonMillis
        } else {
            sunriseMillis + (sunsetMillis - sunriseMillis) / 2L
        }
        return if (nowMillis <= validNoon) {
            val span = (validNoon - sunriseMillis).coerceAtLeast(1L).toDouble()
            (((nowMillis - sunriseMillis).toDouble() / span) * 0.5).toFloat().coerceIn(0.0f, 0.5f)
        } else {
            val span = (sunsetMillis - validNoon).coerceAtLeast(1L).toDouble()
            (0.5 + ((nowMillis - validNoon).toDouble() / span) * 0.5).toFloat().coerceIn(0.5f, 1.0f)
        }
    }

    /**
     * Calculates complete astronomical data locally for [date] and [city] at reference moment [referenceMillis].
     */
    fun calculateDay(
        city: CityCoordinate,
        date: LocalDate,
        referenceMillis: Long = System.currentTimeMillis(),
        hijriAdjustmentDays: Int = 0
    ): DailyAstronomicalData {
        val locKey = buildLocationKey(city)
        val zone = zoneIdOrDefault(city.timeZoneId)
        val refZdt = Instant.ofEpochMilli(referenceMillis).atZone(zone)
        val momentZdt = if (refZdt.toLocalDate() == date) {
            refZdt
        } else {
            date.atTime(12, 0).atZone(zone)
        }
        val momentEpochMin = momentZdt.toInstant().epochSecond / 60L
        val fullCacheKey = "$locKey|$date|${city.elevationMeters}|$momentEpochMin|$hijriAdjustmentDays"
        secondResolutionDayCache[fullCacheKey]?.let { return it }

        val staticKey = "$locKey|$date|${city.elevationMeters}"
        val staticDay = staticDayCache[staticKey] ?: run {
            val dayStartZdt = date.atStartOfDay(zone)
            val elev = city.elevationMeters.coerceAtLeast(0.0)
            val sunVisual = SunTimes.compute()
                .on(dayStartZdt)
                .at(city.latitude, city.longitude)
                .elevation(elev)
                .twilight(SunTimes.Twilight.VISUAL)
                .execute()

            val sunCivil = SunTimes.compute()
                .on(dayStartZdt)
                .at(city.latitude, city.longitude)
                .elevation(elev)
                .twilight(SunTimes.Twilight.CIVIL)
                .execute()

            val srMs = sunVisual.rise?.toInstant()?.toEpochMilli()
                ?: date.atTime(6, 0).atZone(zone).toInstant().toEpochMilli()
            val ssMs = sunVisual.set?.toInstant()?.toEpochMilli()
                ?: date.atTime(18, 0).atZone(zone).toInstant().toEpochMilli()
            val snMs = sunVisual.noon?.toInstant()?.toEpochMilli()
                ?: (srMs + (ssMs - srMs) / 2L)

            val cbMs = sunCivil.rise?.toInstant()?.toEpochMilli()
            val ceMs = sunCivil.set?.toInstant()?.toEpochMilli()
            val dlSec = ((ssMs - srMs) / 1000L).coerceAtLeast(0L)

            val noonZdt = Instant.ofEpochMilli(snMs).atZone(zone)
            val sunriseZdt = Instant.ofEpochMilli(srMs).atZone(zone)
            val sunsetZdt = Instant.ofEpochMilli(ssMs).atZone(zone)

            val sunNoonPos = SunPosition.compute().on(noonZdt).at(city.latitude, city.longitude).elevation(elev).execute()
            val sunRisePos = SunPosition.compute().on(sunriseZdt).at(city.latitude, city.longitude).execute()
            val sunSetPos = SunPosition.compute().on(sunsetZdt).at(city.latitude, city.longitude).execute()

            val moonTimes = MoonTimes.compute()
                .on(dayStartZdt)
                .at(city.latitude, city.longitude)
                .elevation(elev)
                .oneDay()
                .execute()

            val mrMs = moonTimes.rise?.toInstant()?.toEpochMilli()?.takeIf {
                Instant.ofEpochMilli(it).atZone(zone).toLocalDate() == date
            }
            val msMs = moonTimes.set?.toInstant()?.toEpochMilli()?.takeIf {
                Instant.ofEpochMilli(it).atZone(zone).toLocalDate() == date
            }

            val basePrevNew = findPreviousNewMoon(dayStartZdt)
            val baseNextNew = MoonPhase.compute().on(dayStartZdt).phase(MoonPhase.Phase.NEW_MOON).execute().time
            val baseNextFull = MoonPhase.compute().on(dayStartZdt).phase(MoonPhase.Phase.FULL_MOON).execute().time

            val computed = StaticDayEphemeris(
                sunriseMs = srMs,
                sunsetMs = ssMs,
                solarNoonMs = snMs,
                civilBeginMs = cbMs,
                civilEndMs = ceMs,
                dayLengthSec = dlSec,
                solarNoonAltitudeDeg = sunNoonPos.altitude,
                sunriseAzimuthDeg = sunRisePos.azimuth,
                sunsetAzimuthDeg = sunSetPos.azimuth,
                moonriseMs = mrMs,
                moonsetMs = msMs,
                gregorianDisplay = date.format(SHORT_DATE_FORMATTER),
                prevNewMoonZdt = basePrevNew,
                nextNewMoonZdt = baseNextNew,
                nextFullMoonZdt = baseNextFull
            )
            if (staticDayCache.size > 64) staticDayCache.clear()
            staticDayCache[staticKey] = computed
            computed
        }

        val sunNowPos = SunPosition.compute()
            .on(momentZdt)
            .at(city.latitude, city.longitude)
            .elevation(city.elevationMeters.coerceAtLeast(0.0))
            .execute()

        // Moon Illumination & Position at reference instant
        val illum = MoonIllumination.compute().on(momentZdt).execute()
        val illuminationPct = (illum.fraction * 100.0).coerceIn(0.0, 100.0)
        val moonPos = MoonPosition.compute()
            .on(momentZdt)
            .at(city.latitude, city.longitude)
            .elevation(city.elevationMeters.coerceAtLeast(0.0))
            .execute()

        // Reuse cached lunar phase bounds when momentZdt is strictly between dayStart's prevNewMoon and nextNewMoon/nextFullMoon
        val canReusePhases = !momentZdt.isBefore(staticDay.prevNewMoonZdt) &&
            momentZdt.isBefore(staticDay.nextNewMoonZdt) &&
            momentZdt.isBefore(staticDay.nextFullMoonZdt)

        val nextFullMoonZdt = if (canReusePhases) {
            staticDay.nextFullMoonZdt
        } else {
            MoonPhase.compute().on(momentZdt).phase(MoonPhase.Phase.FULL_MOON).execute().time
        }
        val nextNewMoonZdt = if (canReusePhases) {
            staticDay.nextNewMoonZdt
        } else {
            MoonPhase.compute().on(momentZdt).phase(MoonPhase.Phase.NEW_MOON).execute().time
        }
        val prevNewMoonZdt = if (canReusePhases) {
            staticDay.prevNewMoonZdt
        } else {
            findPreviousNewMoon(momentZdt)
        }

        val lunarCycleMinutes = Duration.between(prevNewMoonZdt, nextNewMoonZdt).toMinutes().coerceAtLeast(1L)
        val moonAgeMinutes = Duration.between(prevNewMoonZdt, momentZdt).toMinutes().coerceAtLeast(0L)
        val moonAgeDays = (moonAgeMinutes.toDouble() / 1440.0).coerceIn(0.0, 29.9)

        val isWaxing = nextFullMoonZdt.isBefore(nextNewMoonZdt)
        val phaseAngleDeg = ((moonAgeDays / (lunarCycleMinutes.toDouble() / 1440.0)) * 360.0)
            .coerceIn(0.0, 360.0)

        val phaseName = classifyMoonPhase(
            illuminationPercent = illuminationPct,
            moonAgeDays = moonAgeDays,
            cycleDays = lunarCycleMinutes.toDouble() / 1440.0,
            isWaxing = isWaxing
        )

        val closestQuarterMs = listOf(
            prevNewMoonZdt.toInstant().toEpochMilli(),
            nextNewMoonZdt.toInstant().toEpochMilli(),
            nextFullMoonZdt.toInstant().toEpochMilli()
        ).minByOrNull { abs(it - momentZdt.toInstant().toEpochMilli()) }
            ?: nextFullMoonZdt.toInstant().toEpochMilli()

        val (hYear, hMonth, hDay) = ShiaPrayerTimeCalculator.computeHijriTriple(
            year = date.year,
            month = date.monthValue,
            day = date.dayOfMonth,
            adjustmentDays = hijriAdjustmentDays
        )
        val hijriUrdu = "$hDay ${ShiaPrayerTimeCalculator.urduHijriMonthName(hMonth)} $hYear ھ"
        val hijriEn = "$hDay ${ShiaPrayerTimeCalculator.englishHijriMonthName(hMonth)} $hYear AH"
        val nowMs = System.currentTimeMillis()

        val result = DailyAstronomicalData(
            dateIso = date.toString(),
            locationKey = locKey,
            city = city,
            gregorianDateDisplay = staticDay.gregorianDisplay,
            hijriYear = hYear,
            hijriMonth = hMonth,
            hijriDay = hDay,
            hijriDateUrdu = hijriUrdu,
            hijriDateEnglish = hijriEn,
            sunriseEpochMillis = staticDay.sunriseMs,
            sunsetEpochMillis = staticDay.sunsetMs,
            solarNoonEpochMillis = staticDay.solarNoonMs,
            dayLengthSeconds = staticDay.dayLengthSec,
            civilTwilightBeginEpochMillis = staticDay.civilBeginMs,
            civilTwilightEndEpochMillis = staticDay.civilEndMs,
            solarNoonAltitudeDeg = staticDay.solarNoonAltitudeDeg,
            sunriseAzimuthDeg = staticDay.sunriseAzimuthDeg,
            sunsetAzimuthDeg = staticDay.sunsetAzimuthDeg,
            currentSunAltitudeDeg = sunNowPos.altitude,
            currentSunAzimuthDeg = sunNowPos.azimuth,
            moonriseEpochMillis = staticDay.moonriseMs,
            moonsetEpochMillis = staticDay.moonsetMs,
            moonPhaseName = phaseName,
            moonIlluminationPercent = illuminationPct,
            moonAgeDays = moonAgeDays,
            moonPhaseAngleDeg = phaseAngleDeg,
            isWaxing = isWaxing,
            nextFullMoonEpochMillis = nextFullMoonZdt.toInstant().toEpochMilli(),
            nextNewMoonEpochMillis = nextNewMoonZdt.toInstant().toEpochMilli(),
            moonAltitudeDeg = moonPos.altitude,
            moonAzimuthDeg = moonPos.azimuth,
            moonDistanceKm = moonPos.distance,
            moonPhaseDateIso = Instant.ofEpochMilli(closestQuarterMs).atZone(zone).toLocalDate().toString(),
            retrievedAtMillis = nowMs,
            expiresAtMillis = nowMs + CACHE_TTL_MS,
            dataSource = SOURCE_LOCAL_SUNCALC,
            isExternallyRetrieved = false,
            isFromOfflineCache = false
        )
        if (secondResolutionDayCache.size > 32) secondResolutionDayCache.clear()
        secondResolutionDayCache[fullCacheKey] = result
        return result
    }


    fun calculateSevenDays(
        city: CityCoordinate,
        startDate: LocalDate = LocalDate.now(zoneIdOrDefault(city.timeZoneId)),
        referenceMillis: Long = System.currentTimeMillis(),
        hijriAdjustmentDays: Int = 0
    ): List<DailyAstronomicalData> {
        return (0 until 7).map { offset ->
            val targetDate = startDate.plusDays(offset.toLong())
            calculateDay(
                city = city,
                date = targetDate,
                referenceMillis = if (offset == 0) referenceMillis else targetDate.atTime(12, 0).atZone(zoneIdOrDefault(city.timeZoneId)).toInstant().toEpochMilli(),
                hijriAdjustmentDays = hijriAdjustmentDays
            )
        }
    }

    private fun findPreviousNewMoon(reference: ZonedDateTime): ZonedDateTime {
        var candidate = MoonPhase.compute()
            .on(reference.minusDays(32))
            .phase(MoonPhase.Phase.NEW_MOON)
            .execute()
            .time
        var guard = 0
        while (guard < 4) {
            val following = MoonPhase.compute()
                .on(candidate.plusHours(12))
                .phase(MoonPhase.Phase.NEW_MOON)
                .execute()
                .time
            if (following.isAfter(reference)) {
                break
            }
            candidate = following
            guard++
        }
        return candidate
    }

    fun classifyMoonPhase(
        illuminationPercent: Double,
        moonAgeDays: Double,
        cycleDays: Double = 29.53,
        isWaxing: Boolean
    ): String {
        return when {
            illuminationPercent < 2.2 || moonAgeDays < 0.8 || moonAgeDays > cycleDays - 0.8 -> "New Moon"
            illuminationPercent >= 97.5 -> "Full Moon"
            isWaxing && abs(illuminationPercent - 50.0) <= 5.5 -> "First Quarter"
            !isWaxing && abs(illuminationPercent - 50.0) <= 5.5 -> "Last Quarter"
            isWaxing && illuminationPercent < 50.0 -> "Waxing Crescent"
            isWaxing -> "Waxing Gibbous"
            !isWaxing && illuminationPercent > 50.0 -> "Waning Gibbous"
            else -> "Waning Crescent"
        }
    }
}
