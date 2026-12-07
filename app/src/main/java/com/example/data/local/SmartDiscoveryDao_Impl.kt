package com.example.`data`.local

import androidx.room.EntityInsertAdapter
import androidx.room.RoomDatabase
import androidx.room.coroutines.createFlow
import androidx.room.util.getColumnIndexOrThrow
import androidx.room.util.performSuspending
import androidx.sqlite.SQLiteStatement
import kotlin.Boolean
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
public class SmartDiscoveryDao_Impl(
  __db: RoomDatabase,
) : SmartDiscoveryDao {
  private val __db: RoomDatabase

  private val __insertAdapterOfPendingSearchEntity: EntityInsertAdapter<PendingSearchEntity>

  private val __insertAdapterOfOfflineDiscoveredTopicEntity:
      EntityInsertAdapter<OfflineDiscoveredTopicEntity>
  init {
    this.__db = __db
    this.__insertAdapterOfPendingSearchEntity = object : EntityInsertAdapter<PendingSearchEntity>()
        {
      protected override fun createQuery(): String =
          "INSERT OR REPLACE INTO `pending_search_queue` (`normalizedQuery`,`originalQuery`,`createdAtMillis`,`preferredLanguage`,`contentType`,`status`,`retryCount`,`lastAttemptMillis`,`resultCount`,`sourceSummary`,`userConfirmed`,`userDismissed`,`errorMessage`) VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?)"

      protected override fun bind(statement: SQLiteStatement, entity: PendingSearchEntity) {
        statement.bindText(1, entity.normalizedQuery)
        statement.bindText(2, entity.originalQuery)
        statement.bindLong(3, entity.createdAtMillis)
        statement.bindText(4, entity.preferredLanguage)
        statement.bindText(5, entity.contentType)
        statement.bindText(6, entity.status)
        statement.bindLong(7, entity.retryCount.toLong())
        statement.bindLong(8, entity.lastAttemptMillis)
        statement.bindLong(9, entity.resultCount.toLong())
        statement.bindText(10, entity.sourceSummary)
        val _tmp: Int = if (entity.userConfirmed) 1 else 0
        statement.bindLong(11, _tmp.toLong())
        val _tmp_1: Int = if (entity.userDismissed) 1 else 0
        statement.bindLong(12, _tmp_1.toLong())
        statement.bindText(13, entity.errorMessage)
      }
    }
    this.__insertAdapterOfOfflineDiscoveredTopicEntity = object :
        EntityInsertAdapter<OfflineDiscoveredTopicEntity>() {
      protected override fun createQuery(): String =
          "INSERT OR REPLACE INTO `offline_discovered_topics` (`normalizedQuery`,`originalQuery`,`displayTitleEn`,`displayTitleUr`,`displayTitleAr`,`sectionCategory`,`isDirectQuranMention`,`mentionNoteEn`,`mentionNoteUr`,`contextSummaryEn`,`contextSummaryUr`,`tafseerNotes`,`verifiedReferencesJson`,`relatedTopicsCsv`,`sourcesUsed`,`downloadedAtMillis`,`userConfirmed`,`needsReview`) VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)"

      protected override fun bind(statement: SQLiteStatement,
          entity: OfflineDiscoveredTopicEntity) {
        statement.bindText(1, entity.normalizedQuery)
        statement.bindText(2, entity.originalQuery)
        statement.bindText(3, entity.displayTitleEn)
        statement.bindText(4, entity.displayTitleUr)
        statement.bindText(5, entity.displayTitleAr)
        statement.bindText(6, entity.sectionCategory)
        val _tmp: Int = if (entity.isDirectQuranMention) 1 else 0
        statement.bindLong(7, _tmp.toLong())
        statement.bindText(8, entity.mentionNoteEn)
        statement.bindText(9, entity.mentionNoteUr)
        statement.bindText(10, entity.contextSummaryEn)
        statement.bindText(11, entity.contextSummaryUr)
        statement.bindText(12, entity.tafseerNotes)
        statement.bindText(13, entity.verifiedReferencesJson)
        statement.bindText(14, entity.relatedTopicsCsv)
        statement.bindText(15, entity.sourcesUsed)
        statement.bindLong(16, entity.downloadedAtMillis)
        val _tmp_1: Int = if (entity.userConfirmed) 1 else 0
        statement.bindLong(17, _tmp_1.toLong())
        val _tmp_2: Int = if (entity.needsReview) 1 else 0
        statement.bindLong(18, _tmp_2.toLong())
      }
    }
  }

  public override suspend fun upsertPendingSearch(item: PendingSearchEntity): Unit =
      performSuspending(__db, false, true) { _connection ->
    __insertAdapterOfPendingSearchEntity.insert(_connection, item)
  }

  public override suspend fun upsertDiscoveredTopic(topic: OfflineDiscoveredTopicEntity): Unit =
      performSuspending(__db, false, true) { _connection ->
    __insertAdapterOfOfflineDiscoveredTopicEntity.insert(_connection, topic)
  }

  public override fun observePendingQueue(): Flow<List<PendingSearchEntity>> {
    val _sql: String = "SELECT * FROM pending_search_queue ORDER BY createdAtMillis DESC"
    return createFlow(__db, false, arrayOf("pending_search_queue")) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        val _columnIndexOfNormalizedQuery: Int = getColumnIndexOrThrow(_stmt, "normalizedQuery")
        val _columnIndexOfOriginalQuery: Int = getColumnIndexOrThrow(_stmt, "originalQuery")
        val _columnIndexOfCreatedAtMillis: Int = getColumnIndexOrThrow(_stmt, "createdAtMillis")
        val _columnIndexOfPreferredLanguage: Int = getColumnIndexOrThrow(_stmt, "preferredLanguage")
        val _columnIndexOfContentType: Int = getColumnIndexOrThrow(_stmt, "contentType")
        val _columnIndexOfStatus: Int = getColumnIndexOrThrow(_stmt, "status")
        val _columnIndexOfRetryCount: Int = getColumnIndexOrThrow(_stmt, "retryCount")
        val _columnIndexOfLastAttemptMillis: Int = getColumnIndexOrThrow(_stmt, "lastAttemptMillis")
        val _columnIndexOfResultCount: Int = getColumnIndexOrThrow(_stmt, "resultCount")
        val _columnIndexOfSourceSummary: Int = getColumnIndexOrThrow(_stmt, "sourceSummary")
        val _columnIndexOfUserConfirmed: Int = getColumnIndexOrThrow(_stmt, "userConfirmed")
        val _columnIndexOfUserDismissed: Int = getColumnIndexOrThrow(_stmt, "userDismissed")
        val _columnIndexOfErrorMessage: Int = getColumnIndexOrThrow(_stmt, "errorMessage")
        val _result: MutableList<PendingSearchEntity> = mutableListOf()
        while (_stmt.step()) {
          val _item: PendingSearchEntity
          val _tmpNormalizedQuery: String
          _tmpNormalizedQuery = _stmt.getText(_columnIndexOfNormalizedQuery)
          val _tmpOriginalQuery: String
          _tmpOriginalQuery = _stmt.getText(_columnIndexOfOriginalQuery)
          val _tmpCreatedAtMillis: Long
          _tmpCreatedAtMillis = _stmt.getLong(_columnIndexOfCreatedAtMillis)
          val _tmpPreferredLanguage: String
          _tmpPreferredLanguage = _stmt.getText(_columnIndexOfPreferredLanguage)
          val _tmpContentType: String
          _tmpContentType = _stmt.getText(_columnIndexOfContentType)
          val _tmpStatus: String
          _tmpStatus = _stmt.getText(_columnIndexOfStatus)
          val _tmpRetryCount: Int
          _tmpRetryCount = _stmt.getLong(_columnIndexOfRetryCount).toInt()
          val _tmpLastAttemptMillis: Long
          _tmpLastAttemptMillis = _stmt.getLong(_columnIndexOfLastAttemptMillis)
          val _tmpResultCount: Int
          _tmpResultCount = _stmt.getLong(_columnIndexOfResultCount).toInt()
          val _tmpSourceSummary: String
          _tmpSourceSummary = _stmt.getText(_columnIndexOfSourceSummary)
          val _tmpUserConfirmed: Boolean
          val _tmp: Int
          _tmp = _stmt.getLong(_columnIndexOfUserConfirmed).toInt()
          _tmpUserConfirmed = _tmp != 0
          val _tmpUserDismissed: Boolean
          val _tmp_1: Int
          _tmp_1 = _stmt.getLong(_columnIndexOfUserDismissed).toInt()
          _tmpUserDismissed = _tmp_1 != 0
          val _tmpErrorMessage: String
          _tmpErrorMessage = _stmt.getText(_columnIndexOfErrorMessage)
          _item =
              PendingSearchEntity(_tmpNormalizedQuery,_tmpOriginalQuery,_tmpCreatedAtMillis,_tmpPreferredLanguage,_tmpContentType,_tmpStatus,_tmpRetryCount,_tmpLastAttemptMillis,_tmpResultCount,_tmpSourceSummary,_tmpUserConfirmed,_tmpUserDismissed,_tmpErrorMessage)
          _result.add(_item)
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun getActionablePendingSearches(): List<PendingSearchEntity> {
    val _sql: String =
        "SELECT * FROM pending_search_queue WHERE status IN ('WAITING_FOR_INTERNET', 'FAILED', 'SEARCHING_ONLINE', 'DOWNLOADING') ORDER BY createdAtMillis ASC"
    return performSuspending(__db, true, false) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        val _columnIndexOfNormalizedQuery: Int = getColumnIndexOrThrow(_stmt, "normalizedQuery")
        val _columnIndexOfOriginalQuery: Int = getColumnIndexOrThrow(_stmt, "originalQuery")
        val _columnIndexOfCreatedAtMillis: Int = getColumnIndexOrThrow(_stmt, "createdAtMillis")
        val _columnIndexOfPreferredLanguage: Int = getColumnIndexOrThrow(_stmt, "preferredLanguage")
        val _columnIndexOfContentType: Int = getColumnIndexOrThrow(_stmt, "contentType")
        val _columnIndexOfStatus: Int = getColumnIndexOrThrow(_stmt, "status")
        val _columnIndexOfRetryCount: Int = getColumnIndexOrThrow(_stmt, "retryCount")
        val _columnIndexOfLastAttemptMillis: Int = getColumnIndexOrThrow(_stmt, "lastAttemptMillis")
        val _columnIndexOfResultCount: Int = getColumnIndexOrThrow(_stmt, "resultCount")
        val _columnIndexOfSourceSummary: Int = getColumnIndexOrThrow(_stmt, "sourceSummary")
        val _columnIndexOfUserConfirmed: Int = getColumnIndexOrThrow(_stmt, "userConfirmed")
        val _columnIndexOfUserDismissed: Int = getColumnIndexOrThrow(_stmt, "userDismissed")
        val _columnIndexOfErrorMessage: Int = getColumnIndexOrThrow(_stmt, "errorMessage")
        val _result: MutableList<PendingSearchEntity> = mutableListOf()
        while (_stmt.step()) {
          val _item: PendingSearchEntity
          val _tmpNormalizedQuery: String
          _tmpNormalizedQuery = _stmt.getText(_columnIndexOfNormalizedQuery)
          val _tmpOriginalQuery: String
          _tmpOriginalQuery = _stmt.getText(_columnIndexOfOriginalQuery)
          val _tmpCreatedAtMillis: Long
          _tmpCreatedAtMillis = _stmt.getLong(_columnIndexOfCreatedAtMillis)
          val _tmpPreferredLanguage: String
          _tmpPreferredLanguage = _stmt.getText(_columnIndexOfPreferredLanguage)
          val _tmpContentType: String
          _tmpContentType = _stmt.getText(_columnIndexOfContentType)
          val _tmpStatus: String
          _tmpStatus = _stmt.getText(_columnIndexOfStatus)
          val _tmpRetryCount: Int
          _tmpRetryCount = _stmt.getLong(_columnIndexOfRetryCount).toInt()
          val _tmpLastAttemptMillis: Long
          _tmpLastAttemptMillis = _stmt.getLong(_columnIndexOfLastAttemptMillis)
          val _tmpResultCount: Int
          _tmpResultCount = _stmt.getLong(_columnIndexOfResultCount).toInt()
          val _tmpSourceSummary: String
          _tmpSourceSummary = _stmt.getText(_columnIndexOfSourceSummary)
          val _tmpUserConfirmed: Boolean
          val _tmp: Int
          _tmp = _stmt.getLong(_columnIndexOfUserConfirmed).toInt()
          _tmpUserConfirmed = _tmp != 0
          val _tmpUserDismissed: Boolean
          val _tmp_1: Int
          _tmp_1 = _stmt.getLong(_columnIndexOfUserDismissed).toInt()
          _tmpUserDismissed = _tmp_1 != 0
          val _tmpErrorMessage: String
          _tmpErrorMessage = _stmt.getText(_columnIndexOfErrorMessage)
          _item =
              PendingSearchEntity(_tmpNormalizedQuery,_tmpOriginalQuery,_tmpCreatedAtMillis,_tmpPreferredLanguage,_tmpContentType,_tmpStatus,_tmpRetryCount,_tmpLastAttemptMillis,_tmpResultCount,_tmpSourceSummary,_tmpUserConfirmed,_tmpUserDismissed,_tmpErrorMessage)
          _result.add(_item)
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun getPendingSearch(normalizedQuery: String): PendingSearchEntity? {
    val _sql: String = "SELECT * FROM pending_search_queue WHERE normalizedQuery = ? LIMIT 1"
    return performSuspending(__db, true, false) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindText(_argIndex, normalizedQuery)
        val _columnIndexOfNormalizedQuery: Int = getColumnIndexOrThrow(_stmt, "normalizedQuery")
        val _columnIndexOfOriginalQuery: Int = getColumnIndexOrThrow(_stmt, "originalQuery")
        val _columnIndexOfCreatedAtMillis: Int = getColumnIndexOrThrow(_stmt, "createdAtMillis")
        val _columnIndexOfPreferredLanguage: Int = getColumnIndexOrThrow(_stmt, "preferredLanguage")
        val _columnIndexOfContentType: Int = getColumnIndexOrThrow(_stmt, "contentType")
        val _columnIndexOfStatus: Int = getColumnIndexOrThrow(_stmt, "status")
        val _columnIndexOfRetryCount: Int = getColumnIndexOrThrow(_stmt, "retryCount")
        val _columnIndexOfLastAttemptMillis: Int = getColumnIndexOrThrow(_stmt, "lastAttemptMillis")
        val _columnIndexOfResultCount: Int = getColumnIndexOrThrow(_stmt, "resultCount")
        val _columnIndexOfSourceSummary: Int = getColumnIndexOrThrow(_stmt, "sourceSummary")
        val _columnIndexOfUserConfirmed: Int = getColumnIndexOrThrow(_stmt, "userConfirmed")
        val _columnIndexOfUserDismissed: Int = getColumnIndexOrThrow(_stmt, "userDismissed")
        val _columnIndexOfErrorMessage: Int = getColumnIndexOrThrow(_stmt, "errorMessage")
        val _result: PendingSearchEntity?
        if (_stmt.step()) {
          val _tmpNormalizedQuery: String
          _tmpNormalizedQuery = _stmt.getText(_columnIndexOfNormalizedQuery)
          val _tmpOriginalQuery: String
          _tmpOriginalQuery = _stmt.getText(_columnIndexOfOriginalQuery)
          val _tmpCreatedAtMillis: Long
          _tmpCreatedAtMillis = _stmt.getLong(_columnIndexOfCreatedAtMillis)
          val _tmpPreferredLanguage: String
          _tmpPreferredLanguage = _stmt.getText(_columnIndexOfPreferredLanguage)
          val _tmpContentType: String
          _tmpContentType = _stmt.getText(_columnIndexOfContentType)
          val _tmpStatus: String
          _tmpStatus = _stmt.getText(_columnIndexOfStatus)
          val _tmpRetryCount: Int
          _tmpRetryCount = _stmt.getLong(_columnIndexOfRetryCount).toInt()
          val _tmpLastAttemptMillis: Long
          _tmpLastAttemptMillis = _stmt.getLong(_columnIndexOfLastAttemptMillis)
          val _tmpResultCount: Int
          _tmpResultCount = _stmt.getLong(_columnIndexOfResultCount).toInt()
          val _tmpSourceSummary: String
          _tmpSourceSummary = _stmt.getText(_columnIndexOfSourceSummary)
          val _tmpUserConfirmed: Boolean
          val _tmp: Int
          _tmp = _stmt.getLong(_columnIndexOfUserConfirmed).toInt()
          _tmpUserConfirmed = _tmp != 0
          val _tmpUserDismissed: Boolean
          val _tmp_1: Int
          _tmp_1 = _stmt.getLong(_columnIndexOfUserDismissed).toInt()
          _tmpUserDismissed = _tmp_1 != 0
          val _tmpErrorMessage: String
          _tmpErrorMessage = _stmt.getText(_columnIndexOfErrorMessage)
          _result =
              PendingSearchEntity(_tmpNormalizedQuery,_tmpOriginalQuery,_tmpCreatedAtMillis,_tmpPreferredLanguage,_tmpContentType,_tmpStatus,_tmpRetryCount,_tmpLastAttemptMillis,_tmpResultCount,_tmpSourceSummary,_tmpUserConfirmed,_tmpUserDismissed,_tmpErrorMessage)
        } else {
          _result = null
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override fun observeDiscoveredTopics(): Flow<List<OfflineDiscoveredTopicEntity>> {
    val _sql: String = "SELECT * FROM offline_discovered_topics ORDER BY downloadedAtMillis DESC"
    return createFlow(__db, false, arrayOf("offline_discovered_topics")) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        val _columnIndexOfNormalizedQuery: Int = getColumnIndexOrThrow(_stmt, "normalizedQuery")
        val _columnIndexOfOriginalQuery: Int = getColumnIndexOrThrow(_stmt, "originalQuery")
        val _columnIndexOfDisplayTitleEn: Int = getColumnIndexOrThrow(_stmt, "displayTitleEn")
        val _columnIndexOfDisplayTitleUr: Int = getColumnIndexOrThrow(_stmt, "displayTitleUr")
        val _columnIndexOfDisplayTitleAr: Int = getColumnIndexOrThrow(_stmt, "displayTitleAr")
        val _columnIndexOfSectionCategory: Int = getColumnIndexOrThrow(_stmt, "sectionCategory")
        val _columnIndexOfIsDirectQuranMention: Int = getColumnIndexOrThrow(_stmt,
            "isDirectQuranMention")
        val _columnIndexOfMentionNoteEn: Int = getColumnIndexOrThrow(_stmt, "mentionNoteEn")
        val _columnIndexOfMentionNoteUr: Int = getColumnIndexOrThrow(_stmt, "mentionNoteUr")
        val _columnIndexOfContextSummaryEn: Int = getColumnIndexOrThrow(_stmt, "contextSummaryEn")
        val _columnIndexOfContextSummaryUr: Int = getColumnIndexOrThrow(_stmt, "contextSummaryUr")
        val _columnIndexOfTafseerNotes: Int = getColumnIndexOrThrow(_stmt, "tafseerNotes")
        val _columnIndexOfVerifiedReferencesJson: Int = getColumnIndexOrThrow(_stmt,
            "verifiedReferencesJson")
        val _columnIndexOfRelatedTopicsCsv: Int = getColumnIndexOrThrow(_stmt, "relatedTopicsCsv")
        val _columnIndexOfSourcesUsed: Int = getColumnIndexOrThrow(_stmt, "sourcesUsed")
        val _columnIndexOfDownloadedAtMillis: Int = getColumnIndexOrThrow(_stmt,
            "downloadedAtMillis")
        val _columnIndexOfUserConfirmed: Int = getColumnIndexOrThrow(_stmt, "userConfirmed")
        val _columnIndexOfNeedsReview: Int = getColumnIndexOrThrow(_stmt, "needsReview")
        val _result: MutableList<OfflineDiscoveredTopicEntity> = mutableListOf()
        while (_stmt.step()) {
          val _item: OfflineDiscoveredTopicEntity
          val _tmpNormalizedQuery: String
          _tmpNormalizedQuery = _stmt.getText(_columnIndexOfNormalizedQuery)
          val _tmpOriginalQuery: String
          _tmpOriginalQuery = _stmt.getText(_columnIndexOfOriginalQuery)
          val _tmpDisplayTitleEn: String
          _tmpDisplayTitleEn = _stmt.getText(_columnIndexOfDisplayTitleEn)
          val _tmpDisplayTitleUr: String
          _tmpDisplayTitleUr = _stmt.getText(_columnIndexOfDisplayTitleUr)
          val _tmpDisplayTitleAr: String
          _tmpDisplayTitleAr = _stmt.getText(_columnIndexOfDisplayTitleAr)
          val _tmpSectionCategory: String
          _tmpSectionCategory = _stmt.getText(_columnIndexOfSectionCategory)
          val _tmpIsDirectQuranMention: Boolean
          val _tmp: Int
          _tmp = _stmt.getLong(_columnIndexOfIsDirectQuranMention).toInt()
          _tmpIsDirectQuranMention = _tmp != 0
          val _tmpMentionNoteEn: String
          _tmpMentionNoteEn = _stmt.getText(_columnIndexOfMentionNoteEn)
          val _tmpMentionNoteUr: String
          _tmpMentionNoteUr = _stmt.getText(_columnIndexOfMentionNoteUr)
          val _tmpContextSummaryEn: String
          _tmpContextSummaryEn = _stmt.getText(_columnIndexOfContextSummaryEn)
          val _tmpContextSummaryUr: String
          _tmpContextSummaryUr = _stmt.getText(_columnIndexOfContextSummaryUr)
          val _tmpTafseerNotes: String
          _tmpTafseerNotes = _stmt.getText(_columnIndexOfTafseerNotes)
          val _tmpVerifiedReferencesJson: String
          _tmpVerifiedReferencesJson = _stmt.getText(_columnIndexOfVerifiedReferencesJson)
          val _tmpRelatedTopicsCsv: String
          _tmpRelatedTopicsCsv = _stmt.getText(_columnIndexOfRelatedTopicsCsv)
          val _tmpSourcesUsed: String
          _tmpSourcesUsed = _stmt.getText(_columnIndexOfSourcesUsed)
          val _tmpDownloadedAtMillis: Long
          _tmpDownloadedAtMillis = _stmt.getLong(_columnIndexOfDownloadedAtMillis)
          val _tmpUserConfirmed: Boolean
          val _tmp_1: Int
          _tmp_1 = _stmt.getLong(_columnIndexOfUserConfirmed).toInt()
          _tmpUserConfirmed = _tmp_1 != 0
          val _tmpNeedsReview: Boolean
          val _tmp_2: Int
          _tmp_2 = _stmt.getLong(_columnIndexOfNeedsReview).toInt()
          _tmpNeedsReview = _tmp_2 != 0
          _item =
              OfflineDiscoveredTopicEntity(_tmpNormalizedQuery,_tmpOriginalQuery,_tmpDisplayTitleEn,_tmpDisplayTitleUr,_tmpDisplayTitleAr,_tmpSectionCategory,_tmpIsDirectQuranMention,_tmpMentionNoteEn,_tmpMentionNoteUr,_tmpContextSummaryEn,_tmpContextSummaryUr,_tmpTafseerNotes,_tmpVerifiedReferencesJson,_tmpRelatedTopicsCsv,_tmpSourcesUsed,_tmpDownloadedAtMillis,_tmpUserConfirmed,_tmpNeedsReview)
          _result.add(_item)
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override fun observeNextUnreviewedTopic(): Flow<OfflineDiscoveredTopicEntity?> {
    val _sql: String =
        "SELECT * FROM offline_discovered_topics WHERE needsReview = 1 ORDER BY downloadedAtMillis DESC LIMIT 1"
    return createFlow(__db, false, arrayOf("offline_discovered_topics")) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        val _columnIndexOfNormalizedQuery: Int = getColumnIndexOrThrow(_stmt, "normalizedQuery")
        val _columnIndexOfOriginalQuery: Int = getColumnIndexOrThrow(_stmt, "originalQuery")
        val _columnIndexOfDisplayTitleEn: Int = getColumnIndexOrThrow(_stmt, "displayTitleEn")
        val _columnIndexOfDisplayTitleUr: Int = getColumnIndexOrThrow(_stmt, "displayTitleUr")
        val _columnIndexOfDisplayTitleAr: Int = getColumnIndexOrThrow(_stmt, "displayTitleAr")
        val _columnIndexOfSectionCategory: Int = getColumnIndexOrThrow(_stmt, "sectionCategory")
        val _columnIndexOfIsDirectQuranMention: Int = getColumnIndexOrThrow(_stmt,
            "isDirectQuranMention")
        val _columnIndexOfMentionNoteEn: Int = getColumnIndexOrThrow(_stmt, "mentionNoteEn")
        val _columnIndexOfMentionNoteUr: Int = getColumnIndexOrThrow(_stmt, "mentionNoteUr")
        val _columnIndexOfContextSummaryEn: Int = getColumnIndexOrThrow(_stmt, "contextSummaryEn")
        val _columnIndexOfContextSummaryUr: Int = getColumnIndexOrThrow(_stmt, "contextSummaryUr")
        val _columnIndexOfTafseerNotes: Int = getColumnIndexOrThrow(_stmt, "tafseerNotes")
        val _columnIndexOfVerifiedReferencesJson: Int = getColumnIndexOrThrow(_stmt,
            "verifiedReferencesJson")
        val _columnIndexOfRelatedTopicsCsv: Int = getColumnIndexOrThrow(_stmt, "relatedTopicsCsv")
        val _columnIndexOfSourcesUsed: Int = getColumnIndexOrThrow(_stmt, "sourcesUsed")
        val _columnIndexOfDownloadedAtMillis: Int = getColumnIndexOrThrow(_stmt,
            "downloadedAtMillis")
        val _columnIndexOfUserConfirmed: Int = getColumnIndexOrThrow(_stmt, "userConfirmed")
        val _columnIndexOfNeedsReview: Int = getColumnIndexOrThrow(_stmt, "needsReview")
        val _result: OfflineDiscoveredTopicEntity?
        if (_stmt.step()) {
          val _tmpNormalizedQuery: String
          _tmpNormalizedQuery = _stmt.getText(_columnIndexOfNormalizedQuery)
          val _tmpOriginalQuery: String
          _tmpOriginalQuery = _stmt.getText(_columnIndexOfOriginalQuery)
          val _tmpDisplayTitleEn: String
          _tmpDisplayTitleEn = _stmt.getText(_columnIndexOfDisplayTitleEn)
          val _tmpDisplayTitleUr: String
          _tmpDisplayTitleUr = _stmt.getText(_columnIndexOfDisplayTitleUr)
          val _tmpDisplayTitleAr: String
          _tmpDisplayTitleAr = _stmt.getText(_columnIndexOfDisplayTitleAr)
          val _tmpSectionCategory: String
          _tmpSectionCategory = _stmt.getText(_columnIndexOfSectionCategory)
          val _tmpIsDirectQuranMention: Boolean
          val _tmp: Int
          _tmp = _stmt.getLong(_columnIndexOfIsDirectQuranMention).toInt()
          _tmpIsDirectQuranMention = _tmp != 0
          val _tmpMentionNoteEn: String
          _tmpMentionNoteEn = _stmt.getText(_columnIndexOfMentionNoteEn)
          val _tmpMentionNoteUr: String
          _tmpMentionNoteUr = _stmt.getText(_columnIndexOfMentionNoteUr)
          val _tmpContextSummaryEn: String
          _tmpContextSummaryEn = _stmt.getText(_columnIndexOfContextSummaryEn)
          val _tmpContextSummaryUr: String
          _tmpContextSummaryUr = _stmt.getText(_columnIndexOfContextSummaryUr)
          val _tmpTafseerNotes: String
          _tmpTafseerNotes = _stmt.getText(_columnIndexOfTafseerNotes)
          val _tmpVerifiedReferencesJson: String
          _tmpVerifiedReferencesJson = _stmt.getText(_columnIndexOfVerifiedReferencesJson)
          val _tmpRelatedTopicsCsv: String
          _tmpRelatedTopicsCsv = _stmt.getText(_columnIndexOfRelatedTopicsCsv)
          val _tmpSourcesUsed: String
          _tmpSourcesUsed = _stmt.getText(_columnIndexOfSourcesUsed)
          val _tmpDownloadedAtMillis: Long
          _tmpDownloadedAtMillis = _stmt.getLong(_columnIndexOfDownloadedAtMillis)
          val _tmpUserConfirmed: Boolean
          val _tmp_1: Int
          _tmp_1 = _stmt.getLong(_columnIndexOfUserConfirmed).toInt()
          _tmpUserConfirmed = _tmp_1 != 0
          val _tmpNeedsReview: Boolean
          val _tmp_2: Int
          _tmp_2 = _stmt.getLong(_columnIndexOfNeedsReview).toInt()
          _tmpNeedsReview = _tmp_2 != 0
          _result =
              OfflineDiscoveredTopicEntity(_tmpNormalizedQuery,_tmpOriginalQuery,_tmpDisplayTitleEn,_tmpDisplayTitleUr,_tmpDisplayTitleAr,_tmpSectionCategory,_tmpIsDirectQuranMention,_tmpMentionNoteEn,_tmpMentionNoteUr,_tmpContextSummaryEn,_tmpContextSummaryUr,_tmpTafseerNotes,_tmpVerifiedReferencesJson,_tmpRelatedTopicsCsv,_tmpSourcesUsed,_tmpDownloadedAtMillis,_tmpUserConfirmed,_tmpNeedsReview)
        } else {
          _result = null
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun getDiscoveredTopic(normalizedQuery: String):
      OfflineDiscoveredTopicEntity? {
    val _sql: String = "SELECT * FROM offline_discovered_topics WHERE normalizedQuery = ? LIMIT 1"
    return performSuspending(__db, true, false) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindText(_argIndex, normalizedQuery)
        val _columnIndexOfNormalizedQuery: Int = getColumnIndexOrThrow(_stmt, "normalizedQuery")
        val _columnIndexOfOriginalQuery: Int = getColumnIndexOrThrow(_stmt, "originalQuery")
        val _columnIndexOfDisplayTitleEn: Int = getColumnIndexOrThrow(_stmt, "displayTitleEn")
        val _columnIndexOfDisplayTitleUr: Int = getColumnIndexOrThrow(_stmt, "displayTitleUr")
        val _columnIndexOfDisplayTitleAr: Int = getColumnIndexOrThrow(_stmt, "displayTitleAr")
        val _columnIndexOfSectionCategory: Int = getColumnIndexOrThrow(_stmt, "sectionCategory")
        val _columnIndexOfIsDirectQuranMention: Int = getColumnIndexOrThrow(_stmt,
            "isDirectQuranMention")
        val _columnIndexOfMentionNoteEn: Int = getColumnIndexOrThrow(_stmt, "mentionNoteEn")
        val _columnIndexOfMentionNoteUr: Int = getColumnIndexOrThrow(_stmt, "mentionNoteUr")
        val _columnIndexOfContextSummaryEn: Int = getColumnIndexOrThrow(_stmt, "contextSummaryEn")
        val _columnIndexOfContextSummaryUr: Int = getColumnIndexOrThrow(_stmt, "contextSummaryUr")
        val _columnIndexOfTafseerNotes: Int = getColumnIndexOrThrow(_stmt, "tafseerNotes")
        val _columnIndexOfVerifiedReferencesJson: Int = getColumnIndexOrThrow(_stmt,
            "verifiedReferencesJson")
        val _columnIndexOfRelatedTopicsCsv: Int = getColumnIndexOrThrow(_stmt, "relatedTopicsCsv")
        val _columnIndexOfSourcesUsed: Int = getColumnIndexOrThrow(_stmt, "sourcesUsed")
        val _columnIndexOfDownloadedAtMillis: Int = getColumnIndexOrThrow(_stmt,
            "downloadedAtMillis")
        val _columnIndexOfUserConfirmed: Int = getColumnIndexOrThrow(_stmt, "userConfirmed")
        val _columnIndexOfNeedsReview: Int = getColumnIndexOrThrow(_stmt, "needsReview")
        val _result: OfflineDiscoveredTopicEntity?
        if (_stmt.step()) {
          val _tmpNormalizedQuery: String
          _tmpNormalizedQuery = _stmt.getText(_columnIndexOfNormalizedQuery)
          val _tmpOriginalQuery: String
          _tmpOriginalQuery = _stmt.getText(_columnIndexOfOriginalQuery)
          val _tmpDisplayTitleEn: String
          _tmpDisplayTitleEn = _stmt.getText(_columnIndexOfDisplayTitleEn)
          val _tmpDisplayTitleUr: String
          _tmpDisplayTitleUr = _stmt.getText(_columnIndexOfDisplayTitleUr)
          val _tmpDisplayTitleAr: String
          _tmpDisplayTitleAr = _stmt.getText(_columnIndexOfDisplayTitleAr)
          val _tmpSectionCategory: String
          _tmpSectionCategory = _stmt.getText(_columnIndexOfSectionCategory)
          val _tmpIsDirectQuranMention: Boolean
          val _tmp: Int
          _tmp = _stmt.getLong(_columnIndexOfIsDirectQuranMention).toInt()
          _tmpIsDirectQuranMention = _tmp != 0
          val _tmpMentionNoteEn: String
          _tmpMentionNoteEn = _stmt.getText(_columnIndexOfMentionNoteEn)
          val _tmpMentionNoteUr: String
          _tmpMentionNoteUr = _stmt.getText(_columnIndexOfMentionNoteUr)
          val _tmpContextSummaryEn: String
          _tmpContextSummaryEn = _stmt.getText(_columnIndexOfContextSummaryEn)
          val _tmpContextSummaryUr: String
          _tmpContextSummaryUr = _stmt.getText(_columnIndexOfContextSummaryUr)
          val _tmpTafseerNotes: String
          _tmpTafseerNotes = _stmt.getText(_columnIndexOfTafseerNotes)
          val _tmpVerifiedReferencesJson: String
          _tmpVerifiedReferencesJson = _stmt.getText(_columnIndexOfVerifiedReferencesJson)
          val _tmpRelatedTopicsCsv: String
          _tmpRelatedTopicsCsv = _stmt.getText(_columnIndexOfRelatedTopicsCsv)
          val _tmpSourcesUsed: String
          _tmpSourcesUsed = _stmt.getText(_columnIndexOfSourcesUsed)
          val _tmpDownloadedAtMillis: Long
          _tmpDownloadedAtMillis = _stmt.getLong(_columnIndexOfDownloadedAtMillis)
          val _tmpUserConfirmed: Boolean
          val _tmp_1: Int
          _tmp_1 = _stmt.getLong(_columnIndexOfUserConfirmed).toInt()
          _tmpUserConfirmed = _tmp_1 != 0
          val _tmpNeedsReview: Boolean
          val _tmp_2: Int
          _tmp_2 = _stmt.getLong(_columnIndexOfNeedsReview).toInt()
          _tmpNeedsReview = _tmp_2 != 0
          _result =
              OfflineDiscoveredTopicEntity(_tmpNormalizedQuery,_tmpOriginalQuery,_tmpDisplayTitleEn,_tmpDisplayTitleUr,_tmpDisplayTitleAr,_tmpSectionCategory,_tmpIsDirectQuranMention,_tmpMentionNoteEn,_tmpMentionNoteUr,_tmpContextSummaryEn,_tmpContextSummaryUr,_tmpTafseerNotes,_tmpVerifiedReferencesJson,_tmpRelatedTopicsCsv,_tmpSourcesUsed,_tmpDownloadedAtMillis,_tmpUserConfirmed,_tmpNeedsReview)
        } else {
          _result = null
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun getAllDiscoveredTopics(): List<OfflineDiscoveredTopicEntity> {
    val _sql: String = "SELECT * FROM offline_discovered_topics"
    return performSuspending(__db, true, false) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        val _columnIndexOfNormalizedQuery: Int = getColumnIndexOrThrow(_stmt, "normalizedQuery")
        val _columnIndexOfOriginalQuery: Int = getColumnIndexOrThrow(_stmt, "originalQuery")
        val _columnIndexOfDisplayTitleEn: Int = getColumnIndexOrThrow(_stmt, "displayTitleEn")
        val _columnIndexOfDisplayTitleUr: Int = getColumnIndexOrThrow(_stmt, "displayTitleUr")
        val _columnIndexOfDisplayTitleAr: Int = getColumnIndexOrThrow(_stmt, "displayTitleAr")
        val _columnIndexOfSectionCategory: Int = getColumnIndexOrThrow(_stmt, "sectionCategory")
        val _columnIndexOfIsDirectQuranMention: Int = getColumnIndexOrThrow(_stmt,
            "isDirectQuranMention")
        val _columnIndexOfMentionNoteEn: Int = getColumnIndexOrThrow(_stmt, "mentionNoteEn")
        val _columnIndexOfMentionNoteUr: Int = getColumnIndexOrThrow(_stmt, "mentionNoteUr")
        val _columnIndexOfContextSummaryEn: Int = getColumnIndexOrThrow(_stmt, "contextSummaryEn")
        val _columnIndexOfContextSummaryUr: Int = getColumnIndexOrThrow(_stmt, "contextSummaryUr")
        val _columnIndexOfTafseerNotes: Int = getColumnIndexOrThrow(_stmt, "tafseerNotes")
        val _columnIndexOfVerifiedReferencesJson: Int = getColumnIndexOrThrow(_stmt,
            "verifiedReferencesJson")
        val _columnIndexOfRelatedTopicsCsv: Int = getColumnIndexOrThrow(_stmt, "relatedTopicsCsv")
        val _columnIndexOfSourcesUsed: Int = getColumnIndexOrThrow(_stmt, "sourcesUsed")
        val _columnIndexOfDownloadedAtMillis: Int = getColumnIndexOrThrow(_stmt,
            "downloadedAtMillis")
        val _columnIndexOfUserConfirmed: Int = getColumnIndexOrThrow(_stmt, "userConfirmed")
        val _columnIndexOfNeedsReview: Int = getColumnIndexOrThrow(_stmt, "needsReview")
        val _result: MutableList<OfflineDiscoveredTopicEntity> = mutableListOf()
        while (_stmt.step()) {
          val _item: OfflineDiscoveredTopicEntity
          val _tmpNormalizedQuery: String
          _tmpNormalizedQuery = _stmt.getText(_columnIndexOfNormalizedQuery)
          val _tmpOriginalQuery: String
          _tmpOriginalQuery = _stmt.getText(_columnIndexOfOriginalQuery)
          val _tmpDisplayTitleEn: String
          _tmpDisplayTitleEn = _stmt.getText(_columnIndexOfDisplayTitleEn)
          val _tmpDisplayTitleUr: String
          _tmpDisplayTitleUr = _stmt.getText(_columnIndexOfDisplayTitleUr)
          val _tmpDisplayTitleAr: String
          _tmpDisplayTitleAr = _stmt.getText(_columnIndexOfDisplayTitleAr)
          val _tmpSectionCategory: String
          _tmpSectionCategory = _stmt.getText(_columnIndexOfSectionCategory)
          val _tmpIsDirectQuranMention: Boolean
          val _tmp: Int
          _tmp = _stmt.getLong(_columnIndexOfIsDirectQuranMention).toInt()
          _tmpIsDirectQuranMention = _tmp != 0
          val _tmpMentionNoteEn: String
          _tmpMentionNoteEn = _stmt.getText(_columnIndexOfMentionNoteEn)
          val _tmpMentionNoteUr: String
          _tmpMentionNoteUr = _stmt.getText(_columnIndexOfMentionNoteUr)
          val _tmpContextSummaryEn: String
          _tmpContextSummaryEn = _stmt.getText(_columnIndexOfContextSummaryEn)
          val _tmpContextSummaryUr: String
          _tmpContextSummaryUr = _stmt.getText(_columnIndexOfContextSummaryUr)
          val _tmpTafseerNotes: String
          _tmpTafseerNotes = _stmt.getText(_columnIndexOfTafseerNotes)
          val _tmpVerifiedReferencesJson: String
          _tmpVerifiedReferencesJson = _stmt.getText(_columnIndexOfVerifiedReferencesJson)
          val _tmpRelatedTopicsCsv: String
          _tmpRelatedTopicsCsv = _stmt.getText(_columnIndexOfRelatedTopicsCsv)
          val _tmpSourcesUsed: String
          _tmpSourcesUsed = _stmt.getText(_columnIndexOfSourcesUsed)
          val _tmpDownloadedAtMillis: Long
          _tmpDownloadedAtMillis = _stmt.getLong(_columnIndexOfDownloadedAtMillis)
          val _tmpUserConfirmed: Boolean
          val _tmp_1: Int
          _tmp_1 = _stmt.getLong(_columnIndexOfUserConfirmed).toInt()
          _tmpUserConfirmed = _tmp_1 != 0
          val _tmpNeedsReview: Boolean
          val _tmp_2: Int
          _tmp_2 = _stmt.getLong(_columnIndexOfNeedsReview).toInt()
          _tmpNeedsReview = _tmp_2 != 0
          _item =
              OfflineDiscoveredTopicEntity(_tmpNormalizedQuery,_tmpOriginalQuery,_tmpDisplayTitleEn,_tmpDisplayTitleUr,_tmpDisplayTitleAr,_tmpSectionCategory,_tmpIsDirectQuranMention,_tmpMentionNoteEn,_tmpMentionNoteUr,_tmpContextSummaryEn,_tmpContextSummaryUr,_tmpTafseerNotes,_tmpVerifiedReferencesJson,_tmpRelatedTopicsCsv,_tmpSourcesUsed,_tmpDownloadedAtMillis,_tmpUserConfirmed,_tmpNeedsReview)
          _result.add(_item)
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun updatePendingStatus(
    normalizedQuery: String,
    status: String,
    attemptMillis: Long,
    retryCount: Int,
    errorMessage: String,
  ) {
    val _sql: String =
        "UPDATE pending_search_queue SET status = ?, lastAttemptMillis = ?, retryCount = ?, errorMessage = ? WHERE normalizedQuery = ?"
    return performSuspending(__db, false, true) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindText(_argIndex, status)
        _argIndex = 2
        _stmt.bindLong(_argIndex, attemptMillis)
        _argIndex = 3
        _stmt.bindLong(_argIndex, retryCount.toLong())
        _argIndex = 4
        _stmt.bindText(_argIndex, errorMessage)
        _argIndex = 5
        _stmt.bindText(_argIndex, normalizedQuery)
        _stmt.step()
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun markPendingCompleted(
    normalizedQuery: String,
    status: String,
    resultCount: Int,
    sourceSummary: String,
    attemptMillis: Long,
  ) {
    val _sql: String =
        "UPDATE pending_search_queue SET status = ?, resultCount = ?, sourceSummary = ?, lastAttemptMillis = ?, errorMessage = '' WHERE normalizedQuery = ?"
    return performSuspending(__db, false, true) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindText(_argIndex, status)
        _argIndex = 2
        _stmt.bindLong(_argIndex, resultCount.toLong())
        _argIndex = 3
        _stmt.bindText(_argIndex, sourceSummary)
        _argIndex = 4
        _stmt.bindLong(_argIndex, attemptMillis)
        _argIndex = 5
        _stmt.bindText(_argIndex, normalizedQuery)
        _stmt.step()
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun updatePendingUserFeedback(
    normalizedQuery: String,
    status: String,
    confirmed: Boolean,
    dismissed: Boolean,
  ) {
    val _sql: String =
        "UPDATE pending_search_queue SET status = ?, userConfirmed = ?, userDismissed = ? WHERE normalizedQuery = ?"
    return performSuspending(__db, false, true) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindText(_argIndex, status)
        _argIndex = 2
        val _tmp: Int = if (confirmed) 1 else 0
        _stmt.bindLong(_argIndex, _tmp.toLong())
        _argIndex = 3
        val _tmp_1: Int = if (dismissed) 1 else 0
        _stmt.bindLong(_argIndex, _tmp_1.toLong())
        _argIndex = 4
        _stmt.bindText(_argIndex, normalizedQuery)
        _stmt.step()
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun deletePendingSearch(normalizedQuery: String) {
    val _sql: String = "DELETE FROM pending_search_queue WHERE normalizedQuery = ?"
    return performSuspending(__db, false, true) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindText(_argIndex, normalizedQuery)
        _stmt.step()
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun updateTopicReview(normalizedQuery: String, confirmed: Boolean) {
    val _sql: String =
        "UPDATE offline_discovered_topics SET userConfirmed = ?, needsReview = 0 WHERE normalizedQuery = ?"
    return performSuspending(__db, false, true) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        val _tmp: Int = if (confirmed) 1 else 0
        _stmt.bindLong(_argIndex, _tmp.toLong())
        _argIndex = 2
        _stmt.bindText(_argIndex, normalizedQuery)
        _stmt.step()
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun deleteDiscoveredTopic(normalizedQuery: String) {
    val _sql: String = "DELETE FROM offline_discovered_topics WHERE normalizedQuery = ?"
    return performSuspending(__db, false, true) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindText(_argIndex, normalizedQuery)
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
