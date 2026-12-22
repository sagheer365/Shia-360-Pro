package com.example.search

import com.example.data.model.Surah

enum class SearchCategory(val displayLabel: String, val filterGroup: SearchFilterGroup) {
    QURAN_AYAT("Quran", SearchFilterGroup.QURAN),
    DUAS("Dua", SearchFilterGroup.DUA),
    ZIARAT("Ziyarat", SearchFilterGroup.ZIARAT),
    AMAAL("Amal", SearchFilterGroup.AMAL),
    MASAIL("Masala", SearchFilterGroup.MASAIL),
    NAMAZ("Namaz", SearchFilterGroup.NAMAZ),
    HADITH("Hadith", SearchFilterGroup.HADITH),
    MASUMEEN("14 Masumeen", SearchFilterGroup.HISTORY),
    SHUHADA_KARBALA("Shuhada-e-Karbala", SearchFilterGroup.HISTORY),
    ISLAMIC_CALENDAR("Islamic Calendar", SearchFilterGroup.OTHER),
    OTHER("Other Content", SearchFilterGroup.OTHER)
}

enum class SearchFilterGroup(val label: String) {
    ALL("All"),
    QURAN("Quran"),
    DUA("Dua"),
    ZIARAT("Ziyarat"),
    AMAL("Amal"),
    MASAIL("Masail"),
    NAMAZ("Namaz"),
    HADITH("Hadith"),
    HISTORY("History"),
    OTHER("Other")
}

enum class SearchSyncStatus(val label: String) {
    AVAILABLE_OFFLINE("Available Offline"),
    SEARCHING_ONLINE("Searching Online"),
    WAITING_FOR_INTERNET("Waiting for Internet"),
    DOWNLOADING("Downloading"),
    SAVED_OFFLINE("Saved Offline")
}

sealed interface SearchNavigationTarget {
    data class QuranAyat(val surahNumber: Int, val ayahNumber: Int) : SearchNavigationTarget
    data class DuaZiarat(val entryId: String, val verseIndex: Int, val preferredTab: String = "") : SearchNavigationTarget
    data class Namaz(val namazId: String, val stepIndex: Int) : SearchNavigationTarget
    data class Amal(val amalId: String, val itemIndex: Int) : SearchNavigationTarget
    data class AmalPdfPage(
        val itemId: String,
        val pdfPageNumber: Int,
        val titleUr: String,
        val questionUr: String
    ) : SearchNavigationTarget
    data class MasumBiography(val masumOrder: Int, val sectionKey: String = "bio") : SearchNavigationTarget
    data class IslamicEvent(val eventId: String) : SearchNavigationTarget
}

enum class MatchType(val rankWeight: Int, val badgeLabel: String) {
    QURAN_REFERENCE(10_000, "Direct Reference"),
    EXACT_PHRASE(2_200, "Exact Match"),
    TOKEN_MATCH(1_700, "Exact Word"),
    PARTIAL_MATCH(1_250, "Partial / Stem"),
    TRANSLATION_MATCH(950, "Translation Match"),
    SEMANTIC_CONCEPT(620, "Synonym / Concept"),
    FUZZY_MATCH(340, "Fuzzy Match")
}

data class SmartTopicInsight(
    val id: String,
    val titleEn: String,
    val titleUr: String,
    val titleAr: String,
    val sectionKind: TopicSectionKind,
    val isDirectQuranMention: Boolean,
    val mentionClarityEn: String,
    val mentionClarityUr: String,
    val summaryEn: String,
    val summaryUr: String,
    val tafseerSummaryEn: String,
    val tafseerSummaryUr: String,
    val relatedTopics: List<String>,
    val verseCount: Int,
    val sourceLabel: String,
    val isFromOnlineCache: Boolean = false,
    val normalizedQuery: String = "",
    val needsReview: Boolean = false
)

data class PendingSearchRecord(
    val normalizedQuery: String,
    val originalQuery: String,
    val status: String,
    val resultCount: Int,
    val sourceSummary: String,
    val createdAtMillis: Long,
    val errorMessage: String = ""
)

data class UnreviewedTopicReview(
    val normalizedQuery: String,
    val originalQuery: String,
    val displayTitleEn: String,
    val displayTitleUr: String,
    val verseCount: Int,
    val isDirectQuranMention: Boolean,
    val mentionNoteUr: String,
    val availableTranslations: String,
    val sourceLabel: String
)

data class UniversalSearchResult(
    val docKey: String,
    val category: SearchCategory,
    val titleEn: String,
    val titleAr: String,
    val titleUr: String,
    val previewSnippet: String,
    val referenceLabel: String,
    val matchedTerms: List<String>,
    val matchType: MatchType,
    val relevanceScore: Int,
    val target: SearchNavigationTarget,
    val arabicText: String = "",
    val urduTranslation: String = "",
    val englishTranslation: String = "",
    val surahNumber: Int? = null,
    val ayahNumber: Int? = null,
    val surahNameAr: String = "",
    val surahNameUr: String = "",
    val surahNameEn: String = "",
    val shortTafseer: String = "",
    val eventContext: String = "",
    val isDirectQuranMention: Boolean? = null,
    val relatedReferences: List<String> = emptyList(),
    val masalaSourceName: String = "",
    val masalaBookName: String = "",
    val masalaChapter: String = "",
    val masalaNumberLabel: String = "",
    val masalaPdfPageNumber: Int? = null,
    val masalaOfficialUrl: String = "",
    val masalaVerificationStatus: String = ""
)

data class ParsedQuranReference(
    val surah: Surah?,
    val requestedSurahNumber: Int?,
    val ayahNumber: Int?,
    val isValid: Boolean,
    val validationMessage: String? = null
)

data class SearchHistoryRecord(
    val query: String,
    val isFavorite: Boolean,
    val lastSearchedAt: Long
)

data class SearchSuggestionItem(
    val text: String,
    val subtitle: String,
    val isCompletion: Boolean = true
)

data class UniversalSearchResponse(
    val query: String,
    val parsedQuranRef: ParsedQuranReference? = null,
    val results: List<UniversalSearchResult> = emptyList(),
    val categoryCounts: Map<SearchCategory, Int> = emptyMap(),
    val filterCounts: Map<SearchFilterGroup, Int> = emptyMap(),
    val expandedConcepts: List<String> = emptyList(),
    val topicInsights: List<SmartTopicInsight> = emptyList(),
    val relatedTopicSuggestions: List<String> = emptyList(),
    val isOfflineIncomplete: Boolean = false,
    val hasSavedOnlineTopic: Boolean = false,
    val elapsedMs: Long = 0L,
    val errorMessage: String? = null,
    val autoCorrectedQuery: String? = null
)
