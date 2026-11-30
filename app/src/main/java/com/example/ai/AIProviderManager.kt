package com.example.ai

import android.content.Context
import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withTimeout
import org.json.JSONObject
import java.util.concurrent.ConcurrentHashMap

private const val TAG = "AIProviderManager"

data class AiStructuredResponse(
    val urduText: String,
    val sourceReferences: String = "",
    val uncertaintyFlag: Boolean = false,
    val uncertaintyReason: String = "",
    val providerId: String,
    val modelName: String
)

/**
 * Thrown when all configured autonomous AI routes are temporarily unavailable, in cooldown,
 * or awaiting App Check attestation. Callers must pause the current batch cleanly without
 * marking valid queue items as FAILED.
 */
class AiRoutesTemporarilyUnavailableException(
    message: String,
    val isAppCheckFailure: Boolean = false
) : RuntimeException(message)

private data class RouteCooldownState(
    val consecutiveFailures: Int = 0,
    val cooldownUntilMillis: Long = 0L,
    val lastError: String = ""
)

/**
 * Zero-Configuration Autonomous Multi-Route AI Provider Manager.
 *
 * Operates completely automatically without ever asking the user for API keys,
 * provider choices, or server URLs:
 *   1. If the developer's Centralized AI Gateway is configured & healthy -> routes via
 *      Secure AI Gateway (which orchestrates Gemini -> DeepSeek -> Qwen -> Llama -> Custom).
 *   2. Automatically fails over to keyless Firebase AI Logic (gemini-3.8-flash) via App Check.
 *   3. Automatically fails over to keyless Firebase AI Logic (gemini-3.5-flash-lite) on timeout,
 *      quota pressure, or model error.
 *   4. Maintains circuit-breaker cooldowns per route and recovers automatically.
 */
class AIProviderManager(private val context: Context) {

    private val appContext = context.applicationContext
    private val centralSyncClient = CentralContentSyncClient(appContext)

    private val structuredResponseSchema = Schema.obj(
        properties = mapOf(
            "urduText" to Schema.string(description = "Complete, fluent, faithful Urdu translation or explanation without summarizing or omitting lines"),
            "sourceReferences" to Schema.string(description = "Classical Shia Tafseer or Islamic reference names if applicable, without fabricating Hadith"),
            "uncertaintyFlag" to Schema.boolean(description = "True if any phrase is uncertain or requires human scholar review"),
            "uncertaintyReason" to Schema.string(description = "Short explanation if uncertaintyFlag is true, otherwise empty string")
        ),
        optionalProperties = listOf("sourceReferences", "uncertaintyReason")
    )

