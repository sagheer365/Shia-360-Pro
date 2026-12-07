package com.example.`data`.local

import androidx.room.EntityInsertAdapter
import androidx.room.RoomDatabase
import androidx.room.coroutines.createFlow
import androidx.room.util.appendPlaceholders
import androidx.room.util.getColumnIndexOrThrow
import androidx.room.util.performInTransactionSuspending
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
import kotlin.text.StringBuilder
import kotlinx.coroutines.flow.Flow

@Suppress(names = ["UNCHECKED_CAST", "DEPRECATION", "REDUNDANT_PROJECTION", "REMOVAL"])
public class SearchDao_Impl(
  __db: RoomDatabase,
) : SearchDao {
  private val __db: RoomDatabase

  private val __insertAdapterOfSearchIndexMetaEntity: EntityInsertAdapter<SearchIndexMetaEntity>

  private val __insertAdapterOfSearchIndexEntity: EntityInsertAdapter<SearchIndexEntity>

  private val __insertAdapterOfSearchHistoryEntity: EntityInsertAdapter<SearchHistoryEntity>
  init {
    this.__db = __db
    this.__insertAdapterOfSearchIndexMetaEntity = object :
        EntityInsertAdapter<SearchIndexMetaEntity>() {
      protected override fun createQuery(): String =
          "INSERT OR REPLACE INTO `search_index_meta` (`metaId`,`contentHash`,`documentCount`,`indexedAtMillis`) VALUES (?,?,?,?)"

      protected override fun bind(statement: SQLiteStatement, entity: SearchIndexMetaEntity) {
        statement.bindText(1, entity.metaId)
        statement.bindText(2, entity.contentHash)
        statement.bindLong(3, entity.documentCount.toLong())
        statement.bindLong(4, entity.indexedAtMillis)
      }
    }
    this.__insertAdapterOfSearchIndexEntity = object : EntityInsertAdapter<SearchIndexEntity>() {
      protected override fun createQuery(): String =
          "INSERT OR REPLACE INTO `search_index` (`rowid`,`docKey`,`category`,`filterGroup`,`titleEn`,`titleAr`,`titleUr`,`bodyText`,`normalizedSearchText`,`semanticTags`,`referenceLabel`,`targetType`,`targetId`,`targetSubIndex`,`targetSectionKey`) VALUES (nullif(?, 0),?,?,?,?,?,?,?,?,?,?,?,?,?,?)"

      protected override fun bind(statement: SQLiteStatement, entity: SearchIndexEntity) {
        statement.bindLong(1, entity.rowid.toLong())
        statement.bindText(2, entity.docKey)
        statement.bindText(3, entity.category)
        statement.bindText(4, entity.filterGroup)
        statement.bindText(5, entity.titleEn)
        statement.bindText(6, entity.titleAr)
        statement.bindText(7, entity.titleUr)
        statement.bindText(8, entity.bodyText)
        statement.bindText(9, entity.normalizedSearchText)
        statement.bindText(10, entity.semanticTags)
        statement.bindText(11, entity.referenceLabel)
        statement.bindText(12, entity.targetType)
        statement.bindText(13, entity.targetId)
        statement.bindLong(14, entity.targetSubIndex.toLong())
        statement.bindText(15, entity.targetSectionKey)
      }
    }
    this.__insertAdapterOfSearchHistoryEntity = object : EntityInsertAdapter<SearchHistoryEntity>()
        {
      protected override fun createQuery(): String =
          "INSERT OR REPLACE INTO `search_history` (`query`,`normalizedQuery`,`isFavorite`,`lastSearchedAt`,`hitCount`) VALUES (?,?,?,?,?)"

      protected override fun bind(statement: SQLiteStatement, entity: SearchHistoryEntity) {
        statement.bindText(1, entity.query)
        statement.bindText(2, entity.normalizedQuery)
        val _tmp: Int = if (entity.isFavorite) 1 else 0
        statement.bindLong(3, _tmp.toLong())
        statement.bindLong(4, entity.lastSearchedAt)
        statement.bindLong(5, entity.hitCount.toLong())
      }
    }
  }

  public override suspend fun upsertMeta(meta: SearchIndexMetaEntity): Unit =
      performSuspending(__db, false, true) { _connection ->
    __insertAdapterOfSearchIndexMetaEntity.insert(_connection, meta)
  }

  public override suspend fun insertAllDocuments(docs: List<SearchIndexEntity>): Unit =
      performSuspending(__db, false, true) { _connection ->
    __insertAdapterOfSearchIndexEntity.insert(_connection, docs)
  }

  public override suspend fun upsertHistory(item: SearchHistoryEntity): Unit =
      performSuspending(__db, false, true) { _connection ->
    __insertAdapterOfSearchHistoryEntity.insert(_connection, item)
  }

  public override suspend fun replaceAllDocumentsAndMeta(docs: List<SearchIndexEntity>,
      meta: SearchIndexMetaEntity): Unit = performInTransactionSuspending(__db) {
    super@SearchDao_Impl.replaceAllDocumentsAndMeta(docs, meta)
  }

  public override suspend fun getMeta(): SearchIndexMetaEntity? {
    val _sql: String = "SELECT * FROM search_index_meta WHERE metaId = 'singleton' LIMIT 1"
    return performSuspending(__db, true, false) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        val _columnIndexOfMetaId: Int = getColumnIndexOrThrow(_stmt, "metaId")
        val _columnIndexOfContentHash: Int = getColumnIndexOrThrow(_stmt, "contentHash")
        val _columnIndexOfDocumentCount: Int = getColumnIndexOrThrow(_stmt, "documentCount")
        val _columnIndexOfIndexedAtMillis: Int = getColumnIndexOrThrow(_stmt, "indexedAtMillis")
        val _result: SearchIndexMetaEntity?
        if (_stmt.step()) {
          val _tmpMetaId: String
          _tmpMetaId = _stmt.getText(_columnIndexOfMetaId)
          val _tmpContentHash: String
          _tmpContentHash = _stmt.getText(_columnIndexOfContentHash)
          val _tmpDocumentCount: Int
          _tmpDocumentCount = _stmt.getLong(_columnIndexOfDocumentCount).toInt()
          val _tmpIndexedAtMillis: Long
          _tmpIndexedAtMillis = _stmt.getLong(_columnIndexOfIndexedAtMillis)
          _result =
              SearchIndexMetaEntity(_tmpMetaId,_tmpContentHash,_tmpDocumentCount,_tmpIndexedAtMillis)
        } else {
          _result = null
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun countDocuments(): Int {
    val _sql: String = "SELECT COUNT(*) FROM search_index"
    return performSuspending(__db, true, false) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        val _result: Int
        if (_stmt.step()) {
          val _tmp: Int
          _tmp = _stmt.getLong(0).toInt()
          _result = _tmp
        } else {
          _result = 0
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun searchFts(ftsQuery: String, limit: Int): List<SearchIndexEntity> {
    val _sql: String = """
        |
        |        SELECT search_index.* FROM search_index
        |        JOIN search_index_fts ON search_index.rowid = search_index_fts.rowid
        |        WHERE search_index_fts MATCH ?
        |        LIMIT ?
        |        
        """.trimMargin()
    return performSuspending(__db, true, false) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindText(_argIndex, ftsQuery)
        _argIndex = 2
        _stmt.bindLong(_argIndex, limit.toLong())
        val _columnIndexOfRowid: Int = getColumnIndexOrThrow(_stmt, "rowid")
        val _columnIndexOfDocKey: Int = getColumnIndexOrThrow(_stmt, "docKey")
        val _columnIndexOfCategory: Int = getColumnIndexOrThrow(_stmt, "category")
        val _columnIndexOfFilterGroup: Int = getColumnIndexOrThrow(_stmt, "filterGroup")
        val _columnIndexOfTitleEn: Int = getColumnIndexOrThrow(_stmt, "titleEn")
        val _columnIndexOfTitleAr: Int = getColumnIndexOrThrow(_stmt, "titleAr")
        val _columnIndexOfTitleUr: Int = getColumnIndexOrThrow(_stmt, "titleUr")
        val _columnIndexOfBodyText: Int = getColumnIndexOrThrow(_stmt, "bodyText")
        val _columnIndexOfNormalizedSearchText: Int = getColumnIndexOrThrow(_stmt,
            "normalizedSearchText")
        val _columnIndexOfSemanticTags: Int = getColumnIndexOrThrow(_stmt, "semanticTags")
        val _columnIndexOfReferenceLabel: Int = getColumnIndexOrThrow(_stmt, "referenceLabel")
        val _columnIndexOfTargetType: Int = getColumnIndexOrThrow(_stmt, "targetType")
        val _columnIndexOfTargetId: Int = getColumnIndexOrThrow(_stmt, "targetId")
        val _columnIndexOfTargetSubIndex: Int = getColumnIndexOrThrow(_stmt, "targetSubIndex")
        val _columnIndexOfTargetSectionKey: Int = getColumnIndexOrThrow(_stmt, "targetSectionKey")
        val _result: MutableList<SearchIndexEntity> = mutableListOf()
        while (_stmt.step()) {
          val _item: SearchIndexEntity
          val _tmpRowid: Int
          _tmpRowid = _stmt.getLong(_columnIndexOfRowid).toInt()
          val _tmpDocKey: String
          _tmpDocKey = _stmt.getText(_columnIndexOfDocKey)
          val _tmpCategory: String
          _tmpCategory = _stmt.getText(_columnIndexOfCategory)
          val _tmpFilterGroup: String
          _tmpFilterGroup = _stmt.getText(_columnIndexOfFilterGroup)
          val _tmpTitleEn: String
          _tmpTitleEn = _stmt.getText(_columnIndexOfTitleEn)
          val _tmpTitleAr: String
          _tmpTitleAr = _stmt.getText(_columnIndexOfTitleAr)
          val _tmpTitleUr: String
          _tmpTitleUr = _stmt.getText(_columnIndexOfTitleUr)
          val _tmpBodyText: String
          _tmpBodyText = _stmt.getText(_columnIndexOfBodyText)
          val _tmpNormalizedSearchText: String
          _tmpNormalizedSearchText = _stmt.getText(_columnIndexOfNormalizedSearchText)
          val _tmpSemanticTags: String
          _tmpSemanticTags = _stmt.getText(_columnIndexOfSemanticTags)
          val _tmpReferenceLabel: String
          _tmpReferenceLabel = _stmt.getText(_columnIndexOfReferenceLabel)
          val _tmpTargetType: String
          _tmpTargetType = _stmt.getText(_columnIndexOfTargetType)
          val _tmpTargetId: String
          _tmpTargetId = _stmt.getText(_columnIndexOfTargetId)
          val _tmpTargetSubIndex: Int
          _tmpTargetSubIndex = _stmt.getLong(_columnIndexOfTargetSubIndex).toInt()
          val _tmpTargetSectionKey: String
          _tmpTargetSectionKey = _stmt.getText(_columnIndexOfTargetSectionKey)
          _item =
              SearchIndexEntity(_tmpRowid,_tmpDocKey,_tmpCategory,_tmpFilterGroup,_tmpTitleEn,_tmpTitleAr,_tmpTitleUr,_tmpBodyText,_tmpNormalizedSearchText,_tmpSemanticTags,_tmpReferenceLabel,_tmpTargetType,_tmpTargetId,_tmpTargetSubIndex,_tmpTargetSectionKey)
          _result.add(_item)
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun searchByConceptTag(conceptId: String, limit: Int):
      List<SearchIndexEntity> {
    val _sql: String = """
        |
        |        SELECT * FROM search_index
        |        WHERE semanticTags LIKE '%' || ? || '%'
        |        LIMIT ?
        |        
        """.trimMargin()
    return performSuspending(__db, true, false) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindText(_argIndex, conceptId)
        _argIndex = 2
        _stmt.bindLong(_argIndex, limit.toLong())
        val _columnIndexOfRowid: Int = getColumnIndexOrThrow(_stmt, "rowid")
        val _columnIndexOfDocKey: Int = getColumnIndexOrThrow(_stmt, "docKey")
        val _columnIndexOfCategory: Int = getColumnIndexOrThrow(_stmt, "category")
        val _columnIndexOfFilterGroup: Int = getColumnIndexOrThrow(_stmt, "filterGroup")
        val _columnIndexOfTitleEn: Int = getColumnIndexOrThrow(_stmt, "titleEn")
        val _columnIndexOfTitleAr: Int = getColumnIndexOrThrow(_stmt, "titleAr")
        val _columnIndexOfTitleUr: Int = getColumnIndexOrThrow(_stmt, "titleUr")
        val _columnIndexOfBodyText: Int = getColumnIndexOrThrow(_stmt, "bodyText")
        val _columnIndexOfNormalizedSearchText: Int = getColumnIndexOrThrow(_stmt,
            "normalizedSearchText")
        val _columnIndexOfSemanticTags: Int = getColumnIndexOrThrow(_stmt, "semanticTags")
        val _columnIndexOfReferenceLabel: Int = getColumnIndexOrThrow(_stmt, "referenceLabel")
        val _columnIndexOfTargetType: Int = getColumnIndexOrThrow(_stmt, "targetType")
        val _columnIndexOfTargetId: Int = getColumnIndexOrThrow(_stmt, "targetId")
        val _columnIndexOfTargetSubIndex: Int = getColumnIndexOrThrow(_stmt, "targetSubIndex")
        val _columnIndexOfTargetSectionKey: Int = getColumnIndexOrThrow(_stmt, "targetSectionKey")
        val _result: MutableList<SearchIndexEntity> = mutableListOf()
        while (_stmt.step()) {
          val _item: SearchIndexEntity
          val _tmpRowid: Int
          _tmpRowid = _stmt.getLong(_columnIndexOfRowid).toInt()
          val _tmpDocKey: String
          _tmpDocKey = _stmt.getText(_columnIndexOfDocKey)
          val _tmpCategory: String
          _tmpCategory = _stmt.getText(_columnIndexOfCategory)
          val _tmpFilterGroup: String
          _tmpFilterGroup = _stmt.getText(_columnIndexOfFilterGroup)
          val _tmpTitleEn: String
          _tmpTitleEn = _stmt.getText(_columnIndexOfTitleEn)
          val _tmpTitleAr: String
          _tmpTitleAr = _stmt.getText(_columnIndexOfTitleAr)
          val _tmpTitleUr: String
          _tmpTitleUr = _stmt.getText(_columnIndexOfTitleUr)
          val _tmpBodyText: String
          _tmpBodyText = _stmt.getText(_columnIndexOfBodyText)
          val _tmpNormalizedSearchText: String
          _tmpNormalizedSearchText = _stmt.getText(_columnIndexOfNormalizedSearchText)
          val _tmpSemanticTags: String
          _tmpSemanticTags = _stmt.getText(_columnIndexOfSemanticTags)
          val _tmpReferenceLabel: String
          _tmpReferenceLabel = _stmt.getText(_columnIndexOfReferenceLabel)
          val _tmpTargetType: String
          _tmpTargetType = _stmt.getText(_columnIndexOfTargetType)
          val _tmpTargetId: String
          _tmpTargetId = _stmt.getText(_columnIndexOfTargetId)
          val _tmpTargetSubIndex: Int
          _tmpTargetSubIndex = _stmt.getLong(_columnIndexOfTargetSubIndex).toInt()
          val _tmpTargetSectionKey: String
          _tmpTargetSectionKey = _stmt.getText(_columnIndexOfTargetSectionKey)
          _item =
              SearchIndexEntity(_tmpRowid,_tmpDocKey,_tmpCategory,_tmpFilterGroup,_tmpTitleEn,_tmpTitleAr,_tmpTitleUr,_tmpBodyText,_tmpNormalizedSearchText,_tmpSemanticTags,_tmpReferenceLabel,_tmpTargetType,_tmpTargetId,_tmpTargetSubIndex,_tmpTargetSectionKey)
          _result.add(_item)
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun searchBySubstring(needle: String, limit: Int):
      List<SearchIndexEntity> {
    val _sql: String = """
        |
        |        SELECT * FROM search_index
        |        WHERE normalizedSearchText LIKE '%' || ? || '%'
        |        LIMIT ?
        |        
        """.trimMargin()
    return performSuspending(__db, true, false) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindText(_argIndex, needle)
        _argIndex = 2
        _stmt.bindLong(_argIndex, limit.toLong())
        val _columnIndexOfRowid: Int = getColumnIndexOrThrow(_stmt, "rowid")
        val _columnIndexOfDocKey: Int = getColumnIndexOrThrow(_stmt, "docKey")
        val _columnIndexOfCategory: Int = getColumnIndexOrThrow(_stmt, "category")
        val _columnIndexOfFilterGroup: Int = getColumnIndexOrThrow(_stmt, "filterGroup")
        val _columnIndexOfTitleEn: Int = getColumnIndexOrThrow(_stmt, "titleEn")
        val _columnIndexOfTitleAr: Int = getColumnIndexOrThrow(_stmt, "titleAr")
        val _columnIndexOfTitleUr: Int = getColumnIndexOrThrow(_stmt, "titleUr")
        val _columnIndexOfBodyText: Int = getColumnIndexOrThrow(_stmt, "bodyText")
        val _columnIndexOfNormalizedSearchText: Int = getColumnIndexOrThrow(_stmt,
            "normalizedSearchText")
        val _columnIndexOfSemanticTags: Int = getColumnIndexOrThrow(_stmt, "semanticTags")
        val _columnIndexOfReferenceLabel: Int = getColumnIndexOrThrow(_stmt, "referenceLabel")
        val _columnIndexOfTargetType: Int = getColumnIndexOrThrow(_stmt, "targetType")
        val _columnIndexOfTargetId: Int = getColumnIndexOrThrow(_stmt, "targetId")
        val _columnIndexOfTargetSubIndex: Int = getColumnIndexOrThrow(_stmt, "targetSubIndex")
        val _columnIndexOfTargetSectionKey: Int = getColumnIndexOrThrow(_stmt, "targetSectionKey")
        val _result: MutableList<SearchIndexEntity> = mutableListOf()
        while (_stmt.step()) {
          val _item: SearchIndexEntity
          val _tmpRowid: Int
          _tmpRowid = _stmt.getLong(_columnIndexOfRowid).toInt()
          val _tmpDocKey: String
          _tmpDocKey = _stmt.getText(_columnIndexOfDocKey)
          val _tmpCategory: String
          _tmpCategory = _stmt.getText(_columnIndexOfCategory)
          val _tmpFilterGroup: String
          _tmpFilterGroup = _stmt.getText(_columnIndexOfFilterGroup)
          val _tmpTitleEn: String
          _tmpTitleEn = _stmt.getText(_columnIndexOfTitleEn)
          val _tmpTitleAr: String
          _tmpTitleAr = _stmt.getText(_columnIndexOfTitleAr)
          val _tmpTitleUr: String
          _tmpTitleUr = _stmt.getText(_columnIndexOfTitleUr)
          val _tmpBodyText: String
          _tmpBodyText = _stmt.getText(_columnIndexOfBodyText)
          val _tmpNormalizedSearchText: String
          _tmpNormalizedSearchText = _stmt.getText(_columnIndexOfNormalizedSearchText)
          val _tmpSemanticTags: String
          _tmpSemanticTags = _stmt.getText(_columnIndexOfSemanticTags)
          val _tmpReferenceLabel: String
          _tmpReferenceLabel = _stmt.getText(_columnIndexOfReferenceLabel)
          val _tmpTargetType: String
          _tmpTargetType = _stmt.getText(_columnIndexOfTargetType)
          val _tmpTargetId: String
          _tmpTargetId = _stmt.getText(_columnIndexOfTargetId)
          val _tmpTargetSubIndex: Int
          _tmpTargetSubIndex = _stmt.getLong(_columnIndexOfTargetSubIndex).toInt()
          val _tmpTargetSectionKey: String
          _tmpTargetSectionKey = _stmt.getText(_columnIndexOfTargetSectionKey)
          _item =
              SearchIndexEntity(_tmpRowid,_tmpDocKey,_tmpCategory,_tmpFilterGroup,_tmpTitleEn,_tmpTitleAr,_tmpTitleUr,_tmpBodyText,_tmpNormalizedSearchText,_tmpSemanticTags,_tmpReferenceLabel,_tmpTargetType,_tmpTargetId,_tmpTargetSubIndex,_tmpTargetSectionKey)
          _result.add(_item)
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun getNonQuranSummaryPool(categories: List<String>):
      List<SearchIndexEntity> {
    val _stringBuilder: StringBuilder = StringBuilder()
    _stringBuilder.append("""
        |
        |""".trimMargin())
    _stringBuilder.append("        SELECT * FROM search_index")
    _stringBuilder.append("""
        |
        |""".trimMargin())
    _stringBuilder.append("        WHERE category IN (")
    val _inputSize: Int = categories.size
    appendPlaceholders(_stringBuilder, _inputSize)
    _stringBuilder.append(")")
    _stringBuilder.append("""
        |
        |""".trimMargin())
    _stringBuilder.append("        ")
    val _sql: String = _stringBuilder.toString()
    return performSuspending(__db, true, false) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        for (_item: String in categories) {
          _stmt.bindText(_argIndex, _item)
          _argIndex++
        }
        val _columnIndexOfRowid: Int = getColumnIndexOrThrow(_stmt, "rowid")
        val _columnIndexOfDocKey: Int = getColumnIndexOrThrow(_stmt, "docKey")
        val _columnIndexOfCategory: Int = getColumnIndexOrThrow(_stmt, "category")
        val _columnIndexOfFilterGroup: Int = getColumnIndexOrThrow(_stmt, "filterGroup")
        val _columnIndexOfTitleEn: Int = getColumnIndexOrThrow(_stmt, "titleEn")
        val _columnIndexOfTitleAr: Int = getColumnIndexOrThrow(_stmt, "titleAr")
        val _columnIndexOfTitleUr: Int = getColumnIndexOrThrow(_stmt, "titleUr")
        val _columnIndexOfBodyText: Int = getColumnIndexOrThrow(_stmt, "bodyText")
        val _columnIndexOfNormalizedSearchText: Int = getColumnIndexOrThrow(_stmt,
            "normalizedSearchText")
        val _columnIndexOfSemanticTags: Int = getColumnIndexOrThrow(_stmt, "semanticTags")
        val _columnIndexOfReferenceLabel: Int = getColumnIndexOrThrow(_stmt, "referenceLabel")
        val _columnIndexOfTargetType: Int = getColumnIndexOrThrow(_stmt, "targetType")
        val _columnIndexOfTargetId: Int = getColumnIndexOrThrow(_stmt, "targetId")
        val _columnIndexOfTargetSubIndex: Int = getColumnIndexOrThrow(_stmt, "targetSubIndex")
        val _columnIndexOfTargetSectionKey: Int = getColumnIndexOrThrow(_stmt, "targetSectionKey")
        val _result: MutableList<SearchIndexEntity> = mutableListOf()
        while (_stmt.step()) {
          val _item_1: SearchIndexEntity
          val _tmpRowid: Int
          _tmpRowid = _stmt.getLong(_columnIndexOfRowid).toInt()
          val _tmpDocKey: String
          _tmpDocKey = _stmt.getText(_columnIndexOfDocKey)
          val _tmpCategory: String
          _tmpCategory = _stmt.getText(_columnIndexOfCategory)
          val _tmpFilterGroup: String
          _tmpFilterGroup = _stmt.getText(_columnIndexOfFilterGroup)
          val _tmpTitleEn: String
          _tmpTitleEn = _stmt.getText(_columnIndexOfTitleEn)
          val _tmpTitleAr: String
          _tmpTitleAr = _stmt.getText(_columnIndexOfTitleAr)
          val _tmpTitleUr: String
          _tmpTitleUr = _stmt.getText(_columnIndexOfTitleUr)
          val _tmpBodyText: String
          _tmpBodyText = _stmt.getText(_columnIndexOfBodyText)
          val _tmpNormalizedSearchText: String
          _tmpNormalizedSearchText = _stmt.getText(_columnIndexOfNormalizedSearchText)
          val _tmpSemanticTags: String
          _tmpSemanticTags = _stmt.getText(_columnIndexOfSemanticTags)
          val _tmpReferenceLabel: String
          _tmpReferenceLabel = _stmt.getText(_columnIndexOfReferenceLabel)
          val _tmpTargetType: String
          _tmpTargetType = _stmt.getText(_columnIndexOfTargetType)
          val _tmpTargetId: String
          _tmpTargetId = _stmt.getText(_columnIndexOfTargetId)
          val _tmpTargetSubIndex: Int
          _tmpTargetSubIndex = _stmt.getLong(_columnIndexOfTargetSubIndex).toInt()
          val _tmpTargetSectionKey: String
          _tmpTargetSectionKey = _stmt.getText(_columnIndexOfTargetSectionKey)
          _item_1 =
              SearchIndexEntity(_tmpRowid,_tmpDocKey,_tmpCategory,_tmpFilterGroup,_tmpTitleEn,_tmpTitleAr,_tmpTitleUr,_tmpBodyText,_tmpNormalizedSearchText,_tmpSemanticTags,_tmpReferenceLabel,_tmpTargetType,_tmpTargetId,_tmpTargetSubIndex,_tmpTargetSectionKey)
          _result.add(_item_1)
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun getQuranSurahMetaDocs(): List<SearchIndexEntity> {
    val _sql: String = """
        |
        |        SELECT * FROM search_index
        |        WHERE category = 'QURAN_AYAT' AND targetSectionKey = 'SURAH_META'
        |        
        """.trimMargin()
    return performSuspending(__db, true, false) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        val _columnIndexOfRowid: Int = getColumnIndexOrThrow(_stmt, "rowid")
        val _columnIndexOfDocKey: Int = getColumnIndexOrThrow(_stmt, "docKey")
        val _columnIndexOfCategory: Int = getColumnIndexOrThrow(_stmt, "category")
        val _columnIndexOfFilterGroup: Int = getColumnIndexOrThrow(_stmt, "filterGroup")
        val _columnIndexOfTitleEn: Int = getColumnIndexOrThrow(_stmt, "titleEn")
        val _columnIndexOfTitleAr: Int = getColumnIndexOrThrow(_stmt, "titleAr")
        val _columnIndexOfTitleUr: Int = getColumnIndexOrThrow(_stmt, "titleUr")
        val _columnIndexOfBodyText: Int = getColumnIndexOrThrow(_stmt, "bodyText")
        val _columnIndexOfNormalizedSearchText: Int = getColumnIndexOrThrow(_stmt,
            "normalizedSearchText")
        val _columnIndexOfSemanticTags: Int = getColumnIndexOrThrow(_stmt, "semanticTags")
        val _columnIndexOfReferenceLabel: Int = getColumnIndexOrThrow(_stmt, "referenceLabel")
        val _columnIndexOfTargetType: Int = getColumnIndexOrThrow(_stmt, "targetType")
        val _columnIndexOfTargetId: Int = getColumnIndexOrThrow(_stmt, "targetId")
        val _columnIndexOfTargetSubIndex: Int = getColumnIndexOrThrow(_stmt, "targetSubIndex")
        val _columnIndexOfTargetSectionKey: Int = getColumnIndexOrThrow(_stmt, "targetSectionKey")
        val _result: MutableList<SearchIndexEntity> = mutableListOf()
        while (_stmt.step()) {
          val _item: SearchIndexEntity
          val _tmpRowid: Int
          _tmpRowid = _stmt.getLong(_columnIndexOfRowid).toInt()
          val _tmpDocKey: String
          _tmpDocKey = _stmt.getText(_columnIndexOfDocKey)
          val _tmpCategory: String
          _tmpCategory = _stmt.getText(_columnIndexOfCategory)
          val _tmpFilterGroup: String
          _tmpFilterGroup = _stmt.getText(_columnIndexOfFilterGroup)
          val _tmpTitleEn: String
          _tmpTitleEn = _stmt.getText(_columnIndexOfTitleEn)
          val _tmpTitleAr: String
          _tmpTitleAr = _stmt.getText(_columnIndexOfTitleAr)
          val _tmpTitleUr: String
          _tmpTitleUr = _stmt.getText(_columnIndexOfTitleUr)
          val _tmpBodyText: String
          _tmpBodyText = _stmt.getText(_columnIndexOfBodyText)
          val _tmpNormalizedSearchText: String
          _tmpNormalizedSearchText = _stmt.getText(_columnIndexOfNormalizedSearchText)
          val _tmpSemanticTags: String
          _tmpSemanticTags = _stmt.getText(_columnIndexOfSemanticTags)
          val _tmpReferenceLabel: String
          _tmpReferenceLabel = _stmt.getText(_columnIndexOfReferenceLabel)
          val _tmpTargetType: String
          _tmpTargetType = _stmt.getText(_columnIndexOfTargetType)
          val _tmpTargetId: String
          _tmpTargetId = _stmt.getText(_columnIndexOfTargetId)
          val _tmpTargetSubIndex: Int
          _tmpTargetSubIndex = _stmt.getLong(_columnIndexOfTargetSubIndex).toInt()
          val _tmpTargetSectionKey: String
          _tmpTargetSectionKey = _stmt.getText(_columnIndexOfTargetSectionKey)
          _item =
              SearchIndexEntity(_tmpRowid,_tmpDocKey,_tmpCategory,_tmpFilterGroup,_tmpTitleEn,_tmpTitleAr,_tmpTitleUr,_tmpBodyText,_tmpNormalizedSearchText,_tmpSemanticTags,_tmpReferenceLabel,_tmpTargetType,_tmpTargetId,_tmpTargetSubIndex,_tmpTargetSectionKey)
          _result.add(_item)
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override fun observeHistory(): Flow<List<SearchHistoryEntity>> {
    val _sql: String =
        "SELECT * FROM search_history ORDER BY isFavorite DESC, lastSearchedAt DESC LIMIT 30"
    return createFlow(__db, false, arrayOf("search_history")) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        val _columnIndexOfQuery: Int = getColumnIndexOrThrow(_stmt, "query")
        val _columnIndexOfNormalizedQuery: Int = getColumnIndexOrThrow(_stmt, "normalizedQuery")
        val _columnIndexOfIsFavorite: Int = getColumnIndexOrThrow(_stmt, "isFavorite")
        val _columnIndexOfLastSearchedAt: Int = getColumnIndexOrThrow(_stmt, "lastSearchedAt")
        val _columnIndexOfHitCount: Int = getColumnIndexOrThrow(_stmt, "hitCount")
        val _result: MutableList<SearchHistoryEntity> = mutableListOf()
        while (_stmt.step()) {
          val _item: SearchHistoryEntity
          val _tmpQuery: String
          _tmpQuery = _stmt.getText(_columnIndexOfQuery)
          val _tmpNormalizedQuery: String
          _tmpNormalizedQuery = _stmt.getText(_columnIndexOfNormalizedQuery)
          val _tmpIsFavorite: Boolean
          val _tmp: Int
          _tmp = _stmt.getLong(_columnIndexOfIsFavorite).toInt()
          _tmpIsFavorite = _tmp != 0
          val _tmpLastSearchedAt: Long
          _tmpLastSearchedAt = _stmt.getLong(_columnIndexOfLastSearchedAt)
          val _tmpHitCount: Int
          _tmpHitCount = _stmt.getLong(_columnIndexOfHitCount).toInt()
          _item =
              SearchHistoryEntity(_tmpQuery,_tmpNormalizedQuery,_tmpIsFavorite,_tmpLastSearchedAt,_tmpHitCount)
          _result.add(_item)
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun getHistoryItem(query: String): SearchHistoryEntity? {
    val _sql: String = "SELECT * FROM search_history WHERE query = ? LIMIT 1"
    return performSuspending(__db, true, false) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindText(_argIndex, query)
        val _columnIndexOfQuery: Int = getColumnIndexOrThrow(_stmt, "query")
        val _columnIndexOfNormalizedQuery: Int = getColumnIndexOrThrow(_stmt, "normalizedQuery")
        val _columnIndexOfIsFavorite: Int = getColumnIndexOrThrow(_stmt, "isFavorite")
        val _columnIndexOfLastSearchedAt: Int = getColumnIndexOrThrow(_stmt, "lastSearchedAt")
        val _columnIndexOfHitCount: Int = getColumnIndexOrThrow(_stmt, "hitCount")
        val _result: SearchHistoryEntity?
        if (_stmt.step()) {
          val _tmpQuery: String
          _tmpQuery = _stmt.getText(_columnIndexOfQuery)
          val _tmpNormalizedQuery: String
          _tmpNormalizedQuery = _stmt.getText(_columnIndexOfNormalizedQuery)
          val _tmpIsFavorite: Boolean
          val _tmp: Int
          _tmp = _stmt.getLong(_columnIndexOfIsFavorite).toInt()
          _tmpIsFavorite = _tmp != 0
          val _tmpLastSearchedAt: Long
          _tmpLastSearchedAt = _stmt.getLong(_columnIndexOfLastSearchedAt)
          val _tmpHitCount: Int
          _tmpHitCount = _stmt.getLong(_columnIndexOfHitCount).toInt()
          _result =
              SearchHistoryEntity(_tmpQuery,_tmpNormalizedQuery,_tmpIsFavorite,_tmpLastSearchedAt,_tmpHitCount)
        } else {
          _result = null
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun clearAllDocuments() {
    val _sql: String = "DELETE FROM search_index"
    return performSuspending(__db, false, true) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        _stmt.step()
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun setFavorite(query: String, favorite: Boolean) {
    val _sql: String = "UPDATE search_history SET isFavorite = ? WHERE query = ?"
    return performSuspending(__db, false, true) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        val _tmp: Int = if (favorite) 1 else 0
        _stmt.bindLong(_argIndex, _tmp.toLong())
        _argIndex = 2
        _stmt.bindText(_argIndex, query)
        _stmt.step()
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun deleteHistoryItem(query: String) {
    val _sql: String = "DELETE FROM search_history WHERE query = ?"
    return performSuspending(__db, false, true) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindText(_argIndex, query)
        _stmt.step()
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun clearNonFavoriteHistory() {
    val _sql: String = "DELETE FROM search_history WHERE isFavorite = 0"
    return performSuspending(__db, false, true) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        _stmt.step()
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun clearAllHistory() {
    val _sql: String = "DELETE FROM search_history"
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
