package com.example.`data`.local

import androidx.room.InvalidationTracker
import androidx.room.RoomOpenDelegate
import androidx.room.migration.AutoMigrationSpec
import androidx.room.migration.Migration
import androidx.room.util.FtsTableInfo
import androidx.room.util.TableInfo
import androidx.room.util.dropFtsSyncTriggers
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL
import kotlin.Lazy
import kotlin.String
import kotlin.Suppress
import kotlin.collections.List
import kotlin.collections.Map
import kotlin.collections.MutableList
import kotlin.collections.MutableMap
import kotlin.collections.MutableSet
import kotlin.collections.Set
import kotlin.collections.mutableListOf
import kotlin.collections.mutableMapOf
import kotlin.collections.mutableSetOf
import kotlin.reflect.KClass
import androidx.room.util.FtsTableInfo.Companion.read as ftsTableInfoRead
import androidx.room.util.TableInfo.Companion.read as tableInfoRead

@Suppress(names = ["UNCHECKED_CAST", "DEPRECATION", "REDUNDANT_PROJECTION", "REMOVAL"])
public class ShiaAppDatabase_Impl : ShiaAppDatabase() {
  private val _astronomicalForecastDao: Lazy<AstronomicalForecastDao> = lazy {
    AstronomicalForecastDao_Impl(this)
  }

  private val _searchDao: Lazy<SearchDao> = lazy {
    SearchDao_Impl(this)
  }

  private val _smartDiscoveryDao: Lazy<SmartDiscoveryDao> = lazy {
    SmartDiscoveryDao_Impl(this)
  }

  private val _spiritualJournalDao: Lazy<SpiritualJournalDao> = lazy {
    SpiritualJournalDao_Impl(this)
  }

