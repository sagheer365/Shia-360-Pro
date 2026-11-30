package com.example.ai

import android.content.Context
import com.example.data.local.AiCompletedContentEntity
import com.example.data.local.AiContentCategory
import com.example.data.local.AiContentDao
import com.example.data.local.AiContentQueueEntity
import com.example.data.local.AiQueueStatus
import com.example.data.local.AiUsageMetricEntity
import com.example.data.local.AiVerificationStatus
import com.example.data.local.ShiaAppDatabase
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

data class AiCategoryProgress(
    val label: String,
    val total: Int,
    val completed: Int,
    val pending: Int,
    val failed: Int
) {
    val percent: Int
        get() = if (total <= 0) 100 else ((completed * 100f) / total.toFloat()).toInt().coerceIn(0, 100)

    val fraction: Float
        get() = if (total <= 0) 1f else (completed.toFloat() / total.toFloat()).coerceIn(0f, 1f)
}

data class AiDashboardState(
    val settings: AiContentSettings = AiContentSettings(),
    val totalItems: Int = 0,
    val completedCount: Int = 0,
    val pendingCount: Int = 0,
    val processingCount: Int = 0,
    val failedCount: Int = 0,
    val needsReviewCount: Int = 0,
    val verifiedCount: Int = 0,
    val globalCompletionPercent: Int = 0,
    // Newly Added Offline Report Counters (from ai_completed_content)
    val totalNewlyAddedCount: Int = 0,
    val newlyAddedTodayCount: Int = 0,
    val newlyAddedDuasCount: Int = 0,
    val newlyAddedUniqueDuasCount: Int = 0,
    val newlyAddedZiaratCount: Int = 0,
    val newlyAddedUniqueZiaratCount: Int = 0,
    val newlyAddedQuranTranslationsCount: Int = 0,
    val newlyAddedQuranTafseerCount: Int = 0,
    val newlyAddedOtherCount: Int = 0,
    // A. Quran Progress
    val quranTranslationProgress: AiCategoryProgress = AiCategoryProgress("Quran Urdu Translations", 0, 0, 0, 0),
    val quranTafseerProgress: AiCategoryProgress = AiCategoryProgress("Quran Urdu Tafseer", 0, 0, 0, 0),
    val quranExplanationProgress: AiCategoryProgress = AiCategoryProgress("Quran Explanations & Topics", 0, 0, 0, 0),
    // B. Duas Progress
    val duasProgress: AiCategoryProgress = AiCategoryProgress("Duas (Supplications)", 0, 0, 0, 0),
    // C. Ziyarat Progress
    val ziaratProgress: AiCategoryProgress = AiCategoryProgress("Ziyarat (Salutations)", 0, 0, 0, 0),
    // D. Other Islamic Content Progress
    val otherIslamicProgress: AiCategoryProgress = AiCategoryProgress("Masoomeen & Islamic Events", 0, 0, 0, 0),
    // Live Processing Monitor
    val currentlyProcessingItem: AiContentQueueEntity? = null,
    val activeStageLabel: String = "Idle",
    val estimatedRemainingLabel: String = "Up to date",
    val dailyRequestsUsed: Int = 0,
    val monthlyRequestsUsed: Int = 0,
    val budgetExhausted: Boolean = false,
    val recentCompleted: List<AiCompletedContentEntity> = emptyList(),
    val failedItems: List<AiContentQueueEntity> = emptyList(),
    val reviewQueueItems: List<AiCompletedContentEntity> = emptyList()
)

/**
 * Observes live Room database tables and calculates accurate, real-time progress metrics
 * for the Global AI Progress Dashboard (never mocked or hardcoded).
 */