    private val geminiFlashModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = MODEL_GEMINI_FLASH,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = structuredResponseSchema
                temperature = 0.25f
            }
        )
    }

    private val geminiLiteModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = MODEL_GEMINI_LITE,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = structuredResponseSchema
                temperature = 0.25f
            }
        )
    }

    /**
     * Returns true if at least one autonomous route is currently eligible (not in cooldown
     * and properly initialized). Allows background batches to exit cleanly before popping
     * queue items when all routes are cooling down.
     */
    fun hasAnyAvailableRoute(): Boolean {
        if (centralSyncClient.isConfigured() && isRouteAvailable(ROUTE_CENTRAL_GATEWAY)) {
            return true
        }
        if (!ensureAppCheckReadyForBackgroundWorker(appContext)) {
            return false
        }
        return isRouteAvailable(ROUTE_FIREBASE_FLASH) || isRouteAvailable(ROUTE_FIREBASE_LITE)
    }

    suspend fun generateStructuredUrdu(
        prompt: String,
        settings: AiContentSettings = AiSettingsStore.get(appContext),
        taskType: String = "TRANSLATION",
        category: String = "DUA",
        originalArabic: String = ""
    ): AiStructuredResponse {
        val routeErrors = mutableListOf<String>()

        // Route 1: Developer-Managed Centralized AI Gateway (Gemini -> DeepSeek -> Qwen -> Llama)
        if (centralSyncClient.isConfigured() && isRouteAvailable(ROUTE_CENTRAL_GATEWAY)) {
            try {
                val resp = withTimeout(55_000L) {
                    centralSyncClient.requestGatewayGeneration(
                        prompt = prompt,
                        taskType = taskType,
                        category = category,
                        originalArabic = originalArabic
                    )
                }
                markRouteHealthy(ROUTE_CENTRAL_GATEWAY)
                recordActiveRoute("Central Gateway (${resp.modelName})", gatewayHealthy = true)
                return resp
            } catch (ce: CancellationException) {
                if (ce is TimeoutCancellationException) {
                    markRouteFailed(ROUTE_CENTRAL_GATEWAY, "Timeout after 55s")
                    routeErrors.add("Gateway: timeout")
                } else {
                    throw ce
                }
            } catch (e: Exception) {
                markRouteFailed(ROUTE_CENTRAL_GATEWAY, e.localizedMessage ?: "Gateway error")
                routeErrors.add("Gateway: ${e.localizedMessage?.take(80)}")
                Log.w(TAG, "Central gateway unavailable; failing over automatically to keyless Firebase AI Logic.")
            }
        }

        // Verify App Check is ready before invoking Firebase AI routes
        if (!ensureAppCheckReadyForBackgroundWorker(appContext)) {
            throw AiRoutesTemporarilyUnavailableException(
                message = "Waiting for Firebase App Check attestation; will sync automatically.",
                isAppCheckFailure = true
            )
        }

        // Route 2: Keyless Firebase AI Logic Primary (Gemini 3.8 Flash)
        if (isRouteAvailable(ROUTE_FIREBASE_FLASH)) {
            try {
                val resp = callFirebaseGemini(
                    model = geminiFlashModel,
                    providerId = ROUTE_FIREBASE_FLASH,
                    modelName = MODEL_GEMINI_FLASH,
                    prompt = prompt
                )
                markRouteHealthy(ROUTE_FIREBASE_FLASH)
                recordActiveRoute(
                    "Autonomous Cloud AI (Primary)",
                    gatewayHealthy = centralSyncClient.isConfigured() && isRouteAvailable(ROUTE_CENTRAL_GATEWAY)
                )
                return resp
            } catch (ce: CancellationException) {
                if (ce is TimeoutCancellationException) {
                    markRouteFailed(ROUTE_FIREBASE_FLASH, "Timeout after 55s")
                    routeErrors.add("Primary: timeout")
                } else {
                    throw ce
                }
            } catch (e: Exception) {
                val msg = e.localizedMessage ?: "Primary AI error"
                if (isAppCheckAttestationError(msg)) {
                    // Both Firebase AI models share the exact same App Check token; cool both down
                    // immediately instead of burning a second failing request.
                    markFirebaseAppCheckCooldown(msg)
                    throw AiRoutesTemporarilyUnavailableException(
                        message = "Firebase App Check attestation deferred; queued for automatic retry.",
                        isAppCheckFailure = true
                    )
                }
                markRouteFailed(ROUTE_FIREBASE_FLASH, msg)
                routeErrors.add("Primary: ${msg.take(80)}")
                Log.w(TAG, "Primary AI route error; failing over automatically to backup model.")
            }
        }

        // Route 3: Keyless Firebase AI Logic Backup (Gemini 3.5 Flash-Lite)
        if (isRouteAvailable(ROUTE_FIREBASE_LITE)) {
            try {
                val resp = callFirebaseGemini(
                    model = geminiLiteModel,
                    providerId = ROUTE_FIREBASE_LITE,
                    modelName = MODEL_GEMINI_LITE,
                    prompt = prompt
                )
                markRouteHealthy(ROUTE_FIREBASE_LITE)
                recordActiveRoute("Autonomous Cloud AI (Failover Backup)", gatewayHealthy = false)
                return resp
            } catch (ce: CancellationException) {
                if (ce is TimeoutCancellationException) {
                    markRouteFailed(ROUTE_FIREBASE_LITE, "Timeout after 55s")
                    routeErrors.add("Backup: timeout")
                } else {
                    throw ce
                }
            } catch (e: Exception) {
                val msg = e.localizedMessage ?: "Backup AI error"
                if (isAppCheckAttestationError(msg)) {
                    markFirebaseAppCheckCooldown(msg)
                    throw AiRoutesTemporarilyUnavailableException(
                        message = "Firebase App Check attestation deferred; queued for automatic retry.",
                        isAppCheckFailure = true
                    )
                }
                markRouteFailed(ROUTE_FIREBASE_LITE, msg)
                routeErrors.add("Backup: ${msg.take(80)}")
            }
        }

        val detail = if (routeErrors.isEmpty()) {
            "All routes cooling down after recent outage"
        } else {
            routeErrors.joinToString(" | ")
        }
        throw AiRoutesTemporarilyUnavailableException(
            message = "Autonomous AI routes temporarily cooling down; queued for automatic retry. ($detail)",
            isAppCheckFailure = false
        )
    }

    private fun isAppCheckAttestationError(message: String): Boolean {
        val lower = message.lowercase()
        return lower.contains("app check") ||
            lower.contains("appcheck") ||
            lower.contains("token is invalid") ||
            lower.contains("attestation")
    }

    private fun markFirebaseAppCheckCooldown(errorMsg: String) {
        val cooldownUntil = System.currentTimeMillis() + 5 * 60_000L // 5-minute cooldown
        val state = RouteCooldownState(
            consecutiveFailures = 3,
            cooldownUntilMillis = cooldownUntil,
            lastError = errorMsg.take(160)
        )
        routeHealth[ROUTE_FIREBASE_FLASH] = state
        routeHealth[ROUTE_FIREBASE_LITE] = state
    }

    private suspend fun callFirebaseGemini(
        model: GenerativeModel,
        providerId: String,
        modelName: String,
        prompt: String
    ): AiStructuredResponse {
        val response = withTimeout(55_000L) {
            model.generateContent(prompt)
        }
        val rawJson = response.text?.trim()
            ?: throw IllegalStateException("Empty structured response from $modelName.")
        val json = parseJsonSafely(rawJson)
        val urdu = json.optString("urduText").trim()
        if (urdu.isBlank()) {
            throw IllegalStateException("Empty urduText field from $modelName.")
        }
        return AiStructuredResponse(
            urduText = urdu,
            sourceReferences = json.optString("sourceReferences").trim(),
            uncertaintyFlag = json.optBoolean("uncertaintyFlag", false),
            uncertaintyReason = json.optString("uncertaintyReason").trim(),
            providerId = providerId,
            modelName = modelName
        )
    }

    private fun parseJsonSafely(raw: String): JSONObject {
        val cleaned = raw
            .removePrefix("```json")
            .removePrefix("```")
            .removeSuffix("```")
            .trim()
        return runCatching { JSONObject(cleaned) }.getOrElse {
            val start = cleaned.indexOf('{')
            val end = cleaned.lastIndexOf('}')
            if (start >= 0 && end > start) {
                JSONObject(cleaned.substring(start, end + 1))
            } else {
                throw IllegalStateException("Malformed JSON output from AI provider.")
            }
        }
    }

    private fun isRouteAvailable(routeId: String): Boolean {
        val state = routeHealth[routeId] ?: return true
        return System.currentTimeMillis() >= state.cooldownUntilMillis
    }

    private fun markRouteHealthy(routeId: String) {
        routeHealth[routeId] = RouteCooldownState(consecutiveFailures = 0, cooldownUntilMillis = 0L, lastError = "")
    }

    private fun markRouteFailed(routeId: String, errorMsg: String) {
        val prev = routeHealth[routeId] ?: RouteCooldownState()
        val fails = prev.consecutiveFailures + 1
        val cooldownSec = minOf(300L, 30L * (1L shl minOf(fails - 1, 4)))
        routeHealth[routeId] = RouteCooldownState(
            consecutiveFailures = fails,
            cooldownUntilMillis = System.currentTimeMillis() + cooldownSec * 1000L,
            lastError = errorMsg.take(160)
        )
    }

    private fun recordActiveRoute(label: String, gatewayHealthy: Boolean) {
        AiSettingsStore.update(appContext) {
            it.copy(
                lastActiveRouteLabel = label,
                centralGatewayHealthy = gatewayHealthy
            )
        }
    }

    companion object {
        private const val ROUTE_CENTRAL_GATEWAY = "CENTRAL_GATEWAY"
        private const val ROUTE_FIREBASE_FLASH = "GEMINI_FIREBASE"
        private const val ROUTE_FIREBASE_LITE = "GEMINI_FLASH_LITE"

        private const val MODEL_GEMINI_FLASH = "gemini-3.8-flash"
        private const val MODEL_GEMINI_LITE = "gemini-3.5-flash-lite"

        private val routeHealth = ConcurrentHashMap<String, RouteCooldownState>()
    }
}