  protected override fun createOpenDelegate(): RoomOpenDelegate {
    val _openDelegate: RoomOpenDelegate = object : RoomOpenDelegate(6,
        "7e91a542bc8310f4d26a9c8e1f03b7a1", "9d34f7120a5c88e1b4927c0e3a61d5f8") {
      public override fun createAllTables(connection: SQLiteConnection) {
        connection.execSQL("CREATE TABLE IF NOT EXISTS `astronomical_forecasts` (`dateIso` TEXT NOT NULL, `locationKey` TEXT NOT NULL, `cityId` TEXT NOT NULL, `locationName` TEXT NOT NULL, `countryName` TEXT NOT NULL, `latitude` REAL NOT NULL, `longitude` REAL NOT NULL, `elevationMeters` REAL NOT NULL, `timeZoneId` TEXT NOT NULL, `gregorianDateDisplay` TEXT NOT NULL, `hijriYear` INTEGER NOT NULL, `hijriMonth` INTEGER NOT NULL, `hijriDay` INTEGER NOT NULL, `hijriDateUrdu` TEXT NOT NULL, `hijriDateEnglish` TEXT NOT NULL, `sunriseEpochMillis` INTEGER NOT NULL, `sunsetEpochMillis` INTEGER NOT NULL, `solarNoonEpochMillis` INTEGER NOT NULL, `dayLengthSeconds` INTEGER NOT NULL, `civilTwilightBeginEpochMillis` INTEGER, `civilTwilightEndEpochMillis` INTEGER, `solarNoonAltitudeDeg` REAL NOT NULL, `sunriseAzimuthDeg` REAL NOT NULL, `sunsetAzimuthDeg` REAL NOT NULL, `moonriseEpochMillis` INTEGER, `moonsetEpochMillis` INTEGER, `moonPhaseName` TEXT NOT NULL, `moonIlluminationPercent` REAL NOT NULL, `moonAgeDays` REAL NOT NULL, `moonPhaseAngleDeg` REAL NOT NULL, `isWaxing` INTEGER NOT NULL, `nextFullMoonEpochMillis` INTEGER NOT NULL, `nextNewMoonEpochMillis` INTEGER NOT NULL, `moonAltitudeDeg` REAL NOT NULL, `moonAzimuthDeg` REAL NOT NULL, `moonDistanceKm` REAL NOT NULL, `moonPhaseDateIso` TEXT NOT NULL, `retrievedAtMillis` INTEGER NOT NULL, `expiresAtMillis` INTEGER NOT NULL, `dataSource` TEXT NOT NULL, `isExternallyRetrieved` INTEGER NOT NULL, PRIMARY KEY(`dateIso`, `locationKey`))")
        connection.execSQL("CREATE TABLE IF NOT EXISTS `search_index` (`rowid` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `docKey` TEXT NOT NULL, `category` TEXT NOT NULL, `filterGroup` TEXT NOT NULL, `titleEn` TEXT NOT NULL, `titleAr` TEXT NOT NULL, `titleUr` TEXT NOT NULL, `bodyText` TEXT NOT NULL, `normalizedSearchText` TEXT NOT NULL, `semanticTags` TEXT NOT NULL, `referenceLabel` TEXT NOT NULL, `targetType` TEXT NOT NULL, `targetId` TEXT NOT NULL, `targetSubIndex` INTEGER NOT NULL, `targetSectionKey` TEXT NOT NULL)")
        connection.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_search_index_docKey` ON `search_index` (`docKey`)")
        connection.execSQL("CREATE INDEX IF NOT EXISTS `index_search_index_category` ON `search_index` (`category`)")
        connection.execSQL("CREATE INDEX IF NOT EXISTS `index_search_index_filterGroup` ON `search_index` (`filterGroup`)")
        connection.execSQL("CREATE VIRTUAL TABLE IF NOT EXISTS `search_index_fts` USING FTS4(`titleEn` TEXT NOT NULL, `titleAr` TEXT NOT NULL, `titleUr` TEXT NOT NULL, `bodyText` TEXT NOT NULL, `normalizedSearchText` TEXT NOT NULL, `semanticTags` TEXT NOT NULL, `referenceLabel` TEXT NOT NULL, content=`search_index`)")
        connection.execSQL("CREATE TRIGGER IF NOT EXISTS room_fts_content_sync_search_index_fts_BEFORE_UPDATE BEFORE UPDATE ON `search_index` BEGIN DELETE FROM `search_index_fts` WHERE `docid`=OLD.`rowid`; END")
        connection.execSQL("CREATE TRIGGER IF NOT EXISTS room_fts_content_sync_search_index_fts_BEFORE_DELETE BEFORE DELETE ON `search_index` BEGIN DELETE FROM `search_index_fts` WHERE `docid`=OLD.`rowid`; END")
        connection.execSQL("CREATE TRIGGER IF NOT EXISTS room_fts_content_sync_search_index_fts_AFTER_UPDATE AFTER UPDATE ON `search_index` BEGIN INSERT INTO `search_index_fts`(`docid`, `titleEn`, `titleAr`, `titleUr`, `bodyText`, `normalizedSearchText`, `semanticTags`, `referenceLabel`) VALUES (NEW.`rowid`, NEW.`titleEn`, NEW.`titleAr`, NEW.`titleUr`, NEW.`bodyText`, NEW.`normalizedSearchText`, NEW.`semanticTags`, NEW.`referenceLabel`); END")
        connection.execSQL("CREATE TRIGGER IF NOT EXISTS room_fts_content_sync_search_index_fts_AFTER_INSERT AFTER INSERT ON `search_index` BEGIN INSERT INTO `search_index_fts`(`docid`, `titleEn`, `titleAr`, `titleUr`, `bodyText`, `normalizedSearchText`, `semanticTags`, `referenceLabel`) VALUES (NEW.`rowid`, NEW.`titleEn`, NEW.`titleAr`, NEW.`titleUr`, NEW.`bodyText`, NEW.`normalizedSearchText`, NEW.`semanticTags`, NEW.`referenceLabel`); END")
        connection.execSQL("CREATE TABLE IF NOT EXISTS `search_index_meta` (`metaId` TEXT NOT NULL, `contentHash` TEXT NOT NULL, `documentCount` INTEGER NOT NULL, `indexedAtMillis` INTEGER NOT NULL, PRIMARY KEY(`metaId`))")
        connection.execSQL("CREATE TABLE IF NOT EXISTS `search_history` (`query` TEXT NOT NULL, `normalizedQuery` TEXT NOT NULL, `isFavorite` INTEGER NOT NULL, `lastSearchedAt` INTEGER NOT NULL, `hitCount` INTEGER NOT NULL, PRIMARY KEY(`query`))")
        connection.execSQL("CREATE TABLE IF NOT EXISTS `pending_search_queue` (`normalizedQuery` TEXT NOT NULL, `originalQuery` TEXT NOT NULL, `createdAtMillis` INTEGER NOT NULL, `preferredLanguage` TEXT NOT NULL, `contentType` TEXT NOT NULL, `status` TEXT NOT NULL, `retryCount` INTEGER NOT NULL, `lastAttemptMillis` INTEGER NOT NULL, `resultCount` INTEGER NOT NULL, `sourceSummary` TEXT NOT NULL, `userConfirmed` INTEGER NOT NULL, `userDismissed` INTEGER NOT NULL, `errorMessage` TEXT NOT NULL, PRIMARY KEY(`normalizedQuery`))")
        connection.execSQL("CREATE INDEX IF NOT EXISTS `index_pending_search_queue_status` ON `pending_search_queue` (`status`)")
        connection.execSQL("CREATE TABLE IF NOT EXISTS `offline_discovered_topics` (`normalizedQuery` TEXT NOT NULL, `originalQuery` TEXT NOT NULL, `displayTitleEn` TEXT NOT NULL, `displayTitleUr` TEXT NOT NULL, `displayTitleAr` TEXT NOT NULL, `sectionCategory` TEXT NOT NULL, `isDirectQuranMention` INTEGER NOT NULL, `mentionNoteEn` TEXT NOT NULL, `mentionNoteUr` TEXT NOT NULL, `contextSummaryEn` TEXT NOT NULL, `contextSummaryUr` TEXT NOT NULL, `tafseerNotes` TEXT NOT NULL, `verifiedReferencesJson` TEXT NOT NULL, `relatedTopicsCsv` TEXT NOT NULL, `sourcesUsed` TEXT NOT NULL, `downloadedAtMillis` INTEGER NOT NULL, `userConfirmed` INTEGER NOT NULL, `needsReview` INTEGER NOT NULL, PRIMARY KEY(`normalizedQuery`))")
        connection.execSQL("CREATE TABLE IF NOT EXISTS `journal_diary_entries` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `title` TEXT NOT NULL, `content` TEXT NOT NULL, `moodKey` TEXT NOT NULL, `dateIso` TEXT NOT NULL, `createdAtMillis` INTEGER NOT NULL, `updatedAtMillis` INTEGER NOT NULL)")
        connection.execSQL("CREATE INDEX IF NOT EXISTS `index_journal_diary_entries_dateIso` ON `journal_diary_entries` (`dateIso`)")
        connection.execSQL("CREATE INDEX IF NOT EXISTS `index_journal_diary_entries_createdAtMillis` ON `journal_diary_entries` (`createdAtMillis`)")
        connection.execSQL("CREATE TABLE IF NOT EXISTS `personal_duas` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `title` TEXT NOT NULL, `arabicText` TEXT NOT NULL, `personalText` TEXT NOT NULL, `category` TEXT NOT NULL, `isFavorite` INTEGER NOT NULL, `createdAtMillis` INTEGER NOT NULL, `updatedAtMillis` INTEGER NOT NULL)")
        connection.execSQL("CREATE INDEX IF NOT EXISTS `index_personal_duas_updatedAtMillis` ON `personal_duas` (`updatedAtMillis`)")
        connection.execSQL("CREATE TABLE IF NOT EXISTS `daily_prayer_tracker` (`dateIso` TEXT NOT NULL, `fajrCompleted` INTEGER NOT NULL, `dhuhrCompleted` INTEGER NOT NULL, `asrCompleted` INTEGER NOT NULL, `maghribCompleted` INTEGER NOT NULL, `ishaCompleted` INTEGER NOT NULL, `updatedAtMillis` INTEGER NOT NULL, PRIMARY KEY(`dateIso`))")
        connection.execSQL("CREATE TABLE IF NOT EXISTS `quran_reading_logs` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `dateIso` TEXT NOT NULL, `surahNumber` INTEGER NOT NULL, `surahName` TEXT NOT NULL, `startAyah` INTEGER NOT NULL, `endAyah` INTEGER NOT NULL, `versesReadCount` INTEGER NOT NULL, `notes` TEXT NOT NULL, `createdAtMillis` INTEGER NOT NULL)")
        connection.execSQL("CREATE INDEX IF NOT EXISTS `index_quran_reading_logs_dateIso` ON `quran_reading_logs` (`dateIso`)")
        connection.execSQL("CREATE TABLE IF NOT EXISTS `daily_mood_logs` (`dateIso` TEXT NOT NULL, `moodKey` TEXT NOT NULL, `note` TEXT NOT NULL, `updatedAtMillis` INTEGER NOT NULL, PRIMARY KEY(`dateIso`))")
        connection.execSQL("CREATE TABLE IF NOT EXISTS `daily_good_deeds` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `dateIso` TEXT NOT NULL, `title` TEXT NOT NULL, `details` TEXT NOT NULL, `createdAtMillis` INTEGER NOT NULL, `updatedAtMillis` INTEGER NOT NULL)")
        connection.execSQL("CREATE INDEX IF NOT EXISTS `index_daily_good_deeds_dateIso` ON `daily_good_deeds` (`dateIso`)")
        connection.execSQL("CREATE TABLE IF NOT EXISTS room_master_table (id INTEGER PRIMARY KEY,identity_hash TEXT)")
        connection.execSQL("INSERT OR REPLACE INTO room_master_table (id,identity_hash) VALUES(42, '7e91a542bc8310f4d26a9c8e1f03b7a1')")
      }

      public override fun dropAllTables(connection: SQLiteConnection) {
        connection.execSQL("DROP TABLE IF EXISTS `astronomical_forecasts`")
        connection.execSQL("DROP TABLE IF EXISTS `search_index`")
        connection.execSQL("DROP TABLE IF EXISTS `search_index_fts`")
        connection.execSQL("DROP TABLE IF EXISTS `search_index_meta`")
        connection.execSQL("DROP TABLE IF EXISTS `search_history`")
        connection.execSQL("DROP TABLE IF EXISTS `pending_search_queue`")
        connection.execSQL("DROP TABLE IF EXISTS `offline_discovered_topics`")
        connection.execSQL("DROP TABLE IF EXISTS `journal_diary_entries`")
        connection.execSQL("DROP TABLE IF EXISTS `personal_duas`")
        connection.execSQL("DROP TABLE IF EXISTS `daily_prayer_tracker`")
        connection.execSQL("DROP TABLE IF EXISTS `quran_reading_logs`")
        connection.execSQL("DROP TABLE IF EXISTS `daily_mood_logs`")
        connection.execSQL("DROP TABLE IF EXISTS `daily_good_deeds`")
      }

      public override fun onCreate(connection: SQLiteConnection) {
      }

      public override fun onOpen(connection: SQLiteConnection) {
        internalInitInvalidationTracker(connection)
      }

      public override fun onPreMigrate(connection: SQLiteConnection) {
        dropFtsSyncTriggers(connection)
      }

      public override fun onPostMigrate(connection: SQLiteConnection) {
        connection.execSQL("CREATE TRIGGER IF NOT EXISTS room_fts_content_sync_search_index_fts_BEFORE_UPDATE BEFORE UPDATE ON `search_index` BEGIN DELETE FROM `search_index_fts` WHERE `docid`=OLD.`rowid`; END")
        connection.execSQL("CREATE TRIGGER IF NOT EXISTS room_fts_content_sync_search_index_fts_BEFORE_DELETE BEFORE DELETE ON `search_index` BEGIN DELETE FROM `search_index_fts` WHERE `docid`=OLD.`rowid`; END")
        connection.execSQL("CREATE TRIGGER IF NOT EXISTS room_fts_content_sync_search_index_fts_AFTER_UPDATE AFTER UPDATE ON `search_index` BEGIN INSERT INTO `search_index_fts`(`docid`, `titleEn`, `titleAr`, `titleUr`, `bodyText`, `normalizedSearchText`, `semanticTags`, `referenceLabel`) VALUES (NEW.`rowid`, NEW.`titleEn`, NEW.`titleAr`, NEW.`titleUr`, NEW.`bodyText`, NEW.`normalizedSearchText`, NEW.`semanticTags`, NEW.`referenceLabel`); END")
        connection.execSQL("CREATE TRIGGER IF NOT EXISTS room_fts_content_sync_search_index_fts_AFTER_INSERT AFTER INSERT ON `search_index` BEGIN INSERT INTO `search_index_fts`(`docid`, `titleEn`, `titleAr`, `titleUr`, `bodyText`, `normalizedSearchText`, `semanticTags`, `referenceLabel`) VALUES (NEW.`rowid`, NEW.`titleEn`, NEW.`titleAr`, NEW.`titleUr`, NEW.`bodyText`, NEW.`normalizedSearchText`, NEW.`semanticTags`, NEW.`referenceLabel`); END")
      }

      public override fun onValidateSchema(connection: SQLiteConnection):
          RoomOpenDelegate.ValidationResult {
        val _columnsAstronomicalForecasts: MutableMap<String, TableInfo.Column> = mutableMapOf()
        _columnsAstronomicalForecasts.put("dateIso", TableInfo.Column("dateIso", "TEXT", true, 1,
            null, TableInfo.CREATED_FROM_ENTITY))
        _columnsAstronomicalForecasts.put("locationKey", TableInfo.Column("locationKey", "TEXT",
            true, 2, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsAstronomicalForecasts.put("cityId", TableInfo.Column("cityId", "TEXT", true, 0,
            null, TableInfo.CREATED_FROM_ENTITY))
        _columnsAstronomicalForecasts.put("locationName", TableInfo.Column("locationName", "TEXT",
            true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsAstronomicalForecasts.put("countryName", TableInfo.Column("countryName", "TEXT",
            true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsAstronomicalForecasts.put("latitude", TableInfo.Column("latitude", "REAL", true, 0,
            null, TableInfo.CREATED_FROM_ENTITY))
        _columnsAstronomicalForecasts.put("longitude", TableInfo.Column("longitude", "REAL", true,
            0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsAstronomicalForecasts.put("elevationMeters", TableInfo.Column("elevationMeters",
            "REAL", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsAstronomicalForecasts.put("timeZoneId", TableInfo.Column("timeZoneId", "TEXT", true,
            0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsAstronomicalForecasts.put("gregorianDateDisplay",
            TableInfo.Column("gregorianDateDisplay", "TEXT", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsAstronomicalForecasts.put("hijriYear", TableInfo.Column("hijriYear", "INTEGER",
            true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsAstronomicalForecasts.put("hijriMonth", TableInfo.Column("hijriMonth", "INTEGER",
            true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsAstronomicalForecasts.put("hijriDay", TableInfo.Column("hijriDay", "INTEGER", true,
            0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsAstronomicalForecasts.put("hijriDateUrdu", TableInfo.Column("hijriDateUrdu", "TEXT",
            true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsAstronomicalForecasts.put("hijriDateEnglish", TableInfo.Column("hijriDateEnglish",
            "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsAstronomicalForecasts.put("sunriseEpochMillis",
            TableInfo.Column("sunriseEpochMillis", "INTEGER", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsAstronomicalForecasts.put("sunsetEpochMillis", TableInfo.Column("sunsetEpochMillis",
            "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsAstronomicalForecasts.put("solarNoonEpochMillis",
            TableInfo.Column("solarNoonEpochMillis", "INTEGER", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsAstronomicalForecasts.put("dayLengthSeconds", TableInfo.Column("dayLengthSeconds",
            "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsAstronomicalForecasts.put("civilTwilightBeginEpochMillis",
            TableInfo.Column("civilTwilightBeginEpochMillis", "INTEGER", false, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsAstronomicalForecasts.put("civilTwilightEndEpochMillis",
            TableInfo.Column("civilTwilightEndEpochMillis", "INTEGER", false, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsAstronomicalForecasts.put("solarNoonAltitudeDeg",
            TableInfo.Column("solarNoonAltitudeDeg", "REAL", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsAstronomicalForecasts.put("sunriseAzimuthDeg", TableInfo.Column("sunriseAzimuthDeg",
            "REAL", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsAstronomicalForecasts.put("sunsetAzimuthDeg", TableInfo.Column("sunsetAzimuthDeg",
            "REAL", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsAstronomicalForecasts.put("moonriseEpochMillis",
            TableInfo.Column("moonriseEpochMillis", "INTEGER", false, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsAstronomicalForecasts.put("moonsetEpochMillis",
            TableInfo.Column("moonsetEpochMillis", "INTEGER", false, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsAstronomicalForecasts.put("moonPhaseName", TableInfo.Column("moonPhaseName", "TEXT",
            true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsAstronomicalForecasts.put("moonIlluminationPercent",
            TableInfo.Column("moonIlluminationPercent", "REAL", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsAstronomicalForecasts.put("moonAgeDays", TableInfo.Column("moonAgeDays", "REAL",
            true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsAstronomicalForecasts.put("moonPhaseAngleDeg", TableInfo.Column("moonPhaseAngleDeg",
            "REAL", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsAstronomicalForecasts.put("isWaxing", TableInfo.Column("isWaxing", "INTEGER", true,
            0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsAstronomicalForecasts.put("nextFullMoonEpochMillis",
            TableInfo.Column("nextFullMoonEpochMillis", "INTEGER", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsAstronomicalForecasts.put("nextNewMoonEpochMillis",
            TableInfo.Column("nextNewMoonEpochMillis", "INTEGER", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsAstronomicalForecasts.put("moonAltitudeDeg", TableInfo.Column("moonAltitudeDeg",
            "REAL", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsAstronomicalForecasts.put("moonAzimuthDeg", TableInfo.Column("moonAzimuthDeg",
            "REAL", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsAstronomicalForecasts.put("moonDistanceKm", TableInfo.Column("moonDistanceKm",
            "REAL", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsAstronomicalForecasts.put("moonPhaseDateIso", TableInfo.Column("moonPhaseDateIso",
            "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsAstronomicalForecasts.put("retrievedAtMillis", TableInfo.Column("retrievedAtMillis",
            "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsAstronomicalForecasts.put("expiresAtMillis", TableInfo.Column("expiresAtMillis",
            "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsAstronomicalForecasts.put("dataSource", TableInfo.Column("dataSource", "TEXT", true,
            0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsAstronomicalForecasts.put("isExternallyRetrieved",
            TableInfo.Column("isExternallyRetrieved", "INTEGER", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        val _foreignKeysAstronomicalForecasts: MutableSet<TableInfo.ForeignKey> = mutableSetOf()
        val _indicesAstronomicalForecasts: MutableSet<TableInfo.Index> = mutableSetOf()
        val _infoAstronomicalForecasts: TableInfo = TableInfo("astronomical_forecasts",
            _columnsAstronomicalForecasts, _foreignKeysAstronomicalForecasts,
            _indicesAstronomicalForecasts)
        val _existingAstronomicalForecasts: TableInfo = tableInfoRead(connection,
            "astronomical_forecasts")
        if (!_infoAstronomicalForecasts.equals(_existingAstronomicalForecasts)) {
          return RoomOpenDelegate.ValidationResult(false, """
              |astronomical_forecasts(com.example.data.local.DailyAstronomicalEntity).
              | Expected:
              |""".trimMargin() + _infoAstronomicalForecasts + """
              |
              | Found:
              |""".trimMargin() + _existingAstronomicalForecasts)
        }
        val _columnsSearchIndex: MutableMap<String, TableInfo.Column> = mutableMapOf()
        _columnsSearchIndex.put("rowid", TableInfo.Column("rowid", "INTEGER", true, 1, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsSearchIndex.put("docKey", TableInfo.Column("docKey", "TEXT", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsSearchIndex.put("category", TableInfo.Column("category", "TEXT", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsSearchIndex.put("filterGroup", TableInfo.Column("filterGroup", "TEXT", true, 0,
            null, TableInfo.CREATED_FROM_ENTITY))
        _columnsSearchIndex.put("titleEn", TableInfo.Column("titleEn", "TEXT", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsSearchIndex.put("titleAr", TableInfo.Column("titleAr", "TEXT", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsSearchIndex.put("titleUr", TableInfo.Column("titleUr", "TEXT", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsSearchIndex.put("bodyText", TableInfo.Column("bodyText", "TEXT", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsSearchIndex.put("normalizedSearchText", TableInfo.Column("normalizedSearchText",
            "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsSearchIndex.put("semanticTags", TableInfo.Column("semanticTags", "TEXT", true, 0,
            null, TableInfo.CREATED_FROM_ENTITY))
        _columnsSearchIndex.put("referenceLabel", TableInfo.Column("referenceLabel", "TEXT", true,
            0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsSearchIndex.put("targetType", TableInfo.Column("targetType", "TEXT", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsSearchIndex.put("targetId", TableInfo.Column("targetId", "TEXT", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsSearchIndex.put("targetSubIndex", TableInfo.Column("targetSubIndex", "INTEGER",
            true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsSearchIndex.put("targetSectionKey", TableInfo.Column("targetSectionKey", "TEXT",
            true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        val _foreignKeysSearchIndex: MutableSet<TableInfo.ForeignKey> = mutableSetOf()
        val _indicesSearchIndex: MutableSet<TableInfo.Index> = mutableSetOf()
        _indicesSearchIndex.add(TableInfo.Index("index_search_index_docKey", true, listOf("docKey"),
            listOf("ASC")))
        _indicesSearchIndex.add(TableInfo.Index("index_search_index_category", false,
            listOf("category"), listOf("ASC")))
        _indicesSearchIndex.add(TableInfo.Index("index_search_index_filterGroup", false,
            listOf("filterGroup"), listOf("ASC")))
        val _infoSearchIndex: TableInfo = TableInfo("search_index", _columnsSearchIndex,
            _foreignKeysSearchIndex, _indicesSearchIndex)
        val _existingSearchIndex: TableInfo = tableInfoRead(connection, "search_index")
        if (!_infoSearchIndex.equals(_existingSearchIndex)) {
          return RoomOpenDelegate.ValidationResult(false, """
              |search_index(com.example.data.local.SearchIndexEntity).
              | Expected:
              |""".trimMargin() + _infoSearchIndex + """
              |
              | Found:
              |""".trimMargin() + _existingSearchIndex)
        }
        val _columnsSearchIndexFts: MutableSet<String> = mutableSetOf()
        _columnsSearchIndexFts.add("titleEn")
        _columnsSearchIndexFts.add("titleAr")
        _columnsSearchIndexFts.add("titleUr")
        _columnsSearchIndexFts.add("bodyText")
        _columnsSearchIndexFts.add("normalizedSearchText")
        _columnsSearchIndexFts.add("semanticTags")
        _columnsSearchIndexFts.add("referenceLabel")
        val _infoSearchIndexFts: FtsTableInfo = FtsTableInfo("search_index_fts",
            _columnsSearchIndexFts,
            "CREATE VIRTUAL TABLE IF NOT EXISTS `search_index_fts` USING FTS4(`titleEn` TEXT NOT NULL, `titleAr` TEXT NOT NULL, `titleUr` TEXT NOT NULL, `bodyText` TEXT NOT NULL, `normalizedSearchText` TEXT NOT NULL, `semanticTags` TEXT NOT NULL, `referenceLabel` TEXT NOT NULL, content=`search_index`)")
        val _existingSearchIndexFts: FtsTableInfo = ftsTableInfoRead(connection, "search_index_fts")
        if (!_infoSearchIndexFts.equals(_existingSearchIndexFts)) {
          return RoomOpenDelegate.ValidationResult(false, """
              |search_index_fts(com.example.data.local.SearchIndexFtsEntity).
              | Expected:
              |""".trimMargin() + _infoSearchIndexFts + """
              |
              | Found:
              |""".trimMargin() + _existingSearchIndexFts)
        }
        val _columnsSearchIndexMeta: MutableMap<String, TableInfo.Column> = mutableMapOf()
        _columnsSearchIndexMeta.put("metaId", TableInfo.Column("metaId", "TEXT", true, 1, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsSearchIndexMeta.put("contentHash", TableInfo.Column("contentHash", "TEXT", true, 0,
            null, TableInfo.CREATED_FROM_ENTITY))
        _columnsSearchIndexMeta.put("documentCount", TableInfo.Column("documentCount", "INTEGER",
            true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsSearchIndexMeta.put("indexedAtMillis", TableInfo.Column("indexedAtMillis",
            "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        val _foreignKeysSearchIndexMeta: MutableSet<TableInfo.ForeignKey> = mutableSetOf()
        val _indicesSearchIndexMeta: MutableSet<TableInfo.Index> = mutableSetOf()
        val _infoSearchIndexMeta: TableInfo = TableInfo("search_index_meta",
            _columnsSearchIndexMeta, _foreignKeysSearchIndexMeta, _indicesSearchIndexMeta)
        val _existingSearchIndexMeta: TableInfo = tableInfoRead(connection, "search_index_meta")
        if (!_infoSearchIndexMeta.equals(_existingSearchIndexMeta)) {
          return RoomOpenDelegate.ValidationResult(false, """
              |search_index_meta(com.example.data.local.SearchIndexMetaEntity).
              | Expected:
              |""".trimMargin() + _infoSearchIndexMeta + """
              |
              | Found:
              |""".trimMargin() + _existingSearchIndexMeta)
        }
        val _columnsSearchHistory: MutableMap<String, TableInfo.Column> = mutableMapOf()
        _columnsSearchHistory.put("query", TableInfo.Column("query", "TEXT", true, 1, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsSearchHistory.put("normalizedQuery", TableInfo.Column("normalizedQuery", "TEXT",
            true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsSearchHistory.put("isFavorite", TableInfo.Column("isFavorite", "INTEGER", true, 0,
            null, TableInfo.CREATED_FROM_ENTITY))
        _columnsSearchHistory.put("lastSearchedAt", TableInfo.Column("lastSearchedAt", "INTEGER",
            true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsSearchHistory.put("hitCount", TableInfo.Column("hitCount", "INTEGER", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        val _foreignKeysSearchHistory: MutableSet<TableInfo.ForeignKey> = mutableSetOf()
        val _indicesSearchHistory: MutableSet<TableInfo.Index> = mutableSetOf()
        val _infoSearchHistory: TableInfo = TableInfo("search_history", _columnsSearchHistory,
            _foreignKeysSearchHistory, _indicesSearchHistory)
        val _existingSearchHistory: TableInfo = tableInfoRead(connection, "search_history")
        if (!_infoSearchHistory.equals(_existingSearchHistory)) {
          return RoomOpenDelegate.ValidationResult(false, """
              |search_history(com.example.data.local.SearchHistoryEntity).
              | Expected:
              |""".trimMargin() + _infoSearchHistory + """
              |
              | Found:
              |""".trimMargin() + _existingSearchHistory)
        }
        val _columnsPendingSearchQueue: MutableMap<String, TableInfo.Column> = mutableMapOf()
        _columnsPendingSearchQueue.put("normalizedQuery", TableInfo.Column("normalizedQuery",
            "TEXT", true, 1, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsPendingSearchQueue.put("originalQuery", TableInfo.Column("originalQuery", "TEXT",
            true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsPendingSearchQueue.put("createdAtMillis", TableInfo.Column("createdAtMillis",
            "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsPendingSearchQueue.put("preferredLanguage", TableInfo.Column("preferredLanguage",
            "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsPendingSearchQueue.put("contentType", TableInfo.Column("contentType", "TEXT", true,
            0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsPendingSearchQueue.put("status", TableInfo.Column("status", "TEXT", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsPendingSearchQueue.put("retryCount", TableInfo.Column("retryCount", "INTEGER", true,
            0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsPendingSearchQueue.put("lastAttemptMillis", TableInfo.Column("lastAttemptMillis",
            "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsPendingSearchQueue.put("resultCount", TableInfo.Column("resultCount", "INTEGER",
            true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsPendingSearchQueue.put("sourceSummary", TableInfo.Column("sourceSummary", "TEXT",
            true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsPendingSearchQueue.put("userConfirmed", TableInfo.Column("userConfirmed", "INTEGER",
            true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsPendingSearchQueue.put("userDismissed", TableInfo.Column("userDismissed", "INTEGER",
            true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsPendingSearchQueue.put("errorMessage", TableInfo.Column("errorMessage", "TEXT",
            true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        val _foreignKeysPendingSearchQueue: MutableSet<TableInfo.ForeignKey> = mutableSetOf()
        val _indicesPendingSearchQueue: MutableSet<TableInfo.Index> = mutableSetOf()
        _indicesPendingSearchQueue.add(TableInfo.Index("index_pending_search_queue_status", false,
            listOf("status"), listOf("ASC")))
        val _infoPendingSearchQueue: TableInfo = TableInfo("pending_search_queue",
            _columnsPendingSearchQueue, _foreignKeysPendingSearchQueue, _indicesPendingSearchQueue)
        val _existingPendingSearchQueue: TableInfo = tableInfoRead(connection,
            "pending_search_queue")
        if (!_infoPendingSearchQueue.equals(_existingPendingSearchQueue)) {
          return RoomOpenDelegate.ValidationResult(false, """
              |pending_search_queue(com.example.data.local.PendingSearchEntity).
              | Expected:
              |""".trimMargin() + _infoPendingSearchQueue + """
              |
              | Found:
              |""".trimMargin() + _existingPendingSearchQueue)
        }
        val _columnsOfflineDiscoveredTopics: MutableMap<String, TableInfo.Column> = mutableMapOf()
        _columnsOfflineDiscoveredTopics.put("normalizedQuery", TableInfo.Column("normalizedQuery",
            "TEXT", true, 1, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsOfflineDiscoveredTopics.put("originalQuery", TableInfo.Column("originalQuery",
            "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsOfflineDiscoveredTopics.put("displayTitleEn", TableInfo.Column("displayTitleEn",
            "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsOfflineDiscoveredTopics.put("displayTitleUr", TableInfo.Column("displayTitleUr",
            "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsOfflineDiscoveredTopics.put("displayTitleAr", TableInfo.Column("displayTitleAr",
            "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsOfflineDiscoveredTopics.put("sectionCategory", TableInfo.Column("sectionCategory",
            "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsOfflineDiscoveredTopics.put("isDirectQuranMention",
            TableInfo.Column("isDirectQuranMention", "INTEGER", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsOfflineDiscoveredTopics.put("mentionNoteEn", TableInfo.Column("mentionNoteEn",
            "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsOfflineDiscoveredTopics.put("mentionNoteUr", TableInfo.Column("mentionNoteUr",
            "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsOfflineDiscoveredTopics.put("contextSummaryEn", TableInfo.Column("contextSummaryEn",
            "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsOfflineDiscoveredTopics.put("contextSummaryUr", TableInfo.Column("contextSummaryUr",
            "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsOfflineDiscoveredTopics.put("tafseerNotes", TableInfo.Column("tafseerNotes", "TEXT",
            true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsOfflineDiscoveredTopics.put("verifiedReferencesJson",
            TableInfo.Column("verifiedReferencesJson", "TEXT", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsOfflineDiscoveredTopics.put("relatedTopicsCsv", TableInfo.Column("relatedTopicsCsv",
            "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsOfflineDiscoveredTopics.put("sourcesUsed", TableInfo.Column("sourcesUsed", "TEXT",
            true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsOfflineDiscoveredTopics.put("downloadedAtMillis",
            TableInfo.Column("downloadedAtMillis", "INTEGER", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsOfflineDiscoveredTopics.put("userConfirmed", TableInfo.Column("userConfirmed",
            "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsOfflineDiscoveredTopics.put("needsReview", TableInfo.Column("needsReview",
            "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        val _foreignKeysOfflineDiscoveredTopics: MutableSet<TableInfo.ForeignKey> = mutableSetOf()
        val _indicesOfflineDiscoveredTopics: MutableSet<TableInfo.Index> = mutableSetOf()
        val _infoOfflineDiscoveredTopics: TableInfo = TableInfo("offline_discovered_topics",
            _columnsOfflineDiscoveredTopics, _foreignKeysOfflineDiscoveredTopics,
            _indicesOfflineDiscoveredTopics)
        val _existingOfflineDiscoveredTopics: TableInfo = tableInfoRead(connection,
            "offline_discovered_topics")
        if (!_infoOfflineDiscoveredTopics.equals(_existingOfflineDiscoveredTopics)) {
          return RoomOpenDelegate.ValidationResult(false, """
              |offline_discovered_topics(com.example.data.local.OfflineDiscoveredTopicEntity).
              | Expected:
              |""".trimMargin() + _infoOfflineDiscoveredTopics + """
              |
              | Found:
              |""".trimMargin() + _existingOfflineDiscoveredTopics)
        }
        return RoomOpenDelegate.ValidationResult(true, null)
      }
    }
    return _openDelegate
  }

  protected override fun createInvalidationTracker(): InvalidationTracker {
    val _shadowTablesMap: MutableMap<String, String> = mutableMapOf()
    _shadowTablesMap.put("search_index_fts", "search_index")
    val _viewTables: MutableMap<String, Set<String>> = mutableMapOf()
    return InvalidationTracker(
        this,
        _shadowTablesMap,
        _viewTables,
        "astronomical_forecasts",
        "search_index",
        "search_index_fts",
        "search_index_meta",
        "search_history",
        "pending_search_queue",
        "offline_discovered_topics",
        "journal_diary_entries",
        "personal_duas",
        "daily_prayer_tracker",
        "quran_reading_logs",
        "daily_mood_logs",
        "daily_good_deeds"
    )
  }

  public override fun clearAllTables() {
    super.performClear(
        false,
        "astronomical_forecasts",
        "search_index",
        "search_index_fts",
        "search_index_meta",
        "search_history",
        "pending_search_queue",
        "offline_discovered_topics",
        "journal_diary_entries",
        "personal_duas",
        "daily_prayer_tracker",
        "quran_reading_logs",
        "daily_mood_logs",
        "daily_good_deeds"
    )
  }

  protected override fun getRequiredTypeConverterClasses(): Map<KClass<*>, List<KClass<*>>> {
    val _typeConvertersMap: MutableMap<KClass<*>, List<KClass<*>>> = mutableMapOf()
    _typeConvertersMap.put(AstronomicalForecastDao::class,
        AstronomicalForecastDao_Impl.getRequiredConverters())
    _typeConvertersMap.put(SearchDao::class, SearchDao_Impl.getRequiredConverters())
    _typeConvertersMap.put(SmartDiscoveryDao::class, SmartDiscoveryDao_Impl.getRequiredConverters())
    _typeConvertersMap.put(SpiritualJournalDao::class,
        SpiritualJournalDao_Impl.getRequiredConverters())
    return _typeConvertersMap
  }

  public override fun getRequiredAutoMigrationSpecClasses(): Set<KClass<out AutoMigrationSpec>> {
    val _autoMigrationSpecsSet: MutableSet<KClass<out AutoMigrationSpec>> = mutableSetOf()
    return _autoMigrationSpecsSet
  }

  public override
      fun createAutoMigrations(autoMigrationSpecs: Map<KClass<out AutoMigrationSpec>, AutoMigrationSpec>):
      List<Migration> {
    val _autoMigrations: MutableList<Migration> = mutableListOf()
    return _autoMigrations
  }

  public override fun astronomicalForecastDao(): AstronomicalForecastDao =
      _astronomicalForecastDao.value

  public override fun searchDao(): SearchDao = _searchDao.value

  public override fun smartDiscoveryDao(): SmartDiscoveryDao = _smartDiscoveryDao.value

  public override fun spiritualJournalDao(): SpiritualJournalDao = _spiritualJournalDao.value
}
