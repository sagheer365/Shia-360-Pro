package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ai.AiCategoryProgress
import com.example.ai.AiContentSettings
import com.example.ai.AiDashboardState
import com.example.ai.AiNotificationFrequency
import com.example.data.local.AiCompletedContentEntity
import com.example.data.local.AiQueueStatus
import com.example.ui.theme.JameelNooriNastaliqFontFamily
import com.example.ui.theme.ScheherazadeNewFontFamily
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Developer / Admin Autonomous AI Infrastructure Monitor.
 *
 * Hidden behind 7 taps on Application Version in Settings -> About so end users
 * experience a 100% zero-configuration app without ever seeing API keys, AI models,
 * backend URLs, or error troubleshooting controls.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AiContentDashboardScreen(
    dashboardState: AiDashboardState,
    isScanning: Boolean,
    isRunningManualBatch: Boolean,
    statusBannerMessage: String?,
    onBack: () -> Unit,
    onScanLibrary: () -> Unit,
    onProcessBatchNow: () -> Unit,
    onPauseProcessing: () -> Unit,
    onResumeProcessing: () -> Unit,
    onRetryFailed: () -> Unit,
    onUpdateSettings: ((AiContentSettings) -> AiContentSettings) -> Unit,
    onMarkHumanReviewed: (String, String) -> Unit
) {
    BackHandler(onBack = onBack)

    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val crimsonColor = if (isDark) Color(0xFFEF5350) else Color(0xFF9E0B0F)
    val goldAccent = if (isDark) Color(0xFFFFD54F) else Color(0xFFB8860B)
    val emeraldAccent = if (isDark) Color(0xFF66BB6A) else Color(0xFF1B5E20)
    val cardBg = if (isDark) Color(0xFF000000) else Color(0xFFFFFFFF)
    val cardBorder = if (isDark) Color(0xFF242424) else Color(0xFFE3DDD5)
    val settings = dashboardState.settings

    var reviewModalItem by remember { mutableStateOf<AiCompletedContentEntity?>(null) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Top Header
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = 2.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("ai_dashboard_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Developer Autonomous AI Monitor",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Zero-Config Multi-Provider Infrastructure & Scholar Review",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(
                        onClick = onScanLibrary,
                        enabled = !isScanning,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("ai_scan_library_icon_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Scan library for missing content",
                            tint = crimsonColor
                        )
                    }
                }
            }

            if (isScanning || isRunningManualBatch || dashboardState.processingCount > 0) {
                LinearProgressIndicator(
                    color = crimsonColor,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            HorizontalDivider(color = crimsonColor.copy(alpha = 0.55f), thickness = 1.5.dp)

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("ai_dashboard_list"),
                contentPadding = PaddingValues(14.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                if (!statusBannerMessage.isNullOrBlank()) {
                    item(key = "ai_status_banner") {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = goldAccent.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, goldAccent.copy(alpha = 0.5f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = statusBannerMessage,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onBackground,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }
                }

                // 1. AUTONOMOUS INFRASTRUCTURE HEALTH & FAILOVER STATUS
                item(key = "autonomous_infra_card") {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = cardBg,
                        border = BorderStroke(1.dp, emeraldAccent.copy(alpha = 0.55f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("ai_autonomous_infra_card")
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CloudDone,
                                    contentDescription = null,
                                    tint = emeraldAccent
                                )
                                Text(
                                    text = "Autonomous Multi-Provider Router",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = emeraldAccent
                                )
                            }

                            val lastSyncLabel = remember(settings.lastSuccessfulSyncMillis) {
                                if (settings.lastSuccessfulSyncMillis <= 0L) "Pending first sync"
                                else SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault())
                                    .format(Date(settings.lastSuccessfulSyncMillis))
                            }
                            val deltaCursorLabel = remember(settings.lastCentralDeltaCursorMillis) {
                                if (settings.lastCentralDeltaCursorMillis <= 0L) "Initial baseline"
                                else SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault())
                                    .format(Date(settings.lastCentralDeltaCursorMillis))
                            }

                            Text(
                                text = "Active Route: ${settings.lastActiveRouteLabel}\n" +
                                    "Failover Chain: Central Gateway (Gemini → DeepSeek → Qwen → Llama) → Keyless Cloud Primary → Backup → Auto-Retry Queue\n" +
                                    "Central Gateway Status: ${if (settings.centralGatewayHealthy) "Connected (Incremental Sync Active)" else "Autonomous Built-In Cloud Mode"}\n" +
                                    "Incremental Delta Cursor: $deltaCursorLabel • Last Sync: $lastSyncLabel\n" +
                                    "Daily Usage: ${dashboardState.dailyRequestsUsed}/${settings.dailyBudget} • Monthly: ${dashboardState.monthlyRequestsUsed}/${settings.monthlyBudget}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                lineHeight = 18.sp
                            )

                            Text(
                                text = "Zero API keys stored in APK • Zero end-user configuration required.",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = emeraldAccent
                            )
                        }
                    }
                }

                // 2. GLOBAL PROGRESS OVERVIEW CARD
                item(key = "global_progress_card") {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = cardBg,
                        border = BorderStroke(1.dp, cardBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("ai_global_progress_card")
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.AutoAwesome,
                                        contentDescription = null,
                                        tint = crimsonColor
                                    )
                                    Column {
                                        Text(
                                            text = "Global Completion Progress",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = dashboardState.estimatedRemainingLabel,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Text(
                                    text = "${dashboardState.globalCompletionPercent}%",
                                    style = MaterialTheme.typography.headlineMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = crimsonColor
                                )
                            }

                            LinearProgressIndicator(
                                progress = { (dashboardState.globalCompletionPercent / 100f).coerceIn(0f, 1f) },
                                color = emeraldAccent,
                                trackColor = MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(10.dp)
                                    .clip(RoundedCornerShape(6.dp))
                            )

                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                MetricBadge("Total Scanned", dashboardState.totalItems.toString(), MaterialTheme.colorScheme.primary)
                                MetricBadge("Completed", dashboardState.completedCount.toString(), emeraldAccent)
                                MetricBadge("Pending", dashboardState.pendingCount.toString(), goldAccent)
                                MetricBadge("Processing", dashboardState.processingCount.toString(), crimsonColor)
                                MetricBadge("Failed", dashboardState.failedCount.toString(), MaterialTheme.colorScheme.error)
                                MetricBadge("Needs Review", dashboardState.needsReviewCount.toString(), Color(0xFFFB8C00))
                            }

                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Button(
                                    onClick = onProcessBatchNow,
                                    enabled = !isRunningManualBatch && !isScanning,
                                    colors = ButtonDefaults.buttonColors(containerColor = crimsonColor),
                                    modifier = Modifier.testTag("ai_process_now_button")
                                ) {
                                    Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(if (isRunningManualBatch) "Syncing..." else "Sync & Process Now")
                                }

                                OutlinedButton(
                                    onClick = {
                                        if (settings.isPaused) onResumeProcessing() else onPauseProcessing()
                                    },
                                    modifier = Modifier.testTag("ai_pause_resume_button")
                                ) {
                                    Icon(
                                        imageVector = if (settings.isPaused) Icons.Default.PlayArrow else Icons.Default.Pause,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(if (settings.isPaused) "Resume Worker" else "Pause Worker")
                                }

                                OutlinedButton(
                                    onClick = onScanLibrary,
                                    enabled = !isScanning,
                                    modifier = Modifier.testTag("ai_scan_now_button")
                                ) {
                                    Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(if (isScanning) "Scanning..." else "Scan Catalog")
                                }

                                if (dashboardState.failedCount > 0) {
                                    OutlinedButton(
                                        onClick = onRetryFailed,
                                        modifier = Modifier.testTag("ai_retry_failed_button")
                                    ) {
                                        Text("Retry Failed (${dashboardState.failedCount})")
                                    }
                                }
                            }
                        }
                    }
                }

                // 3. LIVE PROCESSING MONITOR CARD
                item(key = "live_processing_monitor") {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = cardBg,
                        border = BorderStroke(1.dp, cardBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("ai_live_monitor_card")
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Live Processing Pipeline",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = crimsonColor
                                )
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = crimsonColor.copy(alpha = 0.14f)
                                ) {
                                    Text(
                                        text = dashboardState.activeStageLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = crimsonColor,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }

                            val active = dashboardState.currentlyProcessingItem
                            if (active != null) {
                                Text(
                                    text = "Processing: ${active.titleEn}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                                if (active.titleUr.isNotBlank()) {
                                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                                        Text(
                                            text = active.titleUr,
                                            fontFamily = JameelNooriNastaliqFontFamily,
                                            fontSize = 17.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    }
                                }
                            } else {
                                Text(
                                    text = if (settings.isPaused) {
                                        "Autonomous background worker is paused by administrator."
                                    } else if (dashboardState.pendingCount > 0) {
                                        "Autonomous worker has ${dashboardState.pendingCount} item(s) queued in priority sequence (Duas → Ziyarat → Quran → Tafseer)."
                                    } else {
                                        "All scanned library items are completed and cached offline."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            val stages = listOf(
                                AiQueueStatus.TRANSLATING to "Translating",
                                AiQueueStatus.VALIDATING to "Validating",
                                AiQueueStatus.SAVING_OFFLINE to "Saving Offline",
                                AiQueueStatus.COMPLETED to "Completed"
                            )
                            val activeStageIdx = when (active?.status) {
                                AiQueueStatus.TRANSLATING -> 0
                                AiQueueStatus.VALIDATING -> 1
                                AiQueueStatus.SAVING_OFFLINE -> 2
                                AiQueueStatus.COMPLETED -> 3
                                else -> if (dashboardState.pendingCount == 0 && dashboardState.completedCount > 0) 3 else -1
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                stages.forEachIndexed { idx, (_, label) ->
                                    val isCurrent = idx == activeStageIdx
                                    val isDone = activeStageIdx > idx
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = when {
                                            isCurrent -> crimsonColor
                                            isDone -> emeraldAccent.copy(alpha = 0.2f)
                                            else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                                        },
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = if (isCurrent || isDone) FontWeight.Bold else FontWeight.Normal,
                                            color = if (isCurrent) Color.White else MaterialTheme.colorScheme.onSurface,
                                            textAlign = TextAlign.Center,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // 4. CATEGORY-WISE PROGRESS BREAKDOWN
                item(key = "category_progress_card") {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = cardBg,
                        border = BorderStroke(1.dp, cardBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("ai_category_progress_card")
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = "Category-Wise Offline Completion",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = crimsonColor
                            )
                            CategoryProgressRow(dashboardState.quranTranslationProgress, emeraldAccent)
                            CategoryProgressRow(dashboardState.quranTafseerProgress, goldAccent)
                            CategoryProgressRow(dashboardState.quranExplanationProgress, crimsonColor)
                            HorizontalDivider(color = cardBorder)
                            CategoryProgressRow(dashboardState.duasProgress, emeraldAccent)
                            CategoryProgressRow(dashboardState.ziaratProgress, emeraldAccent)
                            CategoryProgressRow(dashboardState.otherIslamicProgress, goldAccent)
                        }
                    }
                }

                // 5. ADMIN WORKER POLICIES & BUDGET CAPS (NO API KEYS OR MODEL PICKERS)
                item(key = "ai_controls_settings_card") {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = cardBg,
                        border = BorderStroke(1.dp, cardBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("ai_controls_settings_card")
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = "Admin Autonomous Worker Policies",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = crimsonColor
                            )

                            AiToggleRow(
                                title = "Auto Urdu Translations",
                                subtitle = "Automatically complete missing Duas, Ziyarats, Quran ayahs & Masoomeen bios",
                                checked = settings.autoTranslationEnabled,
                                tag = "ai_toggle_auto_translation",
                                onCheckedChange = { v -> onUpdateSettings { it.copy(autoTranslationEnabled = v) } }
                            )
                            AiToggleRow(
                                title = "Auto Quran Tafseer",
                                subtitle = "Generate clearly labeled Urdu Tafseer queued for scholar verification",
                                checked = settings.autoTafseerEnabled,
                                tag = "ai_toggle_auto_tafseer",
                                onCheckedChange = { v -> onUpdateSettings { it.copy(autoTafseerEnabled = v) } }
                            )
                            AiToggleRow(
                                title = "Background Sync Worker",
                                subtitle = "Run incremental central sync & autonomous fallback via WorkManager",
                                checked = settings.backgroundProcessingEnabled,
                                tag = "ai_toggle_background",
                                onCheckedChange = { v -> onUpdateSettings { it.copy(backgroundProcessingEnabled = v) } }
                            )
                            AiToggleRow(
                                title = "Wi-Fi Only Sync",
                                subtitle = "Defer background content updates until unmetered Wi-Fi is connected",
                                checked = settings.wifiOnly,
                                tag = "ai_toggle_wifi_only",
                                onCheckedChange = { v -> onUpdateSettings { it.copy(wifiOnly = v) } }
                            )

                            HorizontalDivider(color = cardBorder)

                            Text(
                                text = "Local Fallback Request Budget Limits",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                            BudgetStepperRow(
                                label = "Daily Request Cap",
                                value = settings.dailyBudget,
                                onDecrement = {
                                    onUpdateSettings { it.copy(dailyBudget = (it.dailyBudget - 10).coerceAtLeast(10)) }
                                },
                                onIncrement = {
                                    onUpdateSettings { it.copy(dailyBudget = (it.dailyBudget + 10).coerceAtMost(500)) }
                                }
                            )
                            BudgetStepperRow(
                                label = "Monthly Request Cap",
                                value = settings.monthlyBudget,
                                onDecrement = {
                                    onUpdateSettings { it.copy(monthlyBudget = (it.monthlyBudget - 50).coerceAtLeast(50)) }
                                },
                                onIncrement = {
                                    onUpdateSettings { it.copy(monthlyBudget = (it.monthlyBudget + 50).coerceAtMost(10_000)) }
                                }
                            )

                            HorizontalDivider(color = cardBorder)

                            Text(
                                text = "Completion Notification Frequency",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                AiNotificationFrequency.entries.forEach { freq ->
                                    val selected = settings.notificationFrequency == freq
                                    FilterChip(
                                        selected = selected,
                                        onClick = { onUpdateSettings { it.copy(notificationFrequency = freq) } },
                                        label = { Text(freq.label, fontSize = 12.sp) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = crimsonColor,
                                            selectedLabelColor = Color.White
                                        )
                                    )
                                }
                            }

                            HorizontalDivider(color = cardBorder)

                            TextButton(
                                onClick = {
                                    onUpdateSettings { it.copy(developerMonitorUnlocked = false) }
                                    onBack()
                                }
                            ) {
                                Text("Hide Developer Monitor from Settings")
                            }
                        }
                    }
                }

                // 6. SCHOLAR / HUMAN REVIEW QUEUE
                if (dashboardState.reviewQueueItems.isNotEmpty()) {
                    item(key = "ai_review_queue_card") {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = cardBg,
                            border = BorderStroke(1.dp, goldAccent.copy(alpha = 0.6f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("ai_review_queue_card")
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(Icons.Default.VerifiedUser, contentDescription = null, tint = goldAccent)
                                    Text(
                                        text = "Pending Scholar Review (${dashboardState.needsReviewCount})",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Text(
                                    text = "AI-generated Quran Tafseer and flagged translations require scholar/admin review before being marked verified.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )

                                dashboardState.reviewQueueItems.take(8).forEach { completed ->
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(12.dp))
                                            .clickable { reviewModalItem = completed }
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(12.dp),
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Text(
                                                text = completed.titleEn,
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.Bold
                                            )
                                            val previewUrdu = completed.urduTafseer.ifBlank { completed.urduTranslation }
                                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                                                Text(
                                                    text = previewUrdu,
                                                    fontFamily = JameelNooriNastaliqFontFamily,
                                                    fontSize = 15.sp,
                                                    maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.fillMaxWidth()
                                                )
                                            }
                                            Text(
                                                text = "Tap to inspect & verify • ${completed.aiProvider}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = crimsonColor
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // 7. RECENTLY SAVED OFFLINE CONTENT
                if (dashboardState.recentCompleted.isNotEmpty()) {
                    item(key = "ai_recent_completed_card") {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = cardBg,
                            border = BorderStroke(1.dp, cardBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(Icons.Default.CheckCircle, contentDescription = null, tint = emeraldAccent)
                                    Text(
                                        text = "Recently Synced Offline (${dashboardState.completedCount})",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                dashboardState.recentCompleted.take(8).forEach { item ->
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable { reviewModalItem = item }
                                    ) {
                                        Column(modifier = Modifier.padding(10.dp)) {
                                            Text(
                                                text = item.titleEn,
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                            Text(
                                                text = "Status: ${item.verificationStatus} • ${item.aiProvider} (${item.modelName})",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // 8. AUTO-RETRYING DIAGNOSTICS
                if (dashboardState.failedItems.isNotEmpty()) {
                    item(key = "ai_failed_items_card") {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = cardBg,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.6f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            Icons.Default.ErrorOutline,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.error
                                        )
                                        Text(
                                            text = "Auto-Retry Diagnostics (${dashboardState.failedCount})",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.error
                                        )
                                    }
                                    TextButton(onClick = onRetryFailed) {
                                        Text("Retry Now")
                                    }
                                }
                                dashboardState.failedItems.take(8).forEach { failed ->
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .background(
                                                MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.25f),
                                                RoundedCornerShape(10.dp)
                                            )
                                            .padding(10.dp)
                                    ) {
                                        Text(
                                            text = "${failed.titleEn} (Auto-retries: ${failed.retryCount})",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = failed.lastError.ifBlank { "Scheduled for automatic background retry" },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.error
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    val activeReview = reviewModalItem
    if (activeReview != null) {
        AlertDialog(
            onDismissRequest = { reviewModalItem = null },
            title = {
                Text(
                    text = activeReview.titleEn,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Original Arabic (Protected & Unmodified):",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold
                    )
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                        Text(
                            text = activeReview.originalArabic.take(500),
                            fontFamily = ScheherazadeNewFontFamily,
                            fontSize = 18.sp,
                            lineHeight = 28.sp,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    HorizontalDivider()
                    val generatedUrdu = activeReview.urduTafseer.ifBlank { activeReview.urduTranslation }
                    Text(
                        text = if (activeReview.urduTafseer.isNotBlank()) "AI-Generated Urdu Tafseer:" else "AI Urdu Translation:",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold
                    )
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                        Text(
                            text = generatedUrdu.take(900),
                            fontFamily = JameelNooriNastaliqFontFamily,
                            fontSize = 17.sp,
                            lineHeight = 28.sp,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    Text(
                        text = "Status: ${activeReview.verificationStatus}\n" +
                            "Sources: ${activeReview.sourceReferences}\n" +
                            "Route: ${activeReview.aiProvider} • ${activeReview.modelName}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onMarkHumanReviewed(activeReview.contentId, "Reviewed by administrator")
                        reviewModalItem = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = emeraldAccent)
                ) {
                    Text("Mark Human Reviewed")
                }
            },
            dismissButton = {
                TextButton(onClick = { reviewModalItem = null }) {
                    Text("Close")
                }
            }
        )
    }
}

@Composable
private fun MetricBadge(label: String, value: String, color: Color) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = color.copy(alpha = 0.13f),
        border = BorderStroke(0.8.dp, color.copy(alpha = 0.35f))
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold,
                color = color
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun CategoryProgressRow(progress: AiCategoryProgress, barColor: Color) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = progress.label,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = "${progress.completed}/${progress.total} (${progress.percent}%)",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = barColor
            )
        }
        LinearProgressIndicator(
            progress = { progress.fraction },
            color = barColor,
            trackColor = MaterialTheme.colorScheme.surfaceVariant,
            modifier = Modifier
                .fillMaxWidth()
                .height(7.dp)
                .clip(RoundedCornerShape(4.dp))
        )
        Text(
            text = "Completed: ${progress.completed} • Pending: ${progress.pending} • Retrying: ${progress.failed}",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun AiToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    tag: String,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(text = title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
            Text(text = subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(tag)
        )
    }
}

@Composable
private fun BudgetStepperRow(
    label: String,
    value: Int,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = label, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            IconButton(
                onClick = onDecrement,
                modifier = Modifier
                    .size(40.dp)
                    .background(MaterialTheme.colorScheme.surfaceVariant, CircleShape)
            ) {
                Icon(Icons.Default.Remove, contentDescription = "Decrease $label")
            }
            Text(
                text = value.toString(),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.width(48.dp),
                textAlign = TextAlign.Center
            )
            IconButton(
                onClick = onIncrement,
                modifier = Modifier
                    .size(40.dp)
                    .background(MaterialTheme.colorScheme.surfaceVariant, CircleShape)
            ) {
                Icon(Icons.Default.Add, contentDescription = "Increase $label")
            }
        }
    }
}
