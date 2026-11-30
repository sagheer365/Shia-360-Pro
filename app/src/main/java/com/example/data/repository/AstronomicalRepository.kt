package com.example.data.repository

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import com.example.astronomy.AstronomicalCacheStatus
import com.example.astronomy.AstronomicalCalculator
import com.example.astronomy.AstronomicalRemoteDataSource
import com.example.astronomy.DailyAstronomicalData
import com.example.data.local.AstronomicalForecastDao
import com.example.data.local.DailyAstronomicalEntity
import com.example.data.local.ShiaAppDatabase
import com.example.data.model.CityCoordinate
import com.example.notifications.ShiaPrayerTimeCalculator
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.Instant
import java.time.LocalDate

enum class AstronomicalSyncOutcome {
    SYNCED_FRESH,
    SKIPPED_ALREADY_FRESH,
    SKIPPED_DISABLED,
    SKIPPED_OFFLINE_USING_CACHE_OR_FALLBACK,
    FAILED_REMOTE_USING_FALLBACK
}

data class AstronomicalSyncReport(
    val outcome: AstronomicalSyncOutcome,
    val cachedDaysAvailable: Int,
    val dataSource: String,
    val message: String
)

/**
 * Offline-first repository coordinating Room 7-day storage, internet synchronization,
 * expired cache cleanup, and local SunCalc fallback.
 */
