package com.example.astronomy

import com.example.data.model.CityCoordinate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneOffset
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.concurrent.TimeUnit

data class RemoteForecastResult(
    val days: List<DailyAstronomicalData>,
    val sourceName: String,
    val resolvedElevationMeters: Double? = null
)

/**
 * Fetches and validates authentic 7-day astronomical data from U.S. Naval Observatory (USNO)
 * with Open-Meteo Solar + SunCalc Lunar fallback when USNO is temporarily unavailable.
 */
class AstronomicalRemoteDataSource(
    private val httpClient: OkHttpClient = defaultHttpClient()
) {

    suspend fun fetchSevenDayForecast(
        city: CityCoordinate,
        startDate: LocalDate,
        hijriAdjustmentDays: Int = 0
    ): RemoteForecastResult? = withContext(Dispatchers.IO) {
        // 1. Primary: U.S. Naval Observatory (USNO) Official Astronomical API (Sun + Moon)
        val usnoResult = runCatching {
            fetchFromUsno(city, startDate, hijriAdjustmentDays)
        }.getOrNull()
        if (usnoResult != null && validateSevenDayResult(usnoResult.days, startDate)) {
            return@withContext usnoResult
        }

        // 2. Secondary: Open-Meteo 7-day Solar API + local Jean Meeus (SunCalc) Lunar ephemeris
        val openMeteoResult = runCatching {
            fetchFromOpenMeteoWithMoon(city, startDate, hijriAdjustmentDays)
        }.getOrNull()
        if (openMeteoResult != null && validateSevenDayResult(openMeteoResult.days, startDate)) {
            return@withContext openMeteoResult
        }

        null
    }

    private suspend fun fetchFromUsno(
        city: CityCoordinate,
        startDate: LocalDate,
        hijriAdjustmentDays: Int
    ): RemoteForecastResult? = coroutineScope {
        val zone = AstronomicalCalculator.zoneIdOrDefault(city.timeZoneId)
        val latStr = String.format(Locale.US, "%.4f", city.latitude)
        val lonStr = String.format(Locale.US, "%.4f", city.longitude)

        // Fetch upcoming Moon Phases once (Full Moon & New Moon UTC instants)
        val phaseDeferred = async {
            val phaseUrl = "https://aa.usno.navy.mil/api/moon/phases/date?date=${startDate}&nump=8"
            fetchJson(phaseUrl)
        }

        val dayDeferreds = (0 until 7).map { offset ->
            val date = startDate.plusDays(offset.toLong())
            async {
                val zdtStart = date.atStartOfDay(zone)
                val tzHours = zone.rules.getOffset(zdtStart.toInstant()).totalSeconds / 3600.0
                val tzParam = formatTzParam(tzHours)
                val url = "https://aa.usno.navy.mil/api/rstt/oneday?date=${date}&coords=${latStr},${lonStr}&tz=${tzParam}"
                date to fetchJson(url)
            }
        }

        val phasesJson = phaseDeferred.await()
        val dayResponses = dayDeferreds.awaitAll()
        if (dayResponses.any { it.second == null }) {
            return@coroutineScope null
        }

        val parsedUpcomingPhases = parseUsnoPhaseList(phasesJson)
        val nowMs = System.currentTimeMillis()
        val expiresMs = nowMs + SEVEN_DAYS_MILLIS

        val builtDays = dayResponses.mapIndexed { idx, (date, rootJson) ->
            val json = rootJson ?: return@mapIndexed null
            val data = json.optJSONObject("properties")?.optJSONObject("data")
                ?: return@mapIndexed null

            // Compute full local astronomical baseline for Sun/Moon altitudes, azimuths, distance, & fallback fields
            val localBaseline = AstronomicalCalculator.calculateDay(
                city = city,
                date = date,
                referenceMillis = if (idx == 0) nowMs else date.atTime(12, 0).atZone(zone).toInstant().toEpochMilli(),
                hijriAdjustmentDays = hijriAdjustmentDays
            )

            val sundata = data.optJSONArray("sundata") ?: return@mapIndexed null
            var sunriseMs: Long? = null
            var sunsetMs: Long? = null
            var solarNoonMs: Long? = null
            var civilBeginMs: Long? = null
            var civilEndMs: Long? = null

            for (i in 0 until sundata.length()) {
                val item = sundata.optJSONObject(i) ?: continue
                val phen = item.optString("phen")
                val timeStr = item.optString("time")
                val epoch = parseLocalHmOnDate(date, timeStr, zone) ?: continue
                when (phen) {
                    "Rise" -> sunriseMs = epoch
                    "Set" -> sunsetMs = epoch
                    "Upper Transit" -> solarNoonMs = epoch
                    "Begin Civil Twilight" -> civilBeginMs = epoch
                    "End Civil Twilight" -> civilEndMs = epoch
                }
            }

            if (sunriseMs == null || sunsetMs == null || solarNoonMs == null) {
                return@mapIndexed null
            }

            val moondata = data.optJSONArray("moondata")
            var moonriseMs: Long? = null
            var moonsetMs: Long? = null
            if (moondata != null) {
                for (i in 0 until moondata.length()) {
                    val item = moondata.optJSONObject(i) ?: continue
                    val phen = item.optString("phen")
                    val timeStr = item.optString("time")
                    val epoch = parseLocalHmOnDate(date, timeStr, zone) ?: continue
                    when (phen) {
                        "Rise" -> moonriseMs = epoch
                        "Set" -> moonsetMs = epoch
                    }
                }
            }

            val fracRaw = data.optString("fracillum", "")
                .replace("%", "")
                .trim()
                .toDoubleOrNull()
                ?.coerceIn(0.0, 100.0)
                ?: localBaseline.moonIlluminationPercent

            val rawPhaseName = data.optString("curphase", "").ifBlank { localBaseline.moonPhaseName }

            val dayNoonMs = date.atTime(12, 0).atZone(zone).toInstant().toEpochMilli()
            val nextFullMs = parsedUpcomingPhases
                .firstOrNull { it.first == "Full Moon" && it.second > dayNoonMs }
                ?.second ?: localBaseline.nextFullMoonEpochMillis
            val nextNewMs = parsedUpcomingPhases
                .firstOrNull { it.first == "New Moon" && it.second > dayNoonMs }
                ?.second ?: localBaseline.nextNewMoonEpochMillis

            val closest = data.optJSONObject("closestphase")
            val moonPhaseDateIso = if (closest != null) {
                val cy = closest.optInt("year", date.year)
                val cm = closest.optInt("month", date.monthValue)
                val cd = closest.optInt("day", date.dayOfMonth)
                runCatching { LocalDate.of(cy, cm, cd).toString() }.getOrDefault(localBaseline.moonPhaseDateIso)
            } else {
                localBaseline.moonPhaseDateIso
            }

            val dayLengthSec = ((sunsetMs - sunriseMs) / 1000L).coerceAtLeast(0L)
            val isWaxing = when {
                rawPhaseName.contains("Waxing", ignoreCase = true) -> true
                rawPhaseName.contains("First Quarter", ignoreCase = true) -> true
                rawPhaseName.contains("Waning", ignoreCase = true) -> false
                rawPhaseName.contains("Last Quarter", ignoreCase = true) -> false
                else -> nextFullMs < nextNewMs
            }

            localBaseline.copy(
                sunriseEpochMillis = sunriseMs,
                sunsetEpochMillis = sunsetMs,
                solarNoonEpochMillis = solarNoonMs,
                dayLengthSeconds = dayLengthSec,
                civilTwilightBeginEpochMillis = civilBeginMs ?: localBaseline.civilTwilightBeginEpochMillis,
                civilTwilightEndEpochMillis = civilEndMs ?: localBaseline.civilTwilightEndEpochMillis,
                moonriseEpochMillis = moonriseMs,
                moonsetEpochMillis = moonsetMs,
                moonPhaseName = rawPhaseName,
                moonIlluminationPercent = fracRaw,
                isWaxing = isWaxing,
                nextFullMoonEpochMillis = nextFullMs,
                nextNewMoonEpochMillis = nextNewMs,
                moonPhaseDateIso = moonPhaseDateIso,
                retrievedAtMillis = nowMs,
                expiresAtMillis = expiresMs,
                dataSource = SOURCE_USNO,
                isExternallyRetrieved = true,
                isFromOfflineCache = false
            )
        }

        if (builtDays.any { it == null }) return@coroutineScope null

        RemoteForecastResult(
            days = builtDays.filterNotNull(),
            sourceName = SOURCE_USNO
        )
    }

    private suspend fun fetchFromOpenMeteoWithMoon(
        city: CityCoordinate,
        startDate: LocalDate,
        hijriAdjustmentDays: Int
    ): RemoteForecastResult? = withContext(Dispatchers.IO) {
        val zone = AstronomicalCalculator.zoneIdOrDefault(city.timeZoneId)
        val latStr = String.format(Locale.US, "%.4f", city.latitude)
        val lonStr = String.format(Locale.US, "%.4f", city.longitude)
        val endDate = startDate.plusDays(6)
        val url = "https://api.open-meteo.com/v1/forecast" +
            "?latitude=$latStr&longitude=$lonStr" +
            "&daily=sunrise,sunset,daylight_duration" +
            "&timezone=auto" +
            "&start_date=$startDate&end_date=$endDate"

        val root = fetchJson(url) ?: return@withContext null
        val elevation = if (root.has("elevation") && !root.isNull("elevation")) {
            root.optDouble("elevation", city.elevationMeters)
        } else {
            city.elevationMeters
        }
        val daily = root.optJSONObject("daily") ?: return@withContext null
        val times = daily.optJSONArray("time") ?: return@withContext null
        val sunrises = daily.optJSONArray("sunrise") ?: return@withContext null
        val sunsets = daily.optJSONArray("sunset") ?: return@withContext null
        val daylights = daily.optJSONArray("daylight_duration") ?: return@withContext null

        if (times.length() < 7 || sunrises.length() < 7 || sunsets.length() < 7) {
            return@withContext null
        }

        val resolvedCity = city.copy(elevationMeters = elevation)
        val nowMs = System.currentTimeMillis()
        val expiresMs = nowMs + SEVEN_DAYS_MILLIS

        val days = (0 until 7).mapNotNull { idx ->
            val dateStr = times.optString(idx)
            val date = runCatching { LocalDate.parse(dateStr) }.getOrNull() ?: return@mapNotNull null
            val srMs = parseOpenMeteoIsoLocal(sunrises.optString(idx), zone) ?: return@mapNotNull null
            val ssMs = parseOpenMeteoIsoLocal(sunsets.optString(idx), zone) ?: return@mapNotNull null
            val dlSec = daylights.optDouble(idx, ((ssMs - srMs) / 1000.0)).toLong().coerceAtLeast(0L)

            val localBaseline = AstronomicalCalculator.calculateDay(
                city = resolvedCity,
                date = date,
                referenceMillis = if (idx == 0) nowMs else date.atTime(12, 0).atZone(zone).toInstant().toEpochMilli(),
                hijriAdjustmentDays = hijriAdjustmentDays
            )

            localBaseline.copy(
                sunriseEpochMillis = srMs,
                sunsetEpochMillis = ssMs,
                solarNoonEpochMillis = srMs + (ssMs - srMs) / 2L,
                dayLengthSeconds = dlSec,
                retrievedAtMillis = nowMs,
                expiresAtMillis = expiresMs,
                dataSource = SOURCE_OPEN_METEO_SUNCALC,
                isExternallyRetrieved = true,
                isFromOfflineCache = false
            )
        }

        if (days.size < 7) return@withContext null
        RemoteForecastResult(
            days = days,
            sourceName = SOURCE_OPEN_METEO_SUNCALC,
            resolvedElevationMeters = elevation
        )
    }

    private fun validateSevenDayResult(
        days: List<DailyAstronomicalData>,
        startDate: LocalDate
    ): Boolean {
        if (days.size != 7) return false
        val expectedDates = (0 until 7).map { startDate.plusDays(it.toLong()).toString() }
        if (days.map { it.dateIso } != expectedDates) return false
        return days.all { day ->
            day.sunriseEpochMillis < day.solarNoonEpochMillis &&
                day.solarNoonEpochMillis < day.sunsetEpochMillis &&
                day.dayLengthSeconds in 60L..86_340L &&
                day.moonIlluminationPercent in 0.0..100.0 &&
                day.moonAgeDays in 0.0..30.0
        }
    }

    private fun parseUsnoPhaseList(json: JSONObject?): List<Pair<String, Long>> {
        if (json == null) return emptyList()
        val arr = json.optJSONArray("phasedata") ?: return emptyList()
        val result = mutableListOf<Pair<String, Long>>()
        for (i in 0 until arr.length()) {
            val item = arr.optJSONObject(i) ?: continue
            val phase = item.optString("phase")
            val y = item.optInt("year")
            val m = item.optInt("month")
            val d = item.optInt("day")
            val timeStr = item.optString("time", "00:00")
            val ms = runCatching {
                val lt = LocalTime.parse(timeStr.trim(), DateTimeFormatter.ofPattern("H:mm"))
                ZonedDateTime.of(LocalDate.of(y, m, d), lt, ZoneOffset.UTC).toInstant().toEpochMilli()
            }.getOrNull() ?: continue
            result.add(phase to ms)
        }
        return result.sortedBy { it.second }
    }

    private fun parseLocalHmOnDate(
        date: LocalDate,
        hm: String,
        zone: java.time.ZoneId
    ): Long? {
        val clean = hm.trim().substringBefore(" ")
        val parts = clean.split(":")
        if (parts.size != 2) return null
        val h = parts[0].toIntOrNull() ?: return null
        val m = parts[1].toIntOrNull() ?: return null
        if (h !in 0..23 || m !in 0..59) return null
        return runCatching {
            ZonedDateTime.of(date, LocalTime.of(h, m), zone).toInstant().toEpochMilli()
        }.getOrNull()
    }

    private fun parseOpenMeteoIsoLocal(
        isoString: String,
        zone: java.time.ZoneId
    ): Long? = runCatching {
        java.time.LocalDateTime.parse(isoString.trim()).atZone(zone).toInstant().toEpochMilli()
    }.getOrElse {
        runCatching { Instant.parse(isoString.trim()).toEpochMilli() }.getOrNull()
    }

    private fun formatTzParam(tzHours: Double): String {
        val roundedHalf = Math.round(tzHours * 4.0) / 4.0
        return if (roundedHalf == roundedHalf.toLong().toDouble()) {
            roundedHalf.toLong().toString()
        } else {
            String.format(Locale.US, "%.2f", roundedHalf).trimEnd('0').trimEnd('.')
        }
    }

    private fun fetchJson(url: String): JSONObject? {
        val req = Request.Builder()
            .url(url)
            .header("User-Agent", "ShiaIslamicCompanion/1.0")
            .build()
        return runCatching {
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@use null
                val body = resp.body?.string() ?: return@use null
                JSONObject(body)
            }
        }.getOrNull()
    }

    companion object {
        const val SOURCE_USNO = "U.S. Naval Observatory (USNO API)"
        const val SOURCE_OPEN_METEO_SUNCALC = "Open-Meteo Solar + SunCalc Ephemeris"
        private val SEVEN_DAYS_MILLIS = Duration.ofDays(7).toMillis()

        fun defaultHttpClient(): OkHttpClient = OkHttpClient.Builder()
            .connectTimeout(8, TimeUnit.SECONDS)
            .readTimeout(10, TimeUnit.SECONDS)
            .writeTimeout(8, TimeUnit.SECONDS)
            .build()
    }
}
