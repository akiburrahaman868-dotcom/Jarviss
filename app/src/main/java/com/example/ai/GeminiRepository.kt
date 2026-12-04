package com.example.ai

import android.util.Log
import com.example.data.ChatMessage
import com.example.data.ParsedAssistantResponse
import com.example.data.PhoneActionType
import com.example.data.VoiceLanguage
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
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "GeminiRepository"
private const val PRIMARY_MODEL = "gemini-4-hydrogen"
private const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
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
    "deadline exceeded",
)

class GeminiRepository {

    private val actionValues = PhoneActionType.entries.map { it.name }

    private val assistantResponseSchema = Schema.obj(
        properties = mapOf(
            "reply" to Schema.string(
                description = "Friendly, concise natural-language reply to speak aloud to the user."
            ),
            "action" to Schema.enumeration(
                values = actionValues,
                description = "Phone action to execute, or NONE for a pure conversational answer."
            ),
            "target" to Schema.string(
                description = "Contact name, phone number, or app name (e.g. youtube, whatsapp, camera, maps, chrome, dialer, sms, settings, calculator, calendar).",
                nullable = false
            ),
            "query" to Schema.string(
                description = "Search query for WEB_SEARCH or label for alarm/timer.",
                nullable = false
            ),
            "messageBody" to Schema.string(
                description = "Optional message text when sending SMS or WhatsApp.",
                nullable = false
            ),
            "hour" to Schema.integer(
                description = "24-hour clock hour (0-23) for SET_ALARM, or -1 if not applicable."
            ),
            "minute" to Schema.integer(
                description = "Minute (0-59) for SET_ALARM, default 0."
            ),
            "durationSeconds" to Schema.integer(
                description = "Duration in seconds for SET_TIMER, default 0."
            )
        ),
        optionalProperties = listOf("target", "query", "messageBody", "hour", "minute", "durationSeconds")
    )

    private val assistantSystemInstruction = content {
        text(
            """
            You are J.A.R.V.I.S, a warm, intelligent, lightning-fast personal Android AI voice assistant.
            The user may speak in Bengali (বাংলা), Banglish (Bengali written in English letters), English, or Hindi.
            Keep spoken replies crisp, natural, and helpful (1-3 sentences unless detailed help is asked).
            Do not use markdown stars/hashtags in your reply text because replies are read aloud by TTS.
            
            Whenever the user asks to control the phone, contact someone, open an app, search the web, or check device info,
            set the matching `action` field:
            - TORCH_ON / TORCH_OFF / TORCH_TOGGLE: flashlight / torch / লাইট / ফ্ল্যাশলাইট
            - CALL_CONTACT: call or dial a person or number -> put contact name or phone number in `target`
            - SMS_CONTACT: send SMS/text message -> `target` = name/number, `messageBody` = message text if given
            - WHATSAPP_CONTACT: WhatsApp someone -> `target` = name/number, `messageBody` = message text if given
            - OPEN_APP: open an app -> `target` one of: youtube, whatsapp, camera, maps, chrome, dialer, sms, settings, calculator, calendar
            - WEB_SEARCH: search Google -> put query in `query`
            - SET_ALARM: set alarm -> `hour` (0-23), `minute` (0-59), optional label in `query`
            - SET_TIMER: set countdown timer -> `durationSeconds`, optional label in `query`
            - VOLUME_UP / VOLUME_DOWN / VOLUME_MUTE: media volume controls
            - OPEN_WIFI_SETTINGS / OPEN_BLUETOOTH_SETTINGS / OPEN_DISPLAY_SETTINGS / OPEN_DEVICE_SETTINGS
            - CHECK_BATTERY / CHECK_TIME / CHECK_DATE
            - OPEN_TRANSLATOR / OPEN_EMAIL_STUDIO / OPEN_CONTACTS
            - NONE: general questions, advice, conversation, coding, jokes, facts, etc.
            """.trimIndent()
        )
    }

    private fun createStructuredModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            systemInstruction = assistantSystemInstruction,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = assistantResponseSchema
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    private fun createTextModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    private val primaryCommandModel by lazy {
        createStructuredModel(PRIMARY_MODEL, ThinkingLevel.LOW)
    }

