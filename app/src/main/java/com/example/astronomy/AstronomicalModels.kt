package com.example.astronomy

import com.example.data.model.CityCoordinate

/**
 * Complete astronomical state for a single local calendar date and location,
 * combining Solar & Lunar data plus provenance (synced external API vs cached vs local calculation).
 */
data class DailyAstronomicalData(
    val dateIso: String,
    val locationKey: String,
    val city: CityCoordinate,
    val gregorianDateDisplay: String,
    val hijriYear: Int,
    val hijriMonth: Int,
    val hijriDay: Int,
    val hijriDateUrdu: String,
    val hijriDateEnglish: String,
    // Solar data
    val sunriseEpochMillis: Long,
    val sunsetEpochMillis: Long,
    val solarNoonEpochMillis: Long,
    val dayLengthSeconds: Long,
    val civilTwilightBeginEpochMillis: Long?,
    val civilTwilightEndEpochMillis: Long?,
    val solarNoonAltitudeDeg: Double,
    val sunriseAzimuthDeg: Double,
    val sunsetAzimuthDeg: Double,
    // Live sun position for current instant
    val currentSunAltitudeDeg: Double = 0.0,
    val currentSunAzimuthDeg: Double = 180.0,
    // Moon data
    val moonriseEpochMillis: Long?,
    val moonsetEpochMillis: Long?,
    val moonPhaseName: String,
    val moonIlluminationPercent: Double,
    val moonAgeDays: Double,
    val moonPhaseAngleDeg: Double,
    val isWaxing: Boolean,
    val nextFullMoonEpochMillis: Long,
    val nextNewMoonEpochMillis: Long,
    val moonAltitudeDeg: Double,
    val moonAzimuthDeg: Double,
    val moonDistanceKm: Double,
    val moonPhaseDateIso: String,
    // Provenance
    val retrievedAtMillis: Long,
    val expiresAtMillis: Long,
    val dataSource: String,
    val isExternallyRetrieved: Boolean,
    val isFromOfflineCache: Boolean = false
) {
    val sourceStatusBadge: String
        get() = when {
            isExternallyRetrieved && isFromOfflineCache -> "Offline Cache • $dataSource"
            isExternallyRetrieved -> "Synced • $dataSource"
            else -> "Calculated • $dataSource"
        }
}

data class AstronomicalCacheStatus(
    val locationKey: String,
    val cachedDaysCount: Int,
    val oldestDateIso: String?,
    val newestDateIso: String?,
    val lastSyncMillis: Long,
    val lastSyncSource: String,
    val isExternallyBacked: Boolean,
    val isOfflineReadyForSevenDays: Boolean
)
