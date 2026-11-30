package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface AstronomicalForecastDao {

    @Query(
        "SELECT * FROM astronomical_forecasts " +
            "WHERE locationKey = :locationKey AND dateIso >= :fromDateIso AND expiresAtMillis > :nowMillis " +
            "ORDER BY dateIso ASC LIMIT 7"
    )
    fun observeValidForecasts(
        locationKey: String,
        fromDateIso: String,
        nowMillis: Long
    ): Flow<List<DailyAstronomicalEntity>>

    @Query(
        "SELECT * FROM astronomical_forecasts " +
            "WHERE locationKey = :locationKey AND dateIso >= :fromDateIso AND expiresAtMillis > :nowMillis " +
            "ORDER BY dateIso ASC LIMIT 7"
    )
    suspend fun getValidForecasts(
        locationKey: String,
        fromDateIso: String,
        nowMillis: Long
    ): List<DailyAstronomicalEntity>

    @Query(
        "SELECT * FROM astronomical_forecasts " +
            "WHERE dateIso = :dateIso AND locationKey = :locationKey AND expiresAtMillis > :nowMillis " +
            "LIMIT 1"
    )
    suspend fun getValidForecastForDate(
        dateIso: String,
        locationKey: String,
        nowMillis: Long
    ): DailyAstronomicalEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertForecasts(items: List<DailyAstronomicalEntity>)

    @Query("DELETE FROM astronomical_forecasts WHERE dateIso < :minDateIso OR expiresAtMillis <= :nowMillis")
    suspend fun deleteExpired(minDateIso: String, nowMillis: Long)

    @Query("DELETE FROM astronomical_forecasts WHERE locationKey = :locationKey")
    suspend fun deleteForLocation(locationKey: String)

    @Query("DELETE FROM astronomical_forecasts")
    suspend fun deleteAll()
}