class AstronomicalRepository(
    private val context: Context,
    private val prefsRepo: UserPreferencesRepository = UserPreferencesRepository(context),
    private val dao: AstronomicalForecastDao = ShiaAppDatabase.getInstance(context).astronomicalForecastDao(),
    private val remoteDataSource: AstronomicalRemoteDataSource = AstronomicalRemoteDataSource()
) {

    private val syncMutex = Mutex()

    fun isNetworkAvailable(): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return false
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    fun observeSevenDayForecast(
        city: CityCoordinate,
        hijriAdjustmentDays: Int
    ): Flow<List<DailyAstronomicalData>> {
        val locKey = AstronomicalCalculator.buildLocationKey(city)
        val zone = AstronomicalCalculator.zoneIdOrDefault(city.timeZoneId)
        val today = LocalDate.now(zone)
        val todayIso = today.toString()
        val nowMs = System.currentTimeMillis()

        return dao.observeValidForecasts(
            locationKey = locKey,
            fromDateIso = todayIso,
            nowMillis = nowMs
        ).map { cachedEntities ->
            val byDate = cachedEntities.associateBy { it.dateIso }
            (0 until 7).map { offset ->
                val targetDate = today.plusDays(offset.toLong())
                val cached = byDate[targetDate.toString()]
                if (cached != null) {
                    val domain = cached.toDomain(isFromCache = true)
                    // Ensure Hijri date stays aligned with current user moon-sighting adjustment
                    val (hy, hm, hd) = ShiaPrayerTimeCalculator.computeHijriTriple(
                        targetDate.year,
                        targetDate.monthValue,
                        targetDate.dayOfMonth,
                        hijriAdjustmentDays
                    )
                    domain.copy(
                        hijriYear = hy,
                        hijriMonth = hm,
                        hijriDay = hd,
                        hijriDateUrdu = "$hd ${ShiaPrayerTimeCalculator.urduHijriMonthName(hm)} $hy ھ",
                        hijriDateEnglish = "$hd ${ShiaPrayerTimeCalculator.englishHijriMonthName(hm)} $hy AH"
                    )
                } else {
                    AstronomicalCalculator.calculateDay(
                        city = city,
                        date = targetDate,
                        referenceMillis = if (offset == 0) nowMs else targetDate.atTime(12, 0).atZone(zone).toInstant().toEpochMilli(),
                        hijriAdjustmentDays = hijriAdjustmentDays
                    )
                }
            }
        }
    }

    suspend fun getCachedSevenDayForecast(city: CityCoordinate): List<DailyAstronomicalData> {
        val locKey = AstronomicalCalculator.buildLocationKey(city)
        val todayIso = LocalDate.now(AstronomicalCalculator.zoneIdOrDefault(city.timeZoneId)).toString()
        val nowMs = System.currentTimeMillis()
        return dao.getValidForecasts(locKey, todayIso, nowMs).map { it.toDomain(isFromCache = true) }
    }

    suspend fun getTodayCachedOrCalculated(
        city: CityCoordinate,
        nowMillis: Long = System.currentTimeMillis(),
        hijriAdjustmentDays: Int = 0
    ): DailyAstronomicalData {
        val locKey = AstronomicalCalculator.buildLocationKey(city)
        val todayIso = AstronomicalCalculator.localDateIso(nowMillis, city.timeZoneId)
        val cached = dao.getValidForecastForDate(todayIso, locKey, nowMillis)
        return cached?.toDomain(isFromCache = true)
            ?: AstronomicalCalculator.calculateDay(
                city = city,
                date = Instant.ofEpochMilli(nowMillis).atZone(AstronomicalCalculator.zoneIdOrDefault(city.timeZoneId)).toLocalDate(),
                referenceMillis = nowMillis,
                hijriAdjustmentDays = hijriAdjustmentDays
            )
    }

    suspend fun getCacheStatus(city: CityCoordinate): AstronomicalCacheStatus {
        val prefs = prefsRepo.userPreferencesFlow.first().prayerSettings
        val locKey = AstronomicalCalculator.buildLocationKey(city)
        val todayIso = LocalDate.now(AstronomicalCalculator.zoneIdOrDefault(city.timeZoneId)).toString()
        val cached = dao.getValidForecasts(locKey, todayIso, System.currentTimeMillis())
        return AstronomicalCacheStatus(
            locationKey = locKey,
            cachedDaysCount = cached.size,
            oldestDateIso = cached.firstOrNull()?.dateIso,
            newestDateIso = cached.lastOrNull()?.dateIso,
            lastSyncMillis = prefs.lastAstronomicalSyncMillis,
            lastSyncSource = prefs.lastAstronomicalSyncSource.ifBlank {
                cached.firstOrNull()?.dataSource ?: AstronomicalCalculator.SOURCE_LOCAL_SUNCALC
            },
            isExternallyBacked = cached.any { it.isExternallyRetrieved },
            isOfflineReadyForSevenDays = cached.size >= 7
        )
    }

    /**
     * Synchronizes next 7 days when internet is available, avoiding duplicate requests when
     * valid 7-day data for the exact same location & timezone was already synced recently.
     */
    suspend fun syncSevenDayForecast(
        force: Boolean = false
    ): AstronomicalSyncReport = syncMutex.withLock {
        val prefs = prefsRepo.userPreferencesFlow.first().prayerSettings
        val city = ShiaPrayerTimeCalculator.resolveActiveCity(prefs)
        val zone = AstronomicalCalculator.zoneIdOrDefault(city.timeZoneId)
        val today = LocalDate.now(zone)
        val todayIso = today.toString()
        val locKey = AstronomicalCalculator.buildLocationKey(city)
        val nowMs = System.currentTimeMillis()

        // Purge stale past days first so cache always rolls cleanly forward
        dao.deleteExpired(minDateIso = todayIso, nowMillis = nowMs)

        if (!force && !prefs.autoAstronomicalSyncEnabled) {
            val count = dao.getValidForecasts(locKey, todayIso, nowMs).size
            return@withLock AstronomicalSyncReport(
                outcome = AstronomicalSyncOutcome.SKIPPED_DISABLED,
                cachedDaysAvailable = count,
                dataSource = prefs.lastAstronomicalSyncSource.ifBlank { AstronomicalCalculator.SOURCE_LOCAL_SUNCALC },
                message = "Automatic sync is disabled."
            )
        }

        val existing = dao.getValidForecasts(locKey, todayIso, nowMs)
        val recentlySyncedSameLocation = existing.size >= 7 &&
            existing.all { it.isExternallyRetrieved } &&
            prefs.lastAstronomicalSyncLocationKey == locKey &&
            (nowMs - prefs.lastAstronomicalSyncMillis) < STALE_REFRESH_INTERVAL_MS

        if (!force && recentlySyncedSameLocation) {
            return@withLock AstronomicalSyncReport(
                outcome = AstronomicalSyncOutcome.SKIPPED_ALREADY_FRESH,
                cachedDaysAvailable = existing.size,
                dataSource = existing.first().dataSource,
                message = "7-day forecast already synced and fresh."
            )
        }

        if (!isNetworkAvailable()) {
            return@withLock AstronomicalSyncReport(
                outcome = AstronomicalSyncOutcome.SKIPPED_OFFLINE_USING_CACHE_OR_FALLBACK,
                cachedDaysAvailable = existing.size,
                dataSource = existing.firstOrNull()?.dataSource ?: AstronomicalCalculator.SOURCE_LOCAL_SUNCALC,
                message = if (existing.isNotEmpty()) {
                    "Offline: using ${existing.size}-day saved Room cache."
                } else {
                    "Offline: using verified local SunCalc astronomical calculation."
                }
            )
        }

        val remote = remoteDataSource.fetchSevenDayForecast(
            city = city,
            startDate = today,
            hijriAdjustmentDays = prefs.hijriDateAdjustmentDays
        )

        if (remote != null && remote.days.size == 7) {
            val entities = remote.days.map { DailyAstronomicalEntity.fromDomain(it) }
            dao.upsertForecasts(entities)
            prefsRepo.setLastAstronomicalSyncMetadata(
                timestampMillis = nowMs,
                source = remote.sourceName,
                locationKey = locKey
            )
            if (prefs.useGpsLocation && remote.resolvedElevationMeters != null && prefs.gpsElevationMeters == 0.0) {
                prefsRepo.setGpsElevationMeters(remote.resolvedElevationMeters)
            }
            return@withLock AstronomicalSyncReport(
                outcome = AstronomicalSyncOutcome.SYNCED_FRESH,
                cachedDaysAvailable = entities.size,
                dataSource = remote.sourceName,
                message = "Synced 7 days from ${remote.sourceName}."
            )
        }

        // If external API temporarily fails while online, seed local verified 7-day ephemeris if no cache exists
        // clearly flagged as isExternallyRetrieved = false (never falsely marked as online data).
        if (existing.isEmpty()) {
            val calculatedDays = AstronomicalCalculator.calculateSevenDays(
                city = city,
                startDate = today,
                referenceMillis = nowMs,
                hijriAdjustmentDays = prefs.hijriDateAdjustmentDays
            )
            dao.upsertForecasts(calculatedDays.map { DailyAstronomicalEntity.fromDomain(it) })
            return@withLock AstronomicalSyncReport(
                outcome = AstronomicalSyncOutcome.FAILED_REMOTE_USING_FALLBACK,
                cachedDaysAvailable = calculatedDays.size,
                dataSource = AstronomicalCalculator.SOURCE_LOCAL_SUNCALC,
                message = "Remote API unavailable; stored 7-day local astronomical calculation."
            )
        }

        AstronomicalSyncReport(
            outcome = AstronomicalSyncOutcome.FAILED_REMOTE_USING_FALLBACK,
            cachedDaysAvailable = existing.size,
            dataSource = existing.first().dataSource,
            message = "Remote API unavailable; preserved existing ${existing.size}-day cache."
        )
    }

    /**
     * Allows saving externally fetched/test 7-day rows directly into Room (used for deterministic testing & offline verification).
     */
    suspend fun saveForecastDaysForTesting(days: List<DailyAstronomicalData>) {
        dao.upsertForecasts(days.map { DailyAstronomicalEntity.fromDomain(it) })
    }

    companion object {
        private const val STALE_REFRESH_INTERVAL_MS = 12L * 60L * 60L * 1000L
    }
}