class TranslationProgressManager(
    context: Context,
    private val aiDao: AiContentDao = ShiaAppDatabase.getInstance(context).aiContentDao()
) {
    private val appContext = context.applicationContext

    fun observeDashboardState(): Flow<AiDashboardState> {
        return combine(
            aiDao.observeAllQueueItems(),
            aiDao.observeAllCompleted(),
            aiDao.observeCurrentlyProcessingItem(),
            aiDao.observeAllUsageMetrics(),
            AiSettingsStore.observe(appContext)
        ) { queue, completed, activeItem, usageMetrics, settings ->
            buildDashboardState(
                queue = queue,
                completed = completed,
                activeItem = activeItem,
                usageMetrics = usageMetrics,
                settings = settings
            )
        }
    }

    private fun buildDashboardState(
        queue: List<AiContentQueueEntity>,
        completed: List<AiCompletedContentEntity>,
        activeItem: AiContentQueueEntity?,
        usageMetrics: List<AiUsageMetricEntity>,
        settings: AiContentSettings
    ): AiDashboardState {
        val total = queue.size
        val completedCount = queue.count { it.status == AiQueueStatus.COMPLETED }
        val processingCount = queue.count {
            it.status == AiQueueStatus.TRANSLATING ||
                it.status == AiQueueStatus.VALIDATING ||
                it.status == AiQueueStatus.SAVING_OFFLINE
        }
        val failedItems = queue.filter { it.status == AiQueueStatus.FAILED }
        val pendingCount = queue.count { it.status == AiQueueStatus.PENDING || it.status == AiQueueStatus.PAUSED }
        val reviewQueue = completed.filter { it.verificationStatus == AiVerificationStatus.AI_GENERATED }
        val verifiedCount = completed.count {
            it.verificationStatus == AiVerificationStatus.AUTOMATICALLY_VALIDATED ||
                it.verificationStatus == AiVerificationStatus.HUMAN_REVIEWED ||
                it.verificationStatus == AiVerificationStatus.SCHOLAR_APPROVED
        }

        val globalPct = if (total == 0) {
            100
        } else {
            ((completedCount * 100f) / total.toFloat()).toInt().coerceIn(0, 100)
        }

        val startOfTodayMillis = LocalDate.now()
            .atStartOfDay(ZoneId.systemDefault())
            .toInstant()
            .toEpochMilli()

        val newlyAddedTodayCount = completed.count { it.processedAtMillis >= startOfTodayMillis }
        val duaCompleted = completed.filter { it.category == AiContentCategory.DUA }
        val ziaratCompleted = completed.filter { it.category == AiContentCategory.ZIARAT }
        val newlyAddedQuranTranslationsCount = completed.count { it.category == AiContentCategory.QURAN_TRANSLATION }
        val newlyAddedQuranTafseerCount = completed.count {
            it.category == AiContentCategory.QURAN_TAFSEER || it.category == AiContentCategory.QURAN_EXPLANATION
        }
        val newlyAddedOtherCount = completed.count {
            it.category == AiContentCategory.MASUM_BIO || it.category == AiContentCategory.ISLAMIC_EVENT
        }

        val todayKey = currentDayPeriodKey()
        val monthKey = currentMonthPeriodKey()
        val dailyUsed = usageMetrics.filter { it.periodKey == todayKey }.sumOf { it.requestCount }
        val monthlyUsed = usageMetrics.filter { it.periodKey == monthKey }.sumOf { it.requestCount }
        val budgetExhausted = dailyUsed >= settings.dailyBudget || monthlyUsed >= settings.monthlyBudget

        val stageLabel = when {
            activeItem != null -> when (activeItem.status) {
                AiQueueStatus.TRANSLATING -> "Translating"
                AiQueueStatus.VALIDATING -> "Validating"
                AiQueueStatus.SAVING_OFFLINE -> "Saving Offline"
                AiQueueStatus.COMPLETED -> "Completed"
                else -> "Processing"
            }
            settings.isPaused -> "Paused"
            budgetExhausted -> "Budget Limit Reached"
            pendingCount > 0 -> "Queued ($pendingCount waiting)"
            else -> "Completed"
        }

        val remainingCount = pendingCount + processingCount
        val estimatedLabel = when {
            remainingCount == 0 -> "All scanned items complete"
            else -> {
                val estMinutes = ((remainingCount * 6) / 60).coerceAtLeast(1)
                if (estMinutes < 60) "~$estMinutes min ($remainingCount items left)"
                else "~${estMinutes / 60}h ${estMinutes % 60}m ($remainingCount items left)"
            }
        }

        return AiDashboardState(
            settings = settings,
            totalItems = total,
            completedCount = completedCount,
            pendingCount = pendingCount,
            processingCount = processingCount,
            failedCount = failedItems.size,
            needsReviewCount = reviewQueue.size,
            verifiedCount = verifiedCount,
            globalCompletionPercent = globalPct,
            totalNewlyAddedCount = completed.size,
            newlyAddedTodayCount = newlyAddedTodayCount,
            newlyAddedDuasCount = duaCompleted.size,
            newlyAddedUniqueDuasCount = duaCompleted.asSequence().map { it.parentId }.distinct().count(),
            newlyAddedZiaratCount = ziaratCompleted.size,
            newlyAddedUniqueZiaratCount = ziaratCompleted.asSequence().map { it.parentId }.distinct().count(),
            newlyAddedQuranTranslationsCount = newlyAddedQuranTranslationsCount,
            newlyAddedQuranTafseerCount = newlyAddedQuranTafseerCount,
            newlyAddedOtherCount = newlyAddedOtherCount,
            quranTranslationProgress = calcProgress(queue, "Quran Urdu Translations", setOf(AiContentCategory.QURAN_TRANSLATION)),
            quranTafseerProgress = calcProgress(queue, "Quran Urdu Tafseer", setOf(AiContentCategory.QURAN_TAFSEER)),
            quranExplanationProgress = calcProgress(queue, "Quran Explanations & Topics", setOf(AiContentCategory.QURAN_EXPLANATION)),
            duasProgress = calcProgress(queue, "Duas (Supplications)", setOf(AiContentCategory.DUA)),
            ziaratProgress = calcProgress(queue, "Ziyarat (Salutations)", setOf(AiContentCategory.ZIARAT)),
            otherIslamicProgress = calcProgress(
                queue,
                "Masoomeen & Islamic Events",
                setOf(AiContentCategory.MASUM_BIO, AiContentCategory.ISLAMIC_EVENT)
            ),
            currentlyProcessingItem = activeItem,
            activeStageLabel = stageLabel,
            estimatedRemainingLabel = estimatedLabel,
            dailyRequestsUsed = dailyUsed,
            monthlyRequestsUsed = monthlyUsed,
            budgetExhausted = budgetExhausted,
            recentCompleted = completed.take(40),
            failedItems = failedItems.take(20),
            reviewQueueItems = reviewQueue.take(30)
        )
    }

    private fun calcProgress(
        queue: List<AiContentQueueEntity>,
        label: String,
        categories: Set<String>
    ): AiCategoryProgress {
        val subset = queue.filter { it.category in categories }
        val completed = subset.count { it.status == AiQueueStatus.COMPLETED }
        val failed = subset.count { it.status == AiQueueStatus.FAILED }
        val pending = subset.size - completed - failed
        return AiCategoryProgress(
            label = label,
            total = subset.size,
            completed = completed,
            pending = pending.coerceAtLeast(0),
            failed = failed
        )
    }

    companion object {
        fun currentDayPeriodKey(): String = "DAY:${LocalDate.now().format(DateTimeFormatter.ISO_LOCAL_DATE)}"
        fun currentMonthPeriodKey(): String = "MONTH:${LocalDate.now().format(DateTimeFormatter.ofPattern("yyyy-MM"))}"
    }
}
