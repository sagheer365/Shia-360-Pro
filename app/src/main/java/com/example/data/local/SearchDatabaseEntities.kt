package com.example.data.local

import androidx.room.ColumnInfo
import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Fts4
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow


@Entity(
    tableName = "search_index",
    indices = [
        Index(value = ["docKey"], unique = true),
        Index(value = ["category"]),
        Index(value = ["filterGroup"])
    ]
)
data class SearchIndexEntity(
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "rowid")
    val rowid: Int = 0,
    val docKey: String,
    val category: String,
    val filterGroup: String,
    val titleEn: String,
    val titleAr: String,
    val titleUr: String,
    val bodyText: String,
    val normalizedSearchText: String,
    val semanticTags: String,
    val referenceLabel: String,
    val targetType: String,
    val targetId: String,
    val targetSubIndex: Int,
    val targetSectionKey: String
)

@Fts4(contentEntity = SearchIndexEntity::class)
@Entity(tableName = "search_index_fts")
data class SearchIndexFtsEntity(
    val titleEn: String,
    val titleAr: String,
    val titleUr: String,
    val bodyText: String,
    val normalizedSearchText: String,
    val semanticTags: String,
    val referenceLabel: String
)

@Entity(tableName = "search_index_meta")
data class SearchIndexMetaEntity(
    @PrimaryKey val metaId: String = "singleton",
    val contentHash: String,
    val documentCount: Int,
    val indexedAtMillis: Long
)

@Entity(tableName = "search_history")
data class SearchHistoryEntity(
    @PrimaryKey val query: String,
    val normalizedQuery: String,
    val isFavorite: Boolean = false,
    val lastSearchedAt: Long,
    val hitCount: Int = 1
)

@Dao
interface SearchDao {

    @Query("SELECT * FROM search_index_meta WHERE metaId = 'singleton' LIMIT 1")
    suspend fun getMeta(): SearchIndexMetaEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMeta(meta: SearchIndexMetaEntity)

    @Query("SELECT COUNT(*) FROM search_index")
    suspend fun countDocuments(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAllDocuments(docs: List<SearchIndexEntity>)

    @Query("DELETE FROM search_index")
    suspend fun clearAllDocuments()

    @Transaction
    suspend fun replaceAllDocumentsAndMeta(
        docs: List<SearchIndexEntity>,
        meta: SearchIndexMetaEntity
    ) {
        clearAllDocuments()
        for (chunk in docs.chunked(500)) {
            insertAllDocuments(chunk)
        }
        upsertMeta(meta)
    }


    @Query(
        """
        SELECT search_index.* FROM search_index
        JOIN search_index_fts ON search_index.rowid = search_index_fts.rowid
        WHERE search_index_fts MATCH :ftsQuery
        LIMIT :limit
        """
    )
    suspend fun searchFts(ftsQuery: String, limit: Int = 250): List<SearchIndexEntity>

    @Query(
        """
        SELECT * FROM search_index
        WHERE semanticTags LIKE '%' || :conceptId || '%'
        LIMIT :limit
        """
    )
    suspend fun searchByConceptTag(conceptId: String, limit: Int = 120): List<SearchIndexEntity>

    @Query(
        """
        SELECT * FROM search_index
        WHERE normalizedSearchText LIKE '%' || :needle || '%'
        LIMIT :limit
        """
    )
    suspend fun searchBySubstring(needle: String, limit: Int = 200): List<SearchIndexEntity>

    @Query(
        """
        SELECT * FROM search_index
        WHERE category IN (:categories)
        """
    )
    suspend fun getNonQuranSummaryPool(categories: List<String>): List<SearchIndexEntity>

    @Query(
        """
        SELECT * FROM search_index
        WHERE category = 'QURAN_AYAT' AND targetSectionKey = 'SURAH_META'
        """
    )
    suspend fun getQuranSurahMetaDocs(): List<SearchIndexEntity>

    // History & Favorites
    @Query("SELECT * FROM search_history ORDER BY isFavorite DESC, lastSearchedAt DESC LIMIT 30")
    fun observeHistory(): Flow<List<SearchHistoryEntity>>

    @Query("SELECT * FROM search_history WHERE query = :query LIMIT 1")
    suspend fun getHistoryItem(query: String): SearchHistoryEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertHistory(item: SearchHistoryEntity)

    @Query("UPDATE search_history SET isFavorite = :favorite WHERE query = :query")
    suspend fun setFavorite(query: String, favorite: Boolean)

    @Query("DELETE FROM search_history WHERE query = :query")
    suspend fun deleteHistoryItem(query: String)

    @Query("DELETE FROM search_history WHERE isFavorite = 0")
    suspend fun clearNonFavoriteHistory()

    @Query("DELETE FROM search_history")
    suspend fun clearAllHistory()
}