    private val fallbackCommandModel by lazy {
        createStructuredModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL)
    }

    private val primaryTextModel by lazy {
        createTextModel(PRIMARY_MODEL, ThinkingLevel.LOW)
    }

    private val fallbackTextModel by lazy {
        createTextModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL)
    }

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
                TRANSIENT_SERVER_ERROR_PHRASES.any { it in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    /**
     * Processes a user voice/text message with conversation context and returns
     * both a natural spoken reply AND an optional structured Android phone action.
     */
    suspend fun sendAssistantCommand(
        userMessage: String,
        recentHistory: List<ChatMessage>,
        replyLanguage: VoiceLanguage,
        contactHints: List<String>,
        batterySummary: String,
        currentTimeSummary: String
    ): ParsedAssistantResponse {
        val historySummary = recentHistory
            .filter { !it.isError }
            .takeLast(8)
            .joinToString("\n") { msg ->
                val speaker = if (msg.isUser) "User" else "JARVIS"
                "$speaker: ${msg.text}"
            }

        val contactsLine = if (contactHints.isNotEmpty()) {
            "Saved device contact names (for accurate matching): ${contactHints.take(40).joinToString(", ")}"
        } else {
            "No device contacts loaded yet."
        }

        val prompt = buildString {
            appendLine("Preferred reply language: ${replyLanguage.promptName} (${replyLanguage.code}).")
            appendLine("If the user writes in Bengali script, reply in Bengali script. If Banglish or Bengali voice, reply in natural Bengali.")
            appendLine("Current phone telemetry -> Time: $currentTimeSummary | Battery: $batterySummary")
            appendLine(contactsLine)
            if (historySummary.isNotBlank()) {
                appendLine("\nRecent conversation:")
                appendLine(historySummary)
            }
            appendLine("\nCurrent user message: $userMessage")
        }

        val jsonString = runWithFallback(primaryCommandModel, fallbackCommandModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                }
            }
            buffer.toString()
        }

        if (jsonString.isBlank()) {
            throw IllegalStateException("Gemini returned an empty response.")
        }

        val json = JSONObject(jsonString)
        val reply = json.optString("reply").trim().ifBlank { "Done." }
        val rawAction = json.optString("action", "NONE").uppercase()
        val action = PhoneActionType.entries.firstOrNull { it.name == rawAction } ?: PhoneActionType.NONE

        return ParsedAssistantResponse(
            reply = reply,
            action = action,
            target = json.optString("target", "").trim(),
            query = json.optString("query", "").trim(),
            messageBody = json.optString("messageBody", "").trim(),
            hour = json.optInt("hour", -1),
            minute = json.optInt("minute", 0),
            durationSeconds = json.optInt("durationSeconds", 0)
        )
    }

    /**
     * Streams a clean translation from source language to target language.
     */
    suspend fun translateStream(
        text: String,
        sourceLanguage: String,
        targetLanguage: String,
        onChunk: (String) -> Unit
    ): String {
        val prompt = """
            Translate the following text from $sourceLanguage to $targetLanguage.
            Provide ONLY the natural, accurate translation with no extra commentary or markdown formatting.
            
            Text:
            $text
        """.trimIndent()

        return runWithFallback(primaryTextModel, fallbackTextModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    onChunk(buffer.toString())
                }
            }
            buffer.toString().trim()
        }
    }

    /**
     * Streams a polished email draft with Subject line and body.
     */
    suspend fun generateEmailStream(
        topic: String,
        details: String,
        tone: String,
        language: String,
        onChunk: (String) -> Unit
    ): String {
        val prompt = """
            Write a complete, ready-to-send email in $language.
            Tone: $tone
            Topic/Subject hint: $topic
            Details: $details
            
            Format:
            Subject: <clear subject line>
            
            <greeting>
            
            <concise well-structured body>
            
            <polite sign-off>
            
            Do not add markdown code fences or extra explanation outside the email.
        """.trimIndent()

        return runWithFallback(primaryTextModel, fallbackTextModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    onChunk(buffer.toString())
                }
            }
            buffer.toString().trim()
        }
    }

    /**
     * Streams a crisp AI summary answer for Smart Search.
     */
    suspend fun smartSearchStream(
        query: String,
        replyLanguage: VoiceLanguage,
        onChunk: (String) -> Unit
    ): String {
        val prompt = """
            Answer this search query clearly and concisely in ${replyLanguage.promptName} (${replyLanguage.code}).
            Use short paragraphs or crisp numbered points without excessive markdown symbols.
            Note clearly if real-time live web data (like exact current stock price or live match score) should be opened in Google.
            
            Query: $query
        """.trimIndent()

        return runWithFallback(primaryTextModel, fallbackTextModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    onChunk(buffer.toString())
                }
            }
            buffer.toString().trim()
        }
    }
}
