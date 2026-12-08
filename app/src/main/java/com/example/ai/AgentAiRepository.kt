package com.example.ai

import android.graphics.Bitmap
import android.util.Log
import com.example.domain.ActionType
import com.example.domain.AgentEntry
import com.example.domain.AgentMode
import com.example.domain.AiEngineMode
import com.example.domain.AppLanguage
import com.example.domain.AutomationRoutine
import com.example.domain.DeviceTelemetry
import com.example.domain.ExecutionStep
import com.example.domain.PulseSettings
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.util.concurrent.TimeUnit

private const val TAG = "AgentAiRepository"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded"
)

data class AgentPlanResult(
    val engineLabel: String,
    val summary: String,
    val replyText: String,
    val steps: List<ExecutionStep>
)

class AgentAiRepository {

    private val okHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(45, TimeUnit.SECONDS)
            .build()
    }

    private val agentPlanSchema by lazy {
        Schema.obj(
            properties = mapOf(
                "summary" to Schema.string(description = "One-line tactical summary of the action plan"),
                "reply" to Schema.string(description = "Helpful natural-language response to the user in their language"),
                "steps" to Schema.array(
                    description = "Ordered list of executable phone/device steps. Empty if purely informational.",
                    items = Schema.obj(
                        properties = mapOf(
                            "title" to Schema.string(description = "Short human-readable step title"),
                            "actionType" to Schema.enumeration(
                                values = ActionType.entries.map { it.wireName },
                                description = "Exact Android device or assistant action type"
                            ),
                            "target" to Schema.string(description = "App name, phone number, settings panel, URL, or ON/OFF"),
                            "payload" to Schema.string(description = "Message body, search query, calendar details, or text to copy/speak")
                        )
                    )
                )
            )
        )
    }

    private val routineSchema by lazy {
        Schema.obj(
            properties = mapOf(
                "titleAr" to Schema.string(description = "Arabic title under 30 chars"),
                "titleEn" to Schema.string(description = "English title under 30 chars"),
                "descriptionAr" to Schema.string(description = "Concise Arabic description"),
                "descriptionEn" to Schema.string(description = "Concise English description"),
                "prompt" to Schema.string(description = "Executable natural language command for the agent"),
                "category" to Schema.string(description = "One word category like Focus, Daily, Comms, Hardware")
            )
        )
    }

    private fun buildSystemPrompt(language: AppLanguage, mode: AgentMode): String {
        val langHint = if (language == AppLanguage.AR) {
            "Respond in natural, clear Arabic (unless user clearly writes in English)."
        } else {
            "Respond in clear, concise English (unless user clearly writes in Arabic)."
        }
        val modeHint = when (mode) {
            AgentMode.INSTANT -> "Act fast. If the user asks to perform a phone action, include concise execution steps plus a direct answer."
            AgentMode.PLANNING -> "Planning Mode is active. Break complex multi-app goals into an accurate, ordered sequence of device steps."
            AgentMode.VISION -> "Vision Assist is active. Analyze the attached screenshot/image carefully, answer the user's question, and extract any actionable steps (e.g., OPEN_URL, CALL_CONTACT, WEB_SEARCH, COPY_CLIPBOARD)."
        }
        return """
            You are PulseTap, an intelligent Android device-automation agent.
            $langHint
            $modeHint
            Supported actionType values:
            - OPEN_APP (target: app name like YouTube, WhatsApp, Maps, Chrome, Settings, Clock, Camera)
            - WEB_SEARCH (payload: query)
            - OPEN_URL (target: https://...)
            - CALL_CONTACT (target: phone number or contact label)
            - SEND_SMS (target: phone number or empty, payload: message text)
            - SEND_EMAIL (target: email or empty, payload: email body)
            - WHATSAPP_MESSAGE (target: phone digits or empty, payload: WhatsApp message text)
            - SHARE_TEXT (payload: text to share via Android Share Sheet)
            - OPEN_CAMERA (opens device camera)
            - CREATE_CALENDAR_EVENT (target: event title, payload: details)
            - SET_ALARM (target: HH:mm, payload: label)
            - SET_TIMER (target: minutes as integer, payload: label)
            - NAVIGATE_MAPS (target: destination name or address)
            - TOGGLE_FLASHLIGHT (target: ON or OFF)
            - SET_VOLUME (target: media or ring, payload: 0-100 or mute/max/half)
            - OPEN_SETTINGS (target: wifi, bluetooth, dnd, display, accessibility, settings)
            - COPY_CLIPBOARD (payload: text to copy)
            - SPEAK_RESPONSE (payload: short text to speak aloud)
            - WAIT_DELAY (target: milliseconds 500-2000)
            - INFO_REPLY (for pure Q&A steps)
            Use the provided live device telemetry, installed apps list, and recent conversation turns to answer accurately and resolve follow-ups like "send that", "open it", or battery/volume questions.
            Never invent fake completion of external bookings/orders; instead prepare the right app/action steps cleanly.
        """.trimIndent()
    }

    private fun createStructuredModel(
        modelName: String,
        level: ThinkingLevel,
        schema: Schema,
        systemPrompt: String? = null
    ): GenerativeModel = Firebase.ai.generativeModel(
        modelName = modelName,
        systemInstruction = systemPrompt?.let { content { text(it) } },
        generationConfig = generationConfig {
            responseMimeType = "application/json"
            responseSchema = schema
            maxOutputTokens = 4096
            thinkingConfig = thinkingConfig {
                thinkingLevel = level
            }
        }
    )

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        primaryName: String,
        fallback: GenerativeModel,
        fallbackName: String,
        block: suspend (GenerativeModel, String) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary, primaryName) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out; failing over to fallback", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model transient failure; failing over to fallback", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback, fallbackName) }
    }

    private fun buildContextEnrichedPrompt(
        prompt: String,
        telemetry: DeviceTelemetry,
        installedApps: List<String>,
        recentHistory: List<AgentEntry>
    ): String {
        val deviceSummary = buildString {
            append("[Live Device Context] ")
            append("Battery: ${telemetry.batteryPercent}% (${if (telemetry.isCharging) "Charging" else "Discharging"}), ")
            append("Network: ${if (telemetry.isNetworkOnline) "Online" else "Offline"}, ")
            append("Flashlight: ${if (telemetry.flashlightOn) "ON" else "OFF"}, ")
            append("MediaVol: ${telemetry.mediaVolume}/${telemetry.maxMediaVolume}, ")
            append("RingVol: ${telemetry.ringVolume}/${telemetry.maxRingVolume}, ")
            append("AccessibilityBridge: ${if (telemetry.accessibilityBridgeActive) "Active" else "Off"}")
            if (installedApps.isNotEmpty()) {
                append("\n[Installed Apps Sample] ${installedApps.joinToString(", ")}")
            }
        }
        val historyBlock = if (recentHistory.isNotEmpty()) {
            val turns = recentHistory.take(4).reversed().joinToString("\n") { entry ->
                "- User: ${entry.prompt.take(120)} -> Agent: ${entry.replyText.take(160)}"
            }
            "\n[Recent Session Memory]\n$turns"
        } else ""
        return "$deviceSummary$historyBlock\n\n[Current Request]\n$prompt"
    }

    suspend fun runAgentCommand(
        prompt: String,
        mode: AgentMode,
        settings: PulseSettings,
        telemetry: DeviceTelemetry = DeviceTelemetry(),
        installedApps: List<String> = emptyList(),
        recentHistory: List<AgentEntry> = emptyList(),
        bitmap: Bitmap? = null,
        onStreamingText: (String) -> Unit
    ): AgentPlanResult {
        val enrichedPrompt = buildContextEnrichedPrompt(prompt, telemetry, installedApps, recentHistory)
        if (settings.byokEnabled && settings.byokApiKey.isNotBlank()) {
            return runByokCommand(enrichedPrompt, prompt, mode, settings, onStreamingText)
        }

        val systemText = buildSystemPrompt(settings.language, mode)
        val primaryName = settings.engineMode.modelId
        val fallbackName = "gemini-3.5-flash-lite"
        val primaryLevel = if (settings.engineMode == AiEngineMode.GEMINI_FLASH_LITE) {
            ThinkingLevel.MINIMAL
        } else {
            ThinkingLevel.LOW
        }

        val primary by lazy {
            createStructuredModel(primaryName, primaryLevel, agentPlanSchema, systemText)
        }
        val fallback by lazy {
            createStructuredModel(fallbackName, ThinkingLevel.MINIMAL, agentPlanSchema, systemText)
        }

        val preparedBitmap = bitmap?.let { scaleBitmapSafely(it) }
        val inputContent = content {
            if (preparedBitmap != null) {
                image(preparedBitmap)
            }
            text(enrichedPrompt)
        }

        val (usedModel, rawJson) = runWithFallback(
            primary = primary,
            primaryName = primaryName,
            fallback = fallback,
            fallbackName = fallbackName
        ) { model, modelName ->
            val buffer = StringBuilder()
            model.generateContentStream(inputContent).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    onStreamingText(buffer.toString())
                }
            }
            modelName to buffer.toString()
        }

        if (rawJson.isBlank()) {
            throw IllegalStateException("Model returned an empty response.")
        }

        val json = JSONObject(rawJson)
        val summary = json.optString("summary", prompt.take(48))
        val reply = json.optString("reply", summary)
        val stepsArray = json.optJSONArray("steps") ?: JSONArray()
        val steps = (0 until stepsArray.length()).mapNotNull { i ->
            val obj = stepsArray.optJSONObject(i) ?: return@mapNotNull null
            ExecutionStep(
                title = obj.optString("title", "Step ${i + 1}"),
                actionType = ActionType.fromWire(obj.optString("actionType")),
                target = obj.optString("target", ""),
                payload = obj.optString("payload", "")
            )
        }

        return AgentPlanResult(
            engineLabel = usedModel,
            summary = summary,
            replyText = reply,
            steps = steps
        )
    }

    suspend fun generateRoutineFromIdea(
        idea: String,
        settings: PulseSettings
    ): AutomationRoutine {
        val primaryName = "gemini-4-hydrogen"
        val fallbackName = "gemini-3.5-flash-lite"
        val primary by lazy {
            createStructuredModel(
                modelName = primaryName,
                level = ThinkingLevel.LOW,
                schema = routineSchema
            )
        }
        val fallback by lazy {
            createStructuredModel(
                modelName = fallbackName,
                level = ThinkingLevel.MINIMAL,
                schema = routineSchema
            )
        }
        val prompt = "Create a practical Android phone automation routine based on this user request: $idea"
        val (_, jsonString) = runWithFallback(
            primary = primary,
            primaryName = primaryName,
            fallback = fallback,
            fallbackName = fallbackName
        ) { model, modelName ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            modelName to buffer.toString()
        }
        if (jsonString.isBlank()) {
            throw IllegalStateException("Routine generation returned empty output.")
        }
        val json = JSONObject(jsonString)
        return AutomationRoutine(
            titleAr = json.getString("titleAr"),
            titleEn = json.getString("titleEn"),
            descriptionAr = json.getString("descriptionAr"),
            descriptionEn = json.getString("descriptionEn"),
            prompt = json.getString("prompt"),
            category = json.optString("category", "Custom"),
            isBuiltIn = false
        )
    }

    private suspend fun runByokCommand(
        enrichedPrompt: String,
        rawPrompt: String,
        mode: AgentMode,
        settings: PulseSettings,
        onStreamingText: (String) -> Unit
    ): AgentPlanResult = withContext(Dispatchers.IO) {
        onStreamingText("Connecting to ${settings.byokModelName}...")
        val systemInstruction = buildSystemPrompt(settings.language, mode) +
            "\nReturn strictly valid JSON with keys: summary, reply, steps (array of {title, actionType, target, payload})."

        val bodyJson = JSONObject().apply {
            put("model", settings.byokModelName)
            put("messages", JSONArray().apply {
                put(JSONObject().apply {
                    put("role", "system")
                    put("content", systemInstruction)
                })
                put(JSONObject().apply {
                    put("role", "user")
                    put("content", enrichedPrompt)
                })
            })
            put("response_format", JSONObject().apply { put("type", "json_object") })
        }

        val request = Request.Builder()
            .url(settings.byokBaseUrl.trim())
            .addHeader("Authorization", "Bearer ${settings.byokApiKey.trim()}")
            .addHeader("Content-Type", "application/json")
            .post(bodyJson.toString().toRequestBody("application/json".toMediaType()))
            .build()

        okHttpClient.newCall(request).execute().use { response ->
            val rawBody = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                throw IllegalStateException("BYOK HTTP ${response.code}: ${rawBody.take(180)}")
            }
            val root = JSONObject(rawBody)
            val contentText = root
                .getJSONArray("choices")
                .getJSONObject(0)
                .getJSONObject("message")
                .getString("content")

            val parsed = JSONObject(contentText)
            val summary = parsed.optString("summary", rawPrompt.take(48))
            val reply = parsed.optString("reply", summary)
            val stepsArray = parsed.optJSONArray("steps") ?: JSONArray()
            val steps = (0 until stepsArray.length()).mapNotNull { i ->
                val obj = stepsArray.optJSONObject(i) ?: return@mapNotNull null
                ExecutionStep(
                    title = obj.optString("title", "Step ${i + 1}"),
                    actionType = ActionType.fromWire(obj.optString("actionType")),
                    target = obj.optString("target", ""),
                    payload = obj.optString("payload", "")
                )
            }
            AgentPlanResult(
                engineLabel = "BYOK: ${settings.byokModelName}",
                summary = summary,
                replyText = reply,
                steps = steps
            )
        }
    }

    private fun scaleBitmapSafely(bitmap: Bitmap): Bitmap {
        val maxDim = 1280
        val ratio = minOf(maxDim.toFloat() / bitmap.width, maxDim.toFloat() / bitmap.height, 1f)
        val scaled = if (ratio < 1f) {
            Bitmap.createScaledBitmap(
                bitmap,
                (bitmap.width * ratio).toInt().coerceAtLeast(1),
                (bitmap.height * ratio).toInt().coerceAtLeast(1),
                true
            )
        } else {
            bitmap
        }
        val stream = ByteArrayOutputStream()
        scaled.compress(Bitmap.CompressFormat.JPEG, 85, stream)
        return scaled
    }
}
