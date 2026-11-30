package com.example.ai

import android.content.Context
import android.util.Log
import com.example.BuildConfig
import com.example.data.local.AiCompletedContentEntity
import com.example.data.local.AiContentDao
import com.example.data.local.AiContentQueueEntity
import com.example.data.local.AiQueueStatus
import com.example.data.local.AiVerificationStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

private const val TAG = "CentralContentSync"

data class CentralDeltaSyncResult(
    val gatewayConfigured: Boolean,
    val gatewayReachable: Boolean,
    val downloadedCount: Int,
    val uploadedQueueCount: Int
)

/**
 * Developer-preconfigured client for the Centralized Shia Autonomous AI Gateway.
 *
 * - Reads endpoint strictly from build-time BuildConfig (zero user configuration).
 * - Never transmits personal user data — only catalog content IDs & Arabic religious text.
 * - Performs incremental delta sync (?since=<cursor_ms>) so already-synced translations
 *   and Tafseer are never re-downloaded.
 * - Submits locally detected missing content IDs so the central backend keeps processing
 *   even after the user closes the Android app.
 */
class CentralContentSyncClient(private val context: Context) {

    private val appContext = context.applicationContext

    private val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(12, TimeUnit.SECONDS)
            .readTimeout(55, TimeUnit.SECONDS)
            .writeTimeout(20, TimeUnit.SECONDS)
            .build()
    }

    private fun configuredGatewayUrl(): String {
        val raw = BuildConfig.SHIA_AI_GATEWAY_URL.trim().trimEnd('/')
        if (raw.isBlank() || raw.equals("UNCONFIGURED", ignoreCase = true)) return ""
        // Enforce HTTPS for production gateways; allow localhost/emulator HTTP strictly for local dev
        val validScheme = raw.startsWith("https://") ||
            raw.startsWith("http://10.0.2.2") ||
            raw.startsWith("http://localhost") ||
            raw.startsWith("http://127.0.0.1")
        return if (validScheme) raw else ""
    }

    private fun configuredClientToken(): String {
        val raw = BuildConfig.SHIA_AI_GATEWAY_CLIENT_TOKEN.trim()
        return if (raw.equals("UNCONFIGURED", ignoreCase = true)) "" else raw
    }

    fun isConfigured(): Boolean = configuredGatewayUrl().isNotBlank()

    private fun Request.Builder.withGatewayAuth(): Request.Builder {
        header("Accept", "application/json")
        val token = configuredClientToken()
        if (token.isNotBlank()) {
            header("Authorization", "Bearer $token")
        }
        return this
    }

    /**
     * Pulls only newly completed & validated translations/Tafseer from the centralized
     * backend database since [AiContentSettings.lastCentralDeltaCursorMillis] and stores
     * them permanently in Room for 100% offline access.
     */
    suspend fun syncWithCentralDatabase(aiDao: AiContentDao): CentralDeltaSyncResult =
        withContext(Dispatchers.IO) {
            val baseUrl = configuredGatewayUrl()
            if (baseUrl.isBlank()) {
                return@withContext CentralDeltaSyncResult(
                    gatewayConfigured = false,
                    gatewayReachable = false,
                    downloadedCount = 0,
                    uploadedQueueCount = 0
                )
            }

            var downloaded = 0
            var uploaded = 0
            var cursor = AiSettingsStore.get(appContext).lastCentralDeltaCursorMillis
            var reachable = false

            try {
                // Step 1: Incremental delta pull (paginated, max 5 pages = 500 items per cycle)
                var pagesFetched = 0
                var hasMore = true
                while (hasMore && pagesFetched < 5) {
                    val url = "$baseUrl/api/v1/sync/completed?since=$cursor&limit=100"
                    val req = Request.Builder().url(url).get().withGatewayAuth().build()
                    httpClient.newCall(req).execute().use { resp ->
                        if (!resp.isSuccessful) {
                            throw IllegalStateException("Central delta sync HTTP ${resp.code}")
                        }
                        reachable = true
                        val body = resp.body?.string().orEmpty()
                        val root = JSONObject(body)
                        val arr = root.optJSONArray("items") ?: JSONArray()
                        for (i in 0 until arr.length()) {
                            val obj = arr.optJSONObject(i) ?: continue
                            val entity = parseCompletedEntity(obj) ?: continue
                            aiDao.upsertCompletedContent(entity)
                            aiDao.updateQueueItemStatus(
                                contentId = entity.contentId,
                                status = AiQueueStatus.COMPLETED,
                                error = "",
                                retryCount = 0,
                                nowMillis = entity.processedAtMillis
                            )
                            downloaded++
                        }
                        val nextCursor = root.optLong("next_cursor_ms", cursor)
                        if (nextCursor > cursor) {
                            cursor = nextCursor
                        }
                        hasMore = root.optBoolean("has_more", false) && arr.length() > 0
                        pagesFetched++
                    }
                }

                // Step 2: Push pending missing queue items (deduplicated on server) so backend
                // continues processing even when the user closes the Android app
                val pendingToSubmit = aiDao.getAllQueueItems()
                    .filter { it.status == AiQueueStatus.PENDING }
                    .take(40)
                if (pendingToSubmit.isNotEmpty()) {
                    uploaded = pushMissingQueueBatch(baseUrl, pendingToSubmit)
                }

                AiSettingsStore.update(appContext) {
                    it.copy(
                        lastCentralDeltaCursorMillis = cursor,
                        centralGatewayHealthy = true,
                        lastSuccessfulSyncMillis = if (downloaded > 0) System.currentTimeMillis() else it.lastSuccessfulSyncMillis,
                        lastActiveRouteLabel = "Centralized Autonomous AI Gateway"
                    )
                }
            } catch (e: Exception) {
                Log.w(TAG, "Central gateway sync deferred; seamless local fallback active: ${e.message}")
                AiSettingsStore.update(appContext) { it.copy(centralGatewayHealthy = false) }
            }

            CentralDeltaSyncResult(
                gatewayConfigured = true,
                gatewayReachable = reachable,
                downloadedCount = downloaded,
                uploadedQueueCount = uploaded
            )
        }

    private fun pushMissingQueueBatch(baseUrl: String, items: List<AiContentQueueEntity>): Int {
        val jsonItems = JSONArray()
        for (item in items) {
            if (item.originalArabic.trim().length < 4) continue
            jsonItems.put(
                JSONObject().apply {
                    put("content_id", item.contentId)
                    put("parent_id", item.parentId)
                    put("item_index", item.itemIndex)
                    put("category", item.category)
                    put("sequence_order", item.sequenceOrder)
                    put("title_en", item.titleEn.take(240))
                    put("title_ur", item.titleUr.take(240))
                    put("surah_number", item.surahNumber.coerceIn(0, 114))
                    put("ayah_number", item.ayahNumber.coerceIn(0, 286))
                    put("original_arabic", item.originalArabic.take(12_000))
                    put("existing_english", item.existingEnglish.take(6_000))
                    put("existing_urdu", "")
                }
            )
        }
        if (jsonItems.length() == 0) return 0

        val payload = JSONObject().put("items", jsonItems).toString()
        val req = Request.Builder()
            .url("$baseUrl/api/v1/sync/enqueue-missing")
            .post(payload.toRequestBody("application/json; charset=utf-8".toMediaType()))
            .withGatewayAuth()
            .build()

        httpClient.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) return 0
            val json = JSONObject(resp.body?.string().orEmpty())
            val stats = json.optJSONObject("stats")
            return stats?.optInt("enqueued", 0) ?: 0
        }
    }

    /**
     * Routes a single structured translation or Tafseer call through the centralized
     * AI Gateway (which autonomously orchestrates Gemini -> DeepSeek -> Qwen -> Llama).
     */
    suspend fun requestGatewayGeneration(
        prompt: String,
        taskType: String,
        category: String,
        originalArabic: String
    ): AiStructuredResponse = withContext(Dispatchers.IO) {
        val baseUrl = configuredGatewayUrl()
        if (baseUrl.isBlank()) {
            throw IllegalStateException("Centralized AI gateway URL is not configured in BuildConfig.")
        }

        val payload = JSONObject().apply {
            put("task_type", taskType)
            put("category", category)
            put("prompt", prompt)
            put("original_arabic", originalArabic.take(12_000))
        }

        val req = Request.Builder()
            .url("$baseUrl/api/v1/ai/process")
            .post(payload.toString().toRequestBody("application/json; charset=utf-8".toMediaType()))
            .withGatewayAuth()
            .build()

        httpClient.newCall(req).execute().use { resp ->
            val body = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) {
                throw IllegalStateException("Gateway HTTP ${resp.code}: ${body.take(160)}")
            }
            val json = JSONObject(body)
            AiStructuredResponse(
                urduText = json.optString("urduText", json.optString("urdu_text")).trim(),
                sourceReferences = json.optString("sourceReferences", json.optString("source_references")).trim(),
                uncertaintyFlag = json.optBoolean("uncertaintyFlag", json.optBoolean("uncertainty_flag", false)),
                uncertaintyReason = json.optString("uncertaintyReason", json.optString("uncertainty_reason")).trim(),
                providerId = "GATEWAY_" + json.optString("providerId", "AUTO"),
                modelName = json.optString("modelName", "autonomous-router")
            )
        }
    }

    private fun parseCompletedEntity(obj: JSONObject): AiCompletedContentEntity? {
        val cid = obj.optString("content_id").trim()
        if (cid.isBlank()) return null
        val urduTrans = obj.optString("urdu_translation").trim()
        val urduTafseer = obj.optString("urdu_tafseer").trim()
        if (urduTrans.isBlank() && urduTafseer.isBlank()) return null

        return AiCompletedContentEntity(
            contentId = cid,
            parentId = obj.optString("parent_id", cid),
            itemIndex = obj.optInt("item_index", 0),
            category = obj.optString("category", "DUA"),
            titleEn = obj.optString("title_en", cid),
            titleUr = obj.optString("title_ur", ""),
            surahNumber = obj.optInt("surah_number", 0),
            ayahNumber = obj.optInt("ayah_number", 0),
            originalArabic = obj.optString("original_arabic", ""),
            urduTranslation = urduTrans,
            englishTranslation = obj.optString("english_translation", ""),
            urduTafseer = urduTafseer,
            aiProvider = "CENTRAL_" + obj.optString("ai_provider", "AUTO"),
            modelName = obj.optString("model_name", "autonomous"),
            sourceReferences = obj.optString("source_references", "Centralized Shia AI Library"),
            verificationStatus = obj.optString("verification_status", AiVerificationStatus.AI_GENERATED),
            processedAtMillis = obj.optLong("updated_at_ms", System.currentTimeMillis()),
            reviewNotes = obj.optString("review_notes", "")
        )
    }
}
