package com.example.`data`.local

import androidx.room.EntityInsertAdapter
import androidx.room.RoomDatabase
import androidx.room.coroutines.createFlow
import androidx.room.util.getColumnIndexOrThrow
import androidx.room.util.performSuspending
import androidx.sqlite.SQLiteStatement
import kotlin.Boolean
import kotlin.Double
import kotlin.Int
import kotlin.Long
import kotlin.String
import kotlin.Suppress
import kotlin.Unit
import kotlin.collections.List
import kotlin.collections.MutableList
import kotlin.collections.mutableListOf
import kotlin.reflect.KClass
import kotlinx.coroutines.flow.Flow

@Suppress(names = ["UNCHECKED_CAST", "DEPRECATION", "REDUNDANT_PROJECTION", "REMOVAL"])
public class AstronomicalForecastDao_Impl(
  __db: RoomDatabase,
) : AstronomicalForecastDao {
  private val __db: RoomDatabase

  private val __insertAdapterOfDailyAstronomicalEntity: EntityInsertAdapter<DailyAstronomicalEntity>
  init {
    this.__db = __db
    this.__insertAdapterOfDailyAstronomicalEntity = object :
        EntityInsertAdapter<DailyAstronomicalEntity>() {
      protected override fun createQuery(): String =
          "INSERT OR REPLACE INTO `astronomical_forecasts` (`dateIso`,`locationKey`,`cityId`,`locationName`,`countryName`,`latitude`,`longitude`,`elevationMeters`,`timeZoneId`,`gregorianDateDisplay`,`hijriYear`,`hijriMonth`,`hijriDay`,`hijriDateUrdu`,`hijriDateEnglish`,`sunriseEpochMillis`,`sunsetEpochMillis`,`solarNoonEpochMillis`,`dayLengthSeconds`,`civilTwilightBeginEpochMillis`,`civilTwilightEndEpochMillis`,`solarNoonAltitudeDeg`,`sunriseAzimuthDeg`,`sunsetAzimuthDeg`,`moonriseEpochMillis`,`moonsetEpochMillis`,`moonPhaseName`,`moonIlluminationPercent`,`moonAgeDays`,`moonPhaseAngleDeg`,`isWaxing`,`nextFullMoonEpochMillis`,`nextNewMoonEpochMillis`,`moonAltitudeDeg`,`moonAzimuthDeg`,`moonDistanceKm`,`moonPhaseDateIso`,`retrievedAtMillis`,`expiresAtMillis`,`dataSource`,`isExternallyRetrieved`) VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)"

      protected override fun bind(statement: SQLiteStatement, entity: DailyAstronomicalEntity) {
        statement.bindText(1, entity.dateIso)
        statement.bindText(2, entity.locationKey)
        statement.bindText(3, entity.cityId)
        statement.bindText(4, entity.locationName)
        statement.bindText(5, entity.countryName)
        statement.bindDouble(6, entity.latitude)
        statement.bindDouble(7, entity.longitude)
        statement.bindDouble(8, entity.elevationMeters)
        statement.bindText(9, entity.timeZoneId)
        statement.bindText(10, entity.gregorianDateDisplay)
        statement.bindLong(11, entity.hijriYear.toLong())
        statement.bindLong(12, entity.hijriMonth.toLong())
        statement.bindLong(13, entity.hijriDay.toLong())
        statement.bindText(14, entity.hijriDateUrdu)
        statement.bindText(15, entity.hijriDateEnglish)
        statement.bindLong(16, entity.sunriseEpochMillis)
        statement.bindLong(17, entity.sunsetEpochMillis)
        statement.bindLong(18, entity.solarNoonEpochMillis)
        statement.bindLong(19, entity.dayLengthSeconds)
        val _tmpCivilTwilightBeginEpochMillis: Long? = entity.civilTwilightBeginEpochMillis
        if (_tmpCivilTwilightBeginEpochMillis == null) {
          statement.bindNull(20)
        } else {
          statement.bindLong(20, _tmpCivilTwilightBeginEpochMillis)
        }
        val _tmpCivilTwilightEndEpochMillis: Long? = entity.civilTwilightEndEpochMillis
        if (_tmpCivilTwilightEndEpochMillis == null) {
          statement.bindNull(21)
        } else {
          statement.bindLong(21, _tmpCivilTwilightEndEpochMillis)
        }
        statement.bindDouble(22, entity.solarNoonAltitudeDeg)
        statement.bindDouble(23, entity.sunriseAzimuthDeg)
        statement.bindDouble(24, entity.sunsetAzimuthDeg)
        val _tmpMoonriseEpochMillis: Long? = entity.moonriseEpochMillis
        if (_tmpMoonriseEpochMillis == null) {
          statement.bindNull(25)
        } else {
          statement.bindLong(25, _tmpMoonriseEpochMillis)
        }
        val _tmpMoonsetEpochMillis: Long? = entity.moonsetEpochMillis
        if (_tmpMoonsetEpochMillis == null) {
          statement.bindNull(26)
        } else {
          statement.bindLong(26, _tmpMoonsetEpochMillis)
        }
        statement.bindText(27, entity.moonPhaseName)
        statement.bindDouble(28, entity.moonIlluminationPercent)
        statement.bindDouble(29, entity.moonAgeDays)
        statement.bindDouble(30, entity.moonPhaseAngleDeg)
        val _tmp: Int = if (entity.isWaxing) 1 else 0
        statement.bindLong(31, _tmp.toLong())
        statement.bindLong(32, entity.nextFullMoonEpochMillis)
        statement.bindLong(33, entity.nextNewMoonEpochMillis)
        statement.bindDouble(34, entity.moonAltitudeDeg)
        statement.bindDouble(35, entity.moonAzimuthDeg)
        statement.bindDouble(36, entity.moonDistanceKm)
        statement.bindText(37, entity.moonPhaseDateIso)
        statement.bindLong(38, entity.retrievedAtMillis)
        statement.bindLong(39, entity.expiresAtMillis)
        statement.bindText(40, entity.dataSource)
        val _tmp_1: Int = if (entity.isExternallyRetrieved) 1 else 0
        statement.bindLong(41, _tmp_1.toLong())
      }
    }
  }

  public override suspend fun upsertForecasts(items: List<DailyAstronomicalEntity>): Unit =
      performSuspending(__db, false, true) { _connection ->
    __insertAdapterOfDailyAstronomicalEntity.insert(_connection, items)
  }

  public override fun observeValidForecasts(
    locationKey: String,
    fromDateIso: String,
    nowMillis: Long,
  ): Flow<List<DailyAstronomicalEntity>> {
    val _sql: String =
        "SELECT * FROM astronomical_forecasts WHERE locationKey = ? AND dateIso >= ? AND expiresAtMillis > ? ORDER BY dateIso ASC LIMIT 7"
    return createFlow(__db, false, arrayOf("astronomical_forecasts")) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindText(_argIndex, locationKey)
        _argIndex = 2
        _stmt.bindText(_argIndex, fromDateIso)
        _argIndex = 3
        _stmt.bindLong(_argIndex, nowMillis)
        val _columnIndexOfDateIso: Int = getColumnIndexOrThrow(_stmt, "dateIso")
        val _columnIndexOfLocationKey: Int = getColumnIndexOrThrow(_stmt, "locationKey")
        val _columnIndexOfCityId: Int = getColumnIndexOrThrow(_stmt, "cityId")
        val _columnIndexOfLocationName: Int = getColumnIndexOrThrow(_stmt, "locationName")
        val _columnIndexOfCountryName: Int = getColumnIndexOrThrow(_stmt, "countryName")
        val _columnIndexOfLatitude: Int = getColumnIndexOrThrow(_stmt, "latitude")
        val _columnIndexOfLongitude: Int = getColumnIndexOrThrow(_stmt, "longitude")
        val _columnIndexOfElevationMeters: Int = getColumnIndexOrThrow(_stmt, "elevationMeters")
        val _columnIndexOfTimeZoneId: Int = getColumnIndexOrThrow(_stmt, "timeZoneId")
        val _columnIndexOfGregorianDateDisplay: Int = getColumnIndexOrThrow(_stmt,
            "gregorianDateDisplay")
        val _columnIndexOfHijriYear: Int = getColumnIndexOrThrow(_stmt, "hijriYear")
        val _columnIndexOfHijriMonth: Int = getColumnIndexOrThrow(_stmt, "hijriMonth")
        val _columnIndexOfHijriDay: Int = getColumnIndexOrThrow(_stmt, "hijriDay")
        val _columnIndexOfHijriDateUrdu: Int = getColumnIndexOrThrow(_stmt, "hijriDateUrdu")
        val _columnIndexOfHijriDateEnglish: Int = getColumnIndexOrThrow(_stmt, "hijriDateEnglish")
        val _columnIndexOfSunriseEpochMillis: Int = getColumnIndexOrThrow(_stmt,
            "sunriseEpochMillis")
        val _columnIndexOfSunsetEpochMillis: Int = getColumnIndexOrThrow(_stmt, "sunsetEpochMillis")
        val _columnIndexOfSolarNoonEpochMillis: Int = getColumnIndexOrThrow(_stmt,
            "solarNoonEpochMillis")
        val _columnIndexOfDayLengthSeconds: Int = getColumnIndexOrThrow(_stmt, "dayLengthSeconds")
        val _columnIndexOfCivilTwilightBeginEpochMillis: Int = getColumnIndexOrThrow(_stmt,
            "civilTwilightBeginEpochMillis")
        val _columnIndexOfCivilTwilightEndEpochMillis: Int = getColumnIndexOrThrow(_stmt,
            "civilTwilightEndEpochMillis")
        val _columnIndexOfSolarNoonAltitudeDeg: Int = getColumnIndexOrThrow(_stmt,
            "solarNoonAltitudeDeg")
        val _columnIndexOfSunriseAzimuthDeg: Int = getColumnIndexOrThrow(_stmt, "sunriseAzimuthDeg")
        val _columnIndexOfSunsetAzimuthDeg: Int = getColumnIndexOrThrow(_stmt, "sunsetAzimuthDeg")
        val _columnIndexOfMoonriseEpochMillis: Int = getColumnIndexOrThrow(_stmt,
            "moonriseEpochMillis")
        val _columnIndexOfMoonsetEpochMillis: Int = getColumnIndexOrThrow(_stmt,
            "moonsetEpochMillis")
        val _columnIndexOfMoonPhaseName: Int = getColumnIndexOrThrow(_stmt, "moonPhaseName")
        val _columnIndexOfMoonIlluminationPercent: Int = getColumnIndexOrThrow(_stmt,
            "moonIlluminationPercent")
        val _columnIndexOfMoonAgeDays: Int = getColumnIndexOrThrow(_stmt, "moonAgeDays")
        val _columnIndexOfMoonPhaseAngleDeg: Int = getColumnIndexOrThrow(_stmt, "moonPhaseAngleDeg")
        val _columnIndexOfIsWaxing: Int = getColumnIndexOrThrow(_stmt, "isWaxing")
        val _columnIndexOfNextFullMoonEpochMillis: Int = getColumnIndexOrThrow(_stmt,
            "nextFullMoonEpochMillis")
        val _columnIndexOfNextNewMoonEpochMillis: Int = getColumnIndexOrThrow(_stmt,
            "nextNewMoonEpochMillis")
        val _columnIndexOfMoonAltitudeDeg: Int = getColumnIndexOrThrow(_stmt, "moonAltitudeDeg")
        val _columnIndexOfMoonAzimuthDeg: Int = getColumnIndexOrThrow(_stmt, "moonAzimuthDeg")
        val _columnIndexOfMoonDistanceKm: Int = getColumnIndexOrThrow(_stmt, "moonDistanceKm")
        val _columnIndexOfMoonPhaseDateIso: Int = getColumnIndexOrThrow(_stmt, "moonPhaseDateIso")
        val _columnIndexOfRetrievedAtMillis: Int = getColumnIndexOrThrow(_stmt, "retrievedAtMillis")
        val _columnIndexOfExpiresAtMillis: Int = getColumnIndexOrThrow(_stmt, "expiresAtMillis")
        val _columnIndexOfDataSource: Int = getColumnIndexOrThrow(_stmt, "dataSource")
        val _columnIndexOfIsExternallyRetrieved: Int = getColumnIndexOrThrow(_stmt,
            "isExternallyRetrieved")
        val _result: MutableList<DailyAstronomicalEntity> = mutableListOf()
        while (_stmt.step()) {
          val _item: DailyAstronomicalEntity
          val _tmpDateIso: String
          _tmpDateIso = _stmt.getText(_columnIndexOfDateIso)
          val _tmpLocationKey: String
          _tmpLocationKey = _stmt.getText(_columnIndexOfLocationKey)
          val _tmpCityId: String
          _tmpCityId = _stmt.getText(_columnIndexOfCityId)
          val _tmpLocationName: String
          _tmpLocationName = _stmt.getText(_columnIndexOfLocationName)
          val _tmpCountryName: String
          _tmpCountryName = _stmt.getText(_columnIndexOfCountryName)
          val _tmpLatitude: Double
          _tmpLatitude = _stmt.getDouble(_columnIndexOfLatitude)
          val _tmpLongitude: Double
          _tmpLongitude = _stmt.getDouble(_columnIndexOfLongitude)
          val _tmpElevationMeters: Double
          _tmpElevationMeters = _stmt.getDouble(_columnIndexOfElevationMeters)
          val _tmpTimeZoneId: String
          _tmpTimeZoneId = _stmt.getText(_columnIndexOfTimeZoneId)
          val _tmpGregorianDateDisplay: String
          _tmpGregorianDateDisplay = _stmt.getText(_columnIndexOfGregorianDateDisplay)
          val _tmpHijriYear: Int
          _tmpHijriYear = _stmt.getLong(_columnIndexOfHijriYear).toInt()
          val _tmpHijriMonth: Int
          _tmpHijriMonth = _stmt.getLong(_columnIndexOfHijriMonth).toInt()
          val _tmpHijriDay: Int
          _tmpHijriDay = _stmt.getLong(_columnIndexOfHijriDay).toInt()
          val _tmpHijriDateUrdu: String
          _tmpHijriDateUrdu = _stmt.getText(_columnIndexOfHijriDateUrdu)
          val _tmpHijriDateEnglish: String
          _tmpHijriDateEnglish = _stmt.getText(_columnIndexOfHijriDateEnglish)
          val _tmpSunriseEpochMillis: Long
          _tmpSunriseEpochMillis = _stmt.getLong(_columnIndexOfSunriseEpochMillis)
          val _tmpSunsetEpochMillis: Long
          _tmpSunsetEpochMillis = _stmt.getLong(_columnIndexOfSunsetEpochMillis)
          val _tmpSolarNoonEpochMillis: Long
          _tmpSolarNoonEpochMillis = _stmt.getLong(_columnIndexOfSolarNoonEpochMillis)
          val _tmpDayLengthSeconds: Long
          _tmpDayLengthSeconds = _stmt.getLong(_columnIndexOfDayLengthSeconds)
          val _tmpCivilTwilightBeginEpochMillis: Long?
          if (_stmt.isNull(_columnIndexOfCivilTwilightBeginEpochMillis)) {
            _tmpCivilTwilightBeginEpochMillis = null
          } else {
            _tmpCivilTwilightBeginEpochMillis =
                _stmt.getLong(_columnIndexOfCivilTwilightBeginEpochMillis)
          }
          val _tmpCivilTwilightEndEpochMillis: Long?
          if (_stmt.isNull(_columnIndexOfCivilTwilightEndEpochMillis)) {
            _tmpCivilTwilightEndEpochMillis = null
          } else {
            _tmpCivilTwilightEndEpochMillis =
                _stmt.getLong(_columnIndexOfCivilTwilightEndEpochMillis)
          }
          val _tmpSolarNoonAltitudeDeg: Double
          _tmpSolarNoonAltitudeDeg = _stmt.getDouble(_columnIndexOfSolarNoonAltitudeDeg)
          val _tmpSunriseAzimuthDeg: Double
          _tmpSunriseAzimuthDeg = _stmt.getDouble(_columnIndexOfSunriseAzimuthDeg)
          val _tmpSunsetAzimuthDeg: Double
          _tmpSunsetAzimuthDeg = _stmt.getDouble(_columnIndexOfSunsetAzimuthDeg)
          val _tmpMoonriseEpochMillis: Long?
          if (_stmt.isNull(_columnIndexOfMoonriseEpochMillis)) {
            _tmpMoonriseEpochMillis = null
          } else {
            _tmpMoonriseEpochMillis = _stmt.getLong(_columnIndexOfMoonriseEpochMillis)
          }
          val _tmpMoonsetEpochMillis: Long?
          if (_stmt.isNull(_columnIndexOfMoonsetEpochMillis)) {
            _tmpMoonsetEpochMillis = null
          } else {
            _tmpMoonsetEpochMillis = _stmt.getLong(_columnIndexOfMoonsetEpochMillis)
          }
          val _tmpMoonPhaseName: String
          _tmpMoonPhaseName = _stmt.getText(_columnIndexOfMoonPhaseName)
          val _tmpMoonIlluminationPercent: Double
          _tmpMoonIlluminationPercent = _stmt.getDouble(_columnIndexOfMoonIlluminationPercent)
          val _tmpMoonAgeDays: Double
          _tmpMoonAgeDays = _stmt.getDouble(_columnIndexOfMoonAgeDays)
          val _tmpMoonPhaseAngleDeg: Double
          _tmpMoonPhaseAngleDeg = _stmt.getDouble(_columnIndexOfMoonPhaseAngleDeg)
          val _tmpIsWaxing: Boolean
          val _tmp: Int
          _tmp = _stmt.getLong(_columnIndexOfIsWaxing).toInt()
          _tmpIsWaxing = _tmp != 0
          val _tmpNextFullMoonEpochMillis: Long
          _tmpNextFullMoonEpochMillis = _stmt.getLong(_columnIndexOfNextFullMoonEpochMillis)
          val _tmpNextNewMoonEpochMillis: Long
          _tmpNextNewMoonEpochMillis = _stmt.getLong(_columnIndexOfNextNewMoonEpochMillis)
          val _tmpMoonAltitudeDeg: Double
          _tmpMoonAltitudeDeg = _stmt.getDouble(_columnIndexOfMoonAltitudeDeg)
          val _tmpMoonAzimuthDeg: Double
          _tmpMoonAzimuthDeg = _stmt.getDouble(_columnIndexOfMoonAzimuthDeg)
          val _tmpMoonDistanceKm: Double
          _tmpMoonDistanceKm = _stmt.getDouble(_columnIndexOfMoonDistanceKm)
          val _tmpMoonPhaseDateIso: String
          _tmpMoonPhaseDateIso = _stmt.getText(_columnIndexOfMoonPhaseDateIso)
          val _tmpRetrievedAtMillis: Long
          _tmpRetrievedAtMillis = _stmt.getLong(_columnIndexOfRetrievedAtMillis)
          val _tmpExpiresAtMillis: Long
          _tmpExpiresAtMillis = _stmt.getLong(_columnIndexOfExpiresAtMillis)
          val _tmpDataSource: String
          _tmpDataSource = _stmt.getText(_columnIndexOfDataSource)
          val _tmpIsExternallyRetrieved: Boolean
          val _tmp_1: Int
          _tmp_1 = _stmt.getLong(_columnIndexOfIsExternallyRetrieved).toInt()
          _tmpIsExternallyRetrieved = _tmp_1 != 0
          _item =
              DailyAstronomicalEntity(_tmpDateIso,_tmpLocationKey,_tmpCityId,_tmpLocationName,_tmpCountryName,_tmpLatitude,_tmpLongitude,_tmpElevationMeters,_tmpTimeZoneId,_tmpGregorianDateDisplay,_tmpHijriYear,_tmpHijriMonth,_tmpHijriDay,_tmpHijriDateUrdu,_tmpHijriDateEnglish,_tmpSunriseEpochMillis,_tmpSunsetEpochMillis,_tmpSolarNoonEpochMillis,_tmpDayLengthSeconds,_tmpCivilTwilightBeginEpochMillis,_tmpCivilTwilightEndEpochMillis,_tmpSolarNoonAltitudeDeg,_tmpSunriseAzimuthDeg,_tmpSunsetAzimuthDeg,_tmpMoonriseEpochMillis,_tmpMoonsetEpochMillis,_tmpMoonPhaseName,_tmpMoonIlluminationPercent,_tmpMoonAgeDays,_tmpMoonPhaseAngleDeg,_tmpIsWaxing,_tmpNextFullMoonEpochMillis,_tmpNextNewMoonEpochMillis,_tmpMoonAltitudeDeg,_tmpMoonAzimuthDeg,_tmpMoonDistanceKm,_tmpMoonPhaseDateIso,_tmpRetrievedAtMillis,_tmpExpiresAtMillis,_tmpDataSource,_tmpIsExternallyRetrieved)
          _result.add(_item)
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun getValidForecasts(
    locationKey: String,
    fromDateIso: String,
    nowMillis: Long,
  ): List<DailyAstronomicalEntity> {
    val _sql: String =
        "SELECT * FROM astronomical_forecasts WHERE locationKey = ? AND dateIso >= ? AND expiresAtMillis > ? ORDER BY dateIso ASC LIMIT 7"
    return performSuspending(__db, true, false) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindText(_argIndex, locationKey)
        _argIndex = 2
        _stmt.bindText(_argIndex, fromDateIso)
        _argIndex = 3
        _stmt.bindLong(_argIndex, nowMillis)
        val _columnIndexOfDateIso: Int = getColumnIndexOrThrow(_stmt, "dateIso")
        val _columnIndexOfLocationKey: Int = getColumnIndexOrThrow(_stmt, "locationKey")
        val _columnIndexOfCityId: Int = getColumnIndexOrThrow(_stmt, "cityId")
        val _columnIndexOfLocationName: Int = getColumnIndexOrThrow(_stmt, "locationName")
        val _columnIndexOfCountryName: Int = getColumnIndexOrThrow(_stmt, "countryName")
        val _columnIndexOfLatitude: Int = getColumnIndexOrThrow(_stmt, "latitude")
        val _columnIndexOfLongitude: Int = getColumnIndexOrThrow(_stmt, "longitude")
        val _columnIndexOfElevationMeters: Int = getColumnIndexOrThrow(_stmt, "elevationMeters")
        val _columnIndexOfTimeZoneId: Int = getColumnIndexOrThrow(_stmt, "timeZoneId")
        val _columnIndexOfGregorianDateDisplay: Int = getColumnIndexOrThrow(_stmt,
            "gregorianDateDisplay")
        val _columnIndexOfHijriYear: Int = getColumnIndexOrThrow(_stmt, "hijriYear")
        val _columnIndexOfHijriMonth: Int = getColumnIndexOrThrow(_stmt, "hijriMonth")
        val _columnIndexOfHijriDay: Int = getColumnIndexOrThrow(_stmt, "hijriDay")
        val _columnIndexOfHijriDateUrdu: Int = getColumnIndexOrThrow(_stmt, "hijriDateUrdu")
        val _columnIndexOfHijriDateEnglish: Int = getColumnIndexOrThrow(_stmt, "hijriDateEnglish")
        val _columnIndexOfSunriseEpochMillis: Int = getColumnIndexOrThrow(_stmt,
            "sunriseEpochMillis")
        val _columnIndexOfSunsetEpochMillis: Int = getColumnIndexOrThrow(_stmt, "sunsetEpochMillis")
        val _columnIndexOfSolarNoonEpochMillis: Int = getColumnIndexOrThrow(_stmt,
            "solarNoonEpochMillis")
        val _columnIndexOfDayLengthSeconds: Int = getColumnIndexOrThrow(_stmt, "dayLengthSeconds")
        val _columnIndexOfCivilTwilightBeginEpochMillis: Int = getColumnIndexOrThrow(_stmt,
            "civilTwilightBeginEpochMillis")
        val _columnIndexOfCivilTwilightEndEpochMillis: Int = getColumnIndexOrThrow(_stmt,
            "civilTwilightEndEpochMillis")
        val _columnIndexOfSolarNoonAltitudeDeg: Int = getColumnIndexOrThrow(_stmt,
            "solarNoonAltitudeDeg")
        val _columnIndexOfSunriseAzimuthDeg: Int = getColumnIndexOrThrow(_stmt, "sunriseAzimuthDeg")
        val _columnIndexOfSunsetAzimuthDeg: Int = getColumnIndexOrThrow(_stmt, "sunsetAzimuthDeg")
        val _columnIndexOfMoonriseEpochMillis: Int = getColumnIndexOrThrow(_stmt,
            "moonriseEpochMillis")
        val _columnIndexOfMoonsetEpochMillis: Int = getColumnIndexOrThrow(_stmt,
            "moonsetEpochMillis")
        val _columnIndexOfMoonPhaseName: Int = getColumnIndexOrThrow(_stmt, "moonPhaseName")
        val _columnIndexOfMoonIlluminationPercent: Int = getColumnIndexOrThrow(_stmt,
            "moonIlluminationPercent")
        val _columnIndexOfMoonAgeDays: Int = getColumnIndexOrThrow(_stmt, "moonAgeDays")
        val _columnIndexOfMoonPhaseAngleDeg: Int = getColumnIndexOrThrow(_stmt, "moonPhaseAngleDeg")
        val _columnIndexOfIsWaxing: Int = getColumnIndexOrThrow(_stmt, "isWaxing")
        val _columnIndexOfNextFullMoonEpochMillis: Int = getColumnIndexOrThrow(_stmt,
            "nextFullMoonEpochMillis")
        val _columnIndexOfNextNewMoonEpochMillis: Int = getColumnIndexOrThrow(_stmt,
            "nextNewMoonEpochMillis")
        val _columnIndexOfMoonAltitudeDeg: Int = getColumnIndexOrThrow(_stmt, "moonAltitudeDeg")
        val _columnIndexOfMoonAzimuthDeg: Int = getColumnIndexOrThrow(_stmt, "moonAzimuthDeg")
        val _columnIndexOfMoonDistanceKm: Int = getColumnIndexOrThrow(_stmt, "moonDistanceKm")
        val _columnIndexOfMoonPhaseDateIso: Int = getColumnIndexOrThrow(_stmt, "moonPhaseDateIso")
        val _columnIndexOfRetrievedAtMillis: Int = getColumnIndexOrThrow(_stmt, "retrievedAtMillis")
        val _columnIndexOfExpiresAtMillis: Int = getColumnIndexOrThrow(_stmt, "expiresAtMillis")
        val _columnIndexOfDataSource: Int = getColumnIndexOrThrow(_stmt, "dataSource")
        val _columnIndexOfIsExternallyRetrieved: Int = getColumnIndexOrThrow(_stmt,
            "isExternallyRetrieved")
        val _result: MutableList<DailyAstronomicalEntity> = mutableListOf()
        while (_stmt.step()) {
          val _item: DailyAstronomicalEntity
          val _tmpDateIso: String
          _tmpDateIso = _stmt.getText(_columnIndexOfDateIso)
          val _tmpLocationKey: String
          _tmpLocationKey = _stmt.getText(_columnIndexOfLocationKey)
          val _tmpCityId: String
          _tmpCityId = _stmt.getText(_columnIndexOfCityId)
          val _tmpLocationName: String
          _tmpLocationName = _stmt.getText(_columnIndexOfLocationName)
          val _tmpCountryName: String
          _tmpCountryName = _stmt.getText(_columnIndexOfCountryName)
          val _tmpLatitude: Double
          _tmpLatitude = _stmt.getDouble(_columnIndexOfLatitude)
          val _tmpLongitude: Double
          _tmpLongitude = _stmt.getDouble(_columnIndexOfLongitude)
          val _tmpElevationMeters: Double
          _tmpElevationMeters = _stmt.getDouble(_columnIndexOfElevationMeters)
          val _tmpTimeZoneId: String
          _tmpTimeZoneId = _stmt.getText(_columnIndexOfTimeZoneId)
          val _tmpGregorianDateDisplay: String
          _tmpGregorianDateDisplay = _stmt.getText(_columnIndexOfGregorianDateDisplay)
          val _tmpHijriYear: Int
          _tmpHijriYear = _stmt.getLong(_columnIndexOfHijriYear).toInt()
          val _tmpHijriMonth: Int
          _tmpHijriMonth = _stmt.getLong(_columnIndexOfHijriMonth).toInt()
          val _tmpHijriDay: Int
          _tmpHijriDay = _stmt.getLong(_columnIndexOfHijriDay).toInt()
          val _tmpHijriDateUrdu: String
          _tmpHijriDateUrdu = _stmt.getText(_columnIndexOfHijriDateUrdu)
          val _tmpHijriDateEnglish: String
          _tmpHijriDateEnglish = _stmt.getText(_columnIndexOfHijriDateEnglish)
          val _tmpSunriseEpochMillis: Long
          _tmpSunriseEpochMillis = _stmt.getLong(_columnIndexOfSunriseEpochMillis)
          val _tmpSunsetEpochMillis: Long
          _tmpSunsetEpochMillis = _stmt.getLong(_columnIndexOfSunsetEpochMillis)
          val _tmpSolarNoonEpochMillis: Long
          _tmpSolarNoonEpochMillis = _stmt.getLong(_columnIndexOfSolarNoonEpochMillis)
          val _tmpDayLengthSeconds: Long
          _tmpDayLengthSeconds = _stmt.getLong(_columnIndexOfDayLengthSeconds)
          val _tmpCivilTwilightBeginEpochMillis: Long?
          if (_stmt.isNull(_columnIndexOfCivilTwilightBeginEpochMillis)) {
            _tmpCivilTwilightBeginEpochMillis = null
          } else {
            _tmpCivilTwilightBeginEpochMillis =
                _stmt.getLong(_columnIndexOfCivilTwilightBeginEpochMillis)
          }
          val _tmpCivilTwilightEndEpochMillis: Long?
          if (_stmt.isNull(_columnIndexOfCivilTwilightEndEpochMillis)) {
            _tmpCivilTwilightEndEpochMillis = null
          } else {
            _tmpCivilTwilightEndEpochMillis =
                _stmt.getLong(_columnIndexOfCivilTwilightEndEpochMillis)
          }
          val _tmpSolarNoonAltitudeDeg: Double
          _tmpSolarNoonAltitudeDeg = _stmt.getDouble(_columnIndexOfSolarNoonAltitudeDeg)
          val _tmpSunriseAzimuthDeg: Double
          _tmpSunriseAzimuthDeg = _stmt.getDouble(_columnIndexOfSunriseAzimuthDeg)
          val _tmpSunsetAzimuthDeg: Double
          _tmpSunsetAzimuthDeg = _stmt.getDouble(_columnIndexOfSunsetAzimuthDeg)
          val _tmpMoonriseEpochMillis: Long?
          if (_stmt.isNull(_columnIndexOfMoonriseEpochMillis)) {
            _tmpMoonriseEpochMillis = null
          } else {
            _tmpMoonriseEpochMillis = _stmt.getLong(_columnIndexOfMoonriseEpochMillis)
          }
          val _tmpMoonsetEpochMillis: Long?
          if (_stmt.isNull(_columnIndexOfMoonsetEpochMillis)) {
            _tmpMoonsetEpochMillis = null
          } else {
            _tmpMoonsetEpochMillis = _stmt.getLong(_columnIndexOfMoonsetEpochMillis)
          }
          val _tmpMoonPhaseName: String
          _tmpMoonPhaseName = _stmt.getText(_columnIndexOfMoonPhaseName)
          val _tmpMoonIlluminationPercent: Double
          _tmpMoonIlluminationPercent = _stmt.getDouble(_columnIndexOfMoonIlluminationPercent)
          val _tmpMoonAgeDays: Double
          _tmpMoonAgeDays = _stmt.getDouble(_columnIndexOfMoonAgeDays)
          val _tmpMoonPhaseAngleDeg: Double
          _tmpMoonPhaseAngleDeg = _stmt.getDouble(_columnIndexOfMoonPhaseAngleDeg)
          val _tmpIsWaxing: Boolean
          val _tmp: Int
          _tmp = _stmt.getLong(_columnIndexOfIsWaxing).toInt()
          _tmpIsWaxing = _tmp != 0
          val _tmpNextFullMoonEpochMillis: Long
          _tmpNextFullMoonEpochMillis = _stmt.getLong(_columnIndexOfNextFullMoonEpochMillis)
          val _tmpNextNewMoonEpochMillis: Long
          _tmpNextNewMoonEpochMillis = _stmt.getLong(_columnIndexOfNextNewMoonEpochMillis)
          val _tmpMoonAltitudeDeg: Double
          _tmpMoonAltitudeDeg = _stmt.getDouble(_columnIndexOfMoonAltitudeDeg)
          val _tmpMoonAzimuthDeg: Double
          _tmpMoonAzimuthDeg = _stmt.getDouble(_columnIndexOfMoonAzimuthDeg)
          val _tmpMoonDistanceKm: Double
          _tmpMoonDistanceKm = _stmt.getDouble(_columnIndexOfMoonDistanceKm)
          val _tmpMoonPhaseDateIso: String
          _tmpMoonPhaseDateIso = _stmt.getText(_columnIndexOfMoonPhaseDateIso)
          val _tmpRetrievedAtMillis: Long
          _tmpRetrievedAtMillis = _stmt.getLong(_columnIndexOfRetrievedAtMillis)
          val _tmpExpiresAtMillis: Long
          _tmpExpiresAtMillis = _stmt.getLong(_columnIndexOfExpiresAtMillis)
          val _tmpDataSource: String
          _tmpDataSource = _stmt.getText(_columnIndexOfDataSource)
          val _tmpIsExternallyRetrieved: Boolean
          val _tmp_1: Int
          _tmp_1 = _stmt.getLong(_columnIndexOfIsExternallyRetrieved).toInt()
          _tmpIsExternallyRetrieved = _tmp_1 != 0
          _item =
              DailyAstronomicalEntity(_tmpDateIso,_tmpLocationKey,_tmpCityId,_tmpLocationName,_tmpCountryName,_tmpLatitude,_tmpLongitude,_tmpElevationMeters,_tmpTimeZoneId,_tmpGregorianDateDisplay,_tmpHijriYear,_tmpHijriMonth,_tmpHijriDay,_tmpHijriDateUrdu,_tmpHijriDateEnglish,_tmpSunriseEpochMillis,_tmpSunsetEpochMillis,_tmpSolarNoonEpochMillis,_tmpDayLengthSeconds,_tmpCivilTwilightBeginEpochMillis,_tmpCivilTwilightEndEpochMillis,_tmpSolarNoonAltitudeDeg,_tmpSunriseAzimuthDeg,_tmpSunsetAzimuthDeg,_tmpMoonriseEpochMillis,_tmpMoonsetEpochMillis,_tmpMoonPhaseName,_tmpMoonIlluminationPercent,_tmpMoonAgeDays,_tmpMoonPhaseAngleDeg,_tmpIsWaxing,_tmpNextFullMoonEpochMillis,_tmpNextNewMoonEpochMillis,_tmpMoonAltitudeDeg,_tmpMoonAzimuthDeg,_tmpMoonDistanceKm,_tmpMoonPhaseDateIso,_tmpRetrievedAtMillis,_tmpExpiresAtMillis,_tmpDataSource,_tmpIsExternallyRetrieved)
          _result.add(_item)
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun getValidForecastForDate(
    dateIso: String,
    locationKey: String,
    nowMillis: Long,
  ): DailyAstronomicalEntity? {
    val _sql: String =
        "SELECT * FROM astronomical_forecasts WHERE dateIso = ? AND locationKey = ? AND expiresAtMillis > ? LIMIT 1"
    return performSuspending(__db, true, false) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindText(_argIndex, dateIso)
        _argIndex = 2
        _stmt.bindText(_argIndex, locationKey)
        _argIndex = 3
        _stmt.bindLong(_argIndex, nowMillis)
        val _columnIndexOfDateIso: Int = getColumnIndexOrThrow(_stmt, "dateIso")
        val _columnIndexOfLocationKey: Int = getColumnIndexOrThrow(_stmt, "locationKey")
        val _columnIndexOfCityId: Int = getColumnIndexOrThrow(_stmt, "cityId")
        val _columnIndexOfLocationName: Int = getColumnIndexOrThrow(_stmt, "locationName")
        val _columnIndexOfCountryName: Int = getColumnIndexOrThrow(_stmt, "countryName")
        val _columnIndexOfLatitude: Int = getColumnIndexOrThrow(_stmt, "latitude")
        val _columnIndexOfLongitude: Int = getColumnIndexOrThrow(_stmt, "longitude")
        val _columnIndexOfElevationMeters: Int = getColumnIndexOrThrow(_stmt, "elevationMeters")
        val _columnIndexOfTimeZoneId: Int = getColumnIndexOrThrow(_stmt, "timeZoneId")
        val _columnIndexOfGregorianDateDisplay: Int = getColumnIndexOrThrow(_stmt,
            "gregorianDateDisplay")
        val _columnIndexOfHijriYear: Int = getColumnIndexOrThrow(_stmt, "hijriYear")
        val _columnIndexOfHijriMonth: Int = getColumnIndexOrThrow(_stmt, "hijriMonth")
        val _columnIndexOfHijriDay: Int = getColumnIndexOrThrow(_stmt, "hijriDay")
        val _columnIndexOfHijriDateUrdu: Int = getColumnIndexOrThrow(_stmt, "hijriDateUrdu")
        val _columnIndexOfHijriDateEnglish: Int = getColumnIndexOrThrow(_stmt, "hijriDateEnglish")
        val _columnIndexOfSunriseEpochMillis: Int = getColumnIndexOrThrow(_stmt,
            "sunriseEpochMillis")
        val _columnIndexOfSunsetEpochMillis: Int = getColumnIndexOrThrow(_stmt, "sunsetEpochMillis")
        val _columnIndexOfSolarNoonEpochMillis: Int = getColumnIndexOrThrow(_stmt,
            "solarNoonEpochMillis")
        val _columnIndexOfDayLengthSeconds: Int = getColumnIndexOrThrow(_stmt, "dayLengthSeconds")
        val _columnIndexOfCivilTwilightBeginEpochMillis: Int = getColumnIndexOrThrow(_stmt,
            "civilTwilightBeginEpochMillis")
        val _columnIndexOfCivilTwilightEndEpochMillis: Int = getColumnIndexOrThrow(_stmt,
            "civilTwilightEndEpochMillis")
        val _columnIndexOfSolarNoonAltitudeDeg: Int = getColumnIndexOrThrow(_stmt,
            "solarNoonAltitudeDeg")
        val _columnIndexOfSunriseAzimuthDeg: Int = getColumnIndexOrThrow(_stmt, "sunriseAzimuthDeg")
        val _columnIndexOfSunsetAzimuthDeg: Int = getColumnIndexOrThrow(_stmt, "sunsetAzimuthDeg")
        val _columnIndexOfMoonriseEpochMillis: Int = getColumnIndexOrThrow(_stmt,
            "moonriseEpochMillis")
        val _columnIndexOfMoonsetEpochMillis: Int = getColumnIndexOrThrow(_stmt,
            "moonsetEpochMillis")
        val _columnIndexOfMoonPhaseName: Int = getColumnIndexOrThrow(_stmt, "moonPhaseName")
        val _columnIndexOfMoonIlluminationPercent: Int = getColumnIndexOrThrow(_stmt,
            "moonIlluminationPercent")
        val _columnIndexOfMoonAgeDays: Int = getColumnIndexOrThrow(_stmt, "moonAgeDays")
        val _columnIndexOfMoonPhaseAngleDeg: Int = getColumnIndexOrThrow(_stmt, "moonPhaseAngleDeg")
        val _columnIndexOfIsWaxing: Int = getColumnIndexOrThrow(_stmt, "isWaxing")
        val _columnIndexOfNextFullMoonEpochMillis: Int = getColumnIndexOrThrow(_stmt,
            "nextFullMoonEpochMillis")
        val _columnIndexOfNextNewMoonEpochMillis: Int = getColumnIndexOrThrow(_stmt,
            "nextNewMoonEpochMillis")
        val _columnIndexOfMoonAltitudeDeg: Int = getColumnIndexOrThrow(_stmt, "moonAltitudeDeg")
        val _columnIndexOfMoonAzimuthDeg: Int = getColumnIndexOrThrow(_stmt, "moonAzimuthDeg")
        val _columnIndexOfMoonDistanceKm: Int = getColumnIndexOrThrow(_stmt, "moonDistanceKm")
        val _columnIndexOfMoonPhaseDateIso: Int = getColumnIndexOrThrow(_stmt, "moonPhaseDateIso")
        val _columnIndexOfRetrievedAtMillis: Int = getColumnIndexOrThrow(_stmt, "retrievedAtMillis")
        val _columnIndexOfExpiresAtMillis: Int = getColumnIndexOrThrow(_stmt, "expiresAtMillis")
        val _columnIndexOfDataSource: Int = getColumnIndexOrThrow(_stmt, "dataSource")
        val _columnIndexOfIsExternallyRetrieved: Int = getColumnIndexOrThrow(_stmt,
            "isExternallyRetrieved")
        val _result: DailyAstronomicalEntity?
        if (_stmt.step()) {
          val _tmpDateIso: String
          _tmpDateIso = _stmt.getText(_columnIndexOfDateIso)
          val _tmpLocationKey: String
          _tmpLocationKey = _stmt.getText(_columnIndexOfLocationKey)
          val _tmpCityId: String
          _tmpCityId = _stmt.getText(_columnIndexOfCityId)
          val _tmpLocationName: String
          _tmpLocationName = _stmt.getText(_columnIndexOfLocationName)
          val _tmpCountryName: String
          _tmpCountryName = _stmt.getText(_columnIndexOfCountryName)
          val _tmpLatitude: Double
          _tmpLatitude = _stmt.getDouble(_columnIndexOfLatitude)
          val _tmpLongitude: Double
          _tmpLongitude = _stmt.getDouble(_columnIndexOfLongitude)
          val _tmpElevationMeters: Double
          _tmpElevationMeters = _stmt.getDouble(_columnIndexOfElevationMeters)
          val _tmpTimeZoneId: String
          _tmpTimeZoneId = _stmt.getText(_columnIndexOfTimeZoneId)
          val _tmpGregorianDateDisplay: String
          _tmpGregorianDateDisplay = _stmt.getText(_columnIndexOfGregorianDateDisplay)
          val _tmpHijriYear: Int
          _tmpHijriYear = _stmt.getLong(_columnIndexOfHijriYear).toInt()
          val _tmpHijriMonth: Int
          _tmpHijriMonth = _stmt.getLong(_columnIndexOfHijriMonth).toInt()
          val _tmpHijriDay: Int
          _tmpHijriDay = _stmt.getLong(_columnIndexOfHijriDay).toInt()
          val _tmpHijriDateUrdu: String
          _tmpHijriDateUrdu = _stmt.getText(_columnIndexOfHijriDateUrdu)
          val _tmpHijriDateEnglish: String
          _tmpHijriDateEnglish = _stmt.getText(_columnIndexOfHijriDateEnglish)
          val _tmpSunriseEpochMillis: Long
          _tmpSunriseEpochMillis = _stmt.getLong(_columnIndexOfSunriseEpochMillis)
          val _tmpSunsetEpochMillis: Long
          _tmpSunsetEpochMillis = _stmt.getLong(_columnIndexOfSunsetEpochMillis)
          val _tmpSolarNoonEpochMillis: Long
          _tmpSolarNoonEpochMillis = _stmt.getLong(_columnIndexOfSolarNoonEpochMillis)
          val _tmpDayLengthSeconds: Long
          _tmpDayLengthSeconds = _stmt.getLong(_columnIndexOfDayLengthSeconds)
          val _tmpCivilTwilightBeginEpochMillis: Long?
          if (_stmt.isNull(_columnIndexOfCivilTwilightBeginEpochMillis)) {
            _tmpCivilTwilightBeginEpochMillis = null
          } else {
            _tmpCivilTwilightBeginEpochMillis =
                _stmt.getLong(_columnIndexOfCivilTwilightBeginEpochMillis)
          }
          val _tmpCivilTwilightEndEpochMillis: Long?
          if (_stmt.isNull(_columnIndexOfCivilTwilightEndEpochMillis)) {
            _tmpCivilTwilightEndEpochMillis = null
          } else {
            _tmpCivilTwilightEndEpochMillis =
                _stmt.getLong(_columnIndexOfCivilTwilightEndEpochMillis)
          }
          val _tmpSolarNoonAltitudeDeg: Double
          _tmpSolarNoonAltitudeDeg = _stmt.getDouble(_columnIndexOfSolarNoonAltitudeDeg)
          val _tmpSunriseAzimuthDeg: Double
          _tmpSunriseAzimuthDeg = _stmt.getDouble(_columnIndexOfSunriseAzimuthDeg)
          val _tmpSunsetAzimuthDeg: Double
          _tmpSunsetAzimuthDeg = _stmt.getDouble(_columnIndexOfSunsetAzimuthDeg)
          val _tmpMoonriseEpochMillis: Long?
          if (_stmt.isNull(_columnIndexOfMoonriseEpochMillis)) {
            _tmpMoonriseEpochMillis = null
          } else {
            _tmpMoonriseEpochMillis = _stmt.getLong(_columnIndexOfMoonriseEpochMillis)
          }
          val _tmpMoonsetEpochMillis: Long?
          if (_stmt.isNull(_columnIndexOfMoonsetEpochMillis)) {
            _tmpMoonsetEpochMillis = null
          } else {
            _tmpMoonsetEpochMillis = _stmt.getLong(_columnIndexOfMoonsetEpochMillis)
          }
          val _tmpMoonPhaseName: String
          _tmpMoonPhaseName = _stmt.getText(_columnIndexOfMoonPhaseName)
          val _tmpMoonIlluminationPercent: Double
          _tmpMoonIlluminationPercent = _stmt.getDouble(_columnIndexOfMoonIlluminationPercent)
          val _tmpMoonAgeDays: Double
          _tmpMoonAgeDays = _stmt.getDouble(_columnIndexOfMoonAgeDays)
          val _tmpMoonPhaseAngleDeg: Double
          _tmpMoonPhaseAngleDeg = _stmt.getDouble(_columnIndexOfMoonPhaseAngleDeg)
          val _tmpIsWaxing: Boolean
          val _tmp: Int
          _tmp = _stmt.getLong(_columnIndexOfIsWaxing).toInt()
          _tmpIsWaxing = _tmp != 0
          val _tmpNextFullMoonEpochMillis: Long
          _tmpNextFullMoonEpochMillis = _stmt.getLong(_columnIndexOfNextFullMoonEpochMillis)
          val _tmpNextNewMoonEpochMillis: Long
          _tmpNextNewMoonEpochMillis = _stmt.getLong(_columnIndexOfNextNewMoonEpochMillis)
          val _tmpMoonAltitudeDeg: Double
          _tmpMoonAltitudeDeg = _stmt.getDouble(_columnIndexOfMoonAltitudeDeg)
          val _tmpMoonAzimuthDeg: Double
          _tmpMoonAzimuthDeg = _stmt.getDouble(_columnIndexOfMoonAzimuthDeg)
          val _tmpMoonDistanceKm: Double
          _tmpMoonDistanceKm = _stmt.getDouble(_columnIndexOfMoonDistanceKm)
          val _tmpMoonPhaseDateIso: String
          _tmpMoonPhaseDateIso = _stmt.getText(_columnIndexOfMoonPhaseDateIso)
          val _tmpRetrievedAtMillis: Long
          _tmpRetrievedAtMillis = _stmt.getLong(_columnIndexOfRetrievedAtMillis)
          val _tmpExpiresAtMillis: Long
          _tmpExpiresAtMillis = _stmt.getLong(_columnIndexOfExpiresAtMillis)
          val _tmpDataSource: String
          _tmpDataSource = _stmt.getText(_columnIndexOfDataSource)
          val _tmpIsExternallyRetrieved: Boolean
          val _tmp_1: Int
          _tmp_1 = _stmt.getLong(_columnIndexOfIsExternallyRetrieved).toInt()
          _tmpIsExternallyRetrieved = _tmp_1 != 0
          _result =
              DailyAstronomicalEntity(_tmpDateIso,_tmpLocationKey,_tmpCityId,_tmpLocationName,_tmpCountryName,_tmpLatitude,_tmpLongitude,_tmpElevationMeters,_tmpTimeZoneId,_tmpGregorianDateDisplay,_tmpHijriYear,_tmpHijriMonth,_tmpHijriDay,_tmpHijriDateUrdu,_tmpHijriDateEnglish,_tmpSunriseEpochMillis,_tmpSunsetEpochMillis,_tmpSolarNoonEpochMillis,_tmpDayLengthSeconds,_tmpCivilTwilightBeginEpochMillis,_tmpCivilTwilightEndEpochMillis,_tmpSolarNoonAltitudeDeg,_tmpSunriseAzimuthDeg,_tmpSunsetAzimuthDeg,_tmpMoonriseEpochMillis,_tmpMoonsetEpochMillis,_tmpMoonPhaseName,_tmpMoonIlluminationPercent,_tmpMoonAgeDays,_tmpMoonPhaseAngleDeg,_tmpIsWaxing,_tmpNextFullMoonEpochMillis,_tmpNextNewMoonEpochMillis,_tmpMoonAltitudeDeg,_tmpMoonAzimuthDeg,_tmpMoonDistanceKm,_tmpMoonPhaseDateIso,_tmpRetrievedAtMillis,_tmpExpiresAtMillis,_tmpDataSource,_tmpIsExternallyRetrieved)
        } else {
          _result = null
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun deleteExpired(minDateIso: String, nowMillis: Long) {
    val _sql: String =
        "DELETE FROM astronomical_forecasts WHERE dateIso < ? OR expiresAtMillis <= ?"
    return performSuspending(__db, false, true) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindText(_argIndex, minDateIso)
        _argIndex = 2
        _stmt.bindLong(_argIndex, nowMillis)
        _stmt.step()
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun deleteForLocation(locationKey: String) {
    val _sql: String = "DELETE FROM astronomical_forecasts WHERE locationKey = ?"
    return performSuspending(__db, false, true) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindText(_argIndex, locationKey)
        _stmt.step()
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun deleteAll() {
    val _sql: String = "DELETE FROM astronomical_forecasts"
    return performSuspending(__db, false, true) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        _stmt.step()
      } finally {
        _stmt.close()
      }
    }
  }

  public companion object {
    public fun getRequiredConverters(): List<KClass<*>> = emptyList()
  }
}
